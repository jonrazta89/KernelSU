package me.weishu.kernelsu.ui.util.module

data class LatestVersionInfo(
    val versionCode: Int = 0,
    val downloadUrl: String = "",
    val changelog: String = "",
    val versionName: String = "",
    val commitSha: String = "",
    val releaseName: String = "",
    val releaseUrl: String = "",
    val assetName: String = "",
    val assetSize: Long = 0L,
    val publishedAt: String = "",
)
