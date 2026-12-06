package com.team8.watertracker.data

import android.content.Context
import androidx.core.content.edit
import java.time.LocalDate

data class Profile(
    val name: String,
    val age: Int,
    val gender: String,
    val weightKg: Int,
    val goalMl: Int,
) {
    companion object {
        const val MALE = "남"
        const val FEMALE = "여"
    }
}

/** 프로필은 SharedPreferences에 저장. 저장된 적 없으면 load() == null (최초 실행) */
class ProfileStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("profile", Context.MODE_PRIVATE)

    fun hasProfile(): Boolean = prefs.contains(KEY_NAME)

    fun load(): Profile? {
        if (!hasProfile()) return null
        return Profile(
            name = prefs.getString(KEY_NAME, "")!!,
            age = prefs.getInt(KEY_AGE, 0),
            gender = prefs.getString(KEY_GENDER, "")!!,
            weightKg = prefs.getInt(KEY_WEIGHT, 0),
            // 저장된 값 대신 매번 계산 → 공식이 바뀌어도 기존 프로필에 바로 반영 (지난 숲은 day_goal로 고정)
            goalMl = calcGoal(prefs.getInt(KEY_WEIGHT, 0), prefs.getInt(KEY_AGE, 0), prefs.getString(KEY_GENDER, "") == Profile.FEMALE),
        )
    }

    /** 오늘 운동했다고 눌렀는지 (날짜로 저장 → 다음 날엔 저절로 꺼짐) */
    fun exercisedToday(): Boolean = prefs.getString(KEY_EXERCISE_DATE, null) == LocalDate.now().toString()

    fun setExercisedToday(on: Boolean) = prefs.edit {
        if (on) putString(KEY_EXERCISE_DATE, LocalDate.now().toString()) else remove(KEY_EXERCISE_DATE)
    }

    /** 오늘 목표 = 프로필 목표 + 운동한 날 500mL. 프로필 없으면 0. 오늘 목표가 필요한 곳은 모두 이걸 씀 */
    fun todayGoal(): Int {
        val base = load()?.goalMl ?: return 0
        return base + if (exercisedToday()) EXERCISE_BONUS_ML else 0
    }

    fun save(profile: Profile) = prefs.edit {
        putString(KEY_NAME, profile.name)
        putInt(KEY_AGE, profile.age)
        putString(KEY_GENDER, profile.gender)
        putInt(KEY_WEIGHT, profile.weightKg)
        remove(KEY_GOAL) // 예전 버전이 저장하던 값. 이제 load()가 계산
    }

    private companion object {
        const val KEY_NAME = "name"
        const val KEY_AGE = "age"
        const val KEY_GENDER = "gender"
        const val KEY_WEIGHT = "weightKg"
        const val KEY_GOAL = "goalMl"
        const val KEY_EXERCISE_DATE = "exerciseDate"
    }
}
