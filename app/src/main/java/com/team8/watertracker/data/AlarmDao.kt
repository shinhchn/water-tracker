package com.team8.watertracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarm_setting ORDER BY hour")
    suspend fun getAll(): List<AlarmSetting>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfMissing(settings: List<AlarmSetting>)

    @Upsert
    suspend fun upsert(setting: AlarmSetting)
}
