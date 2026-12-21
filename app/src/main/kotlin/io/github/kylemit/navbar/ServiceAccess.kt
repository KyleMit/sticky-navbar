package io.github.kylemit.navbar

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings

/** Android's colon-separated list of allowed accessibility services. */
internal object ServiceList {
    fun contains(list: String?, names: Set<String>): Boolean = entries(list).any { it in names }

    fun without(list: String?, names: Set<String>): String =
        entries(list).filterNot { it in names }.joinToString(":")

    fun with(list: String?, names: Set<String>): String =
        (entries(list).filterNot { it in names } + names.first()).joinToString(":")

    private fun entries(list: String?) = list.orEmpty().split(':').filter { it.isNotBlank() }
}

internal class ServiceAccess(context: Context) {
    private val context = context.applicationContext
    private val resolver = this.context.contentResolver
    private val names = ComponentName(context, NavbarService::class.java)
        .let { linkedSetOf(it.flattenToString(), it.flattenToShortString()) }

    fun isAllowed(): Boolean = Settings.Secure.getInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 0) == 1 &&
        ServiceList.contains(read(), names)

    /** Never in the Google Play build. Only granted from a computer: adb shell pm grant <package> android.permission.WRITE_SECURE_SETTINGS */
    fun canRestart(): Boolean = !BuildConfig.PLAY_STORE &&
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    /** Turns the service off and on again, leaving every other accessibility service alone. */
    fun restart(onFinished: () -> Unit) {
        write(ServiceList.without(read(), names))
        Handler(Looper.getMainLooper()).postDelayed({
            write(ServiceList.with(read(), names))
            Settings.Secure.putInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
            onFinished()
        }, RESTART_GAP_MS)
    }

    private fun read(): String? = Settings.Secure.getString(resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)

    private fun write(value: String) {
        Settings.Secure.putString(resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, value)
    }

    private companion object {
        const val RESTART_GAP_MS = 600L
    }
}
