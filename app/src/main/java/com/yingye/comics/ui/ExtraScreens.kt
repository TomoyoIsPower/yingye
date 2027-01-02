package com.yingye.comics.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.History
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yingye.comics.data.DisplayPrefs
import com.yingye.comics.data.DisplayPrefsStore
import com.yingye.comics.data.DownloadCenter
import com.yingye.comics.data.DownloadRequest
import com.yingye.comics.data.DownloadService
import com.yingye.comics.data.DownloadedRecord
import com.yingye.comics.data.FavoriteFolder
import com.yingye.comics.data.FavoriteRecord
import com.yingye.comics.data.HistoryRecord
import com.yingye.comics.data.LibraryDirectory
import com.yingye.comics.data.LibraryRepository
import com.yingye.comics.data.ViewMode
import com.yingye.comics.data.folderFavoriteKey
import com.yingye.comics.data.fuzzyMatches
import com.yingye.comics.data.waterfallAspect
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** 多选操作栏：已选数量 + 全选 + 可选爱心（收藏/取消收藏）+ 可选下载 + 可选删除 + 关闭。 */
@Composable
fun SelectionBar(
    count: Int,
    heartFilled: Boolean = false,
    heartDescription: String = "",
    onHeart: (() -> Unit)? = null,
    onDownload: (() -> Unit)? = null,
    onSelectAll: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onCancel: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "已选 $count 项",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).padding(start = 6.dp),
            )
            if (onSelectAll != null) {
                TextButton(onClick = onSelectAll) { Text("全选") }
            }
            if (onHeart != null) {
                IconButton(onClick = onHeart, enabled = count > 0) {
                    Icon(
                        if (heartFilled) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = heartDescription,
                        tint = if (heartFilled) Color(0xFFE0533D) else MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (onDownload != null) {
                IconButton(onClick = onDownload, enabled = count > 0) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = "下载所选漫画/目录", tint = MaterialTheme.colorScheme.primary)
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete, enabled = count > 0) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除所选目录", tint = MaterialTheme.colorScheme.error)
                }
            }
            IconButton(onClick = onCancel) {
                Icon(Icons.Rounded.Close, contentDescription = "退出多选", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun formatViewedAt(ts: Long): String {
    if (ts <= 0L) return ""
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = ts }
    val pattern = when {
        now.get(Calendar.YEAR) == then.get(Calendar.YEAR) && now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR) -> "HH:mm"
        now.get(Calendar.YEAR) == then.get(Calendar.YEAR) -> "MM-dd HH:mm"
        else -> "yyyy-MM-dd HH:mm"
    }
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(ts))
}

private fun locationLine(directoryName: String, parentPath: String): String =
    directoryName + if (parentPath.isNotBlank()) " / $parentPath" else ""

@Composable
private fun PageNoMatch(onClear: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("没有找到匹配的漫画", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(6.dp))
        Text("试试其它关键词，或清空搜索查看全部。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onClear) { Text("清空搜索") }
    }
}

/** 浏览历史：按最后浏览时间倒序；支持页内搜索、设置入口、全局三视图与显示方式调整。 */
@Composable
fun HistoryScreen(
    records: List<HistoryRecord>,
    directories: List<LibraryDirectory>,
    repo: LibraryRepository,
    onBack: () -> Unit,
    onOpenRecord: (HistoryRecord) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDownloadManager: () -> Unit,
) {
    val context = LocalContext.current
    val store = remember { DisplayPrefsStore(context.applicationContext) }
    var prefs by remember { mutableStateOf(store.load()) }
    val updatePrefs: (DisplayPrefs) -> Unit = { p -> prefs = p; store.save(p) }
    var showSearch by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var localRecords by remember { mutableStateOf(records) }
    val existingIds = remember(directories) { directories.map { it.id }.toSet() }
    val shown = remember(localRecords, existingIds) {
        localRecords.filter { it.comic.directoryId in existingIds }.sortedByDescending { it.viewedAt }
    }
    val filtered = remember(shown, showSearch, query) {
        if (!showSearch || query.isBlank()) shown else shown.filter { fuzzyMatches(it.comic.title, query) }
    }
    BackHandler(enabled = showSearch) { showSearch = false; query = "" }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding()) {
        ExtraPageHeader(
            title = "历史记录",
            icon = Icons.Rounded.History,
            subtitle = "按最后浏览时间排序 · 共 ${shown.size} 条",
            showSearch = showSearch,
            onBack = onBack,
            onCloseSearch = { showSearch = false; query = "" },
            onToggleSearch = { showSearch = !showSearch; if (!showSearch) query = "" },
            onOpenSettings = onOpenSettings,
            onOpenDownloadManager = onOpenDownloadManager,
            trailing = if (shown.isNotEmpty()) {
                {
                    TextButton(onClick = {
                        repo.clearHistory()
                        localRecords = emptyList()
                        Toast.makeText(context, "已清空历史记录", Toast.LENGTH_SHORT).show()
                    }) { Text("清空") }
                }
            } else null,
            searchQuery = query,
            onSearchQueryChange = { query = it },
            onClearSearch = { query = "" },
            searchPlaceholder = "搜索历史记录中的漫画标题…",
        )
        if (shown.isNotEmpty()) {
            DisplayControlsBar(prefs = prefs, onChange = updatePrefs)
        }
        when {
            shown.isEmpty() -> Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f), modifier = Modifier.size(52.dp))
                Spacer(Modifier.height(12.dp))
                Text("还没有浏览记录", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(6.dp))
                Text("打开任意漫画后会记录在这里，并按最后浏览时间自动排序。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            filtered.isEmpty() -> PageNoMatch { query = "" }
            else -> ComicBrowserContent(
                items = filtered.map { rec ->
                    BrowserItem(rec.comic, subtitle = "${locationLine(rec.directoryName, rec.parentPath)} · 上次浏览 ${formatViewedAt(rec.viewedAt)}")
                },
                prefs = prefs,
                repo = repo,
                showStats = showSearch,
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 24.dp),
                onClick = { item -> filtered.firstOrNull { it.comic.id == item.comic.id }?.let(onOpenRecord) },
            )
        }
    }
}

/** 收藏：同时展示收藏的目录（横向卡片，左上角目录图标）与收藏的漫画（全局三视图）；支持页内搜索、显示方式调整、漫画多选取消/下载、目录爱心取消。 */
@Composable
fun FavoritesScreen(
    records: List<FavoriteRecord>,
    directories: List<LibraryDirectory>,
    repo: LibraryRepository,
    onBack: () -> Unit,
    onOpenRecord: (FavoriteRecord) -> Unit,
    onOpenFolder: (FavoriteFolder) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDownloadManager: () -> Unit,
) {
    val context = LocalContext.current
    val store = remember { DisplayPrefsStore(context.applicationContext) }
    var prefs by remember { mutableStateOf(store.load()) }
    val updatePrefs: (DisplayPrefs) -> Unit = { p -> prefs = p; store.save(p) }
    var showSearch by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var favorites by remember { mutableStateOf(records) }
    var favoriteFolders by remember { mutableStateOf(repo.loadFavoriteFolders()) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pendingDelete by remember { mutableStateOf<FavoriteRecord?>(null) }
    val existingIds = remember(directories) { directories.map { it.id }.toSet() }
    val shownComics = favorites.filter { it.comic.directoryId in existingIds }.sortedByDescending { it.addedAt }
    val shownFolders = favoriteFolders.filter { it.directoryId in existingIds }.sortedByDescending { it.addedAt }
    val filtering = showSearch && query.isNotBlank()
    val filteredComics = if (!filtering) shownComics else shownComics.filter { fuzzyMatches(it.comic.title, query) }
    val filteredFolders = if (!filtering) shownFolders else shownFolders.filter { fuzzyMatches(it.name, query) }

    fun exitSelection() {
        selectionMode = false
        selectedIds = emptySet()
    }

    fun startDownload(selected: List<FavoriteRecord>) {
        if (selected.isEmpty()) return
        if (repo.getDownloadTarget() == null) {
            Toast.makeText(context, "请先在 设置 → 下载 中选择默认下载文件夹", Toast.LENGTH_LONG).show()
            return
        }
        val requests = selected.map { DownloadRequest(it.comic, it.parentPath, it.directoryName.takeIf { n -> n.isNotBlank() }) }
        val ok = runCatching {
            DownloadService.startComics(context.applicationContext, requests, label = "收藏漫画")
        }.isSuccess
        if (ok) {
            Toast.makeText(context, "已加入后台下载队列（${requests.size} 本），可在通知栏查看进度", Toast.LENGTH_LONG).show()
            exitSelection()
        } else {
            Toast.makeText(context, "无法启动后台下载，请保持应用在前台再试", Toast.LENGTH_LONG).show()
        }
    }

    BackHandler(enabled = showSearch && !selectionMode) { showSearch = false; query = "" }
    BackHandler(enabled = selectionMode) { exitSelection() }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding()) {
        ExtraPageHeader(
            title = if (selectionMode) "我的收藏 · 多选" else "我的收藏",
            icon = Icons.Rounded.Favorite,
            subtitle = "收藏的目录 ${shownFolders.size} 个 · 漫画 ${shownComics.size} 本",
            showSearch = showSearch,
            onBack = onBack,
            onCloseSearch = { showSearch = false; query = "" },
            onToggleSearch = { showSearch = !showSearch; if (!showSearch) query = "" },
            onOpenSettings = onOpenSettings,
            onOpenDownloadManager = onOpenDownloadManager,
            trailing = if (!selectionMode && !showSearch && shownComics.isNotEmpty()) {
                {
                    TextButton(onClick = {
                        selectionMode = true
                        selectedIds = emptySet()
                    }) { Text("选择漫画") }
                }
            } else null,
            searchQuery = query,
            onSearchQueryChange = { query = it },
            onClearSearch = { query = "" },
            searchPlaceholder = "搜索收藏的目录或漫画标题…",
        )
        if (selectionMode) {
            val selectedFavorites = shownComics.filter { it.comic.id in selectedIds }
            SelectionBar(
                count = selectedFavorites.size,
                heartFilled = true,
                heartDescription = "取消收藏所选漫画",
                onHeart = {
                    if (selectedFavorites.isNotEmpty()) {
                        repo.removeFavorites(selectedFavorites.map { it.comic.id }.toSet())
                        favorites = repo.loadFavorites()
                        val n = selectedFavorites.size
                        exitSelection()
                        Toast.makeText(context, "已取消收藏 $n 本", Toast.LENGTH_SHORT).show()
                    }
                },
                onDownload = { startDownload(selectedFavorites) },
                onSelectAll = { selectedIds = shownComics.map { it.comic.id }.toSet() },
                onCancel = { exitSelection() },
            )
        }
        if (shownFolders.isNotEmpty() || shownComics.isNotEmpty()) {
            DisplayControlsBar(prefs = prefs, onChange = updatePrefs)
        }
        when {
            shownFolders.isEmpty() && shownComics.isEmpty() -> Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Rounded.FavoriteBorder, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f), modifier = Modifier.size(52.dp))
                Spacer(Modifier.height(12.dp))
                Text("还没有收藏的目录或漫画", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(6.dp))
                Text("在目录里长按任意漫画或子目录（或点「选择漫画」进入多选），再点击爱心按钮即可收藏。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            filteredFolders.isEmpty() && filteredComics.isEmpty() -> PageNoMatch { query = "" }
            else -> Column(modifier = Modifier.fillMaxSize()) {
                if (prefs.viewMode == ViewMode.LIST) {
                    FavoritesListContent(
                        filteredFolders = filteredFolders,
                        filteredComics = filteredComics,
                        directories = directories,
                        repo = repo,
                        prefs = prefs,
                        showSearch = showSearch,
                        filtering = filtering,
                        selectionMode = selectionMode,
                        selectedIds = selectedIds,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        onOpenFolder = onOpenFolder,
                        onUnfavoriteFolder = { folder ->
                            repo.removeFavoriteFolders(setOf(folderFavoriteKey(folder.directoryId, folder.path)))
                            favoriteFolders = repo.loadFavoriteFolders()
                            Toast.makeText(context, "已取消收藏目录「${folder.name}」", Toast.LENGTH_SHORT).show()
                        },
                        onOpenRecord = onOpenRecord,
                        onToggleSelectComic = { id ->
                            selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
                        },
                        onLongPressComic = { id ->
                            selectionMode = true
                            selectedIds = selectedIds + id
                        },
                        onUnfavoriteComic = { rec -> pendingDelete = rec },
                    )
                } else {
                if (filteredFolders.isNotEmpty()) {
                    Text(
                        "收藏的目录（${filteredFolders.size}）",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
                    )
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        // 收藏目录卡片尺寸与主页/子目录共用同一套设置：网格自适应列宽、瀑布按列数等宽、列表按封面高度。
                        val favoriteFolderWidth = prefs.favoriteFolderCardWidthDp(maxWidth.value).dp
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(filteredFolders, key = { "fav-folder:${it.directoryId}|${it.path}" }) { folder ->
                                val folderDir = directories.firstOrNull { it.id == folder.directoryId }
                                val folderAspect = when (prefs.viewMode) {
                                    ViewMode.STAGGERED -> waterfallAspect(folder.path.ifEmpty { folder.directoryId }, "folder")
                                    ViewMode.LIST -> 0.76f
                                    else -> 0.74f
                                }
                                FavoriteFolderCard(
                                    folder = folder,
                                    directory = folderDir,
                                    repo = repo,
                                    prefs = prefs,
                                    cardWidth = favoriteFolderWidth,
                                    aspect = folderAspect,
                                    onClick = { onOpenFolder(folder) },
                                    onUnfavorite = {
                                        repo.removeFavoriteFolders(setOf(folderFavoriteKey(folder.directoryId, folder.path)))
                                        favoriteFolders = repo.loadFavoriteFolders()
                                        Toast.makeText(context, "已取消收藏目录「${folder.name}」", Toast.LENGTH_SHORT).show()
                                    },
                                )
                            }
                        }
                    }
                }
                if (filteredComics.isNotEmpty()) {
                    Text(
                        "收藏的漫画（${filteredComics.size}）",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 2.dp),
                    )
                    ComicBrowserContent(
                        items = filteredComics.map { rec -> BrowserItem(rec.comic, subtitle = locationLine(rec.directoryName, rec.parentPath)) },
                        prefs = prefs,
                        repo = repo,
                        showStats = showSearch,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 24.dp),
                        selectionMode = selectionMode,
                        selectedIds = selectedIds,
                        actionIcon = Icons.Rounded.Favorite,
                        actionTint = Color(0xFFE0533D),
                        actionDescription = "取消收藏",
                        onClick = { item ->
                            if (selectionMode) {
                                selectedIds = if (item.comic.id in selectedIds) selectedIds - item.comic.id else selectedIds + item.comic.id
                            } else {
                                filteredComics.firstOrNull { it.comic.id == item.comic.id }?.let(onOpenRecord)
                            }
                        },
                        onLongClick = { item ->
                            selectionMode = true
                            selectedIds = selectedIds + item.comic.id
                        },
                        onAction = { item -> pendingDelete = shownComics.firstOrNull { it.comic.id == item.comic.id } },
                    )
                } else if (filteredFolders.isNotEmpty()) {
                    Text(
                        if (filtering) "没有找到匹配的漫画" else "还没有收藏的漫画（长按目录里的漫画 + 爱心即可收藏）",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                }
            }
        }
    }
    pendingDelete?.let { rec ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("取消收藏？") },
            text = { Text("将「${rec.comic.title}」移出我的收藏；已下载的本地文件不受影响。") },
            confirmButton = {
                TextButton(onClick = {
                    repo.removeFavorites(setOf(rec.comic.id))
                    favorites = repo.loadFavorites()
                    pendingDelete = null
                    Toast.makeText(context, "已取消收藏", Toast.LENGTH_SHORT).show()
                }) { Text("取消收藏") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("再想想") } },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }
}

/**
 * 列表模式下的收藏内容：目录与漫画共用同一个 LazyColumn，均以列表行展示。
 * 这样切到列表模式时不会再出现横向排列的目录卡片；搜索、漫画多选、取消收藏目录/漫画及空提示保持一致。
 */
@Composable
private fun FavoritesListContent(
    filteredFolders: List<FavoriteFolder>,
    filteredComics: List<FavoriteRecord>,
    directories: List<LibraryDirectory>,
    repo: LibraryRepository,
    prefs: DisplayPrefs,
    showSearch: Boolean,
    filtering: Boolean,
    selectionMode: Boolean,
    selectedIds: Set<String>,
    modifier: Modifier = Modifier,
    onOpenFolder: (FavoriteFolder) -> Unit,
    onUnfavoriteFolder: (FavoriteFolder) -> Unit,
    onOpenRecord: (FavoriteRecord) -> Unit,
    onToggleSelectComic: (String) -> Unit,
    onLongPressComic: (String) -> Unit,
    onUnfavoriteComic: (FavoriteRecord) -> Unit,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (filteredFolders.isNotEmpty()) {
            item(key = "fav-dir-label") {
                Text(
                    "收藏的目录（${filteredFolders.size}）",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 2.dp),
                )
            }
            items(filteredFolders, key = { "fav-folder:${it.directoryId}|${it.path}" }) { folder ->
                val folderDir = directories.firstOrNull { it.id == folder.directoryId }
                FavoriteFolderListRow(
                    folder = folder,
                    directory = folderDir,
                    repo = repo,
                    prefs = prefs,
                    onClick = { onOpenFolder(folder) },
                    onUnfavorite = { onUnfavoriteFolder(folder) },
                )
            }
        }
        if (filteredComics.isNotEmpty()) {
            item(key = "fav-comic-label") {
                Text(
                    "收藏的漫画（${filteredComics.size}）",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 2.dp),
                )
            }
            items(filteredComics, key = { "fav-comic:${it.comic.id}" }) { rec ->
                ComicBrowserListRow(
                    item = BrowserItem(rec.comic, subtitle = locationLine(rec.directoryName, rec.parentPath)),
                    repo = repo,
                    prefs = prefs,
                    showStats = showSearch,
                    selectionMode = selectionMode,
                    selected = rec.comic.id in selectedIds,
                    actionIcon = Icons.Rounded.Favorite,
                    actionTint = Color(0xFFE0533D),
                    actionDescription = "取消收藏",
                    onClick = {
                        if (selectionMode) onToggleSelectComic(rec.comic.id) else onOpenRecord(rec)
                    },
                    onLongClick = { onLongPressComic(rec.comic.id) },
                    onAction = { onUnfavoriteComic(rec) },
                )
            }
        } else if (filteredFolders.isNotEmpty()) {
            item(key = "fav-no-comics-hint") {
                Text(
                    if (filtering) "没有找到匹配的漫画" else "还没有收藏的漫画（长按目录里的漫画 + 爱心即可收藏）",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 4.dp),
                )
            }
        }
    }
}

/** 已下载：遵循全局三视图；支持页内搜索、设置入口、显示方式调整；点击离线阅读；垃圾桶删除文件与记录；顶部显示后台下载进度。 */
@Composable
fun LegacyDownloadedScreen(
    records: List<DownloadedRecord>,
    repo: LibraryRepository,
    onBack: () -> Unit,
    onOpenRecord: (DownloadedRecord) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val store = remember { DisplayPrefsStore(context.applicationContext) }
    var prefs by remember { mutableStateOf(store.load()) }
    val updatePrefs: (DisplayPrefs) -> Unit = { p -> prefs = p; store.save(p) }
    var showSearch by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var downloaded by remember { mutableStateOf(records) }
    val revision by DownloadCenter.revision.collectAsState()
    val running by DownloadCenter.running.collectAsState()
    val status by DownloadCenter.statusText.collectAsState()
    var pendingDelete by remember { mutableStateOf<DownloadedRecord?>(null) }
    val filtered = remember(downloaded, showSearch, query) {
        if (!showSearch || query.isBlank()) downloaded else downloaded.filter { fuzzyMatches(it.comic.title, query) }
    }

    LaunchedEffect(revision) { downloaded = repo.loadDownloaded() }
    BackHandler(enabled = showSearch) { showSearch = false; query = "" }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding()) {
        ExtraPageHeader(
            title = "已下载",
            icon = Icons.Rounded.FileDownload,
            subtitle = "共 ${downloaded.size} 本 · 点击离线阅读，点垃圾桶删除",
            showSearch = showSearch,
            onBack = onBack,
            onCloseSearch = { showSearch = false; query = "" },
            onToggleSearch = { showSearch = !showSearch; if (!showSearch) query = "" },
            onOpenSettings = onOpenSettings,
            searchQuery = query,
            onSearchQueryChange = { query = it },
            onClearSearch = { query = "" },
            searchPlaceholder = "搜索已下载漫画的标题…",
        )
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
                Text("在目录中长按漫画或子目录多选后下载；先到「设置 → 下载」选择默认下载路径。下载完成后会出现在这里，可离线阅读。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            filtered.isEmpty() -> PageNoMatch { query = "" }
            else -> ComicBrowserContent(
                items = filtered.map { rec ->
                    val sub = "已下载 ${formatViewedAt(rec.savedAt)}" + if (rec.filePath.isNotBlank()) " · ${rec.filePath.substringAfterLast('/')}" else ""
                    BrowserItem(rec.comic, subtitle = sub)
                },
                prefs = prefs,
                repo = repo,
                showStats = showSearch,
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 24.dp),
                actionIcon = Icons.Rounded.DeleteOutline,
                actionTint = Color(0xFFE0533D),
                actionDescription = "删除已下载文件",
                onClick = { item -> filtered.firstOrNull { it.comic.id == item.comic.id }?.let(onOpenRecord) },
                onAction = { item -> pendingDelete = filtered.firstOrNull { it.comic.id == item.comic.id } },
            )
        }
    }
    pendingDelete?.let { rec ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("删除已下载漫画？") },
            text = {
                Text(
                    "将从设备删除「${rec.displayName}」并移除已下载记录。\n\n文件位置：${rec.filePath}\n\n原始漫画文件、收藏与历史不受影响。",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    val deleted = rec
                    val ok = repo.deleteDownloaded(deleted)
                    downloaded = repo.loadDownloaded()
                    Toast.makeText(context, if (ok) "已删除下载文件与记录" else "已移除记录（文件可能已被系统/手动删除）", Toast.LENGTH_SHORT).show()
                }) { Text("删除") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("取消") } },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }
}
