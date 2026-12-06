package com.team8.watertracker.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ForestDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var dao: ForestDao

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).build()
        dao = db.forestDao()
    }

    @After fun tearDown() = db.close()

    @Test fun sameDayGrantedOnce() = runBlocking {
        dao.insertGrants(listOf(AppleGrant("2026-12-06", AppleGrant.TREE, 3)))
        dao.insertGrants(listOf(AppleGrant("2026-12-06", AppleGrant.TREE, 4), AppleGrant("2026-12-06", AppleGrant.STREAK, 5)))
        assertEquals(8, dao.appleBalance()) // 나무 3(처음 것 유지) + 보너스 5
    }

    @Test fun rapidBuysNeverGoNegative() = runBlocking {
        dao.insertGrants(listOf(AppleGrant("2026-12-06", AppleGrant.TREE, 10)))
        // 사과 10개로 6짜리를 동시에 5번 사려고 함 → 1번만 성공
        val results = List(5) { async(Dispatchers.IO) { dao.buy(OwnedAnimal(kind = "RABBIT", boughtDate = "2026-12-06", price = 6)) } }.awaitAll()
        assertEquals(1, results.count { it != null })
        assertEquals(4, dao.appleBalance())
        assertEquals(1, dao.animals().size)
    }

    @Test fun forestHoldsAtMost30RestGoToStorage() = runBlocking {
        dao.insertGrants(listOf(AppleGrant("2026-12-06", AppleGrant.DEBUG, 1000)))
        val rabbit = OwnedAnimal(kind = "RABBIT", boughtDate = "2026-12-06", price = 6)
        val placed = List(FOREST_CAPACITY + 1) { dao.buy(rabbit) }
        assertEquals(List(FOREST_CAPACITY) { true } + false, placed) // 31번째는 보관함
        assertEquals(FOREST_CAPACITY, dao.countInForest())

        assertEquals(false, dao.move("RABBIT", toForest = true)) // 꽉 차서 못 넣음
        assertEquals(true, dao.move("RABBIT", toForest = false)) // 한 마리 빼고
        assertEquals(true, dao.move("RABBIT", toForest = true)) // 보관함에서 넣기
        assertEquals(false, dao.move("FOX", toForest = false)) // 없는 동물
        assertEquals(FOREST_CAPACITY, dao.countInForest())
        assertEquals(FOREST_CAPACITY + 1, dao.animals().size)
    }
}
