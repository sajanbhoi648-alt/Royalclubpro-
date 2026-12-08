package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AdminProfile
import com.example.domain.model.MemberProfile
import com.example.domain.model.MembershipTier
import com.example.domain.model.UserRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

private val Context.royalSecureSessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "royal_club_secure_session"
)

@Serializable
data class PersistedMemberSnapshot(
    val memberId: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val tier: String,
    val memberSince: String,
    val statusLabel: String,
    val securityScore: Int,
    val isEmailVerified: Boolean,
    val isPhoneVerified: Boolean
) {
    fun toDomain(): MemberProfile = MemberProfile(
        memberId = memberId,
        fullName = fullName,
        email = email,
        phone = phone,
        tier = MembershipTier.entries.firstOrNull { it.name == tier } ?: MembershipTier.ROYAL_GOLD,
        memberSince = memberSince,
        statusLabel = statusLabel,
        securityScore = securityScore,
        isEmailVerified = isEmailVerified,
        isPhoneVerified = isPhoneVerified,
        role = UserRole.MEMBER
    )

    companion object {
        fun fromDomain(profile: MemberProfile): PersistedMemberSnapshot = PersistedMemberSnapshot(
            memberId = profile.memberId,
            fullName = profile.fullName,
            email = profile.email,
            phone = profile.phone,
            tier = profile.tier.name,
            memberSince = profile.memberSince,
            statusLabel = profile.statusLabel,
            securityScore = profile.securityScore,
            isEmailVerified = profile.isEmailVerified,
            isPhoneVerified = profile.isPhoneVerified
        )
    }
}

@Serializable
data class PersistedAdminSnapshot(
    val adminId: String,
    val fullName: String,
    val email: String,
    val roleLabel: String,
    val lastLoginAt: String
) {
    fun toDomain(): AdminProfile = AdminProfile(
        adminId = adminId,
        fullName = fullName,
        email = email,
        roleLabel = roleLabel,
        lastLoginAt = lastLoginAt
    )

    companion object {
        fun fromDomain(profile: AdminProfile): PersistedAdminSnapshot = PersistedAdminSnapshot(
            adminId = profile.adminId,
            fullName = profile.fullName,
            email = profile.email,
            roleLabel = profile.roleLabel,
            lastLoginAt = profile.lastLoginAt
        )
    }
}

@Serializable
data class StoredSessionRecord(
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val authProvider: String? = null,
    val sessionUserId: String? = null,
    val member: PersistedMemberSnapshot? = null,
    val adminToken: String? = null,
    val adminProfile: PersistedAdminSnapshot? = null,
    val saltedMpinHash: String? = null,
    val mpinUserId: String? = null,
    val mpinFailedAttempts: Int = 0,
    val mpinLockedOut: Boolean = false
)

sealed interface MpinVerifyOutcome {
    data object Verified : MpinVerifyOutcome
    data object NotConfigured : MpinVerifyOutcome
    data class Invalid(val remainingAttempts: Int) : MpinVerifyOutcome
    data object LockedOut : MpinVerifyOutcome
}

object MpinSecurityHasher {
    const val MAX_FAILED_ATTEMPTS = 5
    private const val SALT_BYTES = 16
    private const val PBKDF2_ITERATIONS = 12_000
    private const val KEY_LENGTH_BITS = 256

    fun hashMpin(mpin: String, userId: String): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val digest = deriveDigest(mpin, userId, salt)
        return "${encodeHex(salt)}:${encodeHex(digest)}"
    }

    fun verifyMpin(mpin: String, userId: String, storedHash: String): Boolean {
        val parts = storedHash.split(":")
        if (parts.size != 2) return false
        val salt = decodeHex(parts[0]) ?: return false
        val expected = decodeHex(parts[1]) ?: return false
        val candidate = deriveDigest(mpin, userId, salt)
        return MessageDigest.isEqual(expected, candidate)
    }

    private fun deriveDigest(mpin: String, userId: String, salt: ByteArray): ByteArray {
        val combinedSalt = salt + userId.toByteArray(Charsets.UTF_8)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val spec = PBEKeySpec(mpin.toCharArray(), combinedSalt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
            factory.generateSecret(spec).encoded
        } catch (_: Exception) {
            val md = MessageDigest.getInstance("SHA-256")
            md.update(combinedSalt)
            md.digest(mpin.toByteArray(Charsets.UTF_8))
        }
    }

    private fun encodeHex(bytes: ByteArray): String =
        bytes.joinToString("") { "%02x".format(it) }

    private fun decodeHex(hex: String): ByteArray? {
        if (hex.length % 2 != 0) return null
        return try {
            ByteArray(hex.length / 2) { i ->
                hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        } catch (_: NumberFormatException) {
            null
        }
    }
}

interface SessionVault {
    suspend fun readSession(): StoredSessionRecord
    suspend fun saveMemberSession(
        accessToken: String,
        refreshToken: String,
        authProvider: String,
        userId: String,
        member: MemberProfile
    )
    suspend fun updateMemberTokens(accessToken: String, refreshToken: String)
    suspend fun saveAdminSession(adminToken: String, adminProfile: AdminProfile)
    suspend fun clearAdminSession()
    suspend fun saveMpinForUser(userId: String, mpin: String)
    suspend fun verifyStoredMpin(userId: String, mpin: String): MpinVerifyOutcome
    suspend fun recordExternalMpinFailure(): MpinVerifyOutcome
    suspend fun resetMpinFailures()
    suspend fun clearMemberSessionOnly()
    suspend fun clearAll()
}

/**
 * Pure Kotlin in-memory vault for JVM unit tests and deterministic verification.
 */
class InMemorySessionVault : SessionVault {
    private var record = StoredSessionRecord()
    private val mutex = Mutex()

    override suspend fun readSession(): StoredSessionRecord = mutex.withLock { record }

    override suspend fun saveMemberSession(
        accessToken: String,
        refreshToken: String,
        authProvider: String,
        userId: String,
        member: MemberProfile
    ) = mutex.withLock {
        record = record.copy(
            accessToken = accessToken,
            refreshToken = refreshToken,
            authProvider = authProvider,
            sessionUserId = userId,
            member = PersistedMemberSnapshot.fromDomain(member),
            mpinFailedAttempts = 0,
            mpinLockedOut = false
        )
    }

    override suspend fun updateMemberTokens(accessToken: String, refreshToken: String) = mutex.withLock {
        record = record.copy(
            accessToken = accessToken,
            refreshToken = refreshToken
        )
    }

    override suspend fun saveAdminSession(adminToken: String, adminProfile: AdminProfile) = mutex.withLock {
        record = record.copy(
            adminToken = adminToken,
            adminProfile = PersistedAdminSnapshot.fromDomain(adminProfile)
        )
    }

    override suspend fun clearAdminSession() = mutex.withLock {
        record = record.copy(adminToken = null, adminProfile = null)
    }

    override suspend fun saveMpinForUser(userId: String, mpin: String) = mutex.withLock {
        record = record.copy(
            saltedMpinHash = MpinSecurityHasher.hashMpin(mpin, userId),
            mpinUserId = userId,
            mpinFailedAttempts = 0,
            mpinLockedOut = false
        )
    }

    override suspend fun verifyStoredMpin(userId: String, mpin: String): MpinVerifyOutcome = mutex.withLock {
        if (record.mpinLockedOut || record.mpinFailedAttempts >= MpinSecurityHasher.MAX_FAILED_ATTEMPTS) {
            return@withLock MpinVerifyOutcome.LockedOut
        }
        val hash = record.saltedMpinHash
        val boundUid = record.mpinUserId
        if (hash.isNullOrBlank() || boundUid != userId) {
            return@withLock MpinVerifyOutcome.NotConfigured
        }
        if (MpinSecurityHasher.verifyMpin(mpin, userId, hash)) {
            record = record.copy(mpinFailedAttempts = 0, mpinLockedOut = false)
            MpinVerifyOutcome.Verified
        } else {
            val nextFailures = record.mpinFailedAttempts + 1
            val locked = nextFailures >= MpinSecurityHasher.MAX_FAILED_ATTEMPTS
            record = if (locked) {
                record.copy(
                    accessToken = null,
                    refreshToken = null,
                    saltedMpinHash = null,
                    mpinFailedAttempts = nextFailures,
                    mpinLockedOut = true
                )
            } else {
                record.copy(mpinFailedAttempts = nextFailures, mpinLockedOut = false)
            }
            if (locked) {
                MpinVerifyOutcome.LockedOut
            } else {
                MpinVerifyOutcome.Invalid(MpinSecurityHasher.MAX_FAILED_ATTEMPTS - nextFailures)
            }
        }
    }

    override suspend fun recordExternalMpinFailure(): MpinVerifyOutcome = mutex.withLock {
        val nextFailures = record.mpinFailedAttempts + 1
        val locked = nextFailures >= MpinSecurityHasher.MAX_FAILED_ATTEMPTS
        record = if (locked) {
            record.copy(
                accessToken = null,
                refreshToken = null,
                saltedMpinHash = null,
                mpinFailedAttempts = nextFailures,
                mpinLockedOut = true
            )
        } else {
            record.copy(mpinFailedAttempts = nextFailures, mpinLockedOut = false)
        }
        if (locked) {
            MpinVerifyOutcome.LockedOut
        } else {
            MpinVerifyOutcome.Invalid(MpinSecurityHasher.MAX_FAILED_ATTEMPTS - nextFailures)
        }
    }

    override suspend fun resetMpinFailures() = mutex.withLock {
        record = record.copy(mpinFailedAttempts = 0, mpinLockedOut = false)
    }

    override suspend fun clearMemberSessionOnly() = mutex.withLock {
        record = record.copy(
            accessToken = null,
            refreshToken = null,
            authProvider = null,
            sessionUserId = null,
            member = null,
            saltedMpinHash = null,
            mpinUserId = null,
            mpinFailedAttempts = 0,
            mpinLockedOut = false
        )
    }

    override suspend fun clearAll() = mutex.withLock {
        record = StoredSessionRecord()
    }
}

/**
 * Android Keystore (AES-256-GCM) encrypted DataStore-backed session vault.
 * Keeps auth tokens, admin tokens, and salted MPIN hashes encrypted at rest.
 */
class AndroidKeystoreSessionVault(private val context: Context) : SessionVault {

    private val mutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    @Volatile
    private var cachedRecord: StoredSessionRecord? = null

    private object Keys {
        val ENCRYPTED_SESSION = stringPreferencesKey("encrypted_session_blob")
    }

    override suspend fun readSession(): StoredSessionRecord = mutex.withLock {
        readSessionLocked()
    }

    override suspend fun saveMemberSession(
        accessToken: String,
        refreshToken: String,
        authProvider: String,
        userId: String,
        member: MemberProfile
    ) {
        updateSession { current ->
            current.copy(
                accessToken = accessToken,
                refreshToken = refreshToken,
                authProvider = authProvider,
                sessionUserId = userId,
                member = PersistedMemberSnapshot.fromDomain(member),
                mpinFailedAttempts = 0,
                mpinLockedOut = false
            )
        }
    }

    override suspend fun updateMemberTokens(accessToken: String, refreshToken: String) {
        updateSession { current ->
            current.copy(
                accessToken = accessToken,
                refreshToken = refreshToken
            )
        }
    }

    override suspend fun saveAdminSession(adminToken: String, adminProfile: AdminProfile) {
        updateSession { current ->
            current.copy(
                adminToken = adminToken,
                adminProfile = PersistedAdminSnapshot.fromDomain(adminProfile)
            )
        }
    }

    override suspend fun clearAdminSession() {
        updateSession { current ->
            current.copy(adminToken = null, adminProfile = null)
        }
    }

    override suspend fun saveMpinForUser(userId: String, mpin: String) {
        val saltedHash = withContext(Dispatchers.Default) {
            MpinSecurityHasher.hashMpin(mpin, userId)
        }
        updateSession { current ->
            current.copy(
                saltedMpinHash = saltedHash,
                mpinUserId = userId,
                mpinFailedAttempts = 0,
                mpinLockedOut = false
            )
        }
    }

    override suspend fun verifyStoredMpin(userId: String, mpin: String): MpinVerifyOutcome = mutex.withLock {
        val current = readSessionLocked()
        if (current.mpinLockedOut || current.mpinFailedAttempts >= MpinSecurityHasher.MAX_FAILED_ATTEMPTS) {
            return@withLock MpinVerifyOutcome.LockedOut
        }
        val hash = current.saltedMpinHash
        val boundUid = current.mpinUserId
        if (hash.isNullOrBlank() || boundUid != userId) {
            return@withLock MpinVerifyOutcome.NotConfigured
        }
        val verified = withContext(Dispatchers.Default) {
            MpinSecurityHasher.verifyMpin(mpin, userId, hash)
        }
        if (verified) {
            writeSessionLocked(current.copy(mpinFailedAttempts = 0, mpinLockedOut = false))
            MpinVerifyOutcome.Verified
        } else {
            val nextFailures = current.mpinFailedAttempts + 1
            val locked = nextFailures >= MpinSecurityHasher.MAX_FAILED_ATTEMPTS
            val updated = if (locked) {
                current.copy(
                    accessToken = null,
                    refreshToken = null,
                    saltedMpinHash = null,
                    mpinFailedAttempts = nextFailures,
                    mpinLockedOut = true
                )
            } else {
                current.copy(mpinFailedAttempts = nextFailures, mpinLockedOut = false)
            }
            writeSessionLocked(updated)
            if (locked) {
                MpinVerifyOutcome.LockedOut
            } else {
                MpinVerifyOutcome.Invalid(MpinSecurityHasher.MAX_FAILED_ATTEMPTS - nextFailures)
            }
        }
    }

    override suspend fun recordExternalMpinFailure(): MpinVerifyOutcome = mutex.withLock {
        val current = readSessionLocked()
        val nextFailures = current.mpinFailedAttempts + 1
        val locked = nextFailures >= MpinSecurityHasher.MAX_FAILED_ATTEMPTS
        val updated = if (locked) {
            current.copy(
                accessToken = null,
                refreshToken = null,
                saltedMpinHash = null,
                mpinFailedAttempts = nextFailures,
                mpinLockedOut = true
            )
        } else {
            current.copy(mpinFailedAttempts = nextFailures, mpinLockedOut = false)
        }
        writeSessionLocked(updated)
        if (locked) {
            MpinVerifyOutcome.LockedOut
        } else {
            MpinVerifyOutcome.Invalid(MpinSecurityHasher.MAX_FAILED_ATTEMPTS - nextFailures)
        }
    }

    override suspend fun resetMpinFailures() {
        updateSession { current ->
            current.copy(mpinFailedAttempts = 0, mpinLockedOut = false)
        }
    }

    override suspend fun clearMemberSessionOnly() {
        updateSession { current ->
            current.copy(
                accessToken = null,
                refreshToken = null,
                authProvider = null,
                sessionUserId = null,
                member = null,
                saltedMpinHash = null,
                mpinUserId = null,
                mpinFailedAttempts = 0,
                mpinLockedOut = false
            )
        }
    }

    override suspend fun clearAll() {
        mutex.withLock {
            cachedRecord = StoredSessionRecord()
            withContext(Dispatchers.IO) {
                try {
                    context.royalSecureSessionDataStore.edit { it.clear() }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    Log.w(TAG, "Secure session clearAll failed: ${t.message}")
                }
            }
        }
    }

    private suspend fun updateSession(transform: (StoredSessionRecord) -> StoredSessionRecord) {
        mutex.withLock {
            val current = readSessionLocked()
            val updated = transform(current)
            writeSessionLocked(updated)
        }
    }

    private suspend fun readSessionLocked(): StoredSessionRecord {
        cachedRecord?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val encrypted = context.royalSecureSessionDataStore.data.first()[Keys.ENCRYPTED_SESSION]
                val decoded = if (encrypted == null) {
                    StoredSessionRecord()
                } else {
                    val plain = decrypt(encrypted)
                    json.decodeFromString<StoredSessionRecord>(plain)
                }
                cachedRecord = decoded
                decoded
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w(TAG, "Secure session read failed, returning empty session: ${t.message}")
                StoredSessionRecord()
            }
        }
    }

    private suspend fun writeSessionLocked(record: StoredSessionRecord) {
        cachedRecord = record
        withContext(Dispatchers.IO) {
            try {
                val plain = json.encodeToString(record)
                val encrypted = encrypt(plain)
                context.royalSecureSessionDataStore.edit { prefs ->
                    prefs[Keys.ENCRYPTED_SESSION] = encrypted
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w(TAG, "Secure session write failed: ${t.message}")
            }
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            KEYSTORE_PROVIDER
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val dataB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
        return "$ivB64:$dataB64"
    }

    private fun decrypt(payload: String): String {
        val parts = payload.split(":")
        require(parts.size == 2) { "Corrupted encrypted session blob" }
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        val plainBytes = cipher.doFinal(cipherBytes)
        return String(plainBytes, Charsets.UTF_8)
    }

    private companion object {
        const val TAG = "SecureSessionVault"
        const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        const val KEY_ALIAS = "royal_club_pro_session_aes_gcm_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
