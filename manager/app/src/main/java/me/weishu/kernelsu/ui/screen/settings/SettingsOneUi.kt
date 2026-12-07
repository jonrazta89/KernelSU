package me.weishu.kernelsu.ui.screen.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.oneui.OneUiCard
import me.weishu.kernelsu.ui.component.oneui.OneUiDivider
import me.weishu.kernelsu.ui.component.oneui.OneUiListItem
import me.weishu.kernelsu.ui.component.oneui.OneUiSwitchItem
import me.weishu.kernelsu.ui.component.oneui.OneUiTopBar
import me.weishu.kernelsu.ui.component.uninstalldialog.UninstallDialog

@Composable
fun SettingPagerOneUi(
    uiState: SettingsUiState,
    actions: SettingsScreenActions,
    bottomInnerPadding: Dp,
) {
    var showUninstallDialog by remember { mutableStateOf(false) }
    UninstallDialog(
        show = showUninstallDialog,
        onDismissRequest = { showUninstallDialog = false },
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OneUiTopBar(title = stringResource(R.string.settings))
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomInnerPadding + 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OneUiCard {
                    OneUiSwitchItem(
                        title = stringResource(R.string.settings_check_update),
                        summary = stringResource(R.string.settings_check_update_summary),
                        icon = Icons.Filled.SystemUpdate,
                        checked = uiState.checkUpdate,
                        onCheckedChange = actions.onSetCheckUpdate,
                    )
                    OneUiDivider()
                    OneUiSwitchItem(
                        title = stringResource(R.string.settings_check_module_update),
                        summary = stringResource(R.string.settings_check_module_update_summary),
                        icon = Icons.Filled.SystemUpdate,
                        checked = uiState.checkModuleUpdate,
                        onCheckedChange = actions.onSetCheckModuleUpdate,
                    )
                }
            }

            item {
                OneUiCard {
                    OneUiListItem(
                        title = stringResource(R.string.settings_theme),
                        summary = stringResource(R.string.settings_theme_summary),
                        icon = Icons.Filled.Palette,
                        showChevron = true,
                        onClick = actions.onOpenTheme,
                    )
                    OneUiDivider()
                    OneUiListItem(
                        title = stringResource(R.string.settings_profile_template),
                        summary = stringResource(R.string.settings_profile_template_summary),
                        icon = Icons.Filled.Tune,
                        showChevron = true,
                        onClick = actions.onOpenProfileTemplate,
                    )
                }
            }

            item {
                OneUiCard {
                    OneUiSwitchItem(
                        title = stringResource(R.string.settings_umount_modules_default),
                        summary = stringResource(R.string.settings_umount_modules_default_summary),
                        icon = Icons.Filled.Security,
                        checked = uiState.isDefaultUmountModules,
                        onCheckedChange = actions.onSetDefaultUmountModules,
                    )
                    OneUiDivider()
                    OneUiSwitchItem(
                        title = stringResource(R.string.enable_web_debugging),
                        summary = stringResource(R.string.enable_web_debugging_summary),
                        icon = Icons.Filled.BugReport,
                        checked = uiState.enableWebDebugging,
                        onCheckedChange = actions.onSetEnableWebDebugging,
                    )
                }
            }

            item {
                OneUiCard {
                    if (uiState.isLkmMode) {
                        OneUiListItem(
                            title = stringResource(R.string.settings_uninstall),
                            icon = Icons.Filled.DeleteForever,
                            iconTint = MaterialTheme.colorScheme.error,
                            showChevron = true,
                            onClick = { showUninstallDialog = true },
                        )
                        OneUiDivider()
                    }
                    OneUiListItem(
                        title = stringResource(R.string.about),
                        icon = Icons.Filled.Info,
                        showChevron = true,
                        onClick = actions.onOpenAbout,
                    )
                }
            }
        }
    }
}
