package dev.trooped.tvquickbars.watchdog

enum class WatchdogConnectionState(val wireValue: String) {
    CONNECTED("connected"),
    CONNECTING("connecting"),
    DISCONNECTED("disconnected"),
    ERROR("error"),
}

enum class WatchdogRepairAction {
    DISABLED,
    START_SERVICE,
    START_MANAGER,
    RESTART_MANAGER,
    NONE,
}

object WatchdogRepairPolicy {
    fun decide(
        persistentEnabled: Boolean,
        serviceRunning: Boolean,
        managerRunning: Boolean,
        connectionState: WatchdogConnectionState,
    ): WatchdogRepairAction = when {
        !persistentEnabled -> WatchdogRepairAction.DISABLED
        !serviceRunning -> WatchdogRepairAction.START_SERVICE
        !managerRunning -> WatchdogRepairAction.START_MANAGER
        connectionState != WatchdogConnectionState.CONNECTED -> WatchdogRepairAction.RESTART_MANAGER
        else -> WatchdogRepairAction.NONE
    }
}
