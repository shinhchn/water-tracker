package com.team8.watertracker

import android.animation.ValueAnimator
import android.os.Bundle
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.team8.watertracker.data.Celebration
import com.team8.watertracker.data.ProfileStore
import com.team8.watertracker.data.WaterRepository
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

class HomeFragment : Fragment(R.layout.fragment_home) {

    private var fillAnimator: ValueAnimator? = null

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

        undo.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                val removed = WaterRepository(requireContext()).undoLastToday()
                if (removed) {
                    Toast.makeText(requireContext(), R.string.home_undo_done, Toast.LENGTH_SHORT).show()
                    renderHome(animate = true)
                } else {
                    Toast.makeText(requireContext(), R.string.home_nothing_to_undo, Toast.LENGTH_SHORT).show()
                }
            }
        }

        renderHome(animate = false)
    }

    override fun onResume() {
        super.onResume()
        if (view != null) renderHome(animate = false)
    }

    override fun onDestroyView() {
        fillAnimator?.cancel()
        fillAnimator = null
        super.onDestroyView()
    }

    private fun saveAmount(amountMl: Int, amountInput: EditText) {
        viewLifecycleOwner.lifecycleScope.launch {
            val repository = WaterRepository(requireContext())
            val goalMl = ProfileStore(requireContext()).load()?.goalMl ?: 0
            val before = repository.todayTotal()
            repository.addRecord(amountMl)
            amountInput.text?.clear()
            Toast.makeText(
                requireContext(),
                getString(R.string.home_added, amountMl),
                Toast.LENGTH_SHORT,
            ).show()
            renderHome(animate = true)
            // 이번 기록으로 오늘 목표를 막 채웠으면 숲에 나무 심기 축하 (듀오링고식)
            if (goalMl > 0 && before < goalMl && before + amountMl >= goalMl) {
                showCelebration(repository.celebration(), repository.currentStreak())
            }
        }
    }

    private fun showCelebration(kind: Celebration, streak: Int) {
        val (title, message) = when (kind) {
            Celebration.FOREST_COMPLETE ->
                getString(R.string.forest_complete_title) to getString(R.string.forest_complete_message, LocalDate.now().monthValue)
            Celebration.PERFECT_WEEK -> getString(R.string.forest_week_title) to getString(R.string.forest_week_message)
            Celebration.SMALL_FOREST -> getString(R.string.forest_small_title) to getString(R.string.forest_small_message, streak)
            Celebration.PLANTED -> getString(R.string.forest_planted_title) to getString(R.string.forest_planted_message)
        }
        val density = resources.displayMetrics.density
        AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setMessage(message)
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

    private fun renderHome(animate: Boolean) {
        val profile = ProfileStore(requireContext()).load()
        val repository = WaterRepository(requireContext())
        viewLifecycleOwner.lifecycleScope.launch {
            val todayMl = repository.todayTotal()
            val goalMl = profile?.goalMl ?: 0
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
                encouragement.text = getString(
                    if (achieved) R.string.home_encouragement_achieved else R.string.home_encouragement,
                )
                // 오늘의 나무: level 0~10000 → tree_growth.xml이 4단계 그림 중 하나를 고름
                val tree = root.findViewById<ImageView>(R.id.ivTree)
                val targetLevel = (progress.coerceIn(0.0, 100.0) * 100).roundToInt()
                fillAnimator?.cancel()
                val currentLevel = tree.drawable?.level ?: 0
                if (animate && currentLevel != targetLevel) {
                    fillAnimator = ValueAnimator.ofInt(currentLevel, targetLevel).apply {
                        duration = 650L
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
    }
}
