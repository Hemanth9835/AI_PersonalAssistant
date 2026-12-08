package com.praxis.orbit.modelmanager

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelManifestTest {

    private fun validManifest(
        fileName: String = "model-q4.litertlm",
        downloadUrl: String = "https://example.org/models/model-q4.litertlm",
        sizeBytes: Long = 1024L,
        sha256: String = "a".repeat(64),
        minimumAppVersion: String = "0.1.0"
    ) = ModelManifest(
        modelId = "orbit-test-slm",
        displayName = "Orbit Test SLM",
        version = "1.0.0",
        runtime = "litert-lm",
        format = "litertlm",
        fileName = fileName,
        downloadUrl = downloadUrl,
        sizeBytes = sizeBytes,
        sha256 = sha256,
        minimumAppVersion = minimumAppVersion
    )

    @Test
    fun roundTripsJsonAndValidatesCorrectManifest() {
        val original = validManifest()
        val parsed = ModelManifest.fromJson(original.toJson()).getOrThrow()

        assertEquals(original, parsed)
        val result = ModelManifestValidator.validate(parsed, currentAppVersion = "0.1.0-m2")
        assertTrue(result is ManifestValidationResult.Valid)
    }

    @Test
    fun rejectsCleartextHttpUrl() {
        val manifest = validManifest(downloadUrl = "http://example.org/model.bin")
        val result = ModelManifestValidator.validate(manifest, currentAppVersion = "0.1.0-m2")
        assertTrue(result is ManifestValidationResult.Invalid)
    }

    @Test
    fun rejectsPathTraversalFileName() {
        val traversal = validManifest(fileName = "../evil.bin")
        val nested = validManifest(fileName = "dir/model.bin")
        assertTrue(ModelManifestValidator.validate(traversal, "0.1.0-m2") is ManifestValidationResult.Invalid)
        assertTrue(ModelManifestValidator.validate(nested, "0.1.0-m2") is ManifestValidationResult.Invalid)
    }

    @Test
    fun rejectsInvalidSha256AndZeroSize() {
        val badHash = validManifest(sha256 = "not-a-valid-sha")
        val zeroSize = validManifest(sizeBytes = 0L)
        assertTrue(ModelManifestValidator.validate(badHash, "0.1.0-m2") is ManifestValidationResult.Invalid)
        assertTrue(ModelManifestValidator.validate(zeroSize, "0.1.0-m2") is ManifestValidationResult.Invalid)
    }

    @Test
    fun rejectsHigherMinimumAppVersion() {
        val newerAppRequired = validManifest(minimumAppVersion = "1.2.0")
        val result = ModelManifestValidator.validate(newerAppRequired, currentAppVersion = "0.1.0-m2")
        assertTrue(result is ManifestValidationResult.Invalid)
    }
}
