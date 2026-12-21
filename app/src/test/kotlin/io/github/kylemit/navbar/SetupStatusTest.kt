package io.github.kylemit.navbar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupStatusTest {
    private val ready = SetupStatus(
        accessibilityAllowed = true,
        batteryUnrestricted = true,
        serviceConnected = true,
        waitingForService = false,
        buttonsOn = true,
    )

    @Test
    fun opensTheFirstIncompleteStep() {
        val fresh = ready.copy(accessibilityAllowed = false, batteryUnrestricted = false, serviceConnected = false)
        assertEquals(SetupScreen.SETUP, fresh.screen)
        assertEquals(SetupStep.ACCESSIBILITY, fresh.nextStep)
        assertEquals(0, fresh.stepsDone)

        val battery = ready.copy(batteryUnrestricted = false)
        assertEquals(SetupScreen.SETUP, battery.screen)
        assertEquals(SetupStep.BATTERY, battery.nextStep)
        assertEquals(1, battery.stepsDone)

        assertNull(ready.nextStep)
        assertEquals(SetupScreen.READY, ready.screen)
    }

    @Test
    fun reportsADisconnectedServiceOnlyAfterWaiting() {
        val lost = ready.copy(serviceConnected = false)
        assertEquals(SetupScreen.STARTING, lost.copy(waitingForService = true).screen)
        assertEquals(SetupScreen.DISCONNECTED, lost.screen)
        assertEquals(SetupScreen.DISCONNECTED, lost.copy(batteryUnrestricted = false).screen)
    }

    @Test
    fun switchedOffIsNotAProblem() {
        val off = ready.copy(buttonsOn = false)
        assertEquals(SetupScreen.PAUSED, off.screen)
        assertEquals(SetupScreen.PAUSED, off.copy(serviceConnected = false).screen)
    }

    @Test
    fun editsOnlyNavbarInTheServiceList() {
        val names = linkedSetOf("a.b/a.b.Svc", "a.b/.Svc")
        val list = "x.y/x.y.Reader:a.b/.Svc:z/.Other"
        assertTrue(ServiceList.contains(list, names))
        assertEquals("x.y/x.y.Reader:z/.Other", ServiceList.without(list, names))
        assertEquals("x.y/x.y.Reader:z/.Other:a.b/a.b.Svc", ServiceList.with(list, names))
        assertEquals("a.b/a.b.Svc", ServiceList.with(null, names))
        assertFalse(ServiceList.contains("a.b/a.b.SvcTwo", names))
        assertFalse(ServiceList.contains(null, names))
    }
}
