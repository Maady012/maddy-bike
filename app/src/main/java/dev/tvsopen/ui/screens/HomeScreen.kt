package dev.tvsopen.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.ThermostatAuto
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import kotlin.math.roundToInt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tvsopen.ui.components.HeroTile
import dev.tvsopen.ui.theme.MaddySurface
import dev.tvsopen.ui.theme.MaddyBike

@Composable
fun HomeScreen(
    onStartRide: () -> Unit,
    onEndRide: () -> Unit,
    onPauseRide: () -> Unit,
    isRideActive: Boolean,
    isConnected: Boolean,
    telemetry: TelemetryUiState,
) {
    var expandedSheet by remember { mutableStateOf(false) }

    MaddyBike {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Header
                HeaderRow(isConnected = isConnected)

                // Hero Tiles Grid
                HeroTilesGrid(telemetry = telemetry)

                // Eco Score Gauge
                EcoScoreCard(score = telemetry.ecoScore)

                // Ride Control Bottom Sheet
                RideControlSheet(
                    isExpanded = expandedSheet,
                    onExpand = { expandedSheet = true },
                    onCollapse = { expandedSheet = false },
                    isRideActive = isRideActive,
                    onStartRide = onStartRide,
                    onEndRide = onEndRide,
                    onPauseRide = onPauseRide,
                    rideDuration = telemetry.rideDuration,
                    rideDistance = telemetry.rideDistance,
                )
            }
        }
    }
}

@Composable
fun HeaderRow(isConnected: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = "Maddy Bike",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Jupiter 125",
                fontSize = 14.sp,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Connection indicator
        Box(
            modifier = Modifier.size(40.dp),
            contentAlignment = Alignment.Center,
        ) {
            ConnectionIndicator(isConnected = isConnected)
        }
    }
}

@Composable
fun ConnectionIndicator(isConnected: Boolean) {
    val pulse by animateFloatAsState(
        targetValue = if (isConnected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 100f),
    )

    Box(
        modifier = Modifier
            .size(12.dp)
            .graphicsLayer {
                scaleX = 0.8f + 0.2f * pulse
                scaleY = 0.8f + 0.2f * pulse
                alpha = 0.5f + 0.5f * pulse
            }
            .background(if (isConnected) Color.Green else Color.Red)
            .clip(androidx.compose.foundation.shape.CircleShape),
    )
}

@Composable
fun HeroTilesGrid(telemetry: TelemetryUiState) {
    androidx.compose.foundation.layout.Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Row 1: Speed, RPM, LocalGasStation
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HeroTile(
                modifier = Modifier.weight(1f),
                label = "SPEED",
                value = telemetry.speed,
                unit = "km/h",
                icon = { Icon(imageVector = Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(24.dp)) },
                color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                isLive = true,
            )
            HeroTile(
                modifier = Modifier.weight(1f),
                label = "RPM",
                value = telemetry.rpm,
                unit = "",
                icon = { Icon(imageVector = Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(24.dp)) },
                color = Color(0xFFF97316), // Orange
                isLive = true,
            )
            HeroTile(
                modifier = Modifier.weight(1f),
                label = "FUEL",
                value = telemetry.fuelBars * 100f / 6f,
                unit = "%",
                icon = { Icon(imageVector = Icons.Filled.LocalGasStation, contentDescription = null, modifier = Modifier.size(24.dp)) },
                color = Color(0xFFEAB308), // Amber
                isLive = true,
            )
        }

        // Row 2: Battery, Temp, DTE
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HeroTile(
                modifier = Modifier.weight(1f),
                label = "BATTERY",
                value = telemetry.batteryVoltage,
                unit = "V",
                icon = { Icon(imageVector = Icons.Filled.BatteryFull, contentDescription = null, modifier = Modifier.size(24.dp)) },
                color = Color.Green,
                isLive = true,
            )
            HeroTile(
                modifier = Modifier.weight(1f),
                label = "TEMP",
                value = telemetry.engineTemp,
                unit = "°C",
                icon = { Icon(imageVector = Icons.Filled.ThermostatAuto, contentDescription = null, modifier = Modifier.size(24.dp)) },
                color = Color.Red,
                isLive = true,
            )
            HeroTile(
                modifier = Modifier.weight(1f),
                label = "DTE",
                value = telemetry.dte,
                unit = "km",
                icon = { Icon(imageVector = Icons.Filled.DirectionsCar, contentDescription = null, modifier = Modifier.size(24.dp)) },
                color = Color.Blue,
                isLive = true,
            )
        }
    }
}

@Composable
fun EcoScoreCard(score: Int) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Eco Score",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))

            EcoGauge(score = score, sizeDp = 200.dp)

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "${score}/100",
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                color = getEcoColor(score),
            )

            Text(
                text = getEcoLabel(score),
                fontSize = 14.sp,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun EcoGauge(score: Int, sizeDp: androidx.compose.ui.unit.Dp) {
    val animatedScore by animateFloatAsState(
        targetValue = score.toFloat(),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 150f),
    )

    val trackColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
    val labelColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()

    Canvas(
        modifier = Modifier.size(sizeDp),
    ) {
        val strokeWidth = 12f
        val radius = (this.size.width - strokeWidth) / 2
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        // Background track
        drawArc(
            color = trackColor,
            startAngle = 135f,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )

        // Score arc
        val progress = (animatedScore / 100f).coerceIn(0f, 1f)
        val sweepAngle = 270f * progress

        val color = getEcoColor(animatedScore.roundToInt())

        drawArc(
            color = color,
            startAngle = 135f,
            sweepAngle = sweepAngle,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )

        // Labels
        drawText(
            textMeasurer = textMeasurer,
            text = "Poor",
            style = TextStyle(color = labelColor, fontSize = 12.sp),
            topLeft = Offset(center.x - radius * 1.2f, center.y + radius * 0.1f),
        )
        drawText(
            textMeasurer = textMeasurer,
            text = "Excellent",
            style = TextStyle(color = labelColor, fontSize = 12.sp),
            topLeft = Offset(center.x + radius * 0.3f, center.y + radius * 0.1f),
        )
    }
}

@Composable
fun RideControlSheet(
    isExpanded: Boolean,
    onExpand: () -> Unit,
    onCollapse: () -> Unit,
    isRideActive: Boolean,
    onStartRide: () -> Unit,
    onEndRide: () -> Unit,
    onPauseRide: () -> Unit,
    rideDuration: Long,
    rideDistance: Float,
) {
    // Simplified bottom sheet - would use ModalBottomSheetLayout in real implementation
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .height(if (isExpanded) 200.dp else 100.dp)
            .animateContentSize(),
        elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 8.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Drag handle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .background(androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(2.dp)),
                )
            }

            if (isRideActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Ride in Progress",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = formatDuration(rideDuration) + " • ${String.format("%.1f", rideDistance)} km",
                            fontSize = 14.sp,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(onClick = onPauseRide) {
                            Text("Pause")
                        }
                        Button(
                            onClick = onEndRide,
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = androidx.compose.material3.MaterialTheme.colorScheme.error,
                            ),
                        ) {
                            Text("End Ride")
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onStartRide,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                        ),
                    ) {
                        Text(
                            text = "Start Ride",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

// UI State
data class TelemetryUiState(
    val speed: Float = 0f,
    val rpm: Float = 0f,
    val fuelBars: Int = 0,
    val batteryVoltage: Float = 0f,
    val engineTemp: Float = 0f,
    val dte: Float = 0f,
    val ecoScore: Int = 0,
    val rideDuration: Long = 0,
    val rideDistance: Float = 0f,
)

fun getEcoColor(score: Int): Color = when {
    score >= 80 -> Color.Green
    score >= 60 -> Color(0xFFEAB308) // Amber
    else -> Color.Red
}

fun getEcoLabel(score: Int): String = when {
    score >= 90 -> "Exceptional"
    score >= 80 -> "Excellent"
    score >= 70 -> "Great"
    score >= 60 -> "Good"
    score >= 50 -> "Average"
    score >= 40 -> "Fair"
    score >= 30 -> "Poor"
    else -> "Needs Improvement"
}

fun formatDuration(ms: Long): String {
    val hours = ms / 3_600_000
    val minutes = (ms % 3_600_000) / 60_000
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}
