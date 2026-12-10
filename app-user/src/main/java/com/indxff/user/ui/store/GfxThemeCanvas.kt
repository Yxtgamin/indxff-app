package com.indxff.user.ui.store

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.indxff.core.model.ThemePreset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun parseHexColor(hex: String, fallback: Color = Color(0xFF0878E8)): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)

@Composable
fun GfxThemePreviewCanvas(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "gfx_${preset.id}")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "gfx_phase",
    )

    val bg = parseHexColor(preset.bgHex, Color(0xFF050912))
    val primary = parseHexColor(preset.primaryHex, Color(0xFF00E5FF))
    val secondary = parseHexColor(preset.gradientEndHex, Color(0xFF8B5CF6))

    Box(modifier = modifier.background(bg)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (preset.fxType) {
                "synth", "city", "circuit" -> {
                    val rows = 6
                    for (i in 0..rows) {
                        val y = ((i / rows.toFloat() + phase) % 1f) * h
                        drawLine(primary.copy(alpha = 0.35f), Offset(0f, y), Offset(w, y), strokeWidth = 2f)
                    }
                    val cols = 6
                    for (j in 0..cols) {
                        val x = j * (w / cols)
                        drawLine(secondary.copy(alpha = 0.28f), Offset(x, 0f), Offset(x, h), strokeWidth = 1.5f)
                    }
                }
                "aurora", "plasma", "twilight", "wisteria" -> {
                    val cx = w * (0.25f + 0.5f * sin(phase * 2f * PI.toFloat()))
                    val cy = h * 0.5f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primary.copy(alpha = 0.55f), secondary.copy(alpha = 0.25f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = w * 0.7f,
                        ),
                        center = Offset(cx, cy),
                        radius = w * 0.7f,
                    )
                }
                else -> {
                    for (i in 0 until 14) {
                        val x = ((i * 73) % 100) / 100f * w
                        val fallOffset = ((phase + i * 0.13f) % 1f) * h
                        val drift = cos((phase * 2f * PI + i).toDouble()).toFloat() * 12f
                        drawCircle(
                            color = (if (i % 2 == 0) primary else secondary).copy(alpha = 0.7f),
                            radius = if (preset.fxType == "lanterns") 6f else 3.5f,
                            center = Offset((x + drift).coerceIn(0f, w), fallOffset),
                        )
                    }
                }
            }
        }
    }
}
