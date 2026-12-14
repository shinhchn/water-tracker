package com.team8.watertracker

import android.animation.ValueAnimator
import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.team8.watertracker.data.AppleGrant
import com.team8.watertracker.data.Celebration
import com.team8.watertracker.data.ProfileStore
import com.team8.watertracker.data.WaterRepository
import com.team8.watertracker.data.paceTarget
import com.team8.watertracker.data.shouldCelebrate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

class HomeFragment : Fragment(R.layout.fragment_home) {

    private var fillAnimator: ValueAnimator? = null
    // 빠르게 연달아 눌러도 저장·되돌리기·달성 판정을 하나씩 (앞 저장이 끝난 합계로 판정)
    private val saveMutex = Mutex()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val amountInput = view.findViewById<EditText>(R.id.etAmount)
        val addCustom = view.findViewById<MaterialButton>(R.id.btnAddCustom)
        val undo = view.findViewById<MaterialButton>(R.id.btnUndo)

        listOf(
            R.id.btnAdd50 to 50,
            R.id.btnAdd100 to 100,
            R.id.btnAdd200 to 200,
        ).forEach { (buttonId, amount) ->
            view.findViewById<MaterialButton>(buttonId).setOnClickListener {
                saveAmount(amount, amountInput)
            }
        }

        addCustom.setOnClickListener {
            val amount = amountInput.text?.toString()?.trim()?.toIntOrNull()
            if (amount == null || amount <= 0 || amount > MAX_INPUT_ML) {
                amountInput.error = getString(R.string.home_invalid_amount)
                Toast.makeText(requireContext(), R.string.home_invalid_amount, Toast.LENGTH_SHORT).show()
            } else {
                saveAmount(amount, amountInput)
            }
        }

        amountInput.doAfterTextChanged { amountInput.error = null }

        // 운동한 날: 오늘 목표 +500mL. 오늘 목표(day_goal)도 바로 바꿔서 숲·연속 판정이 같은 값을 씀
        view.findViewById<MaterialButton>(R.id.btnExercise).setOnClickListener {
            val profiles = ProfileStore(requireContext())
            profiles.setExercisedToday(!profiles.exercisedToday())
            viewLifecycleOwner.lifecycleScope.launch {
                saveMutex.withLock { WaterRepository(requireContext()).saveTodayGoal() }
                renderHome(animate = true)
            }
        }

        undo.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                val removed = saveMutex.withLock { WaterRepository(requireContext()).undoLastToday() }
                if (removed) {
                    Toast.makeText(requireContext(), R.string.home_undo_done, Toast.LENGTH_SHORT).show()
                    renderHome(animate = true)
                } else {
                    Toast.makeText(requireContext(), R.string.home_nothing_to_undo, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // 처음 열 때도 onResume이 불리므로 여기서만 읽음
    override fun onResume() {
        super.onResume()
        if (view != null) renderHome(animate = false)
    }

    override fun onDestroyView() {
        fillAnimator?.cancel()
        fillAnimator = null
        view?.findViewById<View>(R.id.ivWateringCan)?.animate()?.cancel()
        super.onDestroyView()
    }

    private fun saveAmount(amountMl: Int, amountInput: EditText) {
        viewLifecycleOwner.lifecycleScope.launch {
            val repository = WaterRepository(requireContext())
            val goalMl = ProfileStore(requireContext()).todayGoal()
            val prefs = requireContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val today = LocalDate.now().toString()
            val justPlanted = saveMutex.withLock {
                val before = repository.todayTotal()
                repository.addRecord(amountMl)
                shouldCelebrate(before, amountMl, goalMl, prefs.getString(KEY_CELEBRATED, null), today)
                    .also { if (it) prefs.edit { putString(KEY_CELEBRATED, today) } }
            }
            amountInput.text?.clear()
            Toast.makeText(
                requireContext(),
                getString(R.string.home_added, amountMl),
                Toast.LENGTH_SHORT,
            ).show()
            // 숫자는 바로 바꾸고, 나무는 물뿌리개 물방울이 닿을 때 자람
            playWatering()
            renderHome(animate = true, treeDelayMs = WATER_LANDS_MS)
            // 숲에 나무 심기 축하 (듀오링고식). 다 자란 걸 보여 준 다음에 (코루틴이라 화면을 떠나면 같이 취소됨)
            if (justPlanted) {
                repository.settleApples() // 오늘 사과 받기 (화면을 바로 떠나도 받도록 기다리기 전에)
                delay(WATER_LANDS_MS + GROW_MS)
                showCelebration(repository.celebration(), repository.currentStreak(), repository.applesOn(today))
            }
        }
    }

    /** 물뿌리개: 나타남 → 기울여서 물방울 → 제자리로 돌아가며 사라짐 (약 1.2초) */
    private fun playWatering() {
        val root = view ?: return
        val stage = root.findViewById<FrameLayout>(R.id.layoutTreeStage)
        val can = root.findViewById<ImageView>(R.id.ivWateringCan)
        val dp = resources.displayMetrics.density
        can.animate().cancel() // 빠르게 또 누르면 처음부터
        can.alpha = 0f
        can.rotation = 0f
        can.translationX = 24 * dp
        can.visibility = View.VISIBLE
        can.animate().alpha(1f).translationX(0f).setStartDelay(0).setDuration(200).withEndAction {
            can.animate().rotation(TILT_DEGREES).setDuration(250).withEndAction {
                pourDrops(stage, can, dp)
                can.animate().rotation(0f).alpha(0f).setStartDelay(500).setDuration(300).start()
            }.start()
        }.start()
    }

    private fun pourDrops(stage: FrameLayout, can: ImageView, dp: Float) {
        // 꼭지 위치(그림의 13, 41 / 100)를 기울어진 상태 그대로 계산
        val tip = floatArrayOf(can.width * 0.13f, can.height * 0.41f)
        can.matrix.mapPoints(tip)
        repeat(DROP_COUNT) { i ->
            val drop = ImageView(stage.context).apply {
                setImageResource(R.drawable.water_drop)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                layoutParams = FrameLayout.LayoutParams((11 * dp).toInt(), (15 * dp).toInt())
                x = can.left + tip[0] + ((i % 3) - 1) * 4 * dp - 5.5f * dp // 꼭지 끝에서 조금씩 흩어지게
                y = can.top + tip[1]
            }
            stage.addView(drop)
            drop.animate().translationXBy(-10 * dp).translationYBy(75 * dp).alpha(0f).setStartDelay(i * 70L).setDuration(450)
                .setInterpolator(AccelerateInterpolator())
                .withEndAction { stage.removeView(drop) }
                .start()
        }
    }

    private fun showCelebration(kind: Celebration, streak: Int, apples: List<AppleGrant>) {
        val (title, message) = when (kind) {
            Celebration.FOREST_COMPLETE ->
                getString(R.string.forest_complete_title) to getString(R.string.forest_complete_message, LocalDate.now().monthValue)
            Celebration.PERFECT_WEEK -> getString(R.string.forest_week_title) to getString(R.string.forest_week_message)
            Celebration.SMALL_FOREST -> getString(R.string.forest_small_title) to getString(R.string.forest_small_message, streak)
            Celebration.PLANTED -> getString(R.string.forest_planted_title) to getString(R.string.forest_planted_message)
        }
        val appleLines = apples.sortedBy { it.kind == AppleGrant.STREAK }.joinToString("\n") {
            getString(if (it.kind == AppleGrant.STREAK) R.string.apples_streak_bonus else R.string.apples_tree, it.apples)
        }
        val density = resources.displayMetrics.density
        AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setMessage(if (appleLines.isEmpty()) message else "$message\n\n$appleLines")
            .setView(ImageView(requireContext()).apply {
                setImageResource(R.drawable.tree_4)
                contentDescription = getString(R.string.forest_planted_title)
                adjustViewBounds = true
                maxHeight = (140 * density).toInt()
                setPadding(0, (12 * density).toInt(), 0, 0)
            })
            .setPositiveButton(R.string.forest_ok, null)
            .show()
    }

    private fun renderHome(animate: Boolean, treeDelayMs: Long = 0) {
        val profiles = ProfileStore(requireContext())
        val profile = profiles.load()
        val goalMl = profiles.todayGoal()
        val exercised = profiles.exercisedToday()
        val repository = WaterRepository(requireContext())
        viewLifecycleOwner.lifecycleScope.launch {
            val todayMl = repository.todayTotal()
            val safeGoalMl = max(goalMl, 0)
            val remainingMl = max(safeGoalMl - todayMl, 0)
            val progress = if (safeGoalMl > 0) todayMl.toDouble() * 100 / safeGoalMl else 0.0
            val percent = progress.roundToInt()
            val achieved = safeGoalMl > 0 && todayMl >= safeGoalMl
            val formattedToday = NumberFormat.getIntegerInstance(Locale.getDefault()).format(todayMl)
            val formattedGoal = NumberFormat.getIntegerInstance(Locale.getDefault()).format(safeGoalMl)
            val streak = repository.currentStreak()

            view?.let { root ->
                root.findViewById<TextView>(R.id.chipStreak).apply {
                    visibility = if (streak > 0) View.VISIBLE else View.GONE
                    text = getString(R.string.home_streak, streak)
                }
                root.findViewById<TextView>(R.id.tvGreeting).text = profile?.name
                    ?.takeIf { it.isNotBlank() }
                    ?.let { getString(R.string.home_greeting_named, it) }
                    ?: getString(R.string.home_greeting)
                root.findViewById<TextView>(R.id.tvIntake).text =
                    getString(R.string.home_intake, formattedToday, formattedGoal)
                root.findViewById<TextView>(R.id.tvPercent).text =
                    getString(R.string.home_percent, percent)
                root.findViewById<TextView>(R.id.tvRemain).text = if (achieved) {
                    getString(R.string.home_goal_reached)
                } else if (safeGoalMl == 0) {
                    getString(R.string.home_no_goal)
                } else {
                    getString(R.string.home_remaining, NumberFormat.getIntegerInstance(Locale.getDefault()).format(remainingMl))
                }

                val encouragement = root.findViewById<TextView>(R.id.tvEncouragement)
                val percentView = root.findViewById<TextView>(R.id.tvPercent)
                val achievementIcon = root.findViewById<ImageView>(R.id.ivAchievement)
                achievementIcon.visibility = if (achieved) View.VISIBLE else View.GONE
                root.findViewById<TextView>(R.id.tvHomeSubtitle).text = getString(
                    if (achieved) R.string.home_subtitle_achieved else R.string.home_subtitle,
                )
                val primaryColor = ContextCompat.getColor(
                    requireContext(),
                    if (achieved) R.color.green_success else R.color.blue_primary,
                )
                percentView.setTextColor(primaryColor)
                // 페이스: 내 하루 구간에 목표를 고르게 나눈 양과 비교 (구간 시작 전이면 기본 응원 문구)
                val paceMl = paceTarget(safeGoalMl, LocalTime.now(), profiles.dayStartHour, profiles.dayEndHour)
                val number = NumberFormat.getIntegerInstance(Locale.getDefault())
                encouragement.text = when {
                    achieved -> getString(R.string.home_encouragement_achieved)
                    paceMl == 0 -> getString(R.string.home_encouragement)
                    abs(todayMl - paceMl) < PACE_EVEN_ML -> getString(R.string.home_pace_even, number.format(paceMl))
                    todayMl >= paceMl -> getString(R.string.home_pace_ahead, number.format(paceMl), number.format(todayMl - paceMl))
                    else -> getString(R.string.home_pace_behind, number.format(paceMl), number.format(paceMl - todayMl))
                }
                root.findViewById<MaterialButton>(R.id.btnExercise).apply {
                    visibility = if (profile != null) View.VISIBLE else View.GONE
                    setText(if (exercised) R.string.home_exercise_on else R.string.home_exercise_off)
                }
                // 오늘의 나무: level 0~10000 → tree_growth.xml이 4단계 그림 중 하나를 고름
                val tree = root.findViewById<ImageView>(R.id.ivTree)
                val targetLevel = (progress.coerceIn(0.0, 100.0) * 100).roundToInt()
                fillAnimator?.cancel()
                val currentLevel = tree.drawable?.level ?: 0
                if (animate && currentLevel != targetLevel) {
                    fillAnimator = ValueAnimator.ofInt(currentLevel, targetLevel).apply {
                        duration = 650L
                        startDelay = treeDelayMs
                        interpolator = DecelerateInterpolator()
                        addUpdateListener { tree.setImageLevel(it.animatedValue as Int) }
                        start()
                    }
                } else {
                    tree.setImageLevel(targetLevel)
                }

                val undo = root.findViewById<MaterialButton>(R.id.btnUndo)
                undo.isEnabled = todayMl > 0
                undo.alpha = if (todayMl > 0) 1f else 0.5f
            }
        }
    }

    private companion object {
        const val MAX_INPUT_ML = 2000
        const val WATER_LANDS_MS = 700L // 물뿌리개가 나타나 물방울이 나무에 닿을 때까지
        const val GROW_MS = 700L // 나무 자라는 애니메이션(650ms) 끝날 때까지
        const val TILT_DEGREES = -45f // 반시계 방향 → 왼쪽 꼭지가 나무 쪽으로 내려감
        const val DROP_COUNT = 6
        const val PREFS = "home"
        const val PACE_EVEN_ML = 50 // 페이스와 이만큼 안쪽이면 "페이스대로"
        const val KEY_CELEBRATED = "celebratedDate" // 축하 창을 띄운 날
    }
}
