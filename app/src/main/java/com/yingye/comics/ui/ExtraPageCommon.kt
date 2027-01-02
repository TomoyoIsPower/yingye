package com.yingye.comics.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yingye.comics.data.DisplayPrefs
import com.yingye.comics.data.FavoriteFolder
import com.yingye.comics.data.LibraryDirectory
import com.yingye.comics.data.LibraryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * 历史/收藏/已下载/下载管理共用页头：返回、图标、标题、副标题，右侧搜索、设置齿轮（可选操作按钮）。
 * 搜索激活时标题/副标题仍显示在左侧（过长自动省略），在搜索按钮左侧显示紧凑的 [HeaderSearchField]；
 * 搜索框不再额外占用下方显示控制条的位置。
 */
@Composable
fun ExtraPageHeader(
    title: String,
    icon: ImageVector,
    subtitle: String,
    showSearch: Boolean,
    onBack: () -> Unit,
    onCloseSearch: () -> Unit,
    onToggleSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDownloadManager: (() -> Unit)? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    trailing: (@Composable () -> Unit)? = null,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    onClearSearch: () -> Unit = {},
    searchPlaceholder: String = "搜索…",
) {
    Row(
        // 右侧内边距与 LibraryHeader 完全一致（end=6dp、top=4dp、bottom=2dp），使下载/搜索/设置按钮与主页对齐。
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 6.dp, top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { if (showSearch) onCloseSearch() else onBack() }) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = if (showSearch) "退出搜索" else "返回书架",
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (!showSearch && trailing != null) trailing()
        if (showSearch) {
            Spacer(Modifier.width(4.dp))
            HeaderSearchField(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                onClear = onClearSearch,
                placeholder = searchPlaceholder,
            )
        }
        // 搜索输入框与搜索按钮都位于下载管理按钮左侧；右端顺序与主页相对顺序一致：搜索 → 下载管理 → 设置。
        IconButton(onClick = onToggleSearch) {
            Icon(
                Icons.Rounded.Search,
                contentDescription = if (showSearch) "关闭搜索" else "搜索",
                tint = if (showSearch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
            )
        }
        if (onOpenDownloadManager != null) {
            IconButton(onClick = onOpenDownloadManager) {
                Icon(Icons.Rounded.FileDownload, contentDescription = "下载管理", tint = MaterialTheme.colorScheme.onBackground)
            }
        }
        IconButton(onClick = onOpenSettings) {
            Icon(Icons.Rounded.Settings, contentDescription = "设置", tint = MaterialTheme.colorScheme.onBackground)
        }
    }
}

/** 顶部搜索框的紧凑尺寸：宽约原来的 1/2，高为原 56dp 的 1/2（28dp）。 */
private val CompactSearchWidth = 280.dp
private val CompactSearchHeight = 28.dp

/** 顶部栏内紧凑搜索框（主页、目录页、历史/收藏/已下载/下载管理共用）：出现时自动聚焦并弹出软键盘；消失时收起键盘。 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun HeaderSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        delay(120)
        runCatching { focusRequester.requestFocus() }
        keyboard?.show()
    }
    DisposableEffect(Unit) { onDispose { keyboard?.hide() } }
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.width(CompactSearchWidth).height(CompactSearchHeight).focusRequester(focusRequester),
        singleLine = true,
        textStyle = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                    .padding(start = 10.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(placeholder, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    innerTextField()
                }
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier.size(20.dp).clip(CircleShape).clickable(onClick = onClear),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "清空搜索", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                    }
                }
            }
        },
    )
}

/** 收藏目录封面加载：列表行与卡片共用，带 80ms 防抖。 */
@Composable
private fun rememberFavoriteFolderCover(
    folder: FavoriteFolder,
    directory: LibraryDirectory?,
    repo: LibraryRepository,
): ImageBitmap? {
    val cover by produceState<ImageBitmap?>(initialValue = null, repo, folder.directoryId, folder.path) {
        // 防抖：快速滚动收藏目录列表时只为停留可见的卡片加载封面
        delay(80)
        value = if (directory == null) null else withContext(Dispatchers.IO) {
            runCatching { repo.loadFolderCover(directory, folder.path) }.getOrNull()?.asImageBitmap()
        }
    }
    return cover
}

/** 收藏的目录卡片：封面左上角是文件夹图标徽标；右上角爱心用于取消收藏该目录；宽度/宽高比由全局卡片尺寸设置计算传入。 */
@Composable
fun FavoriteFolderCard(
    folder: FavoriteFolder,
    directory: LibraryDirectory?,
    repo: LibraryRepository,
    prefs: DisplayPrefs,
    cardWidth: Dp,
    aspect: Float,
    onClick: () -> Unit,
    onUnfavorite: () -> Unit,
) {
    val cover = rememberFavoriteFolderCover(folder, directory, repo)
    Column(modifier = Modifier.width(cardWidth).clickable(onClick = onClick)) {
        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(aspect.coerceIn(0.5f, 1.6f)).clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFFFE7C2), Color(0xFFF8D29A)))),
        ) {
            val bmp = cover
            if (bmp != null) {
                Image(bitmap = bmp, contentDescription = "收藏的目录 ${folder.name} 封面", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = Color(0xFFD98A1F), modifier = Modifier.size(38.dp))
                }
            }
            // 左上角：目录图标徽标（区分收藏的目录与收藏的漫画）
            Surface(shape = CircleShape, color = Color(0xB3231B14), modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
                Box(modifier = Modifier.padding(5.dp)) {
                    Icon(Icons.Rounded.Folder, contentDescription = "收藏的目录", tint = Color.White, modifier = Modifier.size(15.dp))
                }
            }
            // 右上角：取消收藏该目录
            IconButton(onClick = onUnfavorite, modifier = Modifier.align(Alignment.TopEnd).padding(2.dp).size(34.dp)) {
                Surface(shape = CircleShape, color = Color(0xA6231B14)) {
                    Box(modifier = Modifier.padding(6.dp)) {
                        Icon(Icons.Rounded.Favorite, contentDescription = "取消收藏目录 ${folder.name}", tint = Color(0xFFFF8A80), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        if (prefs.showNames) {
            Spacer(Modifier.height(5.dp))
            Text(
                folder.name,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 1.dp),
            )
            val loc = folder.directoryName + if (folder.path.isNotBlank()) " / ${folder.path}" else ""
            Text(
                loc,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            )
        }
    }
}

/** 收藏的目录列表行：列表模式下与文件夹列表行一致，缩略图高度使用 listCoverHeightDp、宽高比 0.76。 */
@Composable
fun FavoriteFolderListRow(
    folder: FavoriteFolder,
    directory: LibraryDirectory?,
    repo: LibraryRepository,
    prefs: DisplayPrefs,
    onClick: () -> Unit,
    onUnfavorite: () -> Unit,
) {
    val cover = rememberFavoriteFolderCover(folder, directory, repo)
    val h = prefs.listCoverHeightDp.dp
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.height(h).aspectRatio(0.76f).clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFFFE7C2), Color(0xFFF8D29A)))),
                contentAlignment = Alignment.Center,
            ) {
                if (cover != null) {
                    Image(bitmap = cover, contentDescription = "收藏的目录 ${folder.name} 封面", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = Color(0xFFD98A1F), modifier = Modifier.size(28.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(folder.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                val loc = folder.directoryName + if (folder.path.isNotBlank()) " / ${folder.path}" else ""
                Text(loc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onUnfavorite) {
                Icon(Icons.Rounded.Favorite, contentDescription = "取消收藏目录 ${folder.name}", tint = Color(0xFFE0533D))
            }
        }
    }
}
