package com.lumina.weather.core.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.lumina.weather.BuildConfig
import com.lumina.weather.core.model.ThemePack
import com.lumina.weather.core.model.UpdateManifest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val manifest: UpdateManifest) : UpdateState
    data class Downloading(val manifest: UpdateManifest, val bytes: Long, val total: Long) : UpdateState {
        val progress: Float get() = if (total <= 0) 0f else (bytes.toFloat() / total).coerceIn(0f, 1f)
    }
    data class Ready(val manifest: UpdateManifest, val file: File) : UpdateState
    data class Failed(val message: String) : UpdateState
}

class UpdateManager(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    fun currentVersionCode(): Int = BuildConfig.VERSION_CODE
    fun currentVersionName(): String = BuildConfig.VERSION_NAME

    suspend fun check(updateUrl: String): UpdateManifest? = withContext(Dispatchers.IO) {
        val urls = buildList {
            if (updateUrl.isNotBlank()) add(updateUrl)
            if (BuildConfig.GITHUB_REPO.isNotBlank()) {
                add("https://raw.githubusercontent.com/${BuildConfig.GITHUB_REPO}/main/update/version.json")
                add("https://cdn.jsdelivr.net/gh/${BuildConfig.GITHUB_REPO}@main/update/version.json")
            }
        }.distinct()
        var lastError: Throwable? = null
        for (url in urls) {
            try {
                val manifest = json.decodeFromString<UpdateManifest>(get(url))
                if (manifest.versionCode > BuildConfig.VERSION_CODE) return@withContext manifest
                return@withContext null
            } catch (t: Throwable) {
                lastError = t
            }
        }
        throw lastError ?: IllegalStateException("没有配置更新地址")
    }

    suspend fun download(
        manifest: UpdateManifest,
        onProgress: (Long, Long) -> Unit
    ): File = withContext(Dispatchers.IO) {
        if (manifest.apkUrl.isBlank()) error("更新清单缺少 APK 地址")
        val dir = File(context.cacheDir, "update").apply { mkdirs() }
        val target = File(dir, "lumina-${manifest.versionCode}.apk")
        val request = Request.Builder().url(manifest.apkUrl).header("User-Agent", "LuminaWeather/${BuildConfig.VERSION_NAME}").build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("下载失败：HTTP ${response.code}")
            val body = response.body ?: error("下载失败：响应为空")
            val total = body.contentLength().takeIf { it > 0 } ?: manifest.size
            var read = 0L
            body.byteStream().use { input ->
                FileOutputStream(target).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        read += count
                        onProgress(read, total)
                    }
                    output.fd.sync()
                }
            }
        }
        val expected = manifest.sha256.trim().lowercase()
        if (expected.isNotBlank()) {
            val actual = sha256(target)
            if (actual != expected) {
                target.delete()
                error("安装包校验失败，请重试")
            }
        }
        target
    }

    fun install(file: File): InstallResult {
        if (!context.packageManager.canRequestPackageInstalls()) {
            openInstallPermissionSettings()
            return InstallResult.NeedPermission
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            InstallResult.Started
        }.getOrElse { InstallResult.Failed }
    }

    fun openInstallPermissionSettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                    .setData(Uri.parse("package:" + context.packageName))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun get(url: String): String {
        val request = Request.Builder().url(url).header("User-Agent", "LuminaWeather/${BuildConfig.VERSION_NAME}").build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            return response.body?.string() ?: error("空响应")
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

enum class InstallResult { Started, NeedPermission, Failed }

class ThemeRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun fetch(repo: String): ThemePack? = withContext(Dispatchers.IO) {
        if (repo.isBlank()) return@withContext null
        val urls = listOf(
            "https://raw.githubusercontent.com/$repo/main/update/theme.json",
            "https://cdn.jsdelivr.net/gh/$repo@main/update/theme.json"
        )
        for (url in urls) {
            try {
                val request = Request.Builder().url(url).header("User-Agent", "LuminaWeather").build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use
                    val body = response.body?.string() ?: return@use
                    val pack = json.decodeFromString<ThemePack>(body)
                    if (pack.minAppVersion <= BuildConfig.VERSION_CODE) return@withContext pack
                }
            } catch (_: Throwable) {
                // 尝试下一个源
            }
        }
        null
    }
}
