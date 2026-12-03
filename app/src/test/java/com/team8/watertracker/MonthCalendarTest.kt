package com.team8.watertracker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class MonthCalendarTest {
    @Test fun december2026StartsOnTuesday() {
        val cells = monthCells(YearMonth.of(2026, 12))
        assertNull(cells[0]); assertNull(cells[1]) // 일·월 빈칸
        assertEquals(LocalDate.of(2026, 12, 1), cells[2])
        assertEquals(2 + 31, cells.size)
    }

    @Test fun february2026StartsOnSundayNoBlanks() {
        val cells = monthCells(YearMonth.of(2026, 2))
        assertEquals(LocalDate.of(2026, 2, 1), cells[0])
        assertEquals(28, cells.size)
    }
}
