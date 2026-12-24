package app.synctrip

import app.synctrip.data.ActivityApi
import app.synctrip.data.ApiException
import app.synctrip.model.Activity
import app.synctrip.model.ActivityType
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.time.Instant

class ActivityApiTest {
    private lateinit var server: MockWebServer
    private lateinit var api: ActivityApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = ActivityApi(server.url("/").toString())
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun listsActivities() = runTest {
        server.enqueue(MockResponse().setBody(
            """{"activities":[{"id":"a7c61442-18e3-496e-8d81-d16b75412813","version":2,"type":"food","title":"Lunch",
               "start":"2027-01-01T12:00:00Z","end":"2027-01-01T13:00:00Z","details":{},"notes":""}],"legacy_activity_count":1}"""
        ))
        val response = api.list("trip001")
        assertEquals("/api/v1/trips/trip001/activities", server.takeRequest().path)
        assertEquals(2, response.activities.single().version)
        assertEquals(1, response.legacyActivityCount)
    }

    @Test
    fun updatesUseThePutPath() = runTest {
        val activity = Activity(type = ActivityType.FOOD, title = "Lunch", version = 2,
            start = Instant.parse("2027-01-01T12:00:00Z"), end = Instant.parse("2027-01-01T13:00:00Z"))
        server.enqueue(MockResponse().setBody(ActivityApi.json.encodeToString(Activity.serializer(), activity.copy(version = 3))))
        val saved = api.save(activity, "trip001", isNew = false)
        val request = server.takeRequest()
        assertEquals("PUT", request.method)
        assertEquals("/api/v1/trips/trip001/activities/${activity.id}", request.path)
        assertTrue(request.body.readUtf8().contains("\"version\":2"))
        assertEquals(3, saved.version)
    }

    @Test
    fun conflictsExplainWhatToDo() = runTest {
        server.enqueue(MockResponse().setResponseCode(409))
        try {
            api.delete(java.util.UUID.randomUUID(), "trip001")
            fail("expected a conflict")
        } catch (e: ApiException) {
            assertTrue(e.message!!.startsWith("This activity or trip changed"))
        }
    }
}
