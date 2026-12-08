package com.praxis.orbit.modelmanager

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.MessageDigest

class ModelVerifierTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val verifier = ModelVerifier()

    private fun sha256Hex(bytes: ByteArray): String {
        return MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
    }

    @Test
    fun passesWhenSizeAndSha256Match() {
        val payload = "Orbit on-device weight bytes v1".repeat(200).toByteArray()
        val file = tempFolder.newFile("model.partial")
        file.writeBytes(payload)

        val result = verifier.verifyModelFile(
            file = file,
            expectedSizeBytes = payload.size.toLong(),
            expectedSha256 = sha256Hex(payload).uppercase()
        )

        assertTrue(result is VerificationResult.Valid)
        assertEquals(sha256Hex(payload), (result as VerificationResult.Valid).sha256)
    }

    @Test
    fun rejectsIncompleteFileSizeMismatch() {
        val payload = ByteArray(512) { 7 }
        val file = tempFolder.newFile("incomplete.partial")
        file.writeBytes(payload.copyOf(256))

        val result = verifier.verifyModelFile(
            file = file,
            expectedSizeBytes = 512L,
            expectedSha256 = sha256Hex(payload)
        )

        assertTrue(result is VerificationResult.SizeMismatch)
    }

    @Test
    fun rejectsSingleBitCorruptedFile() {
        val payload = ByteArray(512) { 9 }
        val corrupted = payload.clone().apply { this[123] = 99 }
        val file = tempFolder.newFile("corrupt.partial")
        file.writeBytes(corrupted)

        val result = verifier.verifyModelFile(
            file = file,
            expectedSizeBytes = 512L,
            expectedSha256 = sha256Hex(payload)
        )

        assertTrue(result is VerificationResult.HashMismatch)
    }

    @Test
    fun detectsMissingFile() {
        val missing = File(tempFolder.root, "does_not_exist.partial")
        val result = verifier.verifyModelFile(missing, 100L, "0".repeat(64))
        assertTrue(result is VerificationResult.MissingFile)
    }
}
