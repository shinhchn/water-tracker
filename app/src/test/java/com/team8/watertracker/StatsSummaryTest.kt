package com.team8.watertracker

import com.team8.watertracker.data.DayResult
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** 통계 카드: 첫 기록일 ~ 오늘, 기록 없는 날(12/3, 12/5)도 0mL·미달성으로 셈 */
class StatsSummaryTest {
    private val today = LocalDate.of(2026, 12, 6)
    private val summary = summarize(
        listOf(
            DayResult("2026-12-01", 2100, 2000), // 달성
            DayResult("2026-12-02", 2100, 2000), // 달성
            DayResult("2026-12-04", 500, 2000),
            DayResult("2026-12-06", 2100, 2000), // 달성
        ),
        today,
    )

    @Test fun periodIncludesDaysWithoutRecords() {
        assertEquals(LocalDate.of(2026, 12, 1), summary.firstDay)
        assertEquals(6, summary.days)
    }

    @Test fun averageAndRateUseAllDays() {
        assertEquals(6800 / 6, summary.avgMl) // 1,133mL (기록한 날만 세면 1,700)
        assertEquals(50, summary.goalRate) // 3 / 6 (기록한 날만 세면 75%)
    }

    @Test fun bestStreak() = assertEquals(2, summary.bestStreak)

    @Test fun recordAfterTodayDoesNotDivideByZero() {
        val future = summarize(listOf(DayResult("2026-12-10", 500, 2000)), today) // 폰 날짜를 되돌린 경우
        assertEquals(1, future.days)
        assertEquals(500, future.avgMl)
    }

    @Test fun singleDay() {
        val one = summarize(listOf(DayResult("2026-12-06", 300, 2000)), today)
        assertEquals(1, one.days)
        assertEquals(300, one.avgMl)
        assertEquals(0, one.goalRate)
        assertEquals(0, one.bestStreak)
    }
}
