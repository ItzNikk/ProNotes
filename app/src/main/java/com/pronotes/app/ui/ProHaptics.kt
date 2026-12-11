package com.pronotes.app.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * CompositionLocal reflecting the user's `settings.haptics` preference so every
 * tactile interaction across Library, Editor, Split Notes, Reader, and Workbench
 * respects the global Haptics setting cleanly without needing a SettingsStore lookup.
 */
val LocalHapticsEnabled = compositionLocalOf { true }

/**
 * Rich, crisp, low-latency haptic palette tailored for Pro Notes.
 * Uses Android 11+ (CONFIRM/REJECT/GESTURE_START/GESTURE_END) and Android 14+
 * (SEGMENT_TICK / SEGMENT_FREQUENT_TICK) constants when available, falling back
 * smoothly to CLOCK_TICK / CONTEXT_CLICK / LONG_PRESS on older API levels.
 */
object ProHaptics {

    /** Ultra-light detent tick for sliders, page dots, grid snaps, and swipe switches. */
    fun tick(view: View?, enabled: Boolean = true) {
        if (!enabled || view == null) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    /** Crisp tactile tap for tool switches, quick presets, color swatches, and chips. */
    fun tap(view: View?, enabled: Boolean = true) {
        if (!enabled || view == null) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_TICK
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        }
        view.performHapticFeedback(constant)
    }

    /** Magnetic snap click when aligning Workbench items or hitting Split Notes ratio detents. */
    fun snap(view: View?, enabled: Boolean = true) {
        if (!enabled || view == null) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.GESTURE_START
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    /** Satisfying positive confirmation for scribble-to-erase, save, favorite, and Split open. */
    fun confirm(view: View?, enabled: Boolean = true) {
        if (!enabled || view == null) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        }
        view.performHapticFeedback(constant)
    }

    /** Gentle tactile release when ending a drag, resize, or swipe snap. */
    fun release(view: View?, enabled: Boolean = true) {
        if (!enabled || view == null) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.GESTURE_END
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    /** Noticeable heavy feedback for long-press grab, delete, or destructive reset. */
    fun heavy(view: View?, enabled: Boolean = true) {
        if (!enabled || view == null) return
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    /** Subtle double-beat nudge for invalid/blocked actions. */
    fun reject(view: View?, enabled: Boolean = true) {
        if (!enabled || view == null) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(constant)
    }
}

@Immutable
class ProHapticController(
    private val view: View,
    private val enabled: Boolean,
) {
    fun tick() = ProHaptics.tick(view, enabled)
    fun tap() = ProHaptics.tap(view, enabled)
    fun snap() = ProHaptics.snap(view, enabled)
    fun confirm() = ProHaptics.confirm(view, enabled)
    fun release() = ProHaptics.release(view, enabled)
    fun heavy() = ProHaptics.heavy(view, enabled)
    fun reject() = ProHaptics.reject(view, enabled)
}

@Composable
fun rememberProHaptics(enabledOverride: Boolean? = null): ProHapticController {
    val view = LocalView.current
    val enabled = enabledOverride ?: LocalHapticsEnabled.current
    return remember(view, enabled) { ProHapticController(view, enabled) }
}
