package com.yingye.comics.data

import com.yingye.comics.ui.doubleCoverSpreadCount
import com.yingye.comics.ui.logicalStartOfSpread
import com.yingye.comics.ui.pagesOfSpread
import com.yingye.comics.ui.spreadOfPage
import org.junit.Assert.assertEquals
import org.junit.Test

/** 页面布局模式（单页/双页/双页带封面）的页到 spread 映射测试。 */
class ReaderLayoutTest {

    @Test
    fun normalDoublePagePairsAdjacentPages() {
        val layout = PageLayoutMode.DOUBLE
        assertEquals(listOf(0, 1), pagesOfSpread(0, 6, layout))
        assertEquals(listOf(2, 3), pagesOfSpread(1, 6, layout))
        assertEquals(listOf(4, 5), pagesOfSpread(2, 6, layout))
        // 奇数页：最后一组只有一页
        assertEquals(listOf(4), pagesOfSpread(2, 5, layout))
        assertEquals(0, spreadOfPage(0, layout))
        assertEquals(0, spreadOfPage(1, layout))
        assertEquals(2, spreadOfPage(4, layout))
        assertEquals(2, logicalStartOfSpread(1, layout))
    }

    @Test
    fun doublePageWithCoverShowsCoverAloneThenPairs() {
        val layout = PageLayoutMode.DOUBLE_COVER
        assertEquals(4, doubleCoverSpreadCount(6))
        assertEquals(3, doubleCoverSpreadCount(5))
        assertEquals(1, doubleCoverSpreadCount(1))
        assertEquals(listOf(0), pagesOfSpread(0, 6, layout))
        assertEquals(listOf(1, 2), pagesOfSpread(1, 6, layout))
        assertEquals(listOf(3, 4), pagesOfSpread(2, 6, layout))
        assertEquals(listOf(5), pagesOfSpread(3, 6, layout))
        assertEquals(0, spreadOfPage(0, layout))
        assertEquals(1, spreadOfPage(1, layout))
        assertEquals(1, spreadOfPage(2, layout))
        assertEquals(2, spreadOfPage(3, layout))
        assertEquals(3, spreadOfPage(5, layout))
        assertEquals(0, logicalStartOfSpread(0, layout))
        assertEquals(1, logicalStartOfSpread(1, layout))
        assertEquals(5, logicalStartOfSpread(3, layout))
    }

    @Test
    fun singleAndContinuousModesAreClassified() {
        assertEquals(true, PageLayoutMode.DOUBLE.isSpread)
        assertEquals(true, PageLayoutMode.DOUBLE_COVER.isSpread)
        assertEquals(false, PageLayoutMode.SINGLE.isSpread)
        assertEquals(true, PageLayoutMode.CONTINUOUS_HORIZONTAL.isContinuous)
        assertEquals(true, PageLayoutMode.CONTINUOUS_VERTICAL.isContinuous)
        assertEquals(false, PageLayoutMode.SINGLE.isContinuous)
    }
}
