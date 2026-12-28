package com.danish.opendial.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnswerGestureResolveTest {

    @Test
    fun explicitGestureWinsOverStyle() {
        assertEquals("buttons", AnswerGestureResolve.resolve("buttons", "swipe_up"))
        assertEquals("swipe_right", AnswerGestureResolve.resolve("swipe_right", "two_button"))
        assertEquals("swipe_any", AnswerGestureResolve.resolve("swipe_any", "glow"))
    }

    @Test
    fun styleFollowsSwipeAndGlideStyles() {
        assertEquals("swipe_up", AnswerGestureResolve.resolve("style", "swipe_up"))
        assertEquals("glide", AnswerGestureResolve.resolve("style", "glide"))
        assertEquals("swipe_up", AnswerGestureResolve.resolve("style", "simple_you"))
        assertEquals("swipe_up", AnswerGestureResolve.resolve("swipe_up", "glide"))
    }

    @Test
    fun styleFollowsButtonsForOtherStyles() {
        assertEquals("buttons", AnswerGestureResolve.resolve("style", "two_button"))
        assertEquals("buttons", AnswerGestureResolve.resolve("style", "banner"))
        assertEquals("buttons", AnswerGestureResolve.resolve("style", "google"))
        assertEquals("buttons", AnswerGestureResolve.resolve("style", "unknown"))
    }

    @Test
    fun labelsDescribeEffectiveControls() {
        assertEquals("Slide right to answer", AnswerGestureResolve.label("style", "glide"))
        assertEquals("Decline and answer buttons", AnswerGestureResolve.label("style", "banner"))
        assertTrue(AnswerGestureResolve.label("swipe_any", "banner").contains("answer"))
        assertTrue(AnswerGestureResolve.label("swipe_up_only", "glow").contains("Slide up"))
    }

    @Test
    fun betaStylesUseButtonsAndSliderLabel() {
        assertEquals("buttons", AnswerGestureResolve.resolve("style", "liquid_glass"))
        assertEquals("buttons", AnswerGestureResolve.resolve("style", "slider"))
        assertEquals("buttons", AnswerGestureResolve.resolve("buttons", "slider"))
        assertEquals("swipe_right", AnswerGestureResolve.resolve("swipe_right", "slider"))
        assertEquals("Decline and answer buttons", AnswerGestureResolve.label("style", "liquid_glass"))
        assertEquals("Slide right to answer · left to decline", AnswerGestureResolve.label("style", "slider"))
        assertEquals("Slide right to answer", AnswerGestureResolve.label("style", "glide"))
        assertTrue(AnswerGestureResolve.demoDirections("glide").isEmpty())
    }

    @Test
    fun previewDemoDirectionsFollowEachGesture() {
        assertEquals(listOf(0f to -1f), AnswerGestureResolve.demoDirections("swipe_up"))
        assertEquals(listOf(0f to -1f), AnswerGestureResolve.demoDirections("swipe_up_only"))
        assertEquals(listOf(1f to 0f), AnswerGestureResolve.demoDirections("swipe_right"))
        assertEquals(listOf(-1f to 0f), AnswerGestureResolve.demoDirections("swipe_left"))
        assertEquals(
            listOf(0f to -1f, 1f to 0f, 0f to 1f, -1f to 0f),
            AnswerGestureResolve.demoDirections("swipe_any")
        )
        assertTrue(AnswerGestureResolve.demoDirections("buttons").isEmpty())
    }
}
