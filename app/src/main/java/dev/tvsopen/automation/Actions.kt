package dev.tvsopen.automation

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dev.tvsopen.analytics.algorithms.Anomaly
import dev.tvsopen.analytics.algorithms.AnomalyType
import dev.tvsopen.analytics.algorithms.AnomalySeverity

/**
 * Pre-built action implementations for common automation scenarios.
 */
object Actions {

    /**
     * Creates a low fuel notification action.
     */
    fun lowFuelAlert(bars: Int): Action.Notification {
        return Action.Notification(
            title = "Low Fuel Warning",
            message = "Fuel level at $bars bar${if (bars > 1) "s" else ""}. Find nearest petrol pump?",
            priority = NotificationPriority.HIGH,
        )
    }

    /**
     * Creates a speed limit warning notification.
     */
    fun speedLimitWarning(limit: Int, current: Int): Action.Notification {
        return Action.Notification(
            title = "Speed Limit Exceeded",
            message = "You're doing ${current}km/h in a ${limit}km/h zone",
            priority = NotificationPriority.HIGH,
        )
    }

    /**
     * Creates an anomaly detected notification.
     */
    fun anomalyDetected(anomaly: Anomaly): Action.Notification {
        val title = when (anomaly.type) {
            AnomalyType.MISFIRE -> "Engine Misfire Detected"
            AnomalyType.FUEL_LEAK -> "Possible Fuel Leak"
            AnomalyType.OVERHEATING -> "Engine Overheating"
            AnomalyType.SENSOR_FAULT -> "Sensor Fault"
            AnomalyType.LOW_BATTERY -> "Low Battery Voltage"
            AnomalyType.ABNORMAL_CONSUMPTION -> "Abnormal Fuel Consumption"
        }
        return Action.Notification(
            title = title,
            message = anomaly.details,
            priority = if (anomaly.severity == AnomalySeverity.HIGH) NotificationPriority.URGENT else NotificationPriority.HIGH,
        )
    }

    /**
     * Creates a geo-fence arrival notification.
     */
    fun geoFenceArrival(placeName: String): Action.Notification {
        return Action.Notification(
            title = "Arrived at $placeName",
            message = "Ride logged automatically",
            priority = NotificationPriority.DEFAULT,
        )
    }

    /**
     * Creates a maintenance reminder notification.
     */
    fun maintenanceReminder(component: String, current: Float, threshold: Float): Action.Notification {
        return Action.Notification(
            title = "Maintenance Due: $component",
            message = "Current wear: ${current.toInt()}% (threshold: ${threshold.toInt()}%)",
            priority = NotificationPriority.HIGH,
        )
    }

    /**
     * Creates a daily eco-score summary notification.
     */
    fun dailyEcoSummary(avgScore: Int, rides: Int): Action.Notification {
        return Action.Notification(
            title = "Daily Ride Summary",
            message = "$rides rides • Avg Eco Score: $avgScore/100",
            priority = NotificationPriority.LOW,
        )
    }

    /**
     * Creates a battery health warning notification.
     */
    fun batteryHealthWarning(healthPct: Float, daysRemaining: Int): Action.Notification {
        return Action.Notification(
            title = "Battery Health Declining",
            message = "Battery at ${healthPct.toInt()}% health. Est. ${daysRemaining} days until replacement needed.",
            priority = NotificationPriority.HIGH,
        )
    }

    /**
     * Creates a reachable destination notification.
     */
    fun destinationUnreachable(destination: String, neededFuel: Float, currentFuel: Float): Action.Notification {
        return Action.Notification(
            title = "Cannot Reach $destination",
            message = "Need ${neededFuel.toString().take(4)}L but only have ${currentFuel.toString().take(4)}L. Refuel first.",
            priority = NotificationPriority.HIGH,
        )
    }

    /**
     * Builds a standard notification for the app.
     */
    fun buildNotification(
        context: Context,
        title: String,
        message: String,
        priority: Int = NotificationCompat.PRIORITY_DEFAULT,
        actionIntent: PendingIntent? = null,
    ): NotificationCompat.Builder {
        return NotificationCompat.Builder(context, "maddy_bike_alerts")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(actionIntent)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
    }
}

/**
 * Pre-defined rule templates for common use cases.
 */
object RuleTemplates {

    fun lowFuelRule(bars: Int = 2): Rule {
        return Rule(
            name = "Low Fuel Alert",
            description = "Notify when fuel drops below $bars bars",
            trigger = Trigger.Telemetry(
                field = TelemetryField.FUEL_BARS,
                operator = Operator.LTE,
                value = bars.toDouble(),
            ),
            condition = Condition.Always(),
            actions = listOf(Actions.lowFuelAlert(bars)),
            cooldownMs = 10 * 60 * 1000, // 10 min cooldown
        )
    }

    fun speedLimitRule(limitKmh: Int = 80): Rule {
        return Rule(
            name = "Speed Limit Warning",
            description = "Warn when exceeding $limitKmh km/h",
            trigger = Trigger.Telemetry(
                field = TelemetryField.SPEED,
                operator = Operator.GT,
                value = limitKmh.toDouble(),
            ),
            condition = Condition.Always(),
            actions = listOf(Actions.speedLimitWarning(limitKmh, limitKmh + 5)),
            cooldownMs = 30 * 1000, // 30 sec cooldown
        )
    }

    fun anomalyRule(): Rule {
        return Rule(
            name = "Anomaly Detection",
            description = "Notify on any detected anomaly",
            trigger = Trigger.Anomaly(type = null, severity = null),
            condition = Condition.Always(),
            actions = listOf(
                Action.LogEvent("anomaly_detected", mapOf()),
            ),
            cooldownMs = 60 * 1000,
        )
    }

    fun homeArrivalRule(homeLat: Double, homeLng: Double, radiusM: Double = 100.0): Rule {
        return Rule(
            name = "Home Arrival",
            description = "Log ride when arriving home",
            trigger = Trigger.GeoFence(
                lat = homeLat,
                lng = homeLng,
                radiusMeters = radiusM,
                event = GeoEvent.ENTER,
            ),
            condition = Condition.Always(),
            actions = listOf(
                Actions.geoFenceArrival("Home"),
                Action.LogEvent("arrived_home", mapOf()),
                Action.SyncNow(),
            ),
            cooldownMs = 30 * 60 * 1000, // 30 min
        )
    }

    fun workArrivalRule(workLat: Double, workLng: Double, radiusM: Double = 100.0): Rule {
        return Rule(
            name = "Work Arrival",
            description = "Log ride when arriving at work",
            trigger = Trigger.GeoFence(
                lat = workLat,
                lng = workLng,
                radiusMeters = radiusM,
                event = GeoEvent.ENTER,
            ),
            condition = Condition.TimeWindow(
                startHour = 6,
                endHour = 11,
                daysOfWeek = intArrayOf(2, 3, 4, 5, 6), // Mon-Fri
            ),
            actions = listOf(
                Actions.geoFenceArrival("Work"),
                Action.LogEvent("arrived_work", mapOf()),
                Action.SyncNow(),
            ),
            cooldownMs = 30 * 60 * 1000,
        )
    }

    fun dailyEcoSummaryRule(): Rule {
        return Rule(
            name = "Daily Eco Summary",
            description = "Send daily eco-score summary at 10 PM",
            trigger = Trigger.Time(cronExpression = "0 22 * * *"),
            condition = Condition.Always(),
            actions = listOf(
                Action.LogEvent("daily_summary_requested", mapOf()),
            ),
            cooldownMs = 24 * 60 * 60 * 1000,
        )
    }

    fun batteryHealthRule(): Rule {
        return Rule(
            name = "Battery Health Monitor",
            description = "Warn when battery health drops below 40%",
            trigger = Trigger.Battery(levelPercent = 40.0, operator = Operator.LTE),
            condition = Condition.Always(),
            actions = listOf(
                Actions.batteryHealthWarning(40f, 30),
                Action.LogEvent("battery_health_low", mapOf()),
            ),
            cooldownMs = 24 * 60 * 60 * 1000,
        )
    }

    fun maintenanceRule(component: String, thresholdPct: Float): Rule {
        return Rule(
            name = "$component Maintenance",
            description = "Remind when $component wear exceeds ${thresholdPct.toInt()}%",
            trigger = Trigger.Telemetry(
                field = when (component) {
                    "Engine" -> TelemetryField.ODOMETER // Proxy
                    "Brakes" -> TelemetryField.ODOMETER
                    "Tires" -> TelemetryField.ODOMETER
                    else -> TelemetryField.ODOMETER
                },
                operator = Operator.GT,
                value = 0.0, // Placeholder; actual check in condition
            ),
            condition = Condition.Always(), // Would need custom condition for wear %
            actions = listOf(
                Actions.maintenanceReminder(component, thresholdPct, thresholdPct),
                Action.LogEvent("maintenance_due_$component", mapOf()),
            ),
            cooldownMs = 7 * 24 * 60 * 60 * 1000, // 1 week
        )
    }

    fun getDefaultRules(homeLat: Double? = null, homeLng: Double? = null, workLat: Double? = null, workLng: Double? = null): List<Rule> {
        val rules = mutableListOf<Rule>()
        rules.add(lowFuelRule())
        rules.add(speedLimitRule())
        rules.add(anomalyRule())
        rules.add(dailyEcoSummaryRule())
        rules.add(batteryHealthRule())

        homeLat?.let { lat ->
            homeLng?.let { lng ->
                rules.add(homeArrivalRule(lat, lng))
            }
        }

        workLat?.let { lat ->
            workLng?.let { lng ->
                rules.add(workArrivalRule(lat, lng))
            }
        }

        return rules
    }
}