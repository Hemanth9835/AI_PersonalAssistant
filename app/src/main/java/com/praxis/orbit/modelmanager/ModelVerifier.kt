package com.praxis.orbit.modelmanager

import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.util.Locale

sealed interface VerificationResult {
    data class Valid(val sha256: String, val sizeBytes: Long) : VerificationResult
    data object MissingFile : VerificationResult
    data class SizeMismatch(val expectedBytes: Long, val actualBytes: Long) : VerificationResult
    data class HashMismatch(val expectedSha256: String, val actualSha256: String) : VerificationResult
}

/**
 * Streaming SHA-256 and byte-size verifier for downloaded model weights.
 * Uses a fixed 64 KB buffer so large model artifacts never spike heap memory.
 */
class ModelVerifier {

    fun verifyModelFile(
        file: File,
        expectedSizeBytes: Long,
        expectedSha256: String
    ): VerificationResult {
        if (!file.exists() || !file.isFile) {
            return VerificationResult.MissingFile
        }
        val actualSize = file.length()
        if (actualSize != expectedSizeBytes) {
            return VerificationResult.SizeMismatch(
                expectedBytes = expectedSizeBytes,
                actualBytes = actualSize
            )
        }

        val normalizedExpected = expectedSha256.trim().lowercase(Locale.ROOT)
        val actualHash = computeSha256(file)
        if (!actualHash.equals(normalizedExpected, ignoreCase = false)) {
            return VerificationResult.HashMismatch(
                expectedSha256 = normalizedExpected,
                actualSha256 = actualHash
            )
        }
        return VerificationResult.Valid(sha256 = actualHash, sizeBytes = actualSize)
    }

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(BUFFER_SIZE_BYTES)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString(separator = "") { byte ->
            "%02x".format(Locale.ROOT, byte)
        }
    }

    private companion object {
        const val BUFFER_SIZE_BYTES = 64 * 1024
    }
}
