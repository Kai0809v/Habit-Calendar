package kai.dreamct.habitcalendar.ui.screens.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kai.dreamct.habitcalendar.data.local.AppDatabase
import kai.dreamct.habitcalendar.data.local.entity.RecordEntity
import kai.dreamct.habitcalendar.data.repository.HabitRepository
import kai.dreamct.habitcalendar.models.ChartDataPoint
import kai.dreamct.habitcalendar.models.ChartMetric
import kai.dreamct.habitcalendar.models.HabitSummary
import kai.dreamct.habitcalendar.models.HabitType
import kai.dreamct.habitcalendar.models.MOCK_HABITS
import kai.dreamct.habitcalendar.models.TimeScale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

// --- 修改点 1：单一数据模型 ---
data class HabitStatData(
    val habit: HabitType,
    val monthCount: Int,         // 本月累积次数
    val totalCount: Int,         // 累计次数
    val streak: Int,             // 当前连续打卡天数
    val isCheckedInToday: Boolean, // 今日是否已打卡
    val lastCheckIn: LocalDateTime?,
    val durationString: String,
    val contributionData: Map<LocalDate, Int> // 过去一年的打卡分布图
)

class StatsViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val repository: HabitRepository = HabitRepository(
        db.recordDao(),
        db.habitDao()
    )
    private val habits: List<HabitType> = MOCK_HABITS.toList()

    // ===== 时间尺度与指标状态 =====
    private val _timeScale = MutableStateFlow(TimeScale.DAY)
    val timeScale: StateFlow<TimeScale> = _timeScale.asStateFlow()

    private val _metric = MutableStateFlow(ChartMetric.COUNT)
    val metric: StateFlow<ChartMetric> = _metric.asStateFlow()

    fun setTimeScale(scale: TimeScale) {
        _timeScale.value = scale
    }

    fun setMetric(metric: ChartMetric) {
        _metric.value = metric
    }

    // ===== Tab2：习惯统计卡片（保留原有逻辑） =====
    val statCards: StateFlow<List<HabitStatData>> = repository.allRecords.map { records ->
        val list = mutableListOf<HabitStatData>()
        val now = LocalDateTime.now()
        val today = LocalDate.now()

        habits.forEach { habit ->
            // 1. 过滤属于该习惯的记录
            val habitRecords = records.filter { it.habitId == habit.id }
            val checkInDates = habitRecords.map { it.checkInTime.toLocalDate() }.distinct().sortedDescending()

            // 2. 基本统计
            val monthCount = habitRecords.count {
                it.checkInTime.monthValue == today.monthValue && it.checkInTime.year == today.year
            }
            val totalCount = habitRecords.size
            val lastRecord = habitRecords.maxByOrNull { it.checkInTime }
            val isCheckedInToday = checkInDates.contains(today)

            // 3. 计算连续天数 (Streak)
            var currentStreak = 0
            if (checkInDates.isNotEmpty()) {
                var checkDate = if (isCheckedInToday) today else today.minusDays(1)
                if (checkInDates.contains(checkDate)) {
                    for (date in checkInDates) {
                        // checkInDates 已是降序，从起始日（今天或昨天）逐日回溯核对
                        if (checkInDates.contains(checkDate)) {
                            currentStreak++
                            checkDate = checkDate.minusDays(1)
                        } else {
                            break
                        }
                    }
                }
            }

            // 4. 计算距离上次打卡
            val durationStr = if (lastRecord != null) {
                calculateDuration(lastRecord.checkInTime, now)
            } else {
                "从未开始"
            }

            // 5. 生成贡献图数据 (过去 6 个月)
            val contributionMap = habitRecords
                .filter { it.checkInTime.toLocalDate().isAfter(today.minusMonths(6)) }
                .groupBy { it.checkInTime.toLocalDate() }
                .mapValues { it.value.size }

            list.add(
                HabitStatData(
                    habit = habit,
                    monthCount = monthCount,
                    totalCount = totalCount,
                    streak = currentStreak,
                    isCheckedInToday = isCheckedInToday,
                    lastCheckIn = lastRecord?.checkInTime,
                    durationString = durationStr,
                    contributionData = contributionMap
                )
            )
        }
        list
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // ===== Tab1：习惯汇总卡片数据 =====
    val summaries: StateFlow<List<HabitSummary>> = repository.allRecords.map { records ->
        val today = LocalDate.now()
        habits.map { habit ->
            val habitRecords = records.filter { it.habitId == habit.id }
            val todayRecords = habitRecords.filter { it.checkInTime.toLocalDate() == today }
            HabitSummary(
                habit = habit,
                todayCount = todayRecords.size,
                totalCount = habitRecords.size,
                todayDurationMinutes = todayRecords.sumOf { it.durationMinutes ?: 0 },
                totalDurationMinutes = habitRecords.sumOf { it.durationMinutes ?: 0 }
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // ===== Tab1：图表数据（柱状图 / 曲线图共用） =====
    private val chartData: StateFlow<List<ChartDataPoint>> =
        combine(repository.allRecords, _timeScale, _metric) { records, scale, metric ->
            buildChartData(records, scale, metric)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val barChartData: StateFlow<List<ChartDataPoint>> = chartData
    val lineChartData: StateFlow<List<ChartDataPoint>> = chartData

    /**
     * 根据时间尺度生成近 7 个数据点
     * - DAY：近 7 天，每天一个点
     * - WEEK：近 7 周，每周一个点（周一起算）
     * - MONTH：近 7 个月，每月一个点
     * values 按 habitId 分组：COUNT = 记录条数；DURATION = durationMinutes 之和
     */
    private fun buildChartData(
        records: List<RecordEntity>,
        scale: TimeScale,
        metric: ChartMetric
    ): List<ChartDataPoint> {
        val today = LocalDate.now()
        val result = mutableListOf<ChartDataPoint>()

        for (i in 6 downTo 0) {
            val label: String
            val date: LocalDate
            val start: LocalDateTime
            val end: LocalDateTime

            when (scale) {
                TimeScale.DAY -> {
                    val d = today.minusDays(i.toLong())
                    label = "${d.monthValue}/${d.dayOfMonth}"
                    date = d
                    start = d.atStartOfDay()
                    end = d.plusDays(1).atStartOfDay()
                }
                TimeScale.WEEK -> {
                    val weekStart = today.minusWeeks(i.toLong()).with(DayOfWeek.MONDAY)
                    label = "${weekStart.monthValue}/${weekStart.dayOfMonth}"
                    date = weekStart
                    start = weekStart.atStartOfDay()
                    end = weekStart.plusWeeks(1).atStartOfDay()
                }
                TimeScale.MONTH -> {
                    val monthStart = today.minusMonths(i.toLong()).withDayOfMonth(1)
                    label = "${monthStart.monthValue}月"
                    date = monthStart
                    start = monthStart.atStartOfDay()
                    end = monthStart.plusMonths(1).atStartOfDay()
                }
            }

            val values = mutableMapOf<String, Float>()
            for (habit in habits) {
                val matching = records.filter {
                    it.habitId == habit.id &&
                        !it.checkInTime.isBefore(start) &&
                        it.checkInTime.isBefore(end)
                }
                val value = when (metric) {
                    ChartMetric.COUNT -> matching.size.toFloat()
                    ChartMetric.DURATION -> matching.sumOf { it.durationMinutes ?: 0 }.toFloat()
                }
                values[habit.id] = value
            }
            result.add(ChartDataPoint(label = label, date = date, values = values))
        }
        return result
    }

    private fun calculateDuration(start: LocalDateTime, end: LocalDateTime): String {
        val days = ChronoUnit.DAYS.between(start, end)
        if (days > 0) return "${days}天前"
        val hours = ChronoUnit.HOURS.between(start, end)
        if (hours > 0) return "${hours}小时前"
        val minutes = ChronoUnit.MINUTES.between(start, end)
        if (minutes > 0) return "${minutes}分钟前"
        return "刚刚"
    }
}