package io.github.kylemit.navbar

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater

internal object NavbarConfig {
    const val targetPackage = BuildConfig.TARGET_PACKAGE
    const val windowTitle = "Navbar strip"

    val iconCenters = listOf(0.193f, 0.5f, 0.807f)

    fun buttonsOn(context: Context): Boolean = preferences(context).getBoolean("buttons_on", true)

    fun setButtonsOn(context: Context, on: Boolean) {
        preferences(context).edit().putBoolean("buttons_on", on).apply()
    }

    // WindowManager supplies its own layout parameters.
    @SuppressLint("InflateParams")
    fun inflateStrip(context: Context): NavbarStrip =
        LayoutInflater.from(context).inflate(R.layout.navbar_strip, null) as NavbarStrip

    private fun preferences(context: Context) =
        context.getSharedPreferences("setup", Context.MODE_PRIVATE)
}
