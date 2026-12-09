package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.VisualizerStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AudioVisualizer(
    style: VisualizerStyle,
    isPlaying: Boolean,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = MaterialTheme.colorScheme.secondary,
    modifier: Modifier = Modifier,
    height: Dp = 64.dp,
) {
    val transition = rememberInfiniteTransition(label = "visualizer")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "viz_phase",
    )

    val ampScale = if (isPlaying) 1.0f else 0.14f

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        val w = size.width
        val h = size.height
        val midY = h / 2f

        when (style) {
            VisualizerStyle.WAVEFORM -> {
                val path = Path()
                val steps = 64
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val x = t * w
                    val envelope = sin(t * PI).toFloat()
                    val wave = (
                        sin(t * 14f + phase) * 0.55f +
                            sin(t * 27f - phase * 1.6f) * 0.3f +
                            cos(t * 7f + phase * 0.7f) * 0.15f
                        ) * ampScale * envelope
                    val y = midY + wave * (h * 0.42f)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(listOf(accentColor, secondaryColor, accentColor)),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            VisualizerStyle.BARS -> {
                val barCount = 28
                val gap = w / (barCount * 1.8f)
                val barW = (w - gap * (barCount - 1)) / barCount
                for (i in 0 until barCount) {
                    val norm = i.toFloat() / barCount
                    val energy = (0.25f + 0.75f * kotlin.math.abs(sin(norm * 6f + phase * 1.4f) * cos(norm * 11f - phase))) * ampScale
                    val barH = (energy * h).coerceAtLeast(4.dp.toPx())
                    val x = i * (barW + gap)
                    val y = (h - barH) / 2f
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(secondaryColor, accentColor)),
                        topLeft = Offset(x, y),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                    )
                }
            }

            VisualizerStyle.CIRCULAR -> {
                val radius = minOf(w, h) * 0.30f
                val cx = w / 2f
                val cy = h / 2f
                val spokes = 40
                for (i in 0 until spokes) {
                    val angle = (i.toFloat() / spokes) * 2f * PI.toFloat()
                    val mag = (0.3f + 0.7f * kotlin.math.abs(sin(angle * 3f + phase * 1.5f))) * ampScale
                    val inner = radius * 0.78f
                    val outer = radius + mag * (minOf(w, h) * 0.18f)
                    val start = Offset(cx + cos(angle) * inner, cy + sin(angle) * inner)
                    val end = Offset(cx + cos(angle) * outer, cy + sin(angle) * outer)
                    drawLine(
                        color = if (i % 2 == 0) accentColor else secondaryColor,
                        start = start,
                        end = end,
                        strokeWidth = 2.4.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            VisualizerStyle.SPECTRUM -> {
                val path = Path()
                val fillPath = Path()
                val points = 36
                fillPath.moveTo(0f, h)
                for (i in 0..points) {
                    val t = i.toFloat() / points
                    val x = t * w
                    val mag = (0.18f + 0.82f * kotlin.math.abs(sin(t * 9f + phase) * cos(t * 5f - phase * 0.8f))) * ampScale
                    val y = h - (mag * h * 0.88f)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
                fillPath.lineTo(w, h)
                fillPath.close()
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        listOf(accentColor.copy(alpha = 0.42f), Color.Transparent),
                    ),
                )
                drawPath(
                    path = path,
                    color = accentColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            VisualizerStyle.MINIMAL_PULSE -> {
                val pulse = (0.35f + 0.65f * ((sin(phase) + 1f) / 2f)) * ampScale
                val cx = w / 2f
                val cy = h / 2f
                val maxR = minOf(w, h) * 0.44f
                drawCircle(
                    color = accentColor.copy(alpha = 0.18f),
                    radius = maxR * (0.4f + 0.6f * pulse),
                    center = Offset(cx, cy),
                )
                drawCircle(
                    color = secondaryColor.copy(alpha = 0.35f),
                    radius = maxR * (0.28f + 0.42f * pulse),
                    center = Offset(cx, cy),
                )
                drawCircle(
                    color = accentColor,
                    radius = maxR * 0.22f,
                    center = Offset(cx, cy),
                )
            }
        }
    }
}
