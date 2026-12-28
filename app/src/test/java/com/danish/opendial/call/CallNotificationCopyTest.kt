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
    fun ongoingNotificationOffersSpeakerMuteAndHangUp() {
        assertEquals(
            listOf(
                CallActionCopy("Speaker", CallNotificationIcon.VOLUME_UP),
                CallActionCopy("Mute", CallNotificationIcon.MIC),
                CallActionCopy("Hang up", CallNotificationIcon.HANGUP)
            ),
            CallNotificationCopy.ongoingActions(isMuted = false, isSpeakerOn = false)
        )
    }

    @Test
    fun ongoingNotificationShortcutsReflectMuteAndSpeakerState() {
        val actions = CallNotificationCopy.ongoingActions(isMuted = true, isSpeakerOn = true)
        assertEquals(CallActionCopy("Speaker", CallNotificationIcon.VOLUME_OFF), actions[0])
        assertEquals(CallActionCopy("Unmute", CallNotificationIcon.MIC_OFF), actions[1])
        assertEquals(CallActionCopy("Hang up", CallNotificationIcon.HANGUP), actions[2])
    }

    @Test
    fun callNotificationsUseCallStyleOnAndroid12AndNewer() {
        // Android 12+ renders the native CallStyle call card; older versions use the plain
        // notification fallback (custom RemoteViews pills for ongoing calls).
        for (sdk in 24..30) {
            assertFalse(CallNotificationCopy.usesCallStyle(sdk))
        }
        for (sdk in 31..36) {
            assertTrue(CallNotificationCopy.usesCallStyle(sdk))
        }
    }

    @Test
    fun callStyleAppliesToOngoingOnAndroid12Plus() {
        // Ringing calls use OpenDial's own liquid-glass RemoteViews card; CallStyle is
        // kept for the ongoing-call panel card on Android 12+.
        assertFalse(CallNotificationCopy.usesCallStyle(24))
        assertFalse(CallNotificationCopy.usesCallStyle(30))
        assertTrue(CallNotificationCopy.usesCallStyle(31))
        assertTrue(CallNotificationCopy.usesCallStyle(33))
        assertTrue(CallNotificationCopy.usesCallStyle(36))
    }

    @Test
    fun callerInitialUsesLetterOrNumberMarker() {
        assertEquals("R", CallNotificationCopy.callerInitial("Rahil Khatun"))
        assertEquals("A", CallNotificationCopy.callerInitial("  aman"))
        assertEquals("#", CallNotificationCopy.callerInitial("+91 98765 43210"))
        assertEquals("#", CallNotificationCopy.callerInitial("98765"))
        assertEquals("?", CallNotificationCopy.callerInitial(""))
        assertEquals("?", CallNotificationCopy.callerInitial("   "))
        assertEquals("U", CallNotificationCopy.callerInitial("Unknown number"))
    }

    @Test
    fun ringingSubtitleAppendsSimLabelOnlyWhenPresent() {
        assertEquals("Incoming call", CallNotificationCopy.ringingSubtitle(null))
        assertEquals("Incoming call", CallNotificationCopy.ringingSubtitle(""))
        assertEquals("Incoming call", CallNotificationCopy.ringingSubtitle("   "))
        assertEquals("Incoming call · Airtel 4G", CallNotificationCopy.ringingSubtitle("Airtel 4G"))
        assertEquals("Incoming call · Jio", CallNotificationCopy.ringingSubtitle("  Jio  "))
    }

    @Test
    fun notificationLayoutsOnlyUseRemoteViewsAllowedViews() {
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
        val layouts = listOf(
            "notification_call_ongoing_small.xml",
            "notification_call_ongoing_big.xml",
            "notification_call_ringing_small.xml",
            "notification_call_ringing_big.xml"
        )
        for (name in layouts) {
            val xml = readLayout(name)
            val tags = tagPattern.findAll(xml).map { it.groupValues[1] }.toSet()
            assertFalse("$name must contain widgets", tags.isEmpty())
            val unsupported = tags - allowed
            assertTrue("$name uses non-RemoteViews widget(s): $unsupported", unsupported.isEmpty())
        }
    }

    @Test
    fun ringingLayoutsKeepRemoteViewsIdsAndRoundActionButtons() {
        val small = readLayout("notification_call_ringing_small.xml")
        val big = readLayout("notification_call_ringing_big.xml")
        for (id in listOf("notif_ring_root", "notif_ring_avatar", "notif_ring_title", "notif_ring_subtitle")) {
            assertTrue("small layout missing $id", small.contains("@+id/$id"))
            assertTrue("big layout missing $id", big.contains("@+id/$id"))
        }
        assertTrue(small.contains("@+id/notif_ring_decline_small\""))
        assertTrue(small.contains("@+id/notif_ring_answer_small\""))
        assertTrue(big.contains("@+id/notif_ring_decline\""))
        assertTrue(big.contains("@+id/notif_ring_answer\""))
        // beta.6 iPhone-style card: smoked glass background and round glossy action buttons;
        // no legacy "INCOMING CALL" overline or ring-wave artwork.
        assertTrue(small.contains("@drawable/notif_call_glass_bg"))
        assertTrue(big.contains("@drawable/notif_call_glass_bg"))
        assertTrue(small.contains("@drawable/notif_call_circle_decline_bg"))
        assertTrue(big.contains("@drawable/notif_call_circle_decline_bg"))
        assertTrue(small.contains("@drawable/notif_call_circle_answer_bg"))
        assertTrue(big.contains("@drawable/notif_call_circle_answer_bg"))
        assertFalse(big.contains("INCOMING CALL"))
        assertFalse(big.contains("notif_call_wave_art"))
    }

    private fun readLayout(name: String): String {
        val candidates = listOf(
            File("src/main/res/layout", name),
            File("app/src/main/res/layout", name)
        )
        val file = candidates.firstOrNull { it.isFile }
            ?: error("Cannot find layout $name from ${File(".").absolutePath}")
        return file.readText()
    }
}
