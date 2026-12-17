package com.example

import com.example.data.update.isValidSha256Hex
import com.example.data.update.matchesSha256
import com.example.data.update.sha256Hex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class AppUpdateChecksumTest {

    @Test
    fun sha256MatchesKnownValueForAbc() {
        val file = File.createTempFile("apk-checksum-test", ".bin")
        try {
            file.writeText("abc")
            assertEquals(
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                sha256Hex(file)
            )
            assertTrue(
                matchesSha256(
                    file,
                    "BA7816BF8F01CFEA414140DE5DAE2223B00361A396177A9CB410FF61F20015AD"
                )
            )
        } finally {
            file.delete()
        }
    }

    @Test
    fun sha256ReadsBinaryBytesWithoutTextConversion() {
        val file = File.createTempFile("apk-checksum-binary", ".bin")
        try {
            // Larger than the 8 KB read buffer, with zero and high-bit bytes.
            val bytes = ByteArray(20_000) { index -> (index * 37 + 11).toByte() } + byteArrayOf(0, -1, 127, -128)
            file.writeBytes(bytes)
            val expected = MessageDigest.getInstance("SHA-256")
                .digest(bytes)
                .joinToString("") { "%02x".format(it) }
            val wrong = expected.dropLast(1) + if (expected.last() == '0') '1' else '0'
            assertEquals(expected, sha256Hex(file))
            assertTrue(matchesSha256(file, expected))
            assertFalse(matchesSha256(file, wrong))
        } finally {
            file.delete()
        }
    }

    @Test
    fun sha256RejectsWrongAndMissingChecksum() {
        val file = File.createTempFile("apk-checksum-test", ".bin")
        try {
            file.writeText("abc")
            assertFalse(matchesSha256(file, "0".repeat(64)))
            assertFalse(matchesSha256(file, ""))
            assertFalse(isValidSha256Hex("abc"))
            assertFalse(isValidSha256Hex("z".repeat(64)))
        } finally {
            file.delete()
        }
    }
}
