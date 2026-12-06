package com.team8.watertracker

import com.team8.watertracker.SettingsFragment.Companion.WEIGHT_RANGE
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 프로필 입력 범위 (조연수). 목표량 계산은 data/GoalTest */
class ProfileGoalTest {

    @Test fun weightRangeIs20To200() {
        assertTrue(20 in WEIGHT_RANGE)
        assertTrue(200 in WEIGHT_RANGE)
        assertFalse(19 in WEIGHT_RANGE)
        assertFalse(201 in WEIGHT_RANGE)
    }
}
