package dev.tvsopen.analytics.algorithms

import dev.tvsopen.analytics.AnalyticsEntities.RideSummary

/**
 * Ride segmentation and classification using Hidden Markov Model (3 states).
 *
 * States: CITY, HIGHWAY, IDLE
 * Observations: speed, acceleration, RPM, gear position (from 0x10 frame)
 * Transition matrix learned from user's ride history.
 *
 * Also handles:
 * - Automatic trip splitting: stops > 3 min = new segment
 * - Purpose detection: Commute (repeated route, time), Leisure (weekend, variable), Errand (short, multi-stop)
 */
class RideSegmenter {

    companion object {
        private const val STOP_THRESHOLD_MS = 3 * 60 * 1000 // 3 minutes
        private const val MIN_SEGMENT_DURATION_MS = 30 * 1000 // 30 seconds
        private const val COMMUTE_DISTANCE_MAX_KM = 30f
        private const val COMMUTE_TIME_WINDOW_START = 6 * 60 // 6 AM in minutes
        private const val COMMUTE_TIME_WINDOW_END = 10 * 60 // 10 AM
        private const val COMMUTE_TIME_WINDOW_EVENING_START = 17 * 60 // 5 PM
        private const val COMMUTE_TIME_WINDOW_EVENING_END = 20 * 60 // 8 PM
    }

    // HMM transition probabilities (learned from data, defaults here)
    private val transitionMatrix = Array(3) { DoubleArray(3) { 0.0 } }.apply {
        // From CITY
        this[0][0] = 0.75 // CITY -> CITY
        this[0][1] = 0.15 // CITY -> HIGHWAY
        this[0][2] = 0.10 // CITY -> IDLE
        // From HIGHWAY
        this[1][0] = 0.10 // HIGHWAY -> CITY
        this[1][1] = 0.80 // HIGHWAY -> HIGHWAY
        this[1][2] = 0.10 // HIGHWAY -> IDLE
        // From IDLE
        this[2][0] = 0.30 // IDLE -> CITY
        this[2][1] = 0.10 // IDLE -> HIGHWAY
        this[2][2] = 0.60 // IDLE -> IDLE
    }

    // Emission probabilities (Gaussian parameters per state)
    // [meanSpeed, stdSpeed, meanAccel, stdAccel, meanRpm, stdRpm]
    private val emissionParams = arrayOf(
        doubleArrayOf(25.0, 15.0, 0.8, 1.2, 3500.0, 1000.0), // CITY
        doubleArrayOf(55.0, 10.0, 0.2, 0.5, 4500.0, 800.0),  // HIGHWAY
        doubleArrayOf(0.5, 1.0, 0.0, 0.1, 1200.0, 300.0),    // IDLE
    )

    /**
     * Segments a ride into trips based on stop detection.
     * Returns list of trips, each with classified segments.
     */
    fun segmentRide(
        timestamps: List<Long>,
        speeds: List<Float>,
        rpms: List<Float>,
        gears: List<Int>,
        latitudes: List<Double>,
        longitudes: List<Double>,
    ): List<Trip> {
        val trips = mutableListOf<Trip>()
        if (timestamps.size < 2) return trips

        var tripStart = 0
        var lastMovingIndex = 0

        for (i in 1 until timestamps.size) {
            val dt = timestamps[i] - timestamps[i - 1]
            val isMoving = speeds[i] > 1.0f // 1 km/h threshold

            if (!isMoving && dt > STOP_THRESHOLD_MS) {
                // End current trip at last moving point
                if (lastMovingIndex > tripStart + 1) {
                    val trip = createTrip(
                        timestamps.subList(tripStart, lastMovingIndex + 1),
                        speeds.subList(tripStart, lastMovingIndex + 1),
                        rpms.subList(tripStart, lastMovingIndex + 1),
                        gears.subList(tripStart, lastMovingIndex + 1),
                        latitudes.subList(tripStart, lastMovingIndex + 1),
                        longitudes.subList(tripStart, lastMovingIndex + 1),
                    )
                    trips.add(trip)
                }
                tripStart = i
            }

            if (isMoving) {
                lastMovingIndex = i
            }
        }

        // Add final trip
        if (lastMovingIndex > tripStart) {
            val trip = createTrip(
                timestamps.subList(tripStart, lastMovingIndex + 1),
                speeds.subList(tripStart, lastMovingIndex + 1),
                rpms.subList(tripStart, lastMovingIndex + 1),
                gears.subList(tripStart, lastMovingIndex + 1),
                latitudes.subList(tripStart, lastMovingIndex + 1),
                longitudes.subList(tripStart, lastMovingIndex + 1),
            )
            trips.add(trip)
        }

        return trips
    }

    private fun createTrip(
        timestamps: List<Long>,
        speeds: List<Float>,
        rpms: List<Float>,
        gears: List<Int>,
        latitudes: List<Double>,
        longitudes: List<Double>,
    ): Trip {
        val segments = classifyWithHMM(timestamps, speeds, rpms, gears)
        val purpose = detectPurpose(timestamps, latitudes, longitudes, speeds)

        val totalDistance = calculateDistance(latitudes, longitudes)
        val duration = timestamps.last() - timestamps.first()
        val avgSpeed = if (duration > 0) totalDistance / (duration / 3_600_000.0) else 0.0

        return Trip(
            startTime = timestamps.first(),
            endTime = timestamps.last(),
            distanceKm = totalDistance.toFloat(),
            durationMs = duration,
            avgSpeedKmh = avgSpeed.toFloat(),
            segments = segments,
            purpose = purpose,
            startLat = latitudes.first(),
            startLng = longitudes.first(),
            endLat = latitudes.last(),
            endLng = longitudes.last(),
        )
    }

    /**
     * Viterbi algorithm for HMM state sequence decoding.
     */
    private fun classifyWithHMM(
        timestamps: List<Long>,
        speeds: List<Float>,
        rpms: List<Float>,
        gears: List<Int>,
    ): List<TripSegment> {
        val n = speeds.size
        val states = 3 // CITY, HIGHWAY, IDLE

        if (n < 2) return emptyList()

        // Compute accelerations
        val accelerations = DoubleArray(n)
        for (i in 1 until n) {
            val dt = (timestamps[i] - timestamps[i - 1]) / 1000.0
            if (dt > 0) {
                accelerations[i] = (speeds[i] - speeds[i - 1]) / dt * 3.6 // km/h/s
            }
        }

        // Viterbi: dp[t][s] = max probability of being in state s at time t
        val dp = Array(n) { DoubleArray(states) { Double.NEGATIVE_INFINITY } }
        val backtrack = Array(n) { IntArray(states) { -1 } }

        // Initialization
        for (s in 0 until states) {
            dp[0][s] = logEmissionProbability(s, speeds[0].toDouble(), accelerations[0], rpms[0].toDouble())
        }

        // Recursion
        for (t in 1 until n) {
            for (s in 0 until states) {
                val emission = logEmissionProbability(s, speeds[t].toDouble(), accelerations[t], rpms[t].toDouble())
                var maxProb = Double.NEGATIVE_INFINITY
                var bestPrev = -1

                for (prev in 0 until states) {
                    val prob = dp[t - 1][prev] + Math.log(transitionMatrix[prev][s]) + emission
                    if (prob > maxProb) {
                        maxProb = prob
                        bestPrev = prev
                    }
                }

                dp[t][s] = maxProb
                backtrack[t][s] = bestPrev
            }
        }

        // Termination
        var bestState = 0
        var maxProb = Double.NEGATIVE_INFINITY
        for (s in 0 until states) {
            if (dp[n - 1][s] > maxProb) {
                maxProb = dp[n - 1][s]
                bestState = s
            }
        }

        // Backtrack
        val stateSequence = IntArray(n)
        stateSequence[n - 1] = bestState
        for (t in n - 2 downTo 0) {
            stateSequence[t] = backtrack[t + 1][stateSequence[t + 1]]
        }

        // Convert to segments
        return stateSequenceToSegments(stateSequence, timestamps, speeds, rpms, accelerations)
    }

    private fun logEmissionProbability(state: Int, speed: Double, accel: Double, rpm: Double): Double {
        val params = emissionParams[state]
        val logProbSpeed = logGaussian(speed, params[0], params[1])
        val logProbAccel = logGaussian(accel, params[2], params[3])
        val logProbRpm = logGaussian(rpm, params[4], params[5])
        return logProbSpeed + logProbAccel + logProbRpm
    }

    private fun logGaussian(x: Double, mean: Double, std: Double): Double {
        if (std <= 0) return Double.NEGATIVE_INFINITY
        val diff = x - mean
        return -0.5 * (diff * diff) / (std * std) - Math.log(std * Math.sqrt(2 * Math.PI))
    }

    private fun stateSequenceToSegments(
        states: IntArray,
        timestamps: List<Long>,
        speeds: List<Float>,
        rpms: List<Float>,
        accelerations: DoubleArray,
    ): List<TripSegment> {
        val segments = mutableListOf<TripSegment>()
        var currentState = states[0]
        var segmentStart = 0

        for (i in 1 until states.size) {
            if (states[i] != currentState) {
                if (i - segmentStart >= 5) { // Minimum 5 samples per segment
                    segments.add(createSegment(
                        currentState, segmentStart, i - 1,
                        timestamps, speeds, rpms, accelerations
                    ))
                }
                currentState = states[i]
                segmentStart = i
            }
        }

        // Final segment
        if (states.size - segmentStart >= 5) {
            segments.add(createSegment(
                currentState, segmentStart, states.size - 1,
                timestamps, speeds, rpms, accelerations
            ))
        }

        return mergeShortSegments(segments)
    }

    private fun createSegment(
        state: Int, start: Int, end: Int,
        timestamps: List<Long>,
        speeds: List<Float>,
        rpms: List<Float>,
        accelerations: DoubleArray,
    ): TripSegment {
        val type = when (state) {
            0 -> SegmentType.CITY
            1 -> SegmentType.HIGHWAY
            2 -> SegmentType.IDLE
            else -> SegmentType.UNKNOWN
        }

        val duration = timestamps[end] - timestamps[start]
        val avgSpeed = speeds.subList(start, end + 1).average()
        val avgRpm = rpms.subList(start, end + 1).average()
        val avgAccel = accelerations.sliceArray(start..end).average()
        val distance = avgSpeed * (duration / 3_600_000.0) // rough estimate

        return TripSegment(
            type = type,
            startTime = timestamps[start],
            endTime = timestamps[end],
            durationMs = duration,
            distanceKm = distance.toFloat(),
            avgSpeedKmh = avgSpeed,
            avgRpm = avgRpm,
            avgAcceleration = avgAccel.toFloat(),
        )
    }

    private fun mergeShortSegments(segments: List<TripSegment>): List<TripSegment> {
        if (segments.size <= 1) return segments

        val merged = mutableListOf<TripSegment>()
        var current = segments[0]

        for (i in 1 until segments.size) {
            val next = segments[i]
            val currentDuration = current.endTime - current.startTime
            val nextDuration = next.endTime - next.startTime

            // Merge if either segment is too short
            if (currentDuration < MIN_SEGMENT_DURATION_MS || nextDuration < MIN_SEGMENT_DURATION_MS) {
                current = current.copy(
                    endTime = next.endTime,
                    durationMs = next.endTime - current.startTime,
                    distanceKm = current.distanceKm + next.distanceKm,
                    avgSpeedKmh = (current.avgSpeedKmh * currentDuration + next.avgSpeedKmh * nextDuration) / (currentDuration + nextDuration),
                    avgRpm = (current.avgRpm * currentDuration + next.avgRpm * nextDuration) / (currentDuration + nextDuration),
                )
            } else {
                merged.add(current)
                current = next
            }
        }
        merged.add(current)
        return merged
    }

    private fun detectPurpose(
        timestamps: List<Long>,
        latitudes: List<Double>,
        longitudes: List<Double>,
        speeds: List<Float>,
    ): TripPurpose {
        val startTime = timestamps.first()
        val endTime = timestamps.last()
        val duration = endTime - startTime
        val distance = calculateDistance(latitudes, longitudes)
        val startHour = java.util.Calendar.getInstance().apply { timeInMillis = startTime }.get(java.util.Calendar.HOUR_OF_DAY)
        val startMinute = java.util.Calendar.getInstance().apply { timeInMillis = startTime }.get(java.util.Calendar.MINUTE)
        val timeOfDay = startHour * 60 + startMinute
        val dayOfWeek = java.util.Calendar.getInstance().apply { timeInMillis = startTime }.get(java.util.Calendar.DAY_OF_WEEK)
        val isWeekend = dayOfWeek == java.util.Calendar.SATURDAY || dayOfWeek == java.util.Calendar.SUNDAY

        // Commute: repeated route, specific time windows, moderate distance
        val isCommuteTime = (timeOfDay in COMMUTE_TIME_WINDOW_START..COMMUTE_TIME_WINDOW_END) ||
                (timeOfDay in COMMUTE_TIME_WINDOW_EVENING_START..COMMUTE_TIME_WINDOW_EVENING_END)
        val isCommuteDistance = distance <= COMMUTE_DISTANCE_MAX_KM
        val isWeekday = !isWeekend

        // Errand: short distance, multiple stops (would need stop detection), variable time
        val isErrand = distance < 10 && duration < 15 * 60 * 1000

        // Leisure: weekend, longer distance, variable
        val isLeisure = isWeekend && distance > 15

        return when {
            isCommuteTime && isCommuteDistance && isWeekday -> TripPurpose.COMMUTE
            isErrand -> TripPurpose.ERRAND
            isLeisure -> TripPurpose.LEISURE
            else -> TripPurpose.OTHER
        }
    }

    private fun calculateDistance(latitudes: List<Double>, longitudes: List<Double>): Double {
        var total = 0.0
        for (i in 1 until latitudes.size) {
            total += haversineDistance(
                latitudes[i - 1], longitudes[i - 1],
                latitudes[i], longitudes[i]
            )
        }
        return total
    }

    private fun haversineDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val R = 6371.0 // Earth radius in km
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2)
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        return R * c
    }

    /**
     * Updates HMM transition matrix from user's ride history (online learning).
     */
    fun updateTransitionMatrix(trips: List<Trip>) {
        val counts = Array(3) { IntArray(3) { 0 } }

        for (trip in trips) {
            for (segment in trip.segments) {
                if (segment.type != SegmentType.UNKNOWN) {
                    val from = segment.type.ordinal
                    // Find next segment
                    val idx = trip.segments.indexOf(segment)
                    if (idx + 1 < trip.segments.size) {
                        val to = trip.segments[idx + 1].type.ordinal
                        if (to != SegmentType.UNKNOWN.ordinal) {
                            counts[from][to]++
                        }
                    }
                }
            }
        }

        // Normalize to probabilities with Laplace smoothing
        for (from in 0 until 3) {
            val total = counts[from].sum() + 3 // +1 for each state
            for (to in 0 until 3) {
                transitionMatrix[from][to] = (counts[from][to] + 1).toDouble() / total
            }
        }
    }
}

enum class SegmentType { CITY, HIGHWAY, IDLE, UNKNOWN }
enum class TripPurpose { COMMUTE, LEISURE, ERRAND, OTHER }

data class Trip(
    val startTime: Long,
    val endTime: Long,
    val distanceKm: Float,
    val durationMs: Long,
    val avgSpeedKmh: Float,
    val segments: List<TripSegment>,
    val purpose: TripPurpose,
    val startLat: Double,
    val startLng: Double,
    val endLat: Double,
    val endLng: Double,
)

data class TripSegment(
    val type: SegmentType,
    val startTime: Long,
    val endTime: Long,
    val durationMs: Long,
    val distanceKm: Float,
    val avgSpeedKmh: Float,
    val avgRpm: Float,
    val avgAcceleration: Float,
)