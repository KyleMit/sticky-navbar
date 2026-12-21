package io.github.kylemit.navbar

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.WindowInsets
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val accessibilityManager by lazy { getSystemService(AccessibilityManager::class.java) }
    private val servicesChanged = AccessibilityManager.AccessibilityServicesStateChangeListener { refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val setup = findViewById<View>(R.id.setup)
        setup.setOnApplyWindowInsetsListener { view, insets ->
            val safe = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom)
            insets
        }

        findViewById<TextView>(R.id.disclosure).text =
            getString(R.string.disclosure, getString(R.string.target_name))

        val preview = findViewById<FrameLayout>(R.id.preview)
        val strip = NavbarConfig.inflateStrip(this)
        strip.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        preview.addView(strip, FrameLayout.LayoutParams(-1, -1))

        findViewById<Button>(R.id.settings).setOnClickListener {
            NavbarConfig.recordConsent(this)
            refresh()
            try {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(this, R.string.settings_unavailable, Toast.LENGTH_SHORT).show()
            }
        }
        findViewById<Button>(R.id.cancel).setOnClickListener { finish() }
    }

    override fun onStart() {
        super.onStart()
        accessibilityManager.addAccessibilityServicesStateChangeListener(mainExecutor, servicesChanged)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onStop() {
        accessibilityManager.removeAccessibilityServicesStateChangeListener(servicesChanged)
        super.onStop()
    }

    private fun refresh() {
        val service = ComponentName(this, NavbarService::class.java)
        val enabled = accessibilityManager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { ComponentName(it.resolveInfo.serviceInfo.packageName, it.resolveInfo.serviceInfo.name) == service }
        val consented = NavbarConfig.hasConsent(this)

        findViewById<TextView>(R.id.status).apply {
            setText(if (enabled) R.string.service_on else R.string.service_off)
            setTextColor(getColor(if (enabled) R.color.service_enabled else R.color.service_disabled))
            setCompoundDrawablesRelativeWithIntrinsicBounds(if (enabled) R.drawable.ic_service_enabled else 0, 0, 0, 0)
        }
        findViewById<Button>(R.id.settings)
            .setText(if (consented) R.string.open_settings else R.string.agree_settings)
        findViewById<Button>(R.id.cancel).visibility = if (consented) View.GONE else View.VISIBLE
    }
}
