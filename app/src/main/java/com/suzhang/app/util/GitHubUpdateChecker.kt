package com.suzhang.app.util

import com.suzhang.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class GitHubVersionInfo(
    val currentVersion: String,
    val latestVersion: String,
    val hasNewerVersion: Boolean,
    val releaseTitle: String,
    val releaseNotes: String,
    val apkDownloadUrl: String?,
    val htmlPageUrl: String
)

object GitHubUpdateChecker {

    const val REPO_OWNER = "xiaoyaoiii"
    const val REPO_NAME = "QJ-App"
    const val REPO_WEB_URL = "https://github.com/$REPO_OWNER/$REPO_NAME"
    const val RELEASES_WEB_URL = "$REPO_WEB_URL/releases"

    private const val API_LATEST_RELEASE = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    private const val API_TAGS = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/tags"
    private const val API_RELEASE_DIR = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/contents/release"

    suspend fun checkLatestVersion(): Result<GitHubVersionInfo> = withContext(Dispatchers.IO) {
        try {
            val currentVer = BuildConfig.VERSION_NAME

            // 1. 优先查询 GitHub Releases /latest（包含官方 Release Notes 与 APK 附件直链）
            val releaseResp = httpGet(API_LATEST_RELEASE)
            if (releaseResp.code == 200 && releaseResp.body.isNotBlank()) {
                val json = JSONObject(releaseResp.body)
                val tagName = json.optString("tag_name").ifBlank { json.optString("name") }
                val title = json.optString("name").ifBlank { tagName }
                val body = json.optString("body").ifBlank { "已在 GitHub 发布新版本 $tagName" }
                val htmlUrl = json.optString("html_url").ifBlank { RELEASES_WEB_URL }

                var apkUrl: String? = null
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.optString("name")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url").takeIf { it.isNotBlank() }
                            break
                        }
                    }
                }
                if (apkUrl == null) {
                    apkUrl = findRepoReleaseFolderApkUrl()
                }

                return@withContext Result.success(
                    GitHubVersionInfo(
                        currentVersion = currentVer,
                        latestVersion = tagName,
                        hasNewerVersion = isRemoteNewer(remote = tagName, current = currentVer),
                        releaseTitle = title,
                        releaseNotes = body.trim(),
                        apkDownloadUrl = apkUrl,
                        htmlPageUrl = htmlUrl
                    )
                )
            }

            // 2. 兜底查询 Git Tags + 仓库 release/ 目录下的正式 APK（即使尚未创建 Release 页面也能精准识别新 Tag）
            val tagsResp = httpGet(API_TAGS)
            if (tagsResp.code == 200 && tagsResp.body.isNotBlank()) {
                val arr = JSONArray(tagsResp.body)
                if (arr.length() > 0) {
                    var bestTag = arr.getJSONObject(0).optString("name")
                    for (i in 1 until arr.length()) {
                        val candidate = arr.getJSONObject(i).optString("name")
                        if (isRemoteNewer(candidate, bestTag)) {
                            bestTag = candidate
                        }
                    }
                    val folderApk = findRepoReleaseFolderApkUrl()
                    return@withContext Result.success(
                        GitHubVersionInfo(
                            currentVersion = currentVer,
                            latestVersion = bestTag,
                            hasNewerVersion = isRemoteNewer(remote = bestTag, current = currentVer),
                            releaseTitle = "轻记 $bestTag",
                            releaseNotes = "检测到 GitHub 仓库最新标签版本：$bestTag",
                            apkDownloadUrl = folderApk,
                            htmlPageUrl = "$REPO_WEB_URL/releases/tag/$bestTag"
                        )
                    )
                }
            }

            if (tagsResp.code == 403 || releaseResp.code == 403) {
                return@withContext Result.failure(Exception("GitHub API 访问频率受限或仓库当前设为私有（Private），可直接点击打开仓库网页查看。"))
            }
            if (tagsResp.code == 404 && releaseResp.code == 404) {
                return@withContext Result.failure(Exception("未能读取远端版本（若 QJ-App 设为私有仓库，公开 API 无法匿名读取；公开仓库可直接在线检查更新）。"))
            }

            Result.failure(Exception("连接 GitHub 失败（HTTP ${releaseResp.code}），请检查网络后重试。"))
        } catch (e: Exception) {
            Result.failure(Exception("网络请求超时或无法直连 GitHub：${e.localizedMessage ?: "请检查网络连接"}"))
        }
    }

    private fun findRepoReleaseFolderApkUrl(): String? {
        val dirResp = httpGet(API_RELEASE_DIR)
        if (dirResp.code != 200 || dirResp.body.isBlank()) return null
        val arr = JSONArray(dirResp.body)
        var foundUrl: String? = null
        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            val name = item.optString("name")
            if (name.endsWith(".apk", ignoreCase = true)) {
                foundUrl = item.optString("download_url").takeIf { it.isNotBlank() }
            }
        }
        return foundUrl
    }

    private data class HttpResp(val code: Int, val body: String)

    private fun httpGet(urlStr: String): HttpResp {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "QingJi-Android-App")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            HttpResp(code, text)
        } finally {
            conn.disconnect()
        }
    }

    /**
     * 语义版本号对比：支持 "V1" vs "V1.1" vs "v1.2.3" 等格式。
     */
    fun isRemoteNewer(remote: String, current: String): Boolean {
        val rParts = parseVersionNumbers(remote)
        val cParts = parseVersionNumbers(current)
        if (rParts.isEmpty() || cParts.isEmpty()) {
            return remote.trim() != current.trim() && remote.isNotBlank()
        }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val rv = rParts.getOrElse(i) { 0 }
            val cv = cParts.getOrElse(i) { 0 }
            if (rv > cv) return true
            if (rv < cv) return false
        }
        return false
    }

    private fun parseVersionNumbers(ver: String): List<Int> {
        val cleaned = ver.trim().removePrefix("v").removePrefix("V")
            .substringBefore("-")
            .trim()
        if (cleaned.isEmpty()) return emptyList()
        return cleaned.split('.').mapNotNull { it.toIntOrNull() }
    }
}
