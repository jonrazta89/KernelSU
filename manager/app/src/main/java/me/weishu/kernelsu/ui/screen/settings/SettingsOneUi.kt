package me.weishu.kernelsu.ui.screen.settings

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Adb
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.FolderDelete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.BuildConfig
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ksuApp
import me.weishu.kernelsu.ui.component.dialog.rememberConfirmDialog
import me.weishu.kernelsu.ui.component.dialog.rememberLoadingDialog
import me.weishu.kernelsu.ui.component.oneui.OneUiCard
import me.weishu.kernelsu.ui.component.oneui.OneUiDivider
import me.weishu.kernelsu.ui.component.oneui.OneUiListItem
import me.weishu.kernelsu.ui.component.oneui.OneUiSwitchItem
import me.weishu.kernelsu.ui.component.oneui.OneUiTopBar
import me.weishu.kernelsu.ui.component.statustag.StatusTag
import me.weishu.kernelsu.ui.component.uninstalldialog.UninstallDialog
import me.weishu.kernelsu.ui.screen.home.getManagerVersion
import me.weishu.kernelsu.ui.util.checkNewVersion
import me.weishu.kernelsu.ui.util.module.LatestVersionInfo
import me.weishu.kernelsu.ui.util.getBugreportFile

@Composable
private fun featureSummary(status: String, defaultSummaryRes: Int): String = when (status) {
    "unsupported" -> stringResource(R.string.feature_status_unsupported_summary)
    "managed" -> stringResource(R.string.feature_status_managed_summary)
    "forced" -> stringResource(R.string.feature_status_forced_summary)
    else -> stringResource(defaultSummaryRes)
}

@Composable
fun SettingPagerOneUi(
    uiState: SettingsUiState,
    actions: SettingsScreenActions,
    bottomInnerPadding: Dp,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val loadingDialog = rememberLoadingDialog()
    var showUninstallDialog by remember { mutableStateOf(false) }
    var showSuCompatDialog by remember { mutableStateOf(false) }

    val suCompatModes = listOf(
        stringResource(R.string.settings_mode_enable_by_default),
        stringResource(R.string.settings_mode_disable_until_reboot),
        stringResource(R.string.settings_mode_disable_always),
    )

    UninstallDialog(
        show = showUninstallDialog,
        onDismissRequest = { showUninstallDialog = false },
    )

    if (showSuCompatDialog) {
        AlertDialog(
            onDismissRequest = { showSuCompatDialog = false },
            title = { Text(stringResource(R.string.settings_sucompat)) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    suCompatModes.forEachIndexed { index, label ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    actions.onSetSuCompatMode(index)
                                    showSuCompatDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = uiState.suCompatMode == index,
                                onClick = {
                                    actions.onSetSuCompatMode(index)
                                    showSuCompatDialog = false
                                },
                            )
                            Text(text = label, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSuCompatDialog = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }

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
                val uriHandler = LocalUriHandler.current
                val currentVersionCode = remember { getManagerVersion(ksuApp).versionCode }
                var latestInfo by remember { mutableStateOf(LatestVersionInfo()) }
                var isChecking by remember { mutableStateOf(false) }
                var checkedOnce by remember { mutableStateOf(false) }
                var checkFailed by remember { mutableStateOf(false) }
                val hasUpdate = latestInfo.versionCode > currentVersionCode
                val updateDialog = rememberConfirmDialog(
                    onConfirm = {
                        val targetUrl = latestInfo.downloadUrl.ifEmpty {
                            latestInfo.releaseUrl.ifEmpty { "https://github.com/jonrazta89/OneSU/releases" }
                        }
                        uriHandler.openUri(targetUrl)
                    },
                )
                val buildMeta = buildString {
                    if (latestInfo.versionName.isNotEmpty()) append("v${latestInfo.versionName}")
                    if (latestInfo.versionCode > 0) {
                        if (isNotEmpty()) append(" ")
                        append("(${latestInfo.versionCode}")
                        if (latestInfo.commitSha.isNotEmpty()) append(" · ${latestInfo.commitSha.take(8)}")
                        append(")")
                    }
                    if (latestInfo.assetSize > 0L) {
                        val mb = latestInfo.assetSize / (1024f * 1024f)
                        append(String.format(java.util.Locale.ROOT, " · %.1f MB", mb))
                    }
                    if (latestInfo.publishedAt.isNotEmpty()) {
                        append(" · ${latestInfo.publishedAt}")
                    }
                }

                OneUiCard {
                    OneUiSwitchItem(
                        title = stringResource(R.string.settings_check_update),
                        summary = stringResource(R.string.settings_check_update_summary),
                        icon = Icons.Filled.SystemUpdate,
                        checked = uiState.checkUpdate,
                        onCheckedChange = actions.onSetCheckUpdate,
                    )
                    OneUiDivider()
                    OneUiListItem(
                        title = when {
                            isChecking -> "Checking for OneSU updates…"
                            hasUpdate -> "Update available"
                            checkFailed -> "Update check failed"
                            checkedOnce -> "OneSU is up to date"
                            else -> "Check for OneSU updates"
                        },
                        summary = when {
                            isChecking -> "Fetching latest release from jonrazta89/OneSU"
                            hasUpdate -> buildMeta.ifEmpty { "Version ${latestInfo.versionCode} available" }
                            checkFailed -> "Tap to retry · Current: $currentVersionCode"
                            checkedOnce && buildMeta.isNotEmpty() -> "Latest: $buildMeta · Tap to re-check"
                            else -> "OneSU Releases · Current: $currentVersionCode"
                        },
                        icon = if (checkedOnce && !hasUpdate && !checkFailed) Icons.Filled.CheckCircle else Icons.Filled.SystemUpdate,
                        iconTint = when {
                            hasUpdate -> MaterialTheme.colorScheme.tertiary
                            checkedOnce && !checkFailed -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.primary
                        },
                        showChevron = !isChecking && !hasUpdate,
                        trailing = when {
                            isChecking -> {
                                { CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp) }
                            }
                            hasUpdate -> {
                                {
                                    StatusTag(
                                        label = if (latestInfo.versionName.isNotEmpty()) "v${latestInfo.versionName}" else "NEW",
                                        contentColor = MaterialTheme.colorScheme.onTertiary,
                                        backgroundColor = MaterialTheme.colorScheme.tertiary,
                                    )
                                }
                            }
                            else -> null
                        },
                        onClick = {
                            if (isChecking) return@OneUiListItem
                            if (hasUpdate) {
                                val dialogTitle = latestInfo.releaseName.ifEmpty { "OneSU Update (${latestInfo.versionCode})" }
                                val headerLines = buildString {
                                    if (latestInfo.assetName.isNotEmpty()) append("**APK:** `${latestInfo.assetName}`\n\n")
                                    if (buildMeta.isNotEmpty()) append("**Build:** $buildMeta\n\n")
                                    if (latestInfo.changelog.isNotBlank()) append(latestInfo.changelog)
                                }
                                updateDialog.showConfirm(
                                    title = dialogTitle,
                                    content = headerLines.ifBlank { "Download ${latestInfo.assetName.ifEmpty { "latest APK" }}?" },
                                    markdown = true,
                                    confirm = "Download",
                                )
                            } else {
                                scope.launch {
                                    isChecking = true
                                    checkFailed = false
                                    val info = withContext(Dispatchers.IO) { checkNewVersion() }
                                    latestInfo = info
                                    isChecking = false
                                    checkedOnce = true
                                    checkFailed = info.versionCode == 0
                                }
                            }
                        },
                    )
                    OneUiDivider()
                    OneUiSwitchItem(
                        title = stringResource(R.string.settings_module_check_update),
                        summary = stringResource(R.string.settings_check_update_summary),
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
                    val suCompatSupported = uiState.suCompatStatus == "supported"
                    OneUiListItem(
                        title = stringResource(R.string.settings_sucompat),
                        summary = if (suCompatSupported) {
                            suCompatModes.getOrElse(uiState.suCompatMode) { suCompatModes[0] }
                        } else {
                            featureSummary(uiState.suCompatStatus, R.string.settings_sucompat_summary)
                        },
                        icon = Icons.Filled.Shield,
                        enabled = suCompatSupported,
                        showChevron = true,
                        onClick = { showSuCompatDialog = true },
                    )
                    OneUiDivider()
                    OneUiSwitchItem(
                        title = stringResource(R.string.settings_kernel_umount),
                        summary = featureSummary(uiState.kernelUmountStatus, R.string.settings_kernel_umount_summary),
                        icon = Icons.Filled.FolderDelete,
                        checked = uiState.isKernelUmountEnabled,
                        enabled = uiState.kernelUmountStatus == "supported",
                        onCheckedChange = actions.onSetKernelUmountEnabled,
                    )
                    OneUiDivider()
                    OneUiSwitchItem(
                        title = stringResource(R.string.settings_selinux_hide),
                        summary = featureSummary(uiState.selinuxHideStatus, R.string.settings_selinux_hide_summary),
                        icon = Icons.Filled.EnhancedEncryption,
                        checked = uiState.isSelinuxHideEnabled,
                        enabled = uiState.selinuxHideStatus == "supported",
                        onCheckedChange = actions.onSetSelinuxHideEnabled,
                    )
                    OneUiDivider()
                    OneUiSwitchItem(
                        title = stringResource(R.string.settings_sulog),
                        summary = featureSummary(uiState.sulogStatus, R.string.settings_sulog_summary),
                        icon = Icons.Filled.History,
                        checked = uiState.isSulogEnabled,
                        enabled = uiState.sulogStatus == "supported",
                        onCheckedChange = actions.onSetSulogEnabled,
                    )
                    OneUiDivider()
                    OneUiSwitchItem(
                        title = stringResource(R.string.settings_adb_root),
                        summary = featureSummary(uiState.adbRootStatus, R.string.settings_adb_root_summary),
                        icon = Icons.Filled.Adb,
                        checked = uiState.isAdbRootEnabled,
                        enabled = uiState.adbRootStatus == "supported",
                        onCheckedChange = actions.onSetAdbRootEnabled,
                    )
                    OneUiDivider()
                    OneUiSwitchItem(
                        title = stringResource(R.string.settings_shell_su_adb_only),
                        summary = featureSummary(uiState.shellSuAdbOnlyStatus, R.string.settings_shell_su_adb_only_summary),
                        icon = Icons.Filled.Terminal,
                        checked = uiState.isShellSuAdbOnlyEnabled,
                        enabled = uiState.shellSuAdbOnlyStatus == "supported",
                        onCheckedChange = actions.onSetShellSuAdbOnlyEnabled,
                    )
                }
            }

            item {
                OneUiCard {
                    OneUiSwitchItem(
                        title = stringResource(R.string.settings_soft_reboot),
                        summary = stringResource(R.string.settings_soft_reboot_summary),
                        icon = Icons.Filled.RestartAlt,
                        enabled = !uiState.isLateLoadMode,
                        checked = uiState.isLateLoadMode || uiState.useSoftReboot,
                        onCheckedChange = actions.onSetUseSoftReboot,
                    )
                    OneUiDivider()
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
                    OneUiDivider()
                    OneUiSwitchItem(
                        title = stringResource(R.string.settings_auto_jailbreak),
                        summary = stringResource(R.string.settings_auto_jailbreak_summary),
                        icon = Icons.Filled.Security,
                        enabled = uiState.isLateLoadMode,
                        checked = uiState.autoJailbreak,
                        onCheckedChange = actions.onSetAutoJailbreak,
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
                            enabled = !uiState.isLateLoadMode,
                            showChevron = true,
                            onClick = { showUninstallDialog = true },
                        )
                        OneUiDivider()
                    }
                    OneUiListItem(
                        title = stringResource(R.string.send_log),
                        icon = Icons.Filled.Share,
                        showChevron = true,
                        onClick = {
                            scope.launch {
                                val bugreport = loadingDialog.withLoading {
                                    withContext(Dispatchers.IO) { getBugreportFile(context) }
                                }
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${BuildConfig.APPLICATION_ID}.fileprovider",
                                    bugreport,
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    setDataAndType(uri, "application/gzip")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.send_log)))
                                }.onFailure {
                                    Toast.makeText(context, it.message ?: "Failed to share log", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                    )
                    OneUiDivider()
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
