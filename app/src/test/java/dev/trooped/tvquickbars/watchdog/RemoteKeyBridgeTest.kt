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

    @Test
    fun pendingPressExpires() {
        assertTrue(RemoteKeyBridge.isPendingFresh(1_000, 15_000))
        assertFalse(RemoteKeyBridge.isPendingFresh(1_000, 16_001))
        assertFalse(RemoteKeyBridge.isPendingFresh(null, 1_000))
    }

    @Test
    fun relistKeepsOtherServices() {
        val qb = "dev.trooped.tvquickbars/dev.trooped.tvquickbars.services.QuickBarService"
        org.junit.Assert.assertEquals("a/b", RemoteKeyBridge.withoutService("a/b:$qb", qb))
        org.junit.Assert.assertEquals("", RemoteKeyBridge.withoutService(qb, qb))
        org.junit.Assert.assertEquals("a/b:$qb", RemoteKeyBridge.withService("$qb:a/b", qb))
        org.junit.Assert.assertEquals(qb, RemoteKeyBridge.withService(null, qb))
    }
}
