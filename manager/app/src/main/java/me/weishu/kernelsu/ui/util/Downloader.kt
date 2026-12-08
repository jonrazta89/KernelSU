package me.weishu.kernelsu.ui.util

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.data.registry.ExpectedFile
import me.weishu.kernelsu.ksuApp
import me.weishu.kernelsu.ui.util.module.LatestVersionInfo
import okhttp3.Request

/**
 * @author weishu
 * @date 2023/6/22.
 */
suspend fun download(
    url: String,
    fileName: String,
    onDownloaded: (Uri) -> Unit = {},
    onDownloading: () -> Unit = {},
    onProgress: (Int) -> Unit = {},
    expected: ExpectedFile? = null,
    onFailed: (DownloadManager.DownloadState) -> Unit = {},
) {
    onDownloading()

    val downloadId = DownloadManager.enqueue(
        context = ksuApp,
        url = url,
        fileName = fileName,
        onCompleted = onDownloaded,
        expected = expected,
    )

    val finalState = DownloadManager.downloads
        .onEach { map -> map[downloadId]?.let { onProgress(it.progress) } }
        .first { map ->
            val status = map[downloadId]?.status
            status == DownloadManager.Status.COMPLETED ||
                status == DownloadManager.Status.FAILED
        }[downloadId]
    if (finalState?.status == DownloadManager.Status.FAILED) {
        withContext(Dispatchers.Main) { onFailed(finalState) }
    }
}

internal suspend fun isDownloadAvailable(uri: Uri): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        ksuApp.contentResolver.openFileDescriptor(uri, "r").use { it != null }
    }.getOrDefault(false)
}

fun checkNewVersion(): LatestVersionInfo {
    if (!isNetworkAvailable(ksuApp)) return LatestVersionInfo()
    val url = "https://api.github.com/repos/jonrazta89/OneSU/releases/latest"
    val defaultValue = LatestVersionInfo()
    runCatching {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .build()
        ksuApp.okhttpClient.newCall(request).execute()
            .use { response ->
                if (!response.isSuccessful) {
                    return defaultValue
                }
                val body = response.body.string()
                val json = org.json.JSONObject(body)
                val changelog = json.optString("body")
                val releaseName = json.optString("name")
                val releaseUrl = json.optString("html_url")
                val tagName = json.optString("tag_name")
                val publishedAt = json.optString("published_at").take(10)

                val assets = json.getJSONArray("assets")
                val apkRegex = Regex("v([^_]+)_(\\d+)(?:-([0-9a-fA-F]{7,40}))?(?:-release)?\\.apk$")
                val tagShaRegex = Regex("-([0-9a-fA-F]{7,40})$")
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.getString("name")
                    if (!name.endsWith(".apk")) {
                        continue
                    }

                    val matchResult = apkRegex.find(name) ?: continue
                    val versionName = matchResult.groupValues[1]
                    val versionCode = matchResult.groupValues[2].toInt()
                    val commitSha = matchResult.groupValues[3].ifEmpty {
                        tagShaRegex.find(tagName)?.groupValues?.getOrNull(1).orEmpty()
                    }
                    val downloadUrl = asset.getString("browser_download_url")
                    val assetSize = asset.optLong("size", 0L)

                    return LatestVersionInfo(
                        versionCode = versionCode,
                        downloadUrl = downloadUrl,
                        changelog = changelog,
                        versionName = versionName,
                        commitSha = commitSha,
                        releaseName = releaseName,
                        releaseUrl = releaseUrl,
                        assetName = name,
                        assetSize = assetSize,
                        publishedAt = publishedAt,
                    )
                }
            }
    }
    return defaultValue
}
