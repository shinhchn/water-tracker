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
        fun pace(goal: Int, h: Int, m: Int = 0) = paceTarget(goal, LocalTime.of(h, m), 8, 22)
        assertEquals(0, pace(2100, 7))
        assertEquals(0, pace(2100, 8))
        assertEquals(600, pace(2100, 12))
        assertEquals(1500, pace(2100, 18))
        assertEquals(2100, pace(2100, 22))
        assertEquals(2100, pace(2100, 23, 30))
        assertEquals(1500, pace(2350, 17, 3)) // 1,518 → 50mL 단위
    }

    @Test fun paceFollowsMyDay() {
        // 10~20시: 10시간에 2,000mL → 시간당 200mL
        assertEquals(0, paceTarget(2000, LocalTime.of(9, 0), 10, 20))
        assertEquals(400, paceTarget(2000, LocalTime.of(12, 0), 10, 20))
        assertEquals(2000, paceTarget(2000, LocalTime.of(21, 0), 10, 20))
    }
}
