package com.splitsheet.app.ui.theme

import android.app.Activity
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.splitsheet.app.engine.MemberAvatarStyle
import com.splitsheet.app.engine.ThemeMode

val LocalSplitColors = staticCompositionLocalOf { LightSplitColors }
val LocalMemberAvatarStyle = staticCompositionLocalOf { MemberAvatarStyle.MONOGRAM }
val LocalReducedMotion = staticCompositionLocalOf { false }

private val LightM3Scheme = lightColorScheme(
    primary = LightSplitColors.accentBlue,
    onPrimary = LightSplitColors.onAccent,
    primaryContainer = LightSplitColors.accentSoft,
    onPrimaryContainer = LightSplitColors.accentBlue,
    background = LightSplitColors.bgPrimary,
    onBackground = LightSplitColors.labelPrimary,
    surface = LightSplitColors.bgElevated,
    onSurface = LightSplitColors.labelPrimary,
    surfaceVariant = LightSplitColors.bgSecondary,
    onSurfaceVariant = LightSplitColors.labelSecondary,
    outline = LightSplitColors.separatorOpaque,
    outlineVariant = LightSplitColors.separatorOpaque,
    error = LightSplitColors.semanticRed,
    onError = LightSplitColors.onAccent
)

private val DarkM3Scheme = darkColorScheme(
    primary = DarkSplitColors.accentBlue,
    onPrimary = DarkSplitColors.onAccent,
    primaryContainer = DarkSplitColors.accentSoft,
    onPrimaryContainer = DarkSplitColors.accentBlue,
    background = DarkSplitColors.bgPrimary,
    onBackground = DarkSplitColors.labelPrimary,
    surface = DarkSplitColors.bgElevated,
    onSurface = DarkSplitColors.labelPrimary,
    surfaceVariant = DarkSplitColors.bgSecondary,
    onSurfaceVariant = DarkSplitColors.labelSecondary,
    outline = DarkSplitColors.separatorOpaque,
    outlineVariant = DarkSplitColors.separatorOpaque,
    error = DarkSplitColors.semanticRed,
    onError = DarkSplitColors.onAccent
)

@Composable
fun SplitSheetTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    memberStyle: MemberAvatarStyle = MemberAvatarStyle.MONOGRAM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val splitColors = if (isDark) DarkSplitColors else LightSplitColors
    val m3Scheme = if (isDark) DarkM3Scheme else LightM3Scheme

    val context = LocalContext.current
    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(
        LocalSplitColors provides splitColors,
        LocalMemberAvatarStyle provides memberStyle,
        LocalReducedMotion provides reducedMotion
    ) {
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

    val memberStyle: MemberAvatarStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalMemberAvatarStyle.current

    val reducedMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalReducedMotion.current
}
