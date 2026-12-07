package me.weishu.kernelsu.ui.screen.module

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.oneui.OneUiCard
import me.weishu.kernelsu.ui.component.oneui.OneUiSearchField
import me.weishu.kernelsu.ui.component.oneui.OneUiTopBar

@Composable
fun ModulePagerOneUi(
    uiState: ModuleUiState,
    moduleEvent: Flow<ModuleEffect>,
    actions: ModuleActions,
    bottomInnerPadding: Dp,
) {
    val context = LocalContext.current
    LaunchedEffect(moduleEvent) {
        moduleEvent.collect { effect ->
            when (effect) {
                is ModuleEffect.Toast -> Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                is ModuleEffect.SnackBar -> Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val selectZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data ?: return@rememberLauncherForActivityResult
            val uris = buildList {
                data.clipData?.let { clip ->
                    for (i in 0 until clip.itemCount) add(clip.getItemAt(i).uri)
                } ?: data.data?.let { add(it) }
            }
            if (uris.isNotEmpty()) actions.onOpenFlash(uris)
        }
    }

    val displayedModules = if (uiState.searchStatus.searchText.isNotBlank()) {
        uiState.searchResults
    } else {
        uiState.moduleList
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OneUiTopBar(
            title = stringResource(R.string.module),
            actions = {
                IconButton(onClick = actions.onOpenRepo) {
                    Icon(Icons.Filled.Explore, contentDescription = "Repo")
                }
                if (uiState.installButtonVisible) {
                    IconButton(onClick = {
                        selectZipLauncher.launch(
                            Intent(Intent.ACTION_GET_CONTENT).apply {
                                type = "application/zip"
                                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                            }
                        )
                    }) {
                        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.module_install))
                    }
                }
                IconButton(onClick = actions.onRefresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                }
            },
        )
        OneUiSearchField(
            value = uiState.searchStatus.searchText,
            onValueChange = actions.onSearchTextChange,
            placeholder = stringResource(R.string.search_modules),
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomInnerPadding + 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(displayedModules, key = { it.id }) { module ->
                OneUiCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = module.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${module.version} · ${module.author}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = module.enabled,
                                onCheckedChange = { actions.onToggleModule(module) },
                            )
                        }
                        if (module.description.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = module.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            if (module.hasWebUi) {
                                IconButton(onClick = { actions.onOpenWebUi(module) }) {
                                    Icon(Icons.Filled.Web, contentDescription = "WebUI")
                                }
                            }
                            if (module.hasActionScript) {
                                IconButton(onClick = { actions.onExecuteModuleAction(module) }) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Action")
                                }
                            }
                            IconButton(onClick = {
                                if (module.remove) actions.onUndoUninstallModule(module)
                                else actions.onUninstallModule(module)
                            }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Uninstall")
                            }
                        }
                    }
                }
            }
        }
    }
}
