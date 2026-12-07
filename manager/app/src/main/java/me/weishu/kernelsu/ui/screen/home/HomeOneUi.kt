package me.weishu.kernelsu.ui.screen.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.oneui.OneUiCard
import me.weishu.kernelsu.ui.component.oneui.OneUiDivider
import me.weishu.kernelsu.ui.component.oneui.OneUiListItem
import me.weishu.kernelsu.ui.component.oneui.OneUiSectionHeader
import me.weishu.kernelsu.ui.component.oneui.OneUiTopBar
import me.weishu.kernelsu.ui.component.rebootlistpopup.RebootListPopup

@Composable
fun HomePagerOneUi(
    state: HomeUiState,
    actions: HomeActions,
    bottomInnerPadding: Dp,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OneUiTopBar(
            title = stringResource(R.string.app_name),
            actions = {
                if (state.isRootAvailable) {
                    RebootListPopup()
                }
                IconButton(onClick = actions.onInstallClick) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = stringResource(R.string.install),
                    )
                }
            },
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomInnerPadding + 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                val isWorking = state.ksuVersion != null && !state.requiresNewKernel && !state.requiresNewManager
                val cardColor = if (isWorking) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.errorContainer
                }
                val contentColor = if (isWorking) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onErrorContainer
                }
                OneUiCard(
                    containerColor = cardColor,
                    onClick = if (!isWorking) actions.onInstallClick else null,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = when {
                                isWorking -> Icons.Filled.CheckCircle
                                state.ksuVersion != null -> Icons.Filled.Warning
                                else -> Icons.Filled.Error
                            },
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(32.dp),
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    isWorking -> stringResource(R.string.home_working)
                                    state.requiresNewKernel -> stringResource(R.string.home_not_installed)
                                    else -> stringResource(R.string.home_not_installed)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = contentColor,
                            )
                            val modeLabel = when {
                                state.lkmMode == true -> "LKM"
                                state.lkmMode == false -> "GKI"
                                else -> ""
                            }
                            val subtitle = listOfNotNull(
                                state.ksuVersion?.let { "v$it" },
                                modeLabel.takeIf { it.isNotEmpty() },
                                if (state.isSafeMode) "Safe Mode" else null,
                            ).joinToString(" · ")
                            if (subtitle.isNotEmpty()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = contentColor.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }
            }

            item {
                OneUiSectionHeader(title = stringResource(R.string.home_device_info))
                OneUiCard {
                    OneUiListItem(
                        title = stringResource(R.string.home_kernel),
                        summary = state.systemInfo.kernelRelease,
                    )
                    OneUiDivider()
                    OneUiListItem(
                        title = stringResource(R.string.home_manager_version),
                        summary = "${state.systemInfo.managerVersion.first} (${state.systemInfo.managerVersion.second})",
                    )
                    OneUiDivider()
                    OneUiListItem(
                        title = stringResource(R.string.home_fingerprint),
                        summary = state.systemInfo.fingerprint,
                    )
                    OneUiDivider()
                    OneUiListItem(
                        title = stringResource(R.string.home_selinux_status),
                        summary = state.systemInfo.selinuxStatus,
                    )
                }
            }
        }
    }
}
