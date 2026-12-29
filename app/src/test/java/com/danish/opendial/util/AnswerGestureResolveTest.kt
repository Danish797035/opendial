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
    fun stylePickResetsOverrideSoStyleLayoutShows() {
        val gestureAfterPick = AnswerGestureResolve.STYLE_PICK_GESTURE
        assertEquals("style", gestureAfterPick)
        // Every reference-image style resolves to its own pickup layout after a style tap.
        assertEquals("buttons", AnswerGestureResolve.resolve(gestureAfterPick, "slider"))
        assertEquals("buttons", AnswerGestureResolve.resolve(gestureAfterPick, "glow"))
        assertEquals("buttons", AnswerGestureResolve.resolve(gestureAfterPick, "banner"))
        assertEquals("glide", AnswerGestureResolve.resolve(gestureAfterPick, "glide"))
        assertEquals("swipe_up", AnswerGestureResolve.resolve(gestureAfterPick, "swipe_up"))
        assertEquals("swipe_up", AnswerGestureResolve.resolve(gestureAfterPick, "simple_you"))
        assertEquals("buttons", AnswerGestureResolve.resolve(gestureAfterPick, "liquid_glass"))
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
    fun oemStylesHaveOwnPickupLabels() {
        assertEquals("buttons", AnswerGestureResolve.resolve("style", "google"))
        assertEquals("buttons", AnswerGestureResolve.resolve("style", "iphone"))
        assertEquals("buttons", AnswerGestureResolve.resolve("style", "infinix"))
        assertEquals("buttons", AnswerGestureResolve.resolve("style", "nothing"))
        assertEquals("Slide right to answer · left to decline", AnswerGestureResolve.label("style", "google"))
        assertEquals("Slide right to answer", AnswerGestureResolve.label("style", "iphone"))
        assertEquals("Frosted glass Decline and Answer buttons", AnswerGestureResolve.label("style", "infinix"))
        assertEquals("Swipe up to answer · red decline button", AnswerGestureResolve.label("style", "nothing"))
        assertEquals("Decline and answer buttons", AnswerGestureResolve.label("buttons", "google"))
        // Explicit gesture overrides still win over an OEM style layout.
        assertEquals("swipe_up", AnswerGestureResolve.resolve("swipe_up", "nothing"))
        assertEquals("swipe_any", AnswerGestureResolve.resolve("swipe_any", "iphone"))
        assertEquals(
            "Swipe right / up to answer · left / down to decline",
            AnswerGestureResolve.label("swipe_any", "nothing")
        )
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
