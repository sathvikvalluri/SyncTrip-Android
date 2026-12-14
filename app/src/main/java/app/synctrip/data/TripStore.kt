/*
 The selected trip and its activities. The Trips page picks the trip with
 select(); the Day plan and activity screens read and edit its activities.
 */
package app.synctrip.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.synctrip.model.Activity
import app.synctrip.model.Trip
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

class TripStore(
    private val api: ActivityApi?,
    tripId: String,
    previewActivities: List<Activity>? = null,
    previewTrip: Trip? = null,
) : ViewModel() {
    var activities by mutableStateOf(previewActivities ?: emptyList())
        private set
    var isLoading by mutableStateOf(false)
        private set
    var hasLoaded by mutableStateOf(previewActivities != null)
        private set
    var legacyActivityCount by mutableStateOf(0)
        private set
    var loadError by mutableStateOf<String?>(null)
    var tripId by mutableStateOf(previewTrip?.id ?: tripId)
        private set
    // Name and destination of the selected trip, once known from the trip list
    var trip by mutableStateOf(previewTrip)
        private set

    private var mutationGeneration = 0
    // Identifies the refresh in flight; select() drops it so the new trip can load
    private var loadCount = 0
    private var activeLoad: Int? = null

    fun days(zone: ZoneId = ZoneId.systemDefault()): List<LocalDate> =
        activities.map { it.localDate(zone) }.toSortedSet().toList()

    fun schedule(day: LocalDate, zone: ZoneId = ZoneId.systemDefault()): List<Activity> =
        activities.filter { it.localDate(zone) == day }.sortedBy { it.start }

    fun activity(id: UUID): Activity? = activities.firstOrNull { it.id == id }

    // Activities waiting for Leaders' approval (Votes badge, Day plan alert)
    val pendingCount: Int get() = activities.count { it.isPending }

    // Switch to another trip. Clears the old activities; the Day plan loads the new
    // ones when it appears. Picking the current trip keeps what is loaded.
    fun select(newTrip: Trip) {
        trip = newTrip
        if (newTrip.id == tripId) return
        tripId = newTrip.id
        activities = emptyList()
        legacyActivityCount = 0
        hasLoaded = false
        loadError = null
        isLoading = false
        // Results still in flight for the old trip are ignored
        activeLoad = null
        mutationGeneration += 1
    }

    // Fill in the current trip's name and destination from a fresh trip list
    fun useDetails(trips: List<Trip>) {
        trips.firstOrNull { it.id == tripId }?.let { trip = it }
    }

    fun refresh() {
        viewModelScope.launch { load() }
    }

    suspend fun load() {
        val api = api ?: return
        if (activeLoad != null) return
        loadCount += 1
        val load = loadCount
        activeLoad = load
        isLoading = true
        loadError = null
        val generation = mutationGeneration
        try {
            val response = api.list(tripId)
            // An older refresh response must not erase a save that just finished,
            // or fill in activities for a trip that is no longer selected.
            if (activeLoad == load && generation == mutationGeneration) {
                activities = response.activities
                legacyActivityCount = response.legacyActivityCount
                hasLoaded = true
            }
        } catch (e: Exception) {
            if (activeLoad == load) loadError = e.message ?: "Couldn’t load the itinerary."
        } finally {
            // After select(), a newer refresh may own the loading state
            if (activeLoad == load) {
                activeLoad = null
                isLoading = false
            }
        }
    }

    suspend fun save(activity: Activity, isNew: Boolean): Activity {
        val savedTrip = tripId
        val saved = api?.save(activity, savedTrip, isNew) ?: activity
        // Saved on the server; only show it if that trip is still selected
        if (savedTrip == tripId) {
            val index = activities.indexOfFirst { it.id == saved.id }
            activities = if (index >= 0) {
                activities.toMutableList().also { it[index] = saved }
            } else {
                activities + saved
            }
            mutationGeneration += 1
        }
        return saved
    }

    suspend fun delete(id: UUID) {
        val deletedTrip = tripId
        api?.delete(id, deletedTrip)
        if (deletedTrip != tripId) return
        activities = activities.filterNot { it.id == id }
        mutationGeneration += 1
    }
}
