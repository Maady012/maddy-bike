package dev.tvsopen.analytics.algorithms

import kotlin.math.sqrt
import kotlin.math.exp
import kotlin.math.abs
import kotlin.math.log
import kotlin.math.pow

/**
 * Anomaly Detection using Isolation Forest (lightweight) + CUSUM.
 *
 * Telemetry vector: [speed, RPM, fuel_rate, temp, voltage, throttle]
 *
 * Isolation Forest: Random trees, path length scoring
 * CUSUM: Sequential change detection on fuel consumption per km
 *
 * Flags: misfire, fuel leak, overheating, sensor fault
 */
class AnomalyDetector {

    companion object {
        private const val NUM_TREES = 50
        private const val MAX_DEPTH = 10
        private const val SUBSAMPLE_SIZE = 64
        private const val ANOMALY_THRESHOLD = 0.6 // Isolation Forest score threshold
        private const val CUSUM_THRESHOLD = 5.0 // CUSUM alarm threshold
        private const val CUSUM_DRIFT = 0.5 // Reference value for CUSUM
        private const val FEATURE_COUNT = 6
    }

    // Isolation Forest trees
    private val trees = mutableListOf<IsolationTree>()
    private var trainingData = mutableListOf<DoubleArray>()
    private var isTrained = false

    // CUSUM state for fuel consumption monitoring
    private var cusumPositive = 0.0
    private var cusumNegative = 0.0
    private var cusumReference = 0.0
    private var cusumInitialized = false

    // Feature statistics for normalization
    private var featureMeans = DoubleArray(FEATURE_COUNT) { 0.0 }
    private var featureStds = DoubleArray(FEATURE_COUNT) { 1.0 }

    /**
     * Adds a telemetry sample for online learning.
     */
    fun addSample(
        speed: Double,
        rpm: Double,
        fuelRate: Double, // L/100km
        temp: Double,
        voltage: Double,
        throttle: Double,
    ) {
        val sample = doubleArrayOf(speed, rpm, fuelRate, temp, voltage, throttle)
        trainingData.add(sample)

        // Update feature statistics (Welford's online algorithm)
        updateFeatureStats(sample)

        // Keep training data bounded
        if (trainingData.size > 1000) {
            trainingData.removeAt(0)
        }

        // Retrain periodically
        if (trainingData.size >= SUBSAMPLE_SIZE && trainingData.size % 100 == 0) {
            train()
        }
    }

    /**
     * Detects anomalies in current telemetry.
     */
    fun detect(
        speed: Double,
        rpm: Double,
        fuelRate: Double,
        temp: Double,
        voltage: Double,
        throttle: Double,
    ): List<Anomaly> {
        val anomalies = mutableListOf<Anomaly>()
        val sample = doubleArrayOf(speed, rpm, fuelRate, temp, voltage, throttle)

        // Isolation Forest detection
        if (isTrained) {
            val anomalyScore = computeAnomalyScore(sample)
            if (anomalyScore > ANOMALY_THRESHOLD) {
                anomalies.add(Anomaly(
                    type = classifyAnomalyType(sample),
                    severity = if (anomalyScore > 0.8) AnomalySeverity.HIGH else AnomalySeverity.MEDIUM,
                    score = anomalyScore.toFloat(),
                    details = "Isolation Forest score: ${String.format("%.2f", anomalyScore)}",
                    timestamp = System.currentTimeMillis(),
                ))
            }
        }

        // CUSUM on fuel consumption
        val cusumAnomaly = updateCusum(fuelRate)
        cusumAnomaly?.let { anomalies.add(it) }

        // Rule-based checks
        anomalies.addAll(ruleBasedChecks(speed, rpm, fuelRate, temp, voltage, throttle))

        return anomalies
    }

    private fun updateFeatureStats(sample: DoubleArray) {
        for (i in 0 until FEATURE_COUNT) {
            val x = sample[i]
            val delta = x - featureMeans[i]
            featureMeans[i] += delta / trainingData.size
            val delta2 = x - featureMeans[i]
            featureStds[i] = sqrt((featureStds[i] * featureStds[i] * (trainingData.size - 1) + delta * delta2) / trainingData.size)
        }
    }

    private fun train() {
        trees.clear()
        for (i in 0 until NUM_TREES) {
            // Subsample
            val indices = (0 until trainingData.size).shuffled().take(SUBSAMPLE_SIZE)
            val subsample = indices.map { trainingData[it] }.toTypedArray()
            trees.add(IsolationTree().build(subsample, 0))
        }
        isTrained = true
    }

    private fun computeAnomalyScore(sample: DoubleArray): Double {
        var totalPathLength = 0.0
        for (tree in trees) {
            totalPathLength += tree.pathLength(sample, 0)
        }
        val avgPathLength = totalPathLength / trees.size

        // Normalize: c(n) = 2H(n-1) - 2(n-1)/n where H is harmonic number
        val n = SUBSAMPLE_SIZE.toDouble()
        val c = 2 * (kotlin.math.ln(n - 1) + 0.5772156649) - 2 * (n - 1) / n
        return 2.0.pow(-avgPathLength / c)
    }

    private fun classifyAnomalyType(sample: DoubleArray): AnomalyType {
        val speed = sample[0]
        val rpm = sample[1]
        val fuelRate = sample[2]
        val temp = sample[3]
        val voltage = sample[4]
        val throttle = sample[5]

        // Heuristic classification based on feature deviations
        return when {
            temp > 110 -> AnomalyType.OVERHEATING
            voltage < 11.5 -> AnomalyType.LOW_BATTERY
            fuelRate > 8.0 && speed > 20 -> AnomalyType.FUEL_LEAK
            rpm > 8000 && throttle < 0.3 -> AnomalyType.SENSOR_FAULT
            rpm < 1000 && speed > 30 -> AnomalyType.SENSOR_FAULT
            abs(rpm - speed * 80) > 2000 && speed > 10 -> AnomalyType.MISFIRE
            else -> AnomalyType.ABNORMAL_CONSUMPTION
        }
    }

    private fun updateCusum(fuelRate: Double): Anomaly? {
        if (!cusumInitialized) {
            cusumReference = fuelRate
            cusumInitialized = true
            return null
        }

        val diff = fuelRate - cusumReference - CUSUM_DRIFT
        cusumPositive = maxOf(0.0, cusumPositive + diff)
        cusumNegative = minOf(0.0, cusumNegative + diff)

        return when {
            cusumPositive > CUSUM_THRESHOLD -> {
                cusumPositive = 0.0 // Reset after alarm
                Anomaly(
                    type = AnomalyType.ABNORMAL_CONSUMPTION,
                    severity = AnomalySeverity.HIGH,
                    score = 0.9f,
                    details = "CUSUM detected sustained fuel consumption increase",
                    timestamp = System.currentTimeMillis(),
                )
            }
            cusumNegative < -CUSUM_THRESHOLD -> {
                cusumNegative = 0.0
                Anomaly(
                    type = AnomalyType.ABNORMAL_CONSUMPTION,
                    severity = AnomalySeverity.MEDIUM,
                    score = 0.7f,
                    details = "CUSUM detected sustained fuel consumption decrease (possible sensor issue)",
                    timestamp = System.currentTimeMillis(),
                )
            }
            else -> null
        }
    }

    private fun ruleBasedChecks(
        speed: Double, rpm: Double, fuelRate: Double,
        temp: Double, voltage: Double, throttle: Double,
    ): List<Anomaly> {
        val anomalies = mutableListOf<Anomaly>()

        if (temp > 120) {
            anomalies.add(Anomaly(AnomalyType.OVERHEATING, AnomalySeverity.HIGH, 0.95f, "Critical temperature: ${temp}°C", System.currentTimeMillis()))
        } else if (temp > 110) {
            anomalies.add(Anomaly(AnomalyType.OVERHEATING, AnomalySeverity.MEDIUM, 0.7f, "High temperature: ${temp}°C", System.currentTimeMillis()))
        }

        if (voltage < 11.0) {
            anomalies.add(Anomaly(AnomalyType.LOW_BATTERY, AnomalySeverity.HIGH, 0.9f, "Critical voltage: ${voltage}V", System.currentTimeMillis()))
        } else if (voltage < 12.0) {
            anomalies.add(Anomaly(AnomalyType.LOW_BATTERY, AnomalySeverity.MEDIUM, 0.6f, "Low voltage: ${voltage}V", System.currentTimeMillis()))
        }

        if (fuelRate > 10.0 && speed > 10) {
            anomalies.add(Anomaly(AnomalyType.FUEL_LEAK, AnomalySeverity.HIGH, 0.85f, "Extreme fuel rate: ${String.format("%.1f", fuelRate)} L/100km", System.currentTimeMillis()))
        }

        if (rpm > 9000) {
            anomalies.add(Anomaly(AnomalyType.SENSOR_FAULT, AnomalySeverity.HIGH, 0.9f, "RPM exceeds redline: ${rpm}", System.currentTimeMillis()))
        }

        if (speed > 0 && rpm < 500) {
            anomalies.add(Anomaly(AnomalyType.SENSOR_FAULT, AnomalySeverity.MEDIUM, 0.6f, "RPM too low for speed", System.currentTimeMillis()))
        }

        return anomalies
    }
}

class IsolationTree {
    private var left: IsolationTree? = null
    private var right: IsolationTree? = null
    private var splitFeature: Int = -1
    private var splitValue: Double = 0.0
    private var size: Int = 0
    private var isLeaf = false

    companion object {
        private const val MAX_DEPTH = 10
    }

    fun build(data: Array<DoubleArray>, depth: Int): IsolationTree {
        size = data.size
        if (size <= 1 || depth >= MAX_DEPTH) {
            isLeaf = true
            return this
        }

        // Random feature and split value
        splitFeature = (0..5).random()
        val values = data.map { it[splitFeature] }.toDoubleArray()
        val minVal = values.minOrNull()?.toDouble() ?: 0.0
        val maxVal = values.maxOrNull()?.toDouble() ?: 1.0
        splitValue = minVal + (maxVal - minVal) * Math.random()

        val leftData = mutableListOf<DoubleArray>()
        val rightData = mutableListOf<DoubleArray>()

        for (sample in data) {
            if (sample[splitFeature] < splitValue) leftData.add(sample) else rightData.add(sample)
        }

        if (leftData.isNotEmpty()) {
            left = IsolationTree().build(leftData.toTypedArray(), depth + 1)
        }
        if (rightData.isNotEmpty()) {
            right = IsolationTree().build(rightData.toTypedArray(), depth + 1)
        }

        return this
    }

    fun pathLength(sample: DoubleArray, depth: Int): Double {
        if (isLeaf || size <= 1) {
            return depth + c(size)
        }
        return if (sample[splitFeature] < splitValue) {
            left?.pathLength(sample, depth + 1) ?: depth.toDouble()
        } else {
            right?.pathLength(sample, depth + 1) ?: depth.toDouble()
        }
    }

    private fun c(n: Int): Double {
        if (n <= 1) return 0.0
        return 2 * (kotlin.math.ln((n - 1).toDouble()) + 0.5772156649) - 2 * (n - 1).toDouble() / n
    }
}

enum class AnomalyType {
    MISFIRE, FUEL_LEAK, OVERHEATING, SENSOR_FAULT, LOW_BATTERY, ABNORMAL_CONSUMPTION
}

enum class AnomalySeverity { LOW, MEDIUM, HIGH }

data class Anomaly(
    val type: AnomalyType,
    val severity: AnomalySeverity,
    val score: Float,
    val details: String,
    val timestamp: Long,
)