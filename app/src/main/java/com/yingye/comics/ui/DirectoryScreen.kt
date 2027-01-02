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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yingye.comics.data.ComicRef
import com.yingye.comics.data.DirEntry
import com.yingye.comics.data.DisplayPrefs
import com.yingye.comics.data.DisplayPrefsStore
import com.yingye.comics.data.DownloadCenter
import com.yingye.comics.data.DownloadRequest
import com.yingye.comics.data.DownloadService
import com.yingye.comics.data.folderFavoriteKey
import com.yingye.comics.data.folderListSubtitle
import com.yingye.comics.data.formatBytes
import com.yingye.comics.data.KIND_LOCAL_FILES
import com.yingye.comics.data.LibraryDirectory
import com.yingye.comics.data.LibraryRepository
import com.yingye.comics.data.SmbDefaults
import com.yingye.comics.data.SortField
import com.yingye.comics.data.ViewMode
import com.yingye.comics.data.aggregateFolderSizes
import com.yingye.comics.data.fuzzyMatches
import com.yingye.comics.data.sortDirEntries
import com.yingye.comics.data.waterfallAspect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 目录内部：浏览子文件夹与漫画。
 * 顶部含显示控制条（尺寸滑块 / 名称开关 / 网格·瀑布流·列表），全局与首页共用并持久化。
 * 子目录卡片有封面（取子目录内随机漫画首帧，失败自动重试）与左上角纯文件夹图标徽标（不再显示“目录”文字）。
 */
@OptIn(ExperimentalFoundationApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun DirectoryScreen(
    directory: LibraryDirectory,
    initialPath: String,
    /** 导航根路径：主页进入为 ""；从收藏打开某个子目录时为该子目录路径，到达此路径后再返回应回到来源页而非父目录。 */
    rootPath: String = "",
    repo: LibraryRepository,
    onBack: () -> Unit,
    onPathChanged: (String) -> Unit,
    onOpenComic: (ComicRef, String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDownloadManager: () -> Unit,
) {
    val context = LocalContext.current
    val displayStore = remember { DisplayPrefsStore(context.applicationContext) }
    var display by remember { mutableStateOf(displayStore.load()) }
    val updateDisplay: (DisplayPrefs) -> Unit = { prefs ->
        display = prefs
        displayStore.save(prefs)
    }

    var currentPath by remember(directory.id) { mutableStateOf(initialPath) }
    val normalizedRootPath = remember(directory.id, rootPath) { rootPath.trim('/') }
    val atDirectoryRoot = currentPath.trim('/') == normalizedRootPath
    var entries by remember(directory.id) { mutableStateOf<List<DirEntry>>(emptyList()) }
    /** entries 实际对应的路径：路径切换后只有成功加载新路径数据才允许列表挂载，避免旧数据把恢复中的滚动位置夹紧。 */
    var loadedPath by remember(directory.id) { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadTick by remember { mutableIntStateOf(0) }
    var showSearch by remember(directory.id, currentPath) { mutableStateOf(false) }
    var query by remember(directory.id, currentPath) { mutableStateOf("") }
    var folderSizes by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var sizeLoading by remember { mutableStateOf(false) }
    // 每个目录路径+视图模式各自记住滚动位置（首个可见条目索引 + 偏移），并持久化到仓库偏好：
    // 跨目录页重建/从阅读器或设置返回也能恢复；每次进入路径/视图都新建带初始位置的新 Lazy 状态。
    val savedScroll = remember(directory.id) { mutableMapOf<String, DirectoryScrollPos>() }
    fun scrollKey(path: String, mode: ViewMode): String = "${mode.name}|$path"
    fun savedPosition(path: String, mode: ViewMode): DirectoryScrollPos? {
        val key = scrollKey(path, mode)
        savedScroll[key]?.let { return it }
        val persisted = runCatching { repo.getSavedScrollPosition(directory.id, mode.name, path) }.getOrNull() ?: return null
        val pos = DirectoryScrollPos(persisted.first, persisted.second)
        savedScroll[key] = pos
        return pos
    }
    val listState = remember(directory.id, currentPath, display.viewMode) {
        val s = if (display.viewMode == ViewMode.LIST) savedPosition(currentPath, ViewMode.LIST) else null
        LazyListState(s?.index ?: 0, s?.offset ?: 0)
    }
    val staggeredState = remember(directory.id, currentPath, display.viewMode) {
        val s = if (display.viewMode == ViewMode.STAGGERED) savedPosition(currentPath, ViewMode.STAGGERED) else null
        LazyStaggeredGridState(s?.index ?: 0, s?.offset ?: 0)
    }
    val gridState = remember(directory.id, currentPath, display.viewMode) {
        val s = if (display.viewMode == ViewMode.GRID) savedPosition(currentPath, ViewMode.GRID) else null
        LazyGridState(s?.index ?: 0, s?.offset ?: 0)
    }
    val scope = rememberCoroutineScope()
    // 排序变化后需要回到列表最顶层：标记由恢复 effect 消费，同时用 tick 取消尚未完成的旧位置恢复，
    // 避免“恢复上次滚动位置”和排序回到顶部互相覆盖。
    var scrollResetTick by remember(directory.id) { mutableIntStateOf(0) }
    var resetScrollToTopPending by remember(directory.id) { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    var selectionMode by remember(directory.id, currentPath) { mutableStateOf(false) }
    var selectedIds by remember(directory.id, currentPath) { mutableStateOf<Set<String>>(emptySet()) }
    var selectedFolderPaths by remember(directory.id, currentPath) { mutableStateOf<Set<String>>(emptySet()) }
    var favoriteIds by remember(directory.id, currentPath) { mutableStateOf(repo.favoriteIds()) }
    var favoriteFolderKeys by remember(directory.id, currentPath) { mutableStateOf(repo.favoriteFolderKeys()) }
    var coverWorking by remember { mutableStateOf(false) }
    val downloadedRevision by DownloadCenter.revision.collectAsState()
    val downloadedIds = remember(directory.id, downloadedRevision) { repo.downloadedOriginalIds() }

    LaunchedEffect(currentPath) { onPathChanged(currentPath) }

    // 只在滚动停止时保存一次（isScrollInProgress 仅开始/结束时变化，不是每帧回调）；不再在 onDispose 保存，
    // 因为离开组合时 Lazy 状态可能已被回收，迟到的 onDispose 读数可能为 0 并覆盖之前正确的保存值（导致偶发回顶部）。
    fun saveCurrentScroll() {
        val pos = when (display.viewMode) {
            ViewMode.LIST -> DirectoryScrollPos(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
            ViewMode.STAGGERED -> DirectoryScrollPos(staggeredState.firstVisibleItemIndex, staggeredState.firstVisibleItemScrollOffset)
            else -> DirectoryScrollPos(gridState.firstVisibleItemIndex, gridState.firstVisibleItemScrollOffset)
        }
        val key = scrollKey(currentPath, display.viewMode)
        savedScroll[key] = pos
        runCatching { repo.saveScrollPosition(directory.id, display.viewMode.name, currentPath, pos.index, pos.offset) }
    }
    LaunchedEffect(directory.id, currentPath, display.viewMode, listState, gridState, staggeredState) {
        when (display.viewMode) {
            ViewMode.LIST -> snapshotFlow { listState.isScrollInProgress }.collectLatest { scrolling -> if (!scrolling) saveCurrentScroll() }
            ViewMode.STAGGERED -> snapshotFlow { staggeredState.isScrollInProgress }.collectLatest { scrolling -> if (!scrolling) saveCurrentScroll() }
            else -> snapshotFlow { gridState.isScrollInProgress }.collectLatest { scrolling -> if (!scrolling) saveCurrentScroll() }
        }
    }

    // 数据加载完成（列表真正以正确父目录条目挂载）后，再显式恢复到保存的索引与像素偏移，保证多次返回都稳定。
    // 排序变化时优先执行回到顶部：清掉当前路径+视图的旧滚动记录并定位到 (0, 0)，不恢复旧位置。
    LaunchedEffect(loading, error, currentPath, display.viewMode, listState, gridState, staggeredState, scrollResetTick) {
        if (loading || error != null) return@LaunchedEffect
        if (resetScrollToTopPending) {
            resetScrollToTopPending = false
            val key = scrollKey(currentPath, display.viewMode)
            savedScroll[key] = DirectoryScrollPos(0, 0)
            runCatching { repo.saveScrollPosition(directory.id, display.viewMode.name, currentPath, 0, 0) }
            withFrameNanos { }
            when (display.viewMode) {
                ViewMode.LIST -> runCatching { listState.scrollToItem(0, 0) }
                ViewMode.STAGGERED -> runCatching { staggeredState.scrollToItem(0, 0) }
                else -> runCatching { gridState.scrollToItem(0, 0) }
            }
            return@LaunchedEffect
        }
        val saved = savedPosition(currentPath, display.viewMode) ?: return@LaunchedEffect
        withFrameNanos { }
        val index = saved.index.coerceAtLeast(0)
        when (display.viewMode) {
            ViewMode.LIST -> {
                if (listState.firstVisibleItemIndex != index || listState.firstVisibleItemScrollOffset != saved.offset) {
                    runCatching { listState.scrollToItem(index, saved.offset) }
                }
            }

            ViewMode.STAGGERED -> runCatching { staggeredState.scrollToItem(index, saved.offset) }
            else -> runCatching { gridState.scrollToItem(index, saved.offset) }
        }
    }

    LaunchedEffect(directory.id, currentPath, reloadTick) {
        loading = true
        error = null
        val pathBeingLoaded = currentPath
        val result = repo.browseDirectory(directory, pathBeingLoaded)
        result.onSuccess {
            entries = it
            loadedPath = pathBeingLoaded
        }.onFailure {
            entries = emptyList()
            loadedPath = pathBeingLoaded
            error = it.message ?: it.javaClass.simpleName
        }
        loading = false
    }

    // 子目录大小角标（showSizes）与按大小排序都需要目录体积：只有显示大小或按大小排序时才在后台读取档案索引并汇总，
    // 隐藏大小时不再做无谓的大小统计。索引首次可能较慢（有缓存后很快），不阻塞目录卡片展示，汇总完成后角标自动刷新。
    LaunchedEffect(directory.id, currentPath, reloadTick, entries, display.showSizes, display.sortField) {
        val needFolderSizes = display.showSizes || display.sortField == SortField.SIZE
        if (!needFolderSizes || entries.none { it is DirEntry.Folder }) {
            folderSizes = emptyMap()
            sizeLoading = false
            return@LaunchedEffect
        }
        sizeLoading = true
        folderSizes = try {
            val index = repo.getArchiveIndex(directory).getOrNull().orEmpty()
            aggregateFolderSizes(index)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (t: Throwable) {
            emptyMap()
        }
        sizeLoading = false
    }

    val sortedEntries = remember(entries, display.sortField, display.sortAscending, folderSizes) {
        sortDirEntries(entries, foldersFirst = true, field = display.sortField, ascending = display.sortAscending) { path ->
            folderSizes[path] ?: 0L
        }
    }
    val visibleEntries = remember(sortedEntries, showSearch, query) {
        if (!showSearch || query.isBlank()) sortedEntries else sortedEntries.filter { e ->
            val title = when (e) {
                is DirEntry.Folder -> e.name
                is DirEntry.Comic -> e.ref.title
            }
            fuzzyMatches(title, query)
        }
    }

    val selectableComics = entries.filterIsInstance<DirEntry.Comic>().map { it.ref }
    val selectableFolders = entries.filterIsInstance<DirEntry.Folder>()
    val selectedComics = selectableComics.filter { it.id in selectedIds }
    val selectedFolders = selectableFolders.filter { it.path in selectedFolderPaths }
    val selectedCount = selectedComics.size + selectedFolders.size
    val allSelectedFavorite = selectedCount > 0 &&
        selectedComics.all { it.id in favoriteIds } &&
        selectedFolders.all { folderFavoriteKey(directory.id, it.path) in favoriteFolderKeys }

    fun exitSelection() {
        selectionMode = false
        selectedIds = emptySet()
        selectedFolderPaths = emptySet()
    }

    fun toggleComicSelection(comic: ComicRef) {
        val next = if (comic.id in selectedIds) selectedIds - comic.id else selectedIds + comic.id
        selectedIds = next
        if (next.isEmpty() && selectedFolderPaths.isEmpty()) selectionMode = false
    }

    fun toggleFolderSelection(path: String) {
        val next = if (path in selectedFolderPaths) selectedFolderPaths - path else selectedFolderPaths + path
        selectedFolderPaths = next
        if (selectedIds.isEmpty() && next.isEmpty()) selectionMode = false
    }

    /** 多选（漫画 + 子目录）→ 后台混合任务：所选漫画直接下载；所选目录递归统计其中全部漫画后一起下载。 */
    fun startDownload() {
        if (selectedCount == 0) return
        if (repo.getDownloadTarget() == null) {
            Toast.makeText(context, "请先在 设置 → 下载 中选择默认下载文件夹", Toast.LENGTH_LONG).show()
            return
        }
        val requests = selectedComics.map { DownloadRequest(it, currentPath, directory.name) }
        val folders = selectedFolders.map { directory to it.path }
        val ok = runCatching {
            DownloadService.startMixed(context.applicationContext, requests, folders, label = "目录 ${directory.name}")
        }.isSuccess
        val desc = buildString {
            if (requests.isNotEmpty()) append("${requests.size} 本漫画")
            if (folders.isNotEmpty()) {
                if (isNotEmpty()) append(" + ")
                append("${folders.size} 个目录（递归其中全部漫画）")
            }
        }
        Toast.makeText(
            context,
            if (ok) "已加入后台下载队列：$desc，会按原目录结构保存，可在通知栏查看进度"
            else "无法启动后台下载，请保持应用在前台再试",
            Toast.LENGTH_LONG,
        ).show()
        if (ok) exitSelection()
    }

    val onComicClick: (ComicRef) -> Unit = { comic ->
        if (selectionMode) {
            toggleComicSelection(comic)
        } else {
            // 打开阅读器前保存位置；阅读器返回后目录页重建，从仓库持久化位置恢复（不再回到顶部）
            saveCurrentScroll()
            onOpenComic(comic, currentPath)
        }
    }
    val onComicLongPress: (ComicRef) -> Unit = { comic ->
        keyboard?.hide()
        selectionMode = true
        selectedIds = selectedIds + comic.id
    }
    val onFolderClick: (DirEntry.Folder) -> Unit = { folder ->
        if (selectionMode) {
            toggleFolderSelection(folder.path)
        } else {
            saveCurrentScroll()
            currentPath = folder.path
        }
    }
    val onFolderLongPress: (DirEntry.Folder) -> Unit = { folder ->
        keyboard?.hide()
        selectionMode = true
        selectedFolderPaths = selectedFolderPaths + folder.path
    }

    /** 把所选漫画的封面设置成当前目录的封面（即上一级列表中当前目录的缩略图）。 */
    fun setCoverFromComic(comic: ComicRef) {
        if (coverWorking) return
        coverWorking = true
        val targetLabel = if (currentPath.isEmpty()) directory.name else currentPath.substringAfterLast('/')
        Toast.makeText(context, "正在读取封面…", Toast.LENGTH_SHORT).show()
        scope.launch {
            val result = repo.setDirectoryCoverFromComic(directory, currentPath, comic)
            coverWorking = false
            result.onSuccess {
                Toast.makeText(context, "已将「${comic.title}」的封面设置为「${targetLabel}」的封面", Toast.LENGTH_LONG).show()
                exitSelection()
            }.onFailure { e ->
                Toast.makeText(context, "设置封面失败：${e.message ?: e.javaClass.simpleName}", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** 把所选子目录的封面设置成当前目录的封面。 */
    fun setCoverFromFolder(folder: DirEntry.Folder) {
        if (coverWorking) return
        coverWorking = true
        val targetLabel = if (currentPath.isEmpty()) directory.name else currentPath.substringAfterLast('/')
        Toast.makeText(context, "正在读取封面…", Toast.LENGTH_SHORT).show()
        scope.launch {
            val result = repo.setDirectoryCoverFromFolder(directory, currentPath, folder.path)
            coverWorking = false
            result.onSuccess {
                Toast.makeText(context, "已将「${folder.name}」的封面设置为「${targetLabel}」的封面", Toast.LENGTH_LONG).show()
                exitSelection()
            }.onFailure { e ->
                Toast.makeText(context, "设置封面失败：${e.message ?: e.javaClass.simpleName}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // 到达导航根（例如从收藏直接进入的收藏子目录）时不再向上取父目录，交给 onBack 返回来源页（收藏/书架）
    BackHandler(enabled = currentPath.isNotEmpty() && !atDirectoryRoot && !showSearch && !selectionMode) {
        saveCurrentScroll()
        parentPathWithinRoot(currentPath, normalizedRootPath)?.let { currentPath = it }
    }
    // 搜索框打开时：系统返回键退出搜索（不退出应用、不返回上一级）
    BackHandler(enabled = showSearch && !selectionMode) {
        showSearch = false
        query = ""
    }
    // 多选时：系统返回键先退出多选
    BackHandler(enabled = selectionMode) {
        exitSelection()
    }

    val goBackOrUp: () -> Unit = {
        val parent = parentPathWithinRoot(currentPath, normalizedRootPath)
        if (parent == null) {
            saveCurrentScroll()
            onBack()
        } else {
            saveCurrentScroll()
            currentPath = parent
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(
                // 右侧按钮内边距（end/top/bottom）与 LibraryScreen.LibraryHeader 保持一致，切换页面时按钮不位移。
                modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 6.dp, top = 4.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = {
                    when {
                        selectionMode -> exitSelection()
                        showSearch -> { showSearch = false; query = "" }
                        else -> goBackOrUp()
                    }
                }) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = when {
                            selectionMode -> "退出多选"
                            showSearch -> "退出搜索"
                            atDirectoryRoot && currentPath.isNotEmpty() -> "返回收藏页"
                            currentPath.isEmpty() -> "返回书架"
                            else -> "返回上一级"
                        },
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                    // 只显示目录名 / 当前子目录名；不再显示 “SMB 2/3 · \\host\share\...” 之类副标题
                    Text(
                        if (currentPath.isEmpty()) directory.name else currentPath.substringAfterLast('/'),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (showSearch) {
                    Spacer(Modifier.width(4.dp))
                    HeaderSearchField(
                        query = query,
                        onQueryChange = { query = it },
                        onClear = { query = "" },
                        placeholder = "搜索当前目录的子文件夹或漫画标题",
                    )
                }
                IconButton(onClick = {
                    showSearch = !showSearch
                    if (!showSearch) query = ""
                }) {
                    Icon(Icons.Rounded.Search, contentDescription = if (showSearch) "关闭搜索" else "搜索", tint = if (showSearch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground)
                }
                // 加载中也保留排序按钮（进入子目录、返回上一级、刷新时不再先消失再出现）；
                // 只有在加载完成后确认目录为空时才不显示。
                if (loading || entries.isNotEmpty()) {
                    SortMenuButton(prefs = display, onChange = { p ->
                        val sortChanged = p.sortField != display.sortField || p.sortAscending != display.sortAscending
                        updateDisplay(p)
                        if (sortChanged) {
                            resetScrollToTopPending = true
                            scrollResetTick++
                        }
                    })
                }
                IconButton(onClick = { saveCurrentScroll(); onOpenDownloadManager() }) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = "下载管理", tint = MaterialTheme.colorScheme.onBackground)
                }
                IconButton(onClick = { reloadTick++ }, enabled = !loading) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "刷新", tint = MaterialTheme.colorScheme.onBackground)
                }
                IconButton(onClick = { saveCurrentScroll(); onOpenSettings() }) {
                    Icon(Icons.Rounded.Settings, contentDescription = "设置", tint = MaterialTheme.colorScheme.onBackground)
                }
            }

            if (selectionMode) {
                SelectionBar(
                    count = selectedCount,
                    heartFilled = allSelectedFavorite,
                    heartDescription = if (allSelectedFavorite) "取消收藏所选" else "收藏所选",
                    onHeart = {
                        if (selectedCount > 0) {
                            val n = selectedCount
                            if (allSelectedFavorite) {
                                if (selectedComics.isNotEmpty()) repo.removeFavorites(selectedComics.map { it.id }.toSet())
                                if (selectedFolders.isNotEmpty()) repo.removeFavoriteFolders(selectedFolders.map { folderFavoriteKey(directory.id, it.path) }.toSet())
                                Toast.makeText(context, "已取消收藏 $n 项", Toast.LENGTH_SHORT).show()
                            } else {
                                if (selectedComics.isNotEmpty()) repo.addFavorites(selectedComics.map { it to currentPath })
                                if (selectedFolders.isNotEmpty()) repo.addFavoriteFolders(selectedFolders.map { directory to it.path })
                                Toast.makeText(context, "已收藏 $n 项（漫画 ${selectedComics.size} · 目录 ${selectedFolders.size}）", Toast.LENGTH_SHORT).show()
                            }
                            favoriteIds = repo.favoriteIds()
                            favoriteFolderKeys = repo.favoriteFolderKeys()
                            exitSelection()
                        }
                    },
                    onDownload = { startDownload() },
                    onSelectAll = {
                        selectedIds = selectableComics.map { it.id }.toSet()
                        selectedFolderPaths = selectableFolders.map { it.path }.toSet()
                    },
                    onCancel = { exitSelection() },
                )
            } else {
                if (!loading && error == null && entries.isNotEmpty()) {
                    DisplayControlsBar(prefs = display, onChange = { p ->
                        // 切换网格/瀑布流/列表前先保存当前视图的滚动位置
                        if (p.viewMode != display.viewMode) saveCurrentScroll()
                        updateDisplay(p)
                    })
                    if (display.sortField == SortField.SIZE && sizeLoading) {
                        Text(
                            "正在统计各子目录的大小…",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, top = 2.dp),
                        )
                    }
                }
            }

            when {
                loading || loadedPath != currentPath -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(modifier = Modifier.size(32.dp), strokeWidth = 2.5.dp)
                        Spacer(Modifier.height(12.dp))
                        Text("正在读取目录…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                error != null -> Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("无法读取这个目录", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                    Spacer(Modifier.height(6.dp))
                    Text(error ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    Row {
                        if (currentPath.isNotEmpty()) {
                            val parentPath = parentPathWithinRoot(currentPath, normalizedRootPath)
                            OutlinedButton(onClick = {
                                saveCurrentScroll()
                                if (parentPath == null) {
                                    onBack()
                                } else {
                                    currentPath = parentPath
                                }
                            }) { Text(if (parentPath == null) "返回" else "返回上一级") }
                            Spacer(Modifier.width(8.dp))
                        }
                        Button(onClick = { reloadTick++ }) { Text("重试") }
                    }
                }

                entries.isEmpty() -> Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("这个目录里没有子文件夹、可读压缩包或散图漫画", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(6.dp))
                    Text("试试进入其它子目录，或在「设置 → 漫画目录」中同步 / 修改这个目录。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }

                visibleEntries.isEmpty() -> Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("没有找到匹配的子文件夹或漫画", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(6.dp))
                    Text("试试其它关键词，或清空搜索查看全部内容。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }

                display.viewMode == ViewMode.LIST -> LazyColumn(
                    state = listState,
                    // 顶部留白放在 Lazy 视口外侧（固定）：contentPadding 的 top 会随内容滚动消失，上滑后封面会贴住上方的「名/网格」控制条。
                    modifier = Modifier.fillMaxSize().padding(top = 4.dp),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    lazyItems(visibleEntries, key = { entryKey(it) }) { entry ->
                        when (entry) {
                            is DirEntry.Folder -> FolderListRow(
                                directory = directory, repo = repo, prefs = display, name = entry.name, path = entry.path,
                                sizeBytes = folderSizes[entry.path] ?: 0L,
                                selectionMode = selectionMode, selected = entry.path in selectedFolderPaths,
                                onClick = { onFolderClick(entry) },
                                onLongClick = { onFolderLongPress(entry) },
                                onSetAsCover = { setCoverFromFolder(entry) },
                            )

                            is DirEntry.Comic -> ComicListRow(
                                comic = entry.ref, repo = repo, prefs = display,
                                selectionMode = selectionMode, selected = entry.ref.id in selectedIds,
                                downloaded = entry.ref.id in downloadedIds,
                                onClick = { onComicClick(entry.ref) },
                                onLongClick = { onComicLongPress(entry.ref) },
                                onSetAsCover = { setCoverFromComic(entry.ref) },
                            )
                        }
                    }
                }

                // 网格/瀑布流：上下与左右间距统一为基础间距 8dp（比原来更紧凑）。
                // 名称显示时，标题/进度文字位于卡片内部，所以封面之间的纵向留白会自然多出文字高度，正好符合需求。
                display.viewMode == ViewMode.STAGGERED -> LazyVerticalStaggeredGrid(
                    state = staggeredState,
                    columns = StaggeredGridCells.Fixed(display.staggerColumns),
                    // 固定顶部间距：与网格/列表一样放在滚动视口外侧，滚动时封面不会贴住上方控制条。
                    modifier = Modifier.fillMaxSize().padding(top = 8.dp),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 26.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalItemSpacing = 8.dp,
                ) {
                    staggeredItems(visibleEntries, key = { entryKey(it) }) { entry ->
                        when (entry) {
                            is DirEntry.Folder -> FolderCard(
                                directory = directory, repo = repo, name = entry.name, path = entry.path,
                                showNames = display.showNames, showSizes = display.showSizes, aspect = waterfallAspect(entry.path, "folder"),
                                sizeBytes = folderSizes[entry.path] ?: 0L,
                                selectionMode = selectionMode, selected = entry.path in selectedFolderPaths,
                                onClick = { onFolderClick(entry) },
                                onLongClick = { onFolderLongPress(entry) },
                                onSetAsCover = { setCoverFromFolder(entry) },
                            )

                            is DirEntry.Comic -> ComicCard(
                                comic = entry.ref, repo = repo, showNames = display.showNames, showPages = display.showPages, showSizes = display.showSizes,
                                aspect = waterfallAspect(entry.ref.id, "comic"),
                                selectionMode = selectionMode, selected = entry.ref.id in selectedIds,
                                downloaded = entry.ref.id in downloadedIds,
                                onClick = { onComicClick(entry.ref) },
                                onLongClick = { onComicLongPress(entry.ref) },
                                onSetAsCover = { setCoverFromComic(entry.ref) },
                            )
                        }
                    }
                }

                else -> LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = display.gridMinSizeDp.dp),
                    // 固定顶部间距：放在滚动视口外侧，保证向上滑动后「名/网格」下边框与封面之间仍保持与顶部相同的距离。
                    modifier = Modifier.fillMaxSize().padding(top = 8.dp),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 26.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    gridItems(visibleEntries, key = { entryKey(it) }) { entry ->
                        when (entry) {
                            is DirEntry.Folder -> FolderCard(
                                directory = directory, repo = repo, name = entry.name, path = entry.path,
                                showNames = display.showNames, showSizes = display.showSizes, aspect = 0.74f,
                                sizeBytes = folderSizes[entry.path] ?: 0L,
                                selectionMode = selectionMode, selected = entry.path in selectedFolderPaths,
                                onClick = { onFolderClick(entry) },
                                onLongClick = { onFolderLongPress(entry) },
                                onSetAsCover = { setCoverFromFolder(entry) },
                            )

                            is DirEntry.Comic -> ComicCard(
                                comic = entry.ref, repo = repo, showNames = display.showNames, showPages = display.showPages, showSizes = display.showSizes, aspect = 0.74f,
                                selectionMode = selectionMode, selected = entry.ref.id in selectedIds,
                                downloaded = entry.ref.id in downloadedIds,
                                onClick = { onComicClick(entry.ref) },
                                onLongClick = { onComicLongPress(entry.ref) },
                                onSetAsCover = { setCoverFromComic(entry.ref) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 目录页三种 Lazy 视图的可恢复滚动位置（首个可见条目索引 + 其中像素偏移）。 */
private data class DirectoryScrollPos(val index: Int, val offset: Int)

/**
 * 在目录导航的“根边界”内取上一级路径：
 *  - 普通从主页进入（rootPath=""）时，currentPath="a/b" → "a"，currentPath="a" → ""，根 "" → null（返回书架）。
 *  - 从收藏直接打开子目录（rootPath 等于该收藏目录路径）时，初始路径即返回边界 → null（返回来源页，不再跑到父目录）；
 *    若在其中又进入了更深子目录，则逐级返回到收藏目录后返回来源页。
 */
internal fun parentPathWithinRoot(currentPath: String, rootPath: String): String? {
    val current = currentPath.trim('/')
    val root = rootPath.trim('/')
    if (current.isEmpty() || current == root) return null
    val parent = current.substringBeforeLast('/', "")
    // 防御：根非空时不允许越过根边界（正常导航不会出现，异常路径按到达根处理，返回来源页）
    if (root.isNotEmpty() && parent != root && !parent.startsWith("$root/")) return null
    return parent
}

private fun entryKey(e: DirEntry): String = when (e) {
    is DirEntry.Folder -> "f:${e.path}"
    is DirEntry.Comic -> "c:${e.ref.id}"
}

private sealed interface CoverLoadState {
    data object Loading : CoverLoadState
    data class Success(val bitmap: ImageBitmap) : CoverLoadState
    data object Failed : CoverLoadState
}

/**
 * 子目录封面（仅真正失败时重试 2 次；SMB 请求由仓库层并发门控）。
 * 性能修复：原实现把“加载中”和“失败”都当作 null，1.2 秒未完成就尝试重试，SMB 排队较慢/快速滚动时会重复发起连接形成重试风暴；现区分状态。
 */
@Composable
private fun rememberFolderCoverImage(directory: LibraryDirectory, repo: LibraryRepository, path: String): ImageBitmap? {
    var attempt by remember(directory.id, path) { mutableIntStateOf(0) }
    // 从主页/上级目录切回本页时 Composable 会重新创建：先同步读取内存封面缓存作为初始值，
    // 首帧直接显示正常封面，避免先短暂显示默认占位图后再异步加载。
    val cachedCover = remember(directory.id, path) {
        runCatching { repo.peekFolderCover(directory, path)?.asImageBitmap() }.getOrNull()
    }
    val state by produceState<CoverLoadState>(
        initialValue = cachedCover?.let { CoverLoadState.Success(it) } ?: CoverLoadState.Loading,
        key1 = "${directory.id}:$path",
        key2 = attempt,
    ) {
        // 防抖：快速滑动经过的卡片停留不足 90ms 就直接取消，不发起无用的 SMB 连接/磁盘 JPEG 解码
        delay(90)
        value = withContext(Dispatchers.IO) {
            val bmp = runCatching { repo.loadFolderCover(directory, path) }.getOrNull()
            if (bmp != null) CoverLoadState.Success(bmp.asImageBitmap()) else CoverLoadState.Failed
        }
    }
    LaunchedEffect(state, attempt) {
        if (state is CoverLoadState.Failed && attempt < 2) {
            delay(1500L + attempt * 1500L)
            attempt += 1
        }
    }
    return (state as? CoverLoadState.Success)?.bitmap
}

/** 漫画封面（仅真正失败时重试 2 次；SMB 请求由仓库层并发门控、封面固定取第一页）。 */
@Composable
private fun rememberComicCoverImage(comic: ComicRef, repo: LibraryRepository): ImageBitmap? {
    var attempt by remember(comic.id) { mutableIntStateOf(0) }
    // 同上：页面切换重建时先用内存缓存中的已有封面，避免首帧回退为占位图。
    val cachedCover = remember(comic.id) {
        runCatching { repo.peekComicCover(comic)?.asImageBitmap() }.getOrNull()
    }
    val state by produceState<CoverLoadState>(
        initialValue = cachedCover?.let { CoverLoadState.Success(it) } ?: CoverLoadState.Loading,
        key1 = comic.id,
        key2 = attempt,
    ) {
        // 防抖：快速滑动经过的卡片停留不足 90ms 就直接取消，不发起无用的 SMB 连接/页解码/位图分配
        delay(90)
        value = withContext(Dispatchers.IO) {
            val bmp = runCatching { repo.loadComicCover(comic) }.getOrNull()
            if (bmp != null) CoverLoadState.Success(bmp.asImageBitmap()) else CoverLoadState.Failed
        }
    }
    LaunchedEffect(state, attempt) {
        if (state is CoverLoadState.Failed && attempt < 2) {
            delay(1500L + attempt * 1500L)
            attempt += 1
        }
    }
    return (state as? CoverLoadState.Success)?.bitmap
}

/** 子文件夹卡片：封面 + 左上角仅文件夹图标（无“目录”文字）；名称按显示偏好可隐藏。长按 = 下载整个目录。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderCard(
    directory: LibraryDirectory,
    repo: LibraryRepository,
    name: String,
    path: String,
    showNames: Boolean,
    showSizes: Boolean = true,
    aspect: Float,
    sizeBytes: Long = 0L,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onSetAsCover: () -> Unit = {},
) {
    val cover = rememberFolderCoverImage(directory, repo, path)
    // 只裁剪封面圆角；不要 clip 整个 Column，否则下方标题首字母的左下角会被圆角裁掉
    Column(modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(aspect.coerceIn(0.5f, 1.6f)).clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFFFE7C2), Color(0xFFF8D29A)))),
        ) {
            if (cover != null) {
                Image(bitmap = cover, contentDescription = "子目录 $name 封面", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = Color(0xFFD98A1F), modifier = Modifier.size(44.dp))
                }
            }
            // 左上角仅保留文件夹图标徽标（按要求去掉“目录”文字）
            Surface(shape = CircleShape, color = Color(0xB3231B14), modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
                Box(modifier = Modifier.padding(5.dp)) {
                    Icon(Icons.Rounded.Folder, contentDescription = "子目录", tint = Color.White, modifier = Modifier.size(14.dp))
                }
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
            // 长按进入多选后：缩略图中央显示“设置为封面”，点击把该子目录封面设为当前目录（上一级列表中的本目录）封面
            if (selectionMode) {
                Surface(onClick = onSetAsCover, shape = RoundedCornerShape(8.dp), color = Color(0xCC7A3E10), modifier = Modifier.align(Alignment.Center)) {
                    Text("设置为封面", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                }
            }
            // 目录缩略图只显示大小（右下角），不显示页数
            if (showSizes && sizeBytes > 0L) {
                Surface(shape = RoundedCornerShape(6.dp), color = Color(0xB31A1512), modifier = Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 6.dp)) {
                    Text(formatBytes(sizeBytes), style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                }
            }
        }
        if (showNames) {
            Spacer(Modifier.height(6.dp))
            Text(
                name,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 1.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ComicCard(
    comic: ComicRef,
    repo: LibraryRepository,
    showNames: Boolean,
    showPages: Boolean = true,
    showSizes: Boolean = true,
    aspect: Float,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    downloaded: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onSetAsCover: () -> Unit = {},
) {
    val cover = rememberComicCoverImage(comic, repo)
    val progress = remember(comic.id) { repo.getProgress(comic.id) }
    var total by remember(comic.id) { mutableIntStateOf(repo.getTotalPages(comic.id)) }
    // 性能：不再为每张卡片单独发起 SMB pageCountFor（会与封面加载双开连接/重复解析中央目录）。
    // SMB 封面加载本身已经解析 ZIP 并 saveTotalPages；等封面加载完成后直接读缓存即可；仅对“旧缓存封面但缺页数”的 SMB 漫画兜底一次。
    LaunchedEffect(comic.id, cover) {
        if (cover != null && total <= 0) {
            val cached = repo.getTotalPages(comic.id)
            if (cached > 0) {
                total = cached
            } else if (comic.isSmb) {
                val n = runCatching { repo.pageCountFor(comic) }.getOrDefault(0)
                if (n > 0) total = n
            }
        }
    }
    // 只裁剪封面圆角；标题区域不被 clip，避免首字母左下角被裁切。
    // 点击打开；长按进入多选（选择模式下单击切换勾选）。
    Column(modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(aspect.coerceIn(0.5f, 1.6f)).clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFFFEAD0), Color(0xFFF3CFA1)))),
        ) {
            if (cover != null) {
                Image(bitmap = cover, contentDescription = comic.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = Color(0xFF9A4A12).copy(alpha = 0.55f), modifier = Modifier.size(38.dp))
                }
            }
            if (downloaded) {
                // 已下载到本地的漫画：左上角显示下载完成徽标
                Surface(shape = CircleShape, color = Color(0xCC1B5E20), modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
                    Box(modifier = Modifier.padding(5.dp)) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = "已下载到本地", tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
            }
            if (total > 0) {
                val fraction = ((progress + 1).toFloat() / total.toFloat()).coerceIn(0f, 1f)
                Box(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp).background(Color.White.copy(alpha = 0.35f))) {
                    Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(fraction).background(Color(0xFF4CAF50)))
                }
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
            // 长按进入多选后：缩略图中央显示“设置为封面”，点击把该漫画封面设为当前目录（上一级列表中的本目录）封面
            if (selectionMode) {
                Surface(onClick = onSetAsCover, shape = RoundedCornerShape(8.dp), color = Color(0xCC7A3E10), modifier = Modifier.align(Alignment.Center)) {
                    Text("设置为封面", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                }
            }
            // 缩略图角标：左下页数（受「页码」开关控制）、右下大小（放在底部进度条上方）
            if (showPages && total > 0) {
                Surface(shape = RoundedCornerShape(6.dp), color = Color(0xB31A1512), modifier = Modifier.align(Alignment.BottomStart).padding(start = 6.dp, bottom = 9.dp)) {
                    Text("${total}页", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                }
            }
            if (showSizes && comic.size > 0L) {
                Surface(shape = RoundedCornerShape(6.dp), color = Color(0xB31A1512), modifier = Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 9.dp)) {
                    Text(formatBytes(comic.size), style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                }
            }
        }
        if (showNames) {
            Spacer(Modifier.height(6.dp))
            Text(
                comic.title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 1.dp),
            )
            if (total > 0) {
                Text(
                    "已读 ${(((progress + 1) * 100) / total).coerceIn(0, 100)}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderListRow(
    directory: LibraryDirectory,
    repo: LibraryRepository,
    prefs: DisplayPrefs,
    name: String,
    path: String,
    sizeBytes: Long = 0L,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onSetAsCover: () -> Unit = {},
) {
    val cover = rememberFolderCoverImage(directory, repo, path)
    val h = prefs.listCoverHeightDp.dp
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.height(h).aspectRatio(0.76f).clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFFFE7C2), Color(0xFFF8D29A)))),
                contentAlignment = Alignment.Center,
            ) {
                if (cover != null) {
                    Image(bitmap = cover, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = Color(0xFFD98A1F), modifier = Modifier.size(28.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                // 目录列表行只按「大小」开关显示文件夹大小（不显示页数，也不再显示长按操作提示）
                val folderSub = folderListSubtitle(prefs.showSizes, sizeBytes)
                if (folderSub.isNotEmpty()) {
                    Spacer(Modifier.height(3.dp))
                    Text(folderSub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (selectionMode) {
                    Surface(onClick = onSetAsCover, shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.padding(top = 5.dp)) {
                        Text("设置为封面", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ComicListRow(
    comic: ComicRef,
    repo: LibraryRepository,
    prefs: DisplayPrefs,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    downloaded: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onSetAsCover: () -> Unit = {},
) {
    val cover = rememberComicCoverImage(comic, repo)
    val progress = remember(comic.id) { repo.getProgress(comic.id) }
    var total by remember(comic.id) { mutableIntStateOf(repo.getTotalPages(comic.id)) }
    // 同网格卡片：等封面加载完成后读取它已记录的总页数，避免滚动时为每张卡片再单独发起 SMB 连接/解析
    LaunchedEffect(comic.id, cover) {
        if (cover != null && total <= 0) {
            val cached = repo.getTotalPages(comic.id)
            if (cached > 0) {
                total = cached
            } else if (comic.isSmb) {
                val n = runCatching { repo.pageCountFor(comic) }.getOrDefault(0)
                if (n > 0) total = n
            }
        }
    }
    val h = prefs.listCoverHeightDp.dp
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.height(h).aspectRatio(0.72f).clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFFFEAD0), Color(0xFFF3CFA1)))),
                contentAlignment = Alignment.Center,
            ) {
                if (cover != null) {
                    Image(bitmap = cover, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = Color(0xFF9A4A12).copy(alpha = 0.55f), modifier = Modifier.size(26.dp))
                }
                if (total > 0) {
                    val fraction = ((progress + 1).toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    Box(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = 0.35f))) {
                        Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(fraction).background(Color(0xFF4CAF50)))
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(comic.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                // 列表模式：标题下方按开关显示 页码 · 大小，已读时附带进度（隐藏页码/大小时自动去掉多余分隔符）
                val sub = buildString {
                    if (prefs.showPages) {
                        if (total > 0) append("${total}页") else append("页数统计中…")
                    }
                    if (prefs.showSizes && comic.size > 0L) {
                        if (isNotEmpty()) append(" · ")
                        append(formatBytes(comic.size))
                    }
                    if (total > 0) {
                        if (isNotEmpty()) append(" · ")
                        append("已读 ${(((progress + 1) * 100) / total).coerceIn(0, 100)}%")
                    }
                }
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (selectionMode) {
                    Surface(onClick = onSetAsCover, shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.padding(top = 5.dp)) {
                        Text("设置为封面", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
            }
            if (downloaded) {
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Rounded.FileDownload, contentDescription = "已下载到本地", tint = Color(0xFF2E7D32), modifier = Modifier.size(18.dp))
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
