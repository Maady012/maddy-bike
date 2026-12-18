package dev.tvsopen.automation

import dev.tvsopen.analytics.algorithms.AnomalyDetector
import dev.tvsopen.analytics.algorithms.AnomalyType
import dev.tvsopen.analytics.algorithms.AnomalySeverity
import dev.tvsopen.session.Telemetry
import kotlinx.serialization.Serializable

/**
 * Automation Rule: Trigger + Condition -> Action
 */
@Serializable
data class Rule(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val enabled: Boolean = true,
    val trigger: Trigger,
    val condition: Condition,
    val actions: List<Action>,
    val cooldownMs: Long = 60_000, // Minimum time between firings
    val lastFired: Long = 0,
)

@Serializable
sealed class Trigger {
    @Serializable data class Telemetry(val field: TelemetryField, val operator: Operator, val value: Double) : Trigger()
    @Serializable data class Anomaly(val type: AnomalyType?, val severity: AnomalySeverity?) : Trigger()
    @Serializable data class GeoFence(val lat: Double, val lng: Double, val radiusMeters: Double, val event: GeoEvent) : Trigger()
    @Serializable data class Time(val cronExpression: String) : Trigger() // e.g., "0 8 * * 1-5"
    @Serializable data class RideEvent(val event: RideEventType) : Trigger()
    @Serializable data class Connection(val connected: Boolean) : Trigger()
    @Serializable data class Battery(val levelPercent: Double, val operator: Operator) : Trigger()
}

@Serializable
enum class TelemetryField {
    SPEED, RPM, FUEL_BARS, FUEL_ECONOMY, BATTERY_VOLTAGE, ENGINE_TEMP, ODOMETER, ECO_SCORE
}

@Serializable
enum class Operator { GT, LT, EQ, GTE, LTE, BETWEEN }

@Serializable
enum class GeoEvent { ENTER, EXIT, DWELL }

@Serializable
enum class RideEventType { START, END, PAUSE, RESUME }

@Serializable
sealed class Condition {
    @Serializable data class Always(val dummy: Boolean = false) : Condition()
    @Serializable data class And(val conditions: List<Condition>) : Condition()
    @Serializable data class Or(val conditions: List<Condition>) : Condition()
    @Serializable data class Not(val condition: Condition) : Condition()
    @Serializable data class SpeedRange(val min: Double, val max: Double) : Condition()
    @Serializable data class TimeWindow(val startHour: Int, val endHour: Int, val daysOfWeek: IntArray) : Condition()
    @Serializable data class FuelAbove(val bars: Int) : Condition()
    @Serializable data class BatteryAbove(val percent: Double) : Condition()
}

@Serializable
sealed class Action {
    @Serializable data class Notification(val title: String, val message: String, val priority: NotificationPriority) : Action()
    @Serializable data class LogEvent(val eventName: String, val metadata: Map<String, String>) : Action()
    @Serializable data class SyncNow(val dummy: Boolean = false) : Action()
    @Serializable data class NavigateTo(val lat: Double, val lng: Double, val label: String) : Action()
    @Serializable data class ShowNearby(val type: NearbyType) : Action()
    @Serializable data class SetSetting(val key: String, val value: String) : Action()
    @Serializable data class Vibrate(val pattern: VibrationPattern) : Action()
    @Serializable data class SendToCluster(val frameType: Int, val payload: ByteArray) : Action()
}

@Serializable
enum class NotificationPriority { LOW, DEFAULT, HIGH, URGENT }

@Serializable
enum class NearbyType { PETROL_PUMP, CHARGING_STATION, SERVICE_CENTER, PARKING }

@Serializable
enum class VibrationPattern { SHORT, LONG, DOUBLE, HEARTBEAT }