package dev.tvsopen.automation

import android.app.NotificationManager
import android.content.Context
import android.location.Location
import dev.tvsopen.analytics.algorithms.AnomalyDetector
import dev.tvsopen.analytics.algorithms.AnomalyType
import dev.tvsopen.analytics.algorithms.AnomalySeverity
import dev.tvsopen.analytics.algorithms.Anomaly
import dev.tvsopen.session.Telemetry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap

/**
 * RuleEngine evaluates triggers against the telemetry stream and fires actions.
 *
 * Evaluation happens on every telemetry tick (< 100ms latency target).
 * Rules are stored as JSON for persistence.
 */
class RuleEngine private constructor(
    private val context: Context,
    private val scope: CoroutineScope,
) {

    private val rules = ConcurrentHashMap<String, Rule>()
    private val _activeRules = MutableStateFlow<List<Rule>>(emptyList())
    val activeRules = _activeRules.asStateFlow()

    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        @Volatile private var INSTANCE: RuleEngine? = null
        fun getInstance(context: Context, scope: CoroutineScope): RuleEngine =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: RuleEngine(context.applicationContext, scope).also { INSTANCE = it }
            }
    }

    /** Adds or updates a rule. */
    fun addRule(rule: Rule) {
        rules[rule.id] = rule
        refreshActiveRules()
    }

    /** Removes a rule by ID. */
    fun removeRule(ruleId: String) {
        rules.remove(ruleId)
        refreshActiveRules()
    }

    /** Gets all rules. */
    fun getRules(): List<Rule> = rules.values.toList()

    /** Enables or disables a rule. */
    fun setRuleEnabled(ruleId: String, enabled: Boolean) {
        rules[ruleId]?.let { rules[ruleId] = it.copy(enabled = enabled) }
        refreshActiveRules()
    }

    /** Evaluates all active rules against current telemetry. Call on every telemetry tick. */
    fun evaluate(telemetry: Telemetry, anomalies: List<Anomaly> = emptyList()) {
        val now = System.currentTimeMillis()
        val active = rules.values.filter { it.enabled }

        for (rule in active) {
            // Cooldown check
            if (now - rule.lastFired < rule.cooldownMs) continue

            // Evaluate trigger
            val triggerFired = evaluateTrigger(rule.trigger, telemetry, anomalies)
            if (!triggerFired) continue

            // Evaluate condition
            val conditionMet = evaluateCondition(rule.condition, telemetry)
            if (!conditionMet) continue

            // Fire actions
            fireActions(rule.actions, telemetry)

            // Update last fired
            rules[rule.id] = rule.copy(lastFired = now)
        }
    }

    /** Evaluates a geo-fence trigger against current location. */
    fun evaluateGeoFence(location: Location) {
        val now = System.currentTimeMillis()
        for (rule in rules.values.filter { it.enabled }) {
            if (rule.trigger !is Trigger.GeoFence) continue
            if (now - rule.lastFired < rule.cooldownMs) continue

            val distance = haversineDistance(
                location.latitude, location.longitude,
                rule.trigger.lat, rule.trigger.lng
            )

            val inside = distance <= rule.trigger.radiusMeters
            val fired = when (rule.trigger.event) {
                GeoEvent.ENTER -> inside
                GeoEvent.EXIT -> !inside
                GeoEvent.DWELL -> inside // Simplified; would need dwell time tracking
            }

            if (fired) {
                fireActions(rule.actions, Telemetry())
                rules[rule.id] = rule.copy(lastFired = now)
            }
        }
    }

    private fun refreshActiveRules() {
        _activeRules.value = rules.values.filter { it.enabled }.toList()
    }

    private fun evaluateTrigger(
        trigger: Trigger,
        telemetry: Telemetry,
        anomalies: List<Anomaly>,
    ): Boolean = when (trigger) {
        is Trigger.Telemetry -> evaluateTelemetryTrigger(trigger, telemetry)
        is Trigger.Anomaly -> evaluateAnomalyTrigger(trigger, anomalies)
        is Trigger.GeoFence -> false // Handled separately via location
        is Trigger.Time -> false // Handled by scheduler
        is Trigger.RideEvent -> false // Handled by ride tracker
        is Trigger.Connection -> false // Handled by connection observer
        is Trigger.Battery -> evaluateBatteryTrigger(trigger, telemetry)
    }

    private fun evaluateTelemetryTrigger(trigger: Trigger.Telemetry, telemetry: Telemetry): Boolean {
        val value = when (trigger.field) {
            TelemetryField.SPEED -> telemetry.speedKmh?.toDouble() ?: return false
            TelemetryField.RPM -> telemetry.engineRpm?.toDouble() ?: return false
            TelemetryField.FUEL_BARS -> telemetry.fuelBars?.toDouble() ?: return false
            TelemetryField.FUEL_ECONOMY -> telemetry.instantEconomyKmpl?.toDouble() ?: return false
            TelemetryField.BATTERY_VOLTAGE -> telemetry.batteryVoltage?.toDouble() ?: return false
            TelemetryField.ENGINE_TEMP -> telemetry.engineTempC?.toDouble() ?: return false
            TelemetryField.ODOMETER -> telemetry.odometerKm ?: return false
            TelemetryField.ECO_SCORE -> 0.0 // Not available in Telemetry
        }

        return when (trigger.operator) {
            Operator.GT -> value > trigger.value
            Operator.LT -> value < trigger.value
            Operator.EQ -> value == trigger.value
            Operator.GTE -> value >= trigger.value
            Operator.LTE -> value <= trigger.value
            Operator.BETWEEN -> true // Simplified; would need range values
        }
    }

    private fun evaluateAnomalyTrigger(
        trigger: Trigger.Anomaly,
        anomalies: List<Anomaly>,
    ): Boolean {
        return anomalies.any { anomaly ->
            (trigger.type == null || anomaly.type == trigger.type) &&
                    (trigger.severity == null || anomaly.severity == trigger.severity)
        }
    }

    private fun evaluateBatteryTrigger(trigger: Trigger.Battery, telemetry: Telemetry): Boolean {
        val voltage = telemetry.batteryVoltage ?: return false
        val pct = (voltage / 14.4 * 100).coerceIn(0.0, 100.0)
        return when (trigger.operator) {
            Operator.GT -> pct > trigger.levelPercent
            Operator.LT -> pct < trigger.levelPercent
            Operator.GTE -> pct >= trigger.levelPercent
            Operator.LTE -> pct <= trigger.levelPercent
            else -> false
        }
    }

    private fun evaluateCondition(condition: Condition, telemetry: Telemetry): Boolean = when (condition) {
        is Condition.Always -> true
        is Condition.And -> condition.conditions.all { evaluateCondition(it, telemetry) }
        is Condition.Or -> condition.conditions.any { evaluateCondition(it, telemetry) }
        is Condition.Not -> !evaluateCondition(condition.condition, telemetry)
        is Condition.SpeedRange -> {
            telemetry.speedKmh?.let { speed ->
                speed >= condition.min && speed <= condition.max
            } ?: false
        }
        is Condition.TimeWindow -> {
            val now = java.util.Calendar.getInstance()
            val hour = now.get(java.util.Calendar.HOUR_OF_DAY)
            val day = now.get(java.util.Calendar.DAY_OF_WEEK)
            hour in condition.startHour..condition.endHour &&
                    condition.daysOfWeek.contains(day)
        }
        is Condition.FuelAbove -> {
            telemetry.fuelBars?.let { bars ->
                bars >= condition.bars
            } ?: false
        }
        is Condition.BatteryAbove -> {
            telemetry.batteryVoltage?.let { voltage ->
                val pct = (voltage / 14.4 * 100).coerceIn(0.0, 100.0)
                pct >= condition.percent
            } ?: false
        }
    }

    private fun fireActions(actions: List<Action>, telemetry: Telemetry) {
        for (action in actions) {
            scope.launch { fireAction(action, telemetry) }
        }
    }

    private suspend fun fireAction(action: Action, telemetry: Telemetry) {
        when (action) {
            is Action.Notification -> sendNotification(action.title, action.message, action.priority)
            is Action.LogEvent -> logEvent(action.eventName, action.metadata)
            is Action.SyncNow -> syncNow()
            is Action.NavigateTo -> navigateTo(action.lat, action.lng, action.label)
            is Action.ShowNearby -> showNearby(action.type)
            is Action.SetSetting -> setSetting(action.key, action.value)
            is Action.Vibrate -> vibrate(action.pattern)
            is Action.SendToCluster -> sendToCluster(action.frameType, action.payload)
        }
    }

    private fun sendNotification(title: String, message: String, priority: NotificationPriority) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "maddy_bike_alerts"

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val importance = when (priority) {
                NotificationPriority.URGENT -> NotificationManager.IMPORTANCE_HIGH
                NotificationPriority.HIGH -> NotificationManager.IMPORTANCE_HIGH
                NotificationPriority.DEFAULT -> NotificationManager.IMPORTANCE_DEFAULT
                NotificationPriority.LOW -> NotificationManager.IMPORTANCE_LOW
            }
            val channel = android.app.NotificationChannel(channelId, "Maddy Bike Alerts", importance)
            manager.createNotificationChannel(channel)
        }

        val builder = android.app.Notification.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setPriority(when (priority) {
                NotificationPriority.URGENT -> android.app.Notification.PRIORITY_MAX
                NotificationPriority.HIGH -> android.app.Notification.PRIORITY_HIGH
                NotificationPriority.DEFAULT -> android.app.Notification.PRIORITY_DEFAULT
                NotificationPriority.LOW -> android.app.Notification.PRIORITY_LOW
            })

        manager.notify((System.currentTimeMillis() % 10000).toInt(), builder.build())
    }

    private fun logEvent(eventName: String, metadata: Map<String, String>) {
        // Write to local log / analytics
        android.util.Log.d("RuleEngine", "Event: $eventName, Metadata: $metadata")
    }

    private fun syncNow() {
        // Trigger Firebase sync
        android.util.Log.d("RuleEngine", "Sync triggered by rule")
    }

    private fun navigateTo(lat: Double, lng: Double, label: String) {
        android.util.Log.d("RuleEngine", "Navigate to: $label ($lat, $lng)")
    }

    private fun showNearby(type: NearbyType) {
        android.util.Log.d("RuleEngine", "Show nearby: $type")
    }

    private fun setSetting(key: String, value: String) {
        android.util.Log.d("RuleEngine", "Set setting: $key=$value")
    }

    private fun vibrate(pattern: VibrationPattern) {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
        if (vibrator.hasVibrator()) {
            when (pattern) {
                VibrationPattern.SHORT -> vibrator.vibrate(100)
                VibrationPattern.LONG -> vibrator.vibrate(500)
                VibrationPattern.DOUBLE -> {
                    vibrator.vibrate(100)
                    // Would need delayed second vibrate
                }
                VibrationPattern.HEARTBEAT -> {
                    vibrator.vibrate(100)
                }
            }
        }
    }

    private fun sendToCluster(frameType: Int, payload: ByteArray) {
        // Send frame to BLE cluster
        android.util.Log.d("RuleEngine", "Send to cluster: type=$frameType, len=${payload.size}")
    }

    private fun haversineDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val R = 6371000.0 // Earth radius in meters
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2)
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        return R * c
    }

    fun shutdown() {
        scope.coroutineContext.cancel()
    }
}