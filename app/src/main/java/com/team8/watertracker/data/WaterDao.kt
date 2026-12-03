package com.team8.watertracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface WaterDao {
    @Insert
    suspend fun insert(record: WaterRecord): Long

    @Insert
    suspend fun insertAll(records: List<WaterRecord>)

    @Delete
    suspend fun delete(record: WaterRecord)

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water_record WHERE date = :date")
    suspend fun totalOn(date: String): Int

    @Query("SELECT * FROM water_record WHERE date = :date ORDER BY time, id")
    suspend fun recordsOn(date: String): List<WaterRecord>

    @Query("SELECT * FROM water_record WHERE date = :date ORDER BY id DESC LIMIT 1")
    suspend fun lastOn(date: String): WaterRecord?

    // 기록이 없는 날은 결과에 안 나옴 → 달력에서 빈칸으로 처리
    @Query(
        "SELECT date, SUM(amountMl) AS totalMl FROM water_record " +
            "WHERE date BETWEEN :from AND :to GROUP BY date ORDER BY date"
    )
    suspend fun dailyTotals(from: String, to: String): List<DailyTotal>

    @Query("DELETE FROM water_record")
    suspend fun deleteAll()

    // ---- 그날 목표 (숲) ----
    @Upsert
    suspend fun upsertGoal(goal: DayGoal)

    @Query("SELECT * FROM day_goal WHERE date BETWEEN :from AND :to")
    suspend fun goalsBetween(from: String, to: String): List<DayGoal>

    @Query("DELETE FROM day_goal")
    suspend fun deleteAllGoals()
}
