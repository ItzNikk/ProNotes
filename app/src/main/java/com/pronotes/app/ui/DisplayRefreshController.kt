package com.pronotes.app.ui

import android.app.Activity
import android.content.Context
import android.os.Build
import android.view.Display
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.annotation.RequiresApi
import com.pronotes.app.data.ScreenRefreshRate
import kotlin.math.abs
import kotlin.math.roundToInt

data class RefreshCandidate(
    val mode: Display.Mode,
    val rate: Float,
)

data class DisplayRefreshInfo(
    val activeHz: Float,
    val maxSupportedHz: Float,
    val distinctRatesHz: List<Int>,
)

@RequiresApi(30)
private object Api30DisplayAccess {
    fun getDisplay(activity: Activity): Display? = activity.display
    fun getViewDisplay(view: View): Display? = view.display
}

@RequiresApi(31)
private object Api31AltRates {
    fun alternativeRates(mode: Display.Mode): FloatArray = mode.alternativeRefreshRates
}

@RequiresApi(35)
private object Api35WindowFrameRate {
    fun applyWindow(window: Window, targetHz: Float) {
        window.frameRateBoostOnTouchEnabled = targetHz > 65f
        val decor = window.decorView
        decor.requestedFrameRate = when {
            targetHz > 65f -> maxOf(targetHz, View.REQUESTED_FRAME_RATE_CATEGORY_HIGH)
            targetHz > 0f -> targetHz
            else -> View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT
        }
    }

    fun boostView(view: View, targetHz: Float) {
        view.requestedFrameRate = when {
            targetHz > 65f -> maxOf(targetHz, View.REQUESTED_FRAME_RATE_CATEGORY_HIGH)
            targetHz > 0f -> targetHz
            else -> View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT
        }
    }
}

/**
 * Unlocks 120Hz / 144Hz / 165Hz+ panel refresh rates across Activities, Compose Dialogs,
 * Compose Popups, and interactive Canvas Views (including Android 12+ alternativeRefreshRates
 * and Android 15+ Adaptive Refresh Rate frame-rate voting).
 */
object DisplayRefreshController {

    fun displayOf(activity: Activity): Display? =
        if (Build.VERSION.SDK_INT >= 30) Api30DisplayAccess.getDisplay(activity)
        else @Suppress("DEPRECATION") activity.windowManager.defaultDisplay

    fun displayOf(view: View): Display? =
        if (Build.VERSION.SDK_INT >= 30) Api30DisplayAccess.getViewDisplay(view)
        else view.display

    fun collectCandidates(display: Display): List<RefreshCandidate> {
        val out = ArrayList<RefreshCandidate>(8)
        for (mode in display.supportedModes) {
            out += RefreshCandidate(mode, mode.refreshRate)
            if (Build.VERSION.SDK_INT >= 31) {
                for (alt in Api31AltRates.alternativeRates(mode)) {
                    if (alt > 0f && out.none { it.mode.modeId == mode.modeId && abs(it.rate - alt) < 0.5f }) {
                        out += RefreshCandidate(mode, alt)
                    }
                }
            }
        }
        return out
    }

    fun inspect(display: Display?): DisplayRefreshInfo {
        if (display == null) {
            return DisplayRefreshInfo(activeHz = 60f, maxSupportedHz = 60f, distinctRatesHz = listOf(60))
        }
        val candidates = collectCandidates(display)
        val maxHz = candidates.maxOfOrNull { it.rate } ?: display.mode.refreshRate
        val activeHz = display.mode.refreshRate
        val distinct = candidates
            .map { it.rate.roundToInt() }
            .filter { it >= 50 }
            .distinct()
            .sorted()
        return DisplayRefreshInfo(
            activeHz = activeHz,
            maxSupportedHz = maxHz,
            distinctRatesHz = if (distinct.isEmpty()) listOf(activeHz.roundToInt()) else distinct,
        )
    }

    fun inspectContext(context: Context): DisplayRefreshInfo {
        val disp = (context as? Activity)?.let { displayOf(it) }
            ?: runCatching {
                val dm = context.getSystemService(android.hardware.display.DisplayManager::class.java)
                dm?.getDisplay(Display.DEFAULT_DISPLAY)
            }.getOrNull()
        return inspect(disp)
    }

    fun selectBestCandidate(display: Display, preference: ScreenRefreshRate): RefreshCandidate? {
        val cur = display.mode
        val all = collectCandidates(display)
        if (all.isEmpty()) return RefreshCandidate(cur, cur.refreshRate)

        val sameRes = all.filter {
            it.mode.physicalWidth == cur.physicalWidth && it.mode.physicalHeight == cur.physicalHeight
        }
        val curPixels = cur.physicalWidth.toLong() * cur.physicalHeight.toLong()

        fun pickMax(list: List<RefreshCandidate>): RefreshCandidate? =
            list.maxWithOrNull(
                compareBy<RefreshCandidate> { it.rate }
                    .thenBy { it.mode.physicalWidth == cur.physicalWidth && it.mode.physicalHeight == cur.physicalHeight }
                    .thenByDescending { abs(it.mode.physicalWidth.toLong() * it.mode.physicalHeight.toLong() - curPixels) },
            )

        val target = preference.targetHz
        if (target <= 0f) {
            val bestSame = pickMax(sameRes)
            val bestAny = pickMax(all)
            // Unlock >90Hz modes even if the display only exposes 120Hz/144Hz/165Hz at a sibling display mode.
            return if (bestAny != null && bestSame != null && bestSame.rate <= 95f && bestAny.rate >= 115f) {
                bestAny
            } else {
                bestSame ?: bestAny
            }
        }

        fun pickForTarget(list: List<RefreshCandidate>): RefreshCandidate? {
            if (list.isEmpty()) return null
            val exact = list.filter { abs(it.rate - target) <= 2.5f }
            if (exact.isNotEmpty()) return pickMax(exact)
            val under = list.filter { it.rate <= target + 2.5f }
            return if (under.isNotEmpty()) pickMax(under) else list.minByOrNull { abs(it.rate - target) }
        }

        val sameMatch = pickForTarget(sameRes)
        val anyMatch = pickForTarget(all)
        return if (anyMatch != null && sameMatch != null && anyMatch.rate - sameMatch.rate > 15f && anyMatch.rate <= target + 2.5f) {
            anyMatch
        } else {
            sameMatch ?: anyMatch
        }
    }

    fun applyToWindow(
        window: Window,
        display: Display?,
        preference: ScreenRefreshRate = ScreenRefreshRate.AUTO_MAX,
    ): Float {
        if (display == null) return 60f
        val picked = selectBestCandidate(display, preference) ?: return display.mode.refreshRate
        val lp = window.attributes
        if (lp.preferredDisplayModeId != picked.mode.modeId || abs(lp.preferredRefreshRate - picked.rate) > 0.2f) {
            lp.preferredDisplayModeId = picked.mode.modeId
            lp.preferredRefreshRate = picked.rate
            window.attributes = lp
        }
        if (Build.VERSION.SDK_INT >= 35) {
            runCatching { Api35WindowFrameRate.applyWindow(window, picked.rate) }
        }
        return picked.rate
    }

    fun applyToLayoutParams(
        display: Display?,
        lp: WindowManager.LayoutParams,
        preference: ScreenRefreshRate = ScreenRefreshRate.AUTO_MAX,
    ): Boolean {
        if (display == null) return false
        val picked = selectBestCandidate(display, preference) ?: return false
        var changed = false
        if (lp.preferredDisplayModeId != picked.mode.modeId) {
            lp.preferredDisplayModeId = picked.mode.modeId
            changed = true
        }
        if (abs(lp.preferredRefreshRate - picked.rate) > 0.2f) {
            lp.preferredRefreshRate = picked.rate
            changed = true
        }
        return changed
    }

    fun boostView(view: View, preference: ScreenRefreshRate = ScreenRefreshRate.AUTO_MAX) {
        val disp = displayOf(view) ?: return
        val picked = selectBestCandidate(disp, preference) ?: return
        if (Build.VERSION.SDK_INT >= 35) {
            runCatching { Api35WindowFrameRate.boostView(view, picked.rate) }
        }
    }
}
