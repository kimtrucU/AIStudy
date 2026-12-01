package com.aistudy.aistudy.home

import java.util.Calendar

/**
 * Real figures for the Study Plan card on Home (TC-18), computed from the learner's saved answers.
 * Kept free of Android classes so it can be unit-tested.
 */
object StudyPlanStats {
    const val WEEKLY_QUESTION_TARGET = 10

    data class Week(
        val questionsThisWeek: Int,
        val activeDays: Int,
        val starredTotal: Int,
        val starredReviewed: Int,
        /** 0 = Monday … 6 = Sunday */
        val todayIndex: Int,
    ) {
        val questionsPercent get() = (questionsThisWeek * 100 / WEEKLY_QUESTION_TARGET).coerceAtMost(100)
        val activeDaysPercent get() = activeDays * 100 / 7
        val reviewedPercent get() = if (starredTotal == 0) 0 else starredReviewed * 100 / starredTotal
    }

    data class Item(val createdAt: Long, val starred: Boolean, val reviewedAt: Long)

    fun startOfWeek(nowMs: Long): Long {
        val c = Calendar.getInstance().apply {
            timeInMillis = nowMs
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        }
        if (c.timeInMillis > nowMs) c.add(Calendar.DAY_OF_YEAR, -7)
        return c.timeInMillis
    }

    fun compute(items: List<Item>, nowMs: Long): Week {
        val start = startOfWeek(nowMs)
        val day = 24L * 60 * 60 * 1000
        val thisWeek = items.filter { it.createdAt in start..nowMs }
        val days = thisWeek.map { ((it.createdAt - start) / day).toInt().coerceIn(0, 6) }.toSet()
        val starred = items.filter { it.starred }
        val todayIndex = ((nowMs - start) / day).toInt().coerceIn(0, 6)
        return Week(thisWeek.size, days.size, starred.size, starred.count { it.reviewedAt > 0 }, todayIndex)
    }
}
