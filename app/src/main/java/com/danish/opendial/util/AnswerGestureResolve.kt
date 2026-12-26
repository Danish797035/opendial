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

    fun resolve(gesture: String, style: String): String {
        if (gesture in explicit) return gesture
        return if (style == "swipe_up" || style == "glide" || style == "simple_you") "swipe_up"
        else "buttons"
    }

    /** Short human-readable summary of the effective controls. */
    fun label(gesture: String, style: String): String = when (resolve(gesture, style)) {
        "swipe_up" -> "Swipe up to answer · down to decline"
        "swipe_up_only" -> "Slide up to answer · decline button"
        "swipe_right" -> "Swipe right to answer · left to decline"
        "swipe_left" -> "Swipe left to answer · right to decline"
        "swipe_any" -> "Swipe right / up to answer · left / down to decline"
        else -> "Decline and answer buttons"
    }
}
