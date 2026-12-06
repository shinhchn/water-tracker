package com.team8.watertracker.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FakeDataTest {
    private val today = LocalDate.of(2026, 11, 28)
    private val records = fakeRecords(today)
    private val totals = records.groupBy { it.date }.mapValues { (_, r) -> r.sumOf { it.amountMl } }

    @Test fun within30DaysEndingToday() {
        assertTrue(records.all { it.date in "2026-10-30".."2026-11-28" })
        assertTrue(records.all { Regex("""\d{2}:\d{2}""").matches(it.time) })
    }

    @Test fun mixesEmptyLowAndHighDays() {
        assertTrue("기록 없는 날", totals.size < 30)
        assertTrue("미달성 날", totals.values.any { it < 1500 })
        assertTrue("달성 날", totals.values.count { it >= 2350 } >= 10) // 새 목표 공식에서도 숲이 차 보이게
    }

    @Test fun sameDataEveryTime() = assertEquals(records, fakeRecords(today))
}
