package com.danish.opendial.call

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class CallActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_ANSWER -> InCallManager.answer()
            ACTION_DECLINE -> InCallManager.reject()
            ACTION_HANGUP -> InCallManager.hangup()
            ACTION_TOGGLE_MUTE -> InCallManager.toggleMute()
            ACTION_TOGGLE_SPEAKER -> InCallManager.toggleSpeaker()
            ACTION_CANCEL_AUTO_REDIAL -> CallAutoRedial.cancel(context)
            ACTION_DISMISS_MISSED -> {
                val notifId = intent.getIntExtra(MissedCallNotifier.EXTRA_NOTIFICATION_ID, -1)
                if (notifId >= 0) MissedCallNotifier.dismiss(context, notifId)
            }
        }
    }

    companion object {
        const val ACTION_ANSWER = "com.danish.opendial.action.ANSWER_CALL"
        const val ACTION_DECLINE = "com.danish.opendial.action.DECLINE_CALL"
        const val ACTION_HANGUP = "com.danish.opendial.action.HANGUP_CALL"
        const val ACTION_TOGGLE_MUTE = "com.danish.opendial.action.TOGGLE_MUTE"
        const val ACTION_TOGGLE_SPEAKER = "com.danish.opendial.action.TOGGLE_SPEAKER"
        const val ACTION_CANCEL_AUTO_REDIAL = "com.danish.opendial.action.CANCEL_AUTO_REDIAL"
        const val ACTION_DISMISS_MISSED = "com.danish.opendial.action.DISMISS_MISSED"
    }
}
