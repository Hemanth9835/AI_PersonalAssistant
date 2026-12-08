package com.praxis.orbit.execution

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import com.praxis.orbit.orchestrator.ProposedTaskAction
import java.time.ZoneId

sealed interface ActionExecutionResult {
    data class Launched(val message: String) : ActionExecutionResult
    data class Unavailable(val reason: String) : ActionExecutionResult
}

/**
 * Launches Android's system Calendar insertion UI prefilled with user-approved event details.
 * Requires zero direct READ_CALENDAR / WRITE_CALENDAR permissions.
 */
object CalendarAdapter {

    fun launchInsertEvent(
        context: Context,
        proposal: ProposedTaskAction,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ActionExecutionResult {
        val date = proposal.resolvedDate
            ?: return ActionExecutionResult.Unavailable("Cannot add to Calendar: date is missing.")
        val startTime = proposal.resolvedStartTime

        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, proposal.task.title)
            if (startTime != null) {
                val startMillis = date.atTime(startTime).atZone(zoneId).toInstant().toEpochMilli()
                val durationMin = (proposal.task.durationMinutes ?: 30).coerceAtLeast(1)
                val endMillis = startMillis + durationMin * 60_000L
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
            } else {
                val startMillis = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
                putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            context.startActivity(intent)
            ActionExecutionResult.Launched("Opened Calendar for \"${proposal.task.title}\".")
        } catch (_: ActivityNotFoundException) {
            ActionExecutionResult.Unavailable("No Calendar app found on this device.")
        } catch (se: SecurityException) {
            ActionExecutionResult.Unavailable("Calendar action denied by system: ${se.message}")
        }
    }
}
