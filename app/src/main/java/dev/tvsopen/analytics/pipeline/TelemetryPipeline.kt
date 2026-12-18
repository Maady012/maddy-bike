package dev.tvsopen.analytics.pipeline

import dev.tvsopen.analytics.algorithms.Anomaly
import dev.tvsopen.analytics.algorithms.AnomalyDetector
import dev.tvsopen.analytics.algorithms.AnomalyType
import dev.tvsopen.analytics.algorithms.AnomalySeverity
import dev.tvsopen.analytics.algorithms.FuelEconomyModel
import dev.tvsopen.analytics.algorithms.PerformanceScorer
import dev.tvsopen.analytics.algorithms.RangePredictor
import dev.tvsopen.analytics.FuelJumpDetector
import dev.tvsopen.analytics.RideTrackerManager
import dev.tvsopen.protocol.DecodedFrame
import dev.tvsopen.session.Telemetry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Telemetry Processing Pipeline.
 *
 * Orchestrates all stream processors:
 * Raw Frames -> Session.reduce() -> Telemetry Stream
 *                                    |
 *                    +---------------+---------------+
 *                    |                               |
 *            RideTrackerManager              FuelJumpDetector
 *            (ride detection,                (refill events,
 *             segment calc)                   tank calibration)
 *                    |                               |
 *            Ride Segments                  Fuel Economy Model
 *                    |                               |
 *            -----------------------------------------------
 *                                    |
 *                            Ride Analytics Engine
 *                                    |
 *                    +---------------+---------------+
 *                    |               |               |
 *            PerformanceScorer  RangePredictor   ComponentWearEstimator
 *                    |               |               |
 *            -----------------------------------------------
 *                                    |
 *                            RideSummary (persisted)
 *                                    |
 *                    +---------------+---------------+
 *                    |               |               |
 *              Local DB           Firebase         RuleEngine
 *              (Room)             Sync             (triggers)
 */
class TelemetryPipeline private constructor(
    private val rideTracker: RideTrackerManager,
    private val fuelDetector: FuelJumpDetector,
    private val scope: CoroutineScope,
) {

    // Processors
    private val fuelModel = FuelEconomyModel()
    private val rangePredictor = RangePredictor()
    private val performanceScorer = PerformanceScorer()
    private val anomalyDetector = AnomalyDetector()

    // Telemetry buffer for batch processing
    private val speedBuffer = mutableListOf<Float>()
    private val rpmBuffer = mutableListOf<Float>()
    private val gearBuffer = mutableListOf<Int>()
    private val accelBuffer = mutableListOf<Float>()
    private val timeBuffer = mutableListOf<Long>()
    private val latBuffer = mutableListOf<Double>()
    private val lngBuffer = mutableListOf<Double>()
    private val distanceBuffer = mutableListOf<Float>()

    private val BUFFER_MAX_SIZE = 1000
    private var lastOdometer = 0f
    private var lastSpeed = 0f
    private var lastTime = 0L

    companion object {
        @Volatile private var INSTANCE: TelemetryPipeline? = null
        fun getInstance(
            rideTracker: RideTrackerManager,
            fuelDetector: FuelJumpDetector,
            scope: CoroutineScope,
        ): TelemetryPipeline =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: TelemetryPipeline(rideTracker, fuelDetector, scope).also { INSTANCE = it }
            }
    }

    /**
     * Processes a telemetry update from the session.
     */
    fun onTelemetry(telemetry: Telemetry, frame: DecodedFrame?) {
        // Extract values
        val speed = telemetry.speedKmh?.toFloat() ?: return
        val rpm = telemetry.engineRpm?.toFloat() ?: return
        val gear = 0 // Not available in Telemetry, default to 0
        val odometer = telemetry.odometerKm?.toFloat() ?: return
        val fuelBars = telemetry.fuelBars ?: return
        val voltage = telemetry.batteryVoltage?.toDouble() ?: 0.0
        val temp = telemetry.engineTempC?.toDouble() ?: 0.0
        val now = if (telemetry.lastFrameAt > 0) telemetry.lastFrameAt else System.currentTimeMillis()

        // Calculate acceleration
        val dt = if (lastTime > 0) (now - lastTime) / 1000.0 else 1.0
        val accel = if (dt > 0) (speed - lastSpeed) / dt * 3.6 else 0f // km/h/s

        // Add to buffers
        addToBuffer(speedBuffer, speed)
        addToBuffer(rpmBuffer, rpm)
        addToBuffer(gearBuffer, gear)
        addToBuffer(accelBuffer, accel.toFloat())
        addToBuffer(timeBuffer, now)
        addToBuffer(distanceBuffer, odometer)

        // Location not available in Telemetry - would need GPS integration

        // Update predictors
        rangePredictor.addVoltageReading(voltage)

        // Anomaly detection (real-time)
        val fuelRate = if (speed > 0) (fuelBars * 5.0 / 6.0) / (speed / 100.0) else 0.0 // rough L/100km
        val throttle = gear / 5.0 // rough estimate
        val anomalies = anomalyDetector.detect(speed.toDouble(), rpm.toDouble(), fuelRate, temp.toDouble(), voltage.toDouble(), throttle.toDouble())
        if (anomalies.isNotEmpty()) {
            // Emit anomalies to rule engine / notifications
            scope.launch { emitAnomalies(anomalies) }
        }

        // Feed ride tracker
        rideTracker.onClusterTelemetry(telemetry)
        rideTracker.onTelemetryTick(
            isConnected = true,
            speedKmh = speed,
            odometerKm = odometer,
            isgActive = false,
            avgMileageKmL = 48f, // Will be updated from fuel model
            nowMs = now,
        )

        // Feed fuel detector
        scope.launch {
            fuelDetector.onSampleAndPersist(
                currentBars = fuelBars,
                currentPct = (fuelBars * 100f / 6f).coerceIn(0f, 100f),
                speedKmh = speed,
                odometerKm = odometer,
                nowMs = now,
            )
        }

        lastSpeed = speed
        lastTime = now
        lastOdometer = odometer
    }

    /**
     * Called when a ride ends - computes final analytics.
     */
    fun onRideEnd(rideSummary: Any?) {
        // Compute segments using fuel model's segment classifier
        val segments = fuelModel.classifySegments(
            speedBuffer, rpmBuffer, distanceBuffer, timeBuffer
        )

        // Compute economy breakdown
        val fuelUsed = estimateFuelUsed()
        val economy = fuelModel.computeEconomyBreakdown(segments, fuelUsed)

        // Compute eco-score
        val ecoScore = performanceScorer.computeEcoScore(
            speedBuffer, rpmBuffer, gearBuffer, accelBuffer, timeBuffer, lastOdometer
        )

        // Estimate component wear
        val wear = performanceScorer.estimateWear(
            speedBuffer, rpmBuffer, accelBuffer, timeBuffer, lastOdometer
        )

        // Get range prediction
        val range = rangePredictor.predictRange()

        // Update segmenter transition matrix
        // (would need trip list from ride tracker)

        // Clear buffers for next ride
        clearBuffers()
    }

    private fun addToBuffer(buffer: MutableList<Float>, value: Float) {
        buffer.add(value)
        if (buffer.size > BUFFER_MAX_SIZE) buffer.removeAt(0)
    }

    private fun addToBuffer(buffer: MutableList<Int>, value: Int) {
        buffer.add(value)
        if (buffer.size > BUFFER_MAX_SIZE) buffer.removeAt(0)
    }

    private fun addToBuffer(buffer: MutableList<Long>, value: Long) {
        buffer.add(value)
        if (buffer.size > BUFFER_MAX_SIZE) buffer.removeAt(0)
    }

    private fun addToBuffer(buffer: MutableList<Double>, value: Double) {
        buffer.add(value)
        if (buffer.size > BUFFER_MAX_SIZE) buffer.removeAt(0)
    }

    private fun clearBuffers() {
        speedBuffer.clear()
        rpmBuffer.clear()
        gearBuffer.clear()
        accelBuffer.clear()
        timeBuffer.clear()
        latBuffer.clear()
        lngBuffer.clear()
        distanceBuffer.clear()
    }

    private fun estimateFuelUsed(): Float {
        // Rough estimate from distance and average economy
        val avgEconomy = fuelModel.computeWeightedMileage(emptyList()) ?: 45f
        return if (avgEconomy > 0) lastOdometer / avgEconomy else 0f
    }

    private suspend fun emitAnomalies(anomalies: List<Anomaly>) {
        // Send to rule engine, notifications, etc.
        // Implementation depends on automation module
    }

    fun shutdown() {
        scope.coroutineContext.cancel()
    }
}