/*
 Activity details (Figma: 06 Activity details)
 One activity: type, name and time, its place with Open in Maps, template
 fields and notes. Edit activity opens the edit form (Figma 07); after Review
 & save (05) this page closes and the Day plan shows the result (08 or 09).
 ••• has Delete. This page covers the bottom menu bar, as in Figma.

 The place panel is a plain tinted panel with a pin; Open in Maps hands the
 place to the phone's maps app. (An embedded map needs a Maps API key.)
 Static for the prototype: the "Main plan" chip and the disabled
 "Skip it · start a fork" button (forks are a later feature).
 */
package app.synctrip.ui.activity

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.synctrip.data.TripStore
import app.synctrip.model.Activity
import app.synctrip.model.TimeText
import app.synctrip.ui.components.CapsLabel
import app.synctrip.ui.components.CircleIcon
import app.synctrip.ui.components.DetailRow
import app.synctrip.ui.components.Hairline
import app.synctrip.ui.components.PillButton
import app.synctrip.ui.components.RowGroup
import app.synctrip.ui.components.icon
import app.synctrip.ui.components.stCard
import app.synctrip.ui.theme.St
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun ActivityDetailScreen(
    store: TripStore,
    activityId: UUID,
    onBack: () -> Unit,
    onEdit: (Activity) -> Unit,
) {
    // Look up by id so edits show here right away
    val activity = store.activity(activityId)
    if (activity == null) {
        // The activity was deleted
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }

    // Adds the trip's destination so "Art Institute" finds the one in Chicago
    fun searchText(location: String): String {
        val destination = store.trip?.destination.orEmpty()
        return if (destination.isEmpty() || location.contains(destination, ignoreCase = true)) location
        else "$location, $destination"
    }

    fun openInMaps(location: String) {
        val query = Uri.encode(searchText(location))
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$query")))
        } catch (e: ActivityNotFoundException) {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=$query")))
        }
    }

    Column(Modifier.fillMaxSize().background(St.ground).statusBarsPadding().navigationBarsPadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            NavRow(enabled = !isDeleting, onBack = onBack, onDelete = { confirmDelete = true })
            Heading(activity)
            if (activity.location.isNotEmpty()) {
                PlaceCard(activity.location) { openInMaps(activity.location) }
            }
            // Filled template fields, e.g. Flight number
            val filled = activity.type.fields.filter { !activity.details[it].isNullOrEmpty() }
            if (filled.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CapsLabel("Details")
                    RowGroup(filled.map { field -> @Composable { DetailRow(field, value = activity.details[field].orEmpty()) } })
                }
            }
            if (activity.notes.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CapsLabel("Notes")
                    Text(
                        activity.notes, color = St.ink, fontSize = 16.sp,
                        modifier = Modifier.fillMaxWidth().stCard().padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                }
            }
        }

        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton("Edit activity", filled = true, enabled = !isDeleting) { onEdit(activity) }
            // Forks are a later feature
            PillButton("Skip it · start a fork", filled = false, enabled = false) {}
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this activity?") },
            text = { Text("This can’t be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    isDeleting = true
                    scope.launch {
                        try {
                            store.delete(activityId)
                            onBack()
                        } catch (e: Exception) {
                            deleteError = e.message
                        } finally {
                            isDeleting = false
                        }
                    }
                }) { Text("Delete", color = St.danger) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel", color = St.forest) } },
        )
    }
    deleteError?.let { message ->
        AlertDialog(
            onDismissRequest = { deleteError = null },
            confirmButton = { TextButton(onClick = { deleteError = null }) { Text("OK", color = St.forest) } },
            title = { Text("Couldn’t delete activity") },
            text = { Text(message) },
        )
    }
}

@Composable
private fun NavRow(enabled: Boolean, onBack: () -> Unit, onDelete: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        CircleIcon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", onBack)
        Spacer(Modifier.weight(1f))
        Box {
            CircleIcon(Icons.Outlined.MoreHoriz, "Activity options") { if (enabled) menuOpen = true }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Delete activity", color = St.danger) },
                    leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = St.danger) },
                    onClick = { menuOpen = false; onDelete() },
                )
            }
        }
    }
}

// Type, name, time and plan chip
@Composable
private fun Heading(activity: Activity) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(activity.type.icon, null, tint = St.muted, modifier = Modifier.size(14.dp))
            CapsLabel(activity.type.label)
        }
        Text(activity.title, color = St.ink, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp)
        Text(TimeText.slot(activity.start, activity.end), color = St.muted, fontSize = 16.sp)
        Text(
            if (activity.isPending) "Needs approval" else "Main plan",
            color = if (activity.isPending) St.amberText else St.forest,
            fontSize = 13.sp,
            modifier = Modifier.clip(CircleShape).background(if (activity.isPending) St.amberTint else St.tint)
                .padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

// Place panel, then the place with Open in Maps
@Composable
private fun PlaceCard(location: String, onOpen: () -> Unit) {
    Column(Modifier.fillMaxWidth().stCard()) {
        Box(Modifier.fillMaxWidth().height(120.dp).background(St.tint), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Place, null, tint = St.forest, modifier = Modifier.size(28.dp))
        }
        Hairline()
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(location, color = St.muted, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text("Open in Maps", color = St.ink, fontSize = 16.sp)
            Icon(Icons.Outlined.ChevronRight, null, tint = St.muted, modifier = Modifier.size(18.dp))
        }
    }
}
