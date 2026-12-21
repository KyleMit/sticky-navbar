package io.github.kylemit.navbar

import android.accessibilityservice.AccessibilityService

internal enum class NavigationAction(val systemId: Int, val label: Int, val icon: Int) {
    RECENTS(AccessibilityService.GLOBAL_ACTION_RECENTS, R.string.recents, R.drawable.ic_recents),
    HOME(AccessibilityService.GLOBAL_ACTION_HOME, R.string.home, R.drawable.ic_home),
    BACK(AccessibilityService.GLOBAL_ACTION_BACK, R.string.back, R.drawable.ic_back),
}

internal class NavigationActions(private val service: AccessibilityService) {
    fun isAvailable(action: NavigationAction): Boolean =
        service.systemActions.any { it.id == action.systemId }

    fun perform(action: NavigationAction): Boolean = service.performGlobalAction(action.systemId)
}
