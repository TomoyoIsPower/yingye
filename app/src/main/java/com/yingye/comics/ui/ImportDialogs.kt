package com.yingye.comics.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.yingye.comics.data.LibraryDirectory
import com.yingye.comics.data.LibraryRepository
import com.yingye.comics.data.SmbBrowser
import com.yingye.comics.data.SmbConnectionConfig
import com.yingye.comics.data.SmbDefaults
import com.yingye.comics.data.SmbLastConnection
import com.yingye.comics.data.SmbPaths
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 一个可点击的导入选项卡片（对话框内使用）。 */
@Composable
fun DialogOption(icon: ImageVector, title: String, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** 第一层：选择导入来源（本地 / SMB 2/3）。 */
@Composable
fun ImportSourceDialog(onDismiss: () -> Unit, onLocal: () -> Unit, onSmb: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("导入漫画") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogOption(
                    icon = Icons.Rounded.FolderZip,
                    title = "从本地导入",
                    description = "选择整个文件夹（含散图目录），或选择一个/多个漫画压缩包（ZIP/CBZ、RAR/CBR、7z/CB7、TAR/CBT）",
                    onClick = onLocal,
                )
                DialogOption(
                    icon = Icons.Rounded.Lan,
                    title = "从 SMB 2/3 导入",
                    description = "添加电脑上的 SMB 共享目录，在线阅读、边看边缓存",
                    onClick = onSmb,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )
}

/** 第二层：本地导入方式（文件夹 / 多选文件）。 */
@Composable
fun LocalImportDialog(onDismiss: () -> Unit, onPickFolder: () -> Unit, onPickFiles: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("从本地导入") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogOption(
                    icon = Icons.Rounded.FolderOpen,
                    title = "选择文件夹",
                    description = "把整个文件夹添加到书架（递归浏览其中的漫画）；不复制文件，选择后立即完成",
                    onClick = onPickFolder,
                )
                DialogOption(
                    icon = Icons.Rounded.FolderZip,
                    title = "选择漫画压缩包（可多选）",
                    description = "支持 ZIP/CBZ、RAR/CBR、7z/CB7、TAR/CBT；放成一张「已选漫画」卡片，不复制文件，立即完成",
                    onClick = onPickFiles,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )
}

/** 忙碌遮罩。 */
@Composable
fun BusyOverlay(text: String) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.38f)).clickable(enabled = false) {},
        contentAlignment = Alignment.Center,
    ) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, tonalElevation = 8.dp, shadowElevation = 8.dp) {
            Row(modifier = Modifier.padding(horizontal = 26.dp, vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                Spacer(Modifier.width(14.dp))
                Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

/**
 * SMB 2/3 导入配置窗口：
 *  - 字段：服务器地址、共享名、目录、用户名、密码；首次全部留空由用户手动填写；
 *    成功导入后记住连接信息（不含目录），下次打开自动回填主机/共享/用户名/密码，目录始终留空；
 *  - 目录里填 E:\插画-pixiv 这类带盘符的路径也会自动换算为 插画-pixiv；
 *  - 点目录输入框末尾的文件夹图标 → 弹出电脑共享目录浏览器，手动逐级选择后回填。
 */
@Composable
fun SmbImportDialog(repo: LibraryRepository, onDismiss: () -> Unit, onAdded: (LibraryDirectory) -> Unit) {
    val scope = rememberCoroutineScope()
    // 回填最近一次成功导入的连接信息；目录/路径故意不从历史恢复（始终为空，由用户重新输入）
    val remembered = remember { runCatching { repo.loadSmbLastConnection() }.getOrNull() }
    var host by rememberSaveable { mutableStateOf(remembered?.host ?: SmbDefaults.HOST) }
    var directory by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf(remembered?.username ?: SmbDefaults.USERNAME) }
    var password by remember { mutableStateOf(remembered?.password ?: SmbDefaults.PASSWORD) }
    var passwordVisible by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var busyLabel by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var showPicker by remember { mutableStateOf(false) }
    var share by rememberSaveable { mutableStateOf(remembered?.share ?: SmbDefaults.SHARE) }
    var shareMenuOpen by remember { mutableStateOf(false) }
    var shareDiscovering by remember { mutableStateOf(false) }
    var discoveredShares by remember { mutableStateOf<List<String>>(emptyList()) }
    val port = remembered?.port ?: (SmbDefaults.PORT.toIntOrNull() ?: 445)

    fun scanShares() {
        val h = host.trim()
        if (h.isEmpty() || shareDiscovering) return
        shareDiscovering = true
        scope.launch {
            val cfg = SmbConnectionConfig(
                host = h,
                port = port,
                share = share.trim().ifBlank { SmbDefaults.SHARE },
                username = username.trim(),
                password = password,
                domain = "",
            )
            val found = withContext(Dispatchers.IO) { SmbBrowser.discoverDriveShares(cfg) }
            // 保证列表里至少有默认 E 与常见 F；探测失败时仍可手动输入共享名
            discoveredShares = found.filter { it.isNotBlank() }.distinct().sorted()
            shareDiscovering = false
        }
    }
    LaunchedEffect(Unit) { scanShares() }

    fun connectAndAdd() {
        error = null
        val h = host.trim()
        if (h.isEmpty()) {
            error = "请输入服务器地址，例如 nas.local 或局域网 IP"
            return
        }
        val shareInput = share.trim()
        if (shareInput.isEmpty()) {
            error = "请输入共享盘符或共享名，例如 E 或 F"
            return
        }
        val resolved = try {
            SmbPaths.resolve(shareInput, directory)
        } catch (e: Throwable) {
            error = e.message ?: "目录格式不正确"
            return
        }
        share = resolved.share
        directory = resolved.directory
        busy = true
        busyLabel = "正在连接 SMB 2/3 并读取目录…"
        scope.launch {
            val result = runCatching {
                val cfg = SmbConnectionConfig(
                    host = h,
                    port = port,
                    share = resolved.share,
                    username = username.trim(),
                    password = password,
                    domain = "",
                )
                withContext(Dispatchers.IO) { SmbBrowser.list(cfg, resolved.directory) }
                val added = repo.addSmbDirectory(
                    host = h,
                    port = port,
                    share = resolved.share,
                    directory = resolved.directory,
                    user = username.trim(),
                    password = password,
                ).getOrThrow()
                // 连接并导入成功后才记住连接信息（不含目录/路径）；失败不会覆盖上次成功记录
                runCatching {
                    repo.saveSmbLastConnection(
                        SmbLastConnection(
                            host = h,
                            port = port,
                            share = resolved.share,
                            username = username.trim(),
                            password = password,
                        )
                    )
                }
                added
            }
            busy = false
            busyLabel = ""
            result.onSuccess { dir -> onAdded(dir) }.onFailure { e ->
                error = "连接失败或目录不可读：${e.message ?: e.javaClass.simpleName}"
            }
        }
    }

    Dialog(onDismissRequest = { if (!busy) onDismiss() }) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, tonalElevation = 6.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 20.dp)) {
                Text("从 SMB 2/3 导入", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(
                    "只支持 SMB 2 / 3（只读）。可选择共享盘符（如 E、F）；目录为共享内的相对文件夹。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("服务器地址") },
                    singleLine = true,
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = share,
                        onValueChange = { newShare ->
                            if (!newShare.trim().equals(share.trim(), ignoreCase = true)) {
                                // 切换共享盘符/共享名后自动清空目录（避免把 E 盘的相对目录带到 F 盘）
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
                        trailingIcon = {
                            IconButton(onClick = { shareMenuOpen = true; scanShares() }, enabled = !busy) {
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "选择共享盘符", tint = MaterialTheme.colorScheme.primary)
                            }
                        },
                        supportingText = {
                            Text(
                                when {
                                    shareDiscovering -> "正在扫描服务器上可用的盘符共享…"
                                    discoveredShares.isEmpty() -> "可手动输入盘符/共享名，如 E 或 F"
                                    else -> "检测到可用盘符共享：${discoveredShares.joinToString("、")}（点右侧箭头选择）"
                                },
                                style = MaterialTheme.typography.bodySmall,
                            )
                        },
                    )
                    DropdownMenu(expanded = shareMenuOpen, onDismissRequest = { shareMenuOpen = false }) {
                        if (shareDiscovering) {
                            DropdownMenuItem(text = { Text("正在扫描共享…") }, onClick = { shareMenuOpen = false })
                        } else {
                            discoveredShares.forEach { name ->
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            RadioButton(selected = share.trim().equals(name, ignoreCase = true), onClick = null)
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (name.length == 1) "共享 $name（${name}: 盘）" else name)
                                        }
                                    },
                                    onClick = {
                                        if (!name.equals(share.trim(), ignoreCase = true)) directory = ""
                                        share = name
                                        shareMenuOpen = false
                                    },
                                )
                            }
                        }
                        DropdownMenuItem(
                            text = { Text("重新扫描服务器共享…") },
                            onClick = { shareMenuOpen = false; scanShares() },
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = directory,
                    onValueChange = { directory = it },
                    label = { Text("目录") },
                    placeholder = { Text("如 插画-pixiv，留空表示共享根目录") },
                    singleLine = true,
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(onClick = { error = null; showPicker = true }, enabled = !busy) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = "浏览共享目录", tint = MaterialTheme.colorScheme.primary)
                        }
                    },
                    supportingText = {
                        Text("点右侧文件夹图标，可浏览电脑上的共享目录并手动选择", style = MaterialTheme.typography.bodySmall)
                    },
                )
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("用户名") },
                    singleLine = true,
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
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
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (passwordVisible) "隐藏密码" else "显示密码",
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let { message ->
                    Spacer(Modifier.height(10.dp))
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(message, modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss, enabled = !busy) { Text("取消") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { connectAndAdd() }, enabled = !busy) { Text("连接并添加目录") }
                }
            }
        }
    }

    if (busy) BusyOverlay(busyLabel)

    if (showPicker) {
        val resolved = try {
            SmbPaths.resolve(share.trim().ifBlank { SmbDefaults.SHARE }, directory)
        } catch (e: Throwable) {
            SmbPaths.Resolved(share.trim().ifBlank { SmbDefaults.SHARE }, "")
        }
        SmbDirectoryPickerDialog(
            host = host.trim(),
            port = port,
            share = resolved.share,
            user = username.trim(),
            password = password,
            initialPath = resolved.directory,
            onDismiss = { showPicker = false },
            onPick = { picked ->
                directory = picked
                showPicker = false
                error = null
            },
        )
    }
}

/** 浏览服务器共享里的目录（只显示文件夹），逐级进入后点「选择当前目录」回填。 */
@Composable
private fun SmbDirectoryPickerDialog(
    host: String,
    port: Int,
    share: String,
    user: String,
    password: String,
    initialPath: String,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var currentPath by remember { mutableStateOf(SmbPaths.normalize(initialPath)) }
    var folders by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val config = remember(host, port, share, user, password) {
        SmbConnectionConfig(host = host, port = port, share = share, username = user, password = password, domain = "")
    }

    fun load(path: String) {
        scope.launch {
            loading = true
            error = null
            val result = runCatching { withContext(Dispatchers.IO) { SmbBrowser.list(config, path) } }
            result.onSuccess { items ->
                folders = items.filter { it.isDirectory }.map { it.name }
                currentPath = path
            }.onFailure { e ->
                folders = emptyList()
                error = "无法读取目录：${e.message ?: e.javaClass.simpleName}"
            }
            loading = false
        }
    }

    LaunchedEffect(Unit) { load(currentPath) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, tonalElevation = 6.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)) {
                Text("选择共享目录", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                val shownPath = buildString {
                    append("\\\\").append(host).append('\\').append(share)
                    if (currentPath.isNotEmpty()) append('\\').append(currentPath.replace('\\', '/'))
                }
                Text(shownPath, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { load(if (currentPath.isEmpty()) "" else currentPath.substringBeforeLast('\\', "")) }, enabled = !loading && currentPath.isNotEmpty()) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("上一级")
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { load(currentPath) }, enabled = !loading) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "刷新")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp, max = 360.dp)) {
                    when {
                        loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                        }

                        error != null -> Column(
                            modifier = Modifier.fillMaxSize().padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            if (currentPath.isNotEmpty()) {
                                TextButton(onClick = { load("") }) { Text("回到共享根目录") }
                            }
                        }

                        folders.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("这个目录里没有子文件夹", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        }

                        else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(folders, key = { it }) { name ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        val next = if (currentPath.isEmpty()) name else "$currentPath\\$name"
                                        load(next)
                                    }.padding(horizontal = 6.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = Color(0xFFE0A43A), modifier = Modifier.size(24.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    if (currentPath.isEmpty()) "当前：共享根目录" else "当前：$currentPath",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(Modifier.width(6.dp))
                    Button(onClick = { onPick(currentPath) }, enabled = !loading && error == null) { Text("选择当前目录") }
                }
            }
        }
    }
}
