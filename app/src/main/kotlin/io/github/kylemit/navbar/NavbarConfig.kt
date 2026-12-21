package io.github.kylemit.navbar

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater

internal object NavbarConfig {
    const val targetPackage = BuildConfig.TARGET_PACKAGE
    const val disclosureVersion = 1
    const val windowTitle = "Navbar strip"

    val iconCenters = listOf(0.193f, 0.5f, 0.807f)

    fun hasConsent(context: Context): Boolean =
        preferences(context).getInt("disclosure_version", 0) == disclosureVersion

    fun recordConsent(context: Context) {
        preferences(context).edit().putInt("disclosure_version", disclosureVersion).apply()
    }

    // WindowManager and the setup preview each supply their own layout parameters.
    @SuppressLint("InflateParams")
    fun inflateStrip(context: Context): NavbarStrip =
        LayoutInflater.from(context).inflate(R.layout.navbar_strip, null) as NavbarStrip

    private fun preferences(context: Context) =
        context.getSharedPreferences("setup", Context.MODE_PRIVATE)
}
