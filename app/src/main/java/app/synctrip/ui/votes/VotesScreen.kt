/*
 Votes (Figma: 23 Votes · open and 24 Votes · none open)
 Lists open votes on proposed changes and the ones already decided.
 With no open votes it shows the empty state instead.

 Static prototype: uses sample data. Tapping Yes/No updates the counts on
 screen only; nothing is saved or sent to the backend yet.
 */
package app.synctrip.ui.votes

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.synctrip.model.DecidedVote
import app.synctrip.model.OpenVote
import app.synctrip.model.TimeText
import app.synctrip.model.VoteChoice
import app.synctrip.ui.components.Avatar
import app.synctrip.ui.components.CapsLabel
import app.synctrip.ui.components.Hairline
import app.synctrip.ui.components.PillButton
import app.synctrip.ui.components.stCard
import app.synctrip.ui.theme.St
import java.time.Instant

@Composable
fun VotesScreen(
    tripName: String,
    initialOpen: List<OpenVote> = OpenVote.samples(),
    decided: List<DecidedVote> = DecidedVote.samples,
) {
    val open = remember { mutableStateListOf(*initialOpen.toTypedArray()) }

    Column(
        Modifier
            .fillMaxSize()
            .background(St.ground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 24.dp),
    ) {
        Text("Votes", color = St.ink, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp)
        Text(tripName, color = St.muted, fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp))
        Spacer(Modifier.height(20.dp))

        Column(verticalArrangement = Arrangement.spacedBy(if (open.isEmpty()) 18.dp else 14.dp)) {
            if (open.isEmpty()) {
                EmptyVotes()
            } else {
                OpenBanner(open.size, open.minOf { it.closesAt })
                open.forEachIndexed { index, vote ->
                    OpenVoteCard(vote) { choice -> open[index] = vote.cast(choice) }
                }
            }
            if (decided.isNotEmpty()) DecidedSection(decided)
        }
    }
}

// Amber "1 vote open" alert
@Composable
private fun OpenBanner(count: Int, firstClose: Instant) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(St.amberTint)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Outlined.Schedule, null, tint = St.amberText, modifier = Modifier.size(18.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("$count vote${if (count == 1) "" else "s"} open", color = St.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("Closes at ${TimeText.time(firstClose)}. Your vote counts.", color = St.ink, fontSize = 14.sp)
        }
    }
}

// 24 Votes · none open
@Composable
private fun EmptyVotes() {
    Column(
        Modifier.fillMaxWidth().stCard(20.dp).padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Outlined.Check, null, tint = St.ink, modifier = Modifier.size(30.dp))
        Text("No open votes", color = St.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "When someone proposes a change to the main plan, it will show up here.",
            color = St.muted, fontSize = 14.sp, textAlign = TextAlign.Center,
        )
    }
}

// One open vote: proposal, result bar, counts, Yes/No buttons
@Composable
private fun OpenVoteCard(vote: OpenVote, onCast: (VoteChoice) -> Unit) {
    val percent = (vote.passThreshold * 100).toInt()
    Column(
        Modifier.fillMaxWidth().stCard(20.dp).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            CapsLabel(vote.kind, color = St.amberText)
            Text(vote.title, color = St.ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.44).sp)
            Text(vote.summary, color = St.muted, fontSize = 14.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Avatar(vote.proposedBy.take(1), St.avatarGreen, size = 22.dp, border = St.ground)
                Text("Proposed by ${vote.proposedBy}", color = St.ink, fontSize = 13.sp)
            }
        }

        ResultBar(
            vote.yesFraction, vote.passThreshold,
            Modifier.semantics { contentDescription = "${vote.yes} of ${vote.eligible} voted yes. Needs $percent percent." },
        )

        Row {
            Text("${vote.yes} yes · ${vote.no} no · ${vote.waiting} waiting", color = St.ink, fontSize = 13.sp, maxLines = 1,
                modifier = Modifier.weight(1f))
            Text("Needs $percent% · ${vote.timeLeft()}", color = St.muted, fontSize = 13.sp, maxLines = 1)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // The highlighted button follows the member's choice (Yes by default)
            PillButton(
                if (vote.myChoice == VoteChoice.YES) "Voted yes" else "Yes, add it",
                filled = vote.myChoice != VoteChoice.NO, modifier = Modifier.weight(1f),
            ) { onCast(VoteChoice.YES) }
            PillButton(
                if (vote.myChoice == VoteChoice.NO) "Voted no" else "No",
                filled = vote.myChoice == VoteChoice.NO, modifier = Modifier.weight(1f),
            ) { onCast(VoteChoice.NO) }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Info, null, tint = St.muted, modifier = Modifier.size(14.dp).padding(top = 1.dp))
            Text(
                "View-only members see results but can’t vote. Leaders can also approve it directly.",
                color = St.muted, fontSize = 13.sp,
            )
        }
    }
}

// Track with the yes share filled and a tick at the pass threshold
@Composable
private fun ResultBar(fraction: Double, threshold: Double, modifier: Modifier = Modifier) {
    val filled by animateFloatAsState(fraction.coerceIn(0.0, 1.0).toFloat(), label = "yes share")
    BoxWithConstraints(modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(St.segment)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(filled).background(St.forest))
        Box(
            Modifier.fillMaxHeight().width(2.dp)
                .offset(x = maxWidth * threshold.toFloat() - 1.dp)
                .background(St.ink),
        )
    }
}

@Composable
private fun DecidedSection(decided: List<DecidedVote>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CapsLabel("Decided")
        Column(Modifier.fillMaxWidth().stCard()) {
            decided.forEachIndexed { index, vote ->
                if (index > 0) Hairline(start = 48.dp)
                Row(
                    Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(
                        if (vote.passed) Icons.Outlined.Check else Icons.Outlined.Close,
                        if (vote.passed) "Passed" else "Didn’t pass",
                        tint = if (vote.passed) St.passed else St.muted,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(vote.title, color = St.ink, fontSize = 16.sp)
                        Text(vote.detail, color = St.muted, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
