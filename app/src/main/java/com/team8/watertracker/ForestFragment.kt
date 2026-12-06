package com.team8.watertracker

import android.os.Bundle
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.team8.watertracker.data.FOREST_CAPACITY
import com.team8.watertracker.data.WaterRepository
import com.team8.watertracker.data.WaterRepository.Companion.ALL_FROM
import com.team8.watertracker.data.WaterRepository.Companion.today
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.time.LocalDate
import kotlin.coroutines.resume
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** 내 숲: 목표 달성한 날마다 자란 나무 + 상점에서 데려온 동물이 돌아다님 */
class ForestFragment : Fragment(R.layout.fragment_forest) {

    /** 화면에 보이는 동안만 살아 있는 범위. 다른 탭·앱 내리기 → 취소돼서 동물이 멈춤(배터리) */
    private var shownScope: CoroutineScope? = null
    private val walks = HashMap<View, Job>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                shownScope = this
                render(view)
            }
        }
    }

    private suspend fun CoroutineScope.render(root: View) {
        val repository = WaterRepository(requireContext())
        repository.settleApples() // 업데이트 전 달성한 날 포함, 아직 못 받은 사과 받기
        val trees = repository.dayResults(ALL_FROM, today()).filter { it.achieved }.map { it.date }
        val pets = repository.ownedAnimals()
        root.findViewById<TextView>(R.id.tvForestStats).text =
            getString(R.string.forest_stats, repository.appleBalance(), repository.currentStreak(), trees.size)

        val walkers = pets.filter { it.inForest }.map { it.animal } // 숲에 넣어 둔 동물만 (최대 30, 나머지는 보관함)
        val stored = pets.size - walkers.size
        root.findViewById<TextView>(R.id.tvForestFamily).text = when {
            pets.isEmpty() -> getString(R.string.forest_no_animals)
            stored > 0 -> getString(R.string.forest_family_stored, walkers.size, FOREST_CAPACITY, stored)
            else -> getString(R.string.forest_family, walkers.size, FOREST_CAPACITY)
        }
        root.findViewById<View>(R.id.btnForestMembers).apply {
            isVisible = pets.isNotEmpty()
            setOnClickListener { showMembers(root) }
        }
        root.findViewById<View>(R.id.tvForestEmpty).isVisible = trees.isEmpty()

        val area = root.findViewById<FrameLayout>(R.id.forestArea)
        area.contentDescription = getString(R.string.forest_area_content, trees.size, walkers.size)
        suspendCancellableCoroutine { cont -> area.doOnLayout { cont.resume(Unit) } } // 숲 크기를 알아야 배치 가능
        area.removeAllViews()
        walks.values.forEach { it.cancel() } // 다시 그릴 때 이전 동물 걷기 멈춤
        walks.clear()
        plantTrees(area, trees)
        walkers.forEach { animal ->
            val size = dp(ANIMAL_DP).toInt()
            val critter = TextView(requireContext()).apply {
                text = animal.emoji
                textSize = 32f
                gravity = android.view.Gravity.CENTER
                contentDescription = animal.label
                layoutParams = FrameLayout.LayoutParams(size, size)
                setLayerType(View.LAYER_TYPE_HARDWARE, null) // 이모지를 한 번만 그려 두고 옮기기만 함 (30마리여도 가볍게)
                translationX = Random.nextFloat() * (area.width - size).coerceAtLeast(0)
                translationY = groundTop(area) + Random.nextFloat() * (area.height - size - groundTop(area)).coerceAtLeast(0f)
                translationZ = depthZ(translationY + size, area)
                setOnClickListener { greet(this, area, animal.facesRight) }
            }
            area.addView(critter)
            walks[critter] = launch { wander(critter, area, animal.facesRight) }
        }
    }

    /**
     * 나무는 날짜를 시드로 자리를 정함 → 다시 와도 같은 자리, 새 나무만 늘어남.
     * 위(멀리)일수록 작게, 아래(가까이) 나무·동물이 앞에 그려짐.
     * shortcut: 최근 MAX_TREES그루만 그림(뷰 개수 제한). 몇 달 넘게 쓰면 크기를 줄이거나 직접 그리는 View로
     */
    private fun plantTrees(area: FrameLayout, trees: List<String>) {
        val size = dp(TREE_DP)
        val top = groundTop(area) - size / 2
        val range = (area.height - size - top).coerceAtLeast(1f)
        trees.takeLast(MAX_TREES).forEach { date ->
            val random = Random(LocalDate.parse(date).toEpochDay())
            val x = random.nextFloat() * (area.width - size).coerceAtLeast(0f)
            val y = top + random.nextFloat() * range
            val depth = 0.6f + 0.4f * (y - top) / range
            area.addView(ImageView(requireContext()).apply {
                setImageDrawable(ContextCompat.getDrawable(context, R.drawable.tree_4))
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                layoutParams = FrameLayout.LayoutParams(size.toInt(), size.toInt())
                translationX = x
                translationY = y
                pivotY = size // 밑동 기준으로 줄임
                scaleX = depth
                scaleY = depth
                translationZ = depthZ(y + size, area)
            })
        }
    }

    /** 랜덤한 방향으로 조금 걷고 → 잠깐 쉬고를 반복. 숲 밖으로는 안 나감 */
    private suspend fun wander(critter: View, area: View, facesRight: Boolean) {
        val size = critter.layoutParams.width
        try {
            while (true) {
                delay(Random.nextLong(REST_MIN_MS, REST_MAX_MS))
                val angle = Random.nextDouble(0.0, 2 * Math.PI)
                val step = dp(Random.nextInt(STEP_MIN_DP, STEP_MAX_DP))
                val x = (critter.translationX + step * cos(angle).toFloat()).coerceIn(0f, (area.width - size).coerceAtLeast(0).toFloat())
                val y = (critter.translationY + step * sin(angle).toFloat())
                    .coerceIn(groundTop(area), (area.height - size).toFloat().coerceAtLeast(groundTop(area)))
                val dx = x - critter.translationX
                if (dx != 0f) critter.scaleX = if ((dx > 0) != facesRight) -1f else 1f // 가는 쪽을 보게 뒤집기
                val ms = (hypot(dx, y - critter.translationY) / dp(WALK_DP_PER_SEC) * 1000).toLong()
                critter.animate().translationX(x).translationY(y).translationZ(depthZ(y + size, area))
                    .setDuration(ms).setInterpolator(LinearInterpolator())
                delay(ms)
            }
        } finally {
            critter.animate().cancel()
        }
    }

    /** 누르면 걷던 걸 멈추고 깡충 + 말풍선, 그다음 다시 걷기 */
    private fun greet(critter: TextView, area: FrameLayout, facesRight: Boolean) {
        val scope = shownScope ?: return
        val previous = walks[critter]
        walks[critter] = scope.launch {
            previous?.cancelAndJoin() // 이전 걷기·인사 정리(애니메이션 취소, 말풍선 제거)가 끝난 뒤 시작
            val hop = dp(HOP_DP)
            val bubble = TextView(requireContext()).apply {
                text = resources.getStringArray(R.array.forest_animal_lines).random()
                setBackgroundResource(R.drawable.bubble_bg)
                setTextColor(ContextCompat.getColor(context, R.color.text_primary))
                textSize = 13f
                setPadding(dp(10).toInt(), dp(6).toInt(), dp(10).toInt(), dp(6).toInt())
                visibility = View.INVISIBLE // 크기를 잰 뒤 동물 머리 위에 놓고 보여 줌
                translationZ = BUBBLE_Z
            }
            area.addView(bubble, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
            bubble.doOnLayout {
                it.translationX = (critter.translationX + critter.width / 2f - it.width / 2f)
                    .coerceIn(0f, (area.width - it.width).coerceAtLeast(0).toFloat())
                it.translationY = (critter.translationY - hop - it.height).coerceAtLeast(0f)
                it.visibility = View.VISIBLE
            }
            try {
                critter.animate().translationYBy(-hop).setDuration(HOP_MS).setInterpolator(DecelerateInterpolator())
                delay(HOP_MS)
                critter.animate().translationYBy(hop).setDuration(HOP_MS).setInterpolator(AccelerateInterpolator())
                delay(HOP_MS + BUBBLE_MS)
            } finally {
                area.removeView(bubble)
            }
            wander(critter, area, facesRight)
        }
    }

    /** 그리는 순서: 발끝이 아래(가까이)일수록 앞. 0~1이라 그림자는 안 생김 */
    private fun depthZ(bottom: Float, area: View) = bottom / area.height.coerceAtLeast(1)

    /** 숲 식구 바꾸기: 동물 종류마다 숲 ↔ 보관함으로 한 마리씩 빼고 넣음. 닫으면 숲을 다시 그림 */
    private fun showMembers(root: View) {
        val content = layoutInflater.inflate(R.layout.dialog_forest_members, null)
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.members_title)
            .setView(content)
            .setPositiveButton(R.string.members_done, null)
            .setOnDismissListener { shownScope?.launch { render(root) } }
            .show()
        viewLifecycleOwner.lifecycleScope.launch { fillMembers(content) }
    }

    private suspend fun fillMembers(content: View) {
        val repository = WaterRepository(requireContext())
        val pets = repository.ownedAnimals()
        val inForest = pets.count { it.inForest }
        content.findViewById<TextView>(R.id.tvMembersHeader).text =
            getString(R.string.members_header, inForest, FOREST_CAPACITY)
        val list = content.findViewById<LinearLayout>(R.id.membersList)
        list.removeAllViews()
        pets.groupBy { it.animal }.toSortedMap().forEach { (animal, mine) ->
            val here = mine.count { it.inForest }
            val row = layoutInflater.inflate(R.layout.item_forest_member, list, false)
            row.findViewById<TextView>(R.id.tvMemberEmoji).text = animal.emoji
            row.findViewById<TextView>(R.id.tvMemberName).text = animal.label
            row.findViewById<TextView>(R.id.tvMemberCounts).text = getString(R.string.members_counts, here, mine.size - here)
            fun Button.moves(toForest: Boolean, enabled: Boolean) {
                isEnabled = enabled
                contentDescription = "${animal.label} $text"
                setOnClickListener {
                    viewLifecycleOwner.lifecycleScope.launch {
                        repository.moveAnimal(animal, toForest)
                        fillMembers(content)
                    }
                }
            }
            row.findViewById<Button>(R.id.btnMemberOut).moves(toForest = false, enabled = here > 0)
            row.findViewById<Button>(R.id.btnMemberIn)
                .moves(toForest = true, enabled = here < mine.size && inForest < FOREST_CAPACITY)
            list.addView(row)
        }
    }

    /** 하늘 아래부터 땅 (나무·동물은 여기부터) */
    private fun groundTop(area: View) = area.height * SKY_RATIO

    private fun dp(value: Int) = value * resources.displayMetrics.density

    private companion object {
        const val MAX_TREES = 60
        const val TREE_DP = 68
        const val ANIMAL_DP = 48
        const val SKY_RATIO = 0.2f
        const val WALK_DP_PER_SEC = 24
        const val STEP_MIN_DP = 24
        const val STEP_MAX_DP = 90
        const val REST_MIN_MS = 700L
        const val REST_MAX_MS = 3000L
        const val HOP_DP = 18
        const val HOP_MS = 160L
        const val BUBBLE_MS = 1500L
        const val BUBBLE_Z = 2f // 말풍선은 늘 맨 앞
    }
}
