package com.team8.watertracker

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class NextTriggerTest {
    private fun at(h: Int, m: Int = 0) = LocalDateTime.of(2026, 12, 4, h, m)

    @Test fun beforeHourIsToday() = assertEquals(at(9), nextTrigger(at(8, 59), 9))
    @Test fun exactlyOnHourIsTomorrow() = assertEquals(at(9).plusDays(1), nextTrigger(at(9), 9))
    @Test fun afterHourIsTomorrow() = assertEquals(at(22).plusDays(1), nextTrigger(at(23, 30), 22))
    @Test fun monthRollsOver() =
        assertEquals(LocalDateTime.of(2027, 1, 1, 9, 0), nextTrigger(LocalDateTime.of(2026, 12, 31, 10, 0), 9))
}
