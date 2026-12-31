package com.cloudgaminghub.app.core.data.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.cloudgaminghub.app.BuildConfig
import com.cloudgaminghub.app.core.data.model.AppReleaseInfo
import com.cloudgaminghub.app.core.data.model.AppUpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("published_at") val publishedAt: String = "",
    val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
private data class GitHubAssetDto(
    val name: String = "",
    val size: Long = 0L,
    @SerialName("browser_download_url") val downloadUrl: String = "",
)

class AppUpdateManager(
    private val context: Context,
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val _state = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    val currentVersion: String = BuildConfig.VERSION_NAME
    val repoDisplay: String = "${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}"

    suspend fun checkForUpdates(dismissedTag: String = "", manual: Boolean = false) {
        _state.value = AppUpdateState.Checking
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val url = "https://api.github.com/repos/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases/latest"
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "CloudGamingHub-Android/${BuildConfig.VERSION_NAME}")
                    .build()

                okHttpClient.newCall(request).execute().use { response ->
                    if (response.code == 404) return@use null
                    if (!response.isSuccessful) error("GitHub API returned HTTP ${response.code}")
                    val body = response.body?.string().orEmpty()
                    val dto = json.decodeFromString<GitHubReleaseDto>(body)
                    val apkAsset = dto.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                    AppReleaseInfo(
                        tagName = dto.tagName,
                        versionName = dto.tagName.removePrefix("v"),
                        releaseNotes = dto.body.ifBlank { "Performance improvements and bug fixes." },
                        apkDownloadUrl = apkAsset?.downloadUrl,
                        apkAssetName = apkAsset?.name,
                        apkSizeBytes = apkAsset?.size ?: 0L,
                        htmlUrl = dto.htmlUrl,
                        publishedAt = dto.publishedAt,
                    )
                }
            }
        }

        result.fold(
            onSuccess = { release ->
                if (release == null || !SemVer.isNewer(release.tagName, currentVersion)) {
                    _state.value = if (manual) AppUpdateState.UpToDate(currentVersion) else AppUpdateState.Idle
                } else if (!manual && release.tagName == dismissedTag) {
                    _state.value = AppUpdateState.Idle
                } else {
                    _state.value = AppUpdateState.Available(release)
                }
            },
            onFailure = { err ->
                _state.value = if (manual) {
                    AppUpdateState.Error(err.message ?: "Unable to check GitHub Releases")
                } else {
                    AppUpdateState.Idle
                }
            },
        )
    }

    suspend fun downloadAndInstall(release: AppReleaseInfo) {
        val downloadUrl = release.apkDownloadUrl
        if (downloadUrl.isNullOrBlank()) {
            _state.value = AppUpdateState.Error("No APK asset attached to ${release.tagName}")
            return
        }

        _state.value = AppUpdateState.Downloading(release, 0f, 0L, release.apkSizeBytes)

        val downloadResult = withContext(Dispatchers.IO) {
            runCatching {
                val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
                updatesDir.listFiles()?.forEach { it.delete() }
                val safeFileName = (release.apkAssetName ?: "CloudGamingHub-${release.tagName}.apk")
                    .replace(Regex("""[^A-Za-z0-9._-]"""), "_")
                val targetFile = File(updatesDir, safeFileName)

                val request = Request.Builder()
                    .url(downloadUrl)
                    .header("User-Agent", "CloudGamingHub-Android/${BuildConfig.VERSION_NAME}")
                    .build()

                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) error("Download failed: HTTP ${response.code}")
                    val body = response.body ?: error("Empty download response")
                    val total = body.contentLength().takeIf { it > 0 } ?: release.apkSizeBytes
                    var bytesRead = 0L
                    val buffer = ByteArray(16 * 1024)

                    body.byteStream().use { input ->
                        FileOutputStream(targetFile).use { output ->
                            while (true) {
                                val count = input.read(buffer)
                                if (count == -1) break
                                output.write(buffer, 0, count)
                                bytesRead += count
                                val progress = if (total > 0) (bytesRead.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                                _state.value = AppUpdateState.Downloading(release, progress, bytesRead, total)
                            }
                        }
                    }
                }
                if (targetFile.length() == 0L) error("Downloaded APK file is empty")
                targetFile.absolutePath
            }
        }

        downloadResult.fold(
            onSuccess = { path ->
                if (!context.packageManager.canRequestPackageInstalls()) {
                    _state.value = AppUpdateState.NeedsInstallPermission(release, path)
                } else {
                    _state.value = AppUpdateState.ReadyToInstall(release, path)
                    triggerApkInstall(path)
                }
            },
            onFailure = { err ->
                _state.value = AppUpdateState.Error(err.message ?: "APK download failed")
            },
        )
    }

    fun triggerApkInstall(apkPath: String) {
        val file = File(apkPath)
        if (!file.exists()) {
            _state.value = AppUpdateState.Error("Update APK file not found.")
            return
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openInstallPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun dismiss() {
        _state.value = AppUpdateState.Idle
    }
}
