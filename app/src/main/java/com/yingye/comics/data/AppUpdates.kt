package com.yingye.comics.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** 应用的 GitHub 页面地址。 */
object AppGitHubLinks {
    const val REPOSITORY = "https://github.com/TomoyoIsPower/yingye"
    const val ISSUES = "$REPOSITORY/issues"
    const val RELEASES = "$REPOSITORY/releases"
}

/** GitHub Release 中的单个资源。 */
data class UpdateAsset(
    val name: String,
    val url: String,
    val size: Long,
    val sha256: String? = null,
)

/** 已解析的 GitHub 最新正式版本。 */
data class UpdateRelease(
    val version: String,
    val tag: String,
    val title: String,
    val notes: String,
    val pageUrl: String,
    val apkUrl: String,
    val apkName: String,
    val apkSize: Long,
    val apkSha256: String? = null,
)

/** 「关于」与更新提示的界面状态。 */
data class AppUpdateState(
    val checking: Boolean = false,
    val downloading: Boolean = false,
    val progress: Float = 0f,
    val release: UpdateRelease? = null,
    val available: Boolean = false,
    val readyApkPath: String? = null,
    val readyVersion: String? = null,
    val message: String? = null,
    val error: Boolean = false,
    val showAvailableDialog: Boolean = false,
    val showInstallDialog: Boolean = false,
)

/** 可脱离 Android 运行、由单元测试覆盖的更新逻辑。 */
internal object AppUpdateLogic {
    fun versionParts(version: String): List<Int>? {
        val cleaned = version.trim()
            .removePrefix("v").removePrefix("V")
            .substringBefore('-').substringBefore('+').substringBefore(' ')
            .trim()
        if (cleaned.isEmpty()) return null
        val parts = cleaned.split('.').map { part -> part.toIntOrNull() ?: return null }
        return parts.takeIf { it.isNotEmpty() }
    }

    fun isNewerVersion(candidate: String, current: String): Boolean {
        val remote = versionParts(candidate) ?: return false
        val local = versionParts(current) ?: return false
        val count = maxOf(remote.size, local.size)
        for (i in 0 until count) {
            val r = remote.getOrElse(i) { 0 }
            val l = local.getOrElse(i) { 0 }
            if (r != l) return r > l
        }
        return false
    }

    fun chooseApkAsset(assets: List<UpdateAsset>, version: String): UpdateAsset? {
        val apks = assets.filter {
            it.name.endsWith(".apk", ignoreCase = true) && it.url.startsWith("https://", ignoreCase = true)
        }
        if (apks.isEmpty()) return null
        val preferred = "YingYe-$version.apk"
        return apks.firstOrNull { it.name.equals(preferred, ignoreCase = true) }
            ?: apks.firstOrNull { it.name.contains(version, ignoreCase = true) }
            ?: apks.first()
    }

    fun safeVersionForFile(version: String): String =
        version.trim().replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "latest" }

    fun releaseNotesPreview(notes: String, maxChars: Int = 900): String {
        val cleaned = notes.replace("\r\n", "\n").lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("![") }
            .joinToString("\n")
        return if (cleaned.length <= maxChars) cleaned else cleaned.take(maxChars).trimEnd() + "…"
    }
}

private const val UPDATE_PREFS = "yingye_update_prefs"
private const val KEY_AUTO_CHECK = "auto_check_enabled"
private const val LATEST_RELEASE_API = "https://api.github.com/repos/TomoyoIsPower/yingye/releases/latest"

/**
 * 应用更新管理器：检查 GitHub Latest Release → 下载 APK → 系统安装确认。
 *
 * 安全约束：
 *  - 只接受 GitHub API 返回的非 draft / 非 prerelease 正式 Release；
 *  - 只使用 https 的 APK 资源地址，并按 Release 资源大小、可选的 sha256 digest 与 ZIP 文件头校验；
 *  - 安装包保存到应用私有目录，通过 FileProvider 临时授权系统安装器读取；
 *  - 安装需要用户在系统设置中允许「安装未知应用」，授权返回后自动继续。
 */
object AppUpdateManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(AppUpdateState())
    val state: StateFlow<AppUpdateState> = _state.asStateFlow()
    private var downloadJob: Job? = null
    private var pendingInstallPath: String? = null

    fun isAutoCheckEnabled(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_CHECK, false)

    fun setAutoCheckEnabled(context: Context, enabled: Boolean) {
        context.applicationContext.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_AUTO_CHECK, enabled).apply()
    }

    /** 当前版本名与 versionCode，供「关于」栏显示。 */
    fun currentVersionInfo(context: Context): Pair<String, Long> = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        (info.versionName ?: "").ifBlank { "?" } to PackageInfoCompat.getLongVersionCode(info)
    }.getOrDefault("?" to 0L)

    /** 每次打开软件时调用：仅当用户开启自动检查时执行（发现更新直接下载，完成后提示安装）。 */
    fun onAppLaunch(context: Context) {
        val app = context.applicationContext
        if (isAutoCheckEnabled(app)) checkForUpdate(app, manual = false)
    }

    /** 检查最新版本；manual=true 时发现更新会弹说明对话框，manual=false（自动检查）则直接下载。 */
    fun checkForUpdate(context: Context, manual: Boolean) {
        val app = context.applicationContext
        val snapshot = _state.value
        if (snapshot.checking || snapshot.downloading) return
        if (!manual && !isAutoCheckEnabled(app)) return
        _state.update {
            it.copy(
                checking = true,
                message = null,
                error = false,
                showAvailableDialog = false,
            )
        }
        scope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { fetchLatestRelease(app) } }
            val release = result.getOrNull()
            if (release == null) {
                val reason = result.exceptionOrNull()?.let { friendlyError(it) } ?: "未知错误"
                _state.update {
                    it.copy(
                        checking = false,
                        error = true,
                        message = "检查更新失败：$reason",
                    )
                }
                return@launch
            }
            val current = currentVersionInfo(app).first
            if (!AppUpdateLogic.isNewerVersion(release.version, current)) {
                _state.update {
                    it.copy(
                        checking = false,
                        available = false,
                        release = null,
                        readyApkPath = null,
                        readyVersion = null,
                        message = "已是最新版本（v$current）",
                        error = false,
                        showAvailableDialog = false,
                    )
                }
                return@launch
            }
            val apk = updateApkFile(app, release.version)
            if (isCompleteApk(apk, release)) {
                _state.update {
                    it.copy(
                        checking = false,
                        available = true,
                        release = release,
                        readyApkPath = apk.absolutePath,
                        readyVersion = release.version,
                        message = null,
                        error = false,
                        showAvailableDialog = false,
                        showInstallDialog = true,
                    )
                }
            } else if (manual) {
                _state.update {
                    it.copy(
                        checking = false,
                        available = true,
                        release = release,
                        readyApkPath = null,
                        readyVersion = null,
                        message = null,
                        error = false,
                        showAvailableDialog = true,
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        checking = false,
                        available = true,
                        release = release,
                        readyApkPath = null,
                        readyVersion = null,
                        message = null,
                        error = false,
                    )
                }
                startDownloadInternal(app, release)
            }
        }
    }

    /** 用户点击「下载更新」或「重试下载」。 */
    fun startDownload(context: Context) {
        val app = context.applicationContext
        val snapshot = _state.value
        if (snapshot.checking || snapshot.downloading) return
        val release = snapshot.release ?: return
        if (!snapshot.available) return
        _state.update { it.copy(showAvailableDialog = false) }
        startDownloadInternal(app, release)
    }

    private fun startDownloadInternal(app: Context, release: UpdateRelease) {
        if (downloadJob?.isActive == true) return
        val target = updateApkFile(app, release.version)
        _state.update {
            it.copy(
                downloading = true,
                progress = 0f,
                error = false,
                message = null,
                readyApkPath = null,
                readyVersion = null,
                available = true,
                release = release,
                showAvailableDialog = false,
                showInstallDialog = false,
            )
        }
        downloadJob = scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    downloadApkToFile(release.apkUrl, target, release.apkSize, release.apkSha256) { downloaded, total ->
                        val fraction =
                            if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                        _state.update { it.copy(progress = fraction) }
                    }
                }
            }
            result.fold(
                onSuccess = {
                    if (isCompleteApk(target, release)) {
                        _state.update {
                            it.copy(
                                downloading = false,
                                progress = 1f,
                                available = true,
                                release = release,
                                readyApkPath = target.absolutePath,
                                readyVersion = release.version,
                                message = null,
                                error = false,
                                showInstallDialog = true,
                            )
                        }
                    } else {
                        target.delete()
                        _state.update {
                            it.copy(
                                downloading = false,
                                progress = 0f,
                                error = true,
                                message = "下载更新失败：安装包校验未通过",
                            )
                        }
                    }
                },
                onFailure = { t ->
                    target.delete()
                    _state.update {
                        it.copy(
                            downloading = false,
                            progress = 0f,
                            error = true,
                            message = "下载更新失败：${friendlyError(t)}",
                        )
                    }
                },
            )
        }
    }

    fun dismissAvailableDialog() {
        _state.update { it.copy(showAvailableDialog = false) }
    }

    fun dismissInstallDialog() {
        pendingInstallPath = null
        _state.update { it.copy(showInstallDialog = false) }
    }

    /** 点击「立即安装」：无「安装未知应用」权限时先跳转系统授权页，返回后自动继续。 */
    fun installApk(context: Context) {
        val app = context.applicationContext
        val path = _state.value.readyApkPath ?: return
        val file = File(path)
        if (!file.isFile) {
            _state.update { it.copy(error = true, message = "更新安装包不存在，请重新检查更新") }
            return
        }
        if (!app.packageManager.canRequestPackageInstalls()) {
            pendingInstallPath = file.absolutePath
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${app.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                app.startActivity(intent)
                Toast.makeText(app, "请允许「萤页」安装未知应用，返回后将自动继续安装", Toast.LENGTH_LONG).show()
            } catch (t: Throwable) {
                pendingInstallPath = null
                _state.update { it.copy(error = true, message = "无法打开安装权限设置：${friendlyError(t)}") }
            }
            return
        }
        launchInstaller(app, file)
    }

    /** 由 MainActivity.onResume 调用：用户从系统授权页返回后自动调起安装。 */
    fun onActivityResume(context: Context) {
        val app = context.applicationContext
        val path = pendingInstallPath ?: return
        if (!app.packageManager.canRequestPackageInstalls()) return
        val file = File(path)
        pendingInstallPath = null
        if (file.isFile) launchInstaller(app, file)
    }

    private fun launchInstaller(app: Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                clipData = ClipData.newRawUri("update", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            app.startActivity(intent)
            _state.update { it.copy(showInstallDialog = false, error = false) }
        } catch (t: Throwable) {
            _state.update {
                it.copy(
                    error = true,
                    message = "无法启动安装：${friendlyError(t)}",
                    showInstallDialog = true,
                )
            }
        }
    }

    private fun fetchLatestRelease(context: Context): UpdateRelease {
        val connection = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "YingYe-Android/${currentVersionInfo(context).first}")
        }
        try {
            val code = connection.responseCode
            if (code == 403 || code == 429) throw IOException("GitHub 访问频率受限，请稍后再试")
            if (code == 404) throw IOException("未找到可用的正式版本")
            if (code !in 200..299) throw IOException("HTTP $code")
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return parseLatestRelease(body) ?: throw IOException("未找到可用的正式版本或 APK 安装包")
        } finally {
            connection.disconnect()
        }
    }

    internal fun parseLatestRelease(json: String): UpdateRelease? {
        val obj = JSONObject(json)
        if (obj.optBoolean("draft", false) || obj.optBoolean("prerelease", false)) return null
        val tag = obj.optString("tag_name").trim()
        if (tag.isBlank()) return null
        val version = tag.removePrefix("v").removePrefix("V").trim()
        if (version.isBlank()) return null
        val array = obj.optJSONArray("assets") ?: JSONArray()
        val assets = ArrayList<UpdateAsset>(array.length())
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val digest = item.optString("digest").trim()
            val sha256 = digest
                .takeIf { it.startsWith("sha256:", ignoreCase = true) }
                ?.substringAfter(':')?.trim()?.lowercase()?.takeIf { it.length == 64 }
            assets.add(
                UpdateAsset(
                    name = item.optString("name"),
                    url = item.optString("browser_download_url"),
                    size = item.optLong("size", 0L),
                    sha256 = sha256,
                )
            )
        }
        val asset = AppUpdateLogic.chooseApkAsset(assets, version) ?: return null
        return UpdateRelease(
            version = version,
            tag = tag,
            title = obj.optString("name").ifBlank { "萤页 $version" },
            notes = obj.optString("body"),
            pageUrl = obj.optString("html_url"),
            apkUrl = asset.url,
            apkName = asset.name,
            apkSize = asset.size,
            apkSha256 = asset.sha256,
        )
    }

    private fun updateApkFile(app: Context, version: String): File {
        val dir = File(app.filesDir, "updates").apply { mkdirs() }
        return File(dir, "YingYe-${AppUpdateLogic.safeVersionForFile(version)}.apk")
    }

    private fun isCompleteApk(file: File, release: UpdateRelease): Boolean {
        if (!file.isFile || file.length() <= 0L) return false
        if (release.apkSize > 0L && file.length() != release.apkSize) return false
        if (!hasZipMagic(file)) return false
        val expectedSha = release.apkSha256
        if (!expectedSha.isNullOrBlank()) {
            val actual = runCatching { sha256Hex(file) }.getOrNull() ?: return false
            if (!actual.equals(expectedSha, ignoreCase = true)) return false
        }
        return true
    }

    private fun hasZipMagic(file: File): Boolean = runCatching {
        file.inputStream().use { input ->
            val header = ByteArray(2)
            input.read(header) == 2 && header[0] == 'P'.code.toByte() && header[1] == 'K'.code.toByte()
        }
    }.getOrDefault(false)

    private fun friendlyError(t: Throwable): String {
        val raw = t.message?.trim().orEmpty()
        return when {
            raw.contains("timed out", ignoreCase = true) -> "网络连接超时，请稍后重试"
            t is java.net.UnknownHostException -> "无法连接 GitHub，请检查网络"
            raw.contains("failed to connect", ignoreCase = true) || raw.contains("Unable to resolve host", ignoreCase = true) ->
                "无法连接 GitHub，请检查网络"
            raw.isNotEmpty() -> raw.take(160)
            else -> t.javaClass.simpleName
        }
    }
}

private fun sha256Hex(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            digest.update(buffer, 0, read)
        }
    }
    return digest.digest().joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }
}

/**
 * 下载 Release APK 到应用私有目录：先写 .part 临时文件，校验大小、SHA-256 与 ZIP/APK 魔数后再替换目标文件。
 * 仅在调用方已确认 URL 来自官方 GitHub Release 的 https 资源时使用。
 */
internal fun downloadApkToFile(
    url: String,
    target: File,
    expectedBytes: Long,
    expectedSha256: String? = null,
    onProgress: (downloaded: Long, total: Long) -> Unit,
) {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 15_000
        readTimeout = 30_000
        instanceFollowRedirects = true
        setRequestProperty("Accept", "application/octet-stream")
        setRequestProperty("User-Agent", "YingYe-Android-Update")
    }
    var part: File? = null
    try {
        val code = connection.responseCode
        if (code !in 200..299) throw IOException("HTTP $code")
        val total = when {
            connection.contentLengthLong > 0L -> connection.contentLengthLong
            expectedBytes > 0L -> expectedBytes
            else -> 0L
        }
        val dir = target.parentFile ?: throw IOException("更新缓存目录不可用")
        if (!dir.exists()) dir.mkdirs()
        val temp = File(dir, target.name + ".part")
        part = temp
        if (temp.exists()) temp.delete()
        var downloaded = 0L
        var lastReported = 0L
        connection.inputStream.use { input ->
            FileOutputStream(temp).use { output ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    output.write(buffer, 0, read)
                    downloaded += read
                    if (downloaded - lastReported >= 256 * 1024 || (total > 0L && downloaded >= total)) {
                        lastReported = downloaded
                        onProgress(downloaded, total)
                    }
                }
            }
        }
        onProgress(downloaded, total)
        if (expectedBytes > 0L && downloaded != expectedBytes) {
            throw IOException("安装包大小不一致（$downloaded/$expectedBytes 字节）")
        }
        if (total > 0L && downloaded != total) {
            throw IOException("下载不完整（$downloaded/$total 字节）")
        }
        val header = ByteArray(2)
        val headerRead = temp.inputStream().use { it.read(header) }
        if (headerRead != 2 || header[0] != 'P'.code.toByte() || header[1] != 'K'.code.toByte()) {
            throw IOException("下载的文件不是有效的 APK")
        }
        if (!expectedSha256.isNullOrBlank()) {
            val actual = sha256Hex(temp)
            if (!actual.equals(expectedSha256, ignoreCase = true)) {
                throw IOException("安装包校验失败（SHA-256 不一致）")
            }
        }
        if (target.exists()) target.delete()
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
        part = null
        onProgress(downloaded, downloaded)
    } catch (t: Throwable) {
        part?.delete()
        throw t
    } finally {
        connection.disconnect()
    }
}
