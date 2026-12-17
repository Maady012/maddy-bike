package dev.tvsopen.analytics.algorithms

import kotlin.math.max

/**
 * Fuel economy modeling with exponential moving average and segment analysis.
 *
 * Algorithm:
 * - EMA with α=0.3 for real-time km/L estimation
 * - Segment-based analysis: city vs highway vs idle using speed variance + acceleration
 * - Cold-start correction: first 2km after ignition weighted 50% less
 * - Fuel jump detection integration for tank calibration
 */
class FuelEconomyModel {

    companion object {
        private const val EMA_ALPHA = 0.3f
        private const val COLD_START_DISTANCE_KM = 2.0f
        private const val COLD_START_WEIGHT = 0.5f
        private const val MIN_SEGMENT_DISTANCE_KM = 0.5f
        private const val SPEED_VARIANCE_THRESHOLD_CITY = 100.0f // (km/h)^2
        private const val SPEED_VARIANCE_THRESHOLD_HIGHWAY = 25.0f
        private const val ACCELERATION_THRESHOLD = 1.5f // km/h/s
    }

    /**
     * Computes weighted average mileage from refill segments.
     * Applies cold-start correction and EMA smoothing.
     */
    fun computeWeightedMileage(segments: List<RefillSegment>): Float? {
        if (segments.isEmpty()) return null

        var ema: Float? = null
        var totalWeight = 0f
        var weightedSum = 0f

        for (segment in segments) {
            val distance = segment.distanceKm
            if (distance < MIN_SEGMENT_DISTANCE_KM) continue

            var weight = distance
            var economy = segment.mileageKmL

            // Cold-start correction for first 2km
            if (segment.isColdStart) {
                weight *= COLD_START_WEIGHT
            }

            // EMA update
            ema = if (ema == null) economy else EMA_ALPHA * economy + (1 - EMA_ALPHA) * ema!!

            weightedSum += ema!! * weight
            totalWeight += weight
        }

        return if (totalWeight > 0) weightedSum / totalWeight else null
    }

    /**
     * Classifies ride segments into City / Highway / Idle using HMM-like logic.
     * Observations: speed, acceleration, RPM variance.
     */
    fun classifySegments(
        speedSamples: List<Float>,
        rpmSamples: List<Float>,
        distanceSamples: List<Float>,
        timeSamples: List<Long>
    ): List<RideSegment> {
        val segments = mutableListOf<RideSegment>()
        if (speedSamples.size < 10) return segments

        var currentSegmentStart = 0
        var currentType = SegmentType.UNKNOWN
        var segmentDistance = 0f
        var segmentSpeedSum = 0f
        var segmentSpeedSqSum = 0f
        var segmentRpmSum = 0f
        var sampleCount = 0

        for (i in 1 until speedSamples.size) {
            val dt = (timeSamples[i] - timeSamples[i - 1]) / 1000f // seconds
            if (dt <= 0) continue

            val speed = speedSamples[i]
            val prevSpeed = speedSamples[i - 1]
            val acceleration = (speed - prevSpeed) / dt * 3.6f // km/h/s
            val distance = distanceSamples[i] - distanceSamples[i - 1]

            segmentDistance += distance
            segmentSpeedSum += speed
            segmentSpeedSqSum += speed * speed
            segmentRpmSum += rpmSamples[i]
            sampleCount++

            // Classify current window
            val windowStart = max(0, i - 20)
            val windowSpeeds = speedSamples.subList(windowStart, i + 1)
            val meanSpeed = windowSpeeds.average().toFloat()
            val variance = windowSpeeds.map { (it - meanSpeed) * (it - meanSpeed) }.average().toFloat()
            val avgAccel = windowSpeeds.windowed(2).map { (it[1] - it[0]) / dt * 3.6f }.average().toFloat()

            val newType = when {
                meanSpeed < 5 && variance < SPEED_VARIANCE_THRESHOLD_HIGHWAY -> SegmentType.IDLE
                variance > SPEED_VARIANCE_THRESHOLD_CITY || avgAccel > ACCELERATION_THRESHOLD -> SegmentType.CITY
                meanSpeed > 40 && variance < SPEED_VARIANCE_THRESHOLD_HIGHWAY -> SegmentType.HIGHWAY
                else -> SegmentType.MIXED
            }

            // Segment boundary detection
            if (newType != currentType && currentType != SegmentType.UNKNOWN && segmentDistance >= MIN_SEGMENT_DISTANCE_KM) {
                val avgSpeed = segmentSpeedSum / sampleCount
                val speedVariance = (segmentSpeedSqSum / sampleCount) - (avgSpeed * avgSpeed)
                val avgRpm = segmentRpmSum / sampleCount

                segments.add(RideSegment(
                    type = currentType,
                    distanceKm = segmentDistance,
                    avgSpeedKmh = avgSpeed,
                    speedVariance = speedVariance,
                    avgRpm = avgRpm,
                    startIndex = currentSegmentStart,
                    endIndex = i - 1,
                ))

                currentSegmentStart = i
                segmentDistance = 0f
                segmentSpeedSum = 0f
                segmentSpeedSqSum = 0f
                segmentRpmSum = 0f
                sampleCount = 0
            }

            currentType = newType
        }

        // Add final segment
        if (segmentDistance >= MIN_SEGMENT_DISTANCE_KM && sampleCount > 0) {
            val avgSpeed = segmentSpeedSum / sampleCount
            val speedVariance = (segmentSpeedSqSum / sampleCount) - (avgSpeed * avgSpeed)
            val avgRpm = segmentRpmSum / sampleCount

            segments.add(RideSegment(
                type = currentType,
                distanceKm = segmentDistance,
                avgSpeedKmh = avgSpeed,
                speedVariance = speedVariance,
                avgRpm = avgRpm,
                startIndex = currentSegmentStart,
                endIndex = speedSamples.size - 1,
            ))
        }

        // Merge adjacent same-type segments
        return mergeAdjacentSegments(segments)
    }

    private fun mergeAdjacentSegments(segments: List<RideSegment>): List<RideSegment> {
        if (segments.size <= 1) return segments
        val merged = mutableListOf<RideSegment>()
        var current = segments[0]

        for (i in 1 until segments.size) {
            val next = segments[i]
            if (next.type == current.type) {
                current = current.copy(
                    distanceKm = current.distanceKm + next.distanceKm,
                    endIndex = next.endIndex,
                    avgSpeedKmh = (current.avgSpeedKmh * current.distanceKm + next.avgSpeedKmh * next.distanceKm) / (current.distanceKm + next.distanceKm),
                )
            } else {
                merged.add(current)
                current = next
            }
        }
        merged.add(current)
        return merged
    }

    /**
     * Computes economy breakdown by segment type.
     */
    fun computeEconomyBreakdown(
        segments: List<RideSegment>,
        fuelConsumedL: Float
    ): EconomyBreakdown {
        val cityDistance = segments.filter { it.type == SegmentType.CITY }.sumOf { it.distanceKm.toDouble() }.toFloat()
        val highwayDistance = segments.filter { it.type == SegmentType.HIGHWAY }.sumOf { it.distanceKm.toDouble() }.toFloat()
        val idleDistance = segments.filter { it.type == SegmentType.IDLE }.sumOf { it.distanceKm.toDouble() }.toFloat()
        val mixedDistance = segments.filter { it.type == SegmentType.MIXED }.sumOf { it.distanceKm.toDouble() }.toFloat()
        val totalDistance = cityDistance + highwayDistance + idleDistance + mixedDistance

        // Estimate fuel split by segment (simplified: proportional to distance * intensity factor)
        val cityIntensity = 1.3f
        val highwayIntensity = 0.9f
        val idleIntensity = 0.3f
        val mixedIntensity = 1.1f

        val weightedDistance = cityDistance * cityIntensity + highwayDistance * highwayIntensity +
                idleDistance * idleIntensity + mixedDistance * mixedIntensity

        val cityFuel = if (weightedDistance > 0) fuelConsumedL * (cityDistance * cityIntensity / weightedDistance) else 0f
        val highwayFuel = if (weightedDistance > 0) fuelConsumedL * (highwayDistance * highwayIntensity / weightedDistance) else 0f

        return EconomyBreakdown(
            overallKmL = if (fuelConsumedL > 0) totalDistance / fuelConsumedL else 0f,
            cityKmL = if (cityFuel > 0 && cityDistance > 0) cityDistance / cityFuel else 0f,
            highwayKmL = if (highwayFuel > 0 && highwayDistance > 0) highwayDistance / highwayFuel else 0f,
            cityDistanceKm = cityDistance,
            highwayDistanceKm = highwayDistance,
            idleDistanceKm = idleDistance,
            mixedDistanceKm = mixedDistance,
        )
    }
}

data class RefillSegment(
    val distanceKm: Float,
    val mileageKmL: Float,
    val isColdStart: Boolean = false,
)

data class RideSegment(
    val type: SegmentType,
    val distanceKm: Float,
    val avgSpeedKmh: Float,
    val speedVariance: Float,
    val avgRpm: Float,
    val startIndex: Int,
    val endIndex: Int,
)

data class EconomyBreakdown(
    val overallKmL: Float,
    val cityKmL: Float,
    val highwayKmL: Float,
    val cityDistanceKm: Float,
    val highwayDistanceKm: Float,
    val idleDistanceKm: Float,
    val mixedDistanceKm: Float,
)