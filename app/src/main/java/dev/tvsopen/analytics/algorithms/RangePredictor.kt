package dev.tvsopen.analytics.algorithms

import dev.tvsopen.analytics.AnalyticsEntities.RefillEvent

/**
 * Predictive Range Engine using Kalman Filter.
 *
 * State: [fuel_level_bars, consumption_rate_km_per_l]
 * Measurement: fuel bars from cluster (0x10 byte 6), distance traveled
 *
 * Multi-scenario predictions:
 * - Current riding style
 * - City average
 * - Highway average
 * - Eco mode
 *
 * Battery health tracking from voltage trend (0x18 byte 11)
 */
class RangePredictor {

    companion object {
        // Kalman filter parameters
        private const val PROCESS_NOISE_FUEL = 0.01 // Fuel level process noise
        private const val PROCESS_NOISE_CONSUMPTION = 0.1 // Consumption rate process noise
        private const val MEASUREMENT_NOISE_FUEL = 0.25 // Fuel bar measurement noise (±0.25 bars)
        private const val MEASUREMENT_NOISE_CONSUMPTION = 0.5 // Consumption measurement noise
        private const val TANK_CAPACITY_L = 5.0f // Jupiter 125 tank ~5L
        private const val BARS_TO_LITERS = TANK_CAPACITY_L / 6.0f // 6 bars = 5L
        private const val RESERVE_BARS = 1 // Reserve starts at 1 bar
    }

    // Kalman filter state
    private var stateEstimate = DoubleArray(2) { 0.0 } // [fuel_bars, consumption_kmpl]
    private var covariance = Array(2) { DoubleArray(2) { 0.0 } }

    // Battery tracking
    private var voltageHistory = mutableListOf<Double>()
    private var batteryHealthPct = 100.0

    init {
        // Initial covariance (high uncertainty)
        covariance[0][0] = 1.0 // fuel bars variance
        covariance[1][1] = 10.0 // consumption variance
        covariance[0][1] = 0.0
        covariance[1][0] = 0.0
    }

    /**
     * Initializes filter with first measurement.
     */
    fun initialize(initialFuelBars: Int, initialConsumptionKmpl: Float) {
        stateEstimate[0] = initialFuelBars.toDouble()
        stateEstimate[1] = initialConsumptionKmpl.toDouble()
        covariance[0][0] = 0.5
        covariance[1][1] = 5.0
    }

    /**
     * Predict step (time update).
     * Called periodically or when distance increases.
     */
    fun predict(distanceDeltaKm: Float) {
        // State transition: fuel decreases based on consumption
        // x_k = F * x_{k-1}
        // F = [1, -dt/consumption; 0, 1] but we use distance directly
        val fuelUsed = if (stateEstimate[1] > 0) distanceDeltaKm / stateEstimate[1] / BARS_TO_LITERS else 0.0
        stateEstimate[0] = maxOf(0.0, stateEstimate[0] - fuelUsed)
        // Consumption rate assumed constant (random walk)
        // stateEstimate[1] unchanged

        // Covariance prediction: P = F * P * F^T + Q
        val F = arrayOf(
            doubleArrayOf(1.0, -distanceDeltaKm / maxOf(0.1, stateEstimate[1]) / BARS_TO_LITERS),
            doubleArrayOf(0.0, 1.0),
        )

        val newCov = Array(2) { DoubleArray(2) { 0.0 } }
        for (i in 0..1) for (j in 0..1) {
            var sum = 0.0
            for (k in 0..1) for (l in 0..1) {
                sum += F[i][k] * covariance[k][l] * F[j][l]
            }
            newCov[i][j] = sum
        }

        // Add process noise
        newCov[0][0] += PROCESS_NOISE_FUEL
        newCov[1][1] += PROCESS_NOISE_CONSUMPTION

        covariance = newCov
    }

    /**
     * Update step (measurement update).
     * Called when new fuel bar reading arrives.
     */
    fun update(measuredFuelBars: Int, measuredConsumptionKmpl: Float?) {
        // Measurement: z = H * x + v
        // H = [1, 0; 0, 1] (we measure both fuel and consumption)
        val z = doubleArrayOf(measuredFuelBars.toDouble(), measuredConsumptionKmpl?.toDouble() ?: stateEstimate[1])
        val H = arrayOf(
            doubleArrayOf(1.0, 0.0),
            doubleArrayOf(0.0, 1.0),
        )

        val R = arrayOf(
            doubleArrayOf(MEASUREMENT_NOISE_FUEL, 0.0),
            doubleArrayOf(0.0, MEASUREMENT_NOISE_CONSUMPTION),
        )

        // Innovation: y = z - H * x
        val y = doubleArrayOf(
            z[0] - stateEstimate[0],
            z[1] - stateEstimate[1],
        )

        // Innovation covariance: S = H * P * H^T + R
        val S = Array(2) { DoubleArray(2) { 0.0 } }
        for (i in 0..1) for (j in 0..1) {
            var sum = 0.0
            for (k in 0..1) for (l in 0..1) {
                sum += H[i][k] * covariance[k][l] * H[j][l]
            }
            S[i][j] = sum + R[i][j]
        }

        // Kalman gain: K = P * H^T * S^{-1}
        val SInv = invert2x2(S)
        val K = Array(2) { DoubleArray(2) { 0.0 } }
        for (i in 0..1) for (j in 0..1) {
            var sum = 0.0
            for (k in 0..1) {
                sum += covariance[i][k] * H[j][k] // H^T = H since diagonal
            }
            for (l in 0..1) {
                K[i][j] += sum * SInv[l][j]
            }
        }

        // State update: x = x + K * y
        for (i in 0..1) {
            stateEstimate[i] += K[i][0] * y[0] + K[i][1] * y[1]
        }

        // Covariance update: P = (I - K * H) * P
        val IminusKH = Array(2) { DoubleArray(2) { 0.0 } }
        for (i in 0..1) for (j in 0..1) {
            IminusKH[i][j] = (if (i == j) 1.0 else 0.0) - (K[i][0] * H[0][j] + K[i][1] * H[1][j])
        }

        val newCov = Array(2) { DoubleArray(2) { 0.0 } }
        for (i in 0..1) for (j in 0..1) {
            var sum = 0.0
            for (k in 0..1) for (l in 0..1) {
                sum += IminusKH[i][k] * covariance[k][l]
            }
            newCov[i][j] = sum
        }
        covariance = newCov

        // Clamp fuel to valid range
        stateEstimate[0] = stateEstimate[0].coerceIn(0.0, 6.0)
        stateEstimate[1] = maxOf(1.0, stateEstimate[1]) // Min 1 km/L
    }

    /**
     * Adds a voltage reading for battery health tracking.
     */
    fun addVoltageReading(voltage: Double) {
        voltageHistory.add(voltage)
        if (voltageHistory.size > 100) voltageHistory.removeAt(0)

        // Estimate battery health from voltage trend
        if (voltageHistory.size >= 10) {
            val recent = voltageHistory.takeLast(10)
            val avgVoltage = recent.average()
            // Healthy 12V battery: ~12.6V off, ~14.4V charging
            // Degraded: drops below 12.0V off, or <13.8V charging
            batteryHealthPct = when {
                avgVoltage >= 14.2 -> 100.0
                avgVoltage >= 13.8 -> 80.0
                avgVoltage >= 13.4 -> 60.0
                avgVoltage >= 13.0 -> 40.0
                else -> 20.0
            }
        }
    }

    /**
     * Gets current battery health percentage.
     */
    fun getBatteryHealthPct(): Double = batteryHealthPct

    /**
     * Predicts range for multiple scenarios.
     */
    fun predictRange(): RangePrediction {
        val currentFuelBars = stateEstimate[0]
        val currentConsumption = stateEstimate[1]
        val fuelUncertainty = Math.sqrt(covariance[0][0])
        val consumptionUncertainty = Math.sqrt(covariance[1][1])

        // Usable fuel (excluding reserve)
        val usableBars = maxOf(0.0, currentFuelBars - RESERVE_BARS)
        val usableLiters = usableBars * BARS_TO_LITERS

        // Scenario consumptions
        val cityConsumption = currentConsumption * 1.15 // 15% worse in city
        val highwayConsumption = currentConsumption * 0.9 // 10% better on highway
        val ecoConsumption = currentConsumption * 0.8 // 20% better in eco

        // Range predictions with confidence intervals (±1σ)
        val currentRange = usableLiters * currentConsumption
        val cityRange = usableLiters * cityConsumption
        val highwayRange = usableLiters * highwayConsumption
        val ecoRange = usableLiters * ecoConsumption

        // Uncertainty propagation
        val rangeUncertainty = Math.sqrt(
            (usableLiters * consumptionUncertainty) * (usableLiters * consumptionUncertainty) +
            (currentConsumption * BARS_TO_LITERS * fuelUncertainty) * (currentConsumption * BARS_TO_LITERS * fuelUncertainty)
        )

        return RangePrediction(
            currentKm = currentRange.toFloat(),
            cityKm = cityRange.toFloat(),
            highwayKm = highwayRange.toFloat(),
            ecoKm = ecoRange.toFloat(),
            confidenceKm = rangeUncertainty.toFloat(),
            fuelBars = currentFuelBars.toFloat(),
            consumptionKmpl = currentConsumption.toFloat(),
            batteryHealthPct = batteryHealthPct.toFloat(),
        )
    }

    /**
     * Predicts when battery will need replacement.
     */
    fun predictBatteryReplacement(): BatteryPrediction {
        if (voltageHistory.size < 20) {
            return BatteryPrediction(healthPct = batteryHealthPct.toFloat(), daysRemaining = -1, trend = 0.0f)
        }

        // Linear regression on voltage trend
        val n = voltageHistory.size.toDouble()
        val x = (0 until voltageHistory.size).map { it.toDouble() }.toDoubleArray()
        val y = voltageHistory.toDoubleArray()

        val sumX = x.sum()
        val sumY = y.sum()
        val sumXY = x.indices.sum { x[it] * y[it] }
        val sumX2 = x.map { it * it }.sum()

        val slope = (n * sumXY - sumX * sumY) / (n * sumX2 - sumX * sumX) // V per sample
        val trendPerDay = slope * (24 * 60 * 60 / 30.0) // Assuming ~30s per sample -> samples per day

        // Project when voltage will drop below 12.0V (critical)
        val currentVoltage = voltageHistory.last()
        val daysRemaining = if (trendPerDay < 0) {
            ((currentVoltage - 12.0) / -trendPerDay).toInt()
        } else -1

        return BatteryPrediction(
            healthPct = batteryHealthPct.toFloat(),
            daysRemaining = daysRemaining,
            trend = trendPerDay.toFloat(),
        )
    }

    private fun invert2x2(m: Array<DoubleArray>): Array<DoubleArray> {
        val det = m[0][0] * m[1][1] - m[0][1] * m[1][0]
        if (Math.abs(det) < 1e-10) return arrayOf(doubleArrayOf(1.0, 0.0), doubleArrayOf(0.0, 1.0))
        val invDet = 1.0 / det
        return arrayOf(
            doubleArrayOf(m[1][1] * invDet, -m[0][1] * invDet),
            doubleArrayOf(-m[1][0] * invDet, m[0][0] * invDet),
        )
    }
}

data class RangePrediction(
    val currentKm: Float,
    val cityKm: Float,
    val highwayKm: Float,
    val ecoKm: Float,
    val confidenceKm: Float,
    val fuelBars: Float,
    val consumptionKmpl: Float,
    val batteryHealthPct: Float,
)

data class BatteryPrediction(
    val healthPct: Float,
    val daysRemaining: Int, // -1 if unknown/increasing
    val trend: Float, // V per day
)