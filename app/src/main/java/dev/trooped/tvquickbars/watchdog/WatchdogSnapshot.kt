package dev.trooped.tvquickbars.watchdog

import org.json.JSONObject

/** Stable, non-sensitive status payload consumed by Home Assistant ADB watchdogs. */
data class WatchdogSnapshot(
    val protocolVersion: Int = 1,
    val appVersion: String = "unknown",
    val processId: Int = 0,
    val accessibilityConnected: Boolean,
    val triggerKeysEnabled: Boolean,
    val configuredTriggerKeyCodes: List<Int>,
    val persistentConnectionEnabled: Boolean,
    val haServiceRunning: Boolean,
    val haManagerRunning: Boolean,
    val haConnectionState: WatchdogConnectionState,
    val configured: Boolean = false,
    val recoveryRequested: Boolean = false,
    val plusEnabled: Boolean = false,
    val onInternalStorage: Boolean = true,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("protocol_version", protocolVersion)
        .put("app_version", appVersion)
        .put("process_id", processId)
        .put("accessibility_connected", accessibilityConnected)
        .put("trigger_keys_enabled", triggerKeysEnabled)
        .put("configured_trigger_key_codes", configuredTriggerKeyCodes.joinToString(","))
        .put("persistent_connection_enabled", persistentConnectionEnabled)
        .put("ha_service_running", haServiceRunning)
        .put("ha_manager_running", haManagerRunning)
        .put("ha_connection_state", haConnectionState.wireValue)
        .put("configured", configured)
        .put("recovery_requested", recoveryRequested)
        .put("plus_enabled", plusEnabled)
        .put("storage", storageWire())

    fun encode(): String = listOf(
        "QBWD:v$protocolVersion",
        "version=${sanitize(appVersion)}",
        "pid=$processId",
        "accessibility=${accessibilityConnected.asInt()}",
        "trigger_keys=${triggerKeysEnabled.asInt()}",
        "key_codes=${configuredTriggerKeyCodes.joinToString("|")}",
        "persistent=${persistentConnectionEnabled.asInt()}",
        "ha_service=${haServiceRunning.asInt()}",
        "manager=${haManagerRunning.asInt()}",
        "connection=${haConnectionState.wireValue}",
        "configured=${configured.asInt()}",
        "recovery=${recoveryRequested.asInt()}",
        "plus=${plusEnabled.asInt()}",
        "storage=${storageWire()}",
    ).joinToString(",")

    private fun storageWire(): String = if (onInternalStorage) "internal" else "external"

    private fun Boolean.asInt(): Int = if (this) 1 else 0

    private fun sanitize(value: String): String = value
        .replace(",", "_")
        .replace("\n", "_")
        .replace("\r", "_")
}
