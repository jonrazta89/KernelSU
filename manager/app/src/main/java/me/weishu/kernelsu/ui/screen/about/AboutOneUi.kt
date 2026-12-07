package me.weishu.kernelsu.ui.screen.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.weishu.kernelsu.ui.component.oneui.OneUiCard
import me.weishu.kernelsu.ui.component.oneui.OneUiDivider
import me.weishu.kernelsu.ui.component.oneui.OneUiListItem
import me.weishu.kernelsu.ui.component.oneui.OneUiTopBar

@Composable
fun AboutScreenOneUi(
    state: AboutUiState,
    actions: AboutScreenActions,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OneUiTopBar(title = state.title, onBack = actions.onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OneUiCard {
                    OneUiListItem(title = state.appName, summary = state.versionName)
                }
            }
            if (state.links.isNotEmpty()) {
                item {
                    OneUiCard {
                        state.links.forEachIndexed { index, link ->
                            if (index > 0) OneUiDivider()
                            OneUiListItem(
                                title = link.fullText,
                                summary = link.url,
                                showChevron = true,
                                onClick = { actions.onOpenLink(link.url) },
                            )
                        }
                    }
                }
            }
        }
    }
}
