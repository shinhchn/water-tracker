package com.team8.watertracker.data

import com.team8.watertracker.data.WaterRepository.Companion.toKey
import java.time.LocalDate

/**
 * 연속 달성 일수 (듀오링고 방식).
 * 오늘 목표를 채웠으면 오늘부터, 아직이면 어제부터 거꾸로 센다 → 아침에 0일로 끊겨 보이지 않음.
 * 달성 기준은 DayResult.achieved (홈·통계·숲 공통)
 */
fun calcStreak(results: List<DayResult>, today: LocalDate): Int {
    val achieved = results.filter { it.achieved }.map { it.date }.toSet()
    var day = if (today.toKey() in achieved) today else today.minusDays(1)
    var count = 0
    while (day.toKey() in achieved) {
        count++
        day = day.minusDays(1)
    }
    return count
}
