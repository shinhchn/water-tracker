package com.team8.watertracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 알림 1개. hour = 9, 12, 18, 22 */
@Entity(tableName = "alarm_setting")
data class AlarmSetting(
    @PrimaryKey val hour: Int,
    val enabled: Boolean,
)
