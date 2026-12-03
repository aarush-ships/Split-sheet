package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.engine.ThemeMode

val LocalSplitColors = staticCompositionLocalOf { LightSplitColors }

private val LightM3Scheme = lightColorScheme(
    primary = Color(0xFF007AFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8F2FF),
    onPrimaryContainer = Color(0xFF004999),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF1D1D1F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1D1D1F),
    surfaceVariant = Color(0xFFF7F7F8),
    onSurfaceVariant = Color(0xFF6E6E73),
    outline = Color(0x1F000000),
    outlineVariant = Color(0x12000000),
    error = Color(0xFFC62828),
    onError = Color.White
)

private val DarkM3Scheme = darkColorScheme(
    primary = Color(0xFF0A84FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF142A45),
    onPrimaryContainer = Color(0xFF8CC4FF),
    background = Color(0xFF141416),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF141416),
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF1C1C1F),
    onSurfaceVariant = Color(0xFF98989D),
    outline = Color(0x26FFFFFF),
    outlineVariant = Color(0x14FFFFFF),
    error = Color(0xFFFF6961),
    onError = Color(0xFF2B0B0B)
)

@Composable
fun SplitSheetTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val splitColors = if (isDark) DarkSplitColors else LightSplitColors
    val m3Scheme = if (isDark) DarkM3Scheme else LightM3Scheme

    CompositionLocalProvider(LocalSplitColors provides splitColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = SplitSheetTypography,
            content = content
        )
    }
}

object SplitTheme {
    val colors: SplitSheetColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSplitColors.current
}
