package dev.tvsopen.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import dev.tvsopen.ui.theme.MaddyBike
import dev.tvsopen.ui.screens.HomeScreen
import dev.tvsopen.ui.screens.TelemetryUiState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaddyBike {
                androidx.compose.material3.Surface {
                    HomeScreen(
                        onStartRide = { },
                        onEndRide = { },
                        onPauseRide = { },
                        isRideActive = false,
                        isConnected = false,
                        telemetry = TelemetryUiState(),
                    )
                }
            }
        }
    }
}