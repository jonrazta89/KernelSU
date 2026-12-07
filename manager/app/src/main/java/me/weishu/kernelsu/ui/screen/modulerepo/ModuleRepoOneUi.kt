package me.weishu.kernelsu.ui.screen.modulerepo

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import me.weishu.kernelsu.R
import me.weishu.kernelsu.data.model.RepoModule
import me.weishu.kernelsu.data.model.RepoRelease
import me.weishu.kernelsu.ui.component.dialog.ConfirmDialogHandle
import me.weishu.kernelsu.ui.component.dialog.rememberConfirmDialog
import me.weishu.kernelsu.ui.component.markdown.GithubMarkdown
import me.weishu.kernelsu.ui.component.oneui.OneUiCard
import me.weishu.kernelsu.ui.component.oneui.OneUiDivider
import me.weishu.kernelsu.ui.component.oneui.OneUiListItem
import me.weishu.kernelsu.ui.component.oneui.OneUiSearchField
import me.weishu.kernelsu.ui.component.oneui.OneUiSectionHeader
import me.weishu.kernelsu.ui.component.oneui.OneUiTopBar
import me.weishu.kernelsu.ui.component.statustag.StatusTag
import me.weishu.kernelsu.ui.screen.scriptrun.lastRunText
import me.weishu.kernelsu.ui.theme.LocalModuleDescriptionMaxLines
import me.weishu.kernelsu.ui.util.isDownloadAvailable
import java.text.NumberFormat

@Composable
fun ModuleRepoScreenOneUi(
    state: ModuleRepoUiState,
    actions: ModuleRepoActions,
) {
    val displayed = if (state.searchStatus.searchText.isNotBlank()) state.searchResults else state.modules
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var showSortMenu by remember { mutableStateOf(false) }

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
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.network_retry),
                    )
                }
                Box {
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = null,
                        )
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                    ) {
                        val sortOptions = listOf(
                            RepoSort.UPDATED to R.string.module_repos_sort_updated,
                            RepoSort.NAME to R.string.module_repos_sort_name,
                            RepoSort.STARS to R.string.module_repos_sort_stars,
                        )
                        sortOptions.forEach { (order, resId) ->
                            DropdownMenuItem(
                                text = { Text(stringResource(resId)) },
                                trailingIcon = if (state.sortOrder == order) {
                                    { Icon(Icons.Filled.Check, contentDescription = null) }
                                } else null,
                                onClick = {
                                    actions.onSetSortOrder(order)
                                    showSortMenu = false
                                },
                            )
                        }
                    }
                }
            },
        )
        OneUiSearchField(
            value = state.searchStatus.searchText,
            onValueChange = actions.onSearchTextChange,
            placeholder = "Search modules",
        )

        val emptyMessage = state.emptyStateMessage
        if (state.modules.isEmpty() && state.searchStatus.searchText.isBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (emptyMessage != null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(emptyMessage),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = actions.onRefresh) {
                            Text(stringResource(R.string.network_retry))
                        }
                    }
                } else {
                    CircularProgressIndicator()
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 16.dp + navBottom,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (state.stale) {
                    item(key = "__notice_stale") {
                        Text(
                            text = stringResource(R.string.module_repo_using_cache),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
                items(displayed, key = { it.moduleId }) { module ->
                    RepoModuleCardOneUi(
                        module = module,
                        installState = repoInstallStateOf(module, state.installedVersions),
                        onClick = { actions.onOpenRepoDetail(module) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RepoModuleCardOneUi(
    module: RepoModule,
    installState: RepoInstallState,
    onClick: () -> Unit,
) {
    val maxLinesLimit = LocalModuleDescriptionMaxLines.current
    var summaryExpanded by rememberSaveable(module.moduleId) { mutableStateOf(false) }

    OneUiCard(onClick = onClick) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (module.iconUrl != null) {
                    RepoModuleIcon(
                        url = module.iconUrl,
                        size = 28.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = module.moduleName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            if (module.metamodule || module.isScript || installState != RepoInstallState.NONE) {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (module.metamodule) {
                        StatusTag(
                            label = "META",
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            backgroundColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (module.isScript) {
                        StatusTag(
                            label = stringResource(R.string.module_repo_script_badge),
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            backgroundColor = MaterialTheme.colorScheme.tertiaryContainer,
                        )
                    }
                    when (installState) {
                        RepoInstallState.UPDATABLE -> StatusTag(
                            label = stringResource(R.string.module_repo_update_available),
                            contentColor = MaterialTheme.colorScheme.onTertiary,
                            backgroundColor = MaterialTheme.colorScheme.tertiary,
                        )
                        RepoInstallState.INSTALLED -> StatusTag(
                            label = stringResource(R.string.module_repo_installed),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                        )
                        RepoInstallState.NONE -> {}
                    }
                }
            }

            if (module.authors.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${stringResource(R.string.module_author)}: ${module.authors}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (module.summary.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = module.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (summaryExpanded) Int.MAX_VALUE else maxLinesLimit,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { summaryExpanded = !summaryExpanded },
                )
            }

            Spacer(Modifier.height(10.dp))
            OneUiDivider(modifier = Modifier.padding(horizontal = 0.dp))
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (module.latestVersion.isNotBlank()) {
                    Text(
                        text = module.latestVersion,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                module.stars?.let { stars ->
                    Spacer(Modifier.width(12.dp))
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = stringResource(R.string.module_repos_sort_stars),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = formatStarCount(stars),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (module.latestReleaseTime.isNotBlank()) {
                    Text(
                        text = module.latestReleaseTime,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val confirmTitle = stringResource(if (state.isScript) R.string.script_run_title else R.string.module_install)
    var pendingDownload by remember { mutableStateOf<(() -> Unit)?>(null) }
    val confirmDialog = rememberConfirmDialog(onConfirm = { pendingDownload?.invoke() })

    val tabs = listOf(
        stringResource(R.string.tab_readme),
        stringResource(R.string.tab_releases),
        stringResource(R.string.tab_info),
    )
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { tabs.size })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OneUiTopBar(
            title = state.detail?.module?.moduleName ?: state.module.moduleName,
            onBack = actions.onBack,
            actions = {
                if (state.webUrl.isNotEmpty()) {
                    IconButton(onClick = actions.onOpenWebUrl) {
                        Icon(
                            imageVector = Icons.Filled.OpenInBrowser,
                            contentDescription = stringResource(R.string.module_repo_release_page),
                        )
                    }
                }
            },
        )
        SecondaryTabRow(
            selectedTabIndex = pagerState.currentPage,
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = pagerState.currentPage == index,
                    onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                    text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            overscrollEffect = null,
        ) { page ->
            val listPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 16.dp + navBottom,
            )
            when (page) {
                0 -> ReadmeTabOneUi(
                    state = state,
                    onRetry = actions.onRetry,
                    contentPadding = listPadding,
                )
                1 -> ReleasesTabOneUi(
                    state = state,
                    onRetry = actions.onRetry,
                    contentPadding = listPadding,
                    confirmTitle = confirmTitle,
                    confirmDialog = confirmDialog,
                    scope = scope,
                    context = context,
                    onInstallModule = actions.onInstallModule,
                    onOpenUrl = actions.onOpenUrl,
                    setPendingDownload = { pendingDownload = it },
                )
                2 -> InfoTabOneUi(
                    state = state,
                    contentPadding = listPadding,
                    onOpenUrl = actions.onOpenUrl,
                )
            }
        }
    }
}

@Composable
private fun DetailPlaceholderOneUi(
    state: ModuleRepoDetailUiState,
    onRetry: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            state.notInIndex -> Text(
                text = stringResource(R.string.module_repo_not_in_index),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state.detail == null && state.loaded && state.loadFailed -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.module_repo_load_failed),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = onRetry) {
                    Text(stringResource(R.string.network_retry))
                }
            }
            else -> CircularProgressIndicator()
        }
    }
}

@Composable
private fun ReadmeTabOneUi(
    state: ModuleRepoDetailUiState,
    onRetry: () -> Unit,
    contentPadding: PaddingValues,
) {
    val detail = state.detail
    if (state.notInIndex || detail == null) {
        DetailPlaceholderOneUi(state = state, onRetry = onRetry)
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (detail.fromCache) {
            item {
                Text(
                    text = stringResource(R.string.module_repo_using_cache),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
        item {
            val readmeHtml = detail.readmeHtml
            if (readmeHtml != null) {
                OneUiCard {
                    Box(modifier = Modifier.padding(16.dp)) {
                        GithubMarkdown(
                            content = readmeHtml,
                            restrictedBaseUrl = detail.readmeBaseUrl,
                        )
                    }
                }
            } else if (detail.readmeFailed) {
                OneUiCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.module_repo_readme_failed),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = onRetry) {
                            Text(stringResource(R.string.network_retry))
                        }
                    }
                }
            } else {
                OneUiCard {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.module_repo_no_readme),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReleasesTabOneUi(
    state: ModuleRepoDetailUiState,
    onRetry: () -> Unit,
    contentPadding: PaddingValues,
    confirmTitle: String,
    confirmDialog: ConfirmDialogHandle,
    scope: CoroutineScope,
    context: Context,
    onInstallModule: (Uri) -> Unit,
    onOpenUrl: (String) -> Unit,
    setPendingDownload: (() -> Unit) -> Unit,
) {
    val detail = state.detail
    if (state.notInIndex || detail == null) {
        DetailPlaceholderOneUi(state = state, onRetry = onRetry)
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (detail.fromCache) {
            item {
                Text(
                    text = stringResource(R.string.module_repo_using_cache),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
        items(detail.releases, key = { "release_${it.tag}" }) { rel ->
            ReleaseCardOneUi(
                release = rel,
                readmeBaseUrl = detail.readmeBaseUrl,
                canInstall = state.canInstall,
                isScript = state.isScript,
                confirmTitle = confirmTitle,
                confirmDialog = confirmDialog,
                scope = scope,
                context = context,
                onInstallModule = onInstallModule,
                onOpenUrl = onOpenUrl,
                setPendingDownload = setPendingDownload,
            )
        }
    }
}

@Composable
private fun ReleaseCardOneUi(
    release: RepoRelease,
    readmeBaseUrl: String,
    canInstall: Boolean,
    isScript: Boolean,
    confirmTitle: String,
    confirmDialog: ConfirmDialogHandle,
    scope: CoroutineScope,
    context: Context,
    onInstallModule: (Uri) -> Unit,
    onOpenUrl: (String) -> Unit,
    setPendingDownload: (() -> Unit) -> Unit,
) {
    val handle = rememberReleaseDownload(release)

    OneUiCard {
        OneUiListItem(
            title = release.name,
            summary = if (release.name == release.tag) release.version else "${release.tag} · ${release.version}",
            trailing = release.publishedAt.takeIf { it.isNotBlank() }?.let { date ->
                {
                    Text(
                        text = date,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
        release.changelogHtml?.let { changelog ->
            OneUiDivider()
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                GithubMarkdown(
                    content = changelog,
                    restrictedBaseUrl = readmeBaseUrl,
                )
            }
        }
        OneUiDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = release.zipName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = formatFileSize(release.zipSize),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "SHA-256: ${shortHash(release.sha256)}",
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (release.immutable) {
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Verified,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.module_repo_immutable_release),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (canInstall) {
                Spacer(Modifier.width(12.dp))
                val downloadedUri = handle.downloadedUri
                if (downloadedUri != null) {
                    FilledTonalButton(
                        onClick = {
                            scope.launch {
                                if (isDownloadAvailable(downloadedUri)) {
                                    onInstallModule(downloadedUri)
                                } else {
                                    handle.setDownloaded(null)
                                }
                            }
                        },
                    ) {
                        val label = stringResource(if (isScript) R.string.script_run else R.string.install)
                        Icon(
                            imageVector = if (isScript) Icons.Outlined.PlayArrow else Icons.Outlined.InstallMobile,
                            contentDescription = label,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(label)
                    }
                } else {
                    FilledTonalButton(
                        onClick = {
                            val startText = context.getString(R.string.module_start_downloading, release.zipName)
                            setPendingDownload { scope.startReleaseDownload(context, release, handle) }
                            confirmDialog.showConfirm(title = confirmTitle, content = startText)
                        },
                        enabled = !handle.isDownloading,
                    ) {
                        if (handle.isDownloading) {
                            Text("${handle.progress}%")
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = stringResource(R.string.download),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.download))
                        }
                    }
                }
            }
        }
        OneUiDivider()
        OneUiListItem(
            title = stringResource(R.string.module_repo_release_page),
            summary = release.tagCommit.take(12),
            showChevron = true,
            onClick = { onOpenUrl(release.releaseUrl) },
        )
        release.attestationUrl?.let { url ->
            OneUiDivider()
            OneUiListItem(
                title = stringResource(R.string.module_repo_attestation),
                showChevron = true,
                onClick = { onOpenUrl(url) },
            )
        }
    }
}

@Composable
private fun InfoTabOneUi(
    state: ModuleRepoDetailUiState,
    contentPadding: PaddingValues,
    onOpenUrl: (String) -> Unit,
) {
    val detail = state.detail
    val authors = detail?.module?.authorList?.map { AuthorArg(it.name, it.link) } ?: state.module.authorsList

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.notInIndex || state.isScript || detail?.healthStale == true || detail?.fromCache == true) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (state.notInIndex) {
                        Text(
                            text = stringResource(R.string.module_repo_not_in_index),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (state.isScript) {
                        Text(
                            text = lastRunText(LocalContext.current, state.lastRun),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (detail?.healthStale == true) {
                        Text(
                            text = stringResource(R.string.module_repo_health_stale),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (detail?.fromCache == true) {
                        Text(
                            text = stringResource(R.string.module_repo_using_cache),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (authors.isNotEmpty()) {
            item {
                OneUiSectionHeader(title = stringResource(R.string.module_author))
                OneUiCard {
                    authors.forEachIndexed { index, author ->
                        if (index > 0) OneUiDivider()
                        OneUiListItem(
                            title = author.name,
                            showChevron = author.link.isNotBlank(),
                            onClick = author.link.takeIf { it.isNotBlank() }?.let { url -> { onOpenUrl(url) } },
                        )
                    }
                }
            }
        }

        if (detail != null) {
            item {
                OneUiSectionHeader(title = stringResource(R.string.module_repos_source_code))
                OneUiCard {
                    OneUiListItem(
                        title = detail.sourceFullName,
                        summary = stringResource(R.string.module_repo_source_commit, detail.sourceCommit.take(12)),
                        showChevron = true,
                        onClick = { onOpenUrl(detail.sourceUrl) },
                    )
                }
            }

            item {
                OneUiSectionHeader(title = stringResource(R.string.tab_info))
                OneUiCard {
                    val versionText = "${detail.module.latestVersion} (${detail.module.latestVersionCode})"
                    OneUiListItem(
                        title = stringResource(R.string.module_version),
                        summary = versionText,
                    )
                    detail.module.tags.takeIf { it.isNotEmpty() }?.let { tags ->
                        OneUiDivider()
                        OneUiListItem(
                            title = stringResource(R.string.module_repo_tags),
                            summary = tags.joinToString(", "),
                        )
                    }
                    detail.module.stars?.let { stars ->
                        val url = starsUrl(detail.module.starsRepository)
                        OneUiDivider()
                        OneUiListItem(
                            title = stringResource(R.string.module_repo_stars),
                            summary = listOfNotNull(
                                NumberFormat.getIntegerInstance().format(stars),
                                detail.module.starsRepository,
                            ).joinToString(" · "),
                            showChevron = url != null,
                            onClick = url?.let { { onOpenUrl(it) } },
                        )
                    }
                    detail.license?.takeIf { it.isNotBlank() }?.let { license ->
                        OneUiDivider()
                        OneUiListItem(
                            title = stringResource(R.string.module_repo_license),
                            summary = license,
                        )
                    }
                    detail.homepage?.takeIf { it.isNotBlank() }?.let { url ->
                        OneUiDivider()
                        OneUiListItem(
                            title = stringResource(R.string.module_repo_homepage),
                            summary = url,
                            showChevron = true,
                            onClick = { onOpenUrl(url) },
                        )
                    }
                    detail.support?.takeIf { it.isNotBlank() }?.let { url ->
                        OneUiDivider()
                        OneUiListItem(
                            title = stringResource(R.string.module_repo_support),
                            summary = url,
                            showChevron = true,
                            onClick = { onOpenUrl(url) },
                        )
                    }
                    OneUiDivider()
                    OneUiListItem(
                        title = stringResource(R.string.module_repo_integrity),
                        summary = stringResource(R.string.module_repo_integrity_desc),
                    )
                }
            }
        }
    }
}
