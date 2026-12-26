package com.danish.opendial.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/** Switches the enabled launcher activity-alias to change the home-screen icon. */
object AppIcons {

    data class IconOption(val id: String, val label: String, val alias: String)

    val options = listOf(
        IconOption("default", "Default", ".IconDefault"),
        IconOption("black", "Black", ".IconBlack"),
        IconOption("blue", "Blue", ".IconBlue"),
        IconOption("gradient", "Gradient", ".IconGradient"),
        IconOption("green", "Green", ".IconGreen"),
        IconOption("ios", "Minimal", ".IconIos"),
        IconOption("kitkat", "KitKat", ".IconKitkat"),
        IconOption("kitty", "Kitty", ".IconKitty"),
        IconOption("samsung", "One", ".IconSamsung"),
        IconOption("whiteblue", "White Blue", ".IconWhiteBlue"),
        IconOption("google", "Pixel", ".IconGoogle"),
        IconOption("pink", "Rose", ".IconPink")
    )

    fun option(id: String): IconOption = options.firstOrNull { it.id == id } ?: options.first()

    /** Returns true when the launcher aliases were toggled. */
    fun apply(context: Context, id: String): Boolean {
        val target = option(id)
        val pm = context.packageManager
        return try {
            // Enable the chosen icon first so the app always has one launcher entry.
            pm.setComponentEnabledSetting(
                ComponentName(context.packageName, context.packageName + target.alias),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            options.filter { it.id != target.id }.forEach { opt ->
                pm.setComponentEnabledSetting(
                    ComponentName(context.packageName, context.packageName + opt.alias),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
