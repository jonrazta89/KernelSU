package me.weishu.kernelsu.ui.screen.appprofile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.oneui.OneUiCard
import me.weishu.kernelsu.ui.component.oneui.OneUiDivider
import me.weishu.kernelsu.ui.component.oneui.OneUiListItem
import me.weishu.kernelsu.ui.component.oneui.OneUiSwitchItem
import me.weishu.kernelsu.ui.component.oneui.OneUiTopBar
import me.weishu.kernelsu.ui.component.profile.AppProfileConfig
import me.weishu.kernelsu.ui.component.profile.RootProfileConfig

@Composable
fun AppProfileScreenOneUi(
    state: AppProfileUiState,
    actions: AppProfileActions,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OneUiTopBar(title = state.appGroup.primary.label, onBack = actions.onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OneUiCard {
                    OneUiListItem(
                        title = state.appGroup.primary.label,
                        summary = "${state.packageName} · UID ${state.uid}",
                    )
                    OneUiDivider()
                    OneUiSwitchItem(
                        title = stringResource(R.string.superuser),
                        checked = state.profile.allowSu,
                        enabled = !state.appGroup.primary.special,
                        onCheckedChange = { actions.onProfileChange(state.profile.copy(allowSu = it)) },
                    )
                }
            }
            if (state.profile.allowSu) {
                item {
                    RootProfileConfig(
                        fixedName = true,
                        profile = state.profile,
                        onProfileChange = actions.onProfileChange,
                    )
                }
            } else {
                item {
                    AppProfileConfig(
                        fixedName = true,
                        enabled = true,
                        profile = state.profile,
                        onProfileChange = actions.onProfileChange,
                    )
                }
            }
        }
    }
}
