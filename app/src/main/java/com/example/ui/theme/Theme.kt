package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserSettings

val LocalUserSettings = staticCompositionLocalOf { UserSettings() }

@Composable
fun PulseWaveTheme(
    settings: UserSettings = UserSettings(),
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = buildThemeColorScheme(
        themeId = settings.themeId,
        isDark = useDark,
        customAccent = settings.customAccentColor,
        customBg = settings.customBackgroundColor,
    )

    val radius = settings.cornerRadiusDp.coerceIn(4, 28)
    val shapes = Shapes(
        extraSmall = RoundedCornerShape((radius * 0.4f).dp),
        small = RoundedCornerShape((radius * 0.65f).dp),
        medium = RoundedCornerShape(radius.dp),
        large = RoundedCornerShape((radius + 6).dp),
        extraLarge = RoundedCornerShape((radius + 12).dp),
    )

    CompositionLocalProvider(LocalUserSettings provides settings) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = pulseWaveTypography(settings.fontScale),
            shapes = shapes,
            content = content,
        )
    }
}
