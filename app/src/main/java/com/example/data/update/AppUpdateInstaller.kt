package com.example.data.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Downloads the admin panel APK and opens the phone installer, so the update
 * happens inside the app instead of a browser link.
 */
object AppUpdateInstaller {

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .build()
    }

    suspend fun downloadAndInstall(
        context: Context,
        url: String,
        expectedSha256: String
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (url.isBlank()) error("Update link is empty.")
                val parsedUrl = url.trim().toHttpUrlOrNull() ?: error("Update link is invalid.")
                if (!parsedUrl.isHttps) error("Update link must use HTTPS.")
                val expectedHash = expectedSha256.trim().lowercase()
                if (!isValidSha256Hex(expectedHash)) {
                    error("Update checksum is missing or invalid.")
                }
                val dir = File(context.cacheDir, "updates").apply { mkdirs() }
                dir.listFiles()?.forEach { stale -> stale.delete() }
                val target = File(dir, "royalclub-update.apk")
                val request = Request.Builder()
                    .url(parsedUrl)
                    .header("Accept", "application/vnd.android.package-archive")
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) error("Download failed (${response.code}).")
                    val body = response.body ?: error("Download failed.")
                    body.byteStream().use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                }
                if (target.length() <= 0L) error("The downloaded file is empty.")
                if (!matchesSha256(target, expectedHash)) {
                    target.delete()
                    error("Update checksum mismatch. The download was discarded.")
                }
                withContext(Dispatchers.Main) { openInstaller(context, target) }
            }
        }

    private fun openInstaller(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apk
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
