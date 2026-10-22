package com.example

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/** The launcher icons the user can pick in Settings > App Icon. Blue is the default. */
enum class AppIcon(val label: String, val aliasName: String, val previewRes: Int) {
    BLUE("Blue", "com.example.LauncherBlue", R.drawable.icon_preview_blue),
    GREEN("Green", "com.example.LauncherGreen", R.drawable.icon_preview_green),
    RED("Red", "com.example.LauncherRed", R.drawable.icon_preview_red),
    DARK("Dark", "com.example.LauncherDark", R.drawable.icon_preview_dark)
}

object AppIconManager {
    private fun component(context: Context, icon: AppIcon) =
        ComponentName(context.packageName, icon.aliasName)

    /** Which icon is on the launcher right now (Blue if nothing else is enabled). */
    fun current(context: Context): AppIcon {
        val pm = context.packageManager
        return AppIcon.values().firstOrNull { icon ->
            val state = pm.getComponentEnabledSetting(component(context, icon))
            state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (icon == AppIcon.BLUE && state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        } ?: AppIcon.BLUE
    }

    /** Enables the chosen icon and disables the others. The app is not killed. */
    fun set(context: Context, icon: AppIcon) {
        val pm = context.packageManager
        // Enable the new one first so the app never has zero launcher entries.
        pm.setComponentEnabledSetting(
            component(context, icon),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        AppIcon.values().filter { it != icon }.forEach {
            pm.setComponentEnabledSetting(
                component(context, it),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }
}
