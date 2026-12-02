package com.pronotes.app.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.pronotes.app.data.AppIconStyle

/**
 * Safely switches between Android launcher `<activity-alias>` icons without killing the app.
 */
object AppIconManager {
    fun apply(context: Context, style: AppIconStyle) {
        val pm = context.packageManager
        val pkg = context.packageName
        // Enable the newly chosen launcher alias FIRST so the app always has an active launcher entry.
        runCatching {
            pm.setComponentEnabledSetting(
                ComponentName(pkg, style.aliasClassName),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
        AppIconStyle.entries.forEach { entry ->
            if (entry != style) {
                runCatching {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, entry.aliasClassName),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP,
                    )
                }
            }
        }
    }
}
