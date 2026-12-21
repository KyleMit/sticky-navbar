package io.github.kylemit.navbar

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransientSystemPanelTest {
    @Test fun matchesKnownVolumeControls() {
        assertTrue(TransientSystemPanel.matches(
            "com.android.systemui", "com.android.systemui.volume.dialog.VolumeDialog",
            fullscreen = false, paneChange = false, samsung = false,
        ))
        assertTrue(TransientSystemPanel.matches(
            "com.android.systemui", "com.android.systemui.volume.view.standard.VolumePanelWindow",
            fullscreen = false, paneChange = false, samsung = true,
        ))
        assertTrue(TransientSystemPanel.matches(
            "com.android.systemui", "com.android.systemui.volume.view.expand.VolumePanelExpandWindow",
            fullscreen = false, paneChange = false, samsung = true,
        ))
        assertFalse(TransientSystemPanel.matches(
            "com.android.systemui", "android.app.Dialog",
            fullscreen = false, paneChange = false, samsung = true,
        ))
    }

    @Test fun gameBoosterMustMatchSamsungPopupMetadata() {
        val packageName = "com.samsung.android.game.gametools"
        val popup = "android.view.ViewGroup"
        assertTrue(TransientSystemPanel.matches(packageName, popup, fullscreen = false, paneChange = false, samsung = true))
        assertFalse(TransientSystemPanel.matches(packageName, popup, fullscreen = true, paneChange = false, samsung = true))
        assertFalse(TransientSystemPanel.matches(packageName, popup, fullscreen = false, paneChange = true, samsung = true))
        assertFalse(TransientSystemPanel.matches(packageName, popup, fullscreen = false, paneChange = false, samsung = false))
        assertFalse(TransientSystemPanel.matches("com.android.systemui", popup, fullscreen = false, paneChange = false, samsung = true))
    }

    @Test fun distinguishesTouchProtectionFromOtherSamsungWindows() {
        val packageName = "com.samsung.android.game.gametools"
        val presenter = "android.widget.FrameLayout"
        assertTrue(TransientSystemPanel.matchesTouchProtection(packageName, presenter, fullscreen = false, paneChange = false))
        assertFalse(TransientSystemPanel.matchesTouchProtection(packageName, presenter, fullscreen = true, paneChange = false))
        assertFalse(TransientSystemPanel.matchesTouchProtection(packageName, presenter, fullscreen = false, paneChange = true))
        assertFalse(TransientSystemPanel.matchesTouchProtection(packageName, "android.view.ViewGroup", fullscreen = false, paneChange = false))
        assertFalse(TransientSystemPanel.matchesTouchProtection("com.sec.android.app.launcher", presenter, fullscreen = false, paneChange = false))
        assertFalse(TransientSystemPanel.matches(packageName, presenter, fullscreen = false, paneChange = false, samsung = true))
    }
}
