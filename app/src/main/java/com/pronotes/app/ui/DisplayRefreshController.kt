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
    fun resolveRequestedFrameRate(targetHz: Float, preferMax: Boolean): Float = when {
        targetHz > 65f -> targetHz
        preferMax -> View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
        targetHz > 0f -> targetHz
        else -> View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT
    }

    fun applyWindow(window: Window, targetHz: Float, preferMax: Boolean) {
        val high = targetHz > 65f || preferMax
        window.frameRateBoostOnTouchEnabled = high
        val requested = resolveRequestedFrameRate(targetHz, preferMax)
        window.decorView.requestedFrameRate = requested
    }

    fun boostView(view: View, targetHz: Float, preferMax: Boolean) {
        view.requestedFrameRate = resolveRequestedFrameRate(targetHz, preferMax)
    }
}

/** Pure value representation of a display mode + refresh rate pair for deterministic selection and testing. */
data class RefreshModeSpec(
    val modeId: Int,
    val physicalWidth: Int,
    val physicalHeight: Int,
    val rate: Float,
)

/**
 * Unlocks 120Hz / 144Hz / 165Hz+ panel refresh rates across Activities, Compose Dialogs,
 * BottomSheets, Compose Popups, and interactive Canvas Views (including Android 12+
 * alternativeRefreshRates and Android 15+ Adaptive Refresh Rate frame-rate voting).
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

    /** Pure deterministic mode selection testable on JVM without Android Display instances. */
    fun selectBestSpec(
        candidates: List<RefreshModeSpec>,
        currentWidth: Int,
        currentHeight: Int,
        preference: ScreenRefreshRate,
    ): RefreshModeSpec? {
        if (candidates.isEmpty()) return null
        val sameRes = candidates.filter {
            it.physicalWidth == currentWidth && it.physicalHeight == currentHeight
        }
        val curPixels = currentWidth.toLong() * currentHeight.toLong()

        fun pickMax(list: List<RefreshModeSpec>): RefreshModeSpec? =
            list.maxWithOrNull(
                compareBy<RefreshModeSpec> { it.rate }
                    .thenBy { it.physicalWidth == currentWidth && it.physicalHeight == currentHeight }
                    .thenByDescending { abs(it.physicalWidth.toLong() * it.physicalHeight.toLong() - curPixels) },
            )

        val target = preference.targetHz
        if (target <= 0f) {
            val bestSame = pickMax(sameRes)
            val bestAny = pickMax(candidates)
            // Unlock >90Hz modes even if the display only exposes 120Hz/144Hz/165Hz at a sibling display mode.
            return if (bestAny != null && bestSame != null && bestSame.rate <= 95f && bestAny.rate >= 115f) {
                bestAny
            } else {
                bestSame ?: bestAny
            }
        }

        fun pickForTarget(list: List<RefreshModeSpec>): RefreshModeSpec? {
            if (list.isEmpty()) return null
            val exact = list.filter { abs(it.rate - target) <= 2.5f }
            if (exact.isNotEmpty()) return pickMax(exact)
            val under = list.filter { it.rate <= target + 2.5f }
            return if (under.isNotEmpty()) pickMax(under) else list.minByOrNull { abs(it.rate - target) }
        }

        val sameMatch = pickForTarget(sameRes)
        val anyMatch = pickForTarget(candidates)
        return if (anyMatch != null && sameMatch != null && anyMatch.rate - sameMatch.rate > 15f && anyMatch.rate <= target + 2.5f) {
            anyMatch
        } else {
            sameMatch ?: anyMatch
        }
    }

    fun selectBestCandidate(display: Display, preference: ScreenRefreshRate): RefreshCandidate? {
        val cur = display.mode
        val all = collectCandidates(display)
        if (all.isEmpty()) return RefreshCandidate(cur, cur.refreshRate)

        val specs = all.map { RefreshModeSpec(it.mode.modeId, it.mode.physicalWidth, it.mode.physicalHeight, it.rate) }
        val chosen = selectBestSpec(specs, cur.physicalWidth, cur.physicalHeight, preference) ?: return RefreshCandidate(cur, cur.refreshRate)
        return all.firstOrNull { it.mode.modeId == chosen.modeId && abs(it.rate - chosen.rate) < 0.05f }
            ?: RefreshCandidate(cur, cur.refreshRate)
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
        val preferMax = preference == ScreenRefreshRate.AUTO_MAX
        if (Build.VERSION.SDK_INT >= 35) {
            runCatching { Api35WindowFrameRate.applyWindow(window, picked.rate, preferMax) }
        }
        boostViewTree(window.decorView, preference, resolvedHz = picked.rate)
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
            runCatching { Api35WindowFrameRate.boostView(view, picked.rate, preference == ScreenRefreshRate.AUTO_MAX) }
        }
    }

    /**
     * Recursively (iteratively) applies API 35+ requestedFrameRate across [root] and its child views
     * (e.g. NoteCanvasView + NoteCanvasDocLayer + InProgressStrokesView, or Dialog/Popup decor trees)
     * so no nested Surface/View pulls an LTPO panel back down to 60Hz.
     */
    fun boostViewTree(
        root: View,
        preference: ScreenRefreshRate = ScreenRefreshRate.AUTO_MAX,
        resolvedHz: Float? = null,
    ) {
        if (Build.VERSION.SDK_INT < 35) return
        val rate = resolvedHz ?: run {
            val disp = displayOf(root) ?: return
            selectBestCandidate(disp, preference)?.rate ?: return
        }
        val preferMax = preference == ScreenRefreshRate.AUTO_MAX
        val stack = ArrayDeque<View>(16)
        stack.addLast(root)
        var visited = 0
        while (stack.isNotEmpty() && visited < 64) {
            val v = stack.removeLast()
            visited++
            runCatching { Api35WindowFrameRate.boostView(v, rate, preferMax) }
            if (v is android.view.ViewGroup) {
                for (i in 0 until v.childCount) {
                    val child = v.getChildAt(i)
                    if (child != null) stack.addLast(child)
                }
            }
        }
    }

    /**
     * Safely upgrades any Compose Popup window's LayoutParams and View tree to the preferred high
     * refresh rate, retrying once on the message queue if the Popup root is not yet attached.
     */
    fun applyToPopupView(
        view: View,
        preference: ScreenRefreshRate = ScreenRefreshRate.AUTO_MAX,
    ) {
        fun applyNow() {
            runCatching {
                val root = view.rootView ?: return@runCatching
                val lp = root.layoutParams as? WindowManager.LayoutParams
                if (lp != null) {
                    val disp = displayOf(root) ?: displayOf(view)
                    val changed = applyToLayoutParams(disp, lp, preference)
                    if (changed && root.isAttachedToWindow) {
                        val wm = view.context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                        wm?.updateViewLayout(root, lp)
                    }
                }
                boostViewTree(root, preference)
            }
        }
        applyNow()
        if (!view.isAttachedToWindow) {
            view.post { applyNow() }
        }
    }
}

