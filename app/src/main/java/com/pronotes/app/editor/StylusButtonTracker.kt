package com.pronotes.app.editor

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import java.lang.ref.WeakReference

/**
 * Process-local bridge that delivers hardware/Bluetooth stylus side-button [KeyEvent]s
 * (e.g. Samsung Galaxy Tab S7+ BLE S Pen & Android 13/14+ `KEYCODE_STYLUS_BUTTON_*`)
 * from [com.pronotes.app.MainActivity.dispatchKeyEvent] to the active [NoteCanvasView],
 * even when the canvas view does not hold keyboard focus inside Compose.
 */
object StylusKeyBridge {
    private var activeHandler: WeakReference<(KeyEvent) -> Boolean>? = null

    fun register(handler: (KeyEvent) -> Boolean) {
        activeHandler = WeakReference(handler)
    }

    fun unregister(handler: (KeyEvent) -> Boolean) {
        if (activeHandler?.get() === handler) activeHandler = null
    }

    fun dispatch(event: KeyEvent): Boolean = activeHandler?.get()?.invoke(event) == true
}

/**
 * Pure, testable state machine for stylus side-button hold, hover-to-touch handoff,
 * consecutive-stroke latching, and hover click / double-click detection.
 *
 * Specifically addresses Samsung Galaxy Tab S7+ (One UI / Wacom EMR `sec_e-pen` + BLE S Pen)
 * input quirks:
 * 1. Android always fires `ACTION_HOVER_EXIT` right before `ACTION_DOWN`, often with `buttonState == 0`.
 *    Exiting hover while the side button is held must preserve a short handoff window rather than
 *    wiping button state or firing a bogus hover click.
 * 2. Tab S7+ reports the S Pen barrel button via `BUTTON_STYLUS_PRIMARY` (32), `BUTTON_SECONDARY` (2),
 *    legacy Samsung actions `211..214`, `ACTION_BUTTON_PRESS`/`RELEASE`, and BLE `KEYCODE_STYLUS_BUTTON_*`.
 * 3. Tab S7+ EMR coils occasionally drop `buttonState` on the initial `ACTION_DOWN` or for 1–2 frames
 *    mid-stroke; latching across the stroke prevents stray ink marks while erasing.
 */
internal class StylusButtonTracker {

    enum class ReleaseAction {
        NONE,
        SINGLE_CLICK_NOW,
        SINGLE_CLICK_DELAYED,
        DOUBLE_CLICK,
    }

    data class ReleaseOutcome(
        val action: ReleaseAction,
        val delayMs: Long = 0L,
    )

    var buttonDown: Boolean = false
        private set
    var buttonDownAt: Long = 0L
        private set
    var lastHoverButtonHeldAt: Long = 0L
        private set
    var hoverExitButtonHeldAt: Long = 0L
        private set
    var lastStylusUpButtonHeldAt: Long = 0L
        private set
    var strokeSideButtonLatched: Boolean = false
    var stylusKeyButtonHeld: Boolean = false
        private set
    var buttonUsedForTouch: Boolean = false
        private set
    var lastClickAt: Long = 0L

    fun isCurrentlyHeld(): Boolean = buttonDown || stylusKeyButtonHeld

    fun isHeldInEvent(
        actionMasked: Int,
        buttonState: Int,
        actionButton: Int,
        isStylusDevice: Boolean,
    ): Boolean {
        if (stylusKeyButtonHeld) return true
        return isStylusSideButtonEvent(actionMasked, buttonState, actionButton, isStylusDevice)
    }

    fun isHeldInMotionEvent(e: MotionEvent, isStylusDevice: Boolean): Boolean =
        isHeldInEvent(e.actionMasked, e.buttonState, e.actionButton, isStylusDevice)

    /**
     * Records hover-enter / hover-move / button-press / button-release while hovering (or button-press
     * while touching). Must NOT be called for `ACTION_HOVER_EXIT` — call [onHoverExit] instead.
     */
    fun onHoverOrButtonEvent(
        nowMs: Long,
        heldNow: Boolean,
        isExplicitRelease: Boolean,
        isTouchingCanvas: Boolean,
        suppressClick: Boolean,
        lastPenTouchAtMs: Long,
        doubleClickWindowMs: Long,
        hasDoubleClickAction: Boolean,
    ): ReleaseOutcome {
        if (heldNow) {
            lastHoverButtonHeldAt = nowMs
            hoverExitButtonHeldAt = 0L
            if (isTouchingCanvas) {
                buttonUsedForTouch = true
            }
            if (!buttonDown) {
                buttonDown = true
                buttonDownAt = nowMs
                if (!isTouchingCanvas) {
                    buttonUsedForTouch = false
                }
            }
            return ReleaseOutcome(ReleaseAction.NONE)
        }

        // Hovering with button NOT held explicitly cancels any stale handoff / lift-bridge timestamps
        // so normal writing after releasing the button never falsely triggers erase.
        hoverExitButtonHeldAt = 0L
        lastStylusUpButtonHeldAt = 0L

        val released = buttonDown || isExplicitRelease
        if (!released || !buttonDown) {
            if (!buttonDown) lastHoverButtonHeldAt = 0L
            return ReleaseOutcome(ReleaseAction.NONE)
        }

        val wasUsedForTouch = buttonUsedForTouch
        val pressMs = nowMs - buttonDownAt
        buttonDown = false
        lastHoverButtonHeldAt = 0L
        buttonUsedForTouch = false

        if (isTouchingCanvas || wasUsedForTouch || suppressClick) {
            return ReleaseOutcome(ReleaseAction.NONE)
        }
        return evaluateClickRelease(
            nowMs = nowMs,
            pressMs = pressMs,
            lastPenTouchAtMs = lastPenTouchAtMs,
            doubleClickWindowMs = doubleClickWindowMs,
            hasDoubleClickAction = hasDoubleClickAction,
        )
    }

    /**
     * Called on `ACTION_HOVER_EXIT`. Preserves a short handoff timestamp if the side button was held
     * right as the pen exited hover (typically because the tip is about to touch the screen).
     * Never triggers a hover click.
     */
    fun onHoverExit(nowMs: Long, heldInExitEvent: Boolean) {
        val recentlyHeld = buttonDown ||
            heldInExitEvent ||
            stylusKeyButtonHeld ||
            (lastHoverButtonHeldAt > 0L && (nowMs - lastHoverButtonHeldAt) in 0L..HOVER_RECENT_WINDOW_MS)
        if (recentlyHeld) {
            hoverExitButtonHeldAt = nowMs
        }
        if (!heldInExitEvent && !stylusKeyButtonHeld) {
            buttonDown = false
        }
        lastHoverButtonHeldAt = 0L
    }

    /**
     * Evaluates whether the stylus side button should be considered active on `ACTION_DOWN` /
     * `ACTION_POINTER_DOWN` (or immediately before a stroke starts).
     */
    fun isActiveOnStylusDown(
        nowMs: Long,
        heldInDownEvent: Boolean,
        isStylus: Boolean,
    ): Boolean {
        if (!isStylus) return false
        if (heldInDownEvent || stylusKeyButtonHeld) return true
        val fromActiveHover = buttonDown && lastHoverButtonHeldAt > 0L &&
            (nowMs - lastHoverButtonHeldAt) in 0L..HOVER_TO_TOUCH_WINDOW_MS
        val fromHoverExit = hoverExitButtonHeldAt > 0L &&
            (nowMs - hoverExitButtonHeldAt) in 0L..HOVER_TO_TOUCH_WINDOW_MS
        val fromRapidLift = lastStylusUpButtonHeldAt > 0L &&
            (nowMs - lastStylusUpButtonHeldAt) in 0L..RAPID_RETOUCH_WINDOW_MS
        return fromActiveHover || fromHoverExit || fromRapidLift
    }

    /** Consumes hover handoff timestamps once the stylus touches down and optionally latches the stroke. */
    fun commitStylusDown(latchedForSideAction: Boolean) {
        hoverExitButtonHeldAt = 0L
        lastStylusUpButtonHeldAt = 0L
        strokeSideButtonLatched = latchedForSideAction
        if (latchedForSideAction) {
            buttonUsedForTouch = true
        }
    }

    /** Called when switching mid-stroke (e.g. `Mode.INK` -> `Mode.ERASE` or `Mode.LASSO`). */
    fun latchMidStroke() {
        strokeSideButtonLatched = true
        buttonUsedForTouch = true
    }

    /** Called on stylus `ACTION_UP` / `ACTION_POINTER_UP`. */
    fun onStylusUp(nowMs: Long, heldInUpEvent: Boolean) {
        val stillHeld = heldInUpEvent || stylusKeyButtonHeld
        lastStylusUpButtonHeldAt = if (stillHeld) nowMs else 0L
        strokeSideButtonLatched = false
        if (stillHeld) {
            buttonUsedForTouch = true
        } else {
            // Clear stale buttonDown after touch lift so the very next intentional hover click fires cleanly.
            buttonDown = false
            lastHoverButtonHeldAt = 0L
            hoverExitButtonHeldAt = 0L
            buttonUsedForTouch = false
        }
    }

    /**
     * Handles hardware/Bluetooth stylus button [KeyEvent]s (`KEYCODE_STYLUS_BUTTON_PRIMARY`, etc.).
     */
    fun onStylusKeyEvent(
        nowMs: Long,
        action: Int,
        repeatCount: Int,
        isTouchingCanvas: Boolean,
        suppressClick: Boolean,
        lastPenTouchAtMs: Long,
        doubleClickWindowMs: Long,
        hasDoubleClickAction: Boolean,
    ): ReleaseOutcome {
        return when (action) {
            KeyEvent.ACTION_DOWN -> {
                stylusKeyButtonHeld = true
                lastHoverButtonHeldAt = nowMs
                hoverExitButtonHeldAt = 0L
                if (isTouchingCanvas) {
                    buttonUsedForTouch = true
                }
                if (repeatCount == 0 && !buttonDown) {
                    buttonDown = true
                    buttonDownAt = nowMs
                    if (!isTouchingCanvas) {
                        buttonUsedForTouch = false
                    }
                }
                ReleaseOutcome(ReleaseAction.NONE)
            }
            KeyEvent.ACTION_UP -> {
                val wasDown = buttonDown || stylusKeyButtonHeld
                val wasUsedForTouch = buttonUsedForTouch
                val pressMs = nowMs - buttonDownAt
                stylusKeyButtonHeld = false
                buttonDown = false
                lastHoverButtonHeldAt = 0L
                hoverExitButtonHeldAt = 0L
                lastStylusUpButtonHeldAt = 0L
                buttonUsedForTouch = false
                if (!wasDown || isTouchingCanvas || wasUsedForTouch || suppressClick) {
                    ReleaseOutcome(ReleaseAction.NONE)
                } else {
                    evaluateClickRelease(
                        nowMs = nowMs,
                        pressMs = pressMs,
                        lastPenTouchAtMs = lastPenTouchAtMs,
                        doubleClickWindowMs = doubleClickWindowMs,
                        hasDoubleClickAction = hasDoubleClickAction,
                    )
                }
            }
            else -> ReleaseOutcome(ReleaseAction.NONE)
        }
    }

    /**
     * Resets per-stroke latch without destroying an active hover-to-touch handoff window
     * (important when cancelling a palm/finger gesture right as a stylus lands!).
     */
    fun clearStrokeLatch(preserveHandoff: Boolean) {
        strokeSideButtonLatched = false
        if (!preserveHandoff) {
            buttonDown = false
            lastHoverButtonHeldAt = 0L
            hoverExitButtonHeldAt = 0L
            lastStylusUpButtonHeldAt = 0L
            buttonUsedForTouch = false
        }
    }

    private fun evaluateClickRelease(
        nowMs: Long,
        pressMs: Long,
        lastPenTouchAtMs: Long,
        doubleClickWindowMs: Long,
        hasDoubleClickAction: Boolean,
    ): ReleaseOutcome {
        if (pressMs < MIN_CLICK_MS || pressMs > MAX_CLICK_MS) return ReleaseOutcome(ReleaseAction.NONE)
        if (lastPenTouchAtMs > 0L && (nowMs - lastPenTouchAtMs) < POST_TOUCH_GUARD_MS) {
            return ReleaseOutcome(ReleaseAction.NONE)
        }
        val window = doubleClickWindowMs.coerceIn(300L, 1000L)
        if (hasDoubleClickAction && lastClickAt > 0L && (nowMs - lastClickAt) < window) {
            lastClickAt = 0L
            return ReleaseOutcome(ReleaseAction.DOUBLE_CLICK)
        }
        if (!hasDoubleClickAction) {
            lastClickAt = 0L
            return ReleaseOutcome(ReleaseAction.SINGLE_CLICK_NOW)
        }
        lastClickAt = nowMs
        return ReleaseOutcome(ReleaseAction.SINGLE_CLICK_DELAYED, delayMs = window)
    }

    companion object {
        const val KEYCODE_STYLUS_BUTTON_PRIMARY = 308
        const val KEYCODE_STYLUS_BUTTON_SECONDARY = 309
        const val KEYCODE_STYLUS_BUTTON_TERTIARY = 310
        const val KEYCODE_STYLUS_BUTTON_TAIL = 311

        const val HOVER_RECENT_WINDOW_MS = 450L
        const val HOVER_TO_TOUCH_WINDOW_MS = 900L
        const val RAPID_RETOUCH_WINDOW_MS = 450L
        const val MIN_CLICK_MS = 10L
        const val MAX_CLICK_MS = 550L
        const val POST_TOUCH_GUARD_MS = 180L

        const val STYLUS_BUTTON_MASK =
            MotionEvent.BUTTON_STYLUS_PRIMARY or
                MotionEvent.BUTTON_STYLUS_SECONDARY or
                MotionEvent.BUTTON_SECONDARY or
                MotionEvent.BUTTON_TERTIARY

        const val STYLUS_ONLY_BUTTON_MASK =
            MotionEvent.BUTTON_STYLUS_PRIMARY or MotionEvent.BUTTON_STYLUS_SECONDARY

        const val STYLUS_DEVICE_EXTRA_MASK = STYLUS_BUTTON_MASK or MotionEvent.BUTTON_BACK

        fun isStylusKeyCode(keyCode: Int): Boolean =
            keyCode == KEYCODE_STYLUS_BUTTON_PRIMARY ||
                keyCode == KEYCODE_STYLUS_BUTTON_SECONDARY ||
                keyCode == KEYCODE_STYLUS_BUTTON_TERTIARY ||
                keyCode == KEYCODE_STYLUS_BUTTON_TAIL

        fun isStylusDeviceName(name: String?): Boolean {
            val n = name?.lowercase() ?: return false
            return "s pen" in n || "spen" in n || "sec_e-pen" in n || "e-pen" in n ||
                "stylus" in n || "wacom" in n || "ble_pen" in n || "lenovo" in n
        }

        fun isStylusKeyEvent(event: KeyEvent): Boolean {
            if (isStylusKeyCode(event.keyCode)) return true
            val src = event.source
            val fromStylusSource = (src and InputDevice.SOURCE_STYLUS) == InputDevice.SOURCE_STYLUS ||
                (src and InputDevice.SOURCE_BLUETOOTH_STYLUS) == InputDevice.SOURCE_BLUETOOTH_STYLUS
            val fromNamedPen = isStylusDeviceName(event.device?.name)
            if (!fromStylusSource && !fromNamedPen) return false
            // Only intercept stylus button / BLE S Pen Air Action key codes, never standard keyboard typing keys.
            return event.keyCode == KeyEvent.KEYCODE_BUTTON_1 ||
                event.keyCode == KeyEvent.KEYCODE_BUTTON_2 ||
                event.keyCode == KeyEvent.KEYCODE_BUTTON_SELECT ||
                event.keyCode == KeyEvent.KEYCODE_BUTTON_THUMBL ||
                event.keyCode == KeyEvent.KEYCODE_BUTTON_THUMBR ||
                event.keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ||
                event.keyCode == KeyEvent.KEYCODE_ENTER ||
                event.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                event.keyCode == KeyEvent.KEYCODE_UNKNOWN
        }

        fun isStylusSideButtonEvent(
            actionMasked: Int,
            buttonState: Int,
            actionButton: Int,
            isStylusDevice: Boolean,
        ): Boolean {
            // Samsung legacy/One UI S Pen touch & hover pressed actions (211=PEN_DOWN, 213=PEN_MOVE,
            // 215=HOVER_DOWN, 217=HOVER_MOVE). Exclude 212/214/216/218 which signal button release/exit.
            if (actionMasked == 211 || actionMasked == 213 || actionMasked == 215 || actionMasked == 217) return true
            val mask = if (isStylusDevice) STYLUS_DEVICE_EXTRA_MASK else STYLUS_BUTTON_MASK
            if (actionMasked == MotionEvent.ACTION_BUTTON_RELEASE) {
                val remaining = buttonState and actionButton.inv()
                return (remaining and mask) != 0
            }
            if ((buttonState and mask) != 0) return true
            // Only trust actionButton on ACTION_BUTTON_PRESS; Android leaves stale actionButton on later events.
            if (actionMasked == MotionEvent.ACTION_BUTTON_PRESS && (actionButton and mask) != 0) {
                return true
            }
            return false
        }
    }
}
