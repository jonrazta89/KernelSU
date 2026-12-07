package me.weishu.kernelsu.ui.screen.template

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import me.weishu.kernelsu.ui.component.oneui.OneUiTopBar

@Composable
fun AppProfileTemplateScreenOneUi(
    state: TemplateUiState,
    actions: TemplateActions,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OneUiTopBar(
            title = stringResource(R.string.settings_profile_template),
            onBack = actions.onBack,
            actions = {
                IconButton(onClick = { actions.onRefresh(true) }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                }
                IconButton(onClick = actions.onCreateTemplate) {
                    Icon(Icons.Filled.Add, contentDescription = "Create")
                }
            },
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(state.templateList, key = { it.id }) { template ->
                OneUiCard(onClick = { actions.onOpenTemplate(template) }) {
                    OneUiListItem(
                        title = template.name.ifBlank { template.id },
                        summary = template.description.ifBlank { template.author },
                        showChevron = true,
                    )
                }
            }
        }
    }
}
