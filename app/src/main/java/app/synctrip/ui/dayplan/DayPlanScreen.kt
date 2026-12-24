/*
 Day plan (Figma: 02 Day plan)
 One day of the trip as a timeline: pick a day at the top, see that day's
 activities in time order. Gaps of 90+ minutes show a "Free until ..." slot
 that opens the add form at that time. On today's date a line marks the
 current time. Tapping an activity opens its detail page; + adds one.

 After Review & save (05) the Day plan shows the activity's day and either
 - Figma 08 Saved: the activity outlined in green and an "Added to Saturday ·
   Synced · Undo" toast for a few seconds, or
 - Figma 09 Pending approval: the activity as a dashed amber card and a
   "Waiting for Leaders' approval · View" alert that opens Votes. The alert
   stays while any activity of the trip is waiting.

 Static for the prototype: member avatars / chat in the top-left pill and the
 Forks tab (forks are a later feature).
 */
package app.synctrip.ui.dayplan

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallSplit
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.synctrip.data.TripStore
import app.synctrip.model.Activity
import app.synctrip.model.TimeText
import app.synctrip.model.TimelineItem
import app.synctrip.ui.components.Avatar
import app.synctrip.ui.components.CircleIcon
import app.synctrip.ui.components.EmptyState
import app.synctrip.ui.components.cardShadow
import app.synctrip.ui.components.dashedBorder
import app.synctrip.ui.components.icon
import app.synctrip.ui.components.stCard
import app.synctrip.ui.theme.St
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

enum class PlanTab { MAIN, FORKS }

// Shown after Review & save; Undo deletes a new activity or restores `previous`
data class SavedNotice(
    val id: UUID = UUID.randomUUID(),
    val activityId: UUID,
    val message: String,
    val previous: Activity?,
)

// Day plan state that outlives the screen while details or the form are open
class PlanState {
    var selectedDay by mutableStateOf<LocalDate?>(null)
    var tab by mutableStateOf(PlanTab.MAIN)
    var notice by mutableStateOf<SavedNotice?>(null)

    // Show the activity's day, then the 08 toast, or for a pending one the 09 alert
    fun didSave(activity: Activity, previous: Activity?) {
        selectedDay = activity.localDate()
        tab = PlanTab.MAIN
        if (activity.isPending) {
            notice = null
            return
        }
        val day = DateTimeFormatter.ofPattern("EEEE", Locale.getDefault()).format(activity.start.atZone(ZoneId.systemDefault()))
        notice = SavedNotice(
            activityId = activity.id,
            message = if (previous == null) "Added to $day · Synced" else "Saved · Synced",
            previous = previous,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayPlanScreen(
    store: TripStore,
    plan: PlanState,
    openVotes: () -> Unit,
    openActivity: (UUID) -> Unit,
    newActivity: (Activity) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var undoError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(store.tripId) { if (!store.hasLoaded) store.load() }
    // The 08 toast and outline go away after a few seconds
    LaunchedEffect(plan.notice?.id) {
        if (plan.notice != null) {
            delay(6000)
            plan.notice = null
        }
    }

    val days = store.days()
    val today = LocalDate.now()
    // The chosen day, or today if the trip has activities today, or the first day
    val day: LocalDate? = plan.selectedDay?.takeIf { it in days } ?: days.firstOrNull { it == today } ?: days.firstOrNull()
    val place = store.trip?.destination ?: "Day plan"
    val tripName = store.trip?.name ?: store.tripId
    val subtitle = day?.let { "$tripName · Day ${days.indexOf(it) + 1} of ${days.size}" } ?: tripName

    // New blank activity: at the given time, else next hour today, else 9 AM on the selected day
    fun blank(start: Instant? = null, end: Instant? = null): Activity {
        val activity = Activity.blank()
        return when {
            start != null -> activity.copy(start = start, end = end ?: start.plusSeconds(3600))
            day != null && day != today -> {
                val nine = day.atTime(LocalTime.of(9, 0)).atZone(ZoneId.systemDefault()).toInstant()
                activity.copy(start = nine, end = nine.plusSeconds(3600))
            }
            else -> activity
        }
    }

    fun undo(saved: SavedNotice) {
        plan.notice = null
        scope.launch {
            try {
                val previous = saved.previous
                if (previous != null) {
                    store.save(previous.copy(version = store.activity(saved.activityId)?.version), isNew = false)
                } else {
                    store.delete(saved.activityId)
                }
            } catch (e: Exception) {
                undoError = e.message
            }
        }
    }

    Box(Modifier.fillMaxSize().background(St.ground)) {
        PullToRefreshBox(
            isRefreshing = store.isLoading && store.hasLoaded,
            onRefresh = { store.refresh() },
        ) {
            // Side padding is per row so the day strip can scroll edge to edge
            val side = Modifier.padding(horizontal = 20.dp)
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 2.dp, bottom = 96.dp),
            ) {
                Box(side) {
                    NavRow(
                        canAdd = store.hasLoaded && !store.isLoading,
                        canRefresh = !store.isLoading,
                        onRefresh = { store.refresh() },
                        onAdd = { newActivity(blank()) },
                    )
                }
                Spacer(Modifier.height(12.dp))
                Box(side) { TitleRow(place, subtitle, isLoading = store.isLoading, hasError = store.loadError != null) }
                Spacer(Modifier.height(2.dp))
                if (days.isNotEmpty()) {
                    DayStrip(days, selected = day) { plan.selectedDay = it }
                    Spacer(Modifier.height(6.dp))
                } else {
                    Spacer(Modifier.height(8.dp))
                }
                Box(side) { PlanSwitch(plan.tab) { plan.tab = it } }
                Spacer(Modifier.height(16.dp))

                val error = store.loadError
                Box(side) {
                when {
                    store.isLoading && !store.hasLoaded -> Box(Modifier.fillMaxWidth().padding(top = 40.dp), Alignment.Center) {
                        CircularProgressIndicator(color = St.forest)
                    }
                    error != null && !store.hasLoaded -> EmptyState(
                        Icons.Outlined.WifiOff, "Couldn’t load itinerary", error, "Retry",
                    ) { store.refresh() }
                    plan.tab == PlanTab.FORKS -> ForksPlaceholder()
                    day != null && store.activities.isNotEmpty() -> Timeline(
                        items = TimelineItem.build(store.schedule(day), day, Instant.now()),
                        highlighted = plan.notice?.activityId,
                        openActivity = openActivity,
                        addAt = { start, end -> newActivity(blank(start, minOf(start.plusSeconds(3600), end))) },
                    )
                    else -> EmptyState(Icons.Outlined.EventAvailable, "No activities yet", "Tap + to add one.")
                }
                }
            }
        }

        // Bottom alerts sit above the menu bar
        Column(
            Modifier.align(Alignment.BottomCenter).padding(horizontal = 20.dp).padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val notice = plan.notice
            AnimatedVisibility(
                visible = notice != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                if (notice != null) SavedToast(notice.message) { undo(notice) }
            }
            if (notice == null && store.pendingCount > 0) {
                ApprovalAlert(openVotes)
            }
            if (store.legacyActivityCount > 0) {
                Text(
                    "${store.legacyActivityCount} older activities need conversion before they can appear here.",
                    fontSize = 13.sp, color = St.ink,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(St.segment).padding(12.dp),
                )
            }
        }
    }

    val refreshError = store.loadError
    if (refreshError != null && store.hasLoaded) {
        AlertDialog(
            onDismissRequest = { store.loadError = null },
            confirmButton = { TextButton(onClick = { store.loadError = null }) { Text("OK", color = St.forest) } },
            title = { Text("Couldn’t refresh itinerary") },
            text = { Text(refreshError) },
        )
    }
    undoError?.let { message ->
        AlertDialog(
            onDismissRequest = { undoError = null },
            confirmButton = { TextButton(onClick = { undoError = null }) { Text("OK", color = St.forest) } },
            title = { Text("Couldn’t undo") },
            text = { Text(message) },
        )
    }
}

// MARK: Header

@Composable
private fun NavRow(canAdd: Boolean, canRefresh: Boolean, onRefresh: () -> Unit, onAdd: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        MembersPill()
        Spacer(Modifier.weight(1f))
        Box {
            CircleIcon(Icons.Outlined.MoreHoriz, "Trip options") { menuOpen = true }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Refresh") },
                    leadingIcon = { Icon(Icons.Outlined.Refresh, null) },
                    enabled = canRefresh,
                    onClick = { menuOpen = false; onRefresh() },
                )
                DropdownMenuItem(
                    text = { Text("Trip settings") },
                    leadingIcon = { Icon(Icons.Outlined.Settings, null) },
                    enabled = false,   // later feature
                    onClick = {},
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.size(44.dp).alpha(if (canAdd) 1f else 0.4f).clip(CircleShape).background(St.forest)
                .clickable(enabled = canAdd, role = Role.Button, onClick = onAdd)
                .semantics { contentDescription = "Add activity" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Add, null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}

// Static members + chat shortcut (trip chat is a later feature)
@Composable
private fun MembersPill() {
    Row(
        Modifier
            .height(44.dp)
            .cardShadow(CircleShape)
            .clip(CircleShape)
            .background(St.surface)
            .padding(start = 8.dp, end = 14.dp)
            .semantics(mergeDescendants = true) { contentDescription = "4 trip members. Unread chat messages." },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
            Avatar("A", St.avatarPink)
            Avatar("L", St.avatarBlue)
            Avatar("M", St.avatarGreen)
            Avatar("S", St.avatarSand)
        }
        Icon(Icons.Outlined.ChatBubbleOutline, null, tint = St.ink, modifier = Modifier.size(18.dp))
        Box(Modifier.size(8.dp).clip(CircleShape).background(St.unread))
    }
}

@Composable
private fun TitleRow(place: String, subtitle: String, isLoading: Boolean, hasError: Boolean) {
    Row(verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(place, color = St.ink, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp)
            Text(subtitle, color = St.muted, fontSize = 14.sp)
        }
        // Shows whether the itinerary matches the server
        val (icon, label) = when {
            isLoading -> Icons.Outlined.Sync to "Syncing"
            hasError -> Icons.Outlined.CloudOff to "Not synced"
            else -> Icons.Outlined.Check to "Synced"
        }
        Row(
            Modifier.padding(bottom = 2.dp).semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, null, tint = St.muted, modifier = Modifier.size(14.dp))
            Text(label, color = St.muted, fontSize = 13.sp)
        }
    }
}

// MARK: Day picker and plan switch

@Composable
private fun DayStrip(days: List<LocalDate>, selected: LocalDate?, onSelect: (LocalDate) -> Unit) {
    LazyRow(
        Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(days, key = { it.toString() }) { date ->
            DayChip(date, date == selected) { onSelect(date) }
        }
    }
}

// One day in the picker: "Sat" over "13"
@Composable
private fun DayChip(date: LocalDate, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .width(64.dp)
            .height(58.dp)
            .then(if (selected) Modifier else Modifier.cardShadow(shape))
            .clip(shape)
            .background(if (selected) St.forest else St.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault()).format(date)
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            DateTimeFormatter.ofPattern("EEE", Locale.getDefault()).format(date),
            color = if (selected) Color.White else St.muted, fontSize = 13.sp,
        )
        Text(
            date.dayOfMonth.toString(),
            color = if (selected) Color.White else St.ink, fontSize = 19.sp, fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun PlanSwitch(tab: PlanTab, onSelect: (PlanTab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(50.dp).clip(CircleShape).background(St.segment).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        PlanSegment("Main plan", Icons.Outlined.CalendarMonth, tab == PlanTab.MAIN, Modifier.weight(1f)) { onSelect(PlanTab.MAIN) }
        PlanSegment("Forks", Icons.AutoMirrored.Outlined.CallSplit, tab == PlanTab.FORKS, Modifier.weight(1f)) { onSelect(PlanTab.FORKS) }
    }
}

@Composable
private fun PlanSegment(title: String, icon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .fillMaxSize()
            .then(if (selected) Modifier.cardShadow(CircleShape) else Modifier)
            .clip(CircleShape)
            .background(if (selected) St.surface else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (selected) St.ink else St.muted, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            title, color = if (selected) St.ink else St.muted, fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

// MARK: Timeline

@Composable
private fun Timeline(
    items: List<TimelineItem>,
    highlighted: UUID?,
    openActivity: (UUID) -> Unit,
    addAt: (Instant, Instant) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            when (item) {
                is TimelineItem.Entry -> TimelineActivityRow(
                    item.activity,
                    highlighted = item.activity.id == highlighted,
                    modifier = Modifier.clickable { openActivity(item.activity.id) },
                )
                is TimelineItem.Free -> FreeSlotRow(item.start, item.end) { addAt(item.start, item.end) }
                is TimelineItem.Now -> NowLine(item.at)
            }
        }
    }
}

// "8:30" over "AM" in the left column
@Composable
private fun TimeLabel(time: Instant) {
    Column(Modifier.width(52.dp).padding(top = 12.dp)) {
        Text(TimeText.clock(time), color = St.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(TimeText.period(time), color = St.muted, fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.22.sp)
    }
}

// One activity in the timeline (also the preview on 05 Review & save).
// Waiting for approval: dashed amber card (Figma 09). Just saved: green outline (Figma 08).
@Composable
fun TimelineActivityRow(activity: Activity, modifier: Modifier = Modifier, highlighted: Boolean = false) {
    val shape = RoundedCornerShape(14.dp)
    val until = "Until ${TimeText.time(activity.end)}"
    val meta = if (activity.isPending) "Needs approval · $until" else until
    Row(modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TimeLabel(activity.start)
        val card = if (activity.isPending) {
            Modifier.clip(shape).background(St.amberTint).dashedBorder(St.amberLine, 14.dp)
        } else {
            Modifier.stCard(14.dp).then(if (highlighted) Modifier.border(1.5.dp, St.forest, shape) else Modifier)
        }
        Column(
            Modifier.weight(1f).then(card).padding(start = 14.dp, end = 14.dp, top = 11.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                activity.title, color = St.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(activity.type.icon, null, tint = St.muted, modifier = Modifier.size(14.dp))
                Text(meta, color = if (activity.isPending) St.amberText else St.muted, fontSize = 13.sp, maxLines = 1)
            }
        }
    }
}

// Dashed "Free until 5:00 PM · Tap to add" slot
@Composable
private fun FreeSlotRow(start: Instant, end: Instant, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TimeLabel(start)
        Row(
            Modifier.weight(1f).dashedBorder(St.sage, 14.dp).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.Add, null, tint = St.forest, modifier = Modifier.size(16.dp))
            Text(
                "Free until ${TimeText.time(end)}", color = St.forest, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, modifier = Modifier.weight(1f),
            )
            Text("Tap to add", color = St.muted, fontSize = 13.sp)
        }
    }
}

// Green "9:41 ————" current-time marker
@Composable
private fun NowLine(at: Instant) {
    Row(
        Modifier.semantics(mergeDescendants = true) { contentDescription = "Now, ${TimeText.time(at)}" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            TimeText.clock(at), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.clip(CircleShape).background(St.forest).padding(horizontal = 7.dp, vertical = 2.dp),
        )
        Box(Modifier.weight(1f).height(1.5.dp).background(St.forest))
    }
}

@Composable
private fun ForksPlaceholder() {
    Column(
        Modifier.fillMaxWidth().stCard(20.dp).padding(horizontal = 24.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.AutoMirrored.Outlined.CallSplit, null, tint = St.forkViolet, modifier = Modifier.size(26.dp))
        Text("No forks on this day", color = St.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "A fork lets part of the group follow its own plan for a while, then meet back up.",
            color = St.muted, fontSize = 14.sp, textAlign = TextAlign.Center,
        )
    }
}

// MARK: Bottom alerts

// Dark "✓ Added to Saturday · Synced    Undo" toast (Figma 08)
@Composable
private fun SavedToast(message: String, undo: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .background(St.ink)
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Outlined.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
        Text(
            message, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        TextButton(onClick = undo) {
            Text("Undo", color = St.sage, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

// Amber "Waiting for Leaders' approval    View" bar (Figma 09); View opens Votes
@Composable
private fun ApprovalAlert(onView: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .background(St.amberTint)
            .border(1.dp, St.amberLine, CircleShape)
            .clickable(role = Role.Button, onClick = onView)
            .semantics(mergeDescendants = true) { contentDescription = "Waiting for Leaders’ approval. Opens Votes." }
            .padding(start = 16.dp, end = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Outlined.Schedule, null, tint = St.amberText, modifier = Modifier.size(18.dp))
        Text(
            "Waiting for Leaders’ approval", color = St.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, modifier = Modifier.weight(1f),
        )
        Text("View", color = St.amberText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}
