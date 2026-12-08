package com.praxis.orbit.intelligence

import com.praxis.orbit.models.TaskActionType
import com.praxis.orbit.models.TaskIntent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MockSLMEngineTest {

    private val engine = MockSLMEngine()

    @Test
    fun initializeReturnsTrueAndIdentifiesAsMock() = runTest {
        assertTrue(engine.initialize())
        assertTrue(engine.isMock)
    }

    @Test
    fun extractsMultiTaskPromptWithoutInventingMissingFields() = runTest {
        val response = engine.extractTasks(
            "I want to practise AI engineering for two hours and then I have a meeting at 12"
        )

        assertEquals("1.0", response.schemaVersion)
        assertEquals(TaskIntent.CREATE_PLAN, response.intent)
        assertTrue(response.requiresApproval)
        assertTrue(response.requiresClarification)
        assertEquals(2, response.tasks.size)

        val studyTask = response.tasks[0]
        assertEquals(120, studyTask.durationMinutes)
        assertNull(studyTask.startTime)
        assertEquals(TaskActionType.CALENDAR_EVENT, studyTask.actionType)

        val meetingTask = response.tasks[1]
        assertEquals("12:00", meetingTask.startTime)
        assertNull(meetingTask.durationMinutes)
        assertEquals(TaskActionType.CALENDAR_EVENT, meetingTask.actionType)

        assertTrue(response.missingInformation.any { it.contains("Start time") })
        assertTrue(response.missingInformation.any { it.contains("Duration") })
    }

    @Test
    fun classifiesReminderWithRelativeDateAsAlarm() = runTest {
        val response = engine.extractTasks("Remind me to submit my assignment tomorrow")

        assertEquals(TaskIntent.SET_REMINDER, response.intent)
        assertEquals(1, response.tasks.size)
        assertEquals(TaskActionType.ALARM, response.tasks[0].actionType)
        assertEquals("tomorrow", response.tasks[0].rawDateText)
        assertNull(response.tasks[0].startTime)
        assertTrue(response.requiresClarification)
    }

    @Test
    fun handlesBlankPromptSafely() = runTest {
        val response = engine.extractTasks("   ")

        assertEquals(TaskIntent.UNKNOWN, response.intent)
        assertTrue(response.tasks.isEmpty())
        assertTrue(response.requiresClarification)
        assertTrue(response.requiresApproval)
    }
}
