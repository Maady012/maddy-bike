package dev.tvsopen.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.tvsopen.transport.Discovered
import dev.tvsopen.transport.ScooterScanner
import dev.tvsopen.protocol.VehicleModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ScanViewModel(private val context: Context) : ViewModel() {

    private val _uiState = MutableStateFlow(ScanUiState())
    val uiState: StateFlow<ScanUiState> = _uiState

    private val scanner = ScooterScanner(context)

    init {
        startScan()
    }

    fun startScan() {
        viewModelScope.launch {
            _uiState.value = ScanUiState(isScanning = true, devices = emptyList())
            scanner.start(onlySmartXonnect = false)
            scanner.state.collect { scanState ->
                _uiState.value = ScanUiState(
                    isScanning = scanState.scanning,
                    devices = scanState.devices.map { d ->
                        ScannedDevice(
                            name = d.name ?: "Unknown",
                            address = d.address,
                            rssi = d.rssi,
                            isJupiter = d.guessedModel == VehicleModel.JUPITER_125 || d.guessedModel == VehicleModel.JUPITER_110,
                        )
                    },
                    error = scanState.error,
                )
            }
        }
    }

    fun stopScan() {
        scanner.stop()
        _uiState.value = _uiState.value.copy(isScanning = false)
    }

    fun connectToDevice(address: String) {
        // Connect logic via ScooterBleService
    }
}

data class ScanUiState(
    val isScanning: Boolean = false,
    val devices: List<ScannedDevice> = emptyList(),
    val error: String? = null,
)

data class ScannedDevice(
    val name: String,
    val address: String,
    val rssi: Int,
    val isJupiter: Boolean,
)