package com.example.voice

import java.util.concurrent.atomic.AtomicLong

/**
 * Process-wide thread-safe coordinator preventing ringtone races or incoming-alarm
 * re-triggering while a CallMate AI call is already answered/active.
 */
object CallSessionCoordinator {

    private val lock = Any()
    private val generation = AtomicLong(0L)

    @Volatile
    private var activeCallReminderId: Long? = null

    fun isAnyCallActive(): Boolean = activeCallReminderId != null

    fun isReminderActive(reminderId: Long): Boolean {
        val activeId = activeCallReminderId ?: return false
        return reminderId > 0L && activeId == reminderId
    }

    /**
     * Registers a new incoming ring session and returns its monotonic generation token,
     * or null if a call is already active on screen.
     */
    fun beginIncomingRing(reminderId: Long): Long? {
        if (reminderId <= 0L) return null
        synchronized(lock) {
            if (activeCallReminderId != null) {
                return null
            }
            return generation.incrementAndGet()
        }
    }

    fun isRingGenerationValid(token: Long, reminderId: Long): Boolean {
        if (token <= 0L || reminderId <= 0L) return false
        synchronized(lock) {
            return activeCallReminderId == null && generation.get() == token
        }
    }

    fun markCallAnswered(reminderId: Long) {
        synchronized(lock) {
            activeCallReminderId = reminderId.takeIf { it > 0L }
            generation.incrementAndGet()
        }
    }

    fun markRingStopped(reminderId: Long) {
        synchronized(lock) {
            generation.incrementAndGet()
        }
    }

    fun markCallEnded(reminderId: Long) {
        synchronized(lock) {
            if (reminderId <= 0L || activeCallReminderId == reminderId) {
                activeCallReminderId = null
            }
            generation.incrementAndGet()
        }
    }
}
