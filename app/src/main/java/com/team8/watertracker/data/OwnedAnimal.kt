package com.team8.watertracker.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** 상점에서 산 동물 한 마리. 같은 동물을 여러 마리 살 수 있어서 한 줄 = 한 마리. kind = Animal.name, inForest = 숲(최대 30)인지 보관함인지 */
@Entity(tableName = "owned_animal")
data class OwnedAnimal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val boughtDate: String,
    val price: Int,
    @ColumnInfo(defaultValue = "1") val inForest: Boolean = true,
)
