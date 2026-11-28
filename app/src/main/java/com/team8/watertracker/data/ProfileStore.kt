package com.team8.watertracker.data

import android.content.Context
import androidx.core.content.edit

data class Profile(
    val name: String,
    val age: Int,
    val gender: String,
    val weightKg: Int,
    val goalMl: Int,
)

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
            goalMl = prefs.getInt(KEY_GOAL, 0),
        )
    }

    fun save(profile: Profile) = prefs.edit {
        putString(KEY_NAME, profile.name)
        putInt(KEY_AGE, profile.age)
        putString(KEY_GENDER, profile.gender)
        putInt(KEY_WEIGHT, profile.weightKg)
        putInt(KEY_GOAL, profile.goalMl)
    }

    private companion object {
        const val KEY_NAME = "name"
        const val KEY_AGE = "age"
        const val KEY_GENDER = "gender"
        const val KEY_WEIGHT = "weightKg"
        const val KEY_GOAL = "goalMl"
    }
}
