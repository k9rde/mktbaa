package com.example.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.example.BuildConfig
import com.example.data.AppUpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState
    data object Checking : UpdateDownloadState
    data class Available(val info: AppUpdateInfo) : UpdateDownloadState
    data class Downloading(
        val info: AppUpdateInfo,
        val progress: Float,
        val downloadedMb: Double,
        val totalMb: Double
    ) : UpdateDownloadState
    data class ReadyToInstall(val info: AppUpdateInfo, val apkFile: File) : UpdateDownloadState
    data object UpToDate : UpdateDownloadState
    data class Error(val message: String, val info: AppUpdateInfo? = null) : UpdateDownloadState
}

object AppUpdateChecker {
    private const val PRIMARY_VERSION_URL = "https://k9rde.github.io/mktbaa/version.json"
    private const val FALLBACK_RELEASE_API = "https://api.github.com/repos/k9rde/mktbaa/releases/latest"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun compareSemanticVersions(remote: String, local: String): Int {
        val rParts = remote.trim().removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        val lParts = local.trim().removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size, 3)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }

    fun isUpdateNewer(remote: AppUpdateInfo): Boolean {
        val semCmp = compareSemanticVersions(remote.versionName, BuildConfig.VERSION_NAME)
        return semCmp > 0 || remote.versionCode > BuildConfig.VERSION_CODE
    }

    suspend fun checkForUpdates(): Result<AppUpdateInfo?> = withContext(Dispatchers.IO) {
        val primary = fetchFromVersionJson()
        if (primary != null) {
            return@withContext Result.success(if (isUpdateNewer(primary)) primary else null)
        }
        val fallback = fetchFromGitHubRelease()
        if (fallback != null) {
            return@withContext Result.success(if (isUpdateNewer(fallback)) fallback else null)
        }
        Result.failure(IllegalStateException("تعذر الاتصال بخادم التحديثات حالياً"))
    }

    private fun fetchFromVersionJson(): AppUpdateInfo? {
        return try {
            val url = "$PRIMARY_VERSION_URL?t=${System.currentTimeMillis()}"
            val req = Request.Builder()
                .url(url)
                .header("Cache-Control", "no-cache, no-store, must-revalidate")
                .header("Pragma", "no-cache")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                val json = JSONObject(body)
                val notesArray = json.optJSONArray("releaseNotes") ?: JSONArray()
                val notes = List(notesArray.length()) { idx -> notesArray.optString(idx) }
                    .filter { it.isNotBlank() }
                AppUpdateInfo(
                    versionCode = json.optInt("versionCode", 1),
                    versionName = json.optString("versionName", "1.0.0"),
                    releaseDate = json.optString("releaseDate", ""),
                    apkSizeMb = json.optString("apkSizeMb", "0.0"),
                    apkUrl = json.optString("apkUrl", "https://k9rde.github.io/mktbaa/mktbaa.apk"),
                    releaseNotes = notes
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchFromGitHubRelease(): AppUpdateInfo? {
        return try {
            val url = "$FALLBACK_RELEASE_API?t=${System.currentTimeMillis()}"
            val req = Request.Builder()
                .url(url)
                .header("Cache-Control", "no-cache, no-store, must-revalidate")
                .header("Pragma", "no-cache")
                .header("Accept", "application/vnd.github+json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                val json = JSONObject(body)
                val tag = json.optString("tag_name", "1.0.0").removePrefix("v")
                val assets = json.optJSONArray("assets") ?: JSONArray()
                var apkUrl = ""
                var sizeMb = "0.0"
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url", "")
                        val bytes = asset.optLong("size", 0L)
                        sizeMb = String.format(java.util.Locale.US, "%.1f", bytes / (1024.0 * 1024.0))
                        break
                    }
                }
                if (apkUrl.isBlank()) return null
                val notesRaw = json.optString("body", "")
                    .lines()
                    .map { it.trim().removePrefix("-").removePrefix("*").trim() }
                    .filter { it.isNotBlank() }
                    .take(5)
                AppUpdateInfo(
                    versionCode = BuildConfig.VERSION_CODE,
                    versionName = tag,
                    releaseDate = json.optString("published_at", "").take(10),
                    apkSizeMb = sizeMb,
                    apkUrl = apkUrl,
                    releaseNotes = notesRaw.ifEmpty { listOf("تحديث تحسينات الأداء والاستقرار") }
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        info: AppUpdateInfo,
        onProgress: (progress: Float, downloadedMb: Double, totalMb: Double) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val targetFile = File(context.cacheDir, "mktbaa-update-${info.versionName}.apk")
        try {
            if (targetFile.exists()) targetFile.delete()
            val sep = if (info.apkUrl.contains("?")) "&" else "?"
            val req = Request.Builder()
                .url("${info.apkUrl}${sep}t=${System.currentTimeMillis()}")
                .header("Cache-Control", "no-cache, no-store, must-revalidate")
                .header("Pragma", "no-cache")
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("فشل تنزيل التحديث (رمز ${resp.code})"))
                }
                val contentType = resp.header("Content-Type").orEmpty()
                if (contentType.contains("text/html", ignoreCase = true)) {
                    return@withContext Result.failure(IllegalStateException("الرابط أعاد صفحة HTML بدلاً من ملف APK"))
                }
                val body = resp.body ?: return@withContext Result.failure(IllegalStateException("استجابة فارغة من الخادم"))
                val contentLength = body.contentLength()
                val fallbackTotalMb = info.apkSizeMb.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 0.0
                val estimatedTotalBytes = if (contentLength > 0L) {
                    contentLength
                } else {
                    (fallbackTotalMb * 1024.0 * 1024.0).toLong().coerceAtLeast(1L)
                }
                val totalMb = if (contentLength > 0L) contentLength / (1024.0 * 1024.0) else fallbackTotalMb

                body.byteStream().use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = 0L
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            if (!coroutineContext.isActive) {
                                targetFile.delete()
                                return@withContext Result.failure(IllegalStateException("تم إلغاء التنزيل"))
                            }
                            output.write(buffer, 0, read)
                            downloaded += read
                            val fraction = if (contentLength > 0L || fallbackTotalMb > 0.0) {
                                (downloaded.toFloat() / estimatedTotalBytes.toFloat()).coerceIn(0f, 0.99f)
                            } else 0f
                            val downloadedMb = downloaded / (1024.0 * 1024.0)
                            val displayTotalMb = maxOf(totalMb, downloadedMb)
                            onProgress(fraction, downloadedMb, displayTotalMb)
                        }
                        output.flush()
                    }
                }
            }

            // Verify PK magic header (APK is a ZIP archive)
            val magic = ByteArray(2)
            val magicRead = targetFile.inputStream().use { it.read(magic) }
            if (magicRead != 2 || magic[0] != 0x50.toByte() || magic[1] != 0x4B.toByte()) {
                targetFile.delete()
                return@withContext Result.failure(IllegalStateException("ملف التحديث تالف أو غير صالح (PK header mismatch)"))
            }

            // Verify packageName and monotonic versionCode
            val archiveInfo: PackageInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageArchiveInfo(
                    targetFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageArchiveInfo(targetFile.absolutePath, 0)
            }
            if (archiveInfo == null || archiveInfo.packageName != context.packageName) {
                targetFile.delete()
                return@withContext Result.failure(IllegalStateException("تعارض في معرّف الحزمة، تم رفض التثبيت لحماية التطبيق"))
            }
            val archiveVersionCode = PackageInfoCompat.getLongVersionCode(archiveInfo)
            if (archiveVersionCode <= BuildConfig.VERSION_CODE.toLong()) {
                targetFile.delete()
                return@withContext Result.failure(IllegalStateException("إصدار الحزمة المحمّلة ليس أحدث من الإصدار المثبت"))
            }

            Result.success(targetFile)
        } catch (e: Exception) {
            if (targetFile.exists()) targetFile.delete()
            Result.failure(e)
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else true
    }

    fun openUnknownSourcesSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            } catch (_: Exception) {
                false
            }
        }
        return true
    }

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
