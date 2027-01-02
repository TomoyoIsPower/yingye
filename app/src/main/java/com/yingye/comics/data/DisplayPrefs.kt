package com.yingye.comics.data

import android.content.Context
import kotlin.math.roundToInt

/** 目录/漫画列表的展示方式。 */
enum class ViewMode(val key: String, val label: String) {
    GRID("GRID", "网格"),
    STAGGERED("STAGGERED", "瀑布"),
    LIST("LIST", "列表"),
    ;

    companion object {
        fun fromKey(key: String?): ViewMode = entries.firstOrNull { it.key == key } ?: GRID
    }
}

/** 排序字段：名称（自然排序）/ 修改时间（源文件的 Windows 修改时间）/ 大小。 */
enum class SortField(val key: String, val label: String) {
    NAME("NAME", "名称"),
    MODIFIED("MODIFIED", "修改时间"),
    SIZE("SIZE", "大小"),
    ;

    companion object {
        fun fromKey(key: String?): SortField = entries.firstOrNull { it.key == key } ?: NAME
    }
}

/** 全局显示偏好：首页目录、子文件夹、子目录里的漫画共用，自动持久化。 */
data class DisplayPrefs(
    val viewMode: ViewMode = ViewMode.GRID,
    /** 0..1：控制网格最小格宽 / 瀑布列数（值越小条目越小、列数越多）/ 列表封面大小。 */
    val itemScale: Float = 0.4f,
    /** 网格与瀑布卡片下方是否显示名称；列表模式始终显示名称。 */
    val showNames: Boolean = true,
    /** 是否显示漫画页码（网格/瀑布封面左下角的“N页”角标、列表行的页数或“页数统计中…”）；不影响大小与已读进度。 */
    val showPages: Boolean = true,
    /** 是否显示子目录及漫画的大小（目录卡片/列表的大小角标或文本）。 */
    val showSizes: Boolean = true,
    val sortField: SortField = SortField.NAME,
    /** true=升序（名称 A→Z、修改时间旧→新、大小小→大）；false=降序。 */
    val sortAscending: Boolean = true,
) {
    private val scale: Float get() = itemScale.coerceIn(0f, 1f)

    /** 网格最小单元格宽度（dp）：最小 64dp（很小），最大 234dp。 */
    val gridMinSizeDp: Float get() = 64f + 170f * scale

    /** 瀑布列数：尺寸滑块越小 → 列数越多（条目越小）；2–5 列。 */
    val staggerColumns: Int get() = (5 - (scale * 3f).roundToInt()).coerceIn(2, 5)

    /** 列表模式封面高度（dp）：60–168dp，最小/最大值均为原 40–112dp 的 1.5 倍；整个列表卡片行高度随之变化。 */
    val listCoverHeightDp: Float get() = 60f + 108f * scale

    /**
     * 收藏目录卡片在给定可用宽度下的宽度（dp），与主页/子目录卡片使用同一套尺寸设置：
     *  - 网格：按 GridCells.Adaptive(minSize = gridMinSizeDp) 在相同左右留白与列间距下计算实际列宽；
     *  - 瀑布：按 staggerColumns 等宽分列（相同左右留白与列间距）；
     *  - 列表：与文件夹列表行缩略图一致，封面高度为 listCoverHeightDp、宽高比 0.76。
     * 默认左右留白合计 24dp（两侧各 12dp）、列间距 8dp，对应目录页网格与收藏页横向卡片行。
     */
    fun favoriteFolderCardWidthDp(
        availableWidthDp: Float,
        viewMode: ViewMode = this.viewMode,
        horizontalPaddingDp: Float = 24f,
        spacingDp: Float = 8f,
    ): Float {
        val available = (availableWidthDp - horizontalPaddingDp).coerceAtLeast(0f)
        return when (viewMode) {
            ViewMode.LIST -> listCoverHeightDp * 0.76f
            ViewMode.STAGGERED -> {
                val columns = staggerColumns
                if (columns <= 1) available else (available - spacingDp * (columns - 1)).coerceAtLeast(1f) / columns
            }
            ViewMode.GRID -> {
                val minSize = gridMinSizeDp
                val columns = maxOf(((available + spacingDp) / (minSize + spacingDp)).toInt(), 1)
                if (columns == 1) available else (available - spacingDp * (columns - 1)) / columns
            }
        }
    }
}

class DisplayPrefsStore(context: Context) {
    private val prefs = context.getSharedPreferences("manxia_display_prefs", Context.MODE_PRIVATE)

    fun load(): DisplayPrefs = DisplayPrefs(
        viewMode = ViewMode.fromKey(prefs.getString(KEY_MODE, ViewMode.GRID.key)),
        itemScale = prefs.getFloat(KEY_SCALE, 0.4f).coerceIn(0f, 1f),
        showNames = prefs.getBoolean(KEY_NAMES, true),
        showPages = prefs.getBoolean(KEY_PAGES, true),
        showSizes = prefs.getBoolean(KEY_SIZES, true),
        sortField = SortField.fromKey(prefs.getString(KEY_SORT_FIELD, SortField.NAME.key)),
        sortAscending = prefs.getBoolean(KEY_SORT_ASC, true),
    )

    fun save(prefsValue: DisplayPrefs) {
        prefs.edit()
            .putString(KEY_MODE, prefsValue.viewMode.key)
            .putFloat(KEY_SCALE, prefsValue.itemScale.coerceIn(0f, 1f))
            .putBoolean(KEY_NAMES, prefsValue.showNames)
            .putBoolean(KEY_PAGES, prefsValue.showPages)
            .putBoolean(KEY_SIZES, prefsValue.showSizes)
            .putString(KEY_SORT_FIELD, prefsValue.sortField.key)
            .putBoolean(KEY_SORT_ASC, prefsValue.sortAscending)
            .apply()
    }

    companion object {
        const val KEY_MODE = "view_mode"
        const val KEY_SCALE = "item_scale"
        const val KEY_NAMES = "show_names"
        const val KEY_PAGES = "show_pages"
        const val KEY_SIZES = "show_sizes"
        const val KEY_SORT_FIELD = "sort_field"
        const val KEY_SORT_ASC = "sort_ascending"
    }
}

/** 稳定的伪随机宽高比（瀑布卡片用；同一 id 永远一致，避免重排跳动）。 */
fun waterfallAspect(id: String, seed: String = ""): Float {
    val h = (id + "|" + seed).hashCode() and 0x7fffffff
    return 0.62f + (h % 37) / 100f
}

/** 模糊搜索：忽略大小写，查询按空白分词，文本需包含全部词（子串匹配）。 */
fun fuzzyMatches(text: String, query: String): Boolean {
    val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return true
    val hay = text.lowercase()
    return tokens.all { hay.contains(it) }
}

/** 索引中的一本漫画（用于搜索、大小统计与排序）。 */
data class ArchiveMeta(
    val title: String,
    /** 相对导入目录根的所在子目录（'/' 分隔；根目录为空）。 */
    val relativeDir: String,
    val remotePath: String? = null,
    val uri: String? = null,
    val size: Long,
    val modifiedAt: Long,
)

/** 全站搜索结果中的漫画。 */
data class ComicSearchHit(
    val comic: ComicRef,
    val directoryName: String,
    /** 相对导入目录的子目录路径（用于返回时定位到漫画所在目录）。 */
    val parentPath: String,
    /** 展示用位置："目录名 / 子目录 / 文件.zip"。 */
    val location: String,
)

/** 首页目录排序用的元数据。 */
data class DirSortMeta(val modifiedAt: Long, val sizeBytes: Long)

/** 根据档案索引汇总每个子目录（含其后代）的漫画总大小（key 为相对导入目录的目录路径，'/' 分隔；"" 为根）。 */
fun aggregateFolderSizes(index: List<ArchiveMeta>): Map<String, Long> {
    val map = HashMap<String, Long>()
    for (m in index) {
        var p = m.relativeDir.trim('/')
        while (p.isNotEmpty()) {
            map[p] = (map[p] ?: 0L) + m.size
            p = p.substringBeforeLast('/', "")
        }
        map[""] = (map[""] ?: 0L) + m.size
    }
    return map
}

/** 按显示偏好排序（文件夹/漫画分组）。 */
fun sortDirEntries(
    entries: List<DirEntry>,
    foldersFirst: Boolean,
    field: SortField,
    ascending: Boolean,
    folderSizeProvider: (String) -> Long = { 0L },
): List<DirEntry> {
    val folders = entries.filterIsInstance<DirEntry.Folder>()
    val comics = entries.filterIsInstance<DirEntry.Comic>()
    fun <T> sortList(list: List<T>, cmp: (T, T) -> Int): List<T> {
        val comparator = Comparator<T> { a, b -> cmp(a, b) }
        return list.sortedWith(if (ascending) comparator else comparator.reversed())
    }
    val sortedFolders = sortList(folders) { a, b ->
        when (field) {
            SortField.NAME -> NaturalOrder.compareNatural(a.name, b.name)
            SortField.MODIFIED -> a.modifiedAt.compareTo(b.modifiedAt)
            SortField.SIZE -> folderSizeProvider(a.path).compareTo(folderSizeProvider(b.path))
        }
    }
    val sortedComics = sortList(comics) { a, b ->
        when (field) {
            SortField.NAME -> NaturalOrder.compareNatural(a.ref.title, b.ref.title)
            SortField.MODIFIED -> a.modifiedAt.compareTo(b.modifiedAt)
            SortField.SIZE -> a.ref.size.compareTo(b.ref.size)
        }
    }
    return if (foldersFirst) sortedFolders + sortedComics else sortedComics + sortedFolders
}

/** 目录列表行副标题：仅按「大小」开关显示文件夹大小；关闭大小或大小未统计时返回空串，不再附带长按操作提示。 */
fun folderListSubtitle(showSizes: Boolean, sizeBytes: Long): String =
    if (showSizes && sizeBytes > 0L) formatBytes(sizeBytes) else ""

/**
 * 搜索结果列表中漫画行的副标题：按「页码」「大小」开关拼接页数（或统计中提示）与大小，再接原始位置/时间说明；
 * 关闭的项不会留下多余分隔符。
 */
fun searchResultSubtitle(
    showPages: Boolean,
    showSizes: Boolean,
    totalPages: Int,
    sizeBytes: Long,
    detail: String?,
): String = buildString {
    if (showPages) {
        if (totalPages > 0) append("${totalPages}页") else append("页数统计中…")
    }
    if (showSizes && sizeBytes > 0L) {
        if (isNotEmpty()) append(" · ")
        append(formatBytes(sizeBytes))
    }
    if (!detail.isNullOrBlank()) {
        if (isNotEmpty()) append(" · ")
        append(detail)
    }
}
