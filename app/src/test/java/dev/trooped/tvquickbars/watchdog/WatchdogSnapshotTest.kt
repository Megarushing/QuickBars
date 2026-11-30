package dev.trooped.tvquickbars.watchdog

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class)
class WatchdogSnapshotTest {
    @Test
    fun jsonReportsWatchdogRelevantStateWithoutSecrets() {
        val snapshot = WatchdogSnapshot(
            processId = 1234,
            accessibilityConnected = true,
            triggerKeysEnabled = true,
            configuredTriggerKeyCodes = listOf(226, 227),
            persistentConnectionEnabled = true,
            haServiceRunning = true,
            haManagerRunning = true,
            haConnectionState = WatchdogConnectionState.CONNECTED,
            plusEnabled = true,
        )

        val json = snapshot.toJson()

        assertEquals(1234, json.getInt("process_id"))
        assertTrue(json.getBoolean("accessibility_connected"))
        assertTrue(json.getBoolean("trigger_keys_enabled"))
        assertEquals("226,227", json.getString("configured_trigger_key_codes"))
        assertEquals("connected", json.getString("ha_connection_state"))
        assertTrue(json.getBoolean("plus_enabled"))
        assertEquals("internal", json.getString("storage"))
        assertTrue(snapshot.copy(onInternalStorage = false).encode().contains(",storage=external"))
        assertFalse(json.has("ha_url"))
        assertFalse(json.has("ha_token"))
    }
}
