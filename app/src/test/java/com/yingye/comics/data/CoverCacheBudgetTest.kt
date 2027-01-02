package com.yingye.comics.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CoverCacheBudgetTest {
    @Test
    fun budgetScalesWithHeapAndStaysWithinLimits() {
        val mb = 1024L * 1024L
        assertEquals(48 * 1024, coverMemoryBudgetKb(128L * mb))
        assertEquals(48 * 1024, coverMemoryBudgetKb(192L * mb))
        assertEquals(64 * 1024, coverMemoryBudgetKb(256L * mb))
        assertEquals(96 * 1024, coverMemoryBudgetKb(384L * mb))
        assertEquals(128 * 1024, coverMemoryBudgetKb(512L * mb))
        assertEquals(128 * 1024, coverMemoryBudgetKb(1024L * mb))
    }
}
