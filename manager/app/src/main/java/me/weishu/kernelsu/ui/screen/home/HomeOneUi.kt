package me.weishu.kernelsu.ui.screen.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.WarningLevel
import me.weishu.kernelsu.ui.component.dialog.rememberConfirmDialog
import me.weishu.kernelsu.ui.component.oneui.OneUiCard
import me.weishu.kernelsu.ui.component.oneui.OneUiDivider
import me.weishu.kernelsu.ui.component.oneui.OneUiListItem
import me.weishu.kernelsu.ui.component.oneui.OneUiTopBar
import me.weishu.kernelsu.ui.component.oneui.OneSuUpdateActionButtons
import me.weishu.kernelsu.ui.component.rebootlistpopup.RebootListPopup
import me.weishu.kernelsu.ui.component.statustag.StatusTag

@Composable
fun HomePagerOneUi(
    state: HomeUiState,
    actions: HomeActions,
    bottomInnerPadding: Dp,
) {
    val extraNavBottom = if (!Natives.isFullFeatured()) {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    } else {
        0.dp
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OneUiTopBar(
            title = stringResource(R.string.app_name),
            actions = {
                if (!state.isLateLoadMode) {
                    IconButton(onClick = actions.onInstallClick) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = stringResource(R.string.install),
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                if (state.ksuVersion != null || state.isRootAvailable) {
                    RebootListPopup()
                }
            },
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = bottomInnerPadding + extraNavBottom + 88.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.showManagerPrBuildWarning) {
                item {
                    WarningCard(
                        message = stringResource(id = R.string.home_pr_build_warning),
                        level = WarningLevel.Notice,
                    )
                }
            } else if (state.showKernelPrBuildWarning) {
                item {
                    WarningCard(
                        message = stringResource(id = R.string.home_pr_kernel_warning),
                        level = WarningLevel.Notice,
                    )
                }
            }

            if (state.showGkiWarning) {
                item {
                    WarningCard(
                        message = stringResource(id = R.string.home_gki_warning),
                        level = WarningLevel.Notice,
                    )
                }
            }

            if (state.requiresNewKernel) {
                item {
                    WarningCard(
                        message = stringResource(
                            id = if (state.canInstallKernelUpdate) {
                                R.string.require_kernel_version
                            } else {
                                R.string.require_kernel_version_gki
                            },
                        ),
                        onClick = if (state.canInstallKernelUpdate) actions.onInstallClick else null,
                    )
                }
            }

            if (state.requiresNewManager) {
                item {
                    WarningCard(
                        message = stringResource(id = R.string.require_manager_version),
                    )
                }
            }

            if (state.showLkmUpdate) {
                item {
                    WarningCard(
                        message = stringResource(R.string.home_lkm_update_available),
                        level = WarningLevel.Notice,
                        onClick = actions.onInstallClick,
                    )
                }
            }

            if (state.showRootWarning) {
                item {
                    WarningCard(
                        message = stringResource(id = R.string.grant_root_failed),
                    )
                }
            }

            item {
                CheckUpdateCard(state = state, actions = actions)
            }

            item {
                StatusCard(state = state, actions = actions)
            }

            item {
                InfoCard(systemInfo = state.systemInfo)
            }

            item {
                SupportLinksCard(onOpenUrl = actions.onOpenUrl)
            }
        }
    }
}

@Composable
private fun UpdateCard(
    state: HomeUiState,
    actions: HomeActions,
) {
    val newVersion = state.latestVersionInfo
    val title = stringResource(id = R.string.module_changelog)
    val updateText = stringResource(id = R.string.module_update)

    AnimatedVisibility(
        visible = state.hasUpdate,
        enter = fadeIn() + expandVertically(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        val updateDialog = rememberConfirmDialog(
            onConfirm = { actions.onOpenUrl(newVersion.downloadUrl) },
        )
        WarningCard(
            message = stringResource(id = R.string.new_version_available, newVersion.versionCode),
            level = WarningLevel.Notice,
            onClick = {
                if (newVersion.changelog.isEmpty()) {
                    actions.onOpenUrl(newVersion.downloadUrl)
                } else {
                    updateDialog.showConfirm(
                        title = title,
                        content = newVersion.changelog,
                        markdown = true,
                        confirm = updateText,
                    )
                }
            },
        )
    }
}

@Composable
private fun WarningCard(
    message: String,
    level: WarningLevel = WarningLevel.Error,
    onClick: (() -> Unit)? = null,
) {
    val containerColor = when (level) {
        WarningLevel.Error -> MaterialTheme.colorScheme.errorContainer
        WarningLevel.Notice -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val contentColor = MaterialTheme.colorScheme.contentColorFor(containerColor)

    OneUiCard(
        containerColor = containerColor,
        onClick = onClick,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = contentColor,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        )
    }
}

@Composable
private fun StatusCard(
    state: HomeUiState,
    actions: HomeActions,
) {
    val ksuActive = state.ksuVersion != null
    val notInstalled = !ksuActive && state.kernelVersion.isGKI()

    if (ksuActive) {
        val containerColor = MaterialTheme.colorScheme.secondaryContainer
        val contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        val workingState = buildString {
            if (state.isSafeMode) {
                append(" [${stringResource(id = R.string.safe_mode)}]")
            }
            if (state.isLateLoadMode) {
                append(" [${stringResource(id = R.string.jailbreak_mode)}]")
            }
        }
        val workingTitle = "${stringResource(R.string.home_working)}$workingState"
        val statusSummary = stringResource(
            R.string.home_working_version,
            "${state.ksuVersion}-${state.kernelUAPIVersion}",
        )
        val workingMode = when (state.lkmMode) {
            null -> ""
            true -> "LKM"
            else -> "GKI"
        }

        OneUiCard(
            containerColor = containerColor,
            onClick = if (!state.isLateLoadMode) actions.onInstallClick else null,
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircleOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f),
                    modifier = Modifier
                        .size(104.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = 18.dp, y = 22.dp),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                ) {
                    Text(
                        text = workingTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = statusSummary,
                            modifier = Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.bodyMedium,
                            color = contentColor.copy(alpha = 0.85f),
                        )
                        if (state.showCustomLkmBadge) {
                            StatusTag(
                                label = stringResource(R.string.home_lkm_custom),
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                backgroundColor = MaterialTheme.colorScheme.tertiaryContainer,
                            )
                        }
                    }
                    if (workingMode.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        StatusTag(
                            label = workingMode,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                            backgroundColor = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
        }
        return
    }

    val containerColor = MaterialTheme.colorScheme.errorContainer
    val contentColor = MaterialTheme.colorScheme.onErrorContainer
    val statusIcon = if (notInstalled) Icons.Filled.Warning else Icons.Filled.Block
    val statusTitle = if (notInstalled) {
        stringResource(R.string.home_not_installed)
    } else {
        stringResource(R.string.home_unsupported)
    }
    val statusSummary = if (notInstalled) {
        stringResource(R.string.home_click_to_install)
    } else {
        stringResource(R.string.home_unsupported_reason)
    }

    OneUiCard(
        containerColor = containerColor,
        onClick = if (!state.isLateLoadMode) actions.onInstallClick else null,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = statusIcon,
                contentDescription = statusTitle,
                tint = contentColor,
                modifier = Modifier.size(32.dp),
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = statusTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = statusSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.85f),
                )
            }
            if (notInstalled && state.isSELinuxPermissive) {
                Spacer(Modifier.width(12.dp))
                Button(
                    onClick = actions.onJailbreakClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(stringResource(R.string.home_jailbreak))
                }
            }
        }
    }
}

@Composable
private fun InfoCard(
    systemInfo: SystemInfo,
) {
    val selinuxDisplay = when (systemInfo.selinuxStatus) {
        "Enforcing" -> stringResource(R.string.selinux_status_enforcing)
        "Permissive" -> stringResource(R.string.selinux_status_permissive)
        "Disabled" -> stringResource(R.string.selinux_status_disabled)
        else -> stringResource(R.string.selinux_status_unknown)
    }
    val seccompDisplay = when (systemInfo.seccompStatus) {
        -1 -> stringResource(R.string.seccomp_status_not_supported)
        0 -> stringResource(R.string.seccomp_status_disabled)
        1 -> stringResource(R.string.seccomp_status_strict)
        2 -> stringResource(R.string.seccomp_status_filter)
        else -> stringResource(R.string.seccomp_status_unknown)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OneUiCard {
            OneUiListItem(
                title = stringResource(R.string.home_manager_version),
                summary = systemInfo.managerVersion,
                icon = Icons.Filled.Tag,
            )
            OneUiDivider()
            OneUiListItem(
                title = stringResource(R.string.home_kernel),
                summary = systemInfo.kernelVersion,
                icon = Icons.Filled.DeveloperBoard,
            )
            OneUiDivider()
            OneUiListItem(
                title = stringResource(R.string.home_device_model),
                summary = systemInfo.deviceModel,
                icon = Icons.Filled.Smartphone,
            )
            OneUiDivider()
            OneUiListItem(
                title = stringResource(R.string.home_fingerprint),
                summary = systemInfo.fingerprint,
                icon = Icons.Filled.Fingerprint,
            )
        }
        OneUiCard {
            OneUiListItem(
                title = stringResource(R.string.home_selinux_status),
                summary = selinuxDisplay,
                icon = Icons.Filled.Security,
            )
            OneUiDivider()
            OneUiListItem(
                title = stringResource(R.string.home_seccomp_status),
                summary = seccompDisplay,
                icon = Icons.Filled.FilterList,
            )
        }
    }
}

@Composable
private fun SupportLinksCard(
    onOpenUrl: (String) -> Unit,
) {
    val learnMoreUrl = stringResource(R.string.home_learn_kernelsu_url)

    OneUiCard {
        OneUiListItem(
            title = stringResource(R.string.home_support_title),
            summary = stringResource(R.string.home_support_content),
            icon = Icons.Filled.VolunteerActivism,
            showChevron = true,
            onClick = { onOpenUrl("https://patreon.com/weishu") },
        )
        OneUiDivider()
        OneUiListItem(
            title = stringResource(R.string.home_learn_kernelsu),
            summary = stringResource(R.string.home_click_to_learn_kernelsu),
            icon = Icons.AutoMirrored.Filled.MenuBook,
            showChevron = true,
            onClick = { onOpenUrl(learnMoreUrl) },
        )
    }
}

@Composable
private fun CheckUpdateCard(
    state: HomeUiState,
    actions: HomeActions,
) {
    val latest = state.latestVersionInfo
    val updateDialog = rememberConfirmDialog(
        onConfirm = {
            val targetUrl = latest.downloadUrl.ifEmpty {
                latest.releaseUrl.ifEmpty { "https://github.com/jonrazta89/OneSU/releases" }
            }
            actions.onOpenUrl(targetUrl)
        },
    )

    val buildMeta = buildString {
        if (latest.versionName.isNotEmpty()) append("v${latest.versionName}")
        if (latest.versionCode > 0) {
            if (isNotEmpty()) append(" ")
            append("(${latest.versionCode}")
            if (latest.commitSha.isNotEmpty()) append(" · ${latest.commitSha.take(8)}")
            append(")")
        }
        if (latest.assetSize > 0L) {
            val mb = latest.assetSize / (1024f * 1024f)
            append(String.format(java.util.Locale.ROOT, " · %.1f MB", mb))
        }
        if (latest.publishedAt.isNotEmpty()) {
            append(" · ${latest.publishedAt}")
        }
    }

    val title = when {
        state.isCheckingUpdate -> "Checking for updates…"
        state.hasUpdate -> "Update available"
        state.updateCheckFailed -> "Update check failed"
        state.updateCheckedOnce -> "OneSU is up to date"
        else -> "Check for updates"
    }
    val summary = when {
        state.isCheckingUpdate -> "Fetching latest release from jonrazta89/OneSU"
        state.hasUpdate -> buildMeta.ifEmpty { "Version ${latest.versionCode} available" }
        state.updateCheckFailed -> "Tap to retry · Current: ${state.currentManagerVersionCode}"
        state.updateCheckedOnce && buildMeta.isNotEmpty() -> "Latest: $buildMeta · Tap to re-check"
        else -> "OneSU Releases · Current: ${state.currentManagerVersionCode}"
    }
    val icon = when {
        state.updateCheckedOnce && !state.hasUpdate && !state.updateCheckFailed -> Icons.Filled.CheckCircle
        else -> Icons.Filled.SystemUpdate
    }
    val iconTint = when {
        state.hasUpdate -> MaterialTheme.colorScheme.tertiary
        state.updateCheckedOnce && !state.updateCheckFailed -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
    }

    OneUiCard {
        OneUiListItem(
            title = title,
            summary = summary,
            icon = icon,
            iconTint = iconTint,
            showChevron = !state.isCheckingUpdate && !state.hasUpdate,
            trailing = when {
                state.isCheckingUpdate -> {
                    {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                }
                state.hasUpdate -> {
                    {
                        StatusTag(
                            label = if (latest.versionName.isNotEmpty()) "v${latest.versionName}" else "NEW",
                            contentColor = MaterialTheme.colorScheme.onTertiary,
                            backgroundColor = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
                else -> null
            },
            onClick = {
                if (state.isCheckingUpdate) return@OneUiListItem
                if (state.hasUpdate) {
                    val dialogTitle = latest.releaseName.ifEmpty { "OneSU Update (${latest.versionCode})" }
                    val headerLines = buildString {
                        if (latest.assetName.isNotEmpty()) append("**APK:** `${latest.assetName}`\n\n")
                        if (buildMeta.isNotEmpty()) append("**Build:** $buildMeta\n\n")
                        if (latest.changelog.isNotBlank()) append(latest.changelog)
                    }
                    updateDialog.showConfirm(
                        title = dialogTitle,
                        content = headerLines.ifBlank { "Download ${latest.assetName.ifEmpty { "latest APK" }}?" },
                        markdown = true,
                        confirm = "Download",
                    )
                } else {
                    actions.onCheckUpdateClick()
                }
            },
        )
        if (state.hasUpdate && latest.downloadUrl.isNotBlank()) {
            OneSuUpdateActionButtons(latest = latest)
        }
    }
}
