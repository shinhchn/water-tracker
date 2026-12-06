package com.team8.watertracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

/** 내 숲·상점: 사과 지급과 산 동물 */
@Dao
abstract class ForestDao {
    /** 이미 받은 (날짜, 종류)는 건너뜀 → 몇 번을 정산해도 중복 지급 없음 */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertGrants(grants: List<AppleGrant>)

    @Query("SELECT * FROM apple_grant WHERE date = :date")
    abstract suspend fun grantsOn(date: String): List<AppleGrant>

    /** 지금 사과 수 = 받은 사과 합계 - 동물 사는 데 쓴 사과 합계 (따로 저장 안 함) */
    @Query("SELECT (SELECT COALESCE(SUM(apples), 0) FROM apple_grant) - (SELECT COALESCE(SUM(price), 0) FROM owned_animal)")
    abstract suspend fun appleBalance(): Int

    @Query("SELECT * FROM owned_animal ORDER BY id")
    abstract suspend fun animals(): List<OwnedAnimal>

    @Insert
    abstract suspend fun insertAnimal(animal: OwnedAnimal)

    /** 사과 확인 → 저장을 한 트랜잭션으로: 빠르게 연달아 사도 사과가 음수가 안 됨. 모자라면 false */
    @Transaction
    open suspend fun buy(animal: OwnedAnimal): Boolean {
        if (appleBalance() < animal.price) return false
        insertAnimal(animal)
        return true
    }

    @Query("DELETE FROM apple_grant")
    abstract suspend fun deleteAllGrants()

    @Query("DELETE FROM owned_animal")
    abstract suspend fun deleteAllAnimals()
}
