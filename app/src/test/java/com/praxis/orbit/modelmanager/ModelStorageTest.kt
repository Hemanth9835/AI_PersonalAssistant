package com.praxis.orbit.modelmanager

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ModelStorageTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun manifest(version: String = "1.0.0", fileName: String = "orbit.gguf", size: Long = 16L) =
        ModelManifest(
            modelId = "orbit-test",
            displayName = "Orbit Test",
            version = version,
            runtime = "llama.cpp",
            format = "gguf",
            fileName = fileName,
            downloadUrl = "https://example.org/$fileName",
            sizeBytes = size,
            sha256 = "a".repeat(64),
            minimumAppVersion = "0.1.0"
        )

    @Test
    fun atomicInstallMovesPartialToActiveAndWritesMetadata() {
        val storage = ModelStorage(File(tempFolder.root, "models"))
        val m = manifest(size = 12L)
        val partial = storage.preparePartialFileForManifest(m)
        partial.writeBytes("123456789012".toByteArray())

        val result = storage.installVerifiedModelAtomically(partial, m)

        assertTrue(result.isSuccess)
        assertFalse(partial.exists())
        val activeFile = storage.getActiveModelFile(m)
        assertNotNull(activeFile)
        assertEquals(12L, activeFile?.length())
        assertEquals("1.0.0", storage.readInstalledManifest()?.version)
    }

    @Test
    fun preservesMatchingPartialAndWipesStaleVersionPartial() {
        val storage = ModelStorage(File(tempFolder.root, "models"))
        val v1 = manifest(version = "1.0.0", size = 100L)
        val p1 = storage.preparePartialFileForManifest(v1)
        p1.writeBytes(ByteArray(40) { 1 })

        // Same version -> preserved for resume
        val p1Again = storage.preparePartialFileForManifest(v1)
        assertEquals(40L, p1Again.length())

        // Different version -> wiped cleanly
        val v2 = manifest(version = "1.1.0", size = 100L)
        val p2 = storage.preparePartialFileForManifest(v2)
        assertEquals(0L, p2.length())
    }

    @Test
    fun detectsInsufficientStorageRespectingSafetyMargin() {
        val lowSpaceStorage = ModelStorage(
            rootDir = File(tempFolder.root, "models"),
            freeSpaceProvider = { 100L * 1024L * 1024L }
        )

        // 50 MB + 64 MB safety margin = 114 MB > 100 MB free
        assertFalse(lowSpaceStorage.hasSufficientStorage(50L * 1024L * 1024L))
        // 20 MB + 64 MB safety margin = 84 MB <= 100 MB free
        assertTrue(lowSpaceStorage.hasSufficientStorage(20L * 1024L * 1024L))
    }

    @Test
    fun deleteInstalledModelRemovesActiveWeightsAndMetadata() {
        val storage = ModelStorage(File(tempFolder.root, "models"))
        val m = manifest(size = 5L)
        val partial = storage.preparePartialFileForManifest(m)
        partial.writeBytes("hello".toByteArray())
        storage.installVerifiedModelAtomically(partial, m).getOrThrow()

        assertTrue(storage.deleteInstalledModel())
        assertNull(storage.readInstalledManifest())
        assertNull(storage.getActiveModelFile(m))
    }
}
