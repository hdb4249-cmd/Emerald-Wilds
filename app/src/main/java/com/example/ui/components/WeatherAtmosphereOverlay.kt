package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.example.domain.model.GlobalWeather
import kotlin.math.sin

/**
 * Lightweight full-screen weather atmosphere drawn strictly on Canvas with zero asset overhead:
 * - MONSOON: slanted falling rain streaks & cool storm tint
 * - ECLIPSE: slow pulsing crimson danger vignette around the viewport edges
 * - SUNLIT: warm golden diagonal canopy sunbeams drifting gently across the board
 */
@Composable
fun WeatherAtmosphereOverlay(
    weather: GlobalWeather,
    modifier: Modifier = Modifier,
    isPaused: Boolean = false
) {
    if (weather == GlobalWeather.CLEAR) return

    val phase: Float
    val pulse: Float
    if (!isPaused) {
        val infinite = rememberInfiniteTransition(label = "weather_atmosphere")
        phase = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (weather == GlobalWeather.MONSOON) 950 else 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "weather_phase"
        ).value
        pulse = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "weather_pulse"
        ).value
    } else {
        phase = 0f
        pulse = 0.5f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        when (weather) {
            GlobalWeather.MONSOON -> {
                // Cool storm veil
                drawRect(color = Color(0xFF0A243A).copy(alpha = 0.16f))
                // Slanted rain streaks
                val streakCount = 34
                val slantX = -18.dp.toPx()
                val streakH = 34.dp.toPx()
                val strokeW = 1.3.dp.toPx()
                for (i in 0 until streakCount) {
                    val seed = (i * 0.6180339f) % 1f
                    val speed = 0.85f + (i % 4) * 0.2f
                    val progress = (phase * speed + seed) % 1f
                    val x = ((i * 0.293f + seed * 0.5f) % 1.15f) * w
                    val y = progress * (h + streakH * 2f) - streakH
                    val alpha = 0.20f + (i % 3) * 0.08f
                    drawLine(
                        color = Color(0xFFB7E4FF).copy(alpha = alpha),
                        start = Offset(x, y),
                        end = Offset(x + slantX, y + streakH),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
            }

            GlobalWeather.ECLIPSE -> {
                // Slow pulsing crimson edge vignette signaling +1 Red hazard danger
                val edgeAlpha = 0.26f + sin(pulse * Math.PI).toFloat() * 0.14f
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF6B0F1A).copy(alpha = edgeAlpha * 0.55f),
                            Color(0xFFB01E2E).copy(alpha = edgeAlpha)
                        ),
                        center = Offset(w * 0.5f, h * 0.48f),
                        radius = maxOf(w, h) * 0.72f
                    )
                )
            }

            GlobalWeather.SUNLIT -> {
                // Warm golden diagonal sunbeams sweeping gently from upper-left
                val drift = sin(phase * Math.PI * 2.0).toFloat() * w * 0.04f
                val beamSpecs = listOf(
                    Triple(0.08f, 0.22f, 0.13f),
                    Triple(0.36f, 0.18f, 0.10f),
                    Triple(0.64f, 0.20f, 0.09f)
                )
                beamSpecs.forEach { (startFrac, widthFrac, alpha) ->
                    val x0 = w * startFrac + drift
                    val bw = w * widthFrac
                    val path = Path().apply {
                        moveTo(x0, 0f)
                        lineTo(x0 + bw, 0f)
                        lineTo(x0 + bw - w * 0.26f, h)
                        lineTo(x0 - w * 0.26f, h)
                        close()
                    }
                    drawPath(
                        path = path,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFFFE590).copy(alpha = alpha),
                                Color(0xFFFFD66B).copy(alpha = alpha * 0.35f),
                                Color.Transparent
                            ),
                            start = Offset(x0, 0f),
                            end = Offset(x0 - w * 0.20f, h * 0.85f)
                        )
                    )
                }
            }

            GlobalWeather.CLEAR -> Unit
        }
    }
}
