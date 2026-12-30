package com.danish.opendial.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class PrefsStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("opendial_prefs", Context.MODE_PRIVATE)

    fun getFavourites(): List<Favourite> {
        val raw = prefs.getString(KEY_FAVOURITES, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val o = array.optJSONObject(i) ?: continue
                    val number = o.optString("number").trim()
                    if (number.isEmpty()) continue
                    add(
                        Favourite(
                            contactId = o.optLong("contactId", -1L),
                            name = o.optString("name").trim().ifEmpty { number },
                            number = number
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveFavourites(favourites: List<Favourite>) {
        val array = JSONArray()
        favourites.forEach {
            array.put(
                JSONObject()
                    .put("contactId", it.contactId)
                    .put("name", it.name)
                    .put("number", it.number)
            )
        }
        prefs.edit().putString(KEY_FAVOURITES, array.toString()).apply()
    }

    fun getSpeedDialNumbers(): Map<Int, String> {
        val raw = prefs.getString(KEY_SPEED_DIAL, null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            buildMap {
                for (key in 2..9) {
                    val number = obj.optString(key.toString()).trim()
                    if (number.isNotEmpty()) put(key, number)
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun saveSpeedDialNumbers(map: Map<Int, String>) {
        val obj = JSONObject()
        map.forEach { (key, number) -> if (key in 2..9 && number.isNotBlank()) obj.put(key.toString(), number) }
        prefs.edit().putString(KEY_SPEED_DIAL, obj.toString()).apply()
    }

    var themeMode: String
        get() = prefs.getString(KEY_THEME, "system") ?: "system"
        set(value) {
            prefs.edit().putString(KEY_THEME, value).apply()
        }

    fun getUiPrefs(): UiPrefs = UiPrefs(
        blackTheme = prefs.getBoolean("ui_black_theme", false),
        dialPadTone = prefs.getBoolean("ui_dial_pad_tone", true),
        showOperator = prefs.getBoolean("ui_show_operator", false),
        swipeToCall = prefs.getBoolean("ui_swipe_to_call", true),
        flashAlerts = prefs.getBoolean("ui_flash_alerts", false),
        flipToSilence = prefs.getBoolean("ui_flip_to_silence", false),
        contactImageBackground = prefs.getBoolean("ui_contact_image_background", false),
        disableProximity = prefs.getBoolean("ui_disable_proximity", false),
        callbackSimCheck = prefs.getBoolean("ui_callback_sim_check", false),
        accentColor = prefs.getString("ui_accent_color", "blue") ?: "blue",
        tabOrder = prefs.getString("ui_tab_order", "") ?: "",
        hiddenTabs = prefs.getString("ui_hidden_tabs", "") ?: "",
        defaultTab = prefs.getString("ui_default_tab", "RECENTS") ?: "RECENTS"
    )

    fun saveUiPrefs(p: UiPrefs) {
        prefs.edit()
            .putBoolean("ui_black_theme", p.blackTheme)
            .putBoolean("ui_dial_pad_tone", p.dialPadTone)
            .putBoolean("ui_show_operator", p.showOperator)
            .putBoolean("ui_swipe_to_call", p.swipeToCall)
            .putBoolean("ui_flash_alerts", p.flashAlerts)
            .putBoolean("ui_flip_to_silence", p.flipToSilence)
            .putBoolean("ui_contact_image_background", p.contactImageBackground)
            .putBoolean("ui_disable_proximity", p.disableProximity)
            .putBoolean("ui_callback_sim_check", p.callbackSimCheck)
            .putString("ui_accent_color", p.accentColor)
            .putString("ui_tab_order", p.tabOrder)
            .putString("ui_hidden_tabs", p.hiddenTabs)
            .putString("ui_default_tab", p.defaultTab)
            .apply()
    }

    fun getBackground(): BackgroundConfig {
        val type = BackgroundType.fromKey(prefs.getString(KEY_BG_TYPE, null))
        val path = prefs.getString(KEY_BG_PATH, null)
        val valid = when (type) {
            BackgroundType.NONE -> false
            BackgroundType.GRADIENT -> !path.isNullOrBlank()
            else -> !path.isNullOrBlank() && java.io.File(path).exists()
        }
        return if (valid) BackgroundConfig(type, path) else BackgroundConfig()
    }

    fun saveBackground(config: BackgroundConfig) {
        prefs.edit()
            .putString(KEY_BG_TYPE, config.type.name)
            .putString(KEY_BG_PATH, config.path)
            .apply()
    }

    companion object {
        private const val KEY_FAVOURITES = "favourites_json"
        private const val KEY_SPEED_DIAL = "speed_dial_json"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_BG_TYPE = "bg_type"
        private const val KEY_BG_PATH = "bg_path"
    }
}

data class UiPrefs(
    val blackTheme: Boolean = false,
    val dialPadTone: Boolean = true,
    val showOperator: Boolean = false,
    val swipeToCall: Boolean = true,
    val flashAlerts: Boolean = false,
    val flipToSilence: Boolean = false,
    val contactImageBackground: Boolean = false,
    val disableProximity: Boolean = false,
    val callbackSimCheck: Boolean = false,
    val accentColor: String = "blue",
    val tabOrder: String = "",
    val hiddenTabs: String = "",
    val defaultTab: String = "RECENTS"
)
