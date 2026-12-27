package com.danish.opendial.util

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentsSwipeTest {

    @Test
    fun swipeRightCalls() {
        assertEquals(RecentsSwipeAction.CALL, RecentsSwipe.resolve(400f, 315f))
    }

    @Test
    fun swipeLeftDeletes() {
        assertEquals(RecentsSwipeAction.DELETE, RecentsSwipe.resolve(-400f, 315f))
    }

    @Test
    fun shortDragsDoNothing() {
        assertEquals(RecentsSwipeAction.NONE, RecentsSwipe.resolve(0f, 315f))
        assertEquals(RecentsSwipeAction.NONE, RecentsSwipe.resolve(315f, 315f))
        assertEquals(RecentsSwipeAction.NONE, RecentsSwipe.resolve(-315f, 315f))
        assertEquals(RecentsSwipeAction.NONE, RecentsSwipe.resolve(-100f, 315f))
    }
}
