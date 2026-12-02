package com.team8.watertracker

import com.team8.watertracker.SettingsFragment.Companion.WEIGHT_RANGE
import com.team8.watertracker.SettingsFragment.Companion.calcGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 프로필 목표량 계산 (조연수): 목표량 = 체중(kg) × 30mL */
class ProfileGoalTest {

    @Test fun goalIsWeightTimes30() {
        assertEquals(1800, calcGoal(60))
        assertEquals(2100, calcGoal(70))
        assertEquals(1500, calcGoal(50))
    }

    @Test fun goalAtWeightRangeEnds() {
        assertEquals(600, calcGoal(20))
        assertEquals(6000, calcGoal(200))
    }

    @Test fun heavierMeansMoreGoal() {
        assertTrue(calcGoal(61) > calcGoal(60))
    }

    @Test fun weightRangeIs20To200() {
        assertTrue(20 in WEIGHT_RANGE)
        assertTrue(200 in WEIGHT_RANGE)
        assertFalse(19 in WEIGHT_RANGE)
        assertFalse(201 in WEIGHT_RANGE)
    }
}
