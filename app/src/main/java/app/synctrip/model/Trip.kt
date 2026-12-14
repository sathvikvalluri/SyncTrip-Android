/*
 Trip model
 Trip metadata from GET /api/v1/trips: id, name, destination, start date, and
 status. The backend has no end date, travellers, or forks yet, so the Trips
 page groups trips by status and start date and shows only what is stored.
 */
package app.synctrip.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.Locale

@Serializable
data class Trip(
    @SerialName("trip_id") val id: String,
    val name: String = "",
    val destination: String = "",
    // Kept as sent: older records use formats like 12/25/26 or 11-14-2026
    @SerialName("start_date") val startDateText: String = "",
    val status: String = "planning",
) {
    val startDate: LocalDate? get() = parseDate(startDateText)

    val isCancelled: Boolean get() = status.lowercase() == "cancelled"

    // active -> Now; completed or cancelled -> Past. Any other status goes by start
    // date: starts after today -> Upcoming, already started -> Now. With no readable
    // date it stays Upcoming. There is no end date yet, so a started trip stays in
    // Now until its status is set to completed.
    fun section(today: LocalDate = LocalDate.now()): TripSection = when (status.lowercase()) {
        "active" -> TripSection.NOW
        "completed", "cancelled" -> TripSection.PAST
        else -> {
            val start = startDate
            if (start == null || start.isAfter(today)) TripSection.UPCOMING else TripSection.NOW
        }
    }

    // "Nov 14" this year, "Jan 1, 2027" otherwise; the stored text if it can't be read
    fun startText(today: LocalDate = LocalDate.now()): String {
        val start = startDate ?: return startDateText
        val pattern = if (start.year == today.year) "MMM d" else "MMM d, yyyy"
        return DateTimeFormatter.ofPattern(pattern, Locale.getDefault()).format(start)
    }

    companion object {
        // Supported: 2026-11-14, 11-14-2026, 11/14/2026, 11/14/26
        private val formats = listOf(
            Regex("""^\d{4}-\d{2}-\d{2}$""") to "uuuu-MM-dd",
            Regex("""^\d{2}-\d{2}-\d{4}$""") to "MM-dd-uuuu",
            Regex("""^\d{1,2}/\d{1,2}/\d{4}$""") to "M/d/uuuu",
            Regex("""^\d{1,2}/\d{1,2}/\d{2}$""") to "M/d/uu",
        )

        fun parseDate(text: String): LocalDate? {
            val value = text.trim()
            val pattern = formats.firstOrNull { it.first.matches(value) }?.second ?: return null
            val formatter = DateTimeFormatter.ofPattern(pattern, Locale.US).withResolverStyle(ResolverStyle.STRICT)
            return try {
                LocalDate.parse(value, formatter)
            } catch (e: DateTimeParseException) {
                null
            }
        }

        // Sample trips matching the Figma Trips frame, for previews only
        val samples = listOf(
            Trip("iceland", "Iceland Ring Road", "Reykjavík", "2026-06-11", "active"),
            Trip("montreal", "Montréal Jazz Weekend", "Montréal", "2026-07-02", "planning"),
            Trip("big-sur", "Big Sur Camping", "Big Sur", "2026-08-14", "planning"),
            Trip("austin", "Austin Food Crawl", "Austin", "2026-03-06", "completed"),
        )
    }
}

enum class TripSection(val title: String) {
    NOW("Now"), UPCOMING("Upcoming"), PAST("Past")
}

// Trips grouped for the Trips page. Now and Upcoming are soonest first, Past is
// most recent first; trips with unreadable dates go last, then by name.
class TripSections(trips: List<Trip>, today: LocalDate = LocalDate.now()) {
    val now: List<Trip>
    val upcoming: List<Trip>
    val past: List<Trip>

    init {
        fun ordered(section: TripSection, newestFirst: Boolean): List<Trip> =
            trips.filter { it.section(today) == section }.sortedWith { a, b ->
                val x = a.startDate
                val y = b.startDate
                when {
                    x != null && y != null && x != y -> if (newestFirst) y.compareTo(x) else x.compareTo(y)
                    x != null && y == null -> -1
                    x == null && y != null -> 1
                    else -> a.name.compareTo(b.name, ignoreCase = true)
                }
            }
        now = ordered(TripSection.NOW, newestFirst = false)
        upcoming = ordered(TripSection.UPCOMING, newestFirst = false)
        past = ordered(TripSection.PAST, newestFirst = true)
    }

    val isEmpty: Boolean get() = now.isEmpty() && upcoming.isEmpty() && past.isEmpty()
}

// What the Now card says about today, worked out from the trip's activities
class TripToday(activities: List<Activity>, now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()) {
    // "Day 3 of 6": today's place among the days that have activities
    val dayNumber: Int?
    val dayCount: Int
    // The activity happening now, or else the next one today
    val next: Activity?
    val nextHasStarted: Boolean
    val hasPlansToday: Boolean

    init {
        val days = activities.map { it.localDate(zone) }.toSortedSet().toList()
        val today = now.atZone(zone).toLocalDate()
        dayNumber = days.indexOf(today).takeIf { it >= 0 }?.plus(1)
        dayCount = days.size

        val todays = activities.filter { it.localDate(zone) == today }.sortedBy { it.start }
        hasPlansToday = todays.isNotEmpty()
        next = todays.firstOrNull { it.end.isAfter(now) }
        nextHasStarted = next?.let { !it.start.isAfter(now) } ?: false
    }
}
