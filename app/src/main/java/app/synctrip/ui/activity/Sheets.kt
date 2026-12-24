/*
 Bottom sheets opened from the add / edit form:
 - 04 Suggestions: three ideas at a time; "Show different ideas" moves to the
   next three, and "Use" fills the form with that idea and closes the sheet.
   Ideas come from a fixed list (Suggestion.presets), not from the trip or place.
 - Time: start and end date and time. Moving the start keeps the same length.
 */
package app.synctrip.ui.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.synctrip.model.Suggestion
import app.synctrip.model.TimeText
import app.synctrip.ui.components.DetailRow
import app.synctrip.ui.components.PillButton
import app.synctrip.ui.components.RowGroup
import app.synctrip.ui.components.StTextButton
import app.synctrip.ui.components.stCard
import app.synctrip.ui.theme.St
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuggestionsSheet(start: Instant, end: Instant, onUse: (Suggestion) -> Unit, onDismiss: () -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    val slotMinutes = maxOf(Duration.between(start, end).toMinutes().toInt(), 0)
    val ideas = Suggestion.page(page, slotMinutes)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = St.ground,
        shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Ideas for ${TimeText.compactRange(start, end)}", color = St.ink, fontSize = 22.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = (-0.33).sp, modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(St.segment).clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Close, "Close", tint = St.ink, modifier = Modifier.size(18.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.AutoAwesome, null, tint = St.muted, modifier = Modifier.size(16.dp))
                Text("General ideas that fit most trips. Check hours and prices before you go.", color = St.muted, fontSize = 13.sp)
            }
            ideas.forEach { idea ->
                IdeaCard(idea) {
                    onUse(idea)
                    onDismiss()
                }
            }
            StTextButton("Show different ideas") { page += 1 }
        }
    }
}

// One idea: name, type and length, a short description, and a Use button
@Composable
private fun IdeaCard(idea: Suggestion, onUse: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().stCard().padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(idea.title, color = St.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(idea.metaText, color = St.muted, fontSize = 13.sp)
            }
            Box(
                Modifier.height(44.dp).clip(CircleShape).background(St.tint)
                    .clickable(role = Role.Button, onClickLabel = "Use ${idea.title}", onClick = onUse)
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Use", color = St.forest, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Text(idea.blurb, color = St.ink, fontSize = 14.sp)
    }
}

private enum class Picking { START_DATE, START_TIME, END_DATE, END_TIME }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeSheet(start: Instant, end: Instant, onChange: (Instant, Instant) -> Unit, onDismiss: () -> Unit) {
    val zone = ZoneId.systemDefault()
    var picking by remember { mutableStateOf<Picking?>(null) }
    val dateText = { i: Instant -> DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()).format(i.atZone(zone)) }

    // Moving the start moves the end too, keeping the same length; the end never goes before the start
    fun setStart(newStart: Instant) {
        val length = maxOf(Duration.between(start, end), Duration.ZERO)
        onChange(newStart, newStart.plus(length))
    }
    fun setEnd(newEnd: Instant) = onChange(start, if (newEnd.isBefore(start)) start else newEnd)

    fun withDate(i: Instant, date: LocalDate) = i.atZone(zone).with(date).toInstant()
    fun withTime(i: Instant, hour: Int, minute: Int) = i.atZone(zone).with(LocalTime.of(hour, minute)).toInstant()

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = St.ground) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Time", color = St.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            RowGroup(listOf<@Composable () -> Unit>(
                { DetailRow("Starts", value = dateText(start), showsChevron = true) { picking = Picking.START_DATE } },
                { DetailRow("", value = TimeText.time(start), showsChevron = true) { picking = Picking.START_TIME } },
                { DetailRow("Ends", value = dateText(end), showsChevron = true) { picking = Picking.END_DATE } },
                { DetailRow("", value = TimeText.time(end), showsChevron = true) { picking = Picking.END_TIME } },
            ))
            PillButton("Done", filled = true, onClick = onDismiss)
        }
    }

    when (val p = picking) {
        Picking.START_DATE, Picking.END_DATE -> {
            val current = if (p == Picking.START_DATE) start else end
            // The date picker works in UTC days
            val state = rememberDatePickerState(
                initialSelectedDateMillis = current.atZone(zone).toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            )
            DatePickerDialog(
                onDismissRequest = { picking = null },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let { ms ->
                            val date = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                            if (p == Picking.START_DATE) setStart(withDate(start, date)) else setEnd(withDate(end, date))
                        }
                        picking = null
                    }) { Text("OK", color = St.forest) }
                },
                dismissButton = { TextButton(onClick = { picking = null }) { Text("Cancel", color = St.forest) } },
            ) {
                DatePicker(state, colors = DatePickerDefaults.colors(selectedDayContainerColor = St.forest, todayDateBorderColor = St.forest))
            }
        }
        Picking.START_TIME, Picking.END_TIME -> {
            val current = (if (p == Picking.START_TIME) start else end).atZone(zone)
            val state = rememberTimePickerState(current.hour, current.minute, is24Hour = false)
            AlertDialog(
                onDismissRequest = { picking = null },
                confirmButton = {
                    TextButton(onClick = {
                        if (p == Picking.START_TIME) setStart(withTime(start, state.hour, state.minute))
                        else setEnd(withTime(end, state.hour, state.minute))
                        picking = null
                    }) { Text("OK", color = St.forest) }
                },
                dismissButton = { TextButton(onClick = { picking = null }) { Text("Cancel", color = St.forest) } },
                text = { TimePicker(state) },
            )
        }
        null -> {}
    }
}
