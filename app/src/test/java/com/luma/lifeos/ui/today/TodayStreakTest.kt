package com.luma.lifeos.ui.today

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class TodayStreakTest {
    private val today = LocalDate.of(2026, 12, 21)

    @Test fun countsConsecutiveDaysAndPreservesYesterdayUntilTodayEnds() {
        val days = setOf(today.minusDays(1), today.minusDays(2), today.minusDays(4))
        assertEquals(2, activityStreak(days, today))
        assertEquals(3, activityStreak(days + today, today))
    }

    @Test fun resetsAfterAFullMissedDayAndIgnoresFutureActivity() {
        assertEquals(0, activityStreak(setOf(today.minusDays(2), today.plusDays(1)), today))
        assertEquals(1, activityStreak(setOf(today), today))
    }
}
