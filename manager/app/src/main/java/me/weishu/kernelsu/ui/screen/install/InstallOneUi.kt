package me.weishu.kernelsu.ui.screen.install

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.oneui.OneUiCard
import me.weishu.kernelsu.ui.component.oneui.OneUiDivider
import me.weishu.kernelsu.ui.component.oneui.OneUiListItem
import me.weishu.kernelsu.ui.component.oneui.OneUiTopBar

@Composable
internal fun InstallScreenOneUi(
    state: InstallUiState,
    actions: InstallScreenActions,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OneUiTopBar(title = stringResource(R.string.install), onBack = actions.onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OneUiCard {
                    state.installMethodOptions.forEachIndexed { index, option ->
                        if (index > 0) OneUiDivider()
                        val selected = state.installMethod?.javaClass == option.javaClass
                        OneUiListItem(
                            title = stringResource(option.label),
                            summary = option.summary,
                            onClick = {
                                when (option) {
                                    is InstallMethod.SelectFile -> actions.onSelectBootImage()
                                    is InstallMethod.DownloadFile -> actions.onDownloadFile()
                                    else -> actions.onSelectMethod(option)
                                }
                            },
                            trailing = {
                                RadioButton(
                                    selected = selected,
                                    onClick = {
                                        when (option) {
                                            is InstallMethod.SelectFile -> actions.onSelectBootImage()
                                            is InstallMethod.DownloadFile -> actions.onDownloadFile()
                                            else -> actions.onSelectMethod(option)
                                        }
                                    },
                                )
                            },
                        )
                    }
                }
            }
        }
        Button(
            onClick = actions.onNext,
            enabled = state.installMethod != null,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Text(stringResource(R.string.install_next))
        }
    }
}
