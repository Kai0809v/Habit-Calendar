package kai.dreamct.habitcalendar.ui.screens.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kai.dreamct.habitcalendar.Config
import kai.dreamct.habitcalendar.data.local.AppDatabase
import kai.dreamct.habitcalendar.data.local.entity.RecordEntity
import kai.dreamct.habitcalendar.data.repository.HabitRepository
import kai.dreamct.habitcalendar.models.ChartDataPoint
import kai.dreamct.habitcalendar.models.ChartMetric
import kai.dreamct.habitcalendar.models.CheckInType
import kai.dreamct.habitcalendar.models.HabitSummary
import kai.dreamct.habitcalendar.models.HabitType
import kai.dreamct.habitcalendar.models.TimeScale
import kai.dreamct.habitcalendar.models.toHabitType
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
    val bestStreak: Int,         // 历史最长连续打卡天数
    val isCheckedInToday: Boolean, // 今日是否已打卡
    val lastCheckIn: LocalDateTime?,
    val durationString: String,
    val contributionData: Map<LocalDate, Int> // 过去一年的打卡分布图
)

/** 追踪目标数据简报：今日进度 + 近 7 天趋势 + 连续记录 */
data class TrackedGoalBrief(
    val habit: HabitType,
    val todayCompletion: Float,       // 今日完成度 0f..1f
    val weekCompletions: List<Float>, // 近 7 天每日完成度（最后一项为今天）
    val weekAchievedDays: Int,        // 近 7 天达标天数
    val streak: Int                   // 当前连续天数
)

/** 单个习惯某一天的打卡明细（供习惯日历使用） */
data class HabitDayStat(
    val count: Int,           // 当日打卡次数
    val durationMinutes: Int, // 当日累计时长（分钟）
    val completion: Float     // 当日完成度 0f..1f
)

/** 概览页顶部总览数据 */
data class StatsOverview(
    val todayCompletion: Float,      // 今日总体完成度 0f..1f（各习惯完成度均值）
    val yesterdayCompletion: Float,  // 昨日总体完成度
    val last7DayCounts: List<Int>,   // 近 7 天每日打卡次数（最后一项为今天）
    val todayDurationMinutes: Int,   // 今日累计时长（分钟）
    val longestStreak: Int,          // 各习惯中最长的当前连续天数
    val completedHabits: Int,        // 今日达标的习惯数
    val habitCount: Int               // 习惯总数
)

class StatsViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val repository: HabitRepository = HabitRepository(
        db.recordDao(),
        db.habitDao()
    )
    private val config: Config = Config.getInstance(application)

    /** 追踪打卡目标：用户在设置中选择要追踪的打卡项目 id 集合 */
    val trackedHabitIds: StateFlow<Set<String>> = config.trackedHabitIds

    /** 数据库中的习惯列表（实时），供统计卡片与图表使用 */
    val habits: StateFlow<List<HabitType>> = repository.allHabits
        .map { entities -> entities.map { it.toHabitType() } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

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
    val statCards: StateFlow<List<HabitStatData>> =
        combine(repository.allHabits, repository.allRecords) { habitEntities, records ->
            val list = mutableListOf<HabitStatData>()
            val now = LocalDateTime.now()
            val today = LocalDate.now()
            val habitList = habitEntities.map { it.toHabitType() }

            habitList.forEach { habit ->
                // 1. 过滤属于该习惯的记录
                val habitRecords = records.filter { it.habitId == habit.id }
                val checkInDates = habitRecords.map { it.checkInTime.toLocalDate() }.distinct()
                val dateSet = checkInDates.toSet()
                val isCheckedInToday = dateSet.contains(today)

                // 2. 基本统计
                val monthCount = habitRecords.count {
                    it.checkInTime.monthValue == today.monthValue && it.checkInTime.year == today.year
                }
                val totalCount = habitRecords.size
                val lastRecord = habitRecords.maxByOrNull { it.checkInTime }

                // 3. 连续天数：历史最长（升序扫描） + 当前连续（从今天或昨天往回数）
                var bestStreak = 0
                var run = 0
                var prev: LocalDate? = null
                checkInDates.sorted().forEach { d ->
                    run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
                    if (run > bestStreak) bestStreak = run
                    prev = d
                }
                val currentStreak = currentStreakOf(dateSet, today)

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
                        bestStreak = bestStreak,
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

    // ===== 概览页：今日总览 =====
    val overview: StateFlow<StatsOverview> =
        combine(repository.allHabits, repository.allRecords) { habitEntities, records ->
            val habitList = habitEntities.map { it.toHabitType() }
            val today = LocalDate.now()
            val yesterday = today.minusDays(1)

            var todaySum = 0f
            var yesterdaySum = 0f
            var completedHabits = 0
            var longestStreak = 0

            habitList.forEach { habit ->
                val habitRecords = records.filter { it.habitId == habit.id }
                val todayRecords = habitRecords.filter { it.checkInTime.toLocalDate() == today }
                val todayProgress = dailyProgressOf(habit, todayRecords)
                todaySum += todayProgress
                if (todayProgress >= 1f) completedHabits++
                yesterdaySum += dailyProgressOf(
                    habit,
                    habitRecords.filter { it.checkInTime.toLocalDate() == yesterday }
                )
                val streak = currentStreakOf(
                    habitRecords.map { it.checkInTime.toLocalDate() }.toSet(),
                    today
                )
                if (streak > longestStreak) longestStreak = streak
            }

            StatsOverview(
                todayCompletion = if (habitList.isEmpty()) 0f else todaySum / habitList.size,
                yesterdayCompletion = if (habitList.isEmpty()) 0f else yesterdaySum / habitList.size,
                last7DayCounts = (6 downTo 0).map { offset ->
                    val day = today.minusDays(offset.toLong())
                    records.count { it.checkInTime.toLocalDate() == day }
                },
                todayDurationMinutes = records
                    .filter { it.checkInTime.toLocalDate() == today }
                    .sumOf { it.durationMinutes ?: 0 },
                longestStreak = longestStreak,
                completedHabits = completedHabits,
                habitCount = habitList.size
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = StatsOverview(0f, 0f, List(7) { 0 }, 0, 0, 0, 0)
        )

    // ===== Tab1：习惯汇总卡片数据 =====
    val summaries: StateFlow<List<HabitSummary>> =
        combine(repository.allHabits, repository.allRecords) { habitEntities, records ->
            val today = LocalDate.now()
            habitEntities.map { entity ->
                val habit = entity.toHabitType()
                val habitRecords = records.filter { it.habitId == habit.id }
                val todayRecords = habitRecords.filter { it.checkInTime.toLocalDate() == today }

                // 历史平均每日完成度：从首条记录日起逐日计算
                val firstDate = habitRecords.minOfOrNull { it.checkInTime.toLocalDate() }
                val totalCompletion = if (firstDate == null) 0f else {
                    var sum = 0f
                    var days = 0
                    var d: LocalDate = firstDate
                    while (!d.isAfter(today)) {
                        val dayRecords = habitRecords.filter { it.checkInTime.toLocalDate() == d }
                        sum += dailyProgressOf(habit, dayRecords)
                        days++
                        d = d.plusDays(1)
                    }
                    if (days > 0) sum / days else 0f
                }

                HabitSummary(
                    habit = habit,
                    todayCount = todayRecords.size,
                    totalCount = habitRecords.size,
                    todayDurationMinutes = todayRecords.sumOf { it.durationMinutes ?: 0 },
                    totalDurationMinutes = habitRecords.sumOf { it.durationMinutes ?: 0 },
                    todayCompletion = dailyProgressOf(habit, todayRecords),
                    totalCompletion = totalCompletion
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // ===== 概览页：追踪目标简报（今日进度 + 近 7 天趋势 + 连续记录） =====
    val trackedGoalsBrief: StateFlow<List<TrackedGoalBrief>> =
        combine(
            repository.allHabits,
            repository.allRecords,
            config.trackedHabitIds
        ) { habitEntities, records, trackedIds ->
            if (trackedIds.isEmpty()) return@combine emptyList()
            val today = LocalDate.now()
            habitEntities.map { it.toHabitType() }
                .filter { it.id in trackedIds }
                .map { habit ->
                    val habitRecords = records.filter { it.habitId == habit.id }
                    val dateSet = habitRecords.map { it.checkInTime.toLocalDate() }.toSet()

                    // 近 7 天逐日完成度，最后一项为今天
                    val weekCompletions = (6 downTo 0).map { offset ->
                        val day = today.minusDays(offset.toLong())
                        dailyProgressOf(
                            habit,
                            habitRecords.filter { it.checkInTime.toLocalDate() == day }
                        )
                    }

                    TrackedGoalBrief(
                        habit = habit,
                        todayCompletion = weekCompletions.last(),
                        weekCompletions = weekCompletions,
                        weekAchievedDays = weekCompletions.count { it >= 1f },
                        streak = currentStreakOf(dateSet, today)
                    )
                }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // ===== 习惯分项：单习惯打卡日历 =====
    private val _calendarHabitId = MutableStateFlow<String?>(null)

    /** 打开/关闭某个习惯的打卡日历（null 表示关闭） */
    fun setCalendarHabit(habitId: String?) {
        _calendarHabitId.value = habitId
    }

    /** 选中习惯的每日明细，仅包含有打卡记录的日期 */
    val habitDayStats: StateFlow<Map<LocalDate, HabitDayStat>> =
        combine(
            repository.allHabits,
            repository.allRecords,
            _calendarHabitId
        ) { habitEntities, records, habitId ->
            if (habitId == null) return@combine emptyMap()
            val habit = habitEntities.firstOrNull { it.id == habitId }?.toHabitType()
                ?: return@combine emptyMap()
            records.filter { it.habitId == habitId }
                .groupBy { it.checkInTime.toLocalDate() }
                .mapValues { (_, dayRecords) ->
                    HabitDayStat(
                        count = dayRecords.size,
                        durationMinutes = dayRecords.sumOf { it.durationMinutes ?: 0 },
                        completion = dailyProgressOf(habit, dayRecords)
                    )
                }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    // ===== Tab1：图表数据（柱状图 / 曲线图共用） =====
    private val chartData: StateFlow<List<ChartDataPoint>> =
        combine(repository.allHabits, repository.allRecords, _timeScale, _metric) { habitEntities, records, scale, metric ->
            buildChartData(habitEntities.map { it.toHabitType() }, records, scale, metric)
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
     * values 按 habitId 分组：
     * - COUNT = 记录条数；DURATION = durationMinutes 之和
     * - COMPLETION = 该时间段内平均每日完成度（0f..1f，仅统计已过去的天数）
     */
    private fun buildChartData(
        habitList: List<HabitType>,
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

            // 完成率视角：本桶内已过去的天数范围（含今天）
            val effectiveEnd: LocalDate = when (metric) {
                ChartMetric.COMPLETION -> {
                    val lastDay = end.toLocalDate().minusDays(1)
                    if (lastDay.isAfter(today)) today else lastDay
                }
                else -> LocalDate.now()
            }

            val values = mutableMapOf<String, Float>()
            for (habit in habitList) {
                val matching = records.filter {
                    it.habitId == habit.id &&
                        !it.checkInTime.isBefore(start) &&
                        it.checkInTime.isBefore(end)
                }
                val value = when (metric) {
                    ChartMetric.COUNT -> matching.size.toFloat()
                    ChartMetric.DURATION -> matching.sumOf { it.durationMinutes ?: 0 }.toFloat()
                    ChartMetric.COMPLETION -> {
                        // 逐日累计完成度后取平均
                        var sum = 0f
                        var days = 0
                        var d = date
                        while (!d.isAfter(effectiveEnd)) {
                            val dayRecords = matching.filter { it.checkInTime.toLocalDate() == d }
                            sum += dailyProgressOf(habit, dayRecords)
                            days++
                            d = d.plusDays(1)
                        }
                        if (days > 0) sum / days else 0f
                    }
                }
                values[habit.id] = value
            }
            result.add(ChartDataPoint(label = label, date = date, values = values))
        }
        return result
    }

    /** 当前连续打卡天数：今天已打卡则从今天回溯，否则从昨天回溯 */
    private fun currentStreakOf(checkInDates: Set<LocalDate>, today: LocalDate): Int {
        var streak = 0
        var cursor = if (checkInDates.contains(today)) today else today.minusDays(1)
        while (checkInDates.contains(cursor)) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    /** 单日完成度（0f..1f）：SINGLE 看 0/1，MULTIPLE 看次数/目标，DURATION 看时长/目标 —— 与主界面 todayProgressOf 同一算法 */
    private fun dailyProgressOf(habit: HabitType, dayRecords: List<RecordEntity>): Float {
        val count = dayRecords.count { it.habitId == habit.id }
        val minutes = dayRecords.filter { it.habitId == habit.id }.sumOf { it.durationMinutes ?: 0 }
        return when (habit.config.type) {
            CheckInType.SINGLE -> if (count > 0) 1f else 0f
            CheckInType.MULTIPLE -> (count.toFloat() / habit.config.dailyTargetCount).coerceIn(0f, 1f)
            CheckInType.DURATION -> (minutes.toFloat() / habit.config.dailyTargetMinutes).coerceIn(0f, 1f)
        }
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