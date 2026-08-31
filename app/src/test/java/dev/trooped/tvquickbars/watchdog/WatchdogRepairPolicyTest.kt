package dev.trooped.tvquickbars.watchdog

import org.junit.Assert.assertEquals
import org.junit.Test

class WatchdogRepairPolicyTest {
    @Test
    fun disabledPersistentConnectionDoesNothing() {
        assertEquals(
            WatchdogRepairAction.DISABLED,
            WatchdogRepairPolicy.decide(
                persistentEnabled = false,
                serviceRunning = false,
                managerRunning = false,
                connectionState = WatchdogConnectionState.DISCONNECTED,
            ),
        )
    }

    @Test
    fun missingServiceStartsService() {
        assertEquals(
            WatchdogRepairAction.START_SERVICE,
            WatchdogRepairPolicy.decide(true, false, false, WatchdogConnectionState.DISCONNECTED),
        )
    }

    @Test
    fun stoppedManagerStartsManager() {
        assertEquals(
            WatchdogRepairAction.START_MANAGER,
            WatchdogRepairPolicy.decide(true, true, false, WatchdogConnectionState.DISCONNECTED),
        )
    }

    @Test
    fun disconnectedManagerIsRestarted() {
        assertEquals(
            WatchdogRepairAction.RESTART_MANAGER,
            WatchdogRepairPolicy.decide(true, true, true, WatchdogConnectionState.DISCONNECTED),
        )
    }

    @Test
    fun connectedManagerIsLeftAlone() {
        assertEquals(
            WatchdogRepairAction.NONE,
            WatchdogRepairPolicy.decide(true, true, true, WatchdogConnectionState.CONNECTED),
        )
    }
}
