package com.team8.watertracker.data

import android.content.Context
import androidx.room.withTransaction
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * 모든 화면은 DB를 직접 만지지 말고 이 클래스 함수만 호출하세요.
 * 필요한 함수가 없으면 신희찬(팀장)에게 요청.
 * 전부 suspend 함수 → Fragment에서는 viewLifecycleOwner.lifecycleScope.launch { ... } 안에서 호출.
 */
class WaterRepository(context: Context) {
    private val db = AppDatabase.get(context)
    private val waterDao = db.waterDao()
    private val alarmDao = db.alarmDao()

    // ---- 물 기록 ----

    /** 물 마신 기록 저장 (지금 날짜·시각으로) */
    suspend fun addRecord(amountMl: Int) {
        val now = LocalDateTime.now()
        waterDao.insert(WaterRecord(date = now.toLocalDate().toKey(), time = now.toLocalTime().toKey(), amountMl = amountMl))
    }

    /** 오늘 마신 양 합계 (mL) */
    suspend fun todayTotal(): Int = waterDao.totalOn(today())

    /** 특정 날짜의 기록 목록 (시간순). date = "2026-11-26" */
    suspend fun recordsOn(date: String): List<WaterRecord> = waterDao.recordsOn(date)

    /** 기간별 하루 합계 (from~to 포함). 기록 없는 날은 빠짐 */
    suspend fun dailyTotals(from: String, to: String): List<DailyTotal> = waterDao.dailyTotals(from, to)

    /** 되돌리기: 오늘 마지막 기록 1개 삭제. 지울 게 없으면 false */
    suspend fun undoLastToday(): Boolean {
        val last = waterDao.lastOn(today()) ?: return false
        waterDao.delete(last)
        return true
    }

    /** 지금 이어지고 있는 연속 달성 일수 (홈 🔥 배지용) */
    suspend fun currentStreak(goalMl: Int): Int =
        calcStreak(waterDao.dailyTotals("2000-01-01", today()), goalMl, LocalDate.now())

    /** 디버그용: 물 기록을 전부 지우고 가짜 기록 30일치로 바꿈 */
    suspend fun replaceWithFakeData() = db.withTransaction {
        waterDao.deleteAll()
        waterDao.insertAll(fakeRecords(LocalDate.now()))
    }

    // ---- 알림 설정 ----

    /** 알림 4개(9·12·18·22시) 설정. 처음 호출 시 전부 ON으로 생성 */
    suspend fun alarmSettings(): List<AlarmSetting> {
        alarmDao.insertIfMissing(ALARM_HOURS.map { AlarmSetting(it, enabled = true) })
        return alarmDao.getAll()
    }

    suspend fun setAlarmEnabled(hour: Int, enabled: Boolean) = alarmDao.upsert(AlarmSetting(hour, enabled))

    companion object {
        val ALARM_HOURS = listOf(9, 12, 18, 22)
        private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

        /** 날짜 → "2026-11-26" */
        fun LocalDate.toKey(): String = toString()
        /** 시각 → "14:30" */
        fun LocalTime.toKey(): String = format(TIME_FORMAT)
        fun today(): String = LocalDate.now().toKey()
    }
}
