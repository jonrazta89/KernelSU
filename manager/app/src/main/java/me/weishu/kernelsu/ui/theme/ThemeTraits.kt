package me.weishu.kernelsu.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class ThemeTraits(
    val monochrome: Boolean = false,
    val colorAccents: Boolean = true,
    val outlines: Boolean = false,
    val blur: Boolean = true,
    val oneUiStyle: Boolean = true,
)

val LocalThemeTraits = staticCompositionLocalOf { ThemeTraits() }

object ThemeTraitsDefaults {
    private val traits: ThemeTraits
        @Composable @ReadOnlyComposable get() = LocalThemeTraits.current

    @Composable
    fun accentColor(base: Color): Color =
        if (traits.monochrome || !traits.colorAccents) MaterialTheme.colorScheme.primary else base

    @Composable
    fun surfaceColor(base: Color, selected: Boolean = false): Color {
        val colors = MaterialTheme.colorScheme
        if (traits.monochrome) {
            return if (selected) colors.primaryContainer else colors.surfaceContainerHigh
        }
        if (traits.oneUiStyle && !selected) {
            return colors.surfaceContainerLowest
        }
        return base
    }

    @Composable
    fun contentColor(base: Color, neutral: Color): Color =
        if (traits.monochrome) neutral else base

    @Composable
    fun outline(color: Color, width: Dp): BorderStroke? =
        if (traits.outlines && !traits.oneUiStyle) BorderStroke(width, color) else null

    @Composable
    fun blur(): Boolean = traits.blur

    @Composable
    fun cardElevation(base: Dp): Dp = if (traits.monochrome) 0.dp else base

    @Composable
    fun dividerColor(): Color {
        val colors = MaterialTheme.colorScheme
        return if (traits.monochrome) {
            colors.outlineVariant.copy(alpha = 0.28f)
        } else {
            lerp(colors.outlineVariant, colors.surfaceTint, 0.18f).copy(alpha = 0.55f)
        }
    }
}
