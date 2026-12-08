package com.praxis.orbit.execution

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import com.praxis.orbit.orchestrator.ProposedTaskAction

/**
 * Launches Android's system Clock app prefilled with a user-approved alarm.
 * Uses EXTRA_SKIP_UI = false so the user confirms in the system Clock UI.
 */
object AlarmAdapter {

    fun launchSetAlarm(
        context: Context,
        proposal: ProposedTaskAction
    ): ActionExecutionResult {
        val startTime = proposal.resolvedStartTime
            ?: return ActionExecutionResult.Unavailable("Cannot set alarm: start time is missing.")

        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, startTime.hour)
            putExtra(AlarmClock.EXTRA_MINUTES, startTime.minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, proposal.task.title)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            context.startActivity(intent)
            ActionExecutionResult.Launched("Opened Clock for \"${proposal.task.title}\".")
        } catch (_: ActivityNotFoundException) {
            ActionExecutionResult.Unavailable("No Clock app found to handle alarm intents.")
        } catch (se: SecurityException) {
            ActionExecutionResult.Unavailable("Alarm permission denied by system: ${se.message}")
        }
    }
}
