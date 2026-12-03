package com.team8.watertracker

import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import com.team8.watertracker.data.WaterRepository
import com.team8.watertracker.data.WaterRepository.Companion.toKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 통계 탭 > 월간 달력: 날짜별 O(달성) / X(미달성) / 빈칸(기록 없음), 이전·다음 달 이동,
 * 날짜 누르면 그날 기록 다이얼로그. 달성 = 그날 합계 ≥ goalMl
 */
class MonthCalendar(container: ViewGroup, private val scope: CoroutineScope) {
    private val context = container.context
    private val repo = WaterRepository(context)
    private var month: YearMonth = YearMonth.now()
    private var goalMl = 0
    private val tvTitle: TextView
    private val grid: LinearLayout

    init {
        LayoutInflater.from(context).inflate(R.layout.view_month_calendar, container, true)
        tvTitle = container.findViewById(R.id.tvMonthTitle)
        grid = container.findViewById(R.id.layoutCalendarGrid)
        container.findViewById<View>(R.id.btnPrevMonth).setOnClickListener { month = month.minusMonths(1); render(goalMl) }
        container.findViewById<View>(R.id.btnNextMonth).setOnClickListener { month = month.plusMonths(1); render(goalMl) }
        val weekdays = container.findViewById<LinearLayout>(R.id.layoutWeekdays)
        listOf("일", "월", "화", "수", "목", "금", "토").forEach { weekdays.addView(cell(it, 28)) }
    }

    fun render(goalMl: Int) {
        this.goalMl = goalMl
        val shown = month
        scope.launch {
            val totals = repo.dailyTotals(shown.atDay(1).toKey(), shown.atEndOfMonth().toKey())
                .associate { it.date to it.totalMl }
            if (shown != month) return@launch // 달을 빠르게 넘겼을 때 늦게 도착한 결과는 버림
            tvTitle.text = "${shown.year}년 ${shown.monthValue}월"
            grid.removeAllViews()
            monthCells(shown).chunked(7).forEach { week ->
                val row = LinearLayout(context)
                (week + List(7 - week.size) { null }).forEach { date -> row.addView(dayCell(date, totals)) }
                grid.addView(row)
            }
        }
    }

    private fun dayCell(date: LocalDate?, totals: Map<String, Int>): TextView {
        if (date == null) return cell("", 52)
        val today = LocalDate.now()
        val total = totals[date.toKey()]
        val mark = when {
            date.isAfter(today) || total == null -> ""
            total >= goalMl -> "O"
            else -> "X"
        }
        return cell("${date.dayOfMonth}\n$mark", 52).apply {
            setTextColor(
                when (mark) {
                    "O" -> ContextCompat.getColor(context, R.color.green_success)
                    "X" -> Color.parseColor("#E53935")
                    else -> Color.parseColor("#888888")
                }
            )
            if (date == today) setTypeface(typeface, Typeface.BOLD)
            if (!date.isAfter(today)) setOnClickListener { showDetail(date) }
        }
    }

    private fun cell(text: String, heightDp: Int) = TextView(context).apply {
        this.text = text
        gravity = Gravity.CENTER
        textSize = 13f
        layoutParams = LinearLayout.LayoutParams(0, (heightDp * resources.displayMetrics.density).toInt(), 1f)
    }

    private fun showDetail(date: LocalDate) {
        scope.launch {
            val records = repo.recordsOn(date.toKey())
            val total = records.sumOf { it.amountMl }
            val message = if (records.isEmpty()) {
                "기록이 없어요"
            } else {
                records.joinToString("\n") { "${it.time}    ${it.amountMl}mL" } +
                    "\n\n합계 %,d / 목표 %,dmL (%s)".format(total, goalMl, if (total >= goalMl) "달성" else "미달성")
            }
            AlertDialog.Builder(context)
                .setTitle(date.format(DateTimeFormatter.ofPattern("M월 d일 (E)", Locale.KOREAN)))
                .setMessage(message)
                .setPositiveButton("닫기", null)
                .show()
        }
    }
}

/** 달력 칸 목록: 일요일 시작, 1일 앞의 빈칸은 null */
fun monthCells(month: YearMonth): List<LocalDate?> {
    val blanks = month.atDay(1).dayOfWeek.value % 7 // 월=1 … 일=7 → 일요일이면 빈칸 0
    return List(blanks) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
}
