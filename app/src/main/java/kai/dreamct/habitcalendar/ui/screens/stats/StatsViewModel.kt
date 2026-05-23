package kai.dreamct.habitcalendar.ui.screens.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kai.dreamct.habitcalendar.data.local.AppDatabase
import kai.dreamct.habitcalendar.data.repository.HabitRepository
import kai.dreamct.habitcalendar.models.HabitType
import kai.dreamct.habitcalendar.models.MOCK_HABITS
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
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
    private val repository: HabitRepository

    // 暴露给 UI 的卡片列表
    val statCards: StateFlow<List<HabitStatData>>

    init {
        val recordDao = AppDatabase.getDatabase(application).recordDao()
        repository = HabitRepository(recordDao)

        // 动态计算统计数据
        statCards = repository.allRecords.map { records ->
            val list = mutableListOf<HabitStatData>()
            val now = LocalDateTime.now()
            val today = LocalDate.now()

            MOCK_HABITS.forEach { habit ->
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
                            // 检查日期是否是连续的
                            // 这里的 checkInDates 已经是降序排列
                            // 比如 [今天, 昨天, 前天...]
                            // 我们从起始日期（今天或昨天）开始逐一核对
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