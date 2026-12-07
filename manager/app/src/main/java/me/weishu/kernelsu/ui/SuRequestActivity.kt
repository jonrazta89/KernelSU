package me.weishu.kernelsu.ui

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.CountDownTimer
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.ui.theme.ColorMode
import me.weishu.kernelsu.ui.theme.KernelSUTheme
import me.weishu.kernelsu.ui.theme.ThemeController
import me.weishu.kernelsu.ui.util.execKsud

private const val TAG = "SuRequest"
private const val TIMEOUT_SECONDS = 30

class SuRequestActivity : ComponentActivity() {

    private var reqId: Long = -1
    private var uid: Int = -1
    private var appKey: String = ""
    private var decided = false
    private var timer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
        handleRequestIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (!decided && reqId >= 0) {
            val prevReqId = reqId
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { execKsud("su-reply --id $prevReqId --deny") }
            }
        }
        timer?.cancel()
        decided = false
        handleRequestIntent(intent)
    }

    private fun handleRequestIntent(intent: Intent) {
        reqId = intent.getLongExtra("ksu_reqid", -1)
        uid = intent.getIntExtra("ksu_uid", -1)

        if (reqId < 0 || uid < 0) {
            Log.w(TAG, "invalid su request intent: reqid=$reqId uid=$uid")
            finish()
            return
        }

        val (appLabel, appIcon, pkg) = resolveApp(uid)
        appKey = pkg ?: "uid:$uid"
        val currentReqId = reqId

        setContent {
            val darkSettings = remember {
                ThemeController.getAppSettings().copy(colorMode = ColorMode.DARK)
            }
            KernelSUTheme(
                appSettings = darkSettings,
            ) {
                key(currentReqId) {
                    SuRequestScreen(
                        appLabel = appLabel,
                        packageName = appKey,
                        appIcon = appIcon,
                        onGrant = { decide(true, appKey) },
                        onDeny = { decide(false, appKey) },
                    )
                }
            }
        }
    }

    private data class AppInfo(val label: String, val icon: Drawable?, val packageName: String?)

    private fun resolveApp(uid: Int): AppInfo {
        // Try getNameForUid first — works on Samsung even when getPackagesForUid doesn't
        val nameForUid = packageManager.getNameForUid(uid)
        val pkg = nameForUid
            ?: packageManager.getPackagesForUid(uid)?.firstOrNull()

        if (pkg != null) {
            try {
                val ai = packageManager.getApplicationInfo(pkg, 0)
                return AppInfo(
                    label = packageManager.getApplicationLabel(ai).toString(),
                    icon = packageManager.getApplicationIcon(ai),
                    packageName = pkg,
                )
            } catch (_: PackageManager.NameNotFoundException) {
                return AppInfo(label = pkg, icon = null, packageName = pkg)
            }
        }

        // Last resort: scan installed packages for matching UID
        for (pi in packageManager.getInstalledPackages(0)) {
            if (pi.applicationInfo?.uid == uid) {
                val ai = pi.applicationInfo!!
                return AppInfo(
                    label = packageManager.getApplicationLabel(ai).toString(),
                    icon = packageManager.getApplicationIcon(ai),
                    packageName = pi.packageName,
                )
            }
        }

        return AppInfo(label = "UID $uid", icon = null, packageName = null)
    }

    override fun onDestroy() {
        timer?.cancel()
        if (!decided && reqId >= 0) {
            decided = true
            val idToDeny = reqId
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { execKsud("su-reply --id $idToDeny --deny") }
            }
        }
        super.onDestroy()
    }

    @Composable
    private fun SuRequestScreen(
        appLabel: String,
        packageName: String,
        appIcon: Drawable?,
        onGrant: () -> Unit,
        onDeny: () -> Unit,
    ) {
        var countdown by remember { mutableIntStateOf(TIMEOUT_SECONDS) }
        val progress by animateFloatAsState(
            targetValue = countdown.toFloat() / TIMEOUT_SECONDS,
            animationSpec = tween(900),
            label = "countdown",
        )

        DisposableEffect(Unit) {
            timer?.cancel()
            timer = object : CountDownTimer(TIMEOUT_SECONDS * 1000L, 1000) {
                override fun onTick(remaining: Long) {
                    countdown = (remaining / 1000).toInt()
                }
                override fun onFinish() {
                    onDeny()
                }
            }.start()
            onDispose { timer?.cancel() }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { /* consume taps on scrim */ },
            contentAlignment = Alignment.BottomCenter
        ) {
            androidx.compose.material3.Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    androidx.compose.material3.Text(
                        text = "Superuser Request",
                        style = androidx.compose.material3.MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(12.dp))
                    androidx.compose.material3.Text(
                        text = "$appLabel ($packageName)",
                        style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(8.dp))
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(4.dp))
                    androidx.compose.material3.Text(
                        text = "${countdown}s",
                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        androidx.compose.material3.FilledTonalButton(
                            onClick = onDeny,
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(24.dp),
                        ) {
                            androidx.compose.material3.Text("Deny")
                        }
                        androidx.compose.material3.Button(
                            onClick = onGrant,
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(24.dp),
                        ) {
                            androidx.compose.material3.Text("Grant")
                        }
                    }
                }
            }
        }
    }

    private fun decide(allow: Boolean, appKey: String) {
        if (decided) return
        decided = true
        timer?.cancel()

        CoroutineScope(Dispatchers.IO).launch {
            if (allow) {
                val granted = runCatching {
                    Natives.setAppProfile(
                        Natives.Profile(
                            name = appKey,
                            currentUid = uid,
                            allowSu = true,
                        )
                    )
                }.getOrDefault(false)
                if (!granted) Log.e(TAG, "failed to set app profile for uid=$uid")
            }

            val decision = if (allow) "allow" else "deny"
            val ok = runCatching { execKsud("su-reply --id $reqId --$decision") }
                .getOrDefault(false)
            if (!ok) Log.e(TAG, "failed to deliver su decision ($decision) for #$reqId")

            runOnUiThread { finish() }
        }
    }
}
