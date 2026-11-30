package dev.trooped.tvquickbars.watchdog

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Process
import android.os.storage.StorageManager
import android.util.Base64
import androidx.core.content.ContextCompat
import dev.trooped.tvquickbars.BuildConfig
import dev.trooped.tvquickbars.R
import dev.trooped.tvquickbars.data.BackupManager
import dev.trooped.tvquickbars.background.BackgroundHaConnectionManager
import dev.trooped.tvquickbars.ha.ConnectionState
import dev.trooped.tvquickbars.persistence.AppPrefs
import dev.trooped.tvquickbars.persistence.SecurePrefsManager
import dev.trooped.tvquickbars.persistence.TriggerKeyManager
import dev.trooped.tvquickbars.services.HAConnectionService
import dev.trooped.tvquickbars.services.QuickBarService
import dev.trooped.tvquickbars.utils.PlusStatusManager
import kotlinx.coroutines.runBlocking

/** A narrow ADB/shell API protected by android.permission.DUMP. */
class WatchdogReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            context.getString(R.string.watchdog_status_action) -> resultData = snapshot(context).encode()
            context.getString(R.string.watchdog_recover_action) -> {
                if (intent.hasExtra(EXTRA_PERSISTENT)) {
                    AppPrefs.setPersistentConnectionEnabled(
                        context, intent.getBooleanExtra(EXTRA_PERSISTENT, true))
                }
                val serviceIntent = Intent(context, HAConnectionService::class.java)
                    .setAction(HAConnectionService.ACTION_WATCHDOG_REPAIR)
                ContextCompat.startForegroundService(context, serviceIntent)
                resultData = snapshot(context, recoveryRequested = true).encode()
            }
            context.getString(R.string.watchdog_configure_action) -> {
                val url = intent.getStringExtra(EXTRA_HA_URL).orEmpty().trim()
                val token = intent.getStringExtra(EXTRA_HA_TOKEN).orEmpty().trim()
                if (url.isBlank() || token.isBlank()) {
                    resultCode = RESULT_INVALID_CONFIG
                    resultData = "QBWD:v${context.resources.getInteger(R.integer.watchdog_protocol_version)},error=missing_config"
                    return
                }
                SecurePrefsManager.saveHAUrl(context, url)
                SecurePrefsManager.saveHAToken(context, token)
                AppPrefs.setPersistentConnectionEnabled(context, true)
                val serviceIntent = Intent(context, HAConnectionService::class.java)
                    .setAction(HAConnectionService.ACTION_WATCHDOG_REPAIR)
                ContextCompat.startForegroundService(context, serviceIntent)
                resultData = snapshot(context, recoveryRequested = true).encode()
            }
            context.getString(R.string.watchdog_import_action) -> {
                val backupJson = intent.getStringExtra(EXTRA_BACKUP_JSON_B64)
                    ?.takeIf { it.isNotBlank() }
                    ?.let { encoded -> String(Base64.decode(encoded, Base64.DEFAULT), Charsets.UTF_8) }
                    ?: intent.getStringExtra(EXTRA_BACKUP_JSON).orEmpty()
                val restored = backupJson.isNotBlank() && runBlocking {
                    BackupManager(context).restoreFromJson(backupJson)
                }
                resultCode = if (restored) 0 else RESULT_INVALID_BACKUP
                resultData = if (restored) {
                    snapshot(context).encode() + ",imported=1"
                } else {
                    "QBWD:v${context.resources.getInteger(R.integer.watchdog_protocol_version)},error=invalid_backup"
                }
            }
            else -> {
                resultCode = RESULT_UNKNOWN_ACTION
                resultData = "QBWD:v${context.resources.getInteger(R.integer.watchdog_protocol_version)},error=unknown_action"
            }
        }
    }

    private fun snapshot(context: Context, recoveryRequested: Boolean = false): WatchdogSnapshot {
        val connection = when (BackgroundHaConnectionManager.getConnectionState()) {
            is ConnectionState.Connected -> WatchdogConnectionState.CONNECTED
            is ConnectionState.Connecting -> WatchdogConnectionState.CONNECTING
            is ConnectionState.Error -> WatchdogConnectionState.ERROR
            is ConnectionState.Disconnected -> WatchdogConnectionState.DISCONNECTED
        }
        val configured = !SecurePrefsManager.getHAUrl(context).isNullOrBlank() &&
            !SecurePrefsManager.getHAToken(context).isNullOrBlank()
        val triggerKeys = TriggerKeyManager(context).loadTriggerKeys()
            .filter { it.enabled && it.hasAnyAssignments() }
            .map { it.keyCode }
            .distinct()
            .sorted()
        val triggersEnabled = context.getSharedPreferences("quickbar_prefs", Context.MODE_PRIVATE)
            .getBoolean("trigger_keys_enabled", true)

        return WatchdogSnapshot(
            protocolVersion = context.resources.getInteger(R.integer.watchdog_protocol_version),
            appVersion = BuildConfig.VERSION_NAME,
            processId = Process.myPid(),
            accessibilityConnected = QuickBarService.isRunning,
            triggerKeysEnabled = triggersEnabled,
            configuredTriggerKeyCodes = triggerKeys,
            persistentConnectionEnabled = AppPrefs.isPersistentConnectionEnabled(context),
            haServiceRunning = HAConnectionService.isRunning,
            haManagerRunning = BackgroundHaConnectionManager.isRunning(),
            haConnectionState = connection,
            configured = configured,
            recoveryRequested = recoveryRequested,
            plusEnabled = PlusStatusManager.isPlus.value,
            // Shields set force_allow_on_external=1, which overrides the manifest's internal-only default.
            onInternalStorage = context.applicationInfo.storageUuid == StorageManager.UUID_DEFAULT,
        )
    }

    private companion object {
        const val RESULT_UNKNOWN_ACTION = 2
        const val RESULT_INVALID_CONFIG = 3
        const val RESULT_INVALID_BACKUP = 4
        const val EXTRA_HA_URL = "ha_url"
        const val EXTRA_HA_TOKEN = "ha_token"
        const val EXTRA_BACKUP_JSON = "backup_json"
        const val EXTRA_BACKUP_JSON_B64 = "backup_json_b64"
        const val EXTRA_PERSISTENT = "persistent"
    }
}
