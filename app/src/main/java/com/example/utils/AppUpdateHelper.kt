package com.example.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class GitHubReleaseInfo(
    val tagName: String,
    val title: String,
    val notes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long,
    val isNewerThanCurrent: Boolean
)

object AppUpdateHelper {
    const val RELEASES_PAGE_URL = "https://github.com/khtntn01/BQ-VOCAPLAY/releases/latest"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/khtntn01/BQ-VOCAPLAY/releases/latest"

    fun currentVersionTag(): String = "v${BuildConfig.VERSION_NAME}"

    fun compareVersions(remote: String, local: String): Int {
        val cleanRemote = remote.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        val cleanLocal = local.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        val rParts = cleanRemote.split(".").map { it.toIntOrNull() ?: 0 }
        val lParts = cleanLocal.split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val rv = rParts.getOrElse(i) { 0 }
            val lv = lParts.getOrElse(i) { 0 }
            if (rv != lv) return rv.compareTo(lv)
        }
        return 0
    }

    suspend fun checkLatestRelease(
        currentVersionName: String = BuildConfig.VERSION_NAME
    ): Result<GitHubReleaseInfo> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "BQ-VocaPlay-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            val bodyStream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = bodyStream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                return@withContext Result.failure(
                    Exception("Máy chủ GitHub trả về mã lỗi HTTP $code. Vui lòng thử lại hoặc mở trang GitHub.")
                )
            }

            val root = JSONObject(responseText)
            val tagName = root.optString("tag_name").ifBlank { currentVersionTag() }
            val title = root.optString("name").ifBlank { "BQ VocaPlay $tagName" }
            val notes = root.optString("body").trim()
            val htmlUrl = root.optString("html_url").ifBlank { RELEASES_PAGE_URL }

            var apkUrl: String? = null
            var apkName: String? = null
            var apkSize = 0L
            val assets = root.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.optString("name")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkName = name
                        apkUrl = asset.optString("browser_download_url").ifBlank { null }
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }
            }

            val isNewer = compareVersions(tagName, currentVersionName) > 0
            Result.success(
                GitHubReleaseInfo(
                    tagName = tagName,
                    title = title,
                    notes = notes,
                    htmlUrl = htmlUrl,
                    apkDownloadUrl = apkUrl,
                    apkFileName = apkName,
                    apkSizeBytes = apkSize,
                    isNewerThanCurrent = isNewer
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        fileName: String,
        expectedSizeBytes: Long,
        onProgress: (Float, Long, Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val targetFile = File(updatesDir, fileName.ifBlank { "BQ-VocaPlay-update.apk" })
            if (targetFile.exists()) targetFile.delete()

            var currentUrl = downloadUrl
            var redirectCount = 0
            while (redirectCount < 6) {
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("User-Agent", "BQ-VocaPlay-Android/${BuildConfig.VERSION_NAME}")
                }
                val code = conn.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val loc = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (loc.isNullOrBlank()) throw Exception("Redirect không hợp lệ từ máy chủ tải xuống.")
                    currentUrl = loc
                    redirectCount++
                    continue
                }
                if (code !in 200..299) {
                    throw Exception("Không thể tải APK (HTTP $code).")
                }
                break
            }

            val totalBytes = conn?.contentLengthLong?.takeIf { it > 0L } ?: expectedSizeBytes
            var downloaded = 0L
            conn?.inputStream?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    var lastReport = 0L
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastReport >= 120L || (totalBytes > 0L && downloaded >= totalBytes)) {
                            lastReport = now
                            val frac = if (totalBytes > 0L) (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                            withContext(Dispatchers.Main) {
                                onProgress(frac, downloaded, totalBytes)
                            }
                        }
                    }
                }
            } ?: throw Exception("Luồng tải xuống trống.")

            if (!targetFile.exists() || targetFile.length() < 100_000L) {
                throw Exception("File APK tải về bị lỗi hoặc không đầy đủ.")
            }
            Result.success(targetFile)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }

    fun openInstallApk(context: Context, apkFile: File): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
                Toast.makeText(
                    context,
                    "Vui lòng bật 'Cho phép cài đặt ứng dụng không xác định' cho BQ VocaPlay, sau đó nhấn cài đặt lại.",
                    Toast.LENGTH_LONG
                ).show()
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(permIntent)
                return false
            }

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
            true
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Không thể mở trình cài đặt APK: ${e.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
            false
        }
    }

    fun openInBrowser(context: Context, url: String = RELEASES_PAGE_URL) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Không thể mở trình duyệt. Truy cập: $url", Toast.LENGTH_LONG).show()
        }
    }

    fun formatMb(bytes: Long): String {
        if (bytes <= 0L) return ""
        return String.format(java.util.Locale.US, "%.1f MB", bytes / (1024f * 1024f))
    }
}
