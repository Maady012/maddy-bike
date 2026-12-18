package dev.tvsopen.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.tvsopen.protocol.DriverRegistry
import dev.tvsopen.protocol.VehicleModel
import dev.tvsopen.session.Session
import dev.tvsopen.transport.ConnectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class HomeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState

    init {
        observeSession()
    }

    private fun observeSession() {
        viewModelScope.launch {
            combine(
                Session.telemetry,
                Session.connection,
                Session.hud,
            ) { telemetry, connection, hud ->
                val model = connection.model
                val driver = DriverRegistry.forModel(model)
                val fuelBarMax = if (model == VehicleModel.JUPITER_125) 8 else 6

                _uiState.value = HomeUiState(
                    isConnected = connection.state == ConnectionState.CONNECTED,
                    modelName = model.displayName,
                    speed = telemetry.speedKmh?.toFloat() ?: 0f,
                    rpm = telemetry.engineRpm?.toFloat() ?: 0f,
                    fuelBars = telemetry.fuelBars ?: 0,
                    fuelBarMax = fuelBarMax,
                    batteryVoltage = telemetry.batteryVoltage?.toFloat() ?: 0f,
                    engineTemp = telemetry.engineTempC?.toFloat() ?: 0f,
                    dte = telemetry.distanceToEmptyKm?.toFloat() ?: 0f,
                    ecoScore = calculateEcoScore(telemetry),
                    rideDuration = calculateRideDuration(),
                    rideDistance = calculateRideDistance(telemetry),
                    isRideActive = Session.rideMode.value,
                    hudActive = hud.active,
                    hudInstruction = hud.instructionTitle,
                    hudDistance = hud.distanceMeters,
                    hudEta = hud.etaMinutes,
                )
            }.collect { }
        }
    }

    private fun calculateEcoScore(telemetry: dev.tvsopen.session.Telemetry): Int {
        // Simple eco score based on smooth riding
        var score = 70
        telemetry.throttlePercent?.let { throttle ->
            if (throttle < 30) score += 10
            else if (throttle > 70) score -= 10
        }
        telemetry.averageSpeedKmh?.let { avgSpeed ->
            if (avgSpeed in 35..50) score += 10
            else if (avgSpeed > 60) score -= 5
        }
        return score.coerceIn(0, 100)
    }

    private fun calculateRideDuration(): Long {
        // This would come from RideTrackerManager
        return 0L
    }

    private fun calculateRideDistance(telemetry: dev.tvsopen.session.Telemetry): Float {
        return telemetry.connectedDistanceKm()?.toFloat() ?: 0f
    }

    fun onStartRide() {
        Session.setRideMode(true)
    }

    fun onEndRide() {
        Session.setRideMode(false)
    }

    fun onPauseRide() {
        // Pause logic
    }
}

data class HomeUiState(
    val isConnected: Boolean = false,
    val modelName: String = "Jupiter 125",
    val speed: Float = 0f,
    val rpm: Float = 0f,
    val fuelBars: Int = 0,
    val fuelBarMax: Int = 6,
    val batteryVoltage: Float = 0f,
    val engineTemp: Float = 0f,
    val dte: Float = 0f,
    val ecoScore: Int = 0,
    val rideDuration: Long = 0,
    val rideDistance: Float = 0f,
    val isRideActive: Boolean = false,
    val hudActive: Boolean = false,
    val hudInstruction: String? = null,
    val hudDistance: Int = -1,
    val hudEta: Int = 0,
)