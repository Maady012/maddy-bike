package dev.tvsopen.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.tvsopen.analytics.AnalyticsDatabase
import dev.tvsopen.analytics.RideSessionEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class HistoryViewModel(private val context: Context) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState

    private val dao = AnalyticsDatabase.get(context).dao()

    init {
        observeRides()
    }

    private fun observeRides() {
        viewModelScope.launch {
            dao.observeAllRides().collect { rides ->
                _uiState.value = _uiState.value.copy(rides = rides, isLoading = false)
            }
        }
    }

    fun loadMore() {
        // Implement pagination if needed
    }

    fun deleteRide(rideId: Long) {
        viewModelScope.launch {
            // dao.deleteRide(rideId) - not implemented in DAO
        }
    }

    fun exportGpx(rideId: Long) {
        viewModelScope.launch {
            val ride = dao.getWaypointsForRideOnce(rideId)
            // Export GPX logic
        }
    }

    class Factory(private val context: Context) : androidx.lifecycle.ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(context) as T
        }
    }
}

data class HistoryUiState(
    val rides: List<RideSessionEntity> = emptyList(),
    val isLoading: Boolean = true,
    val hasMore: Boolean = true,
)