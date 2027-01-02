package com.yingye.comics.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yingye.comics.data.ComicSearchHit
import com.yingye.comics.data.DirSortMeta
import com.yingye.comics.data.DisplayPrefs
import com.yingye.comics.data.DisplayPrefsStore
import com.yingye.comics.data.DownloadService
import com.yingye.comics.data.KIND_LOCAL_FILES
import com.yingye.comics.data.KIND_SMB
import com.yingye.comics.data.LibraryDirectory
import com.yingye.comics.data.LibraryRepository
import com.yingye.comics.data.NaturalOrder
import com.yingye.comics.data.SortField
import com.yingye.comics.data.ViewMode
import com.yingye.comics.data.fuzzyMatches
import com.yingye.comics.data.waterfallAspect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 首页：只展示「导入的目录/书源」卡片。
 * 支持顶部显示控制条：尺寸滑块、名称开关、网格/瀑布流/列表 三种展示（全局持久化）。
 */
@Composable
fun LibraryScreen(
    directories: List<LibraryDirectory>,
    loaded: Boolean,
    repo: LibraryRepository,
    onDirectoriesChanged: (List<LibraryDirectory>) -> Unit,
    onOpenDirectory: (LibraryDirectory) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenComicFromSearch: (ComicSearchHit) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenDownloaded: () -> Unit,
    onOpenDownloadManager: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val displayStore = remember { DisplayPrefsStore(context.applicationContext) }
    var display by remember { mutableStateOf(displayStore.load()) }
    val updateDisplay: (DisplayPrefs) -> Unit = { prefs ->
        display = prefs
        displayStore.save(prefs)
    }
    var showSourceDialog by remember { mutableStateOf(false) }
    var showLocalDialog by remember { mutableStateOf(false) }
    var showSmbDialog by remember { mutableStateOf(false) }
    var showBusy by remember { mutableStateOf(false) }
    var busyLabel by remember { mutableStateOf("") }
    var pendingDeleteDirs by remember { mutableStateOf<List<LibraryDirectory>>(emptyList()) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedDirIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showSearch by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var comicHits by remember { mutableStateOf<List<ComicSearchHit>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var searchProgress by remember { mutableStateOf("") }
    var sortMeta by remember { mutableStateOf<Map<String, DirSortMeta>>(emptyMap()) }
    var sortLoading by remember { mutableStateOf(false) }
    var sortMetaLabel by remember { mutableStateOf("") }
    var refreshTick by remember { mutableIntStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }

    val selectedDirs = directories.filter { it.id in selectedDirIds }
    val allDirsSelected = directories.isNotEmpty() && selectedDirs.size == directories.size

    fun exitDirectorySelection() {
        selectionMode = false
        selectedDirIds = emptySet()
    }

    fun toggleDirectorySelection(dir: LibraryDirectory) {
        val next = if (dir.id in selectedDirIds) selectedDirIds - dir.id else selectedDirIds + dir.id
        selectedDirIds = next
        if (next.isEmpty()) selectionMode = false
    }

    /** 长按目录：只进入多选并选中该目录，不再自动开始下载。 */
    fun enterDirectorySelection(dir: LibraryDirectory) {
        showSearch = false
        query = ""
        selectionMode = true
        selectedDirIds = selectedDirIds + dir.id
    }

    /** 普通点击：多选模式下切换选中，非多选模式进入目录。 */
    fun onDirectoryClick(dir: LibraryDirectory) {
        if (selectionMode) toggleDirectorySelection(dir) else onOpenDirectory(dir)
    }

    /** 多选下载：所选每个目录递归统计其中全部漫画，合并为一个后台任务按原目录结构保存。 */
    fun downloadSelectedDirectories() {
        if (selectedDirs.isEmpty()) return
        if (repo.getDownloadTarget() == null) {
            Toast.makeText(context, "请先在 设置 → 下载 中选择默认下载文件夹", Toast.LENGTH_LONG).show()
            return
        }
        val count = selectedDirs.size
        val folders = selectedDirs.map { it to "" }
        val ok = runCatching {
            DownloadService.startMixed(
                context.applicationContext,
                comics = emptyList(),
                folders = folders,
                label = "所选目录（${count} 个）",
            )
        }.isSuccess
        Toast.makeText(
            context,
            if (ok) "已加入后台下载队列：$count 个目录（递归其中全部漫画），会按原目录结构保存，可在通知栏/下载管理查看进度"
            else "无法启动后台下载，请保持应用在前台再试",
            Toast.LENGTH_LONG,
        ).show()
        if (ok) exitDirectorySelection()
    }

    fun requestDeleteSelectedDirectories() {
        if (selectedDirs.isNotEmpty()) pendingDeleteDirs = selectedDirs
    }

    fun showMessage(text: String) {
        scope.launch { snackbarHostState.showSnackbar(text) }
    }

    /**
     * 刷新书架：与子目录刷新保持一致——只重新读取当前页数据（目录列表、档案索引失效后重算排序元数据/搜索结果），
     * 不清空封面缓存，也不重载封面状态；避免进入子目录时子目录封面因缓存被清而全部重新加载。
     */
    fun refreshLibrary() {
        if (refreshing || !loaded) return
        scope.launch {
            refreshing = true
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val latest = repo.loadDirectories()
                    latest.forEach { repo.invalidateDirectoryIndex(it.id) }
                    latest
                }
            }
            result.onSuccess { latest ->
                onDirectoriesChanged(latest)
                refreshTick++
                showMessage("已刷新书架")
            }.onFailure { e ->
                showMessage("刷新失败：${e.message ?: e.javaClass.simpleName}")
            }
            refreshing = false
        }
    }

    // 排序元数据：按修改时间/大小排序时异步读取（SMB 首次统计大小需建立漫画索引；均按源文件/文件夹时间）
    LaunchedEffect(display.sortField, directories, refreshTick) {
        if (display.sortField == SortField.NAME) {
            sortMeta = emptyMap()
            sortLoading = false
            sortMetaLabel = ""
            return@LaunchedEffect
        }
        sortLoading = true
        sortMetaLabel = ""
        val result = try {
            repo.directorySortMetas(directories, needSize = display.sortField == SortField.SIZE) { msg ->
                scope.launch { sortMetaLabel = msg }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (t: Throwable) {
            emptyMap()
        }
        sortMeta = result
        sortLoading = false
        sortMetaLabel = ""
    }

    val sortedDirectories = remember(directories, display.sortField, display.sortAscending, sortMeta) {
        fun tieName(a: LibraryDirectory, b: LibraryDirectory) = NaturalOrder.compareNatural(a.name, b.name)
        val comparator: Comparator<LibraryDirectory> = when (display.sortField) {
            SortField.NAME -> Comparator { a, b -> tieName(a, b) }
            SortField.MODIFIED -> Comparator { a, b ->
                val c = (sortMeta[a.id]?.modifiedAt ?: 0L).compareTo(sortMeta[b.id]?.modifiedAt ?: 0L)
                if (c != 0) c else tieName(a, b)
            }
            SortField.SIZE -> Comparator { a, b ->
                val c = (sortMeta[a.id]?.sizeBytes ?: 0L).compareTo(sortMeta[b.id]?.sizeBytes ?: 0L)
                if (c != 0) c else tieName(a, b)
            }
        }
        directories.sortedWith(if (display.sortAscending) comparator else comparator.reversed())
    }

    // 全局模糊搜索：目录名即时过滤；漫画标题通过仓库档案索引搜索（可取消；SMB 首次会建立并缓存索引）
    LaunchedEffect(showSearch, query, directories, refreshTick) {
        if (!showSearch || query.isBlank()) {
            comicHits = emptyList()
            searching = false
            searchProgress = ""
            return@LaunchedEffect
        }
        searching = true
        searchProgress = "正在搜索漫画标题…"
        kotlinx.coroutines.delay(350)
        try {
            comicHits = repo.searchComics(directories, query) { msg -> scope.launch { searchProgress = msg } }
            searchProgress = ""
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (t: Throwable) {
            comicHits = emptyList()
            searchProgress = "搜索失败：${t.message ?: t.javaClass.simpleName}"
        }
        searching = false
    }
    val matchedDirs = remember(directories, query) {
        if (query.isBlank()) emptyList() else directories.filter { fuzzyMatches(it.name, query) }
    }
    val searchActive = showSearch && query.isNotBlank()

    // 搜索框打开时：系统返回键退出搜索（而不是退出应用）
    BackHandler(enabled = showSearch) {
        showSearch = false
        query = ""
    }
    // 多选模式：系统返回键先退出多选
    BackHandler(enabled = selectionMode) {
        exitDirectorySelection()
    }

    // 目录列表变化（例如批量移除后）时清理失效的选中项；全部失效则退出多选
    LaunchedEffect(directories) {
        val validIds = directories.map { it.id }.toSet()
        val cleaned = selectedDirIds.filter { it in validIds }.toSet()
        if (cleaned != selectedDirIds) selectedDirIds = cleaned
        if (selectionMode && cleaned.isEmpty()) selectionMode = false
    }

    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                busyLabel = "正在添加本地目录…"
                showBusy = true
                val result = repo.addLocalTreeDirectory(uri)
                showBusy = false
                result.onSuccess { dir ->
                    onDirectoriesChanged(repo.loadDirectories())
                    showMessage("已导入目录「${dir.name}」，未复制文件，瞬间完成")
                }.onFailure { e ->
                    showMessage(e.message ?: "导入目录失败")
                }
            }
        }
    }

    val filesLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            scope.launch {
                busyLabel = "正在添加所选漫画…"
                showBusy = true
                val result = repo.addLocalFilesDirectory(uris)
                showBusy = false
                result.onSuccess { dir ->
                    onDirectoriesChanged(repo.loadDirectories())
                    val skipped = uris.size - dir.files.size
                    showMessage("已导入「${dir.name}」共 ${dir.files.size} 本，无需复制文件" + if (skipped > 0) "（已忽略 $skipped 个不支持的格式）" else "")
                }.onFailure { e ->
                    showMessage(e.message ?: "导入文件失败")
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (!selectionMode && loaded && directories.isNotEmpty()) {
                // 右下角导入按钮只保留加号图标（不再展示“导入漫画”文字）
                FloatingActionButton(
                    onClick = { showSourceDialog = true },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "导入漫画", modifier = Modifier.size(28.dp))
                }
            }
        },
    ) { inner ->
        Box(modifier = Modifier.fillMaxSize().padding(inner)) {
            Column(modifier = Modifier.fillMaxSize()) {
                LibraryHeader(
                    directoryCount = directories.size,
                    loaded = loaded,
                    refreshing = refreshing,
                    onOpenSettings = onOpenSettings,
                    onOpenDownloadManager = onOpenDownloadManager,
                    onRefresh = { refreshLibrary() },
                    prefs = display,
                    onPrefsChange = updateDisplay,
                    searchActive = showSearch,
                    searchQuery = query,
                    onSearchQueryChange = { query = it },
                    onClearSearch = { query = "" },
                    onToggleSearch = {
                        if (selectionMode) exitDirectorySelection()
                        showSearch = !showSearch
                        if (!showSearch) query = ""
                    },
                )
                if (selectionMode) {
                    // 与子目录页完全相同的顶部多选操作栏（紧接标题栏下方）：全选 / 下载 / 删除 / 关闭
                    SelectionBar(
                        count = selectedDirs.size,
                        onDownload = { downloadSelectedDirectories() },
                        onSelectAll = {
                            selectedDirIds = if (allDirsSelected) emptySet() else directories.map { it.id }.toSet()
                        },
                        onDelete = { requestDeleteSelectedDirectories() },
                        onCancel = { exitDirectorySelection() },
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        QuickLinkChip(Icons.Rounded.History, "历史记录", onOpenHistory)
                        QuickLinkChip(Icons.Rounded.Favorite, "我的收藏", onOpenFavorites)
                        QuickLinkChip(Icons.Rounded.FileDownload, "已下载", onOpenDownloaded)
                    }
                    if (loaded && directories.isNotEmpty()) {
                        DisplayControlsBar(prefs = display, onChange = updateDisplay)
                    }
                    if (!showSearch && sortLoading) {
                        Text(
                            text = sortMetaLabel.ifEmpty { "正在读取目录的修改时间/大小…" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, top = 2.dp),
                        )
                    }
                }
                when {
                    !loaded -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(32.dp), strokeWidth = 2.5.dp)
                    }

                    searchActive -> SearchResultsView(
                        matchedDirs = matchedDirs,
                        comicHits = comicHits,
                        searching = searching,
                        searchProgress = searchProgress,
                        repo = repo,
                        prefs = display,
                        onOpenDirectory = onOpenDirectory,
                        onOpenComic = onOpenComicFromSearch,
                    )

                    directories.isEmpty() -> EmptyLibrary(
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 20.dp),
                        onImport = { showSourceDialog = true },
                    )

                    display.viewMode == ViewMode.LIST -> DirectoryList(
                        directories = sortedDirectories,
                        repo = repo,
                        prefs = display,
                        selectionMode = selectionMode,
                        selectedIds = selectedDirIds,
                        onDirectoryClick = { onDirectoryClick(it) },
                        onLongPress = { enterDirectorySelection(it) },
                    )

                    display.viewMode == ViewMode.STAGGERED -> DirectoryStaggered(
                        directories = sortedDirectories,
                        repo = repo,
                        prefs = display,
                        selectionMode = selectionMode,
                        selectedIds = selectedDirIds,
                        onDirectoryClick = { onDirectoryClick(it) },
                        onLongPress = { enterDirectorySelection(it) },
                    )

                    else -> DirectoryGrid(
                        directories = sortedDirectories,
                        repo = repo,
                        prefs = display,
                        selectionMode = selectionMode,
                        selectedIds = selectedDirIds,
                        onDirectoryClick = { onDirectoryClick(it) },
                        onLongPress = { enterDirectorySelection(it) },
                    )
                }
            }
            if (showBusy) BusyOverlay(busyLabel)
        }
    }

    if (showSourceDialog) {
        ImportSourceDialog(
            onDismiss = { showSourceDialog = false },
            onLocal = { showSourceDialog = false; showLocalDialog = true },
            onSmb = { showSourceDialog = false; showSmbDialog = true },
        )
    }
    if (showLocalDialog) {
        LocalImportDialog(
            onDismiss = { showLocalDialog = false },
            onPickFolder = { showLocalDialog = false; folderLauncher.launch(null) },
            onPickFiles = { showLocalDialog = false; filesLauncher.launch(arrayOf("*/*")) },
        )
    }
    if (showSmbDialog) {
        SmbImportDialog(
            repo = repo,
            onDismiss = { showSmbDialog = false },
            onAdded = { dir ->
                showSmbDialog = false
                onDirectoriesChanged(repo.loadDirectories())
                showMessage("已添加 SMB 目录「${dir.name}」，封面生成中…")
            },
        )
    }
    if (pendingDeleteDirs.isNotEmpty()) {
        val toDelete = pendingDeleteDirs
        AlertDialog(
            onDismissRequest = { pendingDeleteDirs = emptyList() },
            title = { Text(if (toDelete.size == 1) "移除目录？" else "移除所选 ${toDelete.size} 个目录？") },
            text = {
                Text(
                    buildString {
                        append("将从书架移除以下 ${toDelete.size} 个目录及其阅读进度入口：\n")
                        append(toDelete.take(8).joinToString("、") { "「${it.name}」" })
                        if (toDelete.size > 8) append(" 等")
                        append("。\n不会删除手机或电脑上的原始文件。")
                        if (toDelete.any { it.isSmb }) append("（SMB 已缓存的页面可在设置页的存储与缓存中清理）")
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val dirsToRemove = toDelete
                    scope.launch {
                        val updated = withContext(Dispatchers.IO) {
                            var list = directories
                            for (dir in dirsToRemove) {
                                if (dir.id in list.map { it.id }) list = repo.removeDirectory(dir.id)
                            }
                            list
                        }
                        pendingDeleteDirs = emptyList()
                        exitDirectorySelection()
                        onDirectoriesChanged(updated)
                        showMessage("已移除 ${dirsToRemove.size} 个目录")
                    }
                }) { Text(if (toDelete.size == 1) "移除" else "移除 ${toDelete.size} 个", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteDirs = emptyList() }) { Text("取消") } },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }
}

@Composable
private fun LibraryHeader(
    directoryCount: Int,
    loaded: Boolean,
    refreshing: Boolean,
    onOpenSettings: () -> Unit,
    onOpenDownloadManager: () -> Unit,
    onRefresh: () -> Unit,
    prefs: DisplayPrefs,
    onPrefsChange: (DisplayPrefs) -> Unit,
    searchActive: Boolean,
    onToggleSearch: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
) {
    Row(
        // 与 DirectoryScreen 顶部栏保持相同的 end/top/bottom 内边距：主页与子目录切换时右上角按钮位置不跳动。
        modifier = Modifier.fillMaxWidth().padding(start = 22.dp, end = 6.dp, top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text("萤页", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                when {
                    !loaded -> "正在整理书架…"
                    directoryCount == 0 -> "把漫画收进一只安静的匣子"
                    else -> "书架 · $directoryCount 个目录"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (searchActive) {
            // 标题保留在左侧并自动省略过长内容；紧凑搜索框紧邻搜索按钮左侧，不遮挡标题与下方控制条。
            Spacer(Modifier.width(6.dp))
            HeaderSearchField(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                onClear = onClearSearch,
                placeholder = "搜索目录名、漫画标题（空格分隔多词）",
            )
        }
        IconButton(onClick = onToggleSearch) {
            Icon(Icons.Rounded.Search, contentDescription = if (searchActive) "关闭搜索" else "搜索", tint = if (searchActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground)
        }
        if (loaded && directoryCount > 0) {
            SortMenuButton(prefs = prefs, onChange = onPrefsChange)
        }
        IconButton(onClick = onOpenDownloadManager) {
            Icon(Icons.Rounded.FileDownload, contentDescription = "下载管理", tint = MaterialTheme.colorScheme.onBackground)
        }
        IconButton(onClick = onRefresh, enabled = loaded && !refreshing) {
            Icon(Icons.Rounded.Refresh, contentDescription = "刷新", tint = MaterialTheme.colorScheme.onBackground)
        }
        IconButton(onClick = onOpenSettings) {
            Icon(Icons.Rounded.Settings, contentDescription = "设置", tint = MaterialTheme.colorScheme.onBackground)
        }
    }
}

@Composable
private fun QuickLinkChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.height(34.dp),
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun SearchInputBar(query: String, onQueryChange: (String) -> Unit, onClear: () -> Unit) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    // 点击搜索图标后自动聚焦并弹出软键盘
    LaunchedEffect(Unit) {
        delay(120)
        runCatching { focusRequester.requestFocus() }
        keyboard?.show()
    }
    DisposableEffect(Unit) {
        onDispose { keyboard?.hide() }
    }
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            placeholder = { Text("搜索目录名、漫画标题（空格分隔多词）", style = MaterialTheme.typography.bodyMedium) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = onClear) { Icon(Icons.Rounded.Close, contentDescription = "清空搜索") }
                }
            },
            textStyle = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun SearchSectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp),
    )
}

@Composable
private fun SearchStatusRow(searching: Boolean, searchProgress: String, matchedDirs: Int) {
    if (searching) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                searchProgress.ifEmpty { "正在搜索漫画标题…" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        Text(
            if (matchedDirs == 0) "没有找到匹配的目录或漫画标题" else "没有找到匹配的漫画标题",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
        )
    }
}

/** 搜索结果：目录命中用行显示；漫画命中严格按全局展示形式（网格 / 瀑布流 / 列表）渲染。 */
@Composable
private fun SearchResultsView(
    matchedDirs: List<LibraryDirectory>,
    comicHits: List<ComicSearchHit>,
    searching: Boolean,
    searchProgress: String,
    repo: LibraryRepository,
    prefs: DisplayPrefs,
    onOpenDirectory: (LibraryDirectory) -> Unit,
    onOpenComic: (ComicSearchHit) -> Unit,
) {
    val hitsWithItems = comicHits.map { hit -> hit to BrowserItem(hit.comic, subtitle = hit.location) }
    val coloredDirs = matchedDirs
    when (prefs.viewMode) {
        ViewMode.STAGGERED -> LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(prefs.staggerColumns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 110.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalItemSpacing = 8.dp,
        ) {
            if (coloredDirs.isNotEmpty()) {
                item(key = "label-dirs", span = StaggeredGridItemSpan.FullLine) { SearchSectionLabel("匹配的目录（${coloredDirs.size}）") }
                staggeredItems(coloredDirs, key = { "search-dir:${it.id}" }, span = { StaggeredGridItemSpan.FullLine }) { dir ->
                    Box(modifier = Modifier.padding(vertical = 3.dp)) { SearchDirectoryRow(dir) { onOpenDirectory(dir) } }
                }
            }
            item(key = "label-comics", span = StaggeredGridItemSpan.FullLine) { SearchSectionLabel("匹配的漫画（${comicHits.size}${if (searching) "，搜索中…" else ""}）") }
            if (searching || comicHits.isEmpty()) {
                item(key = "search-status", span = StaggeredGridItemSpan.FullLine) { SearchStatusRow(searching, searchProgress, coloredDirs.size) }
            }
            staggeredItems(hitsWithItems, key = { "search-comic:${it.first.comic.id}" }) { (hit, item) ->
                ComicBrowserCard(
                    item = item, repo = repo, showNames = prefs.showNames,
                    aspect = waterfallAspect(item.comic.id, "comic"),
                    showStats = true, showPages = prefs.showPages, showSizes = prefs.showSizes,
                    onClick = { onOpenComic(hit) },
                )
            }
        }

        ViewMode.LIST -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (coloredDirs.isNotEmpty()) {
                item(key = "label-dirs") { SearchSectionLabel("匹配的目录（${coloredDirs.size}）") }
                lazyItems(coloredDirs, key = { "search-dir:${it.id}" }) { dir ->
                    SearchDirectoryRow(dir) { onOpenDirectory(dir) }
                }
            }
            item(key = "label-comics") { SearchSectionLabel("匹配的漫画（${comicHits.size}${if (searching) "，搜索中…" else ""}）") }
            if (searching || comicHits.isEmpty()) {
                item(key = "search-status") { SearchStatusRow(searching, searchProgress, coloredDirs.size) }
            }
            lazyItems(hitsWithItems, key = { "search-comic:${it.first.comic.id}" }) { (hit, item) ->
                ComicBrowserListRow(item = item, repo = repo, prefs = prefs, showStats = true, onClick = { onOpenComic(hit) })
            }
        }

        else -> LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = prefs.gridMinSizeDp.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 110.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (coloredDirs.isNotEmpty()) {
                item(key = "label-dirs", span = { GridItemSpan(maxLineSpan) }) { SearchSectionLabel("匹配的目录（${coloredDirs.size}）") }
                gridItems(coloredDirs, key = { "search-dir:${it.id}" }, span = { GridItemSpan(maxLineSpan) }) { dir ->
                    Box(modifier = Modifier.padding(vertical = 3.dp)) { SearchDirectoryRow(dir) { onOpenDirectory(dir) } }
                }
            }
            item(key = "label-comics", span = { GridItemSpan(maxLineSpan) }) { SearchSectionLabel("匹配的漫画（${comicHits.size}${if (searching) "，搜索中…" else ""}）") }
            if (searching || comicHits.isEmpty()) {
                item(key = "search-status", span = { GridItemSpan(maxLineSpan) }) { SearchStatusRow(searching, searchProgress, coloredDirs.size) }
            }
            gridItems(hitsWithItems, key = { "search-comic:${it.first.comic.id}" }) { (hit, item) ->
                ComicBrowserCard(
                    item = item, repo = repo, showNames = prefs.showNames, aspect = 0.74f,
                    showStats = true, showPages = prefs.showPages, showSizes = prefs.showSizes,
                    onClick = { onOpenComic(hit) },
                )
            }
        }
    }
}

@Composable
private fun SearchDirectoryRow(dir: LibraryDirectory, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (dir.isSmb) Icons.Rounded.Lan else Icons.Rounded.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(dir.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(directoryHint(dir), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SearchComicRow(hit: ComicSearchHit, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(listOf(Color(0xFFFFE3BC), Color(0xFFF4C58A)))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = Color(0xFF9A4A12).copy(alpha = 0.75f), modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(hit.comic.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(hit.location, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun EmptyLibrary(modifier: Modifier = Modifier, onImport: () -> Unit) {
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 34.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(124.dp).clip(RoundedCornerShape(38.dp)).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f), modifier = Modifier.size(60.dp))
        }
        Spacer(Modifier.height(24.dp))
        Text("书架还空着", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(10.dp))
        Text(
            "点击「导入漫画」，选择本地文件夹或漫画压缩包（ZIP/CBZ、RAR/CBR、7z/CB7、TAR/CBT），或者添加一个 SMB 2/3 共享目录。\n首页只显示你导入的目录，点进目录即可看到其中的漫画；目录内的散装图片会自动聚合为一本「目录名（散图）」漫画。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(26.dp))
        Button(
            onClick = onImport,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(17.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("导入漫画", style = MaterialTheme.typography.titleSmall)
        }
        Spacer(Modifier.height(18.dp))
        Text("本地目录零拷贝 · 瞬间导入 · SMB 边看边缓存", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun directoryHint(dir: LibraryDirectory): String = when {
    dir.kind == KIND_SMB -> "SMB 2/3 · " + (dir.smbDir ?: "").replace('\\', '/').ifBlank { "共享根目录" }
    dir.kind == KIND_LOCAL_FILES -> "${dir.files.size} 本所选漫画"
    else -> "本地文件夹"
}

@Composable
private fun DirectoryGrid(
    directories: List<LibraryDirectory>,
    repo: LibraryRepository,
    prefs: DisplayPrefs,
    selectionMode: Boolean,
    selectedIds: Set<String>,
    onDirectoryClick: (LibraryDirectory) -> Unit,
    onLongPress: (LibraryDirectory) -> Unit,
) {
    val state = rememberLazyGridState()
    // 排序字段或升降序变化后回到列表最顶层（首次组合/其他显示偏好变化不触发）。
    LaunchedEffect(prefs.sortField, prefs.sortAscending) {
        if (state.firstVisibleItemIndex != 0 || state.firstVisibleItemScrollOffset != 0) {
            state.scrollToItem(0, 0)
        }
    }
    LazyVerticalGrid(
        state = state,
        columns = GridCells.Adaptive(minSize = prefs.gridMinSizeDp.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 108.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        gridItems(directories, key = { it.id }) { dir ->
            DirectoryCard(
                dir = dir,
                repo = repo,
                showNames = prefs.showNames,
                aspect = 0.74f,
                selectionMode = selectionMode,
                selected = dir.id in selectedIds,
                onClick = { onDirectoryClick(dir) },
                onLongClick = { onLongPress(dir) },
            )
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun DirectoryStaggered(
    directories: List<LibraryDirectory>,
    repo: LibraryRepository,
    prefs: DisplayPrefs,
    selectionMode: Boolean,
    selectedIds: Set<String>,
    onDirectoryClick: (LibraryDirectory) -> Unit,
    onLongPress: (LibraryDirectory) -> Unit,
) {
    val state = rememberLazyStaggeredGridState()
    // 排序字段或升降序变化后回到列表最顶层（首次组合/其他显示偏好变化不触发）。
    LaunchedEffect(prefs.sortField, prefs.sortAscending) {
        if (state.firstVisibleItemIndex != 0 || state.firstVisibleItemScrollOffset != 0) {
            state.scrollToItem(0, 0)
        }
    }
    LazyVerticalStaggeredGrid(
        state = state,
        columns = StaggeredGridCells.Fixed(prefs.staggerColumns),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 108.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalItemSpacing = 10.dp,
    ) {
        staggeredItems(directories, key = { it.id }) { dir ->
            DirectoryCard(
                dir = dir,
                repo = repo,
                showNames = prefs.showNames,
                aspect = waterfallAspect(dir.id, "dir"),
                selectionMode = selectionMode,
                selected = dir.id in selectedIds,
                onClick = { onDirectoryClick(dir) },
                onLongClick = { onLongPress(dir) },
            )
        }
    }
}

@Composable
private fun DirectoryList(
    directories: List<LibraryDirectory>,
    repo: LibraryRepository,
    prefs: DisplayPrefs,
    selectionMode: Boolean,
    selectedIds: Set<String>,
    onDirectoryClick: (LibraryDirectory) -> Unit,
    onLongPress: (LibraryDirectory) -> Unit,
) {
    val state = rememberLazyListState()
    // 排序字段或升降序变化后回到列表最顶层（首次组合/其他显示偏好变化不触发）。
    LaunchedEffect(prefs.sortField, prefs.sortAscending) {
        if (state.firstVisibleItemIndex != 0 || state.firstVisibleItemScrollOffset != 0) {
            state.scrollToItem(0, 0)
        }
    }
    LazyColumn(
        state = state,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        lazyItems(directories, key = { it.id }) { dir ->
            DirectoryListRow(
                dir = dir,
                repo = repo,
                prefs = prefs,
                selectionMode = selectionMode,
                selected = dir.id in selectedIds,
                onClick = { onDirectoryClick(dir) },
                onLongClick = { onLongPress(dir) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DirectoryCard(
    dir: LibraryDirectory,
    repo: LibraryRepository,
    showNames: Boolean,
    aspect: Float,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
) {
    // 从子目录返回主页时目录卡片会重新创建：首帧直接使用内存缓存中已加载的封面，避免闪回默认占位图。
    val cachedCover = remember(dir.id) {
        runCatching { repo.peekDirectoryCover(dir)?.asImageBitmap() }.getOrNull()
    }
    val cover by produceState<ImageBitmap?>(initialValue = cachedCover, key1 = dir.id) {
        // 防抖：快速滑动掠过的目录卡片不发起 SMB 封面请求/解码
        delay(90)
        value = withContext(Dispatchers.IO) {
            runCatching { repo.loadDirectoryCover(dir) }.getOrNull()?.asImageBitmap()
        }
    }
    // 只裁剪封面圆角；不要把整个 Column（含标题）一起 clip，否则标题左下角会被圆角裁掉。长按 = 进入多选。
    Column(modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(aspect.coerceIn(0.5f, 1.6f)).clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFFFE3BC), Color(0xFFF4C58A)))),
        ) {
            val bmp = cover
            if (bmp != null) {
                Image(bitmap = bmp, contentDescription = "目录 ${dir.name} 封面", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        if (dir.isSmb) Icons.Rounded.Lan else Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = Color(0xFF9A4A12).copy(alpha = 0.65f),
                        modifier = Modifier.size(46.dp),
                    )
                }
            }
            Surface(shape = RoundedCornerShape(50), color = Color(0xCC231B14), modifier = Modifier.align(Alignment.TopStart).padding(8.dp)) {
                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (dir.isSmb) Icons.Rounded.Lan else Icons.Rounded.FolderOpen, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (dir.isSmb) "SMB 2/3" else "本地目录", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
            // 右上角不再显示删除图标；仅在多选模式显示勾选圆点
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
        if (showNames) {
            Spacer(Modifier.height(8.dp))
            Text(
                dir.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 1.dp),
            )
            Spacer(Modifier.height(2.dp))
            Text(directoryHint(dir), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 6.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DirectoryListRow(
    dir: LibraryDirectory,
    repo: LibraryRepository,
    prefs: DisplayPrefs,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
) {
    val cachedCover = remember(dir.id) {
        runCatching { repo.peekDirectoryCover(dir)?.asImageBitmap() }.getOrNull()
    }
    val cover by produceState<ImageBitmap?>(initialValue = cachedCover, key1 = dir.id) {
        // 防抖：快速滑动掠过的目录卡片不发起 SMB 封面请求/解码
        delay(90)
        value = withContext(Dispatchers.IO) {
            runCatching { repo.loadDirectoryCover(dir) }.getOrNull()?.asImageBitmap()
        }
    }
    val thumbHeight = prefs.listCoverHeightDp.dp
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.height(thumbHeight).aspectRatio(0.74f).clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFFFE3BC), Color(0xFFF4C58A)))),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = cover
                if (bmp != null) {
                    Image(bitmap = bmp, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(if (dir.isSmb) Icons.Rounded.Lan else Icons.Rounded.FolderOpen, contentDescription = null, tint = Color(0xFF9A4A12).copy(alpha = 0.65f), modifier = Modifier.size(26.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(dir.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Text(directoryHint(dir), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (selectionMode) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier.size(24.dp).clip(CircleShape)
                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) Text("✓", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
