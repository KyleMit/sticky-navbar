package io.github.kylemit.navbar

import android.content.Context
import android.graphics.Insets
import android.graphics.PixelFormat
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager

internal class OverlayController(
    private val context: Context,
    private val onClick: (NavigationAction, Long) -> Unit,
    private val onUnexpectedDetach: (Long) -> Unit,
) {
    private val windows = context.getSystemService(WindowManager::class.java)
    private var current: Overlay? = null
    private var touchProtectionActive = false
    private val recheckInsets = Runnable {
        val overlay = current ?: return@Runnable
        if (!overlay.armed) updateFromInsets(overlay, overlay.strip.rootWindowInsets)
    }

    private class Overlay(
        val strip: NavbarStrip,
        val params: WindowManager.LayoutParams,
        val generation: Long,
        var armed: Boolean = false,
        var keyboardVisible: Boolean = false,
    )

    fun show(generation: Long): Boolean {
        if (current?.generation == generation) return true
        hide()

        val strip = NavbarConfig.inflateStrip(context)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            context.resources.getDimensionPixelSize(R.dimen.strip_height),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            BASE_FLAGS or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            fitInsetsTypes = 0
            title = NavbarConfig.windowTitle
        }

        val overlay = Overlay(strip, params, generation)
        current = overlay
        strip.alpha = 0f
        strip.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        strip.setOnApplyWindowInsetsListener { _, insets ->
            if (current === overlay) updateFromInsets(overlay, insets)
            insets
        }
        strip.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) = view.requestApplyInsets()

            override fun onViewDetachedFromWindow(view: View) {
                if (current !== overlay) return
                current = null
                overlay.strip.removeCallbacks(recheckInsets)
                overlay.strip.disarm()
                onUnexpectedDetach(generation)
            }
        })

        return try {
            windows.addView(strip, params)
            // Display-wide insets can still describe the outgoing window at attachment.
            if (!overlay.armed && !touchProtectionActive) scheduleInsetsRecheck(overlay)
            trace("ATTACH")
            true
        } catch (_: WindowManager.BadTokenException) {
            attachFailed()
        } catch (_: WindowManager.InvalidDisplayException) {
            attachFailed()
        }
    }

    fun refreshInsets(generation: Long) {
        val overlay = current ?: return
        if (overlay.generation == generation) updateFromInsets(overlay, overlay.strip.rootWindowInsets)
    }

    fun setKeyboardVisible(visible: Boolean) {
        val overlay = current ?: return
        overlay.keyboardVisible = visible
        trace(if (visible) "IME_SHOW" else "IME_HIDE")
        updateFromInsets(overlay, overlay.strip.rootWindowInsets)
        if (!visible && !overlay.armed && current === overlay) scheduleInsetsRecheck(overlay)
    }

    fun setTouchProtectionActive(active: Boolean) {
        if (touchProtectionActive == active) return
        touchProtectionActive = active
        val overlay = current ?: return
        if (active) overlay.strip.removeCallbacks(recheckInsets)
        updateFromInsets(overlay, overlay.strip.rootWindowInsets)
        if (!active && !overlay.armed && current === overlay) scheduleInsetsRecheck(overlay)
    }

    fun acceptsInput(generation: Long): Boolean {
        val overlay = current ?: return false
        val insets = overlay.strip.rootWindowInsets ?: return false
        return !touchProtectionActive && overlay.generation == generation && overlay.armed &&
            overlay.strip.isAttachedToWindow && !blocksStrip(insets)
    }

    fun hide() {
        val overlay = current ?: return
        current = null
        overlay.armed = false
        overlay.strip.removeCallbacks(recheckInsets)
        overlay.strip.disarm()
        overlay.strip.visibility = View.INVISIBLE
        try {
            windows.removeViewImmediate(overlay.strip)
        } catch (_: IllegalArgumentException) {
            // WindowManager already detached this view.
        }
        trace("REMOVE")
    }

    private fun updateFromInsets(overlay: Overlay, insets: WindowInsets?) {
        updateInput(
            overlay,
            show = !touchProtectionActive && !overlay.keyboardVisible && insets != null && !blocksStrip(insets),
        )
    }

    private fun scheduleInsetsRecheck(overlay: Overlay) {
        overlay.strip.removeCallbacks(recheckInsets)
        overlay.strip.postDelayed(recheckInsets, INSETS_RECHECK_MS)
        // The notification shade can keep the display insets visible through a longer animation.
        overlay.strip.postDelayed(recheckInsets, INSETS_SETTLE_RECHECK_MS)
    }

    private fun updateInput(overlay: Overlay, show: Boolean) {
        if (overlay.armed == show) return
        overlay.armed = show
        overlay.params.flags = BASE_FLAGS or if (show) 0 else WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        try {
            windows.updateViewLayout(overlay.strip, overlay.params)
        } catch (_: IllegalArgumentException) {
            hide()
            onUnexpectedDetach(overlay.generation)
            return
        }
        if (show) {
            overlay.strip.removeCallbacks(recheckInsets)
            overlay.strip.arm { onClick(it, overlay.generation) }
            overlay.strip.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
            overlay.strip.alpha = 1f
            trace("ARM")
        } else {
            overlay.strip.disarm()
            overlay.strip.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            overlay.strip.alpha = 0f
            if (!overlay.keyboardVisible && !touchProtectionActive) scheduleInsetsRecheck(overlay)
            trace(if (touchProtectionActive) "SUSPEND_TOUCH_PROTECTION" else "SUSPEND_INSETS")
        }
    }

    private fun blocksStrip(insets: WindowInsets): Boolean {
        val navigationInsets = WindowInsets.Type.navigationBars() or WindowInsets.Type.captionBar()
        return insets.getInsets(navigationInsets) != Insets.NONE ||
            insets.isVisible(WindowInsets.Type.ime()) ||
            windows.currentWindowMetrics.windowInsets.getInsets(navigationInsets) != Insets.NONE
    }

    private fun attachFailed(): Boolean {
        hide()
        trace("ATTACH_FAILED")
        return false
    }

    companion object {
        private const val INSETS_RECHECK_MS = 240L
        private const val INSETS_SETTLE_RECHECK_MS = 700L
        private const val BASE_FLAGS =
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM

        internal fun trace(category: String) {
            if (BuildConfig.DEBUG) Log.d("Navbar", "$category uptime_ms=${SystemClock.uptimeMillis()}")
        }
    }
}
