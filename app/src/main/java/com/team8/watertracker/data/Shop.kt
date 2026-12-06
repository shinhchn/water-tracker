package com.team8.watertracker.data

import java.time.LocalDate
import kotlin.random.Random

/**
 * 상점 동물. DB에는 name(RABBIT 등)으로 저장 → 이름을 바꾸면 이미 산 동물이 사라지니 바꾸지 말 것.
 * facesRight: 이모지가 오른쪽을 봄 (걷는 방향 맞춰 뒤집을 때). shortcut: 구글(Noto) 이모지 기준, 삼성 폰은 몇몇이 반대일 수 있음
 */
enum class Animal(val emoji: String, val label: String, val price: Int, val facesRight: Boolean = false) {
    RABBIT("🐰", "토끼", 6),
    SQUIRREL("🐿️", "다람쥐", 6),
    SPARROW("🐦", "참새", 6, facesRight = true),
    TURTLE("🐢", "거북이", 6, facesRight = true),
    FOX("🦊", "여우", 15),
    DEER("🦌", "사슴", 15),
    OWL("🦉", "부엉이", 15),
    HEDGEHOG("🦔", "고슴도치", 15),
    BEAR("🐻", "곰", 30),
    PANDA("🐼", "판다", 45);

    /** "여우를", "사슴을" (받침 있으면 을) */
    val labelWithObject get() = label + if ((label.last() - '가') % 28 != 0) "을" else "를"
}

/** 한 번에 숲에 둘 수 있는 동물 수. 나머지는 보관함 */
const val FOREST_CAPACITY = 30

/** 가진 동물 한 마리 (숲에 있는지, 보관함에 있는지) */
data class Pet(val animal: Animal, val inForest: Boolean)

const val TREE_APPLES = 3
const val STREAK_BONUS_DAYS = 7
const val STREAK_BONUS_APPLES = 5

/** 나무 1그루당 사과 2~4개 (3 ± 1). 날짜가 시드라 몇 번을 다시 계산해도 그날은 항상 같은 개수 */
fun applesForDay(date: LocalDate): Int = TREE_APPLES + Random(date.toEpochDay()).nextInt(-1, 2)

/**
 * 지금까지 받아야 할 사과 전부: 달성한 날마다 나무 사과 + 연속 7·14·21…일째 보너스.
 * 달성·연속은 홈·통계와 같은 DayResult.achieved, calcStreak 기준. DB엔 이미 받은 건 건너뛰고 넣음
 */
fun appleGrants(results: List<DayResult>): List<AppleGrant> =
    results.filter { it.achieved }.flatMap { result ->
        val day = LocalDate.parse(result.date)
        listOfNotNull(
            AppleGrant(result.date, AppleGrant.TREE, applesForDay(day)),
            AppleGrant(result.date, AppleGrant.STREAK, STREAK_BONUS_APPLES)
                .takeIf { calcStreak(results, day) % STREAK_BONUS_DAYS == 0 },
        )
    }

/** 사과가 몇 개 더 있어야 살 수 있는지. 0이면 살 수 있음 */
fun applesShort(balance: Int, price: Int): Int = (price - balance).coerceAtLeast(0)
