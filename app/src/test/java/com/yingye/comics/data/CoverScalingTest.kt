package com.yingye.comics.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CoverScalingTest {
    @Test
    fun scalesProportionallyToMaxEdgeWithoutUpscaling() {
        assertEquals(504 to 720, scaledWithinMaxEdge(1400, 2000, 720))
        assertEquals(720 to 480, scaledWithinMaxEdge(1500, 1000, 720))
        assertEquals(480 to 720, scaledWithinMaxEdge(800, 1200, 720))
        assertEquals(560 to 840, scaledWithinMaxEdge(800, 1200, 840))
        assertEquals(720 to 1080, scaledWithinMaxEdge(800, 1200, 1080))
        assertEquals(720 to 540, scaledWithinMaxEdge(1200, 900, 720))
        assertEquals(800 to 1200, scaledWithinMaxEdge(800, 1200, 1200))
        assertEquals(400 to 400, scaledWithinMaxEdge(400, 400, 720))
        assertEquals(1 to 1, scaledWithinMaxEdge(1, 1, 480))
        assertEquals(20 to 1, scaledWithinMaxEdge(1000, 1, 20))
    }
}
