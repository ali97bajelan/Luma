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
    @Test fun historyGroupsAndRanksRunsAndExcludesFutureDates() {
        val days = setOf(today, today.minusDays(1), today.minusDays(3), today.minusDays(4),
            today.minusDays(5), today.minusDays(7), today.minusDays(8), today.plusDays(1))
        assertEquals(listOf(
            StreakRun(today.minusDays(5), today.minusDays(3)),
            StreakRun(today.minusDays(1), today),
            StreakRun(today.minusDays(8), today.minusDays(7)),
        ), activityStreakHistory(days, today))
    }

    @Test fun historyIncludesSingleDaysAndYesterdayIsCurrent() {
        val runs = activityStreakHistory(setOf(today.minusDays(1), today.minusDays(3)), today)
        assertEquals(listOf(StreakRun(today.minusDays(1), today.minusDays(1)),
            StreakRun(today.minusDays(3), today.minusDays(3))), runs)
        assertEquals(true, runs[0].isCurrent(today))
        assertEquals(false, runs[1].isCurrent(today))
        assertEquals(emptyList<StreakRun>(), activityStreakHistory(setOf(today.plusDays(1)), today))
        assertEquals(1, activityStreakHistory(setOf(today.minusDays(1), today.minusDays(2)), today).size)
        assertEquals(2, activityStreakHistory(setOf(today.minusDays(1), today.minusDays(3)), today).size)
    }
}
