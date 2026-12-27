package com.danish.opendial.util

/** Action triggered by a horizontal swipe on a Recents row. */
enum class RecentsSwipeAction { NONE, CALL, DELETE }

/**
 * Resolves the horizontal swipe gesture on a Recents row.
 * Swipe right (positive drag) places a call; swipe left (negative drag) deletes the entry
 * (it is moved to Recently deleted and can be restored). Drags inside the threshold do nothing.
 */
object RecentsSwipe {
    fun resolve(dragged: Float, threshold: Float): RecentsSwipeAction = when {
        dragged > threshold -> RecentsSwipeAction.CALL
        dragged < -threshold -> RecentsSwipeAction.DELETE
        else -> RecentsSwipeAction.NONE
    }
}
