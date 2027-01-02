package com.yingye.comics.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yingye.comics.data.ComicRef
import com.yingye.comics.data.DisplayPrefs
import com.yingye.comics.data.LibraryRepository
import com.yingye.comics.data.ViewMode
import com.yingye.comics.data.formatBytes
import com.yingye.comics.data.searchResultSubtitle
import com.yingye.comics.data.waterfallAspect
import kotlinx.coroutines.delay

/** 通用漫画卡片条目（用于历史、收藏、搜索漫画结果、已下载）。 */
data class BrowserItem(val comic: ComicRef, val subtitle: String? = null)

@Composable
private fun rememberBrowserCover(comic: ComicRef, repo: LibraryRepository): ImageBitmap? {
    val cover by produceState<ImageBitmap?>(initialValue = null, repo, comic.id) {
        // 防抖：历史/收藏/已下载/搜索列表中快速滑过的卡片不启动无用解码
        delay(80)
        var attempt = 0
        while (attempt < 2) {
            val bmp = runCatching { repo.loadComicCover(comic) }.getOrNull()?.asImageBitmap()
            if (bmp != null) {
                value = bmp
                break
            }
            attempt++
            if (attempt < 2) delay(300)
        }
    }
    return cover
}

/**
 * 搜索结果中按需读取漫画页数：优先读取封面加载时已记录的总页数，旧缓存缺页数时 SMB 漫画才兜底一次；
 * 非搜索场景（enabled=false）不发起统计。
 */
@Composable
private fun rememberBrowserPageCount(
    comic: ComicRef,
    repo: LibraryRepository,
    cover: ImageBitmap?,
    enabled: Boolean,
): Int {
    var total by remember(comic.id, enabled) { mutableIntStateOf(if (enabled) repo.getTotalPages(comic.id) else 0) }
    LaunchedEffect(comic.id, cover, enabled) {
        if (!enabled || cover == null || total > 0) return@LaunchedEffect
        val cached = repo.getTotalPages(comic.id)
        if (cached > 0) {
            total = cached
        } else if (comic.isSmb) {
            val n = runCatching { repo.pageCountFor(comic) }.getOrDefault(0)
            if (n > 0) total = n
        }
    }
    return total
}

/** 网格/瀑布流漫画卡片：与目录页卡片风格一致；actionIcon 可为爱心（收藏页）或垃圾桶（已下载页）。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ComicBrowserCard(
    item: BrowserItem,
    repo: LibraryRepository,
    showNames: Boolean,
    aspect: Float,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    actionIcon: ImageVector? = null,
    actionTint: Color = MaterialTheme.colorScheme.primary,
    actionDescription: String = "",
    showStats: Boolean = false,
    showPages: Boolean = false,
    showSizes: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onAction: (() -> Unit)? = null,
) {
    val cover = rememberBrowserCover(item.comic, repo)
    val total = rememberBrowserPageCount(item.comic, repo, cover, showStats)
    Column(modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(aspect.coerceIn(0.5f, 1.6f)).clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFFFEAD0), Color(0xFFF3CFA1)))),
        ) {
            if (cover != null) {
                Image(bitmap = cover, contentDescription = item.comic.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = Color(0xFF9A4A12).copy(alpha = 0.55f), modifier = Modifier.size(38.dp))
                }
            }
            if (selectionMode) {
                Box(
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp).size(24.dp).clip(CircleShape)
                        .background(if (selected) MaterialTheme.colorScheme.primary else Color(0x99231B14)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) Text("✓", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            } else if (actionIcon != null && onAction != null) {
                IconButton(onClick = onAction, modifier = Modifier.align(Alignment.TopEnd).padding(2.dp).size(36.dp)) {
                    Surface(shape = CircleShape, color = Color(0xA6231B14)) {
                        Box(modifier = Modifier.padding(7.dp)) {
                            Icon(actionIcon, contentDescription = actionDescription, tint = actionTint, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            // 搜索结果按「页码」「大小」开关显示封面角标；默认关闭，不影响历史/收藏/已下载的普通列表。
            if (showStats && showPages && total > 0) {
                Surface(shape = RoundedCornerShape(6.dp), color = Color(0xB31A1512), modifier = Modifier.align(Alignment.BottomStart).padding(start = 6.dp, bottom = 9.dp)) {
                    Text("${total}页", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                }
            }
            if (showStats && showSizes && item.comic.size > 0L) {
                Surface(shape = RoundedCornerShape(6.dp), color = Color(0xB31A1512), modifier = Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 9.dp)) {
                    Text(formatBytes(item.comic.size), style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                }
            }
        }
        if (showNames) {
            Spacer(Modifier.height(6.dp))
            Text(
                item.comic.title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 1.dp),
            )
            val sub = item.subtitle
            if (!sub.isNullOrBlank()) {
                Text(
                    sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                )
            }
        }
    }
}

/** 列表模式漫画行：左侧封面缩略图，右侧标题与副标题（与目录页列表风格一致）。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ComicBrowserListRow(
    item: BrowserItem,
    repo: LibraryRepository,
    prefs: DisplayPrefs,
    showStats: Boolean = false,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    actionIcon: ImageVector? = null,
    actionTint: Color = MaterialTheme.colorScheme.primary,
    actionDescription: String = "",
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onAction: (() -> Unit)? = null,
) {
    val cover = rememberBrowserCover(item.comic, repo)
    val total = rememberBrowserPageCount(item.comic, repo, cover, showStats)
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
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.comic.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val sub = if (showStats) {
                    searchResultSubtitle(prefs.showPages, prefs.showSizes, total, item.comic.size, item.subtitle)
                } else {
                    item.subtitle
                }
                if (!sub.isNullOrBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
            } else if (actionIcon != null && onAction != null) {
                IconButton(onClick = onAction) {
                    Icon(actionIcon, contentDescription = actionDescription, tint = actionTint)
                }
            }
        }
    }
}

/**
 * 按全局 DisplayPrefs 展示漫画集合：网格 / 瀑布流 / 列表，使用同一 itemScale（格宽/列数/列表封面高度）与 showNames。
 * 历史页、收藏页、已下载页以及搜索结果中的漫画部分共用。
 */
@Composable
fun ComicBrowserContent(
    items: List<BrowserItem>,
    prefs: DisplayPrefs,
    repo: LibraryRepository,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 24.dp),
    selectionMode: Boolean = false,
    selectedIds: Set<String> = emptySet(),
    actionIcon: ImageVector? = null,
    actionTint: Color = MaterialTheme.colorScheme.primary,
    actionDescription: String = "",
    showStats: Boolean = false,
    onClick: (BrowserItem) -> Unit,
    onLongClick: (BrowserItem) -> Unit = {},
    onAction: ((BrowserItem) -> Unit)? = null,
) {
    when (prefs.viewMode) {
        ViewMode.LIST -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            lazyItems(items, key = { it.comic.id }) { item ->
                ComicBrowserListRow(
                    item = item, repo = repo, prefs = prefs,
                    showStats = showStats,
                    selectionMode = selectionMode, selected = item.comic.id in selectedIds,
                    actionIcon = actionIcon, actionTint = actionTint, actionDescription = actionDescription,
                    onClick = { onClick(item) }, onLongClick = { onLongClick(item) },
                    onAction = onAction?.let { action -> { action(item) } },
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
            staggeredItems(items, key = { it.comic.id }) { item ->
                ComicBrowserCard(
                    item = item, repo = repo, showNames = prefs.showNames,
                    showStats = showStats, showPages = prefs.showPages, showSizes = prefs.showSizes,
                    aspect = waterfallAspect(item.comic.id, "comic"),
                    selectionMode = selectionMode, selected = item.comic.id in selectedIds,
                    actionIcon = actionIcon, actionTint = actionTint, actionDescription = actionDescription,
                    onClick = { onClick(item) }, onLongClick = { onLongClick(item) },
                    onAction = onAction?.let { action -> { action(item) } },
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
            gridItems(items, key = { it.comic.id }) { item ->
                ComicBrowserCard(
                    item = item, repo = repo, showNames = prefs.showNames, aspect = 0.74f,
                    showStats = showStats, showPages = prefs.showPages, showSizes = prefs.showSizes,
                    selectionMode = selectionMode, selected = item.comic.id in selectedIds,
                    actionIcon = actionIcon, actionTint = actionTint, actionDescription = actionDescription,
                    onClick = { onClick(item) }, onLongClick = { onLongClick(item) },
                    onAction = onAction?.let { action -> { action(item) } },
                )
            }
        }
    }
}
