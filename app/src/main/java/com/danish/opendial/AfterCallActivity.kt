package com.danish.opendial

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.danish.opendial.data.PrefsStore
import com.danish.opendial.ui.AfterCallScreen
import com.danish.opendial.ui.theme.OpenDialTheme

class AfterCallActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = PrefsStore(this)
        val themeMode = prefs.themeMode
        val ui = prefs.getUiPrefs()
        setContent {
            OpenDialTheme(themeMode = themeMode, blackTheme = ui.blackTheme, accentColor = ui.accentColor) {
                AfterCallScreen(onDone = { finish() })
            }
        }
    }
}
