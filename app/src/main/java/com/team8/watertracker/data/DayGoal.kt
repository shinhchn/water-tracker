package com.team8.watertracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 그날의 목표량 기록 → 나중에 체중(목표)을 바꿔도 지난날 숲의 나무가 안 바뀜 */
@Entity(tableName = "day_goal")
data class DayGoal(
    @PrimaryKey val date: String,
    val goalMl: Int,
)
