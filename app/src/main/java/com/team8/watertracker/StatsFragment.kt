package com.team8.watertracker

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.android.material.card.MaterialCardView
import com.google.android.material.tabs.TabLayout
import com.team8.watertracker.data.DayResult
import com.team8.watertracker.data.ProfileStore
import com.team8.watertracker.data.WaterRecord
import com.team8.watertracker.data.WaterRepository
import com.team8.watertracker.data.WaterRepository.Companion.toKey
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

class StatsFragment : Fragment(R.layout.fragment_stats) {

    private lateinit var tabStatsMode: TabLayout
    private lateinit var tvEmptyStats: TextView
    private lateinit var scrollStatsContent: ScrollView
    private lateinit var cardChart: MaterialCardView
    private lateinit var tvChartTitle: TextView
    private lateinit var barChartDaily: BarChart
    private lateinit var barChartWeekly: BarChart
    private lateinit var layoutMonthContainer: FrameLayout
    private lateinit var layoutStatsCards: LinearLayout
    private lateinit var tvAvgAmount: TextView
    private lateinit var tvGoalRate: TextView
    private lateinit var tvBestStreak: TextView
    private lateinit var tvSummaryPeriod: TextView
    private lateinit var monthCalendar: MonthCalendar

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tabStatsMode = view.findViewById(R.id.tabStatsMode)
        tvEmptyStats = view.findViewById(R.id.tvEmptyStats)
        scrollStatsContent = view.findViewById(R.id.scrollStatsContent)
        cardChart = view.findViewById(R.id.cardChart)
        tvChartTitle = view.findViewById(R.id.tvChartTitle)
        barChartDaily = view.findViewById(R.id.barChartDaily)
        barChartWeekly = view.findViewById(R.id.barChartWeekly)
        layoutMonthContainer = view.findViewById(R.id.layoutMonthContainer)
        layoutStatsCards = view.findViewById(R.id.layoutStatsCards)
        tvAvgAmount = view.findViewById(R.id.tvAvgAmount)
        tvGoalRate = view.findViewById(R.id.tvGoalRate)
        tvBestStreak = view.findViewById(R.id.tvBestStreak)
        tvSummaryPeriod = view.findViewById(R.id.tvSummaryPeriod)
        monthCalendar = MonthCalendar(layoutMonthContainer, viewLifecycleOwner.lifecycleScope)

        setupTabListener()
    }

    // 처음 열 때도 onResume이 불리므로 여기서만 읽음
    override fun onResume() {
        super.onResume()
        loadAndRenderStats()
    }

    private fun setupTabListener() {
        tabStatsMode.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                updateVisibleTab(tab.position)
            }

            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
    }

    private fun updateVisibleTab(position: Int) {
        when (position) {
            TAB_DAILY -> {
                cardChart.visibility = View.VISIBLE
                tvChartTitle.text = "오늘 시간대별 섭취량 (mL)"
                barChartDaily.visibility = View.VISIBLE
                barChartWeekly.visibility = View.GONE
                layoutMonthContainer.visibility = View.GONE
                layoutStatsCards.visibility = View.VISIBLE
            }
            TAB_WEEKLY -> {
                cardChart.visibility = View.VISIBLE
                tvChartTitle.text = "최근 7일 섭취량 (mL) · 초록 = 목표 달성"
                barChartDaily.visibility = View.GONE
                barChartWeekly.visibility = View.VISIBLE
                layoutMonthContainer.visibility = View.GONE
                layoutStatsCards.visibility = View.VISIBLE
            }
            TAB_MONTHLY -> {
                cardChart.visibility = View.GONE
                layoutMonthContainer.visibility = View.VISIBLE
                layoutStatsCards.visibility = View.VISIBLE
            }
        }
    }

    private fun loadAndRenderStats() {
        val profile = ProfileStore(requireContext()).load()
        if (profile == null) {
            showEmptyMessage("프로필을 먼저 입력해 주세요")
            return
        }

        val repo = WaterRepository(requireContext())
        val today = LocalDate.now()
        val weekStart = today.minusDays(6).toKey()
        val todayKey = today.toKey()

        viewLifecycleOwner.lifecycleScope.launch {
            val todayRecords = repo.recordsOn(todayKey)
            val weekResults = repo.dayResults(weekStart, todayKey) // 숲과 같은 기준으로 달성 판정
            val allResults = repo.dayResults(WaterRepository.ALL_FROM, todayKey) // 숲과 같은 기준

            if (allResults.isEmpty()) {
                showEmptyMessage("아직 물 마신 기록이 없어요\n홈에서 기록을 추가해 보세요!")
                return@launch
            }

            tvEmptyStats.visibility = View.GONE
            scrollStatsContent.visibility = View.VISIBLE

            renderDailyChart(todayRecords)
            renderWeeklyChart(today, weekResults, ProfileStore(requireContext()).todayGoal())
            renderSummaryCards(summarize(allResults, today))
            monthCalendar.render()
            updateVisibleTab(tabStatsMode.selectedTabPosition)
        }
    }

    private fun showEmptyMessage(message: String) {
        scrollStatsContent.visibility = View.GONE
        tvEmptyStats.visibility = View.VISIBLE
        tvEmptyStats.text = message
    }

    private fun renderDailyChart(records: List<WaterRecord>) {
        val hourlyTotals = IntArray(24)
        for (record in records) {
            val hour = record.time.substringBefore(":").toIntOrNull()
            if (hour != null && hour in 0..23) {
                hourlyTotals[hour] += record.amountMl
            }
        }

        val entries = (0..23).map { hour ->
            BarEntry(hour.toFloat(), hourlyTotals[hour].toFloat())
        }
        val labels = (0..23).map { "${it}시" }

        val dataSet = BarDataSet(entries, "시간대별 섭취량").apply {
            color = Color.parseColor("#42A5F5")
            setDrawValues(false)
        }

        barChartDaily.apply {
            data = BarData(dataSet).apply { barWidth = 0.7f }
            description.isEnabled = false
            legend.isEnabled = false
            setFitBars(true)
            setScaleEnabled(false)

            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                valueFormatter = IndexAxisValueFormatter(labels)
                granularity = 3f
                labelCount = 8
                setDrawGridLines(false)
            }

            axisLeft.apply {
                axisMinimum = 0f
                removeAllLimitLines()
            }
            axisRight.isEnabled = false
            invalidate()
        }
    }

    private fun renderWeeklyChart(
        today: LocalDate,
        weekResults: List<DayResult>,
        goalMl: Int,
    ) {
        val resultByDate = weekResults.associateBy { it.date }
        val dayFormatter = DateTimeFormatter.ofPattern("MM/dd")

        val entries = mutableListOf<BarEntry>()
        val labels = mutableListOf<String>()
        val colors = mutableListOf<Int>()

        for (i in 0..6) {
            val date = today.minusDays((6 - i).toLong())
            val result = resultByDate[date.toKey()]
            entries.add(BarEntry(i.toFloat(), (result?.totalMl ?: 0).toFloat()))
            // 그날 목표(지난날은 그때 목표)로 달성한 날만 초록 → 숲의 나무와 같음
            colors.add(Color.parseColor(if (result?.achieved == true) "#4CAF50" else "#2196F3"))
            labels.add(date.format(dayFormatter))
        }

        val dataSet = BarDataSet(entries, "일별 섭취량").apply {
            setColors(colors)
            valueTextSize = 10f
        }

        val maxEntry = entries.maxOfOrNull { it.y } ?: 0f
        val yMax = maxOf(maxEntry, goalMl.toFloat()) * 1.15f

        barChartWeekly.apply {
            data = BarData(dataSet).apply { barWidth = 0.55f }
            description.isEnabled = false
            legend.isEnabled = false
            setFitBars(true)
            setScaleEnabled(false)

            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                valueFormatter = IndexAxisValueFormatter(labels)
                granularity = 1f
                setDrawGridLines(false)
            }

            axisLeft.apply {
                axisMinimum = 0f
                axisMaximum = if (yMax > 0f) yMax else 2000f
                removeAllLimitLines()
                if (goalMl > 0) {
                    val limitLine = LimitLine(goalMl.toFloat(), "오늘 목표 ${goalMl}mL").apply {
                        lineWidth = 2f
                        lineColor = Color.parseColor("#E53935")
                        enableDashedLine(10f, 8f, 0f)
                        textColor = Color.parseColor("#E53935")
                        textSize = 11f
                        labelPosition = LimitLine.LimitLabelPosition.LEFT_TOP // 오른쪽 막대와 글자 겹침 방지
                    }
                    addLimitLine(limitLine)
                }
            }
            axisRight.isEnabled = false
            invalidate()
        }
    }

    private fun renderSummaryCards(summary: StatsSummary) {
        tvAvgAmount.text = "%,d mL".format(summary.avgMl)
        tvGoalRate.text = "${summary.goalRate}%"
        tvBestStreak.text = "${summary.bestStreak}일"
        tvSummaryPeriod.text = "전체 기간 기준: 첫 기록(${summary.firstDay.monthValue}월 ${summary.firstDay.dayOfMonth}일)부터 오늘까지 ${summary.days}일, 기록 없는 날 포함"
    }

    private companion object {
        const val TAB_DAILY = 0
        const val TAB_WEEKLY = 1
        const val TAB_MONTHLY = 2
    }
}

/** 통계 카드 3개 값. 기간 = 첫 기록일 ~ 오늘, 기록 없는 날도 0mL·미달성으로 셈 (기록한 날만 세면 달성률이 부풀려짐) */
data class StatsSummary(val firstDay: LocalDate, val days: Int, val avgMl: Int, val goalRate: Int, val bestStreak: Int)

/** results는 기록 있는 날만, 비어 있으면 안 됨. 달성 = 그날 목표 기준 (숲의 나무 수와 같음) */
fun summarize(results: List<DayResult>, today: LocalDate): StatsSummary {
    val firstDay = LocalDate.parse(results.minOf { it.date })
    // 기록이 오늘보다 뒤(폰 날짜를 되돌림)여도 0으로 나누지 않게. 통계 화면은 오늘까지만 넘기지만 함수 자체도 안전하게
    val days = (ChronoUnit.DAYS.between(firstDay, today) + 1).toInt().coerceAtLeast(1)
    val achievedDates = results.filter { it.achieved }.map { LocalDate.parse(it.date) }.sorted()
    var best = 0
    var current = 0
    achievedDates.forEachIndexed { i, date ->
        current = if (i > 0 && achievedDates[i - 1].plusDays(1) == date) current + 1 else 1
        best = maxOf(best, current)
    }
    return StatsSummary(
        firstDay = firstDay,
        days = days,
        avgMl = results.sumOf { it.totalMl } / days,
        goalRate = (achievedDates.size * 100.0 / days).roundToInt(),
        bestStreak = best,
    )
}
