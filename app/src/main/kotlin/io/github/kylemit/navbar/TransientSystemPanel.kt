package io.github.kylemit.navbar

internal object TransientSystemPanel {
    private const val GAME_TOOLS_PACKAGE = "com.samsung.android.game.gametools"

    fun matches(
        packageName: CharSequence?,
        className: CharSequence?,
        fullscreen: Boolean,
        paneChange: Boolean,
        samsung: Boolean,
    ): Boolean {
        if (fullscreen) return false
        return when (packageName?.toString()) {
            "com.android.systemui" -> when (className?.toString()) {
                "com.android.systemui.volume.dialog.VolumeDialog" -> true
                "com.android.systemui.volume.view.standard.VolumePanelWindow",
                "com.android.systemui.volume.view.expand.VolumePanelExpandWindow" -> samsung
                else -> false
            }
            // One UI 8 identifies the non-focusable Game Booster window with its root view class.
            GAME_TOOLS_PACKAGE ->
                samsung && !paneChange && className.contentEquals("android.view.ViewGroup")
            else -> false
        }
    }

    // This window keeps game focus but catches touches across the entire display.
    fun matchesTouchProtection(
        packageName: CharSequence?,
        className: CharSequence?,
        fullscreen: Boolean,
        paneChange: Boolean,
    ): Boolean = !fullscreen && !paneChange &&
        packageName.contentEquals(GAME_TOOLS_PACKAGE) &&
        className.contentEquals("android.widget.FrameLayout")
}
