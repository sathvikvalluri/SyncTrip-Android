/*
 Activity ideas for 04 Suggestions
 Prototype only: a fixed list of general ideas that fit most trips. They are
 not generated from the trip, place, or time, and nothing is sent to a server.
 Using one fills in the new activity's type and name (and notes if empty).
 */
package app.synctrip.model

import java.util.Locale

data class Suggestion(
    val title: String,
    val type: ActivityType,
    val minutes: Int,
    val blurb: String,
) {
    // e.g. "45 min", "1 hour", "1.5 hours", "2 hours"
    val durationText: String
        get() {
            if (minutes < 60) return "$minutes min"
            if (minutes == 60) return "1 hour"
            return if (minutes % 60 == 0) "${minutes / 60} hours"
            else String.format(Locale.US, "%.1f hours", minutes / 60.0)
        }

    // e.g. "Custom · 2 hours"
    val metaText: String get() = "${type.label} · $durationText"

    // Fills in the draft; the time slot and place are left as they are
    fun applyTo(activity: Activity): Activity = activity.copy(
        type = type,
        title = title,
        notes = if (activity.notes.isBlank()) blurb else activity.notes,
    )

    companion object {
        // Ideas that fit in the slot come first, then the longer ones, each in list order
        fun ordered(slotMinutes: Int): List<Suggestion> {
            val (fits, longer) = presets.partition { it.minutes <= slotMinutes }
            return fits + longer
        }

        // One "page" of ideas; "Show different ideas" moves to the next page and
        // wraps back to the start after the last one
        fun page(index: Int, slotMinutes: Int, size: Int = 3): List<Suggestion> {
            val list = ordered(slotMinutes)
            if (list.isEmpty() || size <= 0) return emptyList()
            val pageCount = (list.size + size - 1) / size
            val start = (((index % pageCount) + pageCount) % pageCount) * size
            return list.subList(start, minOf(start + size, list.size))
        }

        val presets = listOf(
            Suggestion("Walking tour of the old town", ActivityType.CUSTOM, 120,
                "See the main sights on foot. Many cities have free tours."),
            Suggestion("Local museum", ActivityType.CUSTOM, 120,
                "Good if it rains. Check for a free or discounted entry day."),
            Suggestion("Coffee and a pastry", ActivityType.FOOD, 45,
                "Find a local café and try something you can’t get at home."),
            Suggestion("City viewpoint", ActivityType.CUSTOM, 60,
                "Head somewhere high for a view over the city. Best near sunset."),
            Suggestion("Food market", ActivityType.FOOD, 90,
                "Graze on local snacks. Bring some cash for smaller stalls."),
            Suggestion("Park or garden walk", ActivityType.CUSTOM, 60,
                "A slow break between busier plans. Free in most places."),
            Suggestion("Scenic ride across town", ActivityType.TRANSPORT, 60,
                "Take a tram, bus, or ferry line end to end and hop off anywhere."),
            Suggestion("Rest at the hotel", ActivityType.HOTEL, 60,
                "Recharge before the evening. Good after an early start."),
            Suggestion("Souvenir shopping", ActivityType.CUSTOM, 60,
                "Look for local makers and markets instead of airport shops."),
            Suggestion("Live music or a show", ActivityType.CUSTOM, 120,
                "Check tonight’s listings. Smaller venues often sell tickets at the door."),
            Suggestion("Sit-down dinner", ActivityType.FOOD, 90,
                "Book ahead for groups. Ask the hotel for a local favourite."),
            Suggestion("Day-trip lookout drive", ActivityType.TRANSPORT, 180,
                "Drive or ride out of town for a view. Check the route before you go."),
        )
    }
}
