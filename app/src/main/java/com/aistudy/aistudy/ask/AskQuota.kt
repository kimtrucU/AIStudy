package com.aistudy.aistudy.ask

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Per-student daily limit on AI requests (FR-09, NFR-08 cost control).
 * Every request that is actually sent to Gemini counts, whether or not it succeeds,
 * because each one can consume quota on the shared key.
 */
object AskQuota {

    const val DAILY_LIMIT = 20
    private const val PREFS = "ask_quota"

    private fun key(userId: Long, now: Long = System.currentTimeMillis()): String {
        val day = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(now))
        return "u${userId}_$day"
    }

    fun usedToday(context: Context, userId: Long): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(key(userId), 0)

    fun remainingToday(context: Context, userId: Long): Int =
        (DAILY_LIMIT - usedToday(context, userId)).coerceAtLeast(0)

    fun canAsk(context: Context, userId: Long): Boolean = usedToday(context, userId) < DAILY_LIMIT

    fun recordRequest(context: Context, userId: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val k = key(userId)
        prefs.edit().putInt(k, prefs.getInt(k, 0) + 1).apply()
    }
}
