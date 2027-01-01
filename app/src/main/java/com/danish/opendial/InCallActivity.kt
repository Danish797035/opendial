package com.danish.opendial

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.danish.opendial.data.PrefsStore
import com.danish.opendial.ui.InCallScreen
import com.danish.opendial.ui.theme.OpenDialTheme

class InCallActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        // Let InCallScreen control screen wake cleanly while calls are ringing/active.

        val prefs = PrefsStore(this)
        val themeMode = prefs.themeMode
        val ui = prefs.getUiPrefs()
        setContent {
            OpenDialTheme(
                themeMode = themeMode,
                blackTheme = ui.blackTheme,
                accentColor = ui.accentColor,
                dynamicColor = ui.dynamicColor,
                uiDensity = ui.uiDensity,
                listCardStyle = ui.listCardStyle,
                uiFontScale = ui.uiFontScale,
                uiCornerStyle = ui.uiCornerStyle,
                bottomBarStyle = ui.bottomBarStyle
            ) {
                InCallScreen()
            }
        }
    }
}
