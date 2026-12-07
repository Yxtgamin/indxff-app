package com.indxff.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The blue gradient used by buttons and the centre button (--blue-gradient in the HTML). */
val IndGradient = Brush.linearGradient(listOf(Color(0xFF0066D9), Color(0xFF19A8FF)))

/** Colours copied from the HTML app's CSS variables. */
object IndColors {
    val BgWhite = Color(0xFFF8FAFF)
    val BgLight = Color(0xFFFFFFFF)
    val BgSoft = Color(0xFFF1F5FC)
    val PrimaryBlue = Color(0xFF0878E8)
    val BrightBlue = Color(0xFF168BFF)
    val DarkBlue = Color(0xFF0757B8)
    val TextDark = Color(0xFF101522)
    val TextGray = Color(0xFF6B7280)
    val BorderLight = Color(0xFFD9E3F2)
    val Success = Color(0xFF20B45A)
    val Purple = Color(0xFF6638E8)
    val Gold = Color(0xFFF5B51B)
    val Danger = Color(0xFFE5484D)
    val DarkBg = Color(0xFF0B1220)
    val DarkCard = Color(0xFF101A2C)
    val DarkText = Color(0xFFEAF1FF)
    val DarkTextLight = Color(0xFF93A2BE)
    val DarkBorder = Color(0xFF22314C)
    val DarkInput = Color(0xFF16223A)
    val DarkSoft = Color(0xFF0F1A2E)
    val Glow = Color(0xFF22D3EE)
}

private val LightScheme = lightColorScheme(
    primary = IndColors.PrimaryBlue, onPrimary = Color.White,
    secondary = IndColors.Purple, tertiary = IndColors.Gold,
    background = IndColors.BgWhite, onBackground = IndColors.TextDark,
    surface = IndColors.BgLight, onSurface = IndColors.TextDark,
    surfaceVariant = IndColors.BgSoft, onSurfaceVariant = IndColors.TextGray,
    outline = IndColors.BorderLight, error = IndColors.Danger,
)

private val DarkScheme = darkColorScheme(
    primary = IndColors.BrightBlue, onPrimary = Color.White,
    secondary = IndColors.Purple, tertiary = IndColors.Gold,
    background = IndColors.DarkBg, onBackground = IndColors.DarkText,
    surface = IndColors.DarkCard, onSurface = IndColors.DarkText,
    surfaceVariant = IndColors.DarkSoft, onSurfaceVariant = IndColors.DarkTextLight,
    outline = IndColors.DarkBorder, error = IndColors.Danger,
)

private val IndTypography = Typography(
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
)

private val IndShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
)

/** darkTheme null = follow system; the in-app light/dark toggle (Phase 2) passes true/false. */
@Composable
fun IndTheme(darkTheme: Boolean? = null, content: @Composable () -> Unit) {
    val dark = darkTheme ?: isSystemInDarkTheme()
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        typography = IndTypography,
        shapes = IndShapes,
        content = content,
    )
}
