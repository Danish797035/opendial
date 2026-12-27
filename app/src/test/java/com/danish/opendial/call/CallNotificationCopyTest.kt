package com.danish.opendial.call

import org.junit.Assert.assertEquals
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
}
