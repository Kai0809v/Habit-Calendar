package kai.dreamct.habitcalendar.ui.screens.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kai.dreamct.habitcalendar.Config
import kai.dreamct.habitcalendar.data.local.AppDatabase
import kai.dreamct.habitcalendar.data.local.entity.RecordEntity
import kai.dreamct.habitcalendar.data.repository.HabitRepository
import kai.dreamct.habitcalendar.models.CalendarDisplayMode
import kai.dreamct.habitcalendar.models.CheckInRecord
import kai.dreamct.habitcalendar.models.DEFAULT_HABITS
import kai.dreamct.habitcalendar.models.HabitType
import kai.dreamct.habitcalendar.models.MOCK_HABITS
import kai.dreamct.habitcalendar.models.toEntity
import kai.dreamct.habitcalendar.models.toHabitType
import kai.dreamct.habitcalendar.ui.animation.CheckInEvent
import kotlinx.coroutines.delay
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
    private val config: Config = Config.getInstance(application)

    // UI 状态：不再直接暴露数据库实体 (RecordEntity)，而是暴露 UI 模型 (CheckInRecord)
    // 这样做的好处是 UI 层不需要关心数据库的结构，也不需要进行数据转换
    val uiRecords: StateFlow<List<CheckInRecord>>

    /** 新增：管理当前显示的月份 */
    private val _currentMonth = MutableStateFlow(YearMonth.now())
    val currentMonth = _currentMonth.asStateFlow()

    /** 新增：管理日历是否展开的状态，以便同步到外部 UI (如 FAB 隐藏) */
    private val _isCalendarExpanded = MutableStateFlow(false)
    val isCalendarExpanded = _isCalendarExpanded.asStateFlow()

    /** 日历显示模式：启动时从设置中读取，后续变更会同步到 UI */
    val calendarDisplayMode = config.calendarDisplayMode

    /** 追踪打卡目标：用户在设置中选择要追踪的打卡项目 id 集合 */
    val trackedHabitIds = config.trackedHabitIds

    /** 今日时间环：是否显示 / 尾部动画速度（设置-个性化） */
    val timeRingEnabled = config.timeRingEnabled
    val timeRingSpeed = config.timeRingSpeed

    /** 最近一次打卡事件：驱动主界面打卡反馈动画（水滴溅射 / 日历单元格动画） */
    private val _lastCheckInEvent = MutableStateFlow<CheckInEvent?>(null)
    val lastCheckInEvent = _lastCheckInEvent.asStateFlow()

    fun setCalendarExpanded(expanded: Boolean) {
        _isCalendarExpanded.value = expanded
    }

    /** 更新日历显示模式 */
    fun setCalendarDisplayMode(mode: CalendarDisplayMode) {
        config.setCalendarDisplayMode(mode)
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
        val db = AppDatabase.getDatabase(application)
        val recordDao = db.recordDao()
        val habitDao = db.habitDao()
        repository = HabitRepository(recordDao, habitDao)

        // 从数据库加载习惯配置到 MOCK_HABITS；首次启动时写入种子数据
        viewModelScope.launch {
            val entities = repository.getAllHabitsOnce()
            if (entities.isEmpty()) {
                // 首次启动：将默认习惯写入数据库
                DEFAULT_HABITS.forEachIndexed { index, habit ->
                    repository.upsertHabit(habit.toEntity(index))
                }
                MOCK_HABITS.clear()
                MOCK_HABITS.addAll(DEFAULT_HABITS)
            } else {
                MOCK_HABITS.clear()
                MOCK_HABITS.addAll(entities.map { it.toHabitType() })
            }
        }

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
            // 触发打卡反馈动画；动画播完后清除事件，避免回到主页时重播旧动画
            val event = CheckInEvent(
                habitId = habit.id,
                dateTime = newRecord.checkInTime,
                seq = System.nanoTime()
            )
            _lastCheckInEvent.value = event
            delay(1500)
            if (_lastCheckInEvent.value?.seq == event.seq) {
                _lastCheckInEvent.value = null
            }
        }
    }

    // 修改某条记录的时长（时长类打卡用）
    fun updateRecordDuration(recordId: Long, durationMinutes: Int) {
        viewModelScope.launch {
            repository.updateDuration(recordId, durationMinutes)
        }
    }

    // 保存习惯配置变更到数据库并同步 MOCK_HABITS
    fun saveHabit(habit: HabitType) {
        viewModelScope.launch {
            val sortOrder = MOCK_HABITS.indexOfFirst { it.id == habit.id }.coerceAtLeast(0)
            repository.upsertHabit(habit.toEntity(sortOrder))
            val index = MOCK_HABITS.indexOfFirst { it.id == habit.id }
            if (index >= 0) {
                MOCK_HABITS[index] = habit
            } else {
                MOCK_HABITS.add(habit)
            }
        }
    }

    // 删除习惯（同时从数据库和 MOCK_HABITS 移除）
    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            repository.deleteHabit(habitId)
            MOCK_HABITS.removeAll { it.id == habitId }
        }
    }
}