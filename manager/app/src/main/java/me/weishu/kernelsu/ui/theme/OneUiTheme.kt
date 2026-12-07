package me.weishu.kernelsu.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val OneUiLightColorScheme = lightColorScheme(
    primary = Color(0xFF387AFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7FF),
    onPrimaryContainer = Color(0xFF0A2A66),
    secondary = Color(0xFF11A85F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6F5E5),
    onSecondaryContainer = Color(0xFF063A1F),
    tertiary = Color(0xFF00729B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD0ECFA),
    onTertiaryContainer = Color(0xFF003549),
    error = Color(0xFFD93E36),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF3F3F5),
    onBackground = Color(0xFF010102),
    surface = Color(0xFFF3F3F5),
    onSurface = Color(0xFF010102),
    surfaceVariant = Color(0xFFE9E9EC),
    onSurfaceVariant = Color(0xFF636368),
    outline = Color(0xFFB7B7BB),
    outlineVariant = Color(0xFFCCCCCE),
    surfaceContainerLowest = Color(0xFFFCFCFF),
    surfaceContainerLow = Color(0xFFF3F3F5),
    surfaceContainer = Color(0xFFE9E9EC),
    surfaceContainerHigh = Color(0xFFE4E4E7),
    surfaceContainerHighest = Color(0xFFCCCCCE),
)

val OneUiDarkColorScheme = darkColorScheme(
    primary = Color(0xFF387AFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2E65D4),
    onPrimaryContainer = Color(0xFFE3ECFF),
    secondary = Color(0xFF11A85F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF0E4528),
    onSecondaryContainer = Color(0xFFA7F3C9),
    tertiary = Color(0xFF6CCDF2),
    onTertiary = Color(0xFF003549),
    tertiaryContainer = Color(0xFF0A4D68),
    onTertiaryContainer = Color(0xFFD0ECFA),
    error = Color(0xFFD93E36),
    onError = Color.White,
    errorContainer = Color(0xFF691815),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF1A1A1C),
    onBackground = Color(0xFFF3F3F5),
    surface = Color(0xFF1A1A1C),
    onSurface = Color(0xFFF3F3F5),
    surfaceVariant = Color(0xFF3A3A3D),
    onSurfaceVariant = Color(0xFFA3A3A7),
    outline = Color(0xFF7A7A7E),
    outlineVariant = Color(0xFF4A4A4D),
    surfaceContainerLowest = Color(0xFF141416),
    surfaceContainerLow = Color(0xFF1F1F22),
    surfaceContainer = Color(0xFF2A2A2D),
    surfaceContainerHigh = Color(0xFF353538),
    surfaceContainerHighest = Color(0xFF404043),
    surfaceDim = Color(0xFF121214),
    surfaceBright = Color(0xFF3A3A3D),
)

@Composable
fun OneUiKernelSUTheme(
    appSettings: AppSettings = ThemeController.getAppSettings(),
    traits: ThemeTraits = ThemeTraits(oneUiStyle = true),
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = appSettings.colorMode.isDark || (appSettings.colorMode.isSystem && systemDark)
    val pureBlack = appSettings.colorMode.isAmoled

    val baseScheme: ColorScheme = if (darkTheme) OneUiDarkColorScheme else OneUiLightColorScheme
    val colorScheme = if (darkTheme && pureBlack) {
        baseScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceDim = Color.Black,
        )
    } else {
        baseScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            var ctx: android.content.Context? = view.context
            while (ctx is android.content.ContextWrapper) {
                if (ctx is Activity) break
                ctx = ctx.baseContext
            }
            val activity = ctx as? Activity
            if (activity != null) {
                try {
                    val insetsController = WindowCompat.getInsetsController(activity.window, view)
                    insetsController.isAppearanceLightStatusBars = !darkTheme
                    insetsController.isAppearanceLightNavigationBars = !darkTheme
                } catch (_: Throwable) {}
            }
        }
    }

    CompositionLocalProvider(LocalThemeTraits provides traits) {
        MaterialTheme(
            colorScheme = colorScheme,
        ) {
            CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground) {
                content()
            }
        }
    }
}
