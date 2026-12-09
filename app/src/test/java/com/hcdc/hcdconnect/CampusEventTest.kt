package com.hcdc.hcdconnect

import com.google.firebase.Timestamp
import com.hcdc.hcdconnect.data.model.CampusEvent
import com.hcdc.hcdconnect.data.model.EventStatus
import com.hcdc.hcdconnect.reminders.EventReminderScheduler
import com.hcdc.hcdconnect.reminders.ReminderAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class CampusEventTest {

    private val now = Date(1_800_000_000_000L)
    private val hour = 60 * 60 * 1000L
    private val minute = 60 * 1000L

    private fun eventAt(offsetMillis: Long, status: EventStatus = EventStatus.UPCOMING, attendees: List<String> = emptyList()) =
        CampusEvent(
            eventId = "e1",
            title = "Club Fair",
            date = Timestamp(Date(now.time + offsetMillis)),
            status = status,
            attendees = attendees
        )

    @Test
    fun futureEvent_showsItsStoredStatus() {
        assertEquals(EventStatus.UPCOMING, eventAt(hour).displayStatus(now))
        assertEquals(EventStatus.ONGOING, eventAt(hour, EventStatus.ONGOING).displayStatus(now))
    }

    @Test
    fun pastEvent_showsCompleted() {
        assertEquals(EventStatus.COMPLETED, eventAt(-hour).displayStatus(now))
        assertEquals(EventStatus.COMPLETED, eventAt(-hour, EventStatus.ONGOING).displayStatus(now))
    }

    @Test
    fun cancelledEvent_staysCancelledEvenAfterItsTime() {
        assertEquals(EventStatus.CANCELLED, eventAt(hour, EventStatus.CANCELLED).displayStatus(now))
        assertEquals(EventStatus.CANCELLED, eventAt(-hour, EventStatus.CANCELLED).displayStatus(now))
    }

    @Test
    fun rsvps_onlyAcceptedForUpcomingOrOngoingEvents() {
        assertTrue(eventAt(hour).acceptsRsvps(now))
        assertTrue(eventAt(hour, EventStatus.ONGOING).acceptsRsvps(now))
        assertFalse(eventAt(hour, EventStatus.CANCELLED).acceptsRsvps(now))
        assertFalse(eventAt(-hour).acceptsRsvps(now))
    }

    @Test
    fun isGoing_checksAttendeeList() {
        val event = eventAt(hour, attendees = listOf("alice"))
        assertTrue(event.isGoing("alice"))
        assertFalse(event.isGoing("bob"))
        assertFalse(event.isGoing(null))
    }

    @Test
    fun reminder_firesOneHourBeforeStart() {
        val start = now.time + 3 * hour
        assertEquals(2 * hour, EventReminderScheduler.reminderDelayMillis(start, now.time))
    }

    @Test
    fun reminder_skippedWhenLessThanAnHourAway() {
        assertNull(EventReminderScheduler.reminderDelayMillis(now.time + 30 * 60 * 1000L, now.time))
        assertNull(EventReminderScheduler.reminderDelayMillis(now.time + hour, now.time))
        assertNull(EventReminderScheduler.reminderDelayMillis(now.time - hour, now.time))
    }

    @Test
    fun firingReminder_showsWhenEventIsStillAboutAnHourAway() {
        assertEquals(ReminderAction.Show, EventReminderScheduler.decideWhenFiring(now.time + hour, now.time))
        // Moved slightly later, or WorkManager ran a little early: still shown.
        assertEquals(ReminderAction.Show, EventReminderScheduler.decideWhenFiring(now.time + hour + minute * 4, now.time))
    }

    @Test
    fun firingReminder_showsLateWhenEventWasMovedEarlierButHasNotStarted() {
        assertEquals(ReminderAction.Show, EventReminderScheduler.decideWhenFiring(now.time + minute * 30, now.time))
    }

    @Test
    fun firingReminder_checksAgainAtNewReminderTimeWhenEventWasMovedLater() {
        // Was due in an hour, now starts in four: fire again in three.
        assertEquals(
            ReminderAction.CheckAgain(3 * hour),
            EventReminderScheduler.decideWhenFiring(now.time + 4 * hour, now.time)
        )
    }

    @Test
    fun firingReminder_checksAgainWithinIntervalWhenEventIsFarAway() {
        assertEquals(
            ReminderAction.CheckAgain(EventReminderScheduler.CHECK_INTERVAL_MILLIS),
            EventReminderScheduler.decideWhenFiring(now.time + 48 * hour, now.time)
        )
    }

    @Test
    fun scheduling_wakesAtReminderTimeOrWithinCheckInterval() {
        // Reminder due in 2 hours: wake then.
        assertEquals(2 * hour, EventReminderScheduler.nextWakeDelayMillis(now.time + 3 * hour, now.time))
        // Event in 2 days: wake within the check interval to look for changes.
        assertEquals(
            EventReminderScheduler.CHECK_INTERVAL_MILLIS,
            EventReminderScheduler.nextWakeDelayMillis(now.time + 48 * hour, now.time)
        )
        // Reminder time has passed: nothing to schedule.
        assertNull(EventReminderScheduler.nextWakeDelayMillis(now.time + minute * 30, now.time))
    }

    @Test
    fun eventMovedEarlier_isNoticedAtNextCheckAndRemindedOnTime() {
        // RSVP'd to an event in 2 days, so the job wakes in 6 hours. Meanwhile it's moved to
        // 9 hours from now: at that wake-up the event is 3 hours away, so the next wake-up
        // is the reminder itself, 2 hours later.
        val wake = now.time + EventReminderScheduler.nextWakeDelayMillis(now.time + 48 * hour, now.time)!!
        assertEquals(
            ReminderAction.CheckAgain(2 * hour),
            EventReminderScheduler.decideWhenFiring(now.time + 9 * hour, wake)
        )
    }

    @Test
    fun firingReminder_skippedWhenEventHasStarted() {
        assertEquals(ReminderAction.Skip, EventReminderScheduler.decideWhenFiring(now.time, now.time))
        assertEquals(ReminderAction.Skip, EventReminderScheduler.decideWhenFiring(now.time - hour, now.time))
    }
}
