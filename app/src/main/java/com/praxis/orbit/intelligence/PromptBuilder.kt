package com.praxis.orbit.intelligence

/**
 * Builds compact canonical v1 1-shot extraction prompts formatted inside a single user turn.
 * Keeping instructions + 1 example inside the user prompt ensures uniform behavior across
 * Gemma 3 (which has no dedicated system role), FunctionGemma, Qwen3, and Qwen2.5.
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
${prefix}Extract personal tasks as ONE valid JSON object. Reply ONLY with JSON.
Allowed intent: "create_plan", "set_reminder", "unknown".
Allowed action_type: "calendar_event", "alarm", "task_only".
Allowed priority: "low", "medium", "high", or null.
Never invent missing dates, start_time (24h HH:mm), or duration_minutes (integer). Use null if missing. For questions, chat, or unsupported requests, return intent="unknown" and tasks=[].

Example:
Input: "Practise AI engineering for 2 hours and remind me to call Sam tomorrow at 09:00"
Output: {"schema_version":"1.0","intent":"create_plan","tasks":[{"title":"Practise AI engineering","raw_date_text":null,"start_time":null,"duration_minutes":120,"priority":null,"action_type":"calendar_event"},{"title":"Call Sam","raw_date_text":"tomorrow","start_time":"09:00","duration_minutes":null,"priority":null,"action_type":"alarm"}]}

Now extract:
Input: "$cleaned"
Output:
        """.trimIndent()
    }
}
