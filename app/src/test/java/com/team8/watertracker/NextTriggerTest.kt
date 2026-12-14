package com.team8.watertracker

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

class NextTriggerTest {
    private fun at(h: Int, m: Int = 0) = LocalDateTime.of(2026, 12, 4, h, m)

    private fun t(h: Int, m: Int = 0) = LocalTime.of(h, m)

    @Test fun beforeTimeIsToday() = assertEquals(at(11, 30), nextTrigger(at(11, 29), t(11, 30)))
    @Test fun exactlyOnTimeIsTomorrow() = assertEquals(at(9).plusDays(1), nextTrigger(at(9), t(9)))
    @Test fun afterTimeIsTomorrow() = assertEquals(at(22).plusDays(1), nextTrigger(at(23, 30), t(22)))
    @Test fun monthRollsOver() =
        assertEquals(LocalDateTime.of(2027, 1, 1, 9, 0), nextTrigger(LocalDateTime.of(2026, 12, 31, 10, 0), t(9)))

    @Test fun checkTimesSplitMyDayInFour() {
        assertEquals(listOf(t(11, 30), t(15), t(18, 30), t(22)), checkTimes(8, 22))
        assertEquals(listOf(t(12), t(14), t(16), t(18)), checkTimes(10, 18))
        assertEquals(listOf(t(8, 15), t(8, 30), t(8, 45), t(9)), checkTimes(8, 9)) // 가장 짧은 구간
    }
}
