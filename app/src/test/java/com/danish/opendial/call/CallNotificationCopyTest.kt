package com.danish.opendial.call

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
        assertEquals(CallActionCopy("Mute", CallNotificationIcon.MIC_OFF), CallNotificationCopy.muteAction(false))
        assertEquals(CallActionCopy("Unmute", CallNotificationIcon.MIC), CallNotificationCopy.muteAction(true))
    }

    @Test
    fun speakerShortcutDescribesTheActionItWillPerform() {
        assertEquals(CallActionCopy("Speaker on", CallNotificationIcon.VOLUME_UP), CallNotificationCopy.speakerAction(false))
        assertEquals(CallActionCopy("Speaker off", CallNotificationIcon.VOLUME_OFF), CallNotificationCopy.speakerAction(true))
    }

    @Test
    fun ongoingNotificationOffersMuteSpeakerAndEndCall() {
        assertEquals(
            listOf(
                CallActionCopy("Mute", CallNotificationIcon.MIC_OFF),
                CallActionCopy("Speaker on", CallNotificationIcon.VOLUME_UP),
                CallActionCopy("End call", CallNotificationIcon.HANGUP)
            ),
            CallNotificationCopy.ongoingActions(isMuted = false, isSpeakerOn = false)
        )
    }

    @Test
    fun ongoingNotificationShortcutsReflectMuteAndSpeakerState() {
        val actions = CallNotificationCopy.ongoingActions(isMuted = true, isSpeakerOn = true)
        assertEquals(CallActionCopy("Unmute", CallNotificationIcon.MIC), actions[0])
        assertEquals(CallActionCopy("Speaker off", CallNotificationIcon.VOLUME_OFF), actions[1])
        assertEquals(CallActionCopy("End call", CallNotificationIcon.HANGUP), actions[2])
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
}
