package com.pronotes.app.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.pronotes.app.data.AppIconStyle

/**
 * Safely switches between Android launcher `<activity-alias>` icons without killing the app.
 */
object AppIconManager {
    fun apply(context: Context, style: AppIconStyle, allowLauncherRefresh: Boolean = false) {
        val appCtx = context.applicationContext
        val pm = appCtx.packageManager
        val pkg = appCtx.packageName
        val target = ComponentName(pkg, style.aliasClassName)
        val currentTargetState = runCatching { pm.getComponentEnabledSetting(target) }.getOrNull()
        val targetAlreadyActive = currentTargetState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
            (style == AppIconStyle.AUTO && currentTargetState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        if (!targetAlreadyActive) {
            runCatching {
                pm.setComponentEnabledSetting(
                    target,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
        val disableFlag = if (allowLauncherRefresh) 0 else PackageManager.DONT_KILL_APP
        AppIconStyle.entries.forEach { entry ->
            if (entry != style) {
                val other = ComponentName(pkg, entry.aliasClassName)
                val otherState = runCatching { pm.getComponentEnabledSetting(other) }.getOrNull()
                // Alternate aliases declare android:enabled="false" in the manifest, so DEFAULT is already disabled.
                val alreadyDisabled = otherState == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ||
                    (entry != AppIconStyle.AUTO && otherState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
                if (!alreadyDisabled) {
                    runCatching {
                        pm.setComponentEnabledSetting(
                            other,
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            disableFlag,
                        )
                    }
                }
            }
        }
    }

    fun syncFromSettings(context: Context) {
        val style = runCatching {
            com.pronotes.app.data.SettingsStore.get(context.applicationContext).settings.value.appIcon
        }.getOrDefault(AppIconStyle.AUTO)
        apply(context, style, allowLauncherRefresh = false)
    }
}
