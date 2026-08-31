package dev.trooped.tvquickbars.watchdog

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyEventDeduplicatorTest {
    @Test
    fun identicalDeliveryInsideWindowIsConsumed() {
        val deduplicator = KeyEventDeduplicator(windowMs = 80)

        assertFalse(deduplicator.shouldConsume(1, 22, 0, 1_000, 0))
        assertTrue(deduplicator.shouldConsume(1, 22, 0, 1_000, 0))
    }

    @Test
    fun sameKeyOutsideWindowIsNotConsumed() {
        val deduplicator = KeyEventDeduplicator(windowMs = 80)

        assertFalse(deduplicator.shouldConsume(1, 22, 0, 1_000, 0))
        assertFalse(deduplicator.shouldConsume(1, 22, 0, 1_081, 0))
    }

    @Test
    fun legitimateRepeatCountIsNotConsumed() {
        val deduplicator = KeyEventDeduplicator(windowMs = 80)

        assertFalse(deduplicator.shouldConsume(1, 22, 0, 1_000, 0))
        assertFalse(deduplicator.shouldConsume(1, 22, 0, 1_030, 1))
    }

    @Test
    fun keyUpIsDistinctFromKeyDown() {
        val deduplicator = KeyEventDeduplicator(windowMs = 80)

        assertFalse(deduplicator.shouldConsume(1, 22, 0, 1_000, 0))
        assertFalse(deduplicator.shouldConsume(1, 22, 1, 1_010, 0))
    }
}
