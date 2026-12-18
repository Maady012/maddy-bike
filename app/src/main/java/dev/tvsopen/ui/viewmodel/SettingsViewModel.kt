package dev.tvsopen.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import dev.tvsopen.prefs.RidePrefs
import dev.tvsopen.ui.theme.ThemePrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class SettingsViewModel(private val context: Context) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState

    init {
        loadSettings()
    }

    private fun loadSettings() {
        val prefs = RidePrefs.load(context)
        val darkTheme = ThemePrefs.isDarkTheme(context)

        _uiState.value = SettingsUiState(
            darkTheme = darkTheme,
            autoConnect = prefs.autoConnect,
            onlySmartXonnect = prefs.onlySmartXonnect,
            navigationMirroring = prefs.navigationMirroring,
            mirrorPhoneCalls = prefs.mirrorPhoneCalls,
            mirrorMessages = prefs.mirrorMessages,
            mirrorAnyAppNotifications = prefs.mirrorAnyAppNotifications,
            mirrorMessageText = prefs.mirrorMessageText,
            mirrorCallDetails = prefs.mirrorCallDetails,
            keepScreenOn = prefs.keepScreenOn,
            findMyEnabled = prefs.findMyEnabled,
            riderName = prefs.riderName,
        )
    }

    fun setDarkTheme(enabled: Boolean) {
        ThemePrefs.setDarkTheme(context, enabled)
        _uiState.value = _uiState.value.copy(darkTheme = enabled)
    }

    fun setAutoConnect(enabled: Boolean) {
        val prefs = RidePrefs.load(context)
        prefs.autoConnect = enabled
        _uiState.value = _uiState.value.copy(autoConnect = enabled)
    }

    fun setOnlySmartXonnect(enabled: Boolean) {
        val prefs = RidePrefs.load(context)
        prefs.onlySmartXonnect = enabled
        _uiState.value = _uiState.value.copy(onlySmartXonnect = enabled)
    }

    fun setNavigationMirroring(enabled: Boolean) {
        val prefs = RidePrefs.load(context)
        prefs.navigationMirroring = enabled
        _uiState.value = _uiState.value.copy(navigationMirroring = enabled)
    }

    fun setMirrorPhoneCalls(enabled: Boolean) {
        val prefs = RidePrefs.load(context)
        prefs.mirrorPhoneCalls = enabled
        _uiState.value = _uiState.value.copy(mirrorPhoneCalls = enabled)
    }

    fun setMirrorMessages(enabled: Boolean) {
        val prefs = RidePrefs.load(context)
        prefs.mirrorMessages = enabled
        _uiState.value = _uiState.value.copy(mirrorMessages = enabled)
    }

    fun setMirrorAnyAppNotifications(enabled: Boolean) {
        val prefs = RidePrefs.load(context)
        prefs.mirrorAnyAppNotifications = enabled
        _uiState.value = _uiState.value.copy(mirrorAnyAppNotifications = enabled)
    }

    fun setMirrorMessageText(enabled: Boolean) {
        val prefs = RidePrefs.load(context)
        prefs.mirrorMessageText = enabled
        _uiState.value = _uiState.value.copy(mirrorMessageText = enabled)
    }

    fun setMirrorCallDetails(enabled: Boolean) {
        val prefs = RidePrefs.load(context)
        prefs.mirrorCallDetails = enabled
        _uiState.value = _uiState.value.copy(mirrorCallDetails = enabled)
    }

    fun setKeepScreenOn(enabled: Boolean) {
        val prefs = RidePrefs.load(context)
        prefs.updateKeepScreenOn(enabled)
        _uiState.value = _uiState.value.copy(keepScreenOn = enabled)
    }

    fun setFindMyEnabled(enabled: Boolean) {
        val prefs = RidePrefs.load(context)
        prefs.updateFindMyEnabled(enabled)
        _uiState.value = _uiState.value.copy(findMyEnabled = enabled)
    }

    fun setRiderName(name: String?) {
        val prefs = RidePrefs.load(context)
        prefs.updateRiderName(name)
        _uiState.value = _uiState.value.copy(riderName = name)
    }

    fun signOut() {
        // Firebase sign out logic
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(context) as T
        }
    }
}

data class SettingsUiState(
    val darkTheme: Boolean = false,
    val autoConnect: Boolean = false,
    val onlySmartXonnect: Boolean = false,
    val navigationMirroring: Boolean = true,
    val mirrorPhoneCalls: Boolean = true,
    val mirrorMessages: Boolean = false,
    val mirrorAnyAppNotifications: Boolean = false,
    val mirrorMessageText: Boolean = false,
    val mirrorCallDetails: Boolean = false,
    val keepScreenOn: Boolean = false,
    val findMyEnabled: Boolean = false,
    val riderName: String? = null,
)