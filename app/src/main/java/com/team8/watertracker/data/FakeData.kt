package com.team8.watertracker.data

import com.team8.watertracker.data.WaterRepository.Companion.toKey
import java.time.LocalDate
import java.time.LocalTime
import kotlin.random.Random

/**
 * 디버그용 가짜 기록: 오늘 포함 최근 30일.
 * 시드 고정이라 누가 만들어도 같은 데이터 → 팀원끼리 그래프·달력 결과 비교 가능.
 * 날마다 대략 10% 기록 없음 / 30% 기록 3~6번 / 60% 기록 12~15번. 한 번에 100·200·300mL 중 하나
 * (그래서 적게 마신 날은 보통 600~1200mL, 많이 마신 날은 보통 2400~3000mL 안팎 → 목표 2,350mL(70kg 20대 남)면 대부분 달성)
 */
fun fakeRecords(today: LocalDate, random: Random = Random(8)): List<WaterRecord> =
    (29 downTo 0).flatMap { daysAgo ->
        val date = today.minusDays(daysAgo.toLong()).toKey()
        val count = when (random.nextInt(10)) {
            0 -> 0
            in 1..3 -> random.nextInt(3, 7)
            else -> random.nextInt(12, 16)
        }
        List(count) { LocalTime.of(random.nextInt(7, 23), random.nextInt(60)) }
            .sorted()
            .map { WaterRecord(date = date, time = it.toKey(), amountMl = listOf(100, 200, 300).random(random)) }
    }
