package com.hcdc.hcdconnect.reminders

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.hcdc.hcdconnect.data.model.CampusEvent
import java.util.concurrent.TimeUnit

/**
 * Schedules a local notification [LEAD_TIME_MILLIS] before events the user RSVP'd to.
 * There is one unique WorkManager job per event, so rescheduling replaces the old one.
 *
 * The event can be moved while the app is closed, so the job doesn't sleep all the way to
 * the reminder time. It wakes at least every [CHECK_INTERVAL_MILLIS], rereads the event and
 * either shows the reminder or sets the next wake-up (see [EventReminderWorker]).
 */
object EventReminderScheduler {

    /** How long before an event starts the reminder fires. */
    const val LEAD_TIME_MILLIS: Long = 60 * 60 * 1000L

    /**
     * The longest the job sleeps between checks of the event. An event moved earlier is
     * noticed within this time. Each check is one Firestore read.
     */
    const val CHECK_INTERVAL_MILLIS: Long = 6 * 60 * 60 * 1000L

    /** How much earlier than planned a reminder may still be shown, rather than rescheduled. */
    const val EARLY_TOLERANCE_MILLIS: Long = 5 * 60 * 1000L

    /**
     * Brings the reminder for [event] in line with its current state: scheduled if [userId]
     * is going and the event still accepts RSVPs, cancelled otherwise.
     */
    fun sync(context: Context, event: CampusEvent, userId: String?, nowMillis: Long = System.currentTimeMillis()) {
        if (event.eventId.isBlank()) return
        val start = event.date?.toDate()?.time
        if (start == null || !event.isGoing(userId) || !event.acceptsRsvps()) {
            cancel(context, event.eventId)
            return
        }
        // Too close to the start for a reminder. Keep any already-scheduled one rather than
        // cancelling it, so a reminder that's about to fire still does.
        val delay = nextWakeDelayMillis(start, nowMillis) ?: return
        enqueue(context, event.eventId, delay, ExistingWorkPolicy.REPLACE)
    }

    /**
     * Called by [EventReminderWorker] to set its next wake-up. The worker is still running
     * under this event's unique name, so the new job is appended to it rather than replacing
     * it, which would cancel the worker mid-run. It starts once the worker finishes.
     */
    fun rescheduleFromWorker(context: Context, eventId: String, delayMillis: Long) {
        enqueue(context, eventId, delayMillis, ExistingWorkPolicy.APPEND_OR_REPLACE)
    }

    private fun enqueue(context: Context, eventId: String, delayMillis: Long, policy: ExistingWorkPolicy) {
        val request = OneTimeWorkRequestBuilder<EventReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(EventReminderWorker.KEY_EVENT_ID to eventId))
            .addTag(TAG)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(workName(eventId), policy, request)
    }

    fun syncAll(context: Context, events: List<CampusEvent>, userId: String?) {
        events.forEach { sync(context, it, userId) }
    }

    fun cancel(context: Context, eventId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(eventId))
    }

    /** Cancels every reminder, e.g. when the user signs out. */
    fun cancelAll(context: Context) {
        WorkManager.getInstance(context).cancelAllWorkByTag(TAG)
    }

    /** Milliseconds until the reminder should fire, or null if that moment has passed. */
    fun reminderDelayMillis(startMillis: Long, nowMillis: Long): Long? {
        val delay = startMillis - LEAD_TIME_MILLIS - nowMillis
        return delay.takeIf { it > 0 }
    }

    /**
     * Milliseconds until the job should next wake: at the reminder time, or sooner to check
     * the event again if that's more than [CHECK_INTERVAL_MILLIS] away. Null if the reminder
     * time has passed.
     */
    fun nextWakeDelayMillis(startMillis: Long, nowMillis: Long): Long? =
        reminderDelayMillis(startMillis, nowMillis)?.coerceAtMost(CHECK_INTERVAL_MILLIS)

    /**
     * What the job should do when it wakes, given the event's current start time. The event
     * may have been moved, earlier or later, since the job was scheduled.
     */
    fun decideWhenFiring(startMillis: Long, nowMillis: Long): ReminderAction {
        if (startMillis <= nowMillis) return ReminderAction.Skip
        val delay = reminderDelayMillis(startMillis, nowMillis)
        // Within a few minutes of the reminder time, or past it with the event still to
        // come (it was moved earlier): show it now. A late reminder beats none.
        if (delay == null || delay <= EARLY_TOLERANCE_MILLIS) return ReminderAction.Show
        return ReminderAction.CheckAgain(delay.coerceAtMost(CHECK_INTERVAL_MILLIS))
    }

    private fun workName(eventId: String) = "event-reminder-$eventId"

    private const val TAG = "event-reminder"
}

/** See [EventReminderScheduler.decideWhenFiring]. */
sealed interface ReminderAction {
    /** It's time for the reminder: notify now. */
    data object Show : ReminderAction

    /** Too early for the reminder: wake again after [delayMillis] and recheck the event. */
    data class CheckAgain(val delayMillis: Long) : ReminderAction

    /** The event has already started: too late for a reminder. */
    data object Skip : ReminderAction
}
