package me.weishu.kernelsu.ui.screen.sulog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.oneui.OneUiCard
import me.weishu.kernelsu.ui.component.oneui.OneUiListItem
import me.weishu.kernelsu.ui.component.oneui.OneUiSearchField
import me.weishu.kernelsu.ui.component.oneui.OneUiTopBar

@Composable
fun SulogScreenOneUi(
    state: SulogScreenState,
    actions: SulogActions,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OneUiTopBar(
            title = stringResource(R.string.settings_sulog),
            onBack = actions.onBack,
            actions = {
                IconButton(onClick = actions.onRefresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                }
            },
        )
        OneUiSearchField(
            value = state.searchText,
            onValueChange = actions.onSearchTextChange,
            placeholder = stringResource(R.string.search_apps),
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(state.visibleEntries) { entry ->
                OneUiCard {
                    OneUiListItem(
                        title = sulogEntryTitle(entry),
                        summary = sulogEntryDescription(entry) ?: sulogEntrySummaryTags(entry).joinToString(" · "),
                    )
                }
            }
        }
    }
}
