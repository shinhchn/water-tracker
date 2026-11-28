package com.team8.watertracker.data

import com.team8.watertracker.data.WaterRepository.Companion.toKey
import java.time.LocalDate
import java.time.LocalTime
import kotlin.random.Random

/**
 * 디버그용 가짜 기록: 오늘 포함 최근 30일.
 * 시드 고정이라 누가 만들어도 같은 데이터 → 팀원끼리 그래프·달력 결과 비교 가능.
 * 대략 10% 기록 없는 날, 30% 적게 마신 날(600~1200mL), 60% 많이 마신 날(2000~2600mL)
 */
fun fakeRecords(today: LocalDate, random: Random = Random(8)): List<WaterRecord> =
    (29 downTo 0).flatMap { daysAgo ->
        val date = today.minusDays(daysAgo.toLong()).toKey()
        val count = when (random.nextInt(10)) {
            0 -> 0
            in 1..3 -> random.nextInt(3, 7)
            else -> random.nextInt(10, 14)
        }
        List(count) { LocalTime.of(random.nextInt(7, 23), random.nextInt(60)) }
            .sorted()
            .map { WaterRecord(date = date, time = it.toKey(), amountMl = listOf(100, 200, 300).random(random)) }
    }
