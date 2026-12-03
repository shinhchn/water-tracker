package com.team8.watertracker.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreakTest {
    private val today = LocalDate.of(2026, 12, 4)
    private fun day(d: Int, ml: Int) = DailyTotal("2026-12-%02d".format(d), ml)

    @Test fun countsFromTodayWhenTodayAchieved() =
        assertEquals(3, calcStreak(listOf(day(2, 2000), day(3, 2500), day(4, 2000)), 2000, today))

    @Test fun countsFromYesterdayWhenTodayNotYet() =
        assertEquals(2, calcStreak(listOf(day(2, 2000), day(3, 2000), day(4, 500)), 2000, today))

    @Test fun brokenByMissedDay() =
        assertEquals(1, calcStreak(listOf(day(1, 2000), day(2, 1999), day(3, 2000)), 2000, today))

    @Test fun brokenByDayWithoutRecords() =
        assertEquals(0, calcStreak(listOf(day(1, 2000), day(2, 2000)), 2000, today))

    @Test fun noGoalMeansNoStreak() =
        assertEquals(0, calcStreak(listOf(day(4, 2000)), 0, today))
}
