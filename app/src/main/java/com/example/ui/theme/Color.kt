package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.data.prefs.AppThemeId

fun buildThemeColorScheme(
    themeId: AppThemeId,
    isDark: Boolean,
    customAccent: Long,
    customBg: Long,
): ColorScheme {
    if (!isDark) {
        val accent = when (themeId) {
            AppThemeId.LIGHT_MINIMAL -> Color(0xFF006D77)
            AppThemeId.CUSTOM -> Color(customAccent)
            else -> Color(themeId.accentHex).let { if (it.luminance() > 0.65f) Color(0xFF0284C7) else it }
        }
        return lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accent.copy(alpha = 0.14f),
            onPrimaryContainer = Color(0xFF0F172A),
            secondary = Color(0xFFE05A47),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFFFEDE9),
            onSecondaryContainer = Color(0xFF410E0B),
            tertiary = Color(0xFF6366F1),
            background = Color(0xFFF6F7FB),
            onBackground = Color(0xFF0F172A),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFEAEEF5),
            onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE2E8F0),
        )
    }

    val accent = if (themeId == AppThemeId.CUSTOM) Color(customAccent) else Color(themeId.accentHex)
    val bg = when (themeId) {
        AppThemeId.LIGHT_MINIMAL -> Color(0xFF0F131D)
        AppThemeId.CUSTOM -> Color(customBg)
        else -> Color(themeId.bgHex)
    }
    val surface = when (themeId) {
        AppThemeId.LIGHT_MINIMAL -> Color(0xFF171D2B)
        AppThemeId.CUSTOM -> Color(customBg).let {
            Color(
                red = (it.red + 0.05f).coerceAtMost(1f),
                green = (it.green + 0.05f).coerceAtMost(1f),
                blue = (it.blue + 0.07f).coerceAtMost(1f),
                alpha = 1f,
            )
        }
        else -> Color(themeId.surfaceHex)
    }
    val surfaceVariant = Color(
        red = (surface.red + 0.055f).coerceAtMost(1f),
        green = (surface.green + 0.055f).coerceAtMost(1f),
        blue = (surface.blue + 0.07f).coerceAtMost(1f),
        alpha = 1f,
    )
    val onAccent = if (accent.luminance() > 0.55f) Color(0xFF061018) else Color.White

    return darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accent.copy(alpha = 0.20f),
        onPrimaryContainer = accent,
        secondary = Color(0xFFFF6B6B),
        onSecondary = Color(0xFF1A0708),
        secondaryContainer = Color(0xFF3E1922),
        onSecondaryContainer = Color(0xFFFFB4B4),
        tertiary = Color(0xFF818CF8),
        background = bg,
        onBackground = Color(0xFFF1F5F9),
        surface = surface,
        onSurface = Color(0xFFF8FAFC),
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = Color(0xFF94A3B8),
        outline = Color(0xFF334155),
        outlineVariant = Color(0xFF1E293B),
    )
}
