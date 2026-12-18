package dev.tvsopen.firebase

import android.content.Context
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import dev.tvsopen.analytics.RideSummary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.HashMap

class RideSync private constructor(private val context: Context) {

    private val firestore = FirebaseFirestore.getInstance()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        @Volatile private var INSTANCE: RideSync? = null
        fun getInstance(context: Context): RideSync =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: RideSync(context.applicationContext).also { INSTANCE = it }
            }
        fun init(application: android.app.Application) = getInstance(application)
    }

    /**
     * Pushes a ride summary to Firestore.
     * Uses the ride start timestamp as document ID for chronological ordering.
     */
    suspend fun pushRide(ride: RideSummary) {
        val uid = FirebaseManager.getInstance(context).getCurrentUid()
            ?: throw IllegalStateException("User not signed in")

        val rideId = FirestorePaths.rideId(ride.startMs)
        val ref = FirestorePaths.ride(uid, rideId)

        val data = rideToMap(ride)
        data["syncedAt"] = System.currentTimeMillis()
        data["uid"] = uid

        // Use merge to allow partial updates if needed
        ref.set(data, SetOptions.merge()).await()
    }

    /**
     * Pushes multiple rides in a batch (for initial sync or backfill).
     */
    suspend fun pushRides(rides: List<RideSummary>) {
        val uid = FirebaseManager.getInstance(context).getCurrentUid()
            ?: throw IllegalStateException("User not signed in")

        val batch = firestore.batch()
        for (ride in rides) {
            val rideId = FirestorePaths.rideId(ride.startMs)
            val ref = FirestorePaths.ride(uid, rideId)
            val data = rideToMap(ride)
            data["syncedAt"] = System.currentTimeMillis()
            data["uid"] = uid
            batch.set(ref, data, SetOptions.merge())
        }
        batch.commit().await()
    }

    /** Converts RideSummary to a Firestore-compatible Map. */
    private fun rideToMap(ride: RideSummary): HashMap<String, Any> {
        val map = HashMap<String, Any>()
        map["startMs"] = ride.startMs
        map["endMs"] = ride.endMs
        map["distanceKm"] = ride.distanceKm
        map["durationMs"] = ride.durationMs
        map["avgSpeedKmh"] = ride.avgSpeedKmh
        map["maxSpeedKmh"] = ride.maxSpeedKmh
        map["avgRpm"] = ride.avgRpm
        map["maxRpm"] = ride.maxRpm
        map["fuelEconomyKmL"] = ride.fuelEconomyKmL
        map["fuelUsedL"] = ride.fuelUsedL
        map["ecoScore"] = ride.ecoScore
        map["cityKm"] = ride.cityKm
        map["highwayKm"] = ride.highwayKm
        map["idleKm"] = ride.idleKm
        map["cityEconomyKmL"] = ride.cityEconomyKmL
        map["highwayEconomyKmL"] = ride.highwayEconomyKmL
        map["startLat"] = ride.startLat
        map["startLng"] = ride.startLng
        map["endLat"] = ride.endLat
        map["endLng"] = ride.endLng
        map["anomalyCount"] = ride.anomalyCount
        map["componentWearEnginePct"] = ride.componentWearEnginePct
        map["componentWearBrakePct"] = ride.componentWearBrakePct
        map["componentWearTirePct"] = ride.componentWearTirePct
        map["co2g"] = ride.co2g
        map["fuelCost"] = ride.fuelCost
        return map
    }

    /** Shuts down the sync manager (for testing). */
    fun shutdown() {
        scope.coroutineContext.cancel()
    }
}