package com.team8.watertracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 마신 기록 1건. date = "2026-11-26", time = "14:30" */
@Entity(tableName = "water_record")
data class WaterRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val time: String,
    val amountMl: Int,
)

/** 하루 합계 (통계·달력용). 달성 여부 = totalMl >= goalMl */
data class DailyTotal(
    val date: String,
    val totalMl: Int,
)
