package com.praxis.orbit.intelligence

import com.praxis.orbit.models.ExtractedTask
import com.praxis.orbit.models.TaskActionType
import com.praxis.orbit.models.TaskIntent
import com.praxis.orbit.models.TaskPriority
import com.praxis.orbit.models.TaskResponse
import java.util.Locale

/**
 * Deterministic M1 preview engine implementing [SLMEngine].
 * Parses simple natural-language schedules without inventing missing dates, times, or durations.
 */
class MockSLMEngine : SLMEngine {

    override val engineName: String = "MockSLMEngine v1 (M1 Preview)"
    override val isMock: Boolean = true

    private var initialized = false

    override suspend fun initialize(): Boolean {
        initialized = true
        return true
    }

    override suspend fun extractTasks(userInput: String): TaskResponse {
        val normalized = userInput.trim()
        if (normalized.isBlank()) {
            return TaskResponse(
                intent = TaskIntent.UNKNOWN,
                tasks = emptyList(),
                missingInformation = listOf("Please enter or dictate a task description."),
                requiresClarification = true,
                requiresApproval = true,
                rawInput = userInput
            )
        }

        val clauses = splitClauses(normalized)
        val tasks = clauses.mapNotNull { parseClause(it) }

        if (tasks.isEmpty()) {
            return TaskResponse(
                intent = TaskIntent.UNKNOWN,
                tasks = emptyList(),
                missingInformation = listOf("Could not identify an actionable task or reminder."),
                requiresClarification = true,
                requiresApproval = true,
                rawInput = normalized
            )
        }

        val missing = collectMissingInfo(tasks)
        val intent = if (tasks.all { it.actionType == TaskActionType.ALARM }) {
            TaskIntent.SET_REMINDER
        } else {
            TaskIntent.CREATE_PLAN
        }

        return TaskResponse(
            schemaVersion = "1.0",
            intent = intent,
            tasks = tasks,
            missingInformation = missing,
            requiresClarification = missing.isNotEmpty(),
            requiresApproval = true,
            rawInput = normalized
        )
    }

    override fun release() {
        initialized = false
    }

    private fun splitClauses(text: String): List<String> {
        // Split cleanly on sequential conjunctions or punctuation without breaking inside times.
        val replaced = text
            .replace(Regex("""\s+(?:and\s+then|then)\s+""", RegexOption.IGNORE_CASE), "|")
            .replace(Regex("""\s*[,;]\s*(?:and\s+)?""", RegexOption.IGNORE_CASE), "|")
            .replace(Regex("""\s+and\s+(?=(?:remind|set|attend|revise|practi[cs]e|prepare|study|submit|call|schedule|wake|finish|review|i\s+have|i\s+want|i\s+need)\b)""", RegexOption.IGNORE_CASE), "|")

        return replaced
            .split("|")
            .map { it.trim().trimEnd('.', '!', '?') }
            .filter { it.isNotBlank() }
    }

    private fun parseClause(clause: String): ExtractedTask? {
        val durationMinutes = extractDurationMinutes(clause)
        val startTime = extractStartTime(clause)
        val rawDateText = extractRelativeDate(clause)
        val priority = extractPriority(clause)
        val isReminderOrAlarm = REMINDER_OR_ALARM_REGEX.containsMatchIn(clause)

        val actionType = when {
            isReminderOrAlarm -> TaskActionType.ALARM
            startTime != null || durationMinutes != null -> TaskActionType.CALENDAR_EVENT
            else -> TaskActionType.TASK_ONLY
        }

        val title = cleanTitle(clause)
        if (title.isBlank()) return null

        return ExtractedTask(
            title = title,
            rawDateText = rawDateText,
            startTime = startTime,
            durationMinutes = durationMinutes,
            priority = priority,
            actionType = actionType
        )
    }

    private fun extractDurationMinutes(clause: String): Int? {
        NUMERIC_HOUR_REGEX.find(clause)?.let { match ->
            val hours = match.groupValues[1].toDoubleOrNull() ?: return@let
            return (hours * 60).toInt().takeIf { it > 0 }
        }
        WORD_HOUR_REGEX.find(clause)?.let { match ->
            val word = match.groupValues[1].lowercase(Locale.ROOT)
            val hours = NUMBER_WORDS[word] ?: return@let
            return hours * 60
        }
        NUMERIC_MIN_REGEX.find(clause)?.let { match ->
            val mins = match.groupValues[1].toIntOrNull() ?: return@let
            return mins.takeIf { it > 0 }
        }
        WORD_MIN_REGEX.find(clause)?.let { match ->
            val word = match.groupValues[1].lowercase(Locale.ROOT)
            return NUMBER_WORDS[word]
        }
        return null
    }

    private fun extractStartTime(clause: String): String? {
        val match = TIME_REGEX.find(clause) ?: return null
        var hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: 0
        val meridiem = match.groupValues[3].lowercase(Locale.ROOT)

        if (hour !in 0..23 || minute !in 0..59) return null
        if (meridiem == "pm" && hour in 1..11) hour += 12
        if (meridiem == "am" && hour == 12) hour = 0

        return String.format(Locale.ROOT, "%02d:%02d", hour, minute)
    }

    private fun extractRelativeDate(clause: String): String? {
        return DATE_TOKEN_REGEX.find(clause)?.value?.lowercase(Locale.ROOT)
    }

    private fun extractPriority(clause: String): TaskPriority? {
        val lower = clause.lowercase(Locale.ROOT)
        return when {
            lower.contains("urgent") || lower.contains("high priority") -> TaskPriority.HIGH
            lower.contains("low priority") -> TaskPriority.LOW
            else -> null
        }
    }

    private fun cleanTitle(clause: String): String {
        var title = clause
            .replace(LEADING_FILLER_REGEX, "")
            .replace(NUMERIC_HOUR_REGEX, " ")
            .replace(WORD_HOUR_REGEX, " ")
            .replace(NUMERIC_MIN_REGEX, " ")
            .replace(WORD_MIN_REGEX, " ")
            .replace(TIME_PHRASE_REGEX, " ")
            .replace(DATE_TOKEN_REGEX, " ")
            .replace(Regex("""\b(?:for|at|on|my|a|an)\s*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
            .trim()

        if (title.isBlank()) {
            title = clause.trim()
        }
        return title.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
        }
    }

    private fun collectMissingInfo(tasks: List<ExtractedTask>): List<String> {
        val missing = mutableListOf<String>()
        for (task in tasks) {
            if (task.startTime == null) {
                missing += "Start time for \"${task.title}\""
            }
            if (task.actionType == TaskActionType.CALENDAR_EVENT && task.durationMinutes == null) {
                missing += "Duration for \"${task.title}\""
            }
            if (task.rawDateText == null) {
                missing += "Date for \"${task.title}\" (if not today)"
            }
        }
        return missing.distinct()
    }

    private companion object {
        val NUMBER_WORDS = mapOf(
            "one" to 1,
            "two" to 2,
            "three" to 3,
            "four" to 4,
            "five" to 5,
            "six" to 6,
            "fifteen" to 15,
            "twenty" to 20,
            "thirty" to 30,
            "forty-five" to 45
        )

        val NUMERIC_HOUR_REGEX = Regex("""\bfor\s+(\d+(?:\.\d+)?)\s*(?:hours?|hrs?)\b""", RegexOption.IGNORE_CASE)
        val WORD_HOUR_REGEX = Regex("""\bfor\s+(one|two|three|four|five|six)\s*(?:hours?|hrs?)\b""", RegexOption.IGNORE_CASE)
        val NUMERIC_MIN_REGEX = Regex("""\bfor\s+(\d+)\s*(?:minutes?|mins?)\b""", RegexOption.IGNORE_CASE)
        val WORD_MIN_REGEX = Regex("""\bfor\s+(fifteen|twenty|thirty|forty-five)\s*(?:minutes?|mins?)\b""", RegexOption.IGNORE_CASE)
        val TIME_REGEX = Regex("""\bat\s+(\d{1,2})(?::(\d{2}))?\s*(am|pm)?\b""", RegexOption.IGNORE_CASE)
        val TIME_PHRASE_REGEX = Regex("""\bat\s+\d{1,2}(?::\d{2})?\s*(?:am|pm)?\b""", RegexOption.IGNORE_CASE)
        val DATE_TOKEN_REGEX = Regex(
            """\b(?:today|tomorrow|tonight|monday|tuesday|wednesday|thursday|friday|saturday|sunday)\b""",
            RegexOption.IGNORE_CASE
        )
        val REMINDER_OR_ALARM_REGEX = Regex("""\b(?:remind|reminder|alarm|wake)\b""", RegexOption.IGNORE_CASE)
        val LEADING_FILLER_REGEX = Regex(
            """^(?:i\s+want\s+to|i\s+need\s+to|i\s+have\s+(?:a|an)?|please|can\s+you|remind\s+me\s+to|set\s+(?:an?\s+)?alarm\s+(?:to|for)?)\s+""",
            RegexOption.IGNORE_CASE
        )
    }
}
