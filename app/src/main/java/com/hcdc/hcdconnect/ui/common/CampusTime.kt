package com.hcdc.hcdconnect.ui.common

import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Locale
import java.time.ZoneId
import java.util.TimeZone

/**
 * Event times are always shown and entered in campus time (Davao, Philippines), whatever
 * time zone the phone is set to, so everyone sees the same time for an event.
 */
object CampusTime {

    val ZONE: ZoneId = ZoneId.of("Asia/Manila")

    /** A [DateFormat] of the given styles that formats in campus time. */
    fun dateTimeFormat(dateStyle: Int, timeStyle: Int): DateFormat =
        DateFormat.getDateTimeInstance(dateStyle, timeStyle).apply { timeZone = TimeZone.getTimeZone(ZONE) }

    /** Day, short month, year and time, like "3 Dec 2026 1:00 pm", for the event cards. */
    fun cardDateTimeFormat(): DateFormat =
        SimpleDateFormat("d MMM yyyy h:mm a", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone(ZONE)
            // Lower-case am/pm, as on the cards in the design.
            dateFormatSymbols = dateFormatSymbols.apply { amPmStrings = amPmStrings.map { it.lowercase(Locale.getDefault()) }.toTypedArray() }
        }

    fun timeFormat(style: Int): DateFormat =
        DateFormat.getTimeInstance(style).apply { timeZone = TimeZone.getTimeZone(ZONE) }
}
