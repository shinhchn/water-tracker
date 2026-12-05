package com.team8.watertracker

import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.team8.watertracker.data.DayResult
import com.team8.watertracker.data.WaterRepository
import com.team8.watertracker.data.WaterRepository.Companion.toKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 통계 탭 > 월간 = 그 달의 숲: 달성한 날 큰 나무 / 마셨지만 못 채운 날 새싹 / 기록 없는 날 빈 칸.
 * 이전·다음 달 이동(= 저장된 숲 보기), 날짜 누르면 그날 기록 다이얼로그. 판정은 DayResult.achieved
 */
class MonthCalendar(container: ViewGroup, private val scope: CoroutineScope) {
    private val context = container.context
    private val repo = WaterRepository(context)
    private var month: YearMonth = YearMonth.now()
    private val tvTitle: TextView
    private val tvStreak: TextView
    private val grid: LinearLayout
    private val btnNext: View

    init {
        LayoutInflater.from(context).inflate(R.layout.view_month_calendar, container, true)
        tvTitle = container.findViewById(R.id.tvMonthTitle)
        tvStreak = container.findViewById(R.id.tvForestStreak)
        grid = container.findViewById(R.id.layoutCalendarGrid)
        container.findViewById<View>(R.id.btnPrevMonth).setOnClickListener { month = month.minusMonths(1); render() }
        btnNext = container.findViewById(R.id.btnNextMonth)
        btnNext.setOnClickListener { if (month < YearMonth.now()) { month = month.plusMonths(1); render() } }
        val weekdays = container.findViewById<LinearLayout>(R.id.layoutWeekdays)
        listOf("일", "월", "화", "수", "목", "금", "토").forEach { weekdays.addView(cell(it)) }
    }

    fun render() {
        val shown = month
        btnNext.isEnabled = shown < YearMonth.now() // 아직 안 온 달의 숲은 볼 게 없음
        btnNext.alpha = if (btnNext.isEnabled) 1f else 0.3f
        scope.launch {
            val results = repo.dayResults(shown.atDay(1).toKey(), shown.atEndOfMonth().toKey()).associateBy { it.date }
            val streak = if (shown == YearMonth.now()) repo.currentStreak() else 0
            if (shown != month) return@launch // 달을 빠르게 넘겼을 때 늦게 도착한 결과는 버림
            val trees = results.values.count { it.achieved }
            val complete = (1..shown.lengthOfMonth()).all { results[shown.atDay(it).toKey()]?.achieved == true }
            tvTitle.text = "${shown.year}년 ${shown.monthValue}월의 숲 · ${trees}그루" + if (complete) "\n숲 완성! 🌲" else ""
            tvStreak.visibility = if (streak > 0) View.VISIBLE else View.GONE
            tvStreak.text = if (streak >= SMALL_FOREST_DAYS) "🔥 ${streak}일 연속 · 작은 숲 🌳"
            else "🔥 ${streak}일 연속 · 작은 숲까지 ${SMALL_FOREST_DAYS - streak}일"
            grid.removeAllViews()
            monthCells(shown).chunked(7).forEach { week ->
                val row = LinearLayout(context)
                (week + List(7 - week.size) { null }).forEach { date -> row.addView(dayCell(date, results)) }
                grid.addView(row)
            }
        }
    }

    private fun dayCell(date: LocalDate?, results: Map<String, DayResult>): View {
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(0, dp(62), 1f)
        }
        if (date == null) return box
        val today = LocalDate.now()
        val result = results[date.toKey()]
        box.addView(TextView(context).apply {
            text = "${date.dayOfMonth}"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor(if (date.isAfter(today)) "#AAAAAA" else "#333333"))
            if (date == today) setTypeface(typeface, Typeface.BOLD)
        })
        if (result != null && !date.isAfter(today)) box.addView(ImageView(context).apply {
            setImageResource(if (result.achieved) R.drawable.tree_4 else R.drawable.tree_1_cell)
            contentDescription = if (result.achieved) "목표 달성" else "마셨지만 못 채움"
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38))
        })
        if (!date.isAfter(today)) box.setOnClickListener { showDetail(date, result) }
        return box
    }

    private fun cell(text: String) = TextView(context).apply {
        this.text = text
        gravity = Gravity.CENTER
        textSize = 13f
        layoutParams = LinearLayout.LayoutParams(0, dp(28), 1f)
    }

    private fun dp(v: Int) = (v * context.resources.displayMetrics.density).toInt()

    private fun showDetail(date: LocalDate, result: DayResult?) {
        scope.launch {
            val records = repo.recordsOn(date.toKey())
            val message = if (records.isEmpty() || result == null) {
                "기록이 없어요"
            } else {
                records.joinToString("\n") { "${it.time}    ${it.amountMl}mL" } +
                    "\n\n합계 %,d / 목표 %,dmL (%s)".format(result.totalMl, result.goalMl, if (result.achieved) "달성" else "미달성")
            }
            AlertDialog.Builder(context)
                .setTitle(date.format(DateTimeFormatter.ofPattern("M월 d일 (E)", Locale.KOREAN)))
                .setMessage(message)
                .setPositiveButton("닫기", null)
                .show()
        }
    }

    private companion object {
        const val SMALL_FOREST_DAYS = 7
    }
}

/** 달력 칸 목록: 일요일 시작, 1일 앞의 빈칸은 null */
fun monthCells(month: YearMonth): List<LocalDate?> {
    val blanks = month.atDay(1).dayOfWeek.value % 7 // 월=1 … 일=7 → 일요일이면 빈칸 0
    return List(blanks) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
}
