package dev.tvsopen.ui.components

import androidx.compose.animation.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.infiniteRepeatable
import androidx.compose.animation.tween
import androidx.compose.animation.RepeatMode
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.drawArc
import androidx.compose.ui.graphics.drawscope.drawCircle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tvsopen.ui.theme.MaddySurface

@Composable
fun HeroTile(
    modifier: Modifier = Modifier,
    label: String,
    value: Float,
    unit: String,
    icon: @Composable () -> Unit,
    color: androidx.compose.ui.graphics.Color,
    trend: Float? = null, // percentage change
    isLive: Boolean = false,
) {
    val animatedValue by animateFloatAsState(
        targetValue = value,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f),
    )

    val animatedProgress by animateFloatAsState(
        targetValue = (value / 100f).coerceIn(0f, 1f), // Assume max 100 for progress ring
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f),
    )

    MaddySurface(
        modifier = modifier
            .fillMaxWidth()
            .height(120.dp)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = String.format("%.1f", animatedValue),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                    )
                    if (unit.isNotBlank()) {
                        Text(
                            text = unit,
                            fontSize = 14.sp,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    trend?.let { t ->
                        val trendColor = if (t >= 0) Color.Green else Color.Red
                        val trendText = if (t >= 0) "+${t}%" else "${t}%"
                        Text(
                            text = trendText,
                            fontSize = 12.sp,
                            color = trendColor,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center,
            ) {
                // Progress ring
                Canvas(modifier = Modifier.size(64.dp)) {
                    val strokeWidth = 6f
                    val radius = (size.width - strokeWidth) / 2
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Background ring
                    drawCircle(
                        color = color.copy(alpha = 0.15f),
                        radius = radius,
                        style = Stroke(width = strokeWidth),
                    )

                    // Progress ring
                    if (animatedProgress > 0) {
                        drawArc(
                            color = color,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            topLeft = Offset(center.x - radius, center.y - radius),
                            size = Size(radius * 2, radius * 2),
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                    }
                }

                // Icon
                Box(
                    modifier = Modifier.size(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    icon()
                }

                // Live indicator
                if (isLive) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .align(Alignment.TopEnd)
                            .padding(4.dp),
                    ) {
                        androidx.compose.animation.animateFloatAsState(
                            targetValue = 1f,
                            animationSpec = androidx.compose.animation.infiniteRepeatable(
                                animation = androidx.compose.animation.tween(1000),
                                repeatMode = androidx.compose.animation.RepeatMode.Reverse,
                            ),
                        ).value.let { alpha ->
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .graphicsLayer { this.alpha = alpha }
                                    .background(color)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                        }
                    }
                }
            }
        }
    }
}