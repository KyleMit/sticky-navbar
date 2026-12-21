package io.github.kylemit.navbar

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import io.github.kylemit.navbar.VisibilityPolicy.Observation
import io.github.kylemit.navbar.VisibilityPolicy.Window

class NavbarService : AccessibilityService() {
    private val overlay by lazy { OverlayController(this, ::onClick, ::onUnexpectedDetach) }
    private val navigation by lazy { NavigationActions(this) }
    private val inputMethods by lazy { getSystemService(InputMethodManager::class.java) }
    private val power by lazy { getSystemService(PowerManager::class.java) }
    private val keyguard by lazy { getSystemService(KeyguardManager::class.java) }
    private val samsungDevice = Build.MANUFACTURER.equals("samsung", ignoreCase = true)
    private val touchProtection by lazy {
        if (samsungDevice) SamsungTouchProtection(this, overlay::setTouchProtectionActive) else null
    }
    private var state = VisibilityPolicy.State()
    private var connected = false

    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) invalidate()
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        invalidate()
        if (!connected) {
            registerReceiver(screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF), RECEIVER_NOT_EXPORTED)
            touchProtection?.start()
            connected = true
            setConnected(true)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!connected || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            event.eventTime < state.observedAt || !NavbarConfig.hasConsent(this)
        ) return

        val changes = event.contentChangeTypes
        val onPrimaryDisplay = event.displayId == Display.DEFAULT_DISPLAY
        if (onPrimaryDisplay && state.targetInFront && isSamsungTouchProtectionWindow(event)) {
            overlay.setTouchProtectionActive(true)
            return
        }
        // These non-focusable panels can close without a new event from the game.
        if (onPrimaryDisplay && state.targetInFront && isTransientSystemPanel(event)) {
            overlay.refreshInsets(state.generation)
            return
        }
        // One UI reports its navigation frame as the bars transition around the game.
        if (onPrimaryDisplay && state.targetInFront && isSamsungNavigationFrame(event)) return
        if (onPrimaryDisplay && state.targetInFront && isInputMethodWindow(event)) {
            overlay.setKeyboardVisible(changes != AccessibilityEvent.CONTENT_CHANGE_TYPE_PANE_DISAPPEARED)
            return
        }
        // A disappearing pane can arrive after focus has already moved to the target.
        if (onPrimaryDisplay && changes == AccessibilityEvent.CONTENT_CHANGE_TYPE_PANE_DISAPPEARED) return

        val window = when {
            !onPrimaryDisplay || event.packageName.isNullOrBlank() -> Window.UNKNOWN
            event.packageName.contentEquals(NavbarConfig.targetPackage) -> Window.TARGET
            event.packageName.contentEquals(packageName) && event.className.contentEquals(NavbarStrip::class.java.name) ->
                Window.OVERLAY
            else -> Window.OTHER
        }
        val next = VisibilityPolicy.reduce(
            state,
            Observation.WindowChanged(
                window = window,
                at = event.eventTime,
                eligible = window == Window.TARGET && event.isFullScreen && deviceAllowsOverlay(),
                paneChange = changes != 0,
            ),
        )
        if (state.generation == next.generation) {
            state = next
            if (window == Window.TARGET && changes == 0 && next.targetInFront) {
                overlay.refreshInsets(next.generation)
            }
            return
        }

        state = next
        OverlayController.trace(window.name)
        if (!next.targetInFront) {
            overlay.hide()
        } else if (!overlay.show(next.generation)) {
            invalidate()
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        invalidate()
    }

    override fun onInterrupt() = invalidate()

    override fun onUnbind(intent: Intent): Boolean {
        disconnect()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        disconnect()
        super.onDestroy()
    }

    private fun isTransientSystemPanel(event: AccessibilityEvent): Boolean = TransientSystemPanel.matches(
        packageName = event.packageName,
        className = event.className,
        fullscreen = event.isFullScreen,
        paneChange = event.contentChangeTypes != 0,
        samsung = samsungDevice,
    )

    private fun isSamsungTouchProtectionWindow(event: AccessibilityEvent): Boolean =
        TransientSystemPanel.matchesTouchProtection(
            event.packageName, event.className, event.isFullScreen, event.contentChangeTypes != 0,
        ) && touchProtection?.isActive() == true

    private fun isSamsungNavigationFrame(event: AccessibilityEvent): Boolean =
        !event.isFullScreen &&
            event.packageName.contentEquals("com.sec.android.app.launcher") &&
            event.className.contentEquals(FrameLayout::class.java.name) &&
            (event.contentChangeTypes == 0 ||
                event.contentChangeTypes == AccessibilityEvent.CONTENT_CHANGE_TYPE_PANE_APPEARED)

    private fun isInputMethodWindow(event: AccessibilityEvent): Boolean {
        val changes = event.contentChangeTypes
        val isKeyboardEvent = event.className.contentEquals("android.inputmethodservice.SoftInputWindow") ||
            changes == AccessibilityEvent.CONTENT_CHANGE_TYPE_PANE_APPEARED ||
            changes == AccessibilityEvent.CONTENT_CHANGE_TYPE_PANE_DISAPPEARED
        if (!isKeyboardEvent) return false
        val keyboardPackage = inputMethods.currentInputMethodInfo?.packageName ?: return false
        return event.packageName.contentEquals(keyboardPackage)
    }

    private fun deviceAllowsOverlay(): Boolean =
        connected && power.isInteractive && !keyguard.isKeyguardLocked &&
            resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT &&
            NavbarConfig.buttonsOn(this)

    private fun onClick(action: NavigationAction, generation: Long) {
        if (!state.allows(generation) || !deviceAllowsOverlay() ||
            !overlay.acceptsInput(generation) || touchProtection?.isActive() == true ||
            !navigation.isAvailable(action)
        ) return

        if (action != NavigationAction.BACK) invalidate()
        val success = navigation.perform(action)
        OverlayController.trace(if (success) action.name else "ACTION_FAILED")
    }

    private fun onUnexpectedDetach(generation: Long) {
        if (state.allows(generation)) invalidate()
    }

    private fun invalidate() {
        state = VisibilityPolicy.reduce(state, Observation.Invalidate(SystemClock.uptimeMillis()))
        overlay.hide()
    }

    private fun disconnect() {
        if (connected) {
            connected = false
            setConnected(false)
            unregisterReceiver(screenOff)
            touchProtection?.stop()
        }
        invalidate()
    }

    /** The setup screen shares this process, so it can read the live connection directly. */
    internal companion object {
        var isConnected = false
            private set
        var onConnectionChanged: (() -> Unit)? = null

        private fun setConnected(value: Boolean) {
            isConnected = value
            onConnectionChanged?.invoke()
        }
    }
}
