package com.team8.watertracker.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ShopTest {
    private val start = LocalDate.of(2026, 12, 1)
    private fun day(offset: Int, ml: Int = 2000) = DayResult(start.plusDays(offset.toLong()).toString(), ml, 2000)
    private fun bonusDays(grants: List<AppleGrant>) = grants.filter { it.kind == AppleGrant.STREAK }.map { it.date }

    @Test fun applesPerDayAre2To4AndSameEveryTime() {
        val days = (0 until 1000).map { start.plusDays(it.toLong()) }
        val apples = days.map { applesForDay(it) }
        assertTrue(apples.all { it in 2..4 })
        assertEquals(setOf(2, 3, 4), apples.toSet()) // 세 값이 다 나옴 (늘 3개만 주지 않음)
        assertEquals(apples, days.map { applesForDay(it) })
    }

    @Test fun treeApplesOnlyForAchievedDays() {
        val grants = appleGrants(listOf(day(0), day(1, ml = 1999), day(3)))
        assertEquals(listOf(day(0).date, day(3).date), grants.filter { it.kind == AppleGrant.TREE }.map { it.date })
        assertEquals(applesForDay(start), grants.first().apples)
    }

    @Test fun streakBonusOnEvery7thDay() {
        val grants = appleGrants((0 until 15).map { day(it) })
        assertEquals(listOf(day(6).date, day(13).date), bonusDays(grants))
        assertTrue(grants.filter { it.kind == AppleGrant.STREAK }.all { it.apples == STREAK_BONUS_APPLES })
    }

    @Test fun streakBonusCountsAgainAfterBreak() {
        // 6일 연속 → 하루 못 채움 → 7일 연속: 두 번째 묶음의 7일째에만 보너스
        val results = (0 until 6).map { day(it) } + day(6, ml = 100) + (7 until 14).map { day(it) }
        assertEquals(listOf(day(13).date), bonusDays(appleGrants(results)))
    }

    @Test fun cannotBuyWithoutEnoughApples() {
        assertEquals(0, applesShort(balance = 15, price = 15))
        assertEquals(0, applesShort(balance = 20, price = 6))
        assertEquals(3, applesShort(balance = 12, price = 15))
        assertEquals(45, applesShort(balance = 0, price = 45))
    }

    @Test fun objectParticleFollowsLastSyllable() {
        assertEquals("여우를", Animal.FOX.labelWithObject)
        assertEquals("사슴을", Animal.DEER.labelWithObject)
        assertEquals("곰을", Animal.BEAR.labelWithObject)
    }
}
