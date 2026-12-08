package com.praxis.orbit.intelligence

import com.praxis.orbit.models.TaskActionType
import com.praxis.orbit.models.TaskIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OutputParserTest {

    @Test
    fun parsesCleanAndThinkWrappedJsonSafely() {
        val raw = """
            <think>quiet thought</think>
            ```json
            {
              "schema_version": "1.0",
              "intent": "create_plan",
              "tasks": [
                {
                  "title": "Practise AI Engineering",
                  "raw_date_text": null,
                  "start_time": null,
                  "duration_minutes": 120,
                  "priority": "high",
                  "action_type": "calendar_event"
                }
              ]
            }
            ```
        """.trimIndent()

        val result = OutputParser.parse(raw, "Practise AI engineering for two hours")
        assertTrue(result is OutputParseResult.Valid)
        val response = (result as OutputParseResult.Valid).response
        assertEquals(TaskIntent.CREATE_PLAN, response.intent)
        assertTrue(response.requiresApproval)
        assertTrue(response.requiresClarification)
        assertEquals(1, response.tasks.size)
        assertNull(response.tasks[0].startTime)
        assertEquals(120, response.tasks[0].durationMinutes)
        assertEquals(TaskActionType.CALENDAR_EVENT, response.tasks[0].actionType)
    }

    @Test
    fun rejectsMalformedOrOutOfBoundsOutput() {
        val invalidTime = """{"intent":"create_plan","tasks":[{"title":"Call","start_time":"25:99","action_type":"calendar_event"}]}"""
        val invalidDuration = """{"intent":"create_plan","tasks":[{"title":"Call","duration_minutes":9999,"action_type":"calendar_event"}]}"""
        val nonJson = "Sure! Here is your plan for today."

        assertTrue(OutputParser.parse(invalidTime, "call") is OutputParseResult.Invalid)
        assertTrue(OutputParser.parse(invalidDuration, "call") is OutputParseResult.Invalid)
        assertTrue(OutputParser.parse(nonJson, "call") is OutputParseResult.Invalid)
    }
}
