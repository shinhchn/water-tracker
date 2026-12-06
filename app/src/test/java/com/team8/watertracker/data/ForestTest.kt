package com.team8.watertracker.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ForestTest {
    // ---- 그날 목표 ----
    private val totals = listOf(DailyTotal("2026-12-02", 2000), DailyTotal("2026-12-03", 2000), DailyTotal("2026-12-04", 2000))
    private val saved = listOf(DayGoal("2026-12-02", 1800), DayGoal("2026-12-04", 1500))
    private val results = toDayResults(totals, saved, currentGoal = 2400, today = "2026-12-04")

    @Test fun pastDayUsesSavedGoal() = assertEquals(1800, results[0].goalMl)
    @Test fun pastDayWithoutSavedGoalUsesCurrentGoal() = assertEquals(2400, results[1].goalMl)
    @Test fun todayAlwaysUsesCurrentGoal() = assertEquals(2400, results[2].goalMl)
    @Test fun raisingGoalKeepsPastTrees() =
        assertEquals(listOf(true, false, false), results.map { it.achieved })

    // ---- 축하 ----
    private fun days(from: LocalDate, to: LocalDate, skip: LocalDate? = null) =
        generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }
            .filter { it != skip }.map { DayResult(it.toString(), 2000, 2000) }.toList()

    @Test fun fullMonthOnLastDay() {
        val today = LocalDate.of(2026, 11, 30) // 월요일
        assertEquals(Celebration.FOREST_COMPLETE, celebrationFor(days(LocalDate.of(2026, 11, 1), today), today))
    }

    @Test fun perfectWeekOnSunday() {
        val today = LocalDate.of(2026, 12, 6) // 일요일, 월(11/30)~일 달성
        assertEquals(Celebration.PERFECT_WEEK, celebrationFor(days(LocalDate.of(2026, 11, 30), today), today))
    }

    @Test fun everySevenDayStreak() {
        val today = LocalDate.of(2026, 12, 17) // 목요일, 14일 연속
        assertEquals(Celebration.SMALL_FOREST, celebrationFor(days(LocalDate.of(2026, 12, 4), today), today))
    }

    @Test fun plainPlanting() {
        val today = LocalDate.of(2026, 12, 9) // 수요일, 6일 연속
        assertEquals(Celebration.PLANTED, celebrationFor(days(LocalDate.of(2026, 12, 4), today), today))
    }

    @Test fun monthWithOneMissedDayIsNotComplete() {
        val today = LocalDate.of(2026, 11, 30)
        val r = days(LocalDate.of(2026, 11, 1), today, skip = LocalDate.of(2026, 11, 9))
        assertEquals(Celebration.SMALL_FOREST, celebrationFor(r, today)) // 숲 완성은 아니고 11/10~30 = 21일 연속
    }

    // ---- 축하 창 판정 (하루 한 번) ----
    @Test fun celebrateWhenThisRecordCrossesGoal() =
        assertEquals(true, shouldCelebrate(1900, 200, 2100, lastCelebrated = null, today = "2026-12-06"))

    @Test fun noCelebrationWhenAlreadyOverGoal() =
        assertEquals(false, shouldCelebrate(2100, 200, 2100, lastCelebrated = null, today = "2026-12-06"))

    @Test fun noCelebrationWhenStillUnderGoal() =
        assertEquals(false, shouldCelebrate(1700, 200, 2100, lastCelebrated = null, today = "2026-12-06"))

    @Test fun onlyOncePerDayEvenAfterUndo() {
        assertEquals(false, shouldCelebrate(1900, 200, 2100, lastCelebrated = "2026-12-06", today = "2026-12-06"))
        assertEquals(true, shouldCelebrate(1900, 200, 2100, lastCelebrated = "2026-12-05", today = "2026-12-06"))
    }

    @Test fun noCelebrationWithoutGoal() =
        assertEquals(false, shouldCelebrate(0, 200, 0, lastCelebrated = null, today = "2026-12-06"))
}
