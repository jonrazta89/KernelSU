package me.weishu.kernelsu.ui.component.oneui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import me.weishu.kernelsu.ui.util.downloadAndInstallOneSuApk
import me.weishu.kernelsu.ui.util.module.LatestVersionInfo
import me.weishu.kernelsu.ui.util.saveOneSuApkToDownloads

@Composable
fun OneSuUpdateActionButtons(
    latest: LatestVersionInfo,
    modifier: Modifier = Modifier,
) {
    if (latest.downloadUrl.isBlank()) return

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeAction by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableIntStateOf(0) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Button(
            onClick = {
                if (activeAction != null) return@Button
                activeAction = "install"
                progress = 0
                scope.launch {
                    val result = downloadAndInstallOneSuApk(context, latest) { pct ->
                        scope.launch(Dispatchers.Main) { progress = pct }
                    }
                    result.onFailure { err ->
                        Toast.makeText(
                            context,
                            "Install failed: ${err.message ?: "unknown error"}",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                    activeAction = null
                }
            },
            enabled = activeAction == null,
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = Icons.Filled.InstallMobile,
                contentDescription = "Update & Install",
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(if (activeAction == "install") "$progress%" else "Update & Install", maxLines = 1)
        }

        FilledTonalButton(
            onClick = {
                if (activeAction != null) return@FilledTonalButton
                activeAction = "save"
                progress = 0
                scope.launch {
                    val result = saveOneSuApkToDownloads(context, latest) { pct ->
                        scope.launch(Dispatchers.Main) { progress = pct }
                    }
                    result.onSuccess { fileName ->
                        Toast.makeText(
                            context,
                            "Saved to Downloads: $fileName",
                            Toast.LENGTH_LONG,
                        ).show()
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            "Save failed: ${err.message ?: "unknown error"}",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                    activeAction = null
                }
            },
            enabled = activeAction == null,
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = Icons.Filled.Download,
                contentDescription = "Update & Save",
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(if (activeAction == "save") "$progress%" else "Update & Save", maxLines = 1)
        }
    }
}
