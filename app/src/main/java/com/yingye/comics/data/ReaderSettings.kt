package com.yingye.comics.data

import android.content.Context

/** 翻页方向。LTR：普通漫画；RTL：日漫；VERTICAL：上下；BOTH：上下/左右同时可用并记住上一次翻页方向。 */
enum class PageTurnMode(val key: String, val label: String, val description: String) {
    LTR("LTR", "左右滑动 · 从左到右", "向左滑动查看下一页，适合普通漫画"),
    RTL("RTL", "左右滑动 · 从右到左（日漫）", "向右滑动查看下一页，适合日式漫画"),
    VERTICAL("VERTICAL", "上下滑动翻页", "向上滑动查看下一页"),
    BOTH("BOTH", "上下 / 左右同时翻页（双向）", "横滑、竖滑都能翻页；记住上一次翻页方向：点击右/下沿该方向前进，点击左/上后退"),
    ;

    companion object {
        fun fromKey(key: String?): PageTurnMode = entries.firstOrNull { it.key == key } ?: LTR
    }
}

/** 原版右侧第 4 个图标（页面模式）对应的显示方式。 */
enum class PageLayoutMode(val key: String, val label: String, val description: String) {
    SINGLE("SINGLE", "单页", "一次显示一页"),
    DOUBLE_COVER("DOUBLE_COVER", "双页（带封面）", "第 1 页封面单独显示，之后两页并排（按阅读方向决定左右顺序）"),
    DOUBLE("DOUBLE", "双页", "相邻两页并排显示，两页一组"),
    CONTINUOUS_HORIZONTAL("CONT_H", "横向连续滚动", "所有页面沿水平方向连续排列，可自由横向滚动（跟随阅读方向）"),
    CONTINUOUS_VERTICAL("CONT_V", "纵向连续滚动", "所有页面沿垂直方向连续排列，可自由纵向滚动，适合条漫/长图"),
    ;

    val isSpread: Boolean get() = this == DOUBLE || this == DOUBLE_COVER
    val isContinuous: Boolean get() = this == CONTINUOUS_HORIZONTAL || this == CONTINUOUS_VERTICAL

    companion object {
        fun fromKey(key: String?): PageLayoutMode = entries.firstOrNull { it.key == key } ?: SINGLE
    }
}

/**
 * 翻页过渡动画：NONE 无（直接翻页）；SLIDE 滑动（默认）；FADE/CUBE/FLIP/ZOOM 为视觉过渡变换。
 */
enum class PageTransition(val key: String, val label: String, val description: String) {
    NONE("NONE", "无（直接翻页）", "不播放过渡动画：点击翻页时页面立即切换"),
    SLIDE("SLIDE", "滑动", "页面平滑滑动翻页（默认）"),
    FADE("FADE", "淡入淡出", "旧页淡出、新页淡入，并带轻微缩放"),
    CUBE("CUBE", "立方体", "页面绕轴带透视旋转，像立方体的两个面"),
    FLIP("FLIP", "卡片翻转", "页面带透视翻转，像翻动一张卡片"),
    ZOOM("ZOOM", "缩放", "页面由大到小退出、新页由小到大进入"),
    ;

    companion object {
        fun fromKey(key: String?): PageTransition = entries.firstOrNull { it.key == key } ?: SLIDE
    }
}

/** 阅读器偏好（持久化到 manxia_reader_prefs）。 */
data class ReaderSettings(
    val pageTurnMode: PageTurnMode = PageTurnMode.LTR,
    val tapToTurnEnabled: Boolean = true,
    val layoutMode: PageLayoutMode = PageLayoutMode.SINGLE,
    val warmPaperBackground: Boolean = false,
    val fillScreen: Boolean = false,
    val pageTransition: PageTransition = PageTransition.SLIDE,
)

class ReaderSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("manxia_reader_prefs", Context.MODE_PRIVATE)

    fun load(): ReaderSettings {
        // v2 迁移：旧版（≤0.3）默认「点击只切换界面」；0.4 起要求默认开启四向点击翻页，首次读取时强制开启一次。
        val version = prefs.getInt(KEY_VERSION, 1)
        val tapEnabled: Boolean
        if (version < 2) {
            tapEnabled = true
            prefs.edit().putInt(KEY_VERSION, 2).putBoolean(KEY_TAP_TURN, true).apply()
        } else {
            tapEnabled = prefs.getBoolean(KEY_TAP_TURN, true)
        }
        val layoutKey = prefs.getString(KEY_LAYOUT, null)
        val layout = if (layoutKey != null) {
            PageLayoutMode.fromKey(layoutKey)
        } else if (prefs.getBoolean(KEY_LEGACY_DOUBLE, false)) {
            // 0.4 及以前用布尔 double_page 表示普通双页，迁移到新页面模式
            PageLayoutMode.DOUBLE
        } else {
            PageLayoutMode.SINGLE
        }
        return ReaderSettings(
            pageTurnMode = PageTurnMode.fromKey(prefs.getString(KEY_MODE, PageTurnMode.LTR.key)),
            tapToTurnEnabled = tapEnabled,
            layoutMode = layout,
            warmPaperBackground = prefs.getBoolean(KEY_WARM_BG, false),
            fillScreen = prefs.getBoolean(KEY_FILL_SCREEN, false),
            pageTransition = PageTransition.fromKey(prefs.getString(KEY_TRANSITION, PageTransition.SLIDE.key)),
        )
    }

    fun save(settings: ReaderSettings) {
        prefs.edit()
            .putInt(KEY_VERSION, 2)
            .putString(KEY_MODE, settings.pageTurnMode.key)
            .putBoolean(KEY_TAP_TURN, settings.tapToTurnEnabled)
            .putString(KEY_LAYOUT, settings.layoutMode.key)
            .putBoolean(KEY_LEGACY_DOUBLE, settings.layoutMode.isSpread)
            .putBoolean(KEY_WARM_BG, settings.warmPaperBackground)
            .putBoolean(KEY_FILL_SCREEN, settings.fillScreen)
            .putString(KEY_TRANSITION, settings.pageTransition.key)
            .apply()
    }

    companion object {
        const val KEY_VERSION = "settings_version"
        const val KEY_MODE = "page_turn_mode"
        const val KEY_TAP_TURN = "tap_to_turn_enabled"
        const val KEY_LAYOUT = "page_layout_mode"
        const val KEY_LEGACY_DOUBLE = "double_page"
        const val KEY_WARM_BG = "warm_paper_bg"
        const val KEY_FILL_SCREEN = "fill_screen"
        const val KEY_TRANSITION = "page_transition"
    }
}
