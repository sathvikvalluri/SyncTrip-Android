/*
 Items on the Day plan timeline: activities in time order, a "Free until ..."
 slot for gaps of 90+ minutes, and on today a line at the current time.
 */
package app.synctrip.model

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

sealed interface TimelineItem {
    val key: String
    val time: Instant

    data class Entry(val activity: Activity) : TimelineItem {
        override val key get() = activity.id.toString()
        override val time get() = activity.start
    }

    data class Free(val start: Instant, val end: Instant) : TimelineItem {
        override val key get() = "free-${start.epochSecond}"
        override val time get() = start
    }

    data class Now(val at: Instant) : TimelineItem {
        override val key get() = "now"
        override val time get() = at
    }

    companion object {
        val minimumFreeGap: Duration = Duration.ofMinutes(90)

        // Activities (sorted by start) plus free slots between them and a "now" line on today
        fun build(activities: List<Activity>, day: LocalDate, now: Instant, zone: ZoneId = ZoneId.systemDefault()): List<TimelineItem> {
            val items = mutableListOf<TimelineItem>()
            var lastEnd: Instant? = null
            for (activity in activities) {
                val end = lastEnd
                if (end != null && Duration.between(end, activity.start) >= minimumFreeGap) {
                    items += Free(end, activity.start)
                }
                items += Entry(activity)
                lastEnd = if (end == null || activity.end.isAfter(end)) activity.end else end
            }
            if (now.atZone(zone).toLocalDate() == day) {
                val index = items.indexOfFirst { it.time.isAfter(now) }.takeIf { it >= 0 } ?: items.size
                items.add(index, Now(now))
            }
            return items
        }
    }
}
