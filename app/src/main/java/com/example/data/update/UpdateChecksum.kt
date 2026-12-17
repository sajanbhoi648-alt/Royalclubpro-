package com.example.data.update

import java.io.File
import java.security.MessageDigest

private val SHA256_HEX = Regex("^[0-9a-f]{64}$")

internal fun isValidSha256Hex(value: String): Boolean = SHA256_HEX.matches(value)

internal fun sha256Hex(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(8 * 1024)
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            digest.update(buffer, 0, read)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

internal fun matchesSha256(file: File, expectedSha256: String): Boolean {
    val expected = expectedSha256.trim().lowercase()
    if (!isValidSha256Hex(expected)) return false
    return MessageDigest.isEqual(
        sha256Hex(file).toByteArray(Charsets.US_ASCII),
        expected.toByteArray(Charsets.US_ASCII)
    )
}
