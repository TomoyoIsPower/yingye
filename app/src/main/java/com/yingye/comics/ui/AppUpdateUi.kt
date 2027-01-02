package com.yingye.comics.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yingye.comics.data.AppGitHubLinks
import com.yingye.comics.data.AppUpdateLogic
import com.yingye.comics.data.AppUpdateManager
import com.yingye.comics.data.AppUpdateState
import com.yingye.comics.data.formatBytes

/**
 * 设置页底部「关于」区块：当前版本、自动检查更新开关、立即检查及状态/进度，
 * 最下方是 GitHub 的源代码、问题反馈、版本发布三个超链接按钮。
 */
@Composable
fun AboutSection() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val state by AppUpdateManager.state.collectAsState()
    val versionInfo = remember { AppUpdateManager.currentVersionInfo(appContext) }
    var autoCheck by remember { mutableStateOf(AppUpdateManager.isAutoCheckEnabled(appContext)) }
    val currentVersion = versionInfo.first

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            Toast.makeText(context, "无法打开链接，请检查是否安装了浏览器", Toast.LENGTH_SHORT).show()
        }
    }

    Text("关于", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(8.dp))
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("萤页 YingYe", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(2.dp))
            Text("当前版本 v$currentVersion", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("自动检查更新", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "每次启动时从 GitHub 检查最新版本并自动下载安装包；下载完成后提示是否安装。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = autoCheck,
                    onCheckedChange = { checked ->
                        autoCheck = checked
                        AppUpdateManager.setAutoCheckEnabled(appContext, checked)
                        if (checked) AppUpdateManager.checkForUpdate(appContext, manual = false)
                    },
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { AppUpdateManager.checkForUpdate(appContext, manual = true) },
                enabled = !state.checking && !state.downloading,
            ) {
                if (state.checking || state.downloading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.size(8.dp))
                }
                Text(if (state.checking) "检查中…" else if (state.downloading) "下载中…" else "立即检查")
            }
            UpdateStatus(
                state = state,
                currentVersion = currentVersion,
                onDownload = { AppUpdateManager.startDownload(appContext) },
                onInstall = { AppUpdateManager.installApk(appContext) },
            )
        }
    }
    Spacer(Modifier.height(16.dp))
    Text("GitHub", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(4.dp))
    Text("在浏览器中打开萤页的 GitHub 页面。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = { openUrl(AppGitHubLinks.REPOSITORY) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
        ) { Text("源代码", maxLines = 1, softWrap = false) }
        OutlinedButton(
            onClick = { openUrl(AppGitHubLinks.ISSUES) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
        ) { Text("问题反馈", maxLines = 1, softWrap = false) }
        OutlinedButton(
            onClick = { openUrl(AppGitHubLinks.RELEASES) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
        ) { Text("版本发布", maxLines = 1, softWrap = false) }
    }
}

@Composable
private fun UpdateStatus(
    state: AppUpdateState,
    currentVersion: String,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
) {
    val release = state.release
    when {
        state.checking -> {
            Spacer(Modifier.height(8.dp))
            Text("正在检查更新…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        state.downloading -> {
            Spacer(Modifier.height(10.dp))
            val progress = state.progress.coerceIn(0f, 1f)
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Text(
                "正在下载新版本 v${release?.version.orEmpty()}… ${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        state.readyApkPath != null -> {
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "新版本 v${state.readyVersion ?: release?.version.orEmpty()} 已下载完成，可立即安装。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.size(8.dp))
                OutlinedButton(onClick = onInstall, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                    Text("立即安装")
                }
            }
            if (state.error && !state.message.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(state.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }

        state.available && release != null -> {
            Spacer(Modifier.height(8.dp))
            val failed = state.error && !state.message.isNullOrBlank()
            Text(
                if (failed) state.message.orEmpty() else "发现新版本 v${release.version}（当前 v$currentVersion）",
                style = MaterialTheme.typography.bodySmall,
                color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(6.dp))
            Button(onClick = onDownload) { Text(if (failed) "重试下载" else "下载更新") }
        }

        !state.message.isNullOrBlank() -> {
            Spacer(Modifier.height(8.dp))
            Text(
                state.message,
                style = MaterialTheme.typography.bodySmall,
                color = if (state.error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** 全局更新对话框：发现新版本（手动检查）与下载完成后的安装确认。 */
@Composable
fun AppUpdateDialogs() {
    val context = LocalContext.current
    val state by AppUpdateManager.state.collectAsState()
    val release = state.release
    if (state.showInstallDialog && state.readyApkPath != null) {
        AlertDialog(
            onDismissRequest = { AppUpdateManager.dismissInstallDialog() },
            title = { Text("更新已下载") },
            text = { Text("萤页 v${state.readyVersion ?: release?.version.orEmpty()} 已下载完成，是否立即安装？") },
            confirmButton = { TextButton(onClick = { AppUpdateManager.installApk(context) }) { Text("立即安装") } },
            dismissButton = { TextButton(onClick = { AppUpdateManager.dismissInstallDialog() }) { Text("稍后") } },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    } else if (state.showAvailableDialog && release != null) {
        val notes = remember(release.version, release.notes) { AppUpdateLogic.releaseNotesPreview(release.notes) }
        AlertDialog(
            onDismissRequest = { AppUpdateManager.dismissAvailableDialog() },
            title = { Text("发现新版本 v${release.version}") },
            text = {
                Column(modifier = Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState())) {
                    val current = remember(context) { AppUpdateManager.currentVersionInfo(context).first }
                    val sizeText = if (release.apkSize > 0L) "（${formatBytes(release.apkSize)}）" else ""
                    Text(
                        "当前版本 v$current；新版本 v${release.version}$sizeText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (notes.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text("更新内容", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text(notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { AppUpdateManager.startDownload(context) }) { Text("下载更新") } },
            dismissButton = { TextButton(onClick = { AppUpdateManager.dismissAvailableDialog() }) { Text("稍后") } },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }
}
