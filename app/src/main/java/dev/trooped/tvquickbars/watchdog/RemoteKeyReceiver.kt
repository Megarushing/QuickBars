package dev.trooped.tvquickbars.watchdog

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import dev.trooped.tvquickbars.services.QuickBarService

/**
 * Netflix-button press from the com.netflix.ninja bridge (docs/NETFLIX_KEY_BRIDGE.md).
 *
 * Declared in the manifest so Android starts the app process for it even when QuickBars is not
 * running. A running service toggles the bar at once. Otherwise the press is saved and the
 * service opens the bar when it connects; if Android does not rebind the service within
 * REBIND_WAIT_MS, the service is relisted in enabled_accessibility_services (needs
 * WRITE_SECURE_SETTINGS, granted once over adb; without it the press waits for a normal rebind).
 */
class RemoteKeyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != RemoteKeyBridge.ACTION_REMOTE_KEY) return
        val keyCode = intent.getIntExtra(RemoteKeyBridge.EXTRA_KEY_CODE, -1)
        if (keyCode <= 0) return

        val service = QuickBarService.serviceInstance
        if (service != null) {
            service.handleBridgeKey(keyCode)
            return
        }

        QuickBarService.pendingBridgeKey = keyCode to SystemClock.elapsedRealtime()
        Log.i(QuickBarService.KEY_TRACE_TAG, "bridge key=$keyCode service-down saved")
        val app = context.applicationContext
        val pending = goAsync()
        Handler(Looper.getMainLooper()).postDelayed({
            try {
                if (QuickBarService.serviceInstance == null && QuickBarService.pendingBridgeKey != null) {
                    relist(app)
                }
            } finally {
                pending.finish()
            }
        }, RemoteKeyBridge.REBIND_WAIT_MS)
    }

    private fun relist(context: Context) {
        if (context.checkSelfPermission(WRITE_SECURE_SETTINGS) != PackageManager.PERMISSION_GRANTED) {
            Log.w(QuickBarService.KEY_TRACE_TAG, "bridge relist skipped: WRITE_SECURE_SETTINGS not granted")
            return
        }
        val component = ComponentName(context, QuickBarService::class.java).flattenToString()
        val resolver = context.contentResolver
        val key = Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        try {
            val current = Settings.Secure.getString(resolver, key)
            Settings.Secure.putString(resolver, key, RemoteKeyBridge.withoutService(current, component))
            Handler(Looper.getMainLooper()).postDelayed({
                try {
                    val now = Settings.Secure.getString(resolver, key)
                    Settings.Secure.putString(resolver, key, RemoteKeyBridge.withService(now, component))
                    Settings.Secure.putInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
                    Log.i(QuickBarService.KEY_TRACE_TAG, "bridge relist done")
                } catch (t: Throwable) {
                    Log.e(QuickBarService.KEY_TRACE_TAG, "bridge relist (add) failed", t)
                }
            }, RELIST_GAP_MS)
        } catch (t: Throwable) {
            Log.e(QuickBarService.KEY_TRACE_TAG, "bridge relist (remove) failed", t)
        }
    }

    private companion object {
        const val WRITE_SECURE_SETTINGS = "android.permission.WRITE_SECURE_SETTINGS"
        /** Gap between removing and re-adding the service, so Android sees a real change. */
        const val RELIST_GAP_MS = 1_000L
    }
}
