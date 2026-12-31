package com.yingye.comics.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yingye.comics.data.DisplayPrefs
import com.yingye.comics.data.FavoriteFolder
import com.yingye.comics.data.LibraryDirectory
import com.yingye.comics.data.LibraryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** 历史/收藏/已下载共用页头：返回、图标、标题、副标题，右侧搜索、设置齿轮（可选操作按钮）。 */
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
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 2.dp),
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
        if (onOpenDownloadManager != null) {
            IconButton(onClick = onOpenDownloadManager) {
                Icon(Icons.Rounded.FileDownload, contentDescription = "下载管理", tint = MaterialTheme.colorScheme.onBackground)
            }
        }
        IconButton(onClick = onToggleSearch) {
            Icon(
                Icons.Rounded.Search,
                contentDescription = if (showSearch) "关闭搜索" else "搜索",
                tint = if (showSearch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
            )
        }
        IconButton(onClick = onOpenSettings) {
            Icon(Icons.Rounded.Settings, contentDescription = "设置", tint = MaterialTheme.colorScheme.onBackground)
        }
    }
}

/** 历史/收藏/已下载页内搜索框：出现时自动聚焦并弹出软键盘；消失时收起键盘。 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun ExtraSearchBar(query: String, onQueryChange: (String) -> Unit, onClear: () -> Unit, placeholder: String) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        delay(120)
        runCatching { focusRequester.requestFocus() }
        keyboard?.show()
    }
    DisposableEffect(Unit) { onDispose { keyboard?.hide() } }
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            placeholder = { Text(placeholder, style = MaterialTheme.typography.bodySmall) },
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

/** 收藏的目录卡片：封面左上角是文件夹图标徽标；右上角爱心用于取消收藏该目录；点击进入该目录。 */
@Composable
fun FavoriteFolderCard(
    folder: FavoriteFolder,
    directory: LibraryDirectory?,
    repo: LibraryRepository,
    prefs: DisplayPrefs,
    onClick: () -> Unit,
    onUnfavorite: () -> Unit,
) {
    val cover by produceState<ImageBitmap?>(initialValue = null, repo, folder.directoryId, folder.path) {
        // 防抖：快速滚动收藏目录列表时只为停留可见的卡片加载封面
        delay(80)
        value = if (directory == null) null else withContext(Dispatchers.IO) {
            runCatching { repo.loadFolderCover(directory, folder.path) }.getOrNull()?.asImageBitmap()
        }
    }
    val rawWidth = prefs.gridMinSizeDp.dp * 0.85f
    val cardWidth = if (rawWidth < 88.dp) 88.dp else if (rawWidth > 156.dp) 156.dp else rawWidth
    Column(modifier = Modifier.width(cardWidth).clickable(onClick = onClick)) {
        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(0.78f).clip(RoundedCornerShape(14.dp))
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
