/*
 Activity model
 One itinerary item. Every activity has a name, time and place ("Where");
 each preset type (template) adds a few fields of its own.
 Matches the backend's activity JSON: id, version, type, title, start, end,
 details, notes.
 */
package app.synctrip.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID

@Serializable
enum class ActivityType(val label: String) {
    @SerialName("flight") FLIGHT("Flight"),
    @SerialName("food") FOOD("Food"),
    @SerialName("transport") TRANSPORT("Transit"),
    @SerialName("hotel") HOTEL("Hotel"),
    @SerialName("custom") CUSTOM("Custom");

    // Template fields shown in the form for this type, besides Name and Where
    val fields: List<String>
        get() = when (this) {
            FLIGHT -> listOf("Flight number", "To")
            FOOD -> listOf("Reservation name")
            TRANSPORT -> listOf("Mode", "Drop-off")
            HOTEL -> listOf("Confirmation number")
            CUSTOM -> emptyList()
        }
}

@Serializable
data class Activity(
    @Serializable(with = UuidSerializer::class)
    val id: UUID = UUID.randomUUID(),
    val version: Int? = null,
    val type: ActivityType,
    val title: String,
    @Serializable(with = InstantSerializer::class)
    val start: Instant,
    @Serializable(with = InstantSerializer::class)
    val end: Instant,
    // Keyed by type.fields, LOCATION_KEY and APPROVAL_KEY
    val details: Map<String, String> = emptyMap(),
    val notes: String = "",
) {
    // Where the activity happens. Stored in details so the API stays the same.
    val location: String get() = details[LOCATION_KEY].orEmpty()

    fun withLocation(value: String) = copy(details = details + (LOCATION_KEY to value))

    // Sent for approval and waiting for Leaders (Figma 09). Stored in details as
    // "Approval": "pending" so the API stays the same; absent means approved.
    val isPending: Boolean get() = details[APPROVAL_KEY] == "pending"

    fun withPending(pending: Boolean) = copy(
        details = if (pending) details + (APPROVAL_KEY to "pending") else details - APPROVAL_KEY
    )

    fun withDetail(field: String, value: String) = copy(details = details + (field to value))

    // e.g. "1h 30m"
    val durationText: String
        get() {
            val minutes = Duration.between(start, end).toMinutes().toInt()
            val h = minutes / 60
            val m = minutes % 60
            return when {
                h == 0 -> "${m}m"
                m == 0 -> "${h}h"
                else -> "${h}h ${m}m"
            }
        }

    fun localDate(zone: ZoneId = ZoneId.systemDefault()): LocalDate = start.atZone(zone).toLocalDate()

    companion object {
        const val LOCATION_KEY = "Location"
        const val APPROVAL_KEY = "Approval"

        // Empty activity starting at the next full hour
        fun blank(now: ZonedDateTime = ZonedDateTime.now()): Activity {
            val start = now.truncatedTo(ChronoUnit.HOURS).plusHours(1).toInstant()
            return Activity(type = ActivityType.CUSTOM, title = "", start = start, end = start.plusSeconds(3600))
        }

        // Sample two-day trip starting today, for previews
        fun samples(zone: ZoneId = ZoneId.systemDefault()): List<Activity> {
            val day1 = LocalDate.now(zone)
            val day2 = day1.plusDays(1)
            fun at(day: LocalDate, hour: Int, minute: Int = 0) =
                day.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant()
            return listOf(
                Activity(type = ActivityType.FLIGHT, title = "Flight to Chicago", start = at(day1, 8), end = at(day1, 9, 15),
                    details = mapOf("Flight number" to "UA 1234", "Location" to "IND", "To" to "ORD")),
                Activity(type = ActivityType.HOTEL, title = "Hotel check-in", start = at(day1, 11), end = at(day1, 11, 30),
                    details = mapOf("Location" to "Downtown Hotel")),
                Activity(type = ActivityType.FOOD, title = "Deep-dish lunch", start = at(day1, 12, 30), end = at(day1, 14)),
                Activity(type = ActivityType.CUSTOM, title = "Architecture boat tour", start = at(day2, 10), end = at(day2, 11, 30),
                    details = mapOf("Location" to "Riverwalk")),
                Activity(type = ActivityType.TRANSPORT, title = "Train to airport", start = at(day2, 15), end = at(day2, 16),
                    details = mapOf("Mode" to "Train")),
            )
        }
    }
}

// Lowercase UUID strings, as the backend expects
object UuidSerializer : KSerializer<UUID> {
    override val descriptor = PrimitiveSerialDescriptor("UUID", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: UUID) = encoder.encodeString(value.toString().lowercase())
    override fun deserialize(decoder: Decoder): UUID = UUID.fromString(decoder.decodeString())
}

// ISO 8601 with a timezone. Sends UTC ("2027-01-01T16:00:00Z"); reads any offset.
object InstantSerializer : KSerializer<Instant> {
    override val descriptor = PrimitiveSerialDescriptor("Instant", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: Instant) =
        encoder.encodeString(DateTimeFormatter.ISO_INSTANT.format(value.truncatedTo(ChronoUnit.SECONDS)))
    override fun deserialize(decoder: Decoder): Instant = OffsetDateTime.parse(decoder.decodeString()).toInstant()
}
