package com.yingye.comics.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.yingye.comics.data.AppUpdateManager
import com.yingye.comics.data.ComicRef
import com.yingye.comics.data.LibraryDirectory
import com.yingye.comics.data.LibraryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 顶层目的地：目录书架、设置、历史、收藏、目录详情、阅读器。 */
sealed interface ManXiaScreen {
    data object Library : ManXiaScreen
    data object Settings : ManXiaScreen
    data object History : ManXiaScreen
    data object Favorites : ManXiaScreen
    data object Downloaded : ManXiaScreen
    data object DownloadManager : ManXiaScreen
    data class Directory(val dir: LibraryDirectory, val path: String = "") : ManXiaScreen
    data class Reader(val comic: ComicRef) : ManXiaScreen
}

@Composable
fun ManXiaApp() {
    val context = LocalContext.current
    val repo = remember { LibraryRepository(context.applicationContext) }
    var screen by remember { mutableStateOf<ManXiaScreen>(ManXiaScreen.Library) }
    /** 设置页的返回目标（首页、目录页、历史、收藏）。 */
    var settingsReturn by remember { mutableStateOf<ManXiaScreen>(ManXiaScreen.Library) }
    /** 阅读器的返回目标（目录页、历史、收藏）。 */
    var readerReturn by remember { mutableStateOf<ManXiaScreen>(ManXiaScreen.Library) }
    /** 下载管理页的返回目标（首页或目录页）。 */
    var downloadReturn by remember { mutableStateOf<ManXiaScreen>(ManXiaScreen.Library) }
    var directories by remember { mutableStateOf<List<LibraryDirectory>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    /** 当前正在浏览的目录内相对路径（进入阅读器后仍保留，返回时恢复到漫画所在子目录）。 */
    var directoryPath by remember { mutableStateOf("") }
    /** 打开目录页的来源页面：主页进入→Library；收藏页进入收藏子目录→Favorites。 */
    var directoryReturn by remember { mutableStateOf<ManXiaScreen>(ManXiaScreen.Library) }
    /** 目录页的返回边界：主页进入为 ""；从收藏打开某个子目录时为该收藏子目录路径（再往上一级即回收藏页）。 */
    var directoryRootPath by remember { mutableStateOf("") }

    // Android 13+ 后台下载进度通知需要 POST_NOTIFICATIONS 运行时权限
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            runCatching { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
        // 升级迁移：清理旧封面顺带写入 smb_pages 的第 0 页整页缓存与旧缩略图（之后只在 covers 保存 384px/JPEG80 小图）
        runCatching { repo.migrateCoverCacheIfNeeded() }
        runCatching { repo.pruneCaches() }
        directories = withContext(Dispatchers.IO) { repo.loadDirectories() }
        loaded = true
        runCatching { AppUpdateManager.onAppLaunch(context) }
    }

    fun directoryOf(id: String): LibraryDirectory? = directories.firstOrNull { it.id == id }

    fun safeReturnScreen(target: ManXiaScreen): ManXiaScreen = when (target) {
        is ManXiaScreen.Directory -> directoryOf(target.dir.id)?.let { ManXiaScreen.Directory(it, target.path) } ?: ManXiaScreen.Library
        is ManXiaScreen.Reader -> directoryOf(target.comic.directoryId)?.let { ManXiaScreen.Directory(it, directoryPath) } ?: ManXiaScreen.Library
        ManXiaScreen.History -> ManXiaScreen.History
        ManXiaScreen.Favorites -> ManXiaScreen.Favorites
        ManXiaScreen.Downloaded -> ManXiaScreen.Downloaded
        ManXiaScreen.Settings -> ManXiaScreen.Library
        else -> ManXiaScreen.Library
    }

    /** 打开漫画的统一入口：记录历史（移到最前）、记住目录路径与返回目标。 */
    fun openComic(comic: ComicRef, parentPath: String, returnTo: ManXiaScreen) {
        directoryPath = parentPath
        runCatching { repo.recordHistory(comic, parentPath) }
        readerReturn = returnTo
        screen = ManXiaScreen.Reader(comic)
    }

    BackHandler(enabled = screen !is ManXiaScreen.Library) {
        screen = when (val cur = screen) {
            is ManXiaScreen.Reader -> safeReturnScreen(readerReturn)
            is ManXiaScreen.Directory -> safeReturnScreen(directoryReturn)
            ManXiaScreen.Settings -> safeReturnScreen(settingsReturn)
            ManXiaScreen.DownloadManager -> safeReturnScreen(downloadReturn)
            ManXiaScreen.History, ManXiaScreen.Favorites, ManXiaScreen.Downloaded -> ManXiaScreen.Library
            else -> ManXiaScreen.Library
        }
    }

    when (val current = screen) {
        ManXiaScreen.Library -> LibraryScreen(
            directories = directories,
            loaded = loaded,
            repo = repo,
            onDirectoriesChanged = { directories = it },
            onOpenDirectory = { dir ->
                directoryPath = ""
                directoryRootPath = ""
                directoryReturn = ManXiaScreen.Library
                screen = ManXiaScreen.Directory(dir, "")
            },
            onOpenSettings = {
                settingsReturn = ManXiaScreen.Library
                screen = ManXiaScreen.Settings
            },
            onOpenComicFromSearch = { hit ->
                val returnTo = directoryOf(hit.comic.directoryId)?.let { ManXiaScreen.Directory(it, hit.parentPath) } ?: ManXiaScreen.Library
                openComic(hit.comic, hit.parentPath, returnTo)
            },
            onOpenHistory = { screen = ManXiaScreen.History },
            onOpenFavorites = { screen = ManXiaScreen.Favorites },
            onOpenDownloaded = { screen = ManXiaScreen.Downloaded },
            onOpenDownloadManager = { downloadReturn = ManXiaScreen.Library; screen = ManXiaScreen.DownloadManager },
        )

        ManXiaScreen.DownloadManager -> DownloadManagerScreen(
            onBack = { screen = safeReturnScreen(downloadReturn) },
        )

        ManXiaScreen.Downloaded -> DownloadedScreen(
            records = repo.loadDownloaded(),
            repo = repo,
            onBack = { screen = ManXiaScreen.Library },
            onOpenRecord = { rec -> openComic(rec.comic, rec.parentPath, ManXiaScreen.Downloaded) },
            onOpenSettings = { settingsReturn = ManXiaScreen.Downloaded; screen = ManXiaScreen.Settings },
            onOpenDownloadManager = { downloadReturn = ManXiaScreen.Downloaded; screen = ManXiaScreen.DownloadManager },
        )

        ManXiaScreen.Settings -> SettingsScreen(
            directories = directories,
            repo = repo,
            onBack = { screen = safeReturnScreen(settingsReturn) },
            onDirectoriesChanged = { directories = it },
        )

        ManXiaScreen.History -> HistoryScreen(
            records = repo.loadHistory(),
            directories = directories,
            repo = repo,
            onBack = { screen = ManXiaScreen.Library },
            onOpenRecord = { rec ->
                if (directoryOf(rec.comic.directoryId) != null) openComic(rec.comic, rec.parentPath, ManXiaScreen.History)
            },
            onOpenSettings = { settingsReturn = ManXiaScreen.History; screen = ManXiaScreen.Settings },
            onOpenDownloadManager = { downloadReturn = ManXiaScreen.History; screen = ManXiaScreen.DownloadManager },
        )

        ManXiaScreen.Favorites -> FavoritesScreen(
            records = repo.loadFavorites(),
            directories = directories,
            repo = repo,
            onBack = { screen = ManXiaScreen.Library },
            onOpenRecord = { rec ->
                if (directoryOf(rec.comic.directoryId) != null) openComic(rec.comic, rec.parentPath, ManXiaScreen.Favorites)
            },
            onOpenFolder = { folder ->
                directoryOf(folder.directoryId)?.let { dir ->
                    directoryPath = folder.path
                    directoryRootPath = folder.path.trim('/')
                    directoryReturn = ManXiaScreen.Favorites
                    screen = ManXiaScreen.Directory(dir, folder.path)
                }
            },
            onOpenSettings = { settingsReturn = ManXiaScreen.Favorites; screen = ManXiaScreen.Settings },
            onOpenDownloadManager = { downloadReturn = ManXiaScreen.Favorites; screen = ManXiaScreen.DownloadManager },
        )

        is ManXiaScreen.Directory -> DirectoryScreen(
            directory = directoryOf(current.dir.id) ?: current.dir,
            initialPath = current.path,
            rootPath = directoryRootPath,
            repo = repo,
            onBack = { screen = safeReturnScreen(directoryReturn) },
            onPathChanged = { newPath ->
                directoryPath = newPath
                val s = screen
                if (s is ManXiaScreen.Directory && s.path != newPath) {
                    screen = s.copy(path = newPath)
                }
            },
            onOpenComic = { comic, parentPath ->
                val dir = directoryOf(current.dir.id) ?: current.dir
                openComic(comic, parentPath, ManXiaScreen.Directory(dir, parentPath))
            },
            onOpenSettings = {
                settingsReturn = ManXiaScreen.Directory(directoryOf(current.dir.id) ?: current.dir, directoryPath)
                screen = ManXiaScreen.Settings
            },
            onOpenDownloadManager = {
                downloadReturn = ManXiaScreen.Directory(directoryOf(current.dir.id) ?: current.dir, directoryPath)
                screen = ManXiaScreen.DownloadManager
            },
        )

        is ManXiaScreen.Reader -> ReaderScreen(
            comic = current.comic,
            repo = repo,
            onBack = { screen = safeReturnScreen(readerReturn) },
        )
    }
    AppUpdateDialogs()
}
