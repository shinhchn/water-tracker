package com.team8.watertracker.data

import java.time.LocalTime
import kotlin.math.roundToInt

/** 운동한 날 목표에 더하는 양 */
const val EXERCISE_BONUS_ML = 500

/** 하루 페이스: 이 시각부터 이 시각까지 목표를 고르게 나눠 마신다고 봄 */
val PACE_START: LocalTime = LocalTime.of(8, 0)
val PACE_END: LocalTime = LocalTime.of(22, 0)

/**
 * 한국인 영양소 섭취기준(2020, 보건복지부·한국영양학회) 수분 충분섭취량 (mL, 음식 속 수분 포함).
 * shortcut: 19세 미만은 19~29세 값을 씀. 청소년 사용자를 받으려면 연령표를 더 넣을 것
 */
fun kdriWaterMl(age: Int, female: Boolean): Int = when {
    age < 30 -> if (female) 2100 else 2600
    age < 50 -> if (female) 2000 else 2500
    age < 65 -> if (female) 1900 else 2200
    else -> if (female) 1800 else 2100
}

/**
 * 하루 목표량 = (체중 × 30mL + 나이·성별 기준) ÷ 2, 50mL 단위 반올림.
 * 기준표 값은 음식 속 수분까지 포함이라 그대로 쓰면 높아서, 체중 기준과 평균을 냄
 */
fun calcGoal(weightKg: Int, age: Int, female: Boolean): Int =
    ((weightKg * 30 + kdriWaterMl(age, female)) / 2.0 / 50).roundToInt() * 50

/** 지금쯤 마셨어야 할 양: 8시 0 → 22시 목표까지 고르게 (50mL 단위). 8시 전 0, 22시 뒤 목표 전부 */
fun paceTarget(goalMl: Int, now: LocalTime): Int {
    val total = PACE_END.toSecondOfDay() - PACE_START.toSecondOfDay()
    val passed = (now.toSecondOfDay() - PACE_START.toSecondOfDay()).coerceIn(0, total)
    return (goalMl.toDouble() * passed / total / 50).roundToInt() * 50
}
