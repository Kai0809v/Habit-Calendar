package kai.dreamct.habitcalendar.ui.screens.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kai.dreamct.habitcalendar.data.local.AppDatabase
import kai.dreamct.habitcalendar.data.local.entity.RecordEntity
import kai.dreamct.habitcalendar.data.repository.HabitRepository
import kai.dreamct.habitcalendar.models.CheckInRecord
import kai.dreamct.habitcalendar.models.HabitType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.YearMonth

// 为了简单起见，这里直接继承 AndroidViewModel 来获取 Context 初始化数据库
// 在大型项目中，推荐使用 Hilt 进行依赖注入
class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: HabitRepository

    // UI 状态：不再直接暴露数据库实体 (RecordEntity)，而是暴露 UI 模型 (CheckInRecord)
    // 这样做的好处是 UI 层不需要关心数据库的结构，也不需要进行数据转换
    val uiRecords: StateFlow<List<CheckInRecord>>

    /** 新增：管理当前显示的月份 */
    private val _currentMonth = MutableStateFlow(YearMonth.now())
    val currentMonth = _currentMonth.asStateFlow()

    /** 新增：管理日历是否展开的状态，以便同步到外部 UI (如 FAB 隐藏) */
    private val _isCalendarExpanded = MutableStateFlow(false)
    val isCalendarExpanded = _isCalendarExpanded.asStateFlow()

    fun setCalendarExpanded(expanded: Boolean) {
        _isCalendarExpanded.value = expanded
    }

    /** 切换到上个月 */
    fun onPreviousMonth() {
        _currentMonth.update { it.minusMonths(1) }
    }

    /** 切换到下个月 */
    fun onNextMonth() {
        _currentMonth.update { it.plusMonths(1) }
    }

    /** (可选)回到今天的月份 */
    fun jumpToToday() {
        _currentMonth.value = YearMonth.now()
    }


    init {
        val recordDao = AppDatabase.getDatabase(application).recordDao()
        repository = HabitRepository(recordDao)

        // 在这里进行数据转换：Flow<List<RecordEntity>> -> Flow<List<CheckInRecord>>
        uiRecords = repository.allRecords
            .map { entities ->
                entities.map { entity ->
                    CheckInRecord(
                        id = entity.id.toString(),
                        dateTime = entity.checkInTime,
                        habitId = entity.habitId,
                        durationMinutes = entity.durationMinutes
                    )
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )
    }

    // 核心功能：添加打卡记录（支持时长类型）
    fun addCheckIn(habit: HabitType, durationMinutes: Int? = null) {
        viewModelScope.launch {
            val actualDuration = if (habit.isDurationType) {
                durationMinutes ?: habit.config.defaultDurationMinutes
            } else null

            val newRecord = RecordEntity(
                habitId = habit.id,
                checkInTime = LocalDateTime.now(),
                durationMinutes = actualDuration
            )
            repository.insert(newRecord)
            println("DB: 已保存 ${habit.name} at ${newRecord.checkInTime} duration=${actualDuration}")
        }
    }

    // 修改某条记录的时长（时长类打卡用）
    fun updateRecordDuration(recordId: Long, durationMinutes: Int) {
        viewModelScope.launch {
            repository.updateDuration(recordId, durationMinutes)
        }
    }
}