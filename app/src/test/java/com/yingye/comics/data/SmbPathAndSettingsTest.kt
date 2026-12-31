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
        assertEquals(3, ViewMode.entries.size)
        ViewMode.entries.forEach { assertEquals(it, ViewMode.fromKey(it.key)) }
        // 尺寸滑块 0..1：网格最小格宽与列表封面高度单调递增（最小更小：64dp / 40dp）；瀑布流列数随滑块增大而减少（条目变大）
        assertTrue(defaults.gridMinSizeDp < defaults.copy(itemScale = 1f).gridMinSizeDp)
        assertTrue(defaults.listCoverHeightDp < defaults.copy(itemScale = 1f).listCoverHeightDp)
        assertEquals(64f, defaults.copy(itemScale = 0f).gridMinSizeDp, 0.01f)
        assertEquals(40f, defaults.copy(itemScale = 0f).listCoverHeightDp, 0.01f)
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
