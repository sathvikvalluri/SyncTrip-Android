/*
 Client for the SyncTrip backend (/api/v1/trips). Same requests and error
 messages as the iOS app's ActivityAPI.
 */
package app.synctrip.data

import app.synctrip.model.Activity
import app.synctrip.model.Trip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

@Serializable
data class ActivityListResponse(
    val activities: List<Activity>,
    @SerialName("legacy_activity_count") val legacyActivityCount: Int = 0,
)

@Serializable
private data class TripListResponse(val trips: List<Trip>)

class ApiException(message: String) : Exception(message)

class ActivityApi(
    private val baseUrl: String,
    private val client: OkHttpClient = defaultClient,
) {
    // Trip metadata only (no activities), for the Trips page
    suspend fun listTrips(): List<Trip> {
        val body = request(emptyList(), "GET", expected = 200)
        return json.decodeFromString<TripListResponse>(body).trips
    }

    suspend fun list(tripId: String): ActivityListResponse {
        val body = request(listOf(tripId, "activities"), "GET", expected = 200)
        return json.decodeFromString(body)
    }

    suspend fun save(activity: Activity, tripId: String, isNew: Boolean): Activity {
        val path = if (isNew) listOf(tripId, "activities") else listOf(tripId, "activities", activity.id.lower())
        val body = request(
            path, if (isNew) "POST" else "PUT",
            body = json.encodeToString(Activity.serializer(), activity),
            expected = if (isNew) 201 else 200,
        )
        return json.decodeFromString(body)
    }

    suspend fun delete(id: UUID, tripId: String) {
        request(listOf(tripId, "activities", id.lower()), "DELETE", expected = 204)
    }

    // Any request under /api/v1/trips
    private suspend fun request(path: List<String>, method: String, body: String? = null, expected: Int): String {
        val base = baseUrl.toHttpUrlOrNull()
            ?: throw ApiException("Check the API URL (synctrip.apiUrl in the Gradle properties).")
        val url: HttpUrl = path.fold(base.newBuilder().addPathSegments("api/v1/trips")) { builder, segment ->
            builder.addPathSegment(segment)
        }.build()
        val requestBody = body?.toRequestBody(jsonType)
        val request = Request.Builder().url(url).method(method, requestBody).build()

        return withContext(Dispatchers.IO) {
            try {
                client.newCall(request).execute().use { response ->
                    if (response.code != expected) throw ApiException(message(response.code))
                    response.body?.string().orEmpty()
                }
            } catch (e: IOException) {
                throw ApiException("Couldn’t reach the server at $baseUrl. Check that the backend is running.")
            }
        }
    }

    private fun message(code: Int) = when (code) {
        404 -> "The trip or activity was not found. Check the trip ID and refresh."
        409 -> "This activity or trip changed. Keep a copy of your edits, close the form, refresh the itinerary, and reopen the latest activity."
        422 -> "Check the title (1–200 characters), notes (up to 5,000), details (up to 2,000 per value), and start/end times."
        503 -> "The database is unavailable. Your activity has not been confirmed saved. Try again."
        else -> "The request failed (HTTP $code). Try again."
    }

    private fun UUID.lower() = toString().lowercase()

    companion object {
        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            explicitNulls = false   // a new activity has no version yet; leave it out
        }
        private val jsonType = "application/json".toMediaType()
        private val defaultClient = OkHttpClient.Builder()
            .callTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}
