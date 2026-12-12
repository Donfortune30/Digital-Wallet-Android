package com.donfortune.digitalwallet

/**
 * Pure timeout policy so boundary conditions can be tested without Android storage.
 */
internal object SessionInactivityPolicy {
    const val TIMEOUT_MS = 5 * 60 * 1000L

    fun isExpired(backgroundAtMillis: Long, nowMillis: Long): Boolean {
        if (backgroundAtMillis <= 0L || nowMillis < backgroundAtMillis) return false
        return nowMillis - backgroundAtMillis >= TIMEOUT_MS
    }
}
