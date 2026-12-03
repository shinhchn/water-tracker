package com.team8.watertracker.data

import com.team8.watertracker.data.WaterRepository.Companion.toKey
import java.time.LocalDate

/**
 * 연속 달성 일수 (듀오링고 방식).
 * 오늘 목표를 채웠으면 오늘부터, 아직이면 어제부터 거꾸로 센다 → 아침에 0일로 끊겨 보이지 않음.
 * 달성 = 그날 합계 ≥ goalMl (홈·통계·달력 공통 기준)
 */
fun calcStreak(totals: List<DailyTotal>, goalMl: Int, today: LocalDate): Int {
    if (goalMl <= 0) return 0
    val achieved = totals.filter { it.totalMl >= goalMl }.map { it.date }.toSet()
    var day = if (today.toKey() in achieved) today else today.minusDays(1)
    var count = 0
    while (day.toKey() in achieved) {
        count++
        day = day.minusDays(1)
    }
    return count
}
