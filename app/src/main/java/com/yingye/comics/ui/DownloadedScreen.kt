package com.yingye.comics.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yingye.comics.data.DisplayPrefs
import com.yingye.comics.data.DisplayPrefsStore
import com.yingye.comics.data.DownloadCenter
import com.yingye.comics.data.DownloadedRecord
import com.yingye.comics.data.LibraryRepository
import com.yingye.comics.data.ViewMode
import com.yingye.comics.data.formatBytes
import com.yingye.comics.data.fuzzyMatches
import com.yingye.comics.data.waterfallAspect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 已下载的一个上级目录分组（同一来源目录 + 同一相对父目录下的已下载漫画）。 */
private data class DownloadFolderGroup(
    val key: String,
    val directoryName: String,
    val parentPath: String,
    val title: String,
    val subtitle: String,
    val records: List<DownloadedRecord>,
) {
    val count: Int get() = records.size
    val totalBytes: Long get() = records.sumOf { it.size }
}

private fun groupDownloaded(records: List<DownloadedRecord>): List<DownloadFolderGroup> {
    data class MutableGroup(val directoryName: String, val parentPath: String, val list: MutableList<DownloadedRecord> = ArrayList())
    val map = LinkedHashMap<String, MutableGroup>()
    for (rec in records) {
        val dir = rec.directoryName.trim().ifBlank { "漫画" }
        val parent = rec.parentPath.trim('/').trim()
        val key = "$dir|$parent"
        val g = map.getOrPut(key) { MutableGroup(dir, parent) }
        g.list.add(rec)
    }
    return map.map { (key, g) ->
        val title = if (g.parentPath.isNotBlank()) g.parentPath.substringAfterLast('/') else g.directoryName
        val sub = if (g.parentPath.isNotBlank()) "${g.directoryName} / ${g.parentPath}" else g.directoryName
        DownloadFolderGroup(
            key = key,
            directoryName = g.directoryName,
            parentPath = g.parentPath,
            title = title,
            subtitle = sub,
            records = g.list.sortedByDescending { it.savedAt },
        )
    }.sortedWith(compareByDescending<DownloadFolderGroup> { it.records.maxOfOrNull { r -> r.savedAt } ?: 0L }.thenBy { it.subtitle })
}

/** 已下载目录的缩略图：取该目录组内第一本本地已下载漫画的首帧（720px 小图缓存；生成失败回退文件夹图标）。 */
@Composable
private fun rememberDownloadedFolderCover(group: DownloadFolderGroup, repo: LibraryRepository): ImageBitmap? {
    val cover by produceState<ImageBitmap?>(initialValue = null, repo, group.key, group.records.firstOrNull()?.id) {
        val first = group.records.firstOrNull() ?: return@produceState
        // 防抖：快速滚动已下载目录列表时只为停留可见的卡片加载封面
        kotlinx.coroutines.delay(80)
        value = withContext(Dispatchers.IO) {
            runCatching { repo.loadComicCover(first.comic) }.getOrNull()?.asImageBitmap()
        }
    }
    return cover
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DownloadFolderTile(
    group: DownloadFolderGroup,
    repo: LibraryRepository,
    prefs: DisplayPrefs,
    aspect: Float,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val cover = rememberDownloadedFolderCover(group, repo)
    Column(modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(aspect.coerceIn(0.5f, 1.6f)).clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFFFE7C2), Color(0xFFF8D29A)))),
            contentAlignment = Alignment.Center,
        ) {
            if (cover != null) {
                Image(bitmap = cover, contentDescription = "已下载目录 ${group.title} 缩略图", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(Icons.Rounded.Folder, contentDescription = null, tint = Color(0xFFD98A1F), modifier = Modifier.size(50.dp))
            }
            Surface(shape = CircleShape, color = Color(0xB3231B14), modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
                Box(modifier = Modifier.padding(5.dp)) {
                    Icon(Icons.Rounded.Folder, contentDescription = "已下载目录", tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }
            Surface(shape = RoundedCornerShape(50), color = Color(0xCC231B14), modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)) {
                Text("${group.count} 本", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
            }
            if (selectionMode) {
                Box(
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(24.dp).clip(CircleShape)
                        .background(if (selected) MaterialTheme.colorScheme.primary else Color(0x99231B14)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) Text("✓", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (prefs.showNames) {
            Spacer(Modifier.height(6.dp))
            Text(
                group.title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 1.dp),
            )
            Text(
                "${group.subtitle} · ${formatBytes(group.totalBytes)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DownloadFolderRow(
    group: DownloadFolderGroup,
    repo: LibraryRepository,
    prefs: DisplayPrefs,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val cover = rememberDownloadedFolderCover(group, repo)
    val h = prefs.listCoverHeightDp.dp
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.height(h).aspectRatio(0.76f).clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFFFE7C2), Color(0xFFF8D29A)))),
                contentAlignment = Alignment.Center,
            ) {
                if (cover != null) {
                    Image(bitmap = cover, contentDescription = "已下载目录 ${group.title} 缩略图", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = Color(0xFFD98A1F), modifier = Modifier.size(28.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(group.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Text(
                    "${group.subtitle} · ${group.count} 本漫画 · ${formatBytes(group.totalBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selectionMode) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier.size(24.dp).clip(CircleShape)
                        .background(if (selected) MaterialTheme.colorScheme.primary else Color(0x33231B14)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) Text("✓", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** 上级目录列表：同样遵循全局网格/瀑布流/列表、尺寸与名称开关；支持长按多选。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DownloadFolderContent(
    groups: List<DownloadFolderGroup>,
    repo: LibraryRepository,
    prefs: DisplayPrefs,
    selectionMode: Boolean,
    selectedKeys: Set<String>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 24.dp),
    onClick: (DownloadFolderGroup) -> Unit,
    onLongClick: (DownloadFolderGroup) -> Unit,
) {
    when (prefs.viewMode) {
        ViewMode.LIST -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            lazyItems(groups, key = { it.key }) { g ->
                DownloadFolderRow(
                    group = g, repo = repo, prefs = prefs,
                    selectionMode = selectionMode, selected = g.key in selectedKeys,
                    onClick = { onClick(g) }, onLongClick = { onLongClick(g) },
                )
            }
        }
        ViewMode.STAGGERED -> LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(prefs.staggerColumns),
            modifier = modifier.fillMaxSize(),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalItemSpacing = 8.dp,
        ) {
            staggeredItems(groups, key = { it.key }) { g ->
                DownloadFolderTile(
                    group = g, repo = repo, prefs = prefs, aspect = waterfallAspect(g.key, "download_folder"),
                    selectionMode = selectionMode, selected = g.key in selectedKeys,
                    onClick = { onClick(g) }, onLongClick = { onLongClick(g) },
                )
            }
        }
        else -> LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = prefs.gridMinSizeDp.dp),
            modifier = modifier.fillMaxSize(),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            gridItems(groups, key = { it.key }) { g ->
                DownloadFolderTile(
                    group = g, repo = repo, prefs = prefs, aspect = 0.74f,
                    selectionMode = selectionMode, selected = g.key in selectedKeys,
                    onClick = { onClick(g) }, onLongClick = { onLongClick(g) },
                )
            }
        }
    }
}

/** 已下载多选操作栏（全选 / 批量删除 / 退出）。 */
@Composable
private fun DownloadSelectionBar(count: Int, allSelected: Boolean, onToggleSelectAll: () -> Unit, onDelete: () -> Unit, onCancel: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("已选 $count 项", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f).padding(start = 6.dp))
            TextButton(onClick = onToggleSelectAll, enabled = count > 0 || !allSelected) { Text(if (allSelected) "取消全选" else "全选") }
            IconButton(onClick = onDelete, enabled = count > 0) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "批量删除所选已下载", tint = Color(0xFFE0533D))
            }
            IconButton(onClick = onCancel) {
                Icon(Icons.Rounded.Close, contentDescription = "退出多选", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * 已下载：默认只显示按上级目录分组的目录卡片（不把所有漫画平铺在首页），点进某个目录后才展示该目录的已下载漫画。
 * 目录内漫画支持长按多选、全选、批量删除（确认后删除设备文件与记录）；页头有搜索、设置与显示控制条；全局三视图生效。
 */
@Composable
fun DownloadedScreen(
    records: List<DownloadedRecord>,
    repo: LibraryRepository,
    onBack: () -> Unit,
    onOpenRecord: (DownloadedRecord) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDownloadManager: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { DisplayPrefsStore(context.applicationContext) }
    var prefs by remember { mutableStateOf(store.load()) }
    val updatePrefs: (DisplayPrefs) -> Unit = { p -> prefs = p; store.save(p) }
    var downloaded by remember { mutableStateOf(records) }
    val revision by DownloadCenter.revision.collectAsState()
    val running by DownloadCenter.running.collectAsState()
    val status by DownloadCenter.statusText.collectAsState()
    var showSearch by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var currentGroupKey by remember { mutableStateOf<String?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedFolderKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pendingDelete by remember { mutableStateOf<List<DownloadedRecord>>(emptyList()) }

    LaunchedEffect(revision) {
        downloaded = repo.loadDownloaded()
        val alive = downloaded.map { it.id }.toSet()
        selectedIds = selectedIds.intersect(alive)
        val aliveFolders = groupDownloaded(downloaded).map { it.key }.toSet()
        selectedFolderKeys = selectedFolderKeys.intersect(aliveFolders)
        if (selectedIds.isEmpty() && selectedFolderKeys.isEmpty()) selectionMode = false
    }

    val groups = remember(downloaded) { groupDownloaded(downloaded) }
    val activeGroup = groups.firstOrNull { it.key == currentGroupKey }
    val filtering = showSearch && query.isNotBlank()
    val filteredGroups = remember(groups, filtering, query) {
        if (!filtering) groups else groups.filter { fuzzyMatches(it.title, query) || fuzzyMatches(it.subtitle, query) }
    }
    val filteredComics = remember(activeGroup, filtering, query) {
        val list = activeGroup?.records ?: emptyList()
        if (!filtering) list else list.filter { fuzzyMatches(it.comic.title, query) }
    }
    // DownloadCenter 记录以 destUri 为 id，而通用漫画卡片的选中判断用 BrowserItem.comic.id（"downloaded:<uri>"），此处做映射
    val selectedComicIds = remember(selectedIds, downloaded) {
        selectedIds.mapNotNull { id -> downloaded.firstOrNull { it.id == id }?.comic?.id }.toSet()
    }

    fun exitSelection() {
        selectionMode = false
        selectedIds = emptySet()
        selectedFolderKeys = emptySet()
    }

    fun goUpFolder() {
        currentGroupKey = null
        showSearch = false
        query = ""
        exitSelection()
    }

    fun goBackOrUp() {
        when {
            selectionMode -> exitSelection()
            showSearch -> { showSearch = false; query = "" }
            activeGroup != null -> goUpFolder()
            else -> onBack()
        }
    }

    BackHandler(enabled = selectionMode || showSearch || activeGroup != null) { goBackOrUp() }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding()) {
        ExtraPageHeader(
            title = activeGroup?.title ?: "已下载",
            icon = Icons.Rounded.FileDownload,
            subtitle = if (activeGroup != null) "${activeGroup.subtitle} · ${activeGroup.count} 本漫画" else "${groups.size} 个目录 · ${downloaded.size} 本漫画",
            showSearch = showSearch,
            onBack = { goBackOrUp() },
            onCloseSearch = { showSearch = false; query = "" },
            onToggleSearch = { showSearch = !showSearch; if (!showSearch) query = "" },
            onOpenSettings = onOpenSettings,
            onOpenDownloadManager = onOpenDownloadManager,
            searchQuery = query,
            onSearchQueryChange = { query = it },
            onClearSearch = { query = "" },
            searchPlaceholder = if (activeGroup == null) "搜索已下载的上级目录名称…" else "搜索当前目录内已下载漫画的标题…",
            trailing = if (!selectionMode && !showSearch && ((activeGroup != null && activeGroup.records.isNotEmpty()) || (activeGroup == null && groups.isNotEmpty()))) {
                {
                    TextButton(onClick = {
                        selectionMode = true
                        selectedIds = emptySet()
                        selectedFolderKeys = emptySet()
                    }) { Text("多选") }
                }
            } else null,
        )
        if (selectionMode && activeGroup != null) {
            val allIds = activeGroup.records.map { it.id }.toSet()
            val allSelected = allIds.isNotEmpty() && selectedIds.containsAll(allIds)
            DownloadSelectionBar(
                count = selectedIds.count { it in allIds },
                allSelected = allSelected,
                onToggleSelectAll = { selectedIds = if (allSelected) emptySet() else allIds },
                onDelete = { pendingDelete = activeGroup.records.filter { it.id in selectedIds } },
                onCancel = { exitSelection() },
            )
        } else if (selectionMode && activeGroup == null) {
            // 顶层已下载目录多选：可勾选一个或多个上级目录，批量删除其组内全部已下载漫画
            val selectableKeys = filteredGroups.map { it.key }.toSet()
            val allSelected = selectableKeys.isNotEmpty() && selectedFolderKeys.containsAll(selectableKeys)
            DownloadSelectionBar(
                count = selectedFolderKeys.count { it in selectableKeys },
                allSelected = allSelected,
                onToggleSelectAll = { selectedFolderKeys = if (allSelected) emptySet() else selectableKeys },
                onDelete = { pendingDelete = groups.filter { it.key in selectedFolderKeys }.flatMap { it.records } },
                onCancel = { exitSelection() },
            )
        }
        if (downloaded.isNotEmpty()) {
            DisplayControlsBar(prefs = prefs, onChange = updatePrefs)
        }
        if (running) {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(status.ifBlank { "正在后台下载…" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        when {
            downloaded.isEmpty() -> Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f), modifier = Modifier.size(52.dp))
                Spacer(Modifier.height(12.dp))
                Text("还没有已下载的漫画", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(6.dp))
                Text("在目录中长按漫画或子目录多选后下载；先到「设置 → 下载」选择默认下载路径。下载完成后会按上级目录归类显示在这里，点进目录即可离线阅读。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            activeGroup == null -> {
                if (filteredGroups.isEmpty()) {
                    Column(modifier = Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("没有找到匹配的已下载目录", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { query = "" }) { Text("清空搜索") }
                    }
                } else {
                    DownloadFolderContent(
                        groups = filteredGroups,
                        repo = repo,
                        prefs = prefs,
                        selectionMode = selectionMode,
                        selectedKeys = selectedFolderKeys,
                        onClick = { g ->
                            if (selectionMode) {
                                val next = if (g.key in selectedFolderKeys) selectedFolderKeys - g.key else selectedFolderKeys + g.key
                                selectedFolderKeys = next
                                if (next.isEmpty() && selectedIds.isEmpty()) selectionMode = false
                            } else {
                                currentGroupKey = g.key
                                query = ""
                                showSearch = false
                                exitSelection()
                            }
                        },
                        onLongClick = { g ->
                            selectionMode = true
                            selectedFolderKeys = selectedFolderKeys + g.key
                        },
                    )
                }
            }
            filteredComics.isEmpty() -> Column(modifier = Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("没有找到匹配的已下载漫画", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { query = "" }) { Text("清空搜索") }
            }
            else -> ComicBrowserContent(
                items = filteredComics.map { rec ->
                    BrowserItem(rec.comic, subtitle = "已下载 ${formatViewedAtForDownload(rec.savedAt)} · ${rec.displayName}")
                },
                prefs = prefs,
                repo = repo,
                showStats = showSearch,
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 24.dp),
                selectionMode = selectionMode,
                selectedIds = selectedComicIds,
                actionIcon = Icons.Rounded.DeleteOutline,
                actionTint = Color(0xFFE0533D),
                actionDescription = "删除已下载文件",
                onClick = { item ->
                    val rec = activeGroup.records.firstOrNull { it.comic.id == item.comic.id }
                    if (rec != null) {
                        if (selectionMode) {
                            selectedIds = if (rec.id in selectedIds) selectedIds - rec.id else selectedIds + rec.id
                        } else {
                            onOpenRecord(rec)
                        }
                    }
                },
                onLongClick = { item ->
                    val rec = activeGroup.records.firstOrNull { it.comic.id == item.comic.id }
                    if (rec != null) {
                        selectionMode = true
                        selectedIds = selectedIds + rec.id
                    }
                },
                onAction = { item ->
                    activeGroup.records.firstOrNull { it.comic.id == item.comic.id }?.let { pendingDelete = listOf(it) }
                },
            )
        }
    }
    if (pendingDelete.isNotEmpty()) {
        val targets = pendingDelete
        AlertDialog(
            onDismissRequest = { pendingDelete = emptyList() },
            title = { Text(if (targets.size == 1) "删除已下载漫画？" else "删除已选的 ${targets.size} 本已下载漫画？") },
            text = {
                if (targets.size == 1) {
                    val rec = targets.first()
                    Text("将从设备删除「${rec.displayName}」并移除已下载记录。\n\n文件位置：${rec.filePath}\n\n原始漫画文件、收藏与历史不受影响。", style = MaterialTheme.typography.bodySmall)
                } else {
                    val preview = targets.take(8).joinToString("\n") { "· ${it.displayName}" } + if (targets.size > 8) "\n… 等共 ${targets.size} 本" else ""
                    Text("将从设备删除以下 ${targets.size} 个已下载文件并移除记录，此操作不可恢复：\n\n$preview\n\n原始漫画文件、收藏与历史不受影响。", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val deleting = targets
                    pendingDelete = emptyList()
                    scope.launch {
                        var okCount = 0
                        withContext(Dispatchers.IO) {
                            for (rec in deleting) {
                                if (repo.deleteDownloaded(rec)) okCount++
                            }
                        }
                        downloaded = repo.loadDownloaded()
                        exitSelection()
                        if (currentGroupKey != null && downloaded.none { "${it.directoryName.trim().ifBlank { "漫画" }}|${it.parentPath.trim('/').trim()}" == currentGroupKey }) currentGroupKey = null
                        Toast.makeText(context, "已删除 $okCount 本已下载漫画的文件与记录", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("删除 ${targets.size} 本") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = emptyList() }) { Text("取消") } },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }
}

private fun formatViewedAtForDownload(ts: Long): String =
    java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(ts))
