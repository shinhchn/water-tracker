package com.team8.watertracker.data

import android.content.Context
import androidx.core.content.edit
import java.time.LocalDate
import java.time.LocalTime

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

    // ---- 내 하루·알림 (프로필이 없어도 기본값으로 동작) ----

    val dayStartHour: Int get() = prefs.getInt(KEY_DAY_START, DEFAULT_DAY_START)
    val dayEndHour: Int get() = prefs.getInt(KEY_DAY_END, DEFAULT_DAY_END)

    /** 내 하루 구간. 끝은 시작보다 늦게, 같은 날 안에서 (하루 기록이 자정에 바뀜) */
    fun setDayHours(startHour: Int, endHour: Int) {
        require(startHour in 0..22 && endHour in startHour + 1..23) { "잘못된 하루 구간: $startHour~$endHour" }
        prefs.edit { putInt(KEY_DAY_START, startHour).putInt(KEY_DAY_END, endHour) }
    }

    /** 지금쯤 마셨어야 할 양 (오늘 목표를 내 하루 구간에 고르게) */
    fun paceNow(now: LocalTime = LocalTime.now()): Int = paceTarget(todayGoal(), now, dayStartHour, dayEndHour)

    /** 페이스보다 이만큼 이상 뒤처지면 알림 (BEHIND_OPTIONS 중 하나) */
    var behindMl: Int
        get() = prefs.getInt(KEY_BEHIND, DEFAULT_BEHIND_ML)
        set(value) = prefs.edit { putInt(KEY_BEHIND, value) }

    var alarmOn: Boolean
        get() = prefs.getBoolean(KEY_ALARM_ON, true)
        set(value) = prefs.edit { putBoolean(KEY_ALARM_ON, value) }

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
        const val KEY_DAY_START = "dayStartHour"
        const val KEY_DAY_END = "dayEndHour"
        const val KEY_BEHIND = "behindMl"
        const val KEY_ALARM_ON = "alarmOn"
    }
}

/** 알림 기준량 선택지. 0이나 아주 작은 값이면 확인할 때마다 알림이 와서 직접 입력 대신 고르게 함 */
val BEHIND_OPTIONS = listOf(100, 250, 500)
const val DEFAULT_BEHIND_ML = 250
