package me.weishu.kernelsu.ui.screen.colorpalette

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.oneui.OneUiCard
import me.weishu.kernelsu.ui.component.oneui.OneUiDivider
import me.weishu.kernelsu.ui.component.oneui.OneUiListItem
import me.weishu.kernelsu.ui.component.oneui.OneUiSectionHeader
import me.weishu.kernelsu.ui.component.oneui.OneUiSwitchItem
import me.weishu.kernelsu.ui.component.oneui.OneUiTopBar
import me.weishu.kernelsu.ui.theme.ColorMode

@Composable
fun ColorPaletteScreenOneUi(
    state: ColorPaletteUiState,
    actions: ColorPaletteScreenActions,
) {
    val modes = listOf(
        ColorMode.SYSTEM to "System",
        ColorMode.LIGHT to "Light",
        ColorMode.DARK to "Dark",
        ColorMode.DARK_AMOLED to "AMOLED Black",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OneUiTopBar(title = stringResource(R.string.settings_theme), onBack = actions.onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OneUiSectionHeader(title = "OneUI Theme Mode")
                OneUiCard {
                    modes.forEachIndexed { index, (mode, label) ->
                        if (index > 0) OneUiDivider()
                        OneUiListItem(
                            title = label,
                            onClick = { actions.onSetColorMode(mode) },
                            trailing = {
                                RadioButton(
                                    selected = state.currentColorMode == mode,
                                    onClick = { actions.onSetColorMode(mode) },
                                )
                            },
                        )
                    }
                }
            }
            item {
                OneUiCard {
                    OneUiSwitchItem(
                        title = "Navigation Badges",
                        checked = state.uiState.enableNavigationBadge,
                        onCheckedChange = actions.onSetEnableNavigationBadge,
                    )
                    OneUiDivider()
                    OneUiSwitchItem(
                        title = "Swipe to Dismiss",
                        checked = state.uiState.enableSwipeDismiss,
                        onCheckedChange = actions.onSetEnableSwipeDismiss,
                    )
                }
            }
        }
    }
}
