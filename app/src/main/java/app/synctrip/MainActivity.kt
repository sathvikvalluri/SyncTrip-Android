package app.synctrip

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import app.synctrip.data.ActivityApi
import app.synctrip.data.TripListStore
import app.synctrip.data.TripStore
import app.synctrip.ui.Root
import app.synctrip.ui.theme.SyncTripTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Light background, so dark status and navigation bar icons
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        val api = ActivityApi(BuildConfig.API_URL)
        setContent {
            SyncTripTheme {
                val store = viewModel { TripStore(api, BuildConfig.TRIP_ID) }
                val trips = viewModel { TripListStore(api) }
                Root(store, trips)
            }
        }
    }
}
