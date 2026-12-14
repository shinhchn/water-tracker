package com.team8.watertracker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [WaterRecord::class, DayGoal::class, AppleGrant::class, OwnedAnimal::class],
    version = 5,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun waterDao(): WaterDao
    abstract fun forestDao(): ForestDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext, AppDatabase::class.java, "water_tracker.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5).build().also { instance = it }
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

        /** v5: 시각별 알림 스위치 표 삭제 (알림 설정은 ProfileStore로 옮김) */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS alarm_setting")
            }
        }

        /** v4: 동물마다 숲/보관함 구분. 이미 산 동물은 먼저 산 30마리만 숲에, 나머지는 보관함 */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE owned_animal ADD COLUMN inForest INTEGER NOT NULL DEFAULT 1")
                db.execSQL(
                    "UPDATE owned_animal SET inForest = 0 " +
                        "WHERE id NOT IN (SELECT id FROM owned_animal ORDER BY id LIMIT $FOREST_CAPACITY)"
                )
            }
        }
    }
}
