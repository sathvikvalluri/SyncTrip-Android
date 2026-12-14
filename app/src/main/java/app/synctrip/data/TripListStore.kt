/*
 All trips for the Trips page, plus the activities of trips happening now
 so their card can show today's next activity.
 */
package app.synctrip.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.synctrip.model.Activity
import app.synctrip.model.Trip
import app.synctrip.model.TripSection
import app.synctrip.model.TripSections
import kotlinx.coroutines.launch

class TripListStore(
    private val api: ActivityApi?,
    previewTrips: List<Trip>? = null,
    previewNowActivities: Map<String, List<Activity>> = emptyMap(),
) : ViewModel() {
    var trips by mutableStateOf(previewTrips ?: emptyList())
        private set
    var isLoading by mutableStateOf(false)
        private set
    var hasLoaded by mutableStateOf(previewTrips != null)
        private set
    var loadError by mutableStateOf<String?>(null)
    // Activities for each trip in Now, by trip ID. Missing if they couldn't load.
    var nowActivities by mutableStateOf(previewNowActivities)
        private set

    val sections: TripSections get() = TripSections(trips)

    fun refresh() {
        viewModelScope.launch { load() }
    }

    suspend fun load() {
        val api = api ?: return
        if (isLoading) return
        isLoading = true
        loadError = null
        try {
            val list = api.listTrips()
            val loaded = mutableMapOf<String, List<Activity>>()
            for (trip in list.filter { it.section() == TripSection.NOW }) {
                // The trip list still shows if one trip's activities fail to load
                runCatching { api.list(trip.id) }.getOrNull()?.let { loaded[trip.id] = it.activities }
            }
            trips = list
            nowActivities = loaded
            hasLoaded = true
        } catch (e: Exception) {
            loadError = e.message ?: "Couldn’t load trips."
        } finally {
            isLoading = false
        }
    }
}
