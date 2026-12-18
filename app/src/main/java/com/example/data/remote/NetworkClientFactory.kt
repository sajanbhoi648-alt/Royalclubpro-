package com.example.data.remote

import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import okhttp3.Authenticator
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object NetworkClientFactory {

    @Volatile
    private var cachedToken: String? = null

    @Volatile
    private var cachedRefreshToken: String? = null

    @Volatile
    private var cachedAdminToken: String? = null

    @Volatile
    private var onTokensRefreshed: ((accessToken: String, refreshToken: String) -> Unit)? = null

    private val refreshLock = Any()
    private val serviceLock = Any()

    @Volatile
    private var cachedBaseUrl: String? = null

    @Volatile
    private var cachedApiService: RoyalClubApiService? = null

    private val _sessionExpiredEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val sessionExpiredEvents: SharedFlow<String> = _sessionExpiredEvents.asSharedFlow()

    private val _adminSessionExpiredEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val adminSessionExpiredEvents: SharedFlow<String> = _adminSessionExpiredEvents.asSharedFlow()

    internal val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val sharedConnectionPool: ConnectionPool by lazy {
        ConnectionPool(8, 5, TimeUnit.MINUTES)
    }

    private val sharedDispatcher: Dispatcher by lazy {
        Dispatcher().apply {
            maxRequests = 32
            maxRequestsPerHost = 12
        }
    }

    private val sharedLoggingInterceptor: HttpLoggingInterceptor by lazy {
        HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
            redactHeader("Authorization")
            redactHeader("Cookie")
        }
    }

    private val baseOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .cookieJar(SharedCookieJar)
            .connectionPool(sharedConnectionPool)
            .dispatcher(sharedDispatcher)
            // The Render backend can take 20-50s to wake from idle, so allow a generous read
            // window instead of failing the very first login after the app has been unused.
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val refreshOkHttpClient: OkHttpClient by lazy {
        baseOkHttpClient.newBuilder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    fun setTokensUpdatedListener(listener: ((accessToken: String, refreshToken: String) -> Unit)?) {
        onTokensRefreshed = listener
    }

    @Volatile
    private var deviceId: String? = null

    @Volatile
    private var deviceName: String? = null

    /** Called once at app start. The server uses these for one-device login and alerts. */
    fun setDeviceInfo(id: String?, name: String?) {
        deviceId = id?.takeIf { it.isNotBlank() }
        deviceName = name?.takeIf { it.isNotBlank() }
    }

    fun setAuthToken(token: String?, refreshToken: String? = cachedRefreshToken) {
        cachedToken = token?.takeIf { it.isNotBlank() }
        cachedRefreshToken = refreshToken?.takeIf { it.isNotBlank() }
    }

    fun setAdminToken(token: String?) {
        cachedAdminToken = token?.takeIf { it.isNotBlank() }
    }

    fun clearAuthToken() {
        cachedToken = null
        cachedRefreshToken = null
        SharedCookieJar.clear()
    }

    fun clearAdminToken() {
        cachedAdminToken = null
    }

    fun clearAllTokens() {
        cachedToken = null
        cachedRefreshToken = null
        cachedAdminToken = null
        SharedCookieJar.clear()
    }

    fun currentRefreshToken(): String? = cachedRefreshToken

    fun currentAccessToken(): String? = cachedToken

    fun hasActiveToken(): Boolean = !cachedToken.isNullOrBlank()

    fun hasActiveAdminToken(): Boolean = !cachedAdminToken.isNullOrBlank()

    /**
     * Pure token-header resolution helper (unit-tested) so public auth endpoints do not carry stale tokens
     * and admin endpoints use admin bearer tokens while member endpoints (`session.php`, etc.) use member bearer tokens.
     */
    internal fun resolveBearerTokenForPath(path: String): String? {
        val normalized = path.lowercase()
        val isPublicAuthRoute = normalized.endsWith("/login.php") ||
            normalized.endsWith("/signup.php") ||
            normalized.endsWith("/otp_auth.php") ||
            normalized.endsWith("/auth/login") ||
            normalized.endsWith("/auth/signup") ||
            normalized.endsWith("/auth/phone/request-otp") ||
            normalized.endsWith("/auth/phone/verify-otp") ||
            normalized.endsWith("/auth/forgot-password") ||
            normalized.endsWith("/auth/reset-password") ||
            normalized.endsWith("/auth/refresh") ||
            normalized.endsWith("/admin/auth/login")
        if (isPublicAuthRoute) {
            return null
        }
        return if (normalized.contains("/admin/")) {
            cachedAdminToken
        } else {
            cachedToken
        }
    }

    internal fun isProtectedPath(path: String): Boolean {
        val normalized = path.lowercase()
        val isCredentialLoginAttempt = normalized.endsWith("/login.php") ||
            normalized.endsWith("/signup.php") ||
            normalized.endsWith("/otp_auth.php") ||
            normalized.endsWith("/auth/login") ||
            normalized.endsWith("/auth/signup") ||
            normalized.endsWith("/auth/phone/verify-otp") ||
            normalized.endsWith("/auth/reset-password") ||
            normalized.endsWith("/auth/mpin/verify") ||
            normalized.endsWith("/admin/auth/login")
        return !isCredentialLoginAttempt
    }

    internal fun notifySessionExpired(reason: String = "Your session has expired. Please sign in again.") {
        clearAuthToken()
        _sessionExpiredEvents.tryEmit(reason)
    }

    internal fun notifyAdminSessionExpired(reason: String = "Admin session expired. Sign in again.") {
        clearAdminToken()
        _adminSessionExpiredEvents.tryEmit(reason)
    }

    fun createApiService(): RoyalClubApiService? {
        val baseUrl = RoyalClubApiConfig.BASE_URL
        if (baseUrl.isBlank()) return null

        val existing = cachedApiService
        if (existing != null && cachedBaseUrl == baseUrl) {
            return existing
        }

        return synchronized(serviceLock) {
            val rechecked = cachedApiService
            if (rechecked != null && cachedBaseUrl == baseUrl) {
                return@synchronized rechecked
            }

            val tokenAuthenticator = object : Authenticator {
                override fun authenticate(route: Route?, response: Response): Request? {
                    val path = response.request.url.encodedPath
                    if (!isProtectedPath(path) || path.lowercase().contains("/admin/")) {
                        return null
                    }
                    if (response.request.tag(String::class.java) == "verify_mpin") {
                        return null
                    }
                    if (responseCount(response) >= 2) {
                        notifySessionExpired()
                        return null
                    }

                    val requestAuthHeader = response.request.header("Authorization")
                    synchronized(refreshLock) {
                        val latestToken = cachedToken
                        if (!latestToken.isNullOrBlank() && requestAuthHeader != "Bearer $latestToken") {
                            return response.request.newBuilder()
                                .header("Authorization", "Bearer $latestToken")
                                .build()
                        }

                        val refresh = cachedRefreshToken
                        if (refresh.isNullOrBlank()) {
                            notifySessionExpired()
                            return null
                        }

                        val refreshed = performBlockingTokenRefresh(baseUrl, refresh)
                        if (refreshed != null) {
                            setAuthToken(refreshed.first, refreshed.second)
                            onTokensRefreshed?.invoke(refreshed.first, refreshed.second)
                            return response.request.newBuilder()
                                .header("Authorization", "Bearer ${refreshed.first}")
                                .build()
                        } else {
                            notifySessionExpired()
                            return null
                        }
                    }
                }
            }

            val okHttpClient = baseOkHttpClient.newBuilder()
                .authenticator(tokenAuthenticator)
                .addInterceptor { chain ->
                    val original = chain.request()
                    val requestBuilder = original.newBuilder()
                        .addHeader("Accept", "application/json")
                    deviceId?.let { requestBuilder.header("X-Device-Id", it) }
                    deviceName?.let { requestBuilder.header("X-Device-Name", it) }
                    val token = resolveBearerTokenForPath(original.url.encodedPath)
                    if (!token.isNullOrBlank()) {
                        requestBuilder.header("Authorization", "Bearer $token")
                    }
                    chain.proceed(requestBuilder.build())
                }
                .addInterceptor(sharedLoggingInterceptor)
                .build()

            val created = Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(RoyalClubApiService::class.java)

            cachedBaseUrl = baseUrl
            cachedApiService = created
            created
        }
    }

    private fun performBlockingTokenRefresh(baseUrl: String, refreshToken: String): Pair<String, String>? {
        return try {
            val payload = """{"refreshToken":"${refreshToken.replace("\"", "")}"}"""
                .toRequestBody("application/json; charset=utf-8".toMediaType())

            val request = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/auth/refresh")
                .post(payload)
                .addHeader("Accept", "application/json")
                .apply {
                    cachedToken?.takeIf { it.isNotBlank() }?.let {
                        addHeader("Authorization", "Bearer $it")
                    }
                }
                .build()

            refreshOkHttpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val raw = resp.body?.string() ?: return null
                val parsed = RenflairResponseParser.parseAuthSession(raw)
                if (parsed != null && parsed.accessToken.isNotBlank()) {
                    parsed.accessToken to parsed.refreshToken.ifBlank { refreshToken }
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
