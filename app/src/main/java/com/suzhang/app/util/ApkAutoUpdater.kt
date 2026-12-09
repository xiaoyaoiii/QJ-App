package com.suzhang.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

data class ApkDownloadProgress(
    val channelName: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val percent: Int // 0..100, or -1 if total unknown
)

/**
 * 应用内免跳浏览器自动下载与覆盖安装引擎：
 * 1. 智能双通道（官方 GitHub 直连优先 -> 超时或中断自动无缝切换国内公益镜像加速）；
 * 2. 下载完成后校验 ZIP/APK 魔数头与系统 PackageManager 包名一致性，拦截半截损坏包；
 * 3. 通过 FileProvider 直接拉起安卓系统原生覆盖安装界面；
 * 4. 新版启动时自动清理缓存目录下的旧安装包，零空间残留。
 */
object ApkAutoUpdater {

    private const val UPDATE_CACHE_DIR = "updates"

    private fun updatesDir(context: Context): File =
        File(context.cacheDir, UPDATE_CACHE_DIR).apply { mkdirs() }

    /**
     * 每次启动 App 时在后台调用，自动删除之前升级遗留的临时 .apk / .part 文件。
     */
    suspend fun cleanOldApkCache(context: Context) = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, UPDATE_CACHE_DIR)
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun buildManageUnknownAppSourcesIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        )
    }

    fun launchSystemOverlayInstaller(context: Context, apkFile: File): Result<Unit> {
        return runCatching {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
        }
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        officialApkUrl: String,
        versionTag: String,
        enableMirrorFallback: Boolean,
        preferMirrorFirst: Boolean = false,
        onProgress: (ApkDownloadProgress) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val cleanUrl = officialApkUrl.trim()
        if (cleanUrl.isEmpty()) {
            return@withContext Result.failure(Exception("该版本暂未挂载 APK 安装包附件，请稍后重试"))
        }

        val officialChannel = "GitHub 官方直连" to cleanUrl
        val mirrorChannels = if (enableMirrorFallback && cleanUrl.startsWith("https://github.com/")) {
            listOf(
                "镜像加速通道 1" to "https://ghfast.top/$cleanUrl",
                "镜像加速通道 2" to "https://gh-proxy.com/$cleanUrl"
            )
        } else {
            emptyList()
        }

        val candidateChannels = if (preferMirrorFirst && mirrorChannels.isNotEmpty()) {
            mirrorChannels + officialChannel
        } else {
            listOf(officialChannel) + mirrorChannels
        }

        val safeTag = versionTag.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val dir = updatesDir(context)
        val finalApk = File(dir, "QingJi_$safeTag.apk")
        val tempFile = File(dir, "QingJi_$safeTag.apk.part")

        var lastErrorMsg = "下载失败"

        for ((idx, pair) in candidateChannels.withIndex()) {
            coroutineContext.ensureActive()
            val (channelName, targetUrl) = pair
            val isOfficialFirstTry = idx == 0 && !preferMirrorFirst && mirrorChannels.isNotEmpty()
            val connectTimeoutMs = if (isOfficialFirstTry) 5500 else 8000
            val readTimeoutMs = if (isOfficialFirstTry) 8000 else 15000

            runCatching {
                if (tempFile.exists()) tempFile.delete()
                onProgress(ApkDownloadProgress(channelName, 0L, -1L, 0))

                downloadWithRedirects(
                    startUrl = targetUrl,
                    destFile = tempFile,
                    connectTimeoutMs = connectTimeoutMs,
                    readTimeoutMs = readTimeoutMs
                ) { downloaded, total ->
                    val pct = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else -1
                    onProgress(ApkDownloadProgress(channelName, downloaded, total, pct))
                }

                // 完整性与包名校验
                verifyApkArchiveOrThrow(context, tempFile)

                if (finalApk.exists()) finalApk.delete()
                if (!tempFile.renameTo(finalApk)) {
                    tempFile.copyTo(finalApk, overwrite = true)
                    tempFile.delete()
                }
                onProgress(ApkDownloadProgress(channelName, finalApk.length(), finalApk.length(), 100))
                return@withContext Result.success(finalApk)
            }.onFailure { err ->
                coroutineContext.ensureActive()
                lastErrorMsg = "${channelName}失败：${err.localizedMessage ?: "连接中断"}"
                runCatching { tempFile.delete() }
            }
        }

        Result.failure(Exception("$lastErrorMsg。请检查网络后重试。"))
    }

    private suspend fun downloadWithRedirects(
        startUrl: String,
        destFile: File,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        onBytes: (Long, Long) -> Unit
    ) {
        var currentUrl = startUrl
        var redirects = 0

        while (redirects < 6) {
            coroutineContext.ensureActive()
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                setRequestProperty("User-Agent", "QingJi-Android-Updater")
                setRequestProperty("Accept", "*/*")
            }

            try {
                val code = conn.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val loc = conn.getHeaderField("Location")
                        ?: throw IllegalStateException("重定向缺少目标地址")
                    currentUrl = URL(URL(currentUrl), loc).toString()
                    redirects++
                    continue
                }
                if (code !in 200..299) {
                    throw IllegalStateException("HTTP $code")
                }

                val totalLen = conn.contentLengthLong
                var downloaded = 0L
                var lastEmitMillis = 0L

                conn.inputStream.use { input ->
                    FileOutputStream(destFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitMillis >= 80L) {
                                lastEmitMillis = now
                                onBytes(downloaded, totalLen)
                            }
                        }
                        output.flush()
                    }
                }

                if (totalLen > 0L && downloaded != totalLen) {
                    throw IllegalStateException("安装包下载不完整（$downloaded / $totalLen 字节）")
                }
                onBytes(downloaded, totalLen)
                return
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("重定向次数过多")
    }

    private fun verifyApkArchiveOrThrow(context: Context, file: File) {
        if (!file.exists() || file.length() < 500_000L) {
            throw IllegalStateException("下载文件过小，可能不是有效安装包")
        }
        // 校验 ZIP/APK 头部魔数 PK\x03\x04
        val header = ByteArray(4)
        FileInputStream(file).use { fis ->
            if (fis.read(header) != 4) throw IllegalStateException("无法读取安装包文件头")
        }
        if (header[0] != 0x50.toByte() || header[1] != 0x4B.toByte() ||
            header[2] != 0x03.toByte() || header[3] != 0x04.toByte()
        ) {
            throw IllegalStateException("下载内容非 APK 格式（可能被网络网关拦截）")
        }

        // 调用系统 PackageManager 解析包名做二次校验
        val pkgInfo = context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
            ?: throw IllegalStateException("系统无法解析该 APK 安装包")
        if (pkgInfo.packageName != context.packageName) {
            throw IllegalStateException("安装包应用包名不匹配（${pkgInfo.packageName}）")
        }
    }
}
