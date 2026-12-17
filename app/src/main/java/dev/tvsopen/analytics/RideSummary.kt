package dev.tvsopen.analytics

/**
 * Aggregated ride summary produced at ride end.
 *
 * Combines telemetry, analytics, and wear estimates into a single
 * persistable/syncable record. Used by RideSync for Firestore push
 * and by the UI for ride history display.
 */
data class RideSummary(
    val startMs: Long = 0,
    val endMs: Long = 0,
    val distanceKm: Float = 0f,
    val durationMs: Long = 0,
    val avgSpeedKmh: Float = 0f,
    val maxSpeedKmh: Float = 0f,
    val avgRpm: Float = 0f,
    val maxRpm: Float = 0f,
    val fuelEconomyKmL: Float = 0f,
    val fuelUsedL: Float = 0f,
    val ecoScore: Int = 0,
    val cityKm: Float = 0f,
    val highwayKm: Float = 0f,
    val idleKm: Float = 0f,
    val cityEconomyKmL: Float = 0f,
    val highwayEconomyKmL: Float = 0f,
    val startLat: Double = 0.0,
    val startLng: Double = 0.0,
    val endLat: Double = 0.0,
    val endLng: Double = 0.0,
    val anomalyCount: Int = 0,
    val componentWearEnginePct: Float = 0f,
    val componentWearBrakePct: Float = 0f,
    val componentWearTirePct: Float = 0f,
    val co2g: Double = 0.0,
    val fuelCost: Float = 0f,
)
