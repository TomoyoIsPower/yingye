package com.yingye.comics.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** SMB 路径规范化/输入换算与阅读设置枚举的纯 JVM 测试。 */
class SmbPathAndSettingsTest {

    @Test
    fun normalizeConvertsAndCollapsesSeparators() {
        assertEquals("插画-pixiv", SmbPaths.normalize(" /插画-pixiv/ "))
        assertEquals("a\\b\\c", SmbPaths.normalize("a//b\\\\c"))
        assertEquals("E:\\插画-pixiv", SmbPaths.normalize("E:/插画-pixiv"))
        assertEquals("插画-pixiv\\作者A\\作品1.zip", SmbPaths.normalize("/插画-pixiv///作者A/作品1.zip/"))
        assertEquals("", SmbPaths.normalize(""))
        assertEquals("", SmbPaths.normalize("\\\\\\"))
        // 旧实现（Regex.replace 替换串）在此类输入上会抛 IllegalArgumentException("character to be escaped is missing")
        assertEquals("a\\b", SmbPaths.normalize("a\\b"))
    }

    @Test
    fun windowsDrivePathInShareOrDirectoryIsMappedToShareAndRelativeDirectory() {
        // 用户原始填法：共享名、起始目录都填了 E:\插画-pixiv
        val r1 = SmbPaths.resolve("E:\\插画-pixiv", "E:\\插画-pixiv")
        assertEquals("E", r1.share)
        assertEquals("插画-pixiv", r1.directory)

        // 共享名是盘符路径，起始目录为空
        val r2 = SmbPaths.resolve("E:\\插画-pixiv", "")
        assertEquals("E", r2.share)
        assertEquals("插画-pixiv", r2.directory)

        // 共享名正确，起始目录误填盘符绝对路径
        val r3 = SmbPaths.resolve("E", "E:\\插画-pixiv")
        assertEquals("E", r3.share)
        assertEquals("插画-pixiv", r3.directory)

        // 正确的本机默认填法
        val r4 = SmbPaths.resolve("E", "插画-pixiv")
        assertEquals("E", r4.share)
        assertEquals("插画-pixiv", r4.directory)

        // 正斜杠与子目录
        val r5 = SmbPaths.resolve(" E ", "插画-pixiv/作者A/作品")
        assertEquals("E", r5.share)
        assertEquals("插画-pixiv\\作者A\\作品", r5.directory)

        // 共享根目录
        val r6 = SmbPaths.resolve("E", "")
        assertEquals("E", r6.share)
        assertEquals("", r6.directory)

        // 普通共享名（不是盘符）原样保留
        val r7 = SmbPaths.resolve("comics", "")
        assertEquals("comics", r7.share)
        assertEquals("", r7.directory)

        // 管理共享 E$
        val r8 = SmbPaths.resolve("E$", "插画-pixiv")
        assertEquals("E$", r8.share)
        assertEquals("插画-pixiv", r8.directory)
    }

    @Test
    fun invalidShareInputIsRejected() {
        assertThrows(IllegalStateException::class.java) { SmbPaths.resolve("", "") }
        assertThrows(IllegalStateException::class.java) { SmbPaths.resolve("server/share", "") }
        assertThrows(IllegalStateException::class.java) { SmbPaths.resolve("\\\\server\\share", "") }
    }

    @Test
    fun pageTurnModeKeyRoundTripAndFallback() {
        PageTurnMode.entries.forEach { mode ->
            assertEquals(mode, PageTurnMode.fromKey(mode.key))
        }
        assertEquals(PageTurnMode.LTR, PageTurnMode.fromKey(null))
        assertEquals(PageTurnMode.LTR, PageTurnMode.fromKey("unknown"))
        assertEquals(4, PageTurnMode.entries.size)
        // v0.5.0：新增双向翻页与 5 种页面布局模式
        assertEquals(PageTurnMode.BOTH, PageTurnMode.fromKey("BOTH"))
        PageLayoutMode.entries.forEach { assertEquals(it, PageLayoutMode.fromKey(it.key)) }
        assertEquals(PageLayoutMode.SINGLE, PageLayoutMode.fromKey(null))
        assertEquals(5, PageLayoutMode.entries.size)
    }

    @Test
    fun displayPrefsDefaultsAndDerivedSizes() {
        val defaults = DisplayPrefs()
        assertEquals(ViewMode.GRID, defaults.viewMode)
        assertTrue(defaults.showNames)
        assertTrue(defaults.showPages)
        assertTrue(defaults.showSizes)
        // 列表文件夹行副标题只包含大小（不再附带“长按可多选收藏 / 下载”提示）；关闭大小或未统计时为空
        assertEquals("1.0 KB", folderListSubtitle(true, 1024L))
        assertEquals("", folderListSubtitle(false, 1024L))
        assertEquals("", folderListSubtitle(true, 0L))
        // 搜索结果列表副标题：页码/大小按开关拼接，再接位置说明；关闭的项不留下多余分隔符
        assertEquals("104页 · 1.0 KB · 插画-pixiv / 1-test", searchResultSubtitle(true, true, 104, 1024L, "插画-pixiv / 1-test"))
        assertEquals("1.0 KB · 插画-pixiv / 1-test", searchResultSubtitle(false, true, 104, 1024L, "插画-pixiv / 1-test"))
        assertEquals("104页 · 插画-pixiv / 1-test", searchResultSubtitle(true, false, 104, 1024L, "插画-pixiv / 1-test"))
        assertEquals("插画-pixiv / 1-test", searchResultSubtitle(false, false, 104, 1024L, "插画-pixiv / 1-test"))
        assertEquals("页数统计中… · 1.0 KB · 插画-pixiv / 1-test", searchResultSubtitle(true, true, 0, 1024L, "插画-pixiv / 1-test"))
        assertEquals("页数统计中… · 插画-pixiv / 1-test", searchResultSubtitle(true, false, 0, 1024L, "插画-pixiv / 1-test"))
        assertEquals("", searchResultSubtitle(false, false, 0, 0L, null))
        assertEquals(3, ViewMode.entries.size)
        assertEquals("瀑布", ViewMode.STAGGERED.label)
        ViewMode.entries.forEach { assertEquals(it, ViewMode.fromKey(it.key)) }
        // 尺寸滑块 0..1：网格最小格宽与列表封面高度单调递增（最小：64dp / 60dp）；瀑布流列数随滑块增大而减少（条目变大）
        assertTrue(defaults.gridMinSizeDp < defaults.copy(itemScale = 1f).gridMinSizeDp)
        assertTrue(defaults.listCoverHeightDp < defaults.copy(itemScale = 1f).listCoverHeightDp)
        assertEquals(64f, defaults.copy(itemScale = 0f).gridMinSizeDp, 0.01f)
        // 列表模式卡片封面高度范围为 60–168dp（原 40–112dp 的 1.5 倍）；默认滑块 0.4 → 103.2dp
        assertEquals(60f, defaults.copy(itemScale = 0f).listCoverHeightDp, 0.01f)
        assertEquals(168f, defaults.copy(itemScale = 1f).listCoverHeightDp, 0.01f)
        assertEquals(103.2f, defaults.listCoverHeightDp, 0.01f)
        // 收藏目录卡片宽度与主页/子目录共用同一套尺寸设置：网格自适应列宽、瀑布列宽、列表封面高度×0.76
        assertEquals(159.6f, defaults.favoriteFolderCardWidthDp(854f, ViewMode.GRID), 0.02f)
        assertEquals(201.5f, defaults.favoriteFolderCardWidthDp(854f, ViewMode.STAGGERED), 0.02f)
        assertEquals(103.2f * 0.76f, defaults.favoriteFolderCardWidthDp(854f, ViewMode.LIST), 0.02f)
        assertEquals(411f, defaults.copy(itemScale = 1f).favoriteFolderCardWidthDp(854f, ViewMode.STAGGERED), 0.02f)
        assertEquals(68.18f, defaults.copy(itemScale = 0f).favoriteFolderCardWidthDp(854f, ViewMode.GRID), 0.02f)
        assertEquals(5, defaults.copy(itemScale = 0f).staggerColumns)
        assertEquals(2, defaults.copy(itemScale = 1f).staggerColumns)
        // 排序默认值：名称升序；三字段键值往返
        assertEquals(SortField.NAME, defaults.sortField)
        assertTrue(defaults.sortAscending)
        SortField.entries.forEach { assertEquals(it, SortField.fromKey(it.key)) }
        // 瀑布流伪随机宽高比对同一 id 稳定，且在 0.62..0.98 之间
        val a1 = waterfallAspect("comic-1", "dir")
        val a2 = waterfallAspect("comic-1", "dir")
        assertEquals(a1, a2)
        assertTrue(a1 in 0.62f..0.98f)
    }

    @Test
    fun pageTransitionKeyRoundTripAndReaderDefaults() {
        PageTransition.entries.forEach { mode ->
            assertEquals(mode, PageTransition.fromKey(mode.key))
        }
        assertEquals(PageTransition.SLIDE, PageTransition.fromKey(null))
        assertEquals(PageTransition.SLIDE, PageTransition.fromKey("bogus"))
        assertTrue("must offer a no-animation direct page turn option", PageTransition.entries.any { it == PageTransition.NONE })
        assertEquals(6, PageTransition.entries.size)

        // v0.5.0 默认：进入阅读器不展示 UI、四向点击翻页开启、默认滑动过渡、单页
        val defaults = ReaderSettings()
        assertTrue(defaults.tapToTurnEnabled)
        assertEquals(PageTurnMode.LTR, defaults.pageTurnMode)
        assertEquals(PageTransition.SLIDE, defaults.pageTransition)
        assertEquals(PageLayoutMode.SINGLE, defaults.layoutMode)
        assertEquals(false, defaults.fillScreen)
        assertEquals(false, defaults.warmPaperBackground)
    }

    @Test
    fun smbDefaultsAreCleared() {
        // 安装包不得内置任何服务器 IP、共享/路径、用户名或密码
        assertEquals("", SmbDefaults.HOST)
        assertEquals("", SmbDefaults.SHARE)
        assertEquals("", SmbDefaults.START_PATH)
        assertEquals("", SmbDefaults.USERNAME)
        assertEquals("", SmbDefaults.PASSWORD)
        assertEquals("445", SmbDefaults.PORT)
    }
}
