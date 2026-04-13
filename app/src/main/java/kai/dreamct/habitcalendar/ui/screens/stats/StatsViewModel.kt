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
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

// --- 修改点 1：合并后的单一数据模型 ---
data class HabitStatData(
    val habit: HabitType,
    val monthCount: Int,      // 本月累积次数
    val currentMonth: Int,    // 当前月份
    val lastCheckIn: LocalDateTime?, // 上次打卡时间
    val durationString: String // 距离上次的时间描述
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
            val currentMonth = now.monthValue

            // 遍历所有习惯
            MOCK_HABITS.forEach { habit ->

                // 1. 计算本月打卡次数
                val monthCount = records.count {
                    it.habitId == habit.id &&
                            it.checkInTime.monthValue == currentMonth &&
                            it.checkInTime.year == now.year
                }

                // 2. 计算距离上次打卡
                val lastRecord = records
                    .filter { it.habitId == habit.id }
                    .maxByOrNull { it.checkInTime }

                val durationStr = if (lastRecord != null) {
                    calculateDuration(lastRecord.checkInTime, now)
                } else {
                    "从未开始"
                }

                // 3. 合并为一个对象
                list.add(
                    HabitStatData(
                        habit = habit,
                        monthCount = monthCount,
                        currentMonth = currentMonth,
                        lastCheckIn = lastRecord?.checkInTime,
                        durationString = durationStr
                    )
                )
            }
            list // 返回列表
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