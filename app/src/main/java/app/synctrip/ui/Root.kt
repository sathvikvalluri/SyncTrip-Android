/*
 Root of the app
 Shows the selected page above the bottom menu bar, and screens opened from
 it (activity details, the add / edit form) on top, covering the bar as in
 Figma 06. Tapping a trip on the Trips page selects it and opens its Day plan.
 The Day plan's "Waiting for Leaders' approval" alert opens Votes, and the
 Votes item shows how many activities are waiting (Figma 09).
 */
package app.synctrip.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.synctrip.data.TripListStore
import app.synctrip.data.TripStore
import app.synctrip.model.Activity
import app.synctrip.model.Page
import app.synctrip.ui.activity.ActivityDetailScreen
import app.synctrip.ui.activity.ActivityFormScreen
import app.synctrip.ui.dayplan.DayPlanScreen
import app.synctrip.ui.dayplan.PlanState
import app.synctrip.ui.theme.St
import app.synctrip.ui.trips.TripsScreen
import app.synctrip.ui.votes.VotesScreen
import java.util.UUID

private sealed interface Screen {
    data object Tabs : Screen
    data class Detail(val id: UUID) : Screen
    data class Form(val activity: Activity, val isNew: Boolean, val fromDetail: Boolean) : Screen
}

@Composable
fun Root(store: TripStore, trips: TripListStore) {
    var page by remember { mutableStateOf(Page.start) }
    val stack = remember { mutableStateListOf<Screen>(Screen.Tabs) }
    // Day plan's selected day and the 08 "Saved" toast, kept while other screens are open
    val plan = remember { PlanState() }

    fun pop(count: Int = 1) = repeat(count) { if (stack.size > 1) stack.removeAt(stack.lastIndex) }

    BackHandler(enabled = stack.size > 1) { pop() }

    // Name and destination for the selected trip (the launch trip comes from synctrip.tripId)
    LaunchedEffect(Unit) { if (!trips.hasLoaded) trips.load() }
    LaunchedEffect(trips.trips) { store.useDetails(trips.trips) }

    AnimatedContent(
        targetState = stack.last(),
        transitionSpec = {
            val forward = targetState !is Screen.Tabs && (initialState is Screen.Tabs || targetState is Screen.Form)
            if (forward) {
                (slideInHorizontally { it / 3 } + fadeIn()) togetherWith fadeOut()
            } else {
                fadeIn() togetherWith (slideOutHorizontally { it / 3 } + fadeOut())
            }
        },
        label = "screens",
    ) { screen ->
        when (screen) {
            Screen.Tabs -> Scaffold(
                containerColor = St.ground,
                bottomBar = {
                    Box(Modifier.navigationBarsPadding()) {
                        MenuBar(page, votesBadge = store.pendingCount) { page = it }
                    }
                },
            ) { padding ->
                Box(Modifier.padding(padding)) {
                    when (page) {
                        Page.TRIPS -> TripsScreen(trips) { trip ->
                            store.select(trip)
                            page = page.select(Page.PLAN)
                        }
                        Page.VOTES -> VotesScreen(tripName = store.trip?.name ?: "Iceland Ring Road")
                        // Map and Settings are inactive in the bar until they have screens
                        Page.PLAN, Page.MAP, Page.SETTINGS -> DayPlanScreen(
                            store = store,
                            plan = plan,
                            openVotes = { page = page.select(Page.VOTES) },
                            openActivity = { stack.add(Screen.Detail(it)) },
                            newActivity = { stack.add(Screen.Form(it, isNew = true, fromDetail = false)) },
                        )
                    }
                }
            }

            is Screen.Detail -> ActivityDetailScreen(
                store = store,
                activityId = screen.id,
                onBack = { pop() },
                onEdit = { stack.add(Screen.Form(it, isNew = false, fromDetail = true)) },
            )

            is Screen.Form -> ActivityFormScreen(
                activity = screen.activity,
                isNew = screen.isNew,
                onCancel = { pop() },
                onSave = { draft ->
                    val saved = store.save(draft, isNew = screen.isNew)
                    // After Review & save the Day plan shows the result (Figma 08 / 09)
                    plan.didSave(saved, previous = if (screen.isNew) null else screen.activity)
                    pop(if (screen.fromDetail) 2 else 1)
                },
                onDelete = if (screen.isNew) null else suspend {
                    store.delete(screen.activity.id)
                    pop(if (screen.fromDetail) 2 else 1)
                },
            )
        }
    }
}
