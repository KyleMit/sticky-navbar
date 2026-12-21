package io.github.kylemit.navbar

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.provider.Settings

internal class SamsungTouchProtection(context: Context, private val onChanged: (Boolean) -> Unit) {
    private val resolver = context.contentResolver
    private val handler = Handler(context.mainLooper)
    private var observing = false
    private val checkAfterDismissal = Runnable { readState()?.let(onChanged) }
    private val observer = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) {
            if (!observing) return
            handler.removeCallbacks(checkAfterDismissal)
            when (readState()) {
                true -> onChanged(true)
                // Samsung clears the setting before the covering window finishes closing.
                false -> handler.postDelayed(checkAfterDismissal, DISMISS_SETTLE_MS)
                null -> Unit
            }
        }
    }

    fun start() {
        try {
            resolver.registerContentObserver(Settings.Secure.getUriFor(SETTING), false, observer)
            observing = true
        } catch (_: SecurityException) {
            // The setting may be unavailable on other One UI versions.
        }
        onChanged(isActive())
    }

    fun stop() {
        handler.removeCallbacks(checkAfterDismissal)
        if (observing) {
            observing = false
            resolver.unregisterContentObserver(observer)
        }
    }

    fun isActive(): Boolean = readState() == true

    private fun readState(): Boolean? = try {
        when (Settings.Secure.getString(resolver, SETTING)) {
            "1" -> true
            "0" -> false
            else -> null
        }
    } catch (_: SecurityException) {
        null
    }

    private companion object {
        const val SETTING = "game_touchscreen_lock"
        const val DISMISS_SETTLE_MS = 240L
    }
}
