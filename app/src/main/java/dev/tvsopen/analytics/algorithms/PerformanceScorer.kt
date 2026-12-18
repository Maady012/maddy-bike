package dev.tvsopen.analytics.algorithms

/**
 * Performance Scoring - Eco Score (0-100) and Component Wear Estimation.
 *
 * Eco-score weights:
 * - Smoothness: 30% (acceleration/deceleration variance)
 * - Avg speed efficiency: 25% (optimal speed range adherence)
 * - Idle time: 20% (percentage of ride at <5 km/h)
 * - Gear usage: 15% (appropriate gear for speed/RPM)
 * - Warm-up: 10% (first 2km penalty)
 *
 * Component wear:
 * - Engine hours from RPM × time
 * - Brake wear from deceleration events (>5 km/h/s)
 * - Tire wear from distance + lean angle estimation
 */
class PerformanceScorer {

    companion object {
        // Eco-score weights (sum = 1.0)
        private const val WEIGHT_SMOOTHNESS = 0.30f
        private const val WEIGHT_SPEED_EFFICIENCY = 0.25f
        private const val WEIGHT_IDLE_TIME = 0.20f
        private const val WEIGHT_GEAR_USAGE = 0.15f
        private const val WEIGHT_WARMUP = 0.10f

        // Optimal ranges
        private const val OPTIMAL_SPEED_MIN = 30f // km/h
        private const val OPTIMAL_SPEED_MAX = 55f // km/h
        private const val MAX_ACCEL_SMOOTH = 1.5f // km/h/s
        private const val MAX_DECEL_SMOOTH = -2.0f // km/h/s
        private const val IDLE_SPEED_THRESHOLD = 5f // km/h
        private const val WARMUP_DISTANCE_KM = 2f

        // Wear calculation constants
        private const val ENGINE_HOURS_PER_RPM_HOUR = 1.0 / 3600.0 // 1 hour at 3600 RPM = 1 engine hour
        private const val BRAKE_EVENT_THRESHOLD = 5.0f // km/h/s
        private const val TIRE_WEAR_PER_KM = 0.005f // % per km (baseline)
        private const val LEAN_ANGLE_MULTIPLIER = 1.5f // tire wear multiplier for leaning
    }

    /**
     * Computes eco-score for a ride (0-100).
     */
    fun computeEcoScore(
        speeds: List<Float>,
        rpms: List<Float>,
        gears: List<Int>,
        accelerations: List<Float>,
        timestamps: List<Long>,
        distanceKm: Float,
    ): Int {
        if (speeds.size < 10) return 50 // Default neutral

        val smoothnessScore = computeSmoothnessScore(accelerations)
        val speedEfficiencyScore = computeSpeedEfficiencyScore(speeds, distanceKm)
        val idleScore = computeIdleScore(speeds, timestamps)
        val gearScore = computeGearScore(speeds, rpms, gears)
        val warmupScore = computeWarmupScore(speeds, distanceKm)

        val weightedScore = (smoothnessScore * WEIGHT_SMOOTHNESS +
                speedEfficiencyScore * WEIGHT_SPEED_EFFICIENCY +
                idleScore * WEIGHT_IDLE_TIME +
                gearScore * WEIGHT_GEAR_USAGE +
                warmupScore * WEIGHT_WARMUP)

        return (weightedScore * 100f).coerceIn(0f, 100f).toInt()
    }

    private fun computeSmoothnessScore(accelerations: List<Float>): Float {
        if (accelerations.isEmpty()) return 0.5f

        var smoothCount = 0
        var totalCount = 0

        for (accel in accelerations) {
            if (accel <= MAX_ACCEL_SMOOTH && accel >= MAX_DECEL_SMOOTH) {
                smoothCount++
            }
            totalCount++
        }

        return if (totalCount > 0) smoothCount.toFloat() / totalCount else 0.5f
    }

    private fun computeSpeedEfficiencyScore(speeds: List<Float>, distanceKm: Float): Float {
        if (speeds.isEmpty() || distanceKm <= 0) return 0.5f

        var optimalDistance = 0f
        var totalDistance = 0f

        for (i in 1 until speeds.size) {
            val speed = speeds[i]
            val prevSpeed = speeds[i - 1]
            val avgSpeed = (speed + prevSpeed) / 2
            // Approximate distance per sample (assuming ~1Hz sampling)
            val sampleDistance = avgSpeed / 3600f // km per second
            totalDistance += sampleDistance

            if (avgSpeed >= OPTIMAL_SPEED_MIN && avgSpeed <= OPTIMAL_SPEED_MAX) {
                optimalDistance += sampleDistance
            }
        }

        return if (totalDistance > 0) optimalDistance / totalDistance else 0.5f
    }

    private fun computeIdleScore(speeds: List<Float>, timestamps: List<Long>): Float {
        if (speeds.size != timestamps.size || speeds.size < 2) return 0.5f

        var idleTime = 0L
        var totalTime = 0L

        for (i in 1 until speeds.size) {
            val dt = timestamps[i] - timestamps[i - 1]
            totalTime += dt
            if (speeds[i] < IDLE_SPEED_THRESHOLD) {
                idleTime += dt
            }
        }

        val idleRatio = if (totalTime > 0) idleTime.toFloat() / totalTime else 0f
        // Invert: less idle = better score
        return (1.0f - idleRatio.coerceIn(0f, 1f)).coerceIn(0f, 1f)
    }

    private fun computeGearScore(speeds: List<Float>, rpms: List<Float>, gears: List<Int>): Float {
        if (speeds.size != rpms.size || speeds.size != gears.size || speeds.isEmpty()) return 0.5f

        var appropriateGearCount = 0
        var totalCount = 0

        for (i in speeds.indices) {
            val speed = speeds[i]
            val rpm = rpms[i]
            val gear = gears[i]

            // Expected RPM range for each gear at given speed (approximate for Jupiter 125)
            val (rpmMin, rpmMax) = when (gear) {
                1 -> 2000f to 5000f
                2 -> 2000f to 5500f
                3 -> 2500f to 6000f
                4 -> 3000f to 6500f
                5 -> 3500f to 7000f
                else -> 1000f to 8000f
            }

            if (rpm >= rpmMin && rpm <= rpmMax) {
                appropriateGearCount++
            }
            totalCount++
        }

        return if (totalCount > 0) appropriateGearCount.toFloat() / totalCount else 0.5f
    }

    private fun computeWarmupScore(speeds: List<Float>, distanceKm: Float): Float {
        if (distanceKm <= WARMUP_DISTANCE_KM) {
            // Penalize short rides (cold start dominated)
            return (distanceKm / WARMUP_DISTANCE_KM).coerceIn(0.3f, 1f)
        }
        return 1.0f
    }

    /**
     * Estimates component wear from ride data.
     */
    fun estimateWear(
        speeds: List<Float>,
        rpms: List<Float>,
        accelerations: List<Float>,
        timestamps: List<Long>,
        distanceKm: Float,
        leanAngles: List<Float>? = null,
    ): ComponentWear {
        // Engine hours: integrate RPM over time
        var engineHours = 0.0
        for (i in 1 until timestamps.size) {
            val dtHours = (timestamps[i] - timestamps[i - 1]) / 3_600_000.0
            val avgRpm = (rpms[i] + rpms[i - 1]) / 2.0
            engineHours += avgRpm * dtHours / 3600.0 // Normalize to "engine hours" at 3600 RPM
        }

        // Brake wear: count hard deceleration events
        var brakeEvents = 0
        for (accel in accelerations) {
            if (accel < -BRAKE_EVENT_THRESHOLD) {
                brakeEvents++
            }
        }
        // Each hard brake event adds ~0.1% wear
        val brakeWearPct = (brakeEvents * 0.1f).coerceIn(0f, 100f)

        // Tire wear: distance + lean angle factor
        var tireWearFactor = 1.0f
        leanAngles?.let { angles ->
            if (angles.isNotEmpty()) {
                val avgLean = angles.average().toFloat()
                tireWearFactor = 1.0f + (avgLean / 45.0f) * (LEAN_ANGLE_MULTIPLIER - 1.0f)
            }
        }
        val tireWearPct = (distanceKm * TIRE_WEAR_PER_KM * tireWearFactor * 100).coerceIn(0f, 100f)

        // Engine wear: based on engine hours (1% per 100 engine hours)
        val engineWearPct = (engineHours / 100.0 * 100.0).coerceIn(0.0, 100.0).toFloat()

        return ComponentWear(
            engineHours = engineHours.toFloat(),
            engineWearPct = engineWearPct,
            brakeWearPct = brakeWearPct,
            tireWearPct = tireWearPct,
        )
    }
}

data class ComponentWear(
    val engineHours: Float,
    val engineWearPct: Float,
    val brakeWearPct: Float,
    val tireWearPct: Float,
)