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
    private val forestDao = db.forestDao()
    private val profiles = ProfileStore(context)

    // ---- 물 기록 ----

    /** 물 마신 기록 저장 (지금 날짜·시각으로) */
    suspend fun addRecord(amountMl: Int) {
        val now = LocalDateTime.now()
        waterDao.insert(WaterRecord(date = now.toLocalDate().toKey(), time = now.toLocalTime().toKey(), amountMl = amountMl))
        saveTodayGoal()
    }

    /** 오늘 목표를 그날 목표로 저장 (물 기록·프로필 저장 때). 하루가 지나면 그 값으로 고정 */
    suspend fun saveTodayGoal() {
        val goal = currentGoal()
        if (goal > 0) waterDao.upsertGoal(DayGoal(today(), goal))
    }

    /** 기간별 하루 결과 (합계·그날 목표·달성 여부). 기록 없는 날은 빠짐. 숲·연속·통계 공통 기준 */
    suspend fun dayResults(from: String, to: String): List<DayResult> =
        toDayResults(waterDao.dailyTotals(from, to), waterDao.goalsBetween(from, to), currentGoal(), today())

    /** 오늘 마신 양 합계 (mL) */
    suspend fun todayTotal(): Int = waterDao.totalOn(today())

    /** 특정 날짜의 기록 목록 (시간순). date = "2026-11-26" */
    suspend fun recordsOn(date: String): List<WaterRecord> = waterDao.recordsOn(date)

    /** 되돌리기: 오늘 마지막 기록 1개 삭제. 지울 게 없으면 false */
    suspend fun undoLastToday(): Boolean {
        val last = waterDao.lastOn(today()) ?: return false
        waterDao.delete(last)
        return true
    }

    /** 지금 이어지고 있는 연속 달성 일수 (홈 🔥 배지, 숲 화면) */
    suspend fun currentStreak(): Int = calcStreak(dayResults(ALL_FROM, today()), LocalDate.now())

    /** 오늘 목표를 막 채웠을 때 띄울 축하 종류 */
    suspend fun celebration(): Celebration = celebrationFor(dayResults(ALL_FROM, today()), LocalDate.now())

    /** 디버그용: 물 기록을 전부 지우고 가짜 기록 30일치로 바꿈 */
    suspend fun replaceWithFakeData() = db.withTransaction {
        waterDao.deleteAll()
        waterDao.deleteAllGoals() // 가짜 기록은 지금 목표로 판정
        forestDao.deleteAllGrants() // 사과·동물도 처음부터: 다음 정산 때 가짜 기록 기준으로 다시 받음
        forestDao.deleteAllAnimals()
        waterDao.insertAll(fakeRecords(LocalDate.now()))
    }

    private fun currentGoal() = profiles.todayGoal()

    // ---- 내 숲·상점 (사과·동물) ----

    /** 목표 달성한 날마다 사과 지급. 이미 받은 날은 건너뜀 → 업데이트 전 달성한 날도 처음 한 번만 정산 */
    suspend fun settleApples() = forestDao.insertGrants(appleGrants(dayResults(ALL_FROM, today())))

    /** 그날 받은 사과 (축하 창에 "사과 +3") */
    suspend fun applesOn(date: String): List<AppleGrant> = forestDao.grantsOn(date)

    suspend fun appleBalance(): Int = forestDao.appleBalance()

    /** 가진 동물 전부 (같은 동물 여러 마리면 여러 번, 숲/보관함 표시), 산 순서 */
    suspend fun ownedAnimals(): List<Pet> = forestDao.animals().mapNotNull { owned ->
        Animal.entries.find { it.name == owned.kind }?.let { Pet(it, owned.inForest) }
    }

    /** 사과가 모자라면 null, 샀으면 숲에 들어갔는지 (false = 숲이 꽉 차서 보관함으로) */
    suspend fun buyAnimal(animal: Animal): Boolean? =
        forestDao.buy(OwnedAnimal(kind = animal.name, boughtDate = today(), price = animal.price))

    /** 보관함 ↔ 숲 한 마리 옮기기. 숲이 꽉 찼거나 옮길 동물이 없으면 false */
    suspend fun moveAnimal(animal: Animal, toForest: Boolean): Boolean = forestDao.move(animal.name, toForest)

    /** 디버그용 (발표 시연): 사과 100개 */
    suspend fun addDebugApples() =
        forestDao.insertGrants(listOf(AppleGrant(LocalDateTime.now().toString(), AppleGrant.DEBUG, 100)))

    // ---- 알림 설정 ----

    /** 알림 4개(9·12·18·22시) 설정. 처음 호출 시 전부 ON으로 생성 */
    suspend fun alarmSettings(): List<AlarmSetting> {
        alarmDao.insertIfMissing(ALARM_HOURS.map { AlarmSetting(it, enabled = true) })
        return alarmDao.getAll()
    }

    suspend fun setAlarmEnabled(hour: Int, enabled: Boolean) = alarmDao.upsert(AlarmSetting(hour, enabled))

    companion object {
        val ALARM_HOURS = listOf(9, 12, 18, 22)
        const val ALL_FROM = "2000-01-01" // 전체 기간 조회 시작
        private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

        /** 날짜 → "2026-11-26" */
        fun LocalDate.toKey(): String = toString()
        /** 시각 → "14:30" */
        fun LocalTime.toKey(): String = format(TIME_FORMAT)
        fun today(): String = LocalDate.now().toKey()
    }
}
