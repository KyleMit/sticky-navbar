package io.github.kylemit.navbar

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val accessibilityManager by lazy { getSystemService(AccessibilityManager::class.java) }
    private val power by lazy { getSystemService(PowerManager::class.java) }
    private val access by lazy { ServiceAccess(this) }
    private val servicesChanged = AccessibilityManager.AccessibilityServicesStateChangeListener { refresh() }
    private val stopWaiting = Runnable {
        waiting = false
        refresh()
    }

    private val samsung = Build.MANUFACTURER.equals("samsung", ignoreCase = true)
    private var waiting = false
    private var restarting = false
    private var status: SetupStatus? = null
    private var openStep: SetupStep? = null

    private val root by lazy { findViewById<View>(R.id.setup) }
    private val art by lazy { findViewById<PhoneArtView>(R.id.art) }
    private val buttonsSwitch by lazy { findViewById<Switch>(R.id.buttons_switch) }
    private val items by lazy {
        mapOf(
            SetupStep.ACCESSIBILITY to findViewById<View>(R.id.item_accessibility),
            SetupStep.BATTERY to findViewById(R.id.item_battery),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        root.setOnApplyWindowInsetsListener { view, insets ->
            val safe = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            view.setPadding(safe.left, 0, safe.right, safe.bottom)
            art.topInset = safe.top
            insets
        }

        val largeText = resources.configuration.fontScale >= LARGE_TEXT
        items.forEach { (step, item) ->
            if (largeText) stackLabels(item)
            item.findViewById<View>(R.id.item_header).setOnClickListener {
                openStep = if (openStep == step) null else step
                status?.let(::showSteps)
            }
        }
        findViewById<View>(R.id.switch_row).setOnClickListener { setButtonsOn(!buttonsSwitch.isChecked) }
        findViewById<View>(R.id.restart).setOnClickListener { restartService() }
        findViewById<View>(R.id.privacy_policy).setOnClickListener {
            open(Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.privacy_policy_url))), R.string.page_unavailable)
        }
    }

    override fun onStart() {
        super.onStart()
        accessibilityManager.addAccessibilityServicesStateChangeListener(mainExecutor, servicesChanged)
        NavbarService.onConnectionChanged = ::refresh
    }

    override fun onResume() {
        super.onResume()
        waitForService()
        refresh()
    }

    override fun onStop() {
        NavbarService.onConnectionChanged = null
        accessibilityManager.removeAccessibilityServicesStateChangeListener(servicesChanged)
        root.removeCallbacks(stopWaiting)
        super.onStop()
    }

    // Side by side, large text leaves too little room and "Accessibility" breaks mid-word.
    private fun stackLabels(item: View) {
        item.findViewById<LinearLayout>(R.id.item_labels).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.START
        }
        item.findViewById<View>(R.id.item_text).layoutParams =
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        item.findViewById<View>(R.id.item_state).layoutParams =
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = (6 * resources.displayMetrics.density).toInt() }
    }

    private fun waitForService() {
        waiting = true
        root.removeCallbacks(stopWaiting)
        root.postDelayed(stopWaiting, SERVICE_WAIT_MS)
    }

    private fun setButtonsOn(on: Boolean) {
        NavbarConfig.setButtonsOn(this, on)
        if (on && !NavbarService.isConnected && access.canRestart()) restartService() else refresh()
    }

    private fun restartService() {
        if (!access.canRestart()) {
            open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            return
        }
        if (restarting) return
        restarting = true
        access.restart {
            restarting = false
            waitForService()
            refresh()
        }
        waitForService()
        refresh()
    }

    private fun refresh() {
        val next = SetupStatus(
            accessibilityAllowed = restarting || (access.isAllowed() && NavbarConfig.hasConsent(this)),
            batteryUnrestricted = power.isIgnoringBatteryOptimizations(packageName),
            serviceConnected = !restarting && NavbarService.isConnected,
            waitingForService = waiting,
            buttonsOn = NavbarConfig.buttonsOn(this),
        )
        if (status == null || status?.nextStep != next.nextStep) openStep = next.nextStep
        status = next
        showHeader(next)
        showSteps(next)

        val finished = next.screen == SetupScreen.READY || next.screen == SetupScreen.PAUSED
        findViewById<View>(R.id.switch_row).visibility = if (finished) View.VISIBLE else View.GONE
        findViewById<View>(R.id.switch_row).stateDescription =
            getString(if (next.buttonsOn) R.string.on else R.string.off)
        buttonsSwitch.isChecked = next.buttonsOn

        val disconnected = next.screen == SetupScreen.DISCONNECTED
        findViewById<View>(R.id.disconnected).visibility = if (disconnected) View.VISIBLE else View.GONE
        if (disconnected) {
            val oneTap = access.canRestart()
            findViewById<Button>(R.id.restart).setText(if (oneTap) R.string.restart else R.string.open_settings)
            fillSteps(
                findViewById(R.id.restart_steps),
                if (oneTap) emptyList() else settingsSteps(R.string.step_off_on),
                getColor(R.color.coral_tint),
            )
        }
    }

    private fun showHeader(status: SetupStatus) {
        val almostThere = status.nextStep == SetupStep.BATTERY
        val look = when (status.screen) {
            SetupScreen.SETUP -> if (almostThere) Look.LILAC else Look.YELLOW
            SetupScreen.STARTING, SetupScreen.READY -> Look.BLUE
            SetupScreen.PAUSED -> Look.GREY
            SetupScreen.DISCONNECTED -> Look.CORAL
        }
        val page = getColor(look.page)
        val tint = getColor(look.tint)
        window.decorView.setBackgroundColor(page)
        art.tint = tint
        art.strip = when {
            status.screen == SetupScreen.DISCONNECTED || status.screen == SetupScreen.STARTING -> PhoneArtView.Strip.FADED
            status.accessibilityAllowed && status.buttonsOn -> PhoneArtView.Strip.SHOWN
            else -> PhoneArtView.Strip.MISSING
        }
        val mark = when (status.screen) {
            SetupScreen.SETUP -> BadgeView.Mark.STEP
            SetupScreen.STARTING -> BadgeView.Mark.WAIT
            SetupScreen.READY -> BadgeView.Mark.CHECK
            SetupScreen.PAUSED -> BadgeView.Mark.POWER
            SetupScreen.DISCONNECTED -> BadgeView.Mark.ALERT
        }
        findViewById<BadgeView>(R.id.badge).show(mark, page, getColor(look.badge), tint, status.stepsDone)

        val (title, message) = when (status.screen) {
            SetupScreen.SETUP -> when {
                almostThere -> R.string.almost_title to R.string.almost_message
                status.batteryUnrestricted -> R.string.setup_title to R.string.setup_message_one
                else -> R.string.setup_title to R.string.setup_message
            }
            SetupScreen.STARTING -> R.string.starting_title to R.string.starting_message
            SetupScreen.READY -> R.string.ready_title to R.string.ready_message
            SetupScreen.PAUSED -> R.string.paused_title to R.string.paused_message
            SetupScreen.DISCONNECTED -> R.string.disconnected_title to R.string.disconnected_message
        }
        setTextIfChanged(findViewById(R.id.title), getString(title))
        setTextIfChanged(findViewById(R.id.message), getString(message, getString(R.string.target_name)))
    }

    private fun showSteps(status: SetupStatus) {
        val tint = getColor(if (status.nextStep == SetupStep.BATTERY) R.color.lilac_tint else R.color.yellow_tint)
        items.forEach { (step, item) ->
            val done = status.isDone(step)
            val open = openStep == step
            val accessibility = step == SetupStep.ACCESSIBILITY

            item.findViewById<ImageView>(R.id.item_icon)
                .setImageResource(if (accessibility) R.drawable.ic_accessibility else R.drawable.ic_battery)
            item.findViewById<TextView>(R.id.item_name)
                .setText(if (accessibility) R.string.accessibility else R.string.battery)
            item.findViewById<TextView>(R.id.item_reason)
                .setText(if (accessibility) R.string.accessibility_reason else R.string.battery_reason)
            item.findViewById<TextView>(R.id.item_state).apply {
                setText(if (done) R.string.done else R.string.to_do)
                setTextColor(getColor(if (done) R.color.done_text else R.color.todo_text))
                backgroundTintList = ColorStateList.valueOf(getColor(if (done) R.color.done_fill else R.color.todo_fill))
                setCompoundDrawablesRelativeWithIntrinsicBounds(if (done) R.drawable.ic_done else 0, 0, 0, 0)
            }
            item.findViewById<View>(R.id.item_chevron).rotation = if (open) 180f else 0f
            item.findViewById<View>(R.id.item_header).stateDescription =
                getString(if (open) R.string.expanded else R.string.collapsed)
            item.findViewById<View>(R.id.item_body).visibility = if (open) View.VISIBLE else View.GONE

            fillSteps(
                item.findViewById(R.id.item_steps),
                when {
                    done -> emptyList()
                    accessibility -> settingsSteps(R.string.step_on)
                    BuildConfig.PLAY_STORE -> listOf(
                        getText(R.string.step_open),
                        getText(if (samsung) R.string.step_battery_samsung else R.string.step_battery),
                        getText(R.string.step_unrestricted),
                    )
                    else -> listOf(getText(R.string.step_keep_running), getText(R.string.step_allow))
                },
                tint,
            )
            item.findViewById<TextView>(R.id.item_done_text).apply {
                visibility = if (done) View.VISIBLE else View.GONE
                setText(if (accessibility) R.string.accessibility_done else R.string.battery_done)
            }
            item.findViewById<Button>(R.id.item_action).apply {
                visibility = if (done) View.GONE else View.VISIBLE
                setText(if (accessibility || BuildConfig.PLAY_STORE) R.string.open_settings else R.string.keep_running)
                setOnClickListener { if (accessibility) openAccessibility() else requestBattery() }
            }
            item.findViewById<Button>(R.id.item_link).apply {
                visibility = if (done) View.VISIBLE else View.GONE
                setText(if (accessibility) R.string.accessibility_settings else R.string.battery_settings)
                setOnClickListener {
                    if (accessibility) openAccessibility()
                    else open(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }
            }
        }
    }

    private fun settingsSteps(last: Int): List<CharSequence> {
        val find = getText(if (samsung) R.string.step_find_samsung else R.string.step_find)
        return listOf(getText(R.string.step_open), TextUtils.expandTemplate(find, getString(R.string.app_name)), getText(last))
    }

    private fun fillSteps(list: LinearLayout, steps: List<CharSequence>, tint: Int) {
        list.removeAllViews()
        list.visibility = if (steps.isEmpty()) View.GONE else View.VISIBLE
        steps.forEachIndexed { index, text ->
            val row = layoutInflater.inflate(R.layout.setup_step, list, false) as ViewGroup
            row.findViewById<TextView>(R.id.step_number).apply {
                this.text = "${index + 1}"
                backgroundTintList = ColorStateList.valueOf(tint)
            }
            row.findViewById<TextView>(R.id.step_text).text = text
            list.addView(row)
        }
    }

    // Setting the same text again would make a screen reader repeat it.
    private fun setTextIfChanged(view: TextView, text: String) {
        if (view.text.toString() != text) view.text = text
    }

    private fun openAccessibility() {
        if (NavbarConfig.hasConsent(this)) open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        else startActivityForResult(Intent(this, DisclosureActivity::class.java), DISCLOSURE)
    }

    @Deprecated("The platform Activity has no newer equivalent without AndroidX.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == DISCLOSURE && resultCode == RESULT_OK && !access.isAllowed()) openAccessibility()
    }

    // Google Play restricts the one-tap prompt, so its build opens the app's own settings page instead.
    @SuppressLint("BatteryLife")
    private fun requestBattery() {
        val action = if (BuildConfig.PLAY_STORE) Settings.ACTION_APPLICATION_DETAILS_SETTINGS
        else Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
        open(Intent(action, Uri.fromParts("package", packageName, null)))
    }

    private fun open(intent: Intent, failure: Int = R.string.settings_unavailable) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, failure, Toast.LENGTH_SHORT).show()
        }
    }

    private enum class Look(val page: Int, val tint: Int, val badge: Int) {
        YELLOW(R.color.yellow_page, R.color.yellow_tint, R.color.yellow_badge),
        LILAC(R.color.lilac_page, R.color.lilac_tint, R.color.lilac_badge),
        BLUE(R.color.blue_page, R.color.blue_tint, R.color.green_badge),
        GREY(R.color.grey_page, R.color.grey_tint, R.color.grey_badge),
        CORAL(R.color.coral_page, R.color.coral_tint, R.color.coral_badge),
    }

    private companion object {
        const val SERVICE_WAIT_MS = 6_000L
        const val LARGE_TEXT = 1.5f
        const val DISCLOSURE = 1
    }
}
