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

    private val applyLock = Any()

    fun option(id: String): IconOption = options.firstOrNull { it.id == id } ?: options.first()

    /** Returns true when the launcher aliases were toggled without leaving duplicate entries. */
    fun apply(context: Context, id: String): Boolean = synchronized(applyLock) {
        val target = option(id)
        val pm = context.packageManager
        val pkg = context.packageName
        fun componentFor(opt: IconOption) = ComponentName(pkg, pkg + opt.alias)

        val prevStates = HashMap<String, Int>(options.size)
        for (opt in options) {
            prevStates[opt.id] = try {
                pm.getComponentEnabledSetting(componentFor(opt))
            } catch (_: Exception) {
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            }
        }

        // Enable the chosen icon first so the app always has at least one launcher entry.
        val targetComp = componentFor(target)
        try {
            pm.setComponentEnabledSetting(
                targetComp,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        } catch (_: Exception) {
            return@synchronized false
        }

        val disabled = mutableListOf<IconOption>()
        var disableFailed = false
        for (opt in options) {
            if (opt.id == target.id) continue
            try {
                pm.setComponentEnabledSetting(
                    componentFor(opt),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
                disabled.add(opt)
            } catch (_: Exception) {
                disableFailed = true
            }
        }

        if (disableFailed) {
            // Roll back so we don't silently leave multiple launcher aliases enabled.
            var anyRestoreFailed = false
            for (opt in disabled) {
                try {
                    pm.setComponentEnabledSetting(
                        componentFor(opt),
                        prevStates[opt.id] ?: PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
                        PackageManager.DONT_KILL_APP
                    )
                } catch (_: Exception) {
                    anyRestoreFailed = true
                }
            }
            val prevTarget = prevStates[target.id] ?: PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            // Keep target enabled if any restore failed so the app never disappears from the launcher.
            if (!anyRestoreFailed && prevTarget != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                try {
                    pm.setComponentEnabledSetting(
                        targetComp,
                        prevTarget,
                        PackageManager.DONT_KILL_APP
                    )
                } catch (_: Exception) {
                }
            }
            return@synchronized false
        }
        true
    }
}
