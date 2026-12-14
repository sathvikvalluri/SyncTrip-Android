/*
 Vote models (static sample data for the prototype)
 An open vote is a proposed change to the main plan that members approve or reject.
 A decided vote is one that already passed or failed.
 Nothing here talks to the backend yet.
 */
package app.synctrip.model

import java.time.Duration
import java.time.Instant
import java.util.UUID

enum class VoteChoice { YES, NO }

data class OpenVote(
    val id: UUID = UUID.randomUUID(),
    val kind: String,            // e.g. "Add to main plan"
    val title: String,           // e.g. "Sky Lagoon"
    val summary: String,         // e.g. "Sat, Jun 13 · 2:00 – 4:00 PM · Kópavogur"
    val proposedBy: String,      // first name
    val yes: Int,
    val no: Int,
    val eligible: Int,           // members allowed to vote
    val passThreshold: Double,   // fraction of eligible members, e.g. 0.6
    val closesAt: Instant,
    val myChoice: VoteChoice? = null,
) {
    val waiting: Int get() = maxOf(eligible - yes - no, 0)

    val yesFraction: Double get() = if (eligible == 0) 0.0 else yes.toDouble() / eligible

    // e.g. "3h 20m left"
    fun timeLeft(now: Instant = Instant.now()): String {
        val minutes = maxOf(Duration.between(now, closesAt).toMinutes().toInt(), 0)
        if (minutes == 0) return "Closing"
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h == 0 -> "${m}m left"
            m == 0 -> "${h}h left"
            else -> "${h}h ${m}m left"
        }
    }

    // Records this member's vote, replacing any earlier vote
    fun cast(choice: VoteChoice): OpenVote {
        if (myChoice == choice) return this
        var y = yes
        var n = no
        when (myChoice) {
            VoteChoice.YES -> y -= 1
            VoteChoice.NO -> n -= 1
            null -> {}
        }
        when (choice) {
            VoteChoice.YES -> y += 1
            VoteChoice.NO -> n += 1
        }
        return copy(yes = y, no = n, myChoice = choice)
    }

    companion object {
        fun samples(now: Instant = Instant.now()) = listOf(
            OpenVote(
                kind = "Add to main plan",
                title = "Sky Lagoon",
                summary = "Sat, Jun 13 · 2:00 – 4:00 PM · Kópavogur",
                proposedBy = "Maya",
                yes = 2, no = 0, eligible = 5,
                passThreshold = 0.6,
                closesAt = now.plusSeconds(200 * 60),
            )
        )
    }
}

data class DecidedVote(
    val id: UUID = UUID.randomUUID(),
    val title: String,
    val passed: Boolean,
    val detail: String,          // e.g. "Approved by a Leader · today"
) {
    companion object {
        val samples = listOf(
            DecidedVote(title = "Move Bæjarins Beztu to 1:00 PM", passed = true,
                detail = "Approved by a Leader · today"),
            DecidedVote(title = "Add a Golden Circle tour", passed = false,
                detail = "Didn’t pass · 1 yes, 3 no · yesterday"),
        )
    }
}
