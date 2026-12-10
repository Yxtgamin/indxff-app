package com.indxff.core.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Color tokens derived directly from update_user.html and update_admin.html CSS variables
 * paired with the INDxFF brand identity:
 * - Electric Blue: #168BFF
 * - Metallic Gold: #F5B51B
 * - Dark Navy:     #0B1220
 */
object IndxffColors {
    // Brand Signature Accents
    val ElectricBlue = Color(0xFF168BFF)
    val PrimaryBlue = Color(0xFF0878E8)
    val DarkBlue = Color(0xFF0757B8)
    val GradientStart = Color(0xFF0066D9)
    val GradientEnd = Color(0xFF19A8FF)
    val MetallicGold = Color(0xFFF5B51B)
    val GoldSoft = Color(0xFFFEF3C7)

    // Light Theme Surfaces & Text (HTML :root)
    val LightBg = Color(0xFFF8FAFF)
    val LightCard = Color(0xFFFFFFFF)
    val LightSoft = Color(0xFFF1F5FC)
    val LightText = Color(0xFF101522)
    val LightTextStrong = Color(0xFF05070B)
    val LightTextMuted = Color(0xFF6B7280)
    val LightBorder = Color(0xFFD9E3F2)

    // Dark Theme Surfaces & Text (HTML body.dark-theme)
    val DarkNavy = Color(0xFF0B1220)
    val DarkCard = Color(0xFF101A2C)
    val DarkSoft = Color(0xFF0F1A2E)
    val DarkInput = Color(0xFF16223A)
    val DarkText = Color(0xFFEAF1FF)
    val DarkTextStrong = Color(0xFFFFFFFF)
    val DarkTextMuted = Color(0xFF93A2BE)
    val DarkBorder = Color(0xFF22314C)

    // Semantic Status Colors (HTML)
    val SuccessGreen = Color(0xFF20B45A)
    val PurpleAccent = Color(0xFF6638E8)
    val YoutubeRed = Color(0xFFFF0000)
    val DangerRed = Color(0xFFE5484D)
    val CyanGlow = Color(0xFF22D3EE)

    val BlueGradient: Brush = Brush.linearGradient(
        colors = listOf(GradientStart, GradientEnd),
    )

    val GoldGradient: Brush = Brush.linearGradient(
        colors = listOf(Color(0xFFD99408), MetallicGold),
    )
}
