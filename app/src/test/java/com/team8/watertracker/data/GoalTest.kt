package com.team8.watertracker.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class GoalTest {
    @Test fun kdriTableByAgeAndGender() {
        assertEquals(2600, kdriWaterMl(22, female = false))
        assertEquals(2100, kdriWaterMl(22, female = true))
        assertEquals(2500, kdriWaterMl(30, female = false))
        assertEquals(1900, kdriWaterMl(64, female = true))
        assertEquals(2100, kdriWaterMl(65, female = false))
        assertEquals(2600, kdriWaterMl(15, female = false)) // 19세 미만은 19~29세 값
    }

    @Test fun goalIsAverageOfWeightAndKdriRoundedTo50() {
        assertEquals(2350, calcGoal(70, 22, female = false)) // (2100 + 2600) / 2
        assertEquals(1900, calcGoal(55, 22, female = true)) // (1650 + 2100) / 2 = 1875 → 1900
        assertEquals(2150, calcGoal(70, 60, female = false)) // (2100 + 2200) / 2
    }

    @Test fun goalGrowsWithWeightAndDropsWithAge() {
        assertTrue(calcGoal(80, 25, false) > calcGoal(60, 25, false))
        assertTrue(calcGoal(70, 70, false) < calcGoal(70, 25, false))
        assertTrue(calcGoal(60, 25, true) < calcGoal(60, 25, false))
    }

    @Test fun paceSpreadsGoalFrom8To22() {
        assertEquals(0, paceTarget(2100, LocalTime.of(7, 0)))
        assertEquals(0, paceTarget(2100, LocalTime.of(8, 0)))
        assertEquals(600, paceTarget(2100, LocalTime.of(12, 0)))
        assertEquals(1500, paceTarget(2100, LocalTime.of(18, 0)))
        assertEquals(2100, paceTarget(2100, LocalTime.of(22, 0)))
        assertEquals(2100, paceTarget(2100, LocalTime.of(23, 30)))
        assertEquals(1500, paceTarget(2350, LocalTime.of(17, 3))) // 1,518 → 50mL 단위
    }
}
