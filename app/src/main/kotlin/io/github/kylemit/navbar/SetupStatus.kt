package io.github.kylemit.navbar

internal enum class SetupStep { ACCESSIBILITY, BATTERY }

internal enum class SetupScreen { SETUP, STARTING, READY, PAUSED, DISCONNECTED }

internal data class SetupStatus(
    val accessibilityAllowed: Boolean,
    val batteryUnrestricted: Boolean,
    val serviceConnected: Boolean,
    // Android usually reconnects the service by itself, so allow it a moment before reporting a problem.
    val waitingForService: Boolean,
    val buttonsOn: Boolean,
) {
    val nextStep: SetupStep? = when {
        !accessibilityAllowed -> SetupStep.ACCESSIBILITY
        !batteryUnrestricted -> SetupStep.BATTERY
        else -> null
    }

    val stepsDone: Int = listOf(accessibilityAllowed, batteryUnrestricted).count { it }

    val screen: SetupScreen = when {
        !accessibilityAllowed -> SetupScreen.SETUP
        buttonsOn && !serviceConnected && !waitingForService -> SetupScreen.DISCONNECTED
        !batteryUnrestricted -> SetupScreen.SETUP
        !buttonsOn -> SetupScreen.PAUSED
        !serviceConnected -> SetupScreen.STARTING
        else -> SetupScreen.READY
    }

    fun isDone(step: SetupStep): Boolean = when (step) {
        SetupStep.ACCESSIBILITY -> accessibilityAllowed
        SetupStep.BATTERY -> batteryUnrestricted
    }
}
