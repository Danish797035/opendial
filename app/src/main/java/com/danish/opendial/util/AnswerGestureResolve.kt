package com.danish.opendial.util

/**
 * Resolves which incoming-call controls are actually shown for an answering style and
 * call-pick gesture. Explicit gestures (including "buttons") always win; "style" follows
 * the answering style's own layout. Shared by the in-call screen and live previews.
 */
object AnswerGestureResolve {
    private val explicit = setOf(
        "buttons", "swipe_up", "swipe_right", "swipe_left", "swipe_any", "swipe_up_only"
    )

    /**
     * Call pick gesture saved when the user taps an answering style. Explicit swipe/tap
     * overrides are cleared so the chosen style's own pickup layout is shown in the live
     * previews and on incoming calls; the user can still re-apply an override later from
     * the Call pick gesture screen.
     */
    const val STYLE_PICK_GESTURE = "style"

    fun resolve(gesture: String, style: String): String {
        if (gesture in explicit) return gesture
        return when (style) {
            "swipe_up", "simple_you" -> "swipe_up"
            "glide" -> "glide"
            else -> "buttons"
        }
    }

    /** Short human-readable summary of the effective controls. */
    fun label(gesture: String, style: String): String = when (resolve(gesture, style)) {
        "swipe_up" -> "Swipe up to answer · down to decline"
        "swipe_up_only" -> "Slide up to answer · decline button"
        "swipe_right" -> "Swipe right to answer · left to decline"
        "swipe_left" -> "Swipe left to answer · right to decline"
        "swipe_any" -> "Swipe right / up to answer · left / down to decline"
        "glide" -> "Slide right to answer"
        else -> when {
            gesture != STYLE_PICK_GESTURE -> "Decline and answer buttons"
            style == "slider" || style == "google" -> "Slide right to answer · left to decline"
            style == "iphone" -> "Slide right to answer"
            style == "nothing" -> "Swipe up to answer · red decline button"
            style == "infinix" -> "Frosted glass Decline and Answer buttons"
            else -> "Decline and answer buttons"
        }
    }

    /**
     * Unit directions (dx, dy) that the settings live preview repeats for each effective
     * gesture. "swipe_any" cycles all four directions (up/right answer, down/left decline);
     * button layouts have no swipe demo.
     */
    fun demoDirections(gesture: String): List<Pair<Float, Float>> = when (gesture) {
        "swipe_up", "swipe_up_only" -> listOf(0f to -1f)
        "swipe_right" -> listOf(1f to 0f)
        "swipe_left" -> listOf(-1f to 0f)
        "swipe_any" -> listOf(0f to -1f, 1f to 0f, 0f to 1f, -1f to 0f)
        else -> emptyList()
    }
}
