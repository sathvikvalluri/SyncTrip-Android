/*
 Date and time text used across the screens, in the phone's time zone.
 */
package app.synctrip.model

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimeText {
    private fun pattern(p: String): DateTimeFormatter = DateTimeFormatter.ofPattern(p, Locale.getDefault())

    // "2:00 PM"
    fun time(instant: Instant, zone: ZoneId = ZoneId.systemDefault()): String =
        pattern("h:mm a").format(instant.atZone(zone))

    // "2:00" and "PM" for the Day plan's left column
    fun clock(instant: Instant, zone: ZoneId = ZoneId.systemDefault()): String =
        pattern("h:mm").format(instant.atZone(zone))

    fun period(instant: Instant, zone: ZoneId = ZoneId.systemDefault()): String =
        pattern("a").format(instant.atZone(zone))

    // "Sat, Jun 13"
    fun shortDay(instant: Instant, zone: ZoneId = ZoneId.systemDefault()): String =
        pattern("EEE, MMM d").format(instant.atZone(zone))

    // "Jun 13, 2:00 PM"
    fun dayAndTime(instant: Instant, zone: ZoneId = ZoneId.systemDefault()): String =
        pattern("MMM d, h:mm a").format(instant.atZone(zone))

    // "2:00 – 4:00 PM"; AM/PM is shown once when both times share it
    fun compactRange(start: Instant, end: Instant, zone: ZoneId = ZoneId.systemDefault()): String {
        val s = start.atZone(zone)
        val e = end.atZone(zone)
        val samePeriod = s.toLocalDate() == e.toLocalDate() && (s.hour < 12) == (e.hour < 12)
        val startText = if (samePeriod) clock(start, zone) else time(start, zone)
        return "$startText – ${time(end, zone)}"
    }

    // "Sat, Jun 13 · 2:00 – 4:00 PM"; a slot over several days shows both dates
    fun slot(start: Instant, end: Instant, zone: ZoneId = ZoneId.systemDefault()): String {
        val sameDay = start.atZone(zone).toLocalDate() == end.atZone(zone).toLocalDate()
        if (!sameDay) {
            val f = pattern("EEE, MMM d, h:mm a")
            val last = if (end.isBefore(start)) start else end
            return "${f.format(start.atZone(zone))} – ${f.format(last.atZone(zone))}"
        }
        return "${shortDay(start, zone)} · ${compactRange(start, end, zone)}"
    }
}
