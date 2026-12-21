package io.github.kylemit.navbar

import io.github.kylemit.navbar.VisibilityPolicy.Observation
import io.github.kylemit.navbar.VisibilityPolicy.Window
import io.github.kylemit.navbar.VisibilityPolicy.reduce
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VisibilityPolicyTest {
    private val fresh = VisibilityPolicy.State()
    private val target = Observation.WindowChanged(Window.TARGET, 100, eligible = true)

    @Test fun startupAndRebindRequireFreshTarget() {
        assertFalse(fresh.allows(fresh.generation))
        val visible = reduce(fresh, target)
        val rebound = reduce(visible, Observation.Invalidate(200))
        assertFalse(rebound.targetInFront)
        assertEquals(rebound, reduce(rebound, target))
        assertTrue(reduce(rebound, target.copy(at = 201)).targetInFront)
    }

    @Test fun repeatedTargetAndVerifiedSelfNoiseDoNotChurnOverlay() {
        val visible = reduce(fresh, target)
        val repeated = reduce(visible, target.copy(at = 101))
        assertTrue(repeated.allows(visible.generation))
        val self = target.copy(window = Window.OVERLAY, at = 102)
        assertEquals(repeated, reduce(repeated, self))
    }

    @Test fun otherAndUnknownWindowsInvalidateStaleClicksAndEvents() {
        val visible = reduce(fresh, target)
        for (window in listOf(Window.OTHER, Window.UNKNOWN)) {
            val exited = reduce(visible, target.copy(window = window, at = 150))
            assertFalse(exited.targetInFront)
            assertFalse(exited.allows(visible.generation))
            assertEquals(exited, reduce(exited, target.copy(at = 149)))
            val resumed = reduce(exited, target.copy(at = 151))
            assertFalse(resumed.allows(visible.generation))
            assertTrue(resumed.allows(resumed.generation))
        }
    }

    @Test fun lockAndIneligibleWindowFailClosed() {
        val visible = reduce(fresh, target)
        assertFalse(reduce(visible, target.copy(eligible = false, at = 150)).targetInFront)
        val locked = reduce(visible, Observation.Invalidate(160))
        assertEquals(locked, reduce(locked, target.copy(at = 150)))
    }

    @Test fun paneChangesCannotAuthorizeAnUnknownWindow() {
        assertFalse(reduce(fresh, target.copy(paneChange = true)).targetInFront)
        val visible = reduce(fresh, target)
        assertTrue(reduce(visible, target.copy(paneChange = true)).allows(visible.generation))
    }

    @Test fun invalidationIsSafeBeforeAnOverlayExists() {
        val invalidated = reduce(fresh, Observation.Invalidate(100))
        assertFalse(invalidated.targetInFront)
        assertFalse(reduce(invalidated, Observation.Invalidate(110)).targetInFront)
    }
}
