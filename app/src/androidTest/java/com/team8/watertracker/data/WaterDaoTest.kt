package com.team8.watertracker.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WaterDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var dao: WaterDao

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).build()
        dao = db.waterDao()
    }

    @After fun tearDown() = db.close()

    @Test fun totalsAndUndo() = runBlocking {
        dao.insert(WaterRecord(date = "2026-11-25", time = "09:00", amountMl = 200))
        dao.insert(WaterRecord(date = "2026-11-27", time = "08:00", amountMl = 100))
        dao.insert(WaterRecord(date = "2026-11-27", time = "12:30", amountMl = 50))

        assertEquals(150, dao.totalOn("2026-11-27"))
        assertEquals(0, dao.totalOn("2026-11-26"))
        // 기록 없는 11/26은 빠짐, 범위 밖 11/25도 빠짐
        assertEquals(listOf(DailyTotal("2026-11-27", 150)), dao.dailyTotals("2026-11-26", "2026-11-30"))

        dao.delete(dao.lastOn("2026-11-27")!!)
        assertEquals(listOf(100), dao.recordsOn("2026-11-27").map { it.amountMl })
        dao.delete(dao.lastOn("2026-11-27")!!)
        assertNull(dao.lastOn("2026-11-27"))
    }
}
