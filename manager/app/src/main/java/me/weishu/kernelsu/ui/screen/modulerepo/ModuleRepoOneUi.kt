package me.weishu.kernelsu.ui.screen.modulerepo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.oneui.OneUiCard
import me.weishu.kernelsu.ui.component.oneui.OneUiListItem
import me.weishu.kernelsu.ui.component.oneui.OneUiSearchField
import me.weishu.kernelsu.ui.component.oneui.OneUiTopBar

@Composable
fun ModuleRepoScreenOneUi(
    state: ModuleRepoUiState,
    actions: ModuleRepoActions,
) {
    val displayed = if (state.searchStatus.searchText.isNotBlank()) state.searchResults else state.modules
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OneUiTopBar(
            title = stringResource(R.string.module_repos),
            onBack = actions.onBack,
            actions = {
                IconButton(onClick = actions.onRefresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                }
            },
        )
        OneUiSearchField(
            value = state.searchStatus.searchText,
            onValueChange = actions.onSearchTextChange,
            placeholder = stringResource(R.string.search_modules),
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(displayed, key = { it.moduleId }) { module ->
                OneUiCard(onClick = { actions.onOpenRepoDetail(module) }) {
                    OneUiListItem(
                        title = module.moduleName,
                        summary = "${module.latestVersion} · ${module.authors}",
                        showChevron = true,
                    )
                }
            }
        }
    }
}

@Composable
fun ModuleRepoDetailScreenOneUi(
    state: ModuleRepoDetailUiState,
    actions: ModuleRepoDetailActions,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OneUiTopBar(
            title = state.module.moduleName,
            onBack = actions.onBack,
            actions = {
                if (state.webUrl.isNotEmpty()) {
                    IconButton(onClick = actions.onOpenWebUrl) {
                        Icon(Icons.Filled.OpenInBrowser, contentDescription = "Open")
                    }
                }
            },
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OneUiCard {
                    OneUiListItem(
                        title = state.module.moduleName,
                        summary = "${state.module.latestVersion} · ${state.module.authors}",
                    )
                }
            }
            val latestRelease = state.detail?.releases?.firstOrNull()
            if (latestRelease != null) {
                item {
                    val handle = rememberReleaseDownload(latestRelease)
                    Button(
                        onClick = {
                            val uri = handle.downloadedUri
                            if (uri != null) {
                                actions.onInstallModule(uri)
                            } else if (!handle.isDownloading) {
                                scope.startReleaseDownload(context, latestRelease, handle)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            when {
                                handle.downloadedUri != null -> stringResource(R.string.install)
                                handle.isDownloading -> "${handle.progress}%"
                                else -> stringResource(R.string.module_download)
                            }
                        )
                    }
                }
            }
        }
    }
}
