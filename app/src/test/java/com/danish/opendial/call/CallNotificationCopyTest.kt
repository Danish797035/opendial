package com.danish.opendial.call

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallNotificationCopyTest {

    @Test
    fun ongoingCallStatusTextMatchesCallState() {
        assertEquals("Ongoing call", CallNotificationCopy.statusText(false, true, false, false, 1))
        assertEquals("Ongoing call · 2 calls", CallNotificationCopy.statusText(false, true, false, false, 2))
        assertEquals("Conference call", CallNotificationCopy.statusText(true, true, false, false, 3))
        assertEquals("Call on hold", CallNotificationCopy.statusText(false, false, true, false, 1))
        assertEquals("Calling…", CallNotificationCopy.statusText(false, false, false, true, 1))
        assertEquals("Call", CallNotificationCopy.statusText(false, false, false, false, 1))
    }

    @Test
    fun muteShortcutDescribesTheActionItWillPerform() {
        assertEquals(CallActionCopy("Mute", CallNotificationIcon.MIC), CallNotificationCopy.muteAction(false))
        assertEquals(CallActionCopy("Unmute", CallNotificationIcon.MIC_OFF), CallNotificationCopy.muteAction(true))
    }

    @Test
    fun speakerShortcutDescribesTheActionItWillPerform() {
        assertEquals(CallActionCopy("Speaker", CallNotificationIcon.VOLUME_UP), CallNotificationCopy.speakerAction(false))
        assertEquals(CallActionCopy("Speaker", CallNotificationIcon.VOLUME_OFF), CallNotificationCopy.speakerAction(true))
    }

    @Test
    fun ongoingNotificationOffersMuteSpeakerAndEndCall() {
        assertEquals(
            listOf(
                CallActionCopy("Mute", CallNotificationIcon.MIC),
                CallActionCopy("Speaker", CallNotificationIcon.VOLUME_UP),
                CallActionCopy("End", CallNotificationIcon.HANGUP)
            ),
            CallNotificationCopy.ongoingActions(isMuted = false, isSpeakerOn = false)
        )
    }

    @Test
    fun ongoingNotificationShortcutsReflectMuteAndSpeakerState() {
        val actions = CallNotificationCopy.ongoingActions(isMuted = true, isSpeakerOn = true)
        assertEquals(CallActionCopy("Unmute", CallNotificationIcon.MIC_OFF), actions[0])
        assertEquals(CallActionCopy("Speaker", CallNotificationIcon.VOLUME_OFF), actions[1])
        assertEquals(CallActionCopy("End", CallNotificationIcon.HANGUP), actions[2])
    }

    @Test
    fun ongoingCallNotificationNeverUsesCallStyle() {
        // Android 12+ rejects CallStyle notifications that are not backed by a foreground
        // service or a full-screen intent, so ongoing calls use plain action buttons everywhere.
        for (sdk in 24..36) {
            assertFalse(CallNotificationCopy.usesCallStyle(isRinging = false, sdkInt = sdk))
        }
    }

    @Test
    fun ringingNotificationUsesCallStyleOnAndroid12AndNewer() {
        assertFalse(CallNotificationCopy.usesCallStyle(isRinging = true, sdkInt = 24))
        assertFalse(CallNotificationCopy.usesCallStyle(isRinging = true, sdkInt = 30))
        assertTrue(CallNotificationCopy.usesCallStyle(isRinging = true, sdkInt = 31))
        assertTrue(CallNotificationCopy.usesCallStyle(isRinging = true, sdkInt = 33))
        assertTrue(CallNotificationCopy.usesCallStyle(isRinging = true, sdkInt = 36))
    }

    @Test
    fun ongoingNotificationLayoutsOnlyUseRemoteViewsAllowedViews() {
        // SystemUI inflates custom notification layouts with a filter that only allows
        // @RemoteView widgets. A <Space> spacer (used in v2.1.19) is not allowed, so the
        // ongoing-call notification failed to inflate and disappeared from the panel.
        val allowed = setOf(
            "LinearLayout", "FrameLayout", "RelativeLayout", "GridLayout",
            "TextView", "ImageView", "Button", "ImageButton", "ProgressBar",
            "ViewStub", "ViewFlipper", "AdapterViewFlipper", "ListView", "GridView",
            "StackView", "ScrollView", "HorizontalScrollView", "ViewAnimator",
            "Chronometer", "CheckBox", "RadioButton", "Switch", "ToggleButton"
        )
        val tagPattern = Regex("<([A-Za-z][A-Za-z0-9_.]*)")
        for (name in listOf("notification_call_ongoing_small.xml", "notification_call_ongoing_big.xml")) {
            val xml = readOngoingLayout(name)
            val tags = tagPattern.findAll(xml).map { it.groupValues[1] }.toSet()
            assertFalse("$name must contain widgets", tags.isEmpty())
            val unsupported = tags - allowed
            assertTrue("$name uses non-RemoteViews widget(s): $unsupported", unsupported.isEmpty())
        }
    }

    private fun readOngoingLayout(name: String): String {
        val candidates = listOf(
            File("src/main/res/layout", name),
            File("app/src/main/res/layout", name)
        )
        val file = candidates.firstOrNull { it.isFile }
            ?: error("Cannot find layout $name from ${File(".").absolutePath}")
        return file.readText()
    }
}
