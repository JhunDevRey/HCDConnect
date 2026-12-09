package com.hcdc.hcdconnect.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.hcdc.hcdconnect.data.repository.AuthRepository
import com.hcdc.hcdconnect.data.repository.CampusEventRepository

/**
 * Wakes at least every [EventReminderScheduler.CHECK_INTERVAL_MILLIS] before an event the
 * user is going to, and shows the reminder when it's due. Each time it rereads the event,
 * so nothing is shown if it was deleted or cancelled, has started, or the user cancelled
 * their RSVP, and a move to an earlier or later time is followed.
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

        // The event may have been moved while the app was closed, so go by its current time.
        when (val action = EventReminderScheduler.decideWhenFiring(start, System.currentTimeMillis())) {
            ReminderAction.Show -> ReminderNotifications.show(applicationContext, event)
            is ReminderAction.CheckAgain ->
                EventReminderScheduler.rescheduleFromWorker(applicationContext, eventId, action.delayMillis)
            ReminderAction.Skip -> Unit
        }
        return Result.success()
    }

    companion object {
        const val KEY_EVENT_ID = "eventId"
    }
}
