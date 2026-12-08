package com.praxis.orbit.orchestrator

import com.praxis.orbit.data.TaskEntity
import com.praxis.orbit.data.TaskRepository
import com.praxis.orbit.intelligence.DateTimeResolver
import com.praxis.orbit.models.ExtractedTask
import com.praxis.orbit.models.TaskActionType
import com.praxis.orbit.models.TaskResponse
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

enum class ProposalStatus {
    PENDING,
    APPROVED,
    REJECTED,
    EXECUTED
}

data class ProposedTaskAction(
    val index: Int,
    val task: ExtractedTask,
    val resolvedDate: LocalDate?,
    val resolvedStartTime: LocalTime?,
    val missingFields: List<String>,
    val conflicts: List<String>,
    val status: ProposalStatus = ProposalStatus.PENDING,
    val persistedId: Long? = null
) {
    val canLaunchCalendar: Boolean
        get() = task.actionType == TaskActionType.CALENDAR_EVENT &&
            resolvedDate != null &&
            resolvedStartTime != null

    val canLaunchAlarm: Boolean
        get() = task.actionType == TaskActionType.ALARM &&
            resolvedStartTime != null
}

/**
 * Security & execution boundary between untrusted SLM output and Android system actions.
 * Resolves dates deterministically, detects conflicts, and enforces explicit per-task user approval.
 */
class ActionOrchestrator(
    private val repository: TaskRepository? = null,
    private val clockNow: () -> ZonedDateTime = { ZonedDateTime.now(ZoneId.systemDefault()) }
) {

    suspend fun prepareProposals(response: TaskResponse): List<ProposedTaskAction> {
        val now = clockNow()
        val proposals = mutableListOf<ProposedTaskAction>()

        for ((index, task) in response.tasks.withIndex()) {
            val resolved = DateTimeResolver.resolve(
                rawDateText = task.rawDateText,
                startTimeText = task.startTime,
                now = now
            )

            val conflicts = if (resolved.date != null && resolved.startTime != null && repository != null) {
                detectConflicts(
                    date = resolved.date,
                    startTime = resolved.startTime,
                    durationMinutes = task.durationMinutes ?: 30
                )
            } else {
                emptyList()
            }

            proposals += ProposedTaskAction(
                index = index,
                task = task,
                resolvedDate = resolved.date,
                resolvedStartTime = resolved.startTime,
                missingFields = resolved.missingFields,
                conflicts = conflicts
            )
        }
        return proposals
    }

    suspend fun recordDecision(
        proposal: ProposedTaskAction,
        newStatus: ProposalStatus
    ): ProposedTaskAction {
        val repo = repository ?: return proposal.copy(status = newStatus)
        val existingId = proposal.persistedId
        val savedId = if (existingId == null) {
            repo.saveTask(
                TaskEntity(
                    title = proposal.task.title,
                    dateIso = proposal.resolvedDate?.toString(),
                    startTime = proposal.resolvedStartTime?.toString(),
                    durationMinutes = proposal.task.durationMinutes,
                    actionType = proposal.task.actionType.name,
                    status = newStatus.name,
                    createdAtEpochMs = System.currentTimeMillis()
                )
            )
        } else {
            repo.updateTaskStatus(existingId, newStatus.name)
            existingId
        }
        return proposal.copy(status = newStatus, persistedId = savedId)
    }

    private suspend fun detectConflicts(
        date: LocalDate,
        startTime: LocalTime,
        durationMinutes: Int
    ): List<String> {
        val existing = repository?.getCommittedTasksForDate(date.toString()).orEmpty()
        val newStartMin = startTime.toSecondOfDay() / 60
        val newEndMin = newStartMin + durationMinutes.coerceAtLeast(1)

        val conflicts = mutableListOf<String>()
        for (item in existing) {
            val itemStart = item.startTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() } ?: continue
            val itemStartMin = itemStart.toSecondOfDay() / 60
            val itemEndMin = itemStartMin + (item.durationMinutes ?: 30).coerceAtLeast(1)
            if (newStartMin < itemEndMin && itemStartMin < newEndMin) {
                conflicts += "Overlaps with \"${item.title}\" (${item.startTime})"
            }
        }
        return conflicts
    }
}
