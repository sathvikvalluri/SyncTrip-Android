package app.synctrip

import app.synctrip.data.ActivityApi
import app.synctrip.model.Activity
import app.synctrip.model.ActivityType
import app.synctrip.model.OpenVote
import app.synctrip.model.Page
import app.synctrip.model.Suggestion
import app.synctrip.model.TimelineItem
import app.synctrip.model.Trip
import app.synctrip.model.TripSection
import app.synctrip.model.TripSections
import app.synctrip.model.VoteChoice
import app.synctrip.ui.activity.cleaned
import app.synctrip.ui.activity.timeChangeNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

class ModelTest {
    private val utc = ZoneOffset.UTC
    private fun at(text: String) = Instant.parse(text)

    @Test
    fun activityJsonMatchesTheApi() {
        val activity = Activity(
            id = UUID.fromString("A7C61442-18E3-496E-8D81-D16B75412813"),
            type = ActivityType.CUSTOM, title = "Museum visit",
            start = at("2027-01-01T16:00:00Z"), end = at("2027-01-01T18:00:00Z"),
            details = mapOf("Location" to "Chicago"), notes = "Bring tickets",
        )
        val json = ActivityApi.json.encodeToString(Activity.serializer(), activity)
        assertTrue(json.contains("\"id\":\"a7c61442-18e3-496e-8d81-d16b75412813\""))
        assertTrue(json.contains("\"start\":\"2027-01-01T16:00:00Z\""))
        assertTrue(json.contains("\"type\":\"custom\""))
        assertFalse("a new activity has no version", json.contains("version"))

        // The server's reply: same fields plus a version; times may carry any offset
        val saved = ActivityApi.json.decodeFromString(
            Activity.serializer(),
            """{"id":"a7c61442-18e3-496e-8d81-d16b75412813","version":1,"type":"custom","title":"Museum visit",
               "start":"2027-01-01T10:00:00-06:00","end":"2027-01-01T18:00:00.000Z","details":{"Location":"Chicago"},"notes":""}""",
        )
        assertEquals(1, saved.version)
        assertEquals(at("2027-01-01T16:00:00Z"), saved.start)
    }

    @Test
    fun pendingAndLocationLiveInDetails() {
        val a = Activity(type = ActivityType.FOOD, title = "Lunch", start = at("2027-01-01T12:00:00Z"), end = at("2027-01-01T13:00:00Z"))
        val pending = a.withPending(true).withLocation("Pier")
        assertTrue(pending.isPending)
        assertEquals("Pier", pending.details["Location"])
        assertFalse(pending.withPending(false).details.containsKey("Approval"))
    }

    @Test
    fun cleanedDropsBlankAndStaleFields() {
        val a = Activity(
            type = ActivityType.FOOD, title = "  Lunch ", start = at("2027-01-01T12:00:00Z"), end = at("2027-01-01T13:00:00Z"),
            details = mapOf("Flight number" to "UA 1", "Reservation name" to " ", "Location" to " Pier "),
        )
        val c = cleaned(a)
        assertEquals("Lunch", c.title)
        assertEquals(mapOf("Location" to "Pier"), c.details)
    }

    @Test
    fun tripDatesAndSections() {
        assertEquals(LocalDate.of(2026, 12, 25), Trip.parseDate("12/25/26"))
        assertEquals(LocalDate.of(2026, 11, 14), Trip.parseDate("11-14-2026"))
        assertNull(Trip.parseDate("2026-02-30"))
        val today = LocalDate.of(2026, 6, 12)
        assertEquals(TripSection.NOW, Trip("a", "A", "X", "2026-06-11", "planning").section(today))
        assertEquals(TripSection.UPCOMING, Trip("b", "B", "X", "2026-07-01", "planning").section(today))
        assertEquals(TripSection.UPCOMING, Trip("c", "C", "X", "someday", "planning").section(today))
        assertEquals(TripSection.PAST, Trip("d", "D", "X", "2026-07-01", "cancelled").section(today))

        val sections = TripSections(Trip.samples, today)
        assertEquals(listOf("iceland"), sections.now.map { it.id })
        assertEquals(listOf("montreal", "big-sur"), sections.upcoming.map { it.id })
        assertEquals(listOf("austin"), sections.past.map { it.id })
    }

    @Test
    fun timelineAddsFreeSlotsAndNowLine() {
        val day = LocalDate.of(2027, 1, 1)
        fun act(start: String, end: String) =
            Activity(type = ActivityType.CUSTOM, title = start, start = at("2027-01-01T${start}:00Z"), end = at("2027-01-01T${end}:00Z"))
        val items = TimelineItem.build(
            listOf(act("09:00", "10:00"), act("10:30", "11:00"), act("13:00", "14:00")),
            day, now = at("2027-01-01T12:00:00Z"), zone = utc,
        )
        val kinds = items.map { it::class.simpleName }
        assertEquals(listOf("Entry", "Entry", "Free", "Now", "Entry"), kinds)
        assertEquals(at("2027-01-01T11:00:00Z"), (items[2] as TimelineItem.Free).start)
    }

    @Test
    fun suggestionPagesWrap() {
        val first = Suggestion.page(0, slotMinutes = 60)
        assertEquals(3, first.size)
        assertTrue(first.all { it.minutes <= 60 })
        assertEquals(first, Suggestion.page(4, slotMinutes = 60))   // 12 ideas -> 4 pages
        assertEquals("1.5 hours", Suggestion("x", ActivityType.FOOD, 90, "").durationText)
    }

    @Test
    fun votesReplaceEarlierChoice() {
        val vote = OpenVote.samples().first().cast(VoteChoice.YES).cast(VoteChoice.NO)
        assertEquals(2, vote.yes)
        assertEquals(1, vote.no)
        assertEquals(2, vote.waiting)
    }

    @Test
    fun inactivePagesAreIgnored() {
        assertEquals(Page.PLAN, Page.PLAN.select(Page.MAP))
        assertEquals(Page.VOTES, Page.PLAN.select(Page.VOTES))
    }

    @Test
    fun timeChangeNoteDescribesAMove() {
        val original = Activity(type = ActivityType.FOOD, title = "Lunch", start = at("2027-01-01T12:30:00Z"), end = at("2027-01-01T13:30:00Z"))
        val moved = original.copy(start = original.start.plusSeconds(1800), end = original.end.plusSeconds(1800))
        assertTrue(timeChangeNote(moved, original)!!.startsWith("Moved 30 min later"))
        assertTrue(timeChangeNote(original.copy(end = original.end.plusSeconds(600)), original)!!.startsWith("Time changed"))
        assertNull(timeChangeNote(original, original))
    }
}
