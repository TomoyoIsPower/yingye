package com.yingye.comics.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoTurnTest {

    @Test
    fun defaultTemplatesContainClickAndSwipe() {
        val defaults = AutoTurnStore.defaultTemplates()
        assertEquals(2, defaults.size)
        val click = defaults.first { it.mode == AutoTurnMode.CLICK }
        val swipe = defaults.first { it.mode == AutoTurnMode.SWIPE }
        assertEquals(5000, click.clickIntervalMs)
        assertEquals(5000, swipe.swipeIntervalMs)
        assertEquals(300, swipe.swipeDurationMs)
        assertEquals(85, swipe.swipeStartXPercent)
        assertEquals(85, swipe.swipeStartYPercent)
        assertEquals(85, swipe.swipeEndXPercent)
        assertEquals(50, swipe.swipeEndYPercent)
        assertTrue(defaults.map { it.id }.toSet().size == defaults.size)
        assertEquals("点击_5000", click.suggestedName())
        assertEquals("滑动_300_5000", swipe.suggestedName())
    }

    @Test
    fun newTemplateDefaultSwipePointsAreBottomRightToRightMiddle() {
        val t = AutoTurnTemplate(id = "fresh", name = "fresh")
        assertEquals(85, t.swipeStartXPercent)
        assertEquals(85, t.swipeStartYPercent)
        assertEquals(85, t.swipeEndXPercent)
        assertEquals(50, t.swipeEndYPercent)
    }

    @Test
    fun suggestedNameAndBoundaryValues() {
        val click0 = AutoTurnTemplate(id = "c", name = "x", mode = AutoTurnMode.CLICK, clickIntervalMs = 0)
        val clickMax = AutoTurnTemplate(id = "c2", name = "x", mode = AutoTurnMode.CLICK, clickIntervalMs = 10_000)
        val swipeMin = AutoTurnTemplate(
            id = "s", name = "x", mode = AutoTurnMode.SWIPE,
            swipeDurationMs = 50, swipeIntervalMs = 0,
        )
        val swipeMax = AutoTurnTemplate(
            id = "s2", name = "x", mode = AutoTurnMode.SWIPE,
            swipeDurationMs = 10_000, swipeIntervalMs = 10_000,
        )
        assertEquals("点击_0", click0.suggestedName())
        assertEquals("点击_10000", clickMax.suggestedName())
        assertEquals("滑动_50_0", swipeMin.suggestedName())
        assertEquals("滑动_10000_10000", swipeMax.suggestedName())
        assertEquals(0, click0.sanitized().clickIntervalMs)
        assertEquals(10_000, clickMax.sanitized().clickIntervalMs)
        assertEquals(50, swipeMin.sanitized().swipeDurationMs)
        assertEquals(0, swipeMin.sanitized().swipeIntervalMs)
        assertEquals(10_000, swipeMax.sanitized().swipeDurationMs)
        assertEquals(10_000, swipeMax.sanitized().swipeIntervalMs)
    }

    @Test
    fun sanitizeClampsAllRangesAndTrimsName() {
        val raw = AutoTurnTemplate(
            id = "t",
            name = "  自定义  ",
            clickIntervalMs = -1,
            swipeStartXPercent = -5,
            swipeStartYPercent = 200,
            swipeEndXPercent = 50,
            swipeEndYPercent = -1,
            swipeDurationMs = 99_999,
            swipeIntervalMs = -5,
        )
        val t = raw.sanitized()
        assertEquals("自定义", t.name)
        assertEquals(AutoTurnTemplate.MIN_INTERVAL_MS, t.clickIntervalMs)
        assertEquals(0, t.swipeStartXPercent)
        assertEquals(100, t.swipeStartYPercent)
        assertEquals(50, t.swipeEndXPercent)
        assertEquals(0, t.swipeEndYPercent)
        assertEquals(AutoTurnTemplate.MAX_SWIPE_DURATION_MS, t.swipeDurationMs)
        assertEquals(AutoTurnTemplate.MIN_INTERVAL_MS, t.swipeIntervalMs)
        assertEquals("未命名模板", AutoTurnTemplate(id = "x", name = "   ").sanitized().name)
    }
}
