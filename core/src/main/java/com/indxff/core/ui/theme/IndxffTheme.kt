package com.indxff.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val IndxffLightColorScheme = lightColorScheme(
    primary = IndxffColors.PrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = IndxffColors.LightSoft,
    onPrimaryContainer = IndxffColors.DarkBlue,
    secondary = IndxffColors.PurpleAccent,
    onSecondary = Color.White,
    tertiary = IndxffColors.MetallicGold,
    onTertiary = IndxffColors.DarkNavy,
    background = IndxffColors.LightBg,
    onBackground = IndxffColors.LightText,
    surface = IndxffColors.LightCard,
    onSurface = IndxffColors.LightText,
    surfaceVariant = IndxffColors.LightSoft,
    onSurfaceVariant = IndxffColors.LightTextMuted,
    outline = IndxffColors.LightBorder,
    error = IndxffColors.DangerRed,
    onError = Color.White,
)

private val IndxffDarkColorScheme = darkColorScheme(
    primary = IndxffColors.ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = IndxffColors.DarkInput,
    onPrimaryContainer = IndxffColors.DarkText,
    secondary = IndxffColors.PurpleAccent,
    onSecondary = Color.White,
    tertiary = IndxffColors.MetallicGold,
    onTertiary = IndxffColors.DarkNavy,
    background = IndxffColors.DarkNavy,
    onBackground = IndxffColors.DarkText,
    surface = IndxffColors.DarkCard,
    onSurface = IndxffColors.DarkText,
    surfaceVariant = IndxffColors.DarkSoft,
    onSurfaceVariant = IndxffColors.DarkTextMuted,
    outline = IndxffColors.DarkBorder,
    error = IndxffColors.DangerRed,
    onError = Color.White,
)

private val IndxffTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
    ),
)

private val IndxffShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
)

@Composable
fun IndxffTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) IndxffDarkColorScheme else IndxffLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = IndxffTypography,
        shapes = IndxffShapes,
        content = content,
    )
}
