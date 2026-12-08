package com.praxis.orbit.intelligence

/**
 * Builds compact canonical v1 3-shot extraction prompts formatted inside a single user turn.
 * Covers Calendar, Alarm, and Unknown routing with strict anti-hallucination rules.
 */
object PromptBuilder {

    const val SCHEMA_VERSION = "1.0"

    fun buildSystemPrompt(): String = ""

    fun buildUserPrompt(
        userInput: String,
        disableThinkingTag: Boolean = false
    ): String {
        val cleaned = userInput.trim()
        val prefix = if (disableThinkingTag) "/no_think\n" else ""
        return """
${prefix}You are Orbit, an on-device Android task parser. Convert the user's request into ONE valid JSON object. Reply ONLY with JSON.
Schema: {"schema_version":"1.0","intent":"create_plan|set_reminder|unknown","tasks":[{"title":"...","raw_date_text":null,"start_time":null,"duration_minutes":null,"priority":null,"action_type":"calendar_event|alarm|task_only"}]}
Rules:
1. Extract ONLY from the user's input. NEVER copy times, dates, or durations from the examples.
2. start_time must be 24-hour "HH:mm" (e.g. 6 PM -> "18:00") or null.
3. Use action_type="alarm" for alarms/wake/reminders; "calendar_event" for meetings/events/study blocks; "task_only" otherwise.
4. If date, start_time, or duration_minutes is not stated, use null.

Examples:
Input: "Set an alarm for 6 PM today"
Output: {"schema_version":"1.0","intent":"set_reminder","tasks":[{"title":"Alarm","raw_date_text":"today","start_time":"18:00","duration_minutes":null,"priority":null,"action_type":"alarm"}]}

Input: "Schedule dentist on 12 December at 15:00 for 45 minutes"
Output: {"schema_version":"1.0","intent":"create_plan","tasks":[{"title":"Dentist","raw_date_text":"12 December","start_time":"15:00","duration_minutes":45,"priority":null,"action_type":"calendar_event"}]}

Input: "Hello how are you"
Output: {"schema_version":"1.0","intent":"unknown","tasks":[]}

Now extract:
Input: "$cleaned"
Output:
        """.trimIndent()
    }
}
