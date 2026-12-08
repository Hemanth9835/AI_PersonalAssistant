package com.praxis.orbit.intelligence

import com.praxis.orbit.modelmanager.ModelStorage
import com.praxis.orbit.models.TaskIntent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class OnDeviceSLMEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun initializeReturnsFalseWhenNoModelIsInstalled() = runTest {
        val engine = OnDeviceSLMEngine(storage = ModelStorage(File(tempFolder.root, "models")))
        assertFalse(engine.initialize())
        assertFalse(engine.isMock)
    }

    @Test
    fun extractTasksReturnsSafeClarificationResponseWhenModelMissing() = runTest {
        val engine = OnDeviceSLMEngine(storage = ModelStorage(File(tempFolder.root, "models")))
        val response = engine.extractTasks("Remind me to call Sam tomorrow")

        assertTrue(response.requiresApproval)
        assertTrue(response.requiresClarification)
        assertTrue(response.tasks.isEmpty())
        assertTrue(response.intent == TaskIntent.UNKNOWN)
    }
}
