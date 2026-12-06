package com.team8.watertracker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [WaterRecord::class, AlarmSetting::class, DayGoal::class, AppleGrant::class, OwnedAnimal::class],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun waterDao(): WaterDao
    abstract fun alarmDao(): AlarmDao
    abstract fun forestDao(): ForestDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext, AppDatabase::class.java, "water_tracker.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { instance = it }
            }

        /** v2: 숲용 day_goal 표 추가. 기존 물 기록·알림 설정은 그대로 유지 */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS day_goal (date TEXT NOT NULL, goalMl INTEGER NOT NULL, PRIMARY KEY(date))")
            }
        }

        /** v3: 내 숲·상점용 사과 지급 기록, 산 동물 표 추가. 기존 표는 그대로 */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS apple_grant (date TEXT NOT NULL, kind TEXT NOT NULL, apples INTEGER NOT NULL, " +
                        "PRIMARY KEY(date, kind))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS owned_animal (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "kind TEXT NOT NULL, boughtDate TEXT NOT NULL, price INTEGER NOT NULL)"
                )
            }
        }
    }
}
