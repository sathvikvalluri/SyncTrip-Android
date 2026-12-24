/*
 Trips (Figma: 01 Trips)
 Every trip from the backend, grouped into Now, Upcoming, and Past. Tapping a
 trip opens its Day plan. The Now card shows today's next activity from that
 trip's activities. End dates, traveller avatars and the fork line are not
 shown because the backend has no data for them yet; + (new trip) is a later
 feature and is inactive.
 */
package app.synctrip.ui.trips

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.synctrip.data.TripListStore
import app.synctrip.model.Activity
import app.synctrip.model.TimeText
import app.synctrip.model.Trip
import app.synctrip.model.TripSection
import app.synctrip.model.TripToday
import app.synctrip.ui.components.CapsLabel
import app.synctrip.ui.components.EmptyState
import app.synctrip.ui.components.Hairline
import app.synctrip.ui.components.stCard
import app.synctrip.ui.theme.St

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripsScreen(list: TripListStore, onOpen: (Trip) -> Unit) {
    LaunchedEffect(Unit) { list.load() }

    PullToRefreshBox(
        isRefreshing = list.isLoading && list.hasLoaded,
        onRefresh = { list.refresh() },
        modifier = Modifier.fillMaxSize().background(St.ground),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 24.dp),
        ) {
            Header()
            Spacer(Modifier.height(22.dp))

            val sections = list.sections
            val error = list.loadError
            when {
                list.isLoading && !list.hasLoaded -> Box(Modifier.fillMaxWidth().padding(top = 40.dp), Alignment.Center) {
                    CircularProgressIndicator(color = St.forest)
                }
                error != null && !list.hasLoaded ->
                    EmptyState(Icons.Outlined.WifiOff, "Couldn’t load trips", error, "Retry") { list.refresh() }
                sections.isEmpty ->
                    EmptyState(Icons.Outlined.Luggage, "No trips yet", "Trips you create will show up here.")
                else -> Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    if (sections.now.isNotEmpty()) {
                        Section(TripSection.NOW) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                sections.now.forEach { trip ->
                                    NowTripCard(trip, list.nowActivities[trip.id]) { onOpen(trip) }
                                }
                            }
                        }
                    }
                    if (sections.upcoming.isNotEmpty()) Section(TripSection.UPCOMING) { TripList(sections.upcoming, onOpen) }
                    if (sections.past.isNotEmpty()) Section(TripSection.PAST) { TripList(sections.past, onOpen) }
                }
            }
        }
    }

    val refreshError = list.loadError
    if (refreshError != null && list.hasLoaded) {
        AlertDialog(
            onDismissRequest = { list.loadError = null },
            confirmButton = { TextButton(onClick = { list.loadError = null }) { Text("OK", color = St.forest) } },
            title = { Text("Couldn’t refresh trips") },
            text = { Text(refreshError) },
        )
    }
}

@Composable
private fun Header() {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Trips", color = St.ink, fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.68).sp,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        // New trip is a later feature
        Box(
            Modifier.size(48.dp).alpha(0.9f).clip(CircleShape).background(St.forest)
                .semantics { contentDescription = "New trip, coming soon" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Add, null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun Section(section: TripSection, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CapsLabel(section.title, Modifier.semantics { heading() })
        content()
    }
}

// White card of rows, divided by hairlines
@Composable
private fun TripList(trips: List<Trip>, onOpen: (Trip) -> Unit) {
    Column(Modifier.fillMaxWidth().stCard()) {
        trips.forEachIndexed { index, trip ->
            if (index > 0) Hairline()
            TripRow(trip) { onOpen(trip) }
        }
    }
}

// Dark green card for a trip happening now
@Composable
private fun NowTripCard(trip: Trip, activities: List<Activity>?, onClick: () -> Unit) {
    val today = activities?.let { TripToday(it) }
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(St.forest)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(20.dp),
    ) {
        val day = today?.dayNumber
        if (today != null && day != null) {
            Text(
                "Day $day of ${today.dayCount}", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
            Spacer(Modifier.height(14.dp))
        }
        Text(trip.name, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.52).sp)
        Text(
            "${trip.startText()} · ${trip.destination}", color = Color.White.copy(alpha = 0.72f), fontSize = 15.sp,
            modifier = Modifier.padding(top = 4.dp),
        )
        if (today != null) {
            Box(Modifier.padding(vertical = 14.dp).fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.18f)))
            CapsLabel("Today in ${trip.destination}", color = Color.White.copy(alpha = 0.6f))
            Text(
                todayLine(today), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

private fun todayLine(today: TripToday): String {
    val next = today.next ?: return if (today.hasPlansToday) "Nothing else planned today" else "No plans today"
    return if (today.nextHasStarted) "Now: ${next.title} until ${TimeText.time(next.end)}"
    else "Next: ${next.title} at ${TimeText.time(next.start)}"
}

// Row in the Upcoming / Past lists
@Composable
private fun TripRow(trip: Trip, onClick: () -> Unit) {
    val base = "${trip.startText()} · ${trip.destination}"
    val subtitle = if (trip.isCancelled) "Cancelled · $base" else base
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(trip.name, color = St.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = St.muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Outlined.ChevronRight, null, tint = St.muted, modifier = Modifier.size(20.dp))
    }
}
