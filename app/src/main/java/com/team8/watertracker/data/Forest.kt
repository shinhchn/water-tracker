package com.team8.watertracker.data

import com.team8.watertracker.data.WaterRepository.Companion.toKey
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** 하루 결과. 달성(= 숲에 나무 한 그루) = 그날 합계 ≥ 그날 목표 */
data class DayResult(val date: String, val totalMl: Int, val goalMl: Int) {
    val achieved get() = goalMl > 0 && totalMl >= goalMl
}

/**
 * 그날 목표 정하기: 오늘은 지금 프로필 목표, 지난날은 저장된 목표(없으면 지금 목표).
 * → 오늘은 지금 목표를 따르고, 하루가 끝나면 고정
 */
fun toDayResults(totals: List<DailyTotal>, savedGoals: List<DayGoal>, currentGoal: Int, today: String): List<DayResult> {
    val goals = savedGoals.associate { it.date to it.goalMl }
    return totals.map {
        DayResult(it.date, it.totalMl, if (it.date == today) currentGoal else goals[it.date] ?: currentGoal)
    }
}

enum class Celebration { FOREST_COMPLETE, PERFECT_WEEK, SMALL_FOREST, PLANTED }

/** 이번 기록으로 오늘 목표를 막 넘었고, 오늘 아직 축하 안 했으면 축하 (되돌렸다 다시 채워도 하루 한 번) */
fun shouldCelebrate(beforeMl: Int, addedMl: Int, goalMl: Int, lastCelebrated: String?, today: String): Boolean =
    goalMl > 0 && beforeMl < goalMl && beforeMl + addedMl >= goalMl && lastCelebrated != today

/** 오늘 목표를 막 채웠을 때 띄울 축하 (해당하는 것 중 가장 큰 것 하나) */
fun celebrationFor(results: List<DayResult>, today: LocalDate): Celebration {
    val achieved = results.filter { it.achieved }.map { it.date }.toSet()
    fun allAchieved(from: LocalDate) =
        generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(today) }.all { it.toKey() in achieved }
    val streak = calcStreak(results, today)
    return when {
        today == YearMonth.from(today).atEndOfMonth() && allAchieved(today.withDayOfMonth(1)) -> Celebration.FOREST_COMPLETE
        today.dayOfWeek == DayOfWeek.SUNDAY && allAchieved(today.minusDays(6)) -> Celebration.PERFECT_WEEK
        streak > 0 && streak % 7 == 0 -> Celebration.SMALL_FOREST
        else -> Celebration.PLANTED
    }
}
