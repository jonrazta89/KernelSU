package me.weishu.kernelsu.ui.component.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.oneui.OneUiCard
import me.weishu.kernelsu.ui.component.oneui.OneUiDivider
import me.weishu.kernelsu.ui.component.oneui.OneUiListItem
import me.weishu.kernelsu.ui.component.oneui.OneUiSwitchItem

@Composable
fun AppProfileConfig(
    modifier: Modifier = Modifier,
    fixedName: Boolean,
    enabled: Boolean,
    profile: Natives.Profile,
    onProfileChange: (Natives.Profile) -> Unit,
) {
    OneUiCard(modifier = modifier) {
        OneUiSwitchItem(
            title = stringResource(R.string.profile_umount_modules),
            summary = stringResource(R.string.profile_umount_modules_summary),
            checked = profile.umountModules,
            enabled = enabled,
            onCheckedChange = { onProfileChange(profile.copy(umountModules = it, nonRootUseDefault = false)) },
        )
    }
}

@Composable
fun RootProfileConfig(
    modifier: Modifier = Modifier,
    fixedName: Boolean,
    enabled: Boolean = true,
    profile: Natives.Profile,
    onProfileChange: (Natives.Profile) -> Unit,
) {
    OneUiCard(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            OutlinedTextField(
                value = profile.uid.toString(),
                onValueChange = { v -> v.toIntOrNull()?.let { onProfileChange(profile.copy(uid = it)) } },
                label = { Text("UID") },
                enabled = enabled,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = profile.gid.toString(),
                onValueChange = { v -> v.toIntOrNull()?.let { onProfileChange(profile.copy(gid = it)) } },
                label = { Text("GID") },
                enabled = enabled,
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            OutlinedTextField(
                value = profile.context,
                onValueChange = { onProfileChange(profile.copy(context = it)) },
                label = { Text("SELinux Context") },
                enabled = enabled,
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
    }
}

@Composable
fun TemplateConfig(
    modifier: Modifier = Modifier,
    profile: Natives.Profile,
    onViewTemplate: (id: String) -> Unit = {},
    onManageTemplate: () -> Unit = {},
    onProfileChange: (Natives.Profile) -> Unit
) {
    OneUiCard(modifier = modifier) {
        OneUiListItem(
            title = stringResource(R.string.app_profile_template_title),
            summary = profile.rootTemplate?.takeIf { it.isNotBlank() } ?: stringResource(R.string.app_profile_template_none),
            showChevron = true,
            onClick = {
                val id = profile.rootTemplate
                if (!id.isNullOrBlank()) onViewTemplate(id) else onManageTemplate()
            },
        )
        OneUiDivider()
        OneUiListItem(
            title = stringResource(R.string.settings_profile_template),
            showChevron = true,
            onClick = onManageTemplate,
        )
    }
}
