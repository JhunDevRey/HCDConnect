package com.hcdc.hcdconnect.ui.dashboard

import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import com.hcdc.hcdconnect.R
import com.hcdc.hcdconnect.data.model.EventStatus

/** Status colors, shared by the event card badge and the details screen. */
object EventStatusColors {

    private data class Palette(
        @ColorRes val text: Int,
        @ColorRes val stroke: Int,
        @ColorRes val background: Int
    )

    private fun paletteFor(status: EventStatus) = when (status) {
        EventStatus.CANCELLED -> Palette(
            R.color.status_cancelled_text, R.color.status_cancelled_stroke, R.color.status_cancelled_background
        )
        EventStatus.COMPLETED -> Palette(
            R.color.status_done_text, R.color.status_done_stroke, R.color.status_done_background
        )
        EventStatus.UPCOMING, EventStatus.ONGOING -> Palette(
            R.color.status_active_text, R.color.status_active_stroke, R.color.status_active_background
        )
    }

    /** The text color for [status]: maroon while it's on, green once done, red if cancelled. */
    fun colorFor(view: View, status: EventStatus): Int =
        ContextCompat.getColor(view.context, paletteFor(status).text)

    /** Shows [status] on [badge] as an outlined pill in the status colors. */
    fun styleBadge(badge: TextView, status: EventStatus) {
        val context = badge.context
        val palette = paletteFor(status)
        val density = context.resources.displayMetrics.density
        badge.text = status.label
        badge.setTextColor(ContextCompat.getColor(context, palette.text))
        badge.background = GradientDrawable().apply {
            cornerRadius = 100 * density
            setColor(ContextCompat.getColor(context, palette.background))
            setStroke((1 * density).toInt().coerceAtLeast(1), ContextCompat.getColor(context, palette.stroke))
        }
    }
}
