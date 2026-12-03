package com.team8.watertracker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [WaterRecord::class, AlarmSetting::class, DayGoal::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun waterDao(): WaterDao
    abstract fun alarmDao(): AlarmDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext, AppDatabase::class.java, "water_tracker.db"
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }

        /** v2: 숲용 day_goal 표 추가. 기존 물 기록·알림 설정은 그대로 유지 */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS day_goal (date TEXT NOT NULL, goalMl INTEGER NOT NULL, PRIMARY KEY(date))")
            }
        }
    }
}
