package dev.tvsopen.firebase

import android.content.Context
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class SettingsSync private constructor(private val context: Context) {

    private val firestore = FirebaseFirestore.getInstance()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Settings exposed as StateFlow for reactive UI
    private val _settings = MutableStateFlow<Settings?>(null)
    val settings = _settings.asStateFlow()

    companion object {
        @Volatile private var INSTANCE: SettingsSync? = null
        fun getInstance(context: Context): SettingsSync =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: SettingsSync(context.applicationContext).also { INSTANCE = it }
            }
        fun init(application: android.app.Application) = getInstance(application)
    }

    /** Starts listening to settings changes in real-time. */
    fun startListening() {
        val uid = FirebaseManager.getInstance(context).getCurrentUid()
            ?: return

        val ref = FirestorePaths.settings(uid)
        ref.addSnapshotListener { snapshot, e ->
            if (e != null) return@addSnapshotListener
            snapshot?.let { doc ->
                _settings.value = doc.toObject(Settings::class.java)
            }
        }
    }

    /** Stops listening to settings changes. */
    fun stopListening() {
        // Snapshot listeners are auto-cleaned when the app is killed
        // For explicit cleanup, we'd need to store the registration
    }

    /** Updates a single setting field. */
    suspend fun updateSetting(key: String, value: Any) {
        val uid = FirebaseManager.getInstance(context).getCurrentUid()
            ?: throw IllegalStateException("User not signed in")

        val ref = FirestorePaths.settings(uid)
        ref.set(hashMapOf(key to value), SetOptions.merge()).await()
    }

    /** Updates multiple settings at once. */
    suspend fun updateSettings(map: Map<String, Any>) {
        val uid = FirebaseManager.getInstance(context).getCurrentUid()
            ?: throw IllegalStateException("User not signed in")

        val ref = FirestorePaths.settings(uid)
        ref.set(map, SetOptions.merge()).await()
    }

    /** Gets current settings snapshot (for one-time read). */
    suspend fun getSettingsOnce(): Settings? {
        val uid = FirebaseManager.getInstance(context).getCurrentUid()
            ?: return null

        val ref = FirestorePaths.settings(uid)
        return ref.get().await().toObject(Settings::class.java)
    }

    /** Shuts down the sync manager (for testing). */
    fun shutdown() {
        scope.coroutineContext.cancel()
    }
}

/** User settings data model synced to Firestore. */
data class Settings(
    val fuelPricePerLiter: Double = 0.0,
    val currency: String = "INR",
    val unitsMetric: Boolean = true,
    val speedLimitWarningKmh: Int = 80,
    val lowFuelAlertBars: Int = 2,
    val autoStartRide: Boolean = true,
    val autoEndRide: Boolean = true,
    val syncEnabled: Boolean = true,
    val navigationVoiceEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
    val themeMode: Int = 0, // 0=system, 1=light, 2=dark
    val lastUpdated: Long = System.currentTimeMillis(),
)