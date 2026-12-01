package com.aistudy.aistudy.auth

import android.content.Context

/**
 * Limits repeated failed sign-ins per e-mail address on this device (FR-09, NFR-03, TC-04).
 * After [MAX_FAILURES] wrong passwords the address is locked for [LOCK_MINUTES] minutes.
 */
object LoginThrottle {

    const val MAX_FAILURES = 5
    const val LOCK_MINUTES = 5
    private const val PREFS = "login_throttle"

    private fun failKey(email: String) = "fail_$email"
    private fun lockKey(email: String) = "lock_$email"

    /** Milliseconds left on the lock, or 0 when sign-in is allowed. */
    fun remainingLockMs(context: Context, email: String, now: Long = System.currentTimeMillis()): Long {
        val until = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(lockKey(email), 0L)
        return if (until > now) until - now else 0L
    }

    /** Records a failed attempt; returns attempts left before the lock (0 = now locked). */
    fun recordFailure(context: Context, email: String, now: Long = System.currentTimeMillis()): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val failures = prefs.getInt(failKey(email), 0) + 1
        return if (failures >= MAX_FAILURES) {
            prefs.edit()
                .putInt(failKey(email), 0)
                .putLong(lockKey(email), now + LOCK_MINUTES * 60_000L)
                .apply()
            0
        } else {
            prefs.edit().putInt(failKey(email), failures).apply()
            MAX_FAILURES - failures
        }
    }

    fun recordSuccess(context: Context, email: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(failKey(email))
            .remove(lockKey(email))
            .apply()
    }
}
