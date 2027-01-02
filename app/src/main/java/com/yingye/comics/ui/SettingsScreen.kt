package com.yingye.comics.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.yingye.comics.data.CacheUsage
import com.yingye.comics.data.KIND_LOCAL_FILES
import com.yingye.comics.data.LibraryDirectory
import com.yingye.comics.data.LibraryRepository
import com.yingye.comics.data.PageTransition
import com.yingye.comics.data.ReaderSettingsStore
import com.yingye.comics.data.formatBytes
import com.yingye.comics.data.SmbBrowser
import com.yingye.comics.data.SmbConnectionConfig
import com.yingye.comics.data.SmbDefaults
import com.yingye.comics.data.SmbPaths
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 设置页（v0.4.0 首先加入两项，与原版设置的结构对应）：
 *  1. 漫画目录：管理已导入目录 —— 编辑（改名；SMB 可改服务器/目录/账号并验证）、同步（重新校验可访问并刷新封面）、删除；
 *  2. 动画：翻页过渡效果（无-直接翻页 / 滑动 / 淡入淡出 / 立方体 / 卡片翻转 / 缩放），持久化到阅读设置。
 */
@Composable
fun SettingsScreen(
    directories: List<LibraryDirectory>,
    repo: LibraryRepository,
    onBack: () -> Unit,
    onDirectoriesChanged: (List<LibraryDirectory>) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val store = remember { ReaderSettingsStore(context.applicationContext) }
    var readerSettings by remember { mutableStateOf(store.load()) }
    var editDir by remember { mutableStateOf<LibraryDirectory?>(null) }
    var deleteDir by remember { mutableStateOf<LibraryDirectory?>(null) }
    var busyLabel by remember { mutableStateOf<String?>(null) }
    var cacheUsage by remember { mutableStateOf<CacheUsage?>(null) }
    var cacheWorking by remember { mutableStateOf(false) }
    var downloadTarget by remember { mutableStateOf(repo.getDownloadTarget()) }

    val downloadFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            val target = repo.setDownloadTarget(uri)
            downloadTarget = target
            scope.launch { snackbar.showSnackbar("默认下载路径已设为「${target.name}」") }
        }
    }

    LaunchedEffect(Unit) {
        // 进入设置页先按自动上限裁剪一次并统计占用（也可把 15GB 级旧缓存一次性压回上限内）
        runCatching { cacheUsage = repo.pruneCaches() }
    }

    fun message(text: String) {
        scope.launch { snackbar.showSnackbar(text) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { inner ->
        Box(modifier = Modifier.fillMaxSize().padding(inner)) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回书架", tint = MaterialTheme.colorScheme.onBackground)
                    }
                    Text("设置", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                }
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp).padding(bottom = 28.dp),
                ) {
                    Text("漫画目录", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "管理已导入的本地与 SMB 目录：编辑名称或连接信息、同步刷新目录、删除目录引用（不会删除原始文件）。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    if (directories.isEmpty()) {
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "还没有导入任何目录。返回书架，点击「导入漫画」添加本地文件夹、漫画压缩包（ZIP/CBZ、RAR/CBR、7z/CB7、TAR/CBT）或 SMB 目录。",
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        directories.forEach { dir ->
                            DirectoryManageRow(
                                dir = dir,
                                onEdit = { editDir = dir },
                                onSync = {
                                    scope.launch {
                                        busyLabel = "正在同步「${dir.name}」…"
                                        val result = repo.syncDirectory(dir)
                                        busyLabel = null
                                        onDirectoriesChanged(repo.loadDirectories())
                                        message(result.getOrElse { "同步失败：${it.message ?: it.javaClass.simpleName}" })
                                    }
                                },
                                onDelete = { deleteDir = dir },
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(16.dp))

                    Text("动画", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "翻页过渡动画（参考原版 Page transitions）。点击翻页等翻页操作会播放所选过渡；选择「无（直接翻页）」时不播放任何过渡动画、立即切换页面。手动滑动翻页始终跟随手指。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    PageTransition.entries.forEach { tr ->
                        val selected = readerSettings.pageTransition == tr
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .selectable(selected = selected, onClick = {
                                    val ns = readerSettings.copy(pageTransition = tr)
                                    readerSettings = ns
                                    store.save(ns)
                                })
                                .padding(vertical = 9.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(tr.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(tr.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(14.dp))
                    Text("下载", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("默认下载路径", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.height(2.dp))
                                // 展示完整路径（如 /storage/emulated/0/Download/ManXia），而不是仅显示最后一级目录名
                                Text(
                                    downloadTarget?.fullPath ?: "未设置",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (downloadTarget == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                    maxLines = 3,
                                    softWrap = true,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            OutlinedButton(onClick = { downloadFolderLauncher.launch(null) }) {
                                Text(if (downloadTarget == null) "选择文件夹" else "更改")
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "其它阅读偏好见阅读器的「翻页设置」，自动保存。",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(14.dp))
                    Text("存储与缓存", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    var coverEdgeMenuOpen by remember { mutableStateOf(false) }
                    var coverEdge by remember { mutableStateOf(repo.currentCoverEdge()) }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("封面分辨率", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Box {
                            OutlinedButton(onClick = { coverEdgeMenuOpen = true }, enabled = !cacheWorking) {
                                Text("${coverEdge}px")
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "选择封面分辨率", modifier = Modifier.size(18.dp))
                            }
                            DropdownMenu(expanded = coverEdgeMenuOpen, onDismissRequest = { coverEdgeMenuOpen = false }) {
                                LibraryRepository.COVER_EDGE_OPTIONS.forEach { edge ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                RadioButton(selected = coverEdge == edge, onClick = null)
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (edge == LibraryRepository.DEFAULT_COVER_EDGE) "${edge}px（默认）" else "${edge}px")
                                            }
                                        },
                                        onClick = {
                                            coverEdgeMenuOpen = false
                                            if (edge != coverEdge) {
                                                repo.setCoverEdge(edge)
                                                coverEdge = edge
                                                message("封面分辨率已设为 ${edge}px，旧尺寸封面缓存已清理")
                                                // 旧尺寸封面磁盘缓存已清空；异步刷新缓存占用统计，避免仍显示切换前的旧数值
                                                scope.launch {
                                                    runCatching { repo.pruneCaches() }.getOrNull()?.let { cacheUsage = it }
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "封面最长边按所选像素等比缩放（不放大原图）；数值越高越清晰，但单张封面占用的内存和缓存空间也越大。修改后立即清理旧尺寸封面缓存，返回页面后按新设置重新生成显示。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    var capacityMenuOpen by remember { mutableStateOf(false) }
                    val maxCacheBytes = remember(cacheUsage) { repo.getMaxCacheBytes() }
                    val maxCacheGb = remember(cacheUsage) { (maxCacheBytes / (1024L * 1024L * 1024L)).toInt() }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("最大缓存容量", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Box {
                            OutlinedButton(onClick = { capacityMenuOpen = true }, enabled = !cacheWorking) {
                                Text("$maxCacheGb GB")
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "选择最大缓存容量", modifier = Modifier.size(18.dp))
                            }
                            DropdownMenu(expanded = capacityMenuOpen, onDismissRequest = { capacityMenuOpen = false }) {
                                LibraryRepository.CACHE_CAPACITY_OPTIONS_GB.forEach { gb ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                RadioButton(selected = maxCacheGb == gb, onClick = null)
                                                Spacer(Modifier.width(4.dp))
                                                Text("$gb GB")
                                            }
                                        },
                                        onClick = {
                                            capacityMenuOpen = false
                                            if (!cacheWorking) {
                                                cacheWorking = true
                                                scope.launch {
                                                    cacheUsage = repo.setMaxCacheBytes(gb.toLong() * 1024L * 1024L * 1024L)
                                                    cacheWorking = false
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    val usage = cacheUsage
                    Text(
                        if (usage == null) "当前缓存：正在统计…"
                        else "当前缓存 ${formatBytes(usage.cleanableBytes)}（SMB 页面 ${formatBytes(usage.smbPagesBytes)} · 本地副本 ${formatBytes(usage.localBooksBytes + usage.legacyBooksBytes)}）\n封面缩略图 ${formatBytes(usage.coversBytes)}（${coverEdge}px 压缩小图，不清理）",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (!cacheWorking) {
                                cacheWorking = true
                                scope.launch {
                                    cacheUsage = repo.clearAllCaches()
                                    cacheWorking = false
                                    message("已清理缓存，封面与原始漫画不受影响")
                                }
                            }
                        },
                        enabled = !cacheWorking && (usage == null || usage.cleanableBytes > 0L),
                    ) { Text(if (cacheWorking) "处理中…" else "清理缓存") }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "清理只影响 SMB 页面与本地副本；封面小图不清理。超出上限时自动清理最久未使用的缓存。",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(16.dp))
                    AboutSection()
                }
            }
            busyLabel?.let { BusyOverlay(it) }
        }
    }

    editDir?.let { dir ->
        EditDirectoryDialog(
            dir = dir,
            repo = repo,
            onDismiss = { editDir = null },
            onSaved = { list, msg ->
                editDir = null
                onDirectoriesChanged(list)
                message(msg)
            },
        )
    }
    deleteDir?.let { dir ->
        AlertDialog(
            onDismissRequest = { deleteDir = null },
            title = { Text("删除目录？") },
            text = { Text("将从书架移除「${dir.name}」及其目录入口。不会删除手机或电脑上的原始文件。") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        val updated = withContext(Dispatchers.IO) { repo.removeDirectory(dir.id) }
                        deleteDir = null
                        onDirectoriesChanged(updated)
                        message("已删除目录「${dir.name}」")
                    }
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteDir = null }) { Text("取消") } },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }
}

@Composable
private fun CacheLine(label: String, bytes: Long) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(formatBytes(bytes), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun DirectoryManageRow(dir: LibraryDirectory, onEdit: () -> Unit, onSync: () -> Unit, onDelete: () -> Unit) {
    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (dir.isSmb) Icons.Rounded.Lan else Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(dir.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                val sub = when {
                    dir.isSmb -> "SMB 2/3 · \\\\${dir.smbHost ?: SmbDefaults.HOST}\\${dir.smbShare ?: SmbDefaults.SHARE}" + (dir.smbDir ?: "").replace('\\', '/').takeIf { it.isNotEmpty() }?.let { "/$it" }.orEmpty()
                    dir.kind == KIND_LOCAL_FILES -> "本地 · 已选 ${dir.files.size} 个漫画文件"
                    else -> "本地目录"
                }
                Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.Edit, contentDescription = "编辑目录 ${dir.name}", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onSync, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.Sync, contentDescription = "同步目录 ${dir.name}", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除目录 ${dir.name}", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** 编辑目录：本地只改显示名；SMB 可修改地址/目录/用户名/密码，保存前重新连接验证。 */
@Composable
private fun EditDirectoryDialog(
    dir: LibraryDirectory,
    repo: LibraryRepository,
    onDismiss: () -> Unit,
    onSaved: (List<LibraryDirectory>, String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf(dir.name) }
    var host by rememberSaveable { mutableStateOf(dir.smbHost ?: SmbDefaults.HOST) }
    var share by rememberSaveable { mutableStateOf(dir.smbShare ?: SmbDefaults.SHARE) }
    var directory by rememberSaveable { mutableStateOf(dir.smbDir ?: "") }
    var username by rememberSaveable { mutableStateOf(dir.smbUser ?: "") }
    var password by remember { mutableStateOf(dir.smbPassword ?: "") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val isSmb = dir.isSmb

    fun save() {
        error = null
        val displayName = name.trim()
        if (displayName.isEmpty()) {
            error = "名称不能为空"
            return
        }
        busy = true
        scope.launch {
            val result = runCatching {
                if (isSmb) {
                    val h = host.trim()
                    if (h.isEmpty()) error("服务器地址不能为空")
                    val shareInput = share.trim()
                    if (shareInput.isEmpty()) error("共享盘符/共享名不能为空，例如 E 或 F")
                    val resolved = SmbPaths.resolve(shareInput, directory)
                    val cfg = SmbConnectionConfig(
                        host = h,
                        port = dir.smbPort,
                        share = resolved.share,
                        username = username.trim(),
                        password = password,
                        domain = "",
                    )
                    withContext(Dispatchers.IO) { SmbBrowser.list(cfg, resolved.directory) }
                    val updated = dir.copy(
                        name = displayName,
                        smbHost = h,
                        smbShare = resolved.share,
                        smbDir = resolved.directory,
                        smbUser = username.trim(),
                        smbPassword = password,
                    )
                    val list = repo.updateDirectory(updated)
                    list to "已保存对「$displayName」的修改"
                } else {
                    val updated = dir.copy(name = displayName)
                    val list = repo.updateDirectory(updated)
                    list to "已重命名目录为「$displayName」"
                }
            }
            busy = false
            result.onSuccess { (list, msg) -> onSaved(list, msg) }.onFailure { e ->
                error = "保存失败：${e.message ?: e.javaClass.simpleName}"
            }
        }
    }

    Dialog(onDismissRequest = { if (!busy) onDismiss() }) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, tonalElevation = 6.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 20.dp)) {
                Text("编辑目录", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("显示名称") },
                    singleLine = true,
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (isSmb) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        label = { Text("服务器地址") },
                        singleLine = true,
                        enabled = !busy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = share,
                        onValueChange = { newShare ->
                            if (!newShare.trim().equals(share.trim(), ignoreCase = true)) {
                                // 切换共享盘符/共享名后自动清空目录（不同共享的目录结构不同）
                                directory = ""
                            }
                            share = newShare
                        },
                        label = { Text("共享盘符 / 共享名") },
                        placeholder = { Text("如 E、F 或自定义共享名") },
                        singleLine = true,
                        enabled = !busy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = directory,
                        onValueChange = { directory = it },
                        label = { Text("目录") },
                        placeholder = { Text("共享内的相对文件夹，可留空") },
                        singleLine = true,
                        enabled = !busy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("用户名") },
                        singleLine = true,
                        enabled = !busy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("密码") },
                        singleLine = true,
                        enabled = !busy,
                        shape = RoundedCornerShape(14.dp),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "保存时会重新连接并验证。共享改为 E、F 等盘符后，可在目录选择器中浏览对应磁盘。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (dir.kind == KIND_LOCAL_FILES)
                            "这是多选的本地漫画文件组，仅可修改显示名称；文件访问权限由系统 SAF 授予。"
                        else
                            "本地文件夹的路径由系统 SAF 授权决定；如需换文件夹，请删除本目录后重新导入。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                error?.let { m ->
                    Spacer(Modifier.height(10.dp))
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(m, modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss, enabled = !busy) { Text("取消") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { save() }, enabled = !busy) { Text("保存") }
                }
            }
        }
    }
    if (busy) BusyOverlay("正在验证并保存…")
}
