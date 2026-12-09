package com.hcdc.hcdconnect.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.hcdc.hcdconnect.data.repository.AuthRepository
import com.hcdc.hcdconnect.data.repository.CampusEventRepository

/**
 * Fires shortly before an event. Rechecks the event first, so nothing is shown if it was
 * deleted or cancelled, moved into the past, or the user cancelled their RSVP since the
 * reminder was scheduled. If the event was moved later, the reminder is rescheduled for
 * the new time instead of showing early.
 */
class EventReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val eventId = inputData.getString(KEY_EVENT_ID) ?: return Result.success()
        val userId = AuthRepository().currentUser?.uid ?: return Result.success()

        val event = CampusEventRepository().getEvent(eventId).getOrElse {
            // Deleted events are skipped. Other failures (e.g. offline with nothing cached)
            // are retried, since the reminder is still wanted.
            return if (it is NoSuchElementException) Result.success() else Result.retry()
        }
        val start = event.date?.toDate()?.time ?: return Result.success()
        if (!event.isGoing(userId) || !event.acceptsRsvps()) return Result.success()

        // The event may have been moved since this reminder was scheduled, while the app
        // was closed. If it's now later, fire again closer to the new time instead.
        when (val action = EventReminderScheduler.decideWhenFiring(start, System.currentTimeMillis())) {
            ReminderAction.Show -> ReminderNotifications.show(applicationContext, event)
            is ReminderAction.Reschedule ->
                EventReminderScheduler.rescheduleFromWorker(applicationContext, eventId, action.delayMillis)
            ReminderAction.Skip -> Unit
        }
        return Result.success()
    }

    companion object {
        const val KEY_EVENT_ID = "eventId"
    }
}
