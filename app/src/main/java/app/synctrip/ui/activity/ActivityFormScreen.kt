/*
 Add or edit an activity (Figma 03 Add activity and 07 Edit activity)
 Full-screen form. A new activity starts from its time slot and a type
 template; an edit highlights changed times in amber.
 Review is enabled once there is a name and the end is not before the start.
 It opens 05 Review & save (ReviewSaveScreen), which saves and closes the form.
 */
package app.synctrip.ui.activity

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.synctrip.model.Activity
import app.synctrip.model.ActivityType
import app.synctrip.model.TimeText
import app.synctrip.ui.components.CapsLabel
import app.synctrip.ui.components.DetailRow
import app.synctrip.ui.components.FormHeader
import app.synctrip.ui.components.PillButton
import app.synctrip.ui.components.RowGroup
import app.synctrip.ui.components.StTextButton
import app.synctrip.ui.components.cardShadow
import app.synctrip.ui.components.icon
import app.synctrip.ui.components.stCard
import app.synctrip.ui.theme.St
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

private enum class Step { FORM, LOCATION, NOTES, REVIEW }

private val tileOrder = listOf(ActivityType.FOOD, ActivityType.CUSTOM, ActivityType.FLIGHT, ActivityType.TRANSPORT, ActivityType.HOTEL)

@Composable
fun ActivityFormScreen(
    activity: Activity,
    isNew: Boolean,
    onCancel: () -> Unit,
    onSave: suspend (Activity) -> Unit,
    onDelete: (suspend () -> Unit)?,
) {
    val original = activity
    var draft by remember { mutableStateOf(activity) }
    var step by remember { mutableStateOf(Step.FORM) }
    var editingTime by remember { mutableStateOf(false) }
    var showingSuggestions by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    BackHandler(enabled = step != Step.FORM) { step = Step.FORM }

    val isValid = draft.title.isNotBlank() && draft.title.length <= 200 && draft.notes.length <= 5000 &&
        !draft.end.isBefore(draft.start)

    when (step) {
        Step.LOCATION -> {
            TextEntryScreen("Where", "Address or place", draft.location, multiline = false,
                onChange = { draft = draft.withLocation(it) }) { step = Step.FORM }
            return
        }
        Step.NOTES -> {
            TextEntryScreen("Notes", "Booking reference, reminders", draft.notes, multiline = true,
                onChange = { draft = draft.copy(notes = it) }) { step = Step.FORM }
            return
        }
        Step.REVIEW -> {
            ReviewSaveScreen(cleaned(draft), isNew, onBack = { step = Step.FORM }, onSave = onSave)
            return
        }
        Step.FORM -> {}
    }

    Column(Modifier.fillMaxSize().background(St.ground).statusBarsPadding().navigationBarsPadding().imePadding()) {
        FormHeader(if (isNew) "New activity" else "Edit activity", "Cancel", enabled = !isSaving, onLeading = onCancel)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (isNew) {
                // 03 Add activity
                TimeChip(TimeText.slot(draft.start, draft.end)) { editingTime = true }
                SuggestionsRow { showingSuggestions = true }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CapsLabel("Type")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        tileOrder.forEach { type ->
                            TypeTile(type, draft.type == type, Modifier.weight(1f)) { draft = draft.copy(type = type) }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CapsLabel("Details")
                    RowGroup(buildList<@Composable () -> Unit> {
                        add { NameRow(draft.title) { draft = draft.copy(title = it) } }
                        add { WhereRow(draft.location) { step = Step.LOCATION } }
                        templateRows(draft) { field, value -> draft = draft.withDetail(field, value) }.forEach { add(it) }
                        add {
                            val firstLine = draft.notes.lineSequence().firstOrNull().orEmpty()
                            DetailRow("Notes", value = firstLine.ifEmpty { "Add" },
                                valueColor = if (draft.notes.isEmpty()) St.muted else St.ink,
                                showsChevron = true) { step = Step.NOTES }
                        }
                    })
                }
                // Forks are not part of this prototype, so new activities go to the main plan
                RowGroup(listOf<@Composable () -> Unit>({ DetailRow("Add to", value = "Main plan", showsChevron = true) }))
            } else {
                // 07 Edit activity
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CapsLabel("Details")
                    val startChanged = differs(draft.start, original.start)
                    val endChanged = differs(draft.end, original.end)
                    RowGroup(buildList<@Composable () -> Unit> {
                        add { NameRow(draft.title) { draft = draft.copy(title = it) } }
                        add {
                            DetailRow("Starts", value = timeText(draft.start, original.start),
                                valueColor = if (startChanged) St.amberText else St.ink, emphasized = startChanged,
                                showsChevron = true) { editingTime = true }
                        }
                        add {
                            DetailRow("Ends", value = timeText(draft.end, original.start),
                                valueColor = if (endChanged) St.amberText else St.ink, emphasized = endChanged,
                                showsChevron = true) { editingTime = true }
                        }
                        add { WhereRow(draft.location) { step = Step.LOCATION } }
                        templateRows(draft) { field, value -> draft = draft.withDetail(field, value) }.forEach { add(it) }
                    })
                    timeChangeNote(draft, original)?.let { note ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Schedule, null, tint = St.amberText, modifier = Modifier.size(14.dp))
                            Text(note, color = St.amberText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CapsLabel("Notes")
                    PlainField(
                        draft.notes, { draft = draft.copy(notes = it) }, "Add notes", multiline = true,
                        modifier = Modifier.fillMaxWidth().stCard().padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                }
                if (onDelete != null) {
                    StTextButton("Delete activity", color = St.danger) { confirmDelete = true }
                }
            }
        }
        Box(Modifier.padding(horizontal = 20.dp).padding(top = 8.dp, bottom = 8.dp)) {
            PillButton("Review", filled = true, enabled = isValid && !isSaving) { step = Step.REVIEW }
        }
    }

    if (editingTime) {
        TimeSheet(draft.start, draft.end, onChange = { start, end -> draft = draft.copy(start = start, end = end) }) {
            editingTime = false
        }
    }
    // 04 Suggestions: Use fills the type, name and (if empty) notes
    if (showingSuggestions) {
        SuggestionsSheet(draft.start, draft.end, onUse = { draft = it.applyTo(draft) }) { showingSuggestions = false }
    }
    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this activity?") },
            text = { Text("This can’t be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    isSaving = true
                    scope.launch {
                        try {
                            onDelete()
                        } catch (e: Exception) {
                            failure = e.message
                        } finally {
                            isSaving = false
                        }
                    }
                }) { Text("Delete", color = St.danger) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel", color = St.forest) } },
        )
    }
    failure?.let { message ->
        AlertDialog(
            onDismissRequest = { failure = null },
            confirmButton = { TextButton(onClick = { failure = null }) { Text("OK", color = St.forest) } },
            title = { Text("Couldn’t delete activity") },
            text = { Text(message) },
        )
    }
}

// MARK: Rows

@Composable
private fun NameRow(title: String, onChange: (String) -> Unit) {
    DetailRow("Name") {
        PlainField(title, onChange, "Required", Modifier.fillMaxWidth(), alignEnd = true, capitalization = KeyboardCapitalization.Words)
    }
}

@Composable
private fun WhereRow(location: String, onClick: () -> Unit) {
    DetailRow("Where", value = location.ifEmpty { "Add place" },
        valueColor = if (location.isEmpty()) St.muted else St.ink, showsChevron = true, onClick = onClick)
}

// Extra fields from the selected type's template, e.g. Flight number
private fun templateRows(draft: Activity, onChange: (String, String) -> Unit): List<@Composable () -> Unit> =
    draft.type.fields.map { field ->
        @Composable {
            DetailRow(field) {
                PlainField(draft.details[field].orEmpty(), { onChange(field, it) }, "Optional", Modifier.fillMaxWidth(), alignEnd = true)
            }
        }
    }

// Text field without a box, for rows and cards
@Composable
private fun PlainField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false,
    multiline: Boolean = false,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Sentences,
) {
    val style = TextStyle(color = St.ink, fontSize = 16.sp, textAlign = if (alignEnd) TextAlign.End else TextAlign.Start)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier,
        textStyle = style,
        singleLine = !multiline,
        minLines = if (multiline) 2 else 1,
        cursorBrush = SolidColor(St.forest),
        keyboardOptions = KeyboardOptions(
            capitalization = capitalization,
            imeAction = if (multiline) ImeAction.Default else ImeAction.Done,
        ),
        decorationBox = { inner ->
            Box(contentAlignment = if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart) {
                if (value.isEmpty()) Text(placeholder, style = style.copy(color = St.muted))
                inner()
            }
        },
    )
}

// Pre-filled time slot; tap to change it
@Composable
private fun TimeChip(text: String, onClick: () -> Unit) {
    Row(
        Modifier.height(44.dp).clip(CircleShape).background(St.tint).clickable(role = Role.Button, onClick = onClick)
            .padding(start = 14.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Outlined.Schedule, null, tint = St.forest, modifier = Modifier.size(16.dp))
        Text(text, color = St.forest, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SuggestionsRow(onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().stCard().clickable(onClick = onClick).padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Outlined.AutoAwesome, null, tint = St.ink, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Get suggestions", color = St.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text("Ideas for this time slot", color = St.muted, fontSize = 13.sp)
        }
        Icon(Icons.Outlined.ChevronRight, null, tint = St.muted, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun TypeTile(type: ActivityType, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .height(62.dp)
            .then(if (selected) Modifier else Modifier.cardShadow(shape))
            .clip(shape)
            .background(if (selected) St.forest else St.surface)
            .clickable(role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        val color = if (selected) St.onAccent else St.ink
        Icon(type.icon, null, tint = color, modifier = Modifier.size(20.dp))
        Text(type.label, color = color, fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
    }
}

// MARK: Text entry

// Full screen for a longer value such as Where or Notes
@Composable
private fun TextEntryScreen(
    title: String,
    prompt: String,
    text: String,
    multiline: Boolean,
    onChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(Modifier.fillMaxSize().background(St.ground).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Box(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 12.dp)) {
            TextButton(onClick = onDone, modifier = Modifier.align(Alignment.CenterStart)) {
                Text("Back", color = St.forest, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
            Text(title, color = St.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.Center))
            TextButton(onClick = onDone, modifier = Modifier.align(Alignment.CenterEnd)) {
                Text("Done", color = St.forest, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        PlainField(
            text, onChange, prompt, multiline = multiline,
            modifier = Modifier.padding(20.dp).fillMaxWidth().heightIn(min = if (multiline) 120.dp else 0.dp)
                .stCard().padding(horizontal = 16.dp, vertical = 14.dp).focusRequester(focus),
        )
    }
}

// MARK: Helpers

// Trim text and drop empty fields or ones left over from a previously selected type
internal fun cleaned(draft: Activity): Activity {
    val kept = draft.type.fields.toSet() + Activity.LOCATION_KEY
    return draft.copy(
        title = draft.title.trim(),
        details = draft.details.mapValues { it.value.trim() }.filter { it.key in kept && it.value.isNotEmpty() },
    )
}

// Ignores differences under a minute
private fun differs(a: Instant, b: Instant) = Duration.between(a, b).abs() >= Duration.ofMinutes(1)

// Time only, plus the date if it moved to another day
private fun timeText(time: Instant, originalStart: Instant): String {
    val zone = ZoneId.systemDefault()
    return if (time.atZone(zone).toLocalDate() == originalStart.atZone(zone).toLocalDate()) TimeText.time(time)
    else TimeText.dayAndTime(time)
}

// e.g. "Moved 30 min later (was 12:30 – 1:30 PM)"
internal fun timeChangeNote(draft: Activity, original: Activity): String? {
    if (!differs(draft.start, original.start) && !differs(draft.end, original.end)) return null
    val was = TimeText.compactRange(original.start, original.end)
    val shift = Duration.between(original.start, draft.start)
    val sameLength = !differs(draft.end.minus(shift), original.end)
    if (!sameLength) return "Time changed (was $was)"
    val minutes = shift.abs().toMinutes()
    val parts = listOfNotNull(
        (minutes / 1440).takeIf { it > 0 }?.let { "$it day${if (it == 1L) "" else "s"}" },
        (minutes % 1440 / 60).takeIf { it > 0 }?.let { "$it hr" },
        (minutes % 60).takeIf { it > 0 }?.let { "$it min" },
    )
    return "Moved ${parts.joinToString(" ")} ${if (shift.isNegative) "earlier" else "later"} (was $was)"
}
