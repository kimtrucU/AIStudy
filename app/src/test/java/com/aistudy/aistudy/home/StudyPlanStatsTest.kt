package com.aistudy.aistudy.home

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class StudyPlanStatsTest {
    private fun at(y: Int, m: Int, d: Int, h: Int = 10): Long =
        Calendar.getInstance().apply { clear(); set(y, m - 1, d, h, 0) }.timeInMillis

    @Test
    fun newAccountShowsZero() {
        val w = StudyPlanStats.compute(emptyList(), at(2026, 12, 1))
        assertEquals(0, w.questionsPercent); assertEquals(0, w.activeDaysPercent); assertEquals(0, w.reviewedPercent)
        assertEquals(1, w.todayIndex) // Tuesday
    }

    @Test
    fun countsOnlyThisWeekAndDistinctDays() {
        val now = at(2026, 12, 3) // Thursday
        val items = listOf(
            StudyPlanStats.Item(at(2026, 11, 30), false, 0),        // Monday this week
            StudyPlanStats.Item(at(2026, 11, 30, 15), true, 0),     // same day
            StudyPlanStats.Item(at(2026, 12, 2), true, at(2026, 12, 3)), // Wednesday, starred and reviewed
            StudyPlanStats.Item(at(2026, 11, 25), false, 0),        // last week
        )
        val w = StudyPlanStats.compute(items, now)
        assertEquals(3, w.questionsThisWeek)
        assertEquals(2, w.activeDays)
        assertEquals(30, w.questionsPercent)
        assertEquals(2, w.starredTotal); assertEquals(1, w.starredReviewed); assertEquals(50, w.reviewedPercent)
        assertEquals(3, w.todayIndex)
    }
}
