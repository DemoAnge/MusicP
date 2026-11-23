package com.example.music.ui.nowplaying

import org.junit.Assert.assertEquals
import org.junit.Test

class QueueDragMathTest {
    @Test
    fun targetStaysUntilHalfARow() {
        assertEquals(2, QueueDragMath.targetIndex(2, offsetY = 20f, stridePx = 80f, lastIndex = 5))
        assertEquals(3, QueueDragMath.targetIndex(2, offsetY = 40f, stridePx = 80f, lastIndex = 5))
        assertEquals(1, QueueDragMath.targetIndex(2, offsetY = -40f, stridePx = 80f, lastIndex = 5))
    }

    @Test
    fun targetClampsToQueueEnds() {
        assertEquals(0, QueueDragMath.targetIndex(0, offsetY = -200f, stridePx = 80f, lastIndex = 4))
        assertEquals(4, QueueDragMath.targetIndex(3, offsetY = 500f, stridePx = 80f, lastIndex = 4))
    }

    @Test
    fun zeroStrideDoesNotMove() {
        assertEquals(1, QueueDragMath.targetIndex(1, offsetY = 40f, stridePx = 0f, lastIndex = 4))
    }

    @Test
    fun neighborsOpenAGapTowardTheDrop() {
        val stride = 70f
        assertEquals(0f, QueueDragMath.neighborShiftPx(1, fromIndex = 1, targetIndex = 3, stride), 0f)
        assertEquals(-stride, QueueDragMath.neighborShiftPx(2, fromIndex = 1, targetIndex = 3, stride), 0f)
        assertEquals(-stride, QueueDragMath.neighborShiftPx(3, fromIndex = 1, targetIndex = 3, stride), 0f)
        assertEquals(0f, QueueDragMath.neighborShiftPx(0, fromIndex = 1, targetIndex = 3, stride), 0f)
        assertEquals(stride, QueueDragMath.neighborShiftPx(1, fromIndex = 3, targetIndex = 1, stride), 0f)
        assertEquals(stride, QueueDragMath.neighborShiftPx(2, fromIndex = 3, targetIndex = 1, stride), 0f)
        assertEquals(0f, QueueDragMath.neighborShiftPx(3, fromIndex = 3, targetIndex = 1, stride), 0f)
    }

    @Test
    fun noShiftWhenDropIsTheSameRow() {
        assertEquals(0f, QueueDragMath.neighborShiftPx(2, fromIndex = 1, targetIndex = 1, stridePx = 70f), 0f)
    }
}
