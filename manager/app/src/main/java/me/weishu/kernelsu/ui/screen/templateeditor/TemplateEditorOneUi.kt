package me.weishu.kernelsu.ui.screen.templateeditor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.oneui.OneUiCard
import me.weishu.kernelsu.ui.component.oneui.OneUiTopBar

@Composable
fun TemplateEditorScreenOneUi(
    state: TemplateEditorUiState,
    actions: TemplateEditorActions,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OneUiTopBar(
            title = if (state.isCreation) stringResource(R.string.app_profile_template_create) else state.template.name.ifBlank { state.template.id },
            onBack = actions.onBack,
            actions = {
                if (!state.readOnly && !state.isCreation) {
                    IconButton(onClick = actions.onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete")
                    }
                }
                if (!state.readOnly) {
                    IconButton(onClick = actions.onSave) {
                        Icon(Icons.Filled.Save, contentDescription = "Save")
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
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = state.template.name,
                            onValueChange = actions.onNameChange,
                            label = { Text("Name") },
                            readOnly = state.readOnly,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = state.template.id,
                            onValueChange = actions.onIdChange,
                            label = { Text("ID") },
                            readOnly = state.readOnly || !state.isCreation,
                            supportingText = state.idErrorHint.takeIf { it.isNotEmpty() }?.let { { Text(it) } },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = state.template.author,
                            onValueChange = actions.onAuthorChange,
                            label = { Text("Author") },
                            readOnly = state.readOnly,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = state.template.description,
                            onValueChange = actions.onDescriptionChange,
                            label = { Text("Description") },
                            readOnly = state.readOnly,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}
