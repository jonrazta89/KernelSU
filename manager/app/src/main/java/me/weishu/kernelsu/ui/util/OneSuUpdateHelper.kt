package me.weishu.kernelsu.ui.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.BuildConfig
import me.weishu.kernelsu.ksuApp
import me.weishu.kernelsu.ui.util.module.LatestVersionInfo
import okhttp3.Request
import java.io.File
import java.io.OutputStream

private fun resolveApkFileName(info: LatestVersionInfo): String {
    return info.assetName.ifBlank {
        val ver = info.versionName.ifBlank { "3.3.1" }
        val code = if (info.versionCode > 0) "_${info.versionCode}" else ""
        "OneSU_v${ver}${code}.apk"
    }
}

private fun streamDownload(
    url: String,
    output: OutputStream,
    onProgress: (Int) -> Unit,
) {
    val request = Request.Builder().url(url).build()
    ksuApp.okhttpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
            throw IllegalStateException("HTTP ${response.code}")
        }
        val body = response.body
        val total = body.contentLength()
        val buf = ByteArray(16 * 1024)
        var downloaded = 0L
        var lastPct = -1
        body.byteStream().use { input ->
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                output.write(buf, 0, read)
                downloaded += read
                if (total > 0L) {
                    val pct = ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                    if (pct != lastPct) {
                        lastPct = pct
                        onProgress(pct)
                    }
                }
            }
        }
        output.flush()
    }
}

suspend fun downloadAndInstallOneSuApk(
    context: Context,
    info: LatestVersionInfo,
    onProgress: (Int) -> Unit,
): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
        val url = info.downloadUrl
        require(url.isNotBlank()) { "Missing download URL" }
        val fileName = resolveApkFileName(info)
        val outFile = File(context.cacheDir, fileName)
        outFile.outputStream().use { out ->
            streamDownload(url, out, onProgress)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            outFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        withContext(Dispatchers.Main) {
            context.startActivity(intent)
        }
    }
}

suspend fun saveOneSuApkToDownloads(
    context: Context,
    info: LatestVersionInfo,
    onProgress: (Int) -> Unit,
): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val url = info.downloadUrl
        require(url.isNotBlank()) { "Missing download URL" }
        val fileName = resolveApkFileName(info)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Failed to create file in Downloads")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    streamDownload(url, out, onProgress)
                } ?: throw IllegalStateException("Failed to open output stream")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } catch (e: Throwable) {
                resolver.delete(uri, null, null)
                throw e
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            dir.mkdirs()
            val outFile = File(dir, fileName)
            outFile.outputStream().use { out ->
                streamDownload(url, out, onProgress)
            }
        }
        fileName
    }
}
