package com.team8.watertracker.data

import androidx.room.Entity

/** 사과(코인) 지급 기록. (날짜, 종류)가 키 → 같은 날 같은 종류는 한 번만 지급 */
@Entity(tableName = "apple_grant", primaryKeys = ["date", "kind"])
data class AppleGrant(
    val date: String,
    val kind: String,
    val apples: Int,
) {
    companion object {
        const val TREE = "tree" // 목표 달성한 날 나무 1그루
        const val STREAK = "streak" // 7일 연속째 보너스
        const val DEBUG = "debug" // 디버그 빌드 "사과 100개 받기" (date에 시각까지 넣어 여러 번 가능)
    }
}
