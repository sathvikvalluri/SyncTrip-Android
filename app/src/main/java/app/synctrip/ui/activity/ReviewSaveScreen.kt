/*
 Review & save (Figma: 05 Review & save)
 Opens from Review on the add (03) or edit (07) form. Shows the activity as it
 will look in the Day plan, says that a Traveller's change to the main plan
 needs approval, and lists the trip's vote rules.

 Save and send saves it as waiting for approval; the Day plan then shows it as
 pending (Figma 09). The app has no roles yet, so like the Figma prototype it
 always takes the Traveller path. The grey "saves right away" line saves it as
 approved instead, as a Leader would (Figma 08). The vote rules are fixed
 values until trip settings (Figma 17) exist.
 */
package app.synctrip.ui.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.synctrip.model.Activity
import app.synctrip.model.TimeText
import app.synctrip.ui.components.CapsLabel
import app.synctrip.ui.components.DetailRow
import app.synctrip.ui.components.FormHeader
import app.synctrip.ui.components.PillButton
import app.synctrip.ui.components.RowGroup
import app.synctrip.ui.dayplan.TimelineActivityRow
import app.synctrip.ui.theme.St
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// Votes stay open this long (Figma 17 Trip settings: time limit 4 hours)
private const val VOTE_WINDOW_SECONDS = 4L * 3600

@Composable
fun ReviewSaveScreen(
    activity: Activity,
    isNew: Boolean,
    onBack: () -> Unit,
    // Saves the activity; the caller closes the form when it succeeds
    onSave: suspend (Activity) -> Unit,
) {
    var isSaving by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun save(pending: Boolean) {
        isSaving = true
        scope.launch {
            try {
                onSave(activity.withPending(pending))
            } catch (e: Exception) {
                failure = e.message
            } finally {
                isSaving = false
            }
        }
    }

    Column(Modifier.fillMaxSize().background(St.ground).statusBarsPadding().navigationBarsPadding()) {
        FormHeader("Review", "Back", enabled = !isSaving, onLeading = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // The row as the Day plan will show it
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CapsLabel("How it will look")
                TimelineActivityRow(activity)
            }

            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(St.amberTint)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Outlined.Schedule, null, tint = St.amberText, modifier = Modifier.size(18.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Needs approval", color = St.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "You’re a Traveller ${if (isNew) "adding to" else "changing"} the main plan. Leaders can approve it or open a vote.",
                        color = St.ink, fontSize = 14.sp,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CapsLabel("If a vote opens")
                RowGroup(listOf<@Composable () -> Unit>(
                    { DetailRow("Who votes", value = "Leaders and Travellers") },
                    { DetailRow("Passes at", value = "60% yes") },
                    { DetailRow("Closes", value = closesText()) },
                ))
            }

            Box(
                Modifier.heightIn(min = 44.dp).clickable(enabled = !isSaving) { save(pending = false) },
                contentAlignment = Alignment.CenterStart,
            ) {
                Text("On your fork, or as a Leader, this saves right away.", color = St.muted, fontSize = 13.sp)
            }
        }
        Box(Modifier.padding(horizontal = 20.dp).padding(top = 8.dp, bottom = 8.dp)) {
            PillButton(if (isSaving) "Saving…" else "Save and send", filled = true, enabled = !isSaving) { save(pending = true) }
        }
    }

    failure?.let { message ->
        AlertDialog(
            onDismissRequest = { failure = null },
            confirmButton = { TextButton(onClick = { failure = null }) { Text("OK", color = St.forest) } },
            title = { Text("Couldn’t save activity") },
            text = { Text(message) },
        )
    }
}

// e.g. "6:00 PM today"
private fun closesText(): String {
    val closes = Instant.now().plusSeconds(VOTE_WINDOW_SECONDS)
    val zone = ZoneId.systemDefault()
    val day = closes.atZone(zone).toLocalDate()
    val today = LocalDate.now(zone)
    val time = TimeText.time(closes)
    return when (day) {
        today -> "$time today"
        today.plusDays(1) -> "$time tomorrow"
        else -> TimeText.dayAndTime(closes)
    }
}
