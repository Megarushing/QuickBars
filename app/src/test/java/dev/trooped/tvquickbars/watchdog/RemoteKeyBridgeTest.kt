package dev.trooped.tvquickbars.watchdog

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteKeyBridgeTest {
    @Test
    fun withoutBridgeFilterStaysOn() {
        assertTrue(RemoteKeyBridge.wantKeyFilter(bridgeInstalled = false, overlayOpen = false, capturing = false))
    }

    @Test
    fun withBridgeFilterOnlyWhileNeeded() {
        assertFalse(RemoteKeyBridge.wantKeyFilter(bridgeInstalled = true, overlayOpen = false, capturing = false))
        assertTrue(RemoteKeyBridge.wantKeyFilter(bridgeInstalled = true, overlayOpen = true, capturing = false))
        assertTrue(RemoteKeyBridge.wantKeyFilter(bridgeInstalled = true, overlayOpen = false, capturing = true))
    }

    @Test
    fun bridgeCopyOfARealPressIsDuplicate() {
        assertTrue(RemoteKeyBridge.isDuplicateOfRealPress(1_000, 1_200))
        assertFalse(RemoteKeyBridge.isDuplicateOfRealPress(1_000, 1_501))
        assertFalse(RemoteKeyBridge.isDuplicateOfRealPress(null, 1_200))
    }
}
