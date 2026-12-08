package com.praxis.orbit.models

enum class TaskPriority {
    LOW,
    MEDIUM,
    HIGH
}

enum class TaskActionType {
    CALENDAR_EVENT,
    ALARM,
    TASK_ONLY
}

enum class TaskIntent {
    CREATE_PLAN,
    SET_REMINDER,
    UNKNOWN
}

/**
 * Canonical flat task item extracted by an SLMEngine.
 * Relative date math and exact timestamp resolution happen deterministically in Kotlin.
 */
data class ExtractedTask(
    val title: String,
    val rawDateText: String? = null,
    val startTime: String? = null,
    val durationMinutes: Int? = null,
    val priority: TaskPriority? = null,
    val actionType: TaskActionType = TaskActionType.TASK_ONLY
)

/**
 * Versioned v1 structured interpretation returned by an SLMEngine.
 * Explicit user approval is always required before any Android action executes.
 */
data class TaskResponse(
    val schemaVersion: String = "1.0",
    val intent: TaskIntent,
    val tasks: List<ExtractedTask>,
    val missingInformation: List<String> = emptyList(),
    val requiresClarification: Boolean = missingInformation.isNotEmpty(),
    val requiresApproval: Boolean = true,
    val rawInput: String = ""
)
