package dev.tvsopen.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tvsopen.ui.theme.MaddyBike
import androidx.compose.material3.icons.filled.Download
import androidx.compose.material3.icons.filled.Delete
import androidx.compose.material3.icons.filled.DirectionsBike
import androidx.compose.material3.icons.filled.Timer
import androidx.compose.material3.icons.filled.Speed
import androidx.compose.material3.icons.filled.Eco
import androidx.compose.material3.icons.filled.DirectionsRun
import androidx.compose.material3.icons.filled.DirectionsRun

@Composable
fun RideHistoryScreen(
    rides: List<RideSummaryUi>,
    onRideClick: (RideSummaryUi) -> Unit,
    onDeleteRide: (String) -> Unit,
    onExportGpx: (String) -> Unit,
    isLoading: Boolean = false,
    hasMore: Boolean = true,
    onLoadMore: () -> Unit,
) {
    MaddyBike {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text("Ride History", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface,
                ),
            )

            if (isLoading && rides.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(rides, key = { it.id }) { ride ->
                        RideHistoryItem(
                            ride = ride,
                            onClick = { onRideClick(ride) },
                            onDelete = { onDeleteRide(ride.id) },
                            onExportGpx = { onExportGpx(ride.id) },
                        )
                    }

                    if (hasMore) {
                        items(1) {
                            Button(
                                onClick = onLoadMore,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                            ) {
                                Text("Load More Rides")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RideHistoryItem(
    ride: RideSummaryUi,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onExportGpx: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth(),
        onClick = onClick,
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = ride.formattedDate,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = ride.formattedTime,
                        fontSize = 12.sp,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Ride type badge
                Box(
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .background(ride.typeColor)
                        .clip(RoundedCornerShape(12.dp)),
                ) {
                    Text(
                        text = ride.typeLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))

            // Stats row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                StatColumn(label = "Distance", value = "${String.format("%.1f", ride.distanceKm)} km", icon = { Icon(imageVector = androidx.compose.material.icons.filled.DirectionsBike, contentDescription = null, modifier = Modifier.size(20.dp)) })
                StatColumn(label = "Duration", value = ride.formattedDuration, icon = { Icon(imageVector = androidx.compose.material.icons.filled.Timer, contentDescription = null, modifier = Modifier.size(20.dp)) })
                StatColumn(label = "Avg Speed", value = "${String.format("%.1f", ride.avgSpeedKmh)} km/h", icon = { Icon(imageVector = androidx.compose.material.icons.filled.Speed, contentDescription = null, modifier = Modifier.size(20.dp)) })
                StatColumn(label = "Economy", value = "${String.format("%.1f", ride.fuelEconomyKmL)} km/L", icon = { Icon(imageVector = androidx.compose.material.icons.filled.Eco, contentDescription = null, modifier = Modifier.size(20.dp)) })
            }

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))

            // Eco score + actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EcoScoreBadge(score = ride.ecoScore)

                    if (ride.anomalyCount > 0) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .background(Color.Red.copy(alpha = 0.15f))
                                .clip(RoundedCornerShape(12.dp)),
                        ) {
                            Text(
                                text = "⚠ ${ride.anomalyCount} anomalies",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Red,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = onExportGpx) {
                        Icon(
                            imageVector = androidx.compose.material.icons.filled.Download,
                            contentDescription = "Export GPX",
                            tint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = androidx.compose.material.icons.filled.Delete,
                            contentDescription = "Delete",
                            tint = androidx.compose.material3.MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatColumn(label: String, value: String, icon: @Composable () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        icon()
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(text = label, fontSize = 10.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun EcoScoreBadge(score: Int) {
    val color = when {
        score >= 80 -> Color.Green
        score >= 60 -> Color(0xFFEAB308)
        else -> Color.Red
    }

    Box(
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .background(color.copy(alpha = 0.15f))
            .clip(RoundedCornerShape(12.dp)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(color)
                    .clip(androidx.compose.foundation.shape.CircleShape),
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Eco: $score",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = color,
            )
        }
    }
}

// Icons
@Composable
fun DistanceIcon() {
    Icon(
        imageVector = androidx.compose.material.icons.filled.DirectionsBike,
        contentDescription = null,
        modifier = Modifier.size(20.dp),
        tint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
    )
}

@Composable
fun DurationIcon() {
    Icon(
        imageVector = androidx.compose.material.icons.filled.Timer,
        contentDescription = null,
        modifier = Modifier.size(20.dp),
        tint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
    )
}

@Composable
fun SpeedIcon() {
    Icon(
        imageVector = androidx.compose.material.icons.filled.Speed,
        contentDescription = null,
        modifier = Modifier.size(20.dp),
        tint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
    )
}

@Composable
fun EconomyIcon() {
    Icon(
        imageVector = androidx.compose.material.icons.filled.Eco,
        contentDescription = null,
        modifier = Modifier.size(20.dp),
        tint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
    )
}

// UI State
data class RideSummaryUi(
    val id: String,
    val startMs: Long,
    val endMs: Long,
    val distanceKm: Float,
    val durationMs: Long,
    val avgSpeedKmh: Float,
    val maxSpeedKmh: Float,
    val fuelEconomyKmL: Float,
    val ecoScore: Int,
    val cityKm: Float,
    val highwayKm: Float,
    val idleKm: Float,
    val anomalyCount: Int,
    val typeLabel: String,
    val typeColor: Color,
    val formattedDate: String,
    val formattedTime: String,
    val formattedDuration: String,
) {
    companion object {
        fun from(ride: Any): RideSummaryUi {
            // This would be implemented with actual data class
            return RideSummaryUi(
                id = "",
                startMs = 0,
                endMs = 0,
                distanceKm = 0f,
                durationMs = 0,
                avgSpeedKmh = 0f,
                maxSpeedKmh = 0f,
                fuelEconomyKmL = 0f,
                ecoScore = 0,
                cityKm = 0f,
                highwayKm = 0f,
                idleKm = 0f,
                anomalyCount = 0,
                typeLabel = "Mixed",
                typeColor = Color.Gray,
                formattedDate = "",
                formattedTime = "",
                formattedDuration = "",
            )
        }
    }
}