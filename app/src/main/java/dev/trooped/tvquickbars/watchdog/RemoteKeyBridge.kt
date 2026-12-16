package dev.trooped.tvquickbars.watchdog

/**
 * Netflix-button bridge (docs/NETFLIX_KEY_BRIDGE.md).
 *
 * While QuickBarService requests key filtering, Android 11 holds every remote key until the
 * service answers (or 500 ms). A key released late looks "held" to InputDispatcher, which then
 * synthesizes repeats: one press moves 2-4 steps. With the bridge installed, the service filters
 * keys only while it needs them (bar open, key capture), and the Shield's own Netflix-button
 * handler (NvShieldTech NvNetflix) delivers the hotkey through the bridge app instead.
 */
object RemoteKeyBridge {
    /** The Shield sends the Netflix-button broadcast to this package only. */
    const val BRIDGE_PACKAGE = "com.netflix.ninja"
    const val ACTION_REMOTE_KEY = "dev.trooped.tvquickbars.ACTION_REMOTE_KEY"
    const val EXTRA_KEY_CODE = "keyCode"
    const val PERMISSION = "dev.trooped.tvquickbars.permission.REMOTE_KEY"

    /** A real onKeyEvent DOWN of the same key this recently = the bridge copy is the same press. */
    const val DUPLICATE_WINDOW_MS = 500L

    fun wantKeyFilter(bridgeInstalled: Boolean, overlayOpen: Boolean, capturing: Boolean): Boolean =
        !bridgeInstalled || overlayOpen || capturing

    fun isDuplicateOfRealPress(lastRealDownUptime: Long?, nowUptime: Long): Boolean =
        lastRealDownUptime != null && nowUptime - lastRealDownUptime in 0..DUPLICATE_WINDOW_MS
}
