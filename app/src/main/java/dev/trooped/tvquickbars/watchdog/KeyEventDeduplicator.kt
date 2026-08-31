package dev.trooped.tvquickbars.watchdog

/**
 * Suppresses duplicate deliveries of the exact same Android KeyEvent.
 *
 * Android accessibility can occasionally call the service multiple times with
 * the same event after process recreation. Genuine held-key repeats carry a new
 * event time or repeat count and are therefore preserved.
 */
class KeyEventDeduplicator(private val windowMs: Long = 80L) {
    private data class Signature(
        val deviceId: Int,
        val keyCode: Int,
        val action: Int,
        val eventTime: Long,
        val repeatCount: Int,
    )

    private var lastSignature: Signature? = null
    private var lastObservedAt: Long = Long.MIN_VALUE

    @Synchronized
    fun shouldConsume(
        deviceId: Int,
        keyCode: Int,
        action: Int,
        eventTime: Long,
        repeatCount: Int,
    ): Boolean {
        val signature = Signature(deviceId, keyCode, action, eventTime, repeatCount)
        val duplicate = signature == lastSignature &&
            lastObservedAt != Long.MIN_VALUE &&
            eventTime - lastObservedAt in 0..windowMs
        lastSignature = signature
        lastObservedAt = eventTime
        return duplicate
    }
}
