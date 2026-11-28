package kai.dreamct.habitcalendar

import android.content.Context
import kai.dreamct.habitcalendar.models.CalendarDisplayMode
import kai.dreamct.habitcalendar.ui.theme.AppTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 「今日时间环」尾部流动动画速度：周期越短，流动越快 */
enum class TimeRingSpeed(val displayName: String, val pulsePeriodMillis: Int) {
    SLOW("慢", 2800),
    NORMAL("标准", 1600),
    FAST("快", 900)
}

/**
 * 应用级配置存储，基于 SharedPreferences。
 * 使用单例模式保证多个 ViewModel/Composable 共享同一份内存状态。
 */
class Config private constructor(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _calendarDisplayMode = MutableStateFlow(
        CalendarDisplayMode.fromKey(prefs.getString(KEY_CALENDAR_MODE, null))
    )
    val calendarDisplayMode: StateFlow<CalendarDisplayMode> = _calendarDisplayMode.asStateFlow()

    private val _appTheme = MutableStateFlow(
        AppTheme.entries.find { it.name == prefs.getString(KEY_APP_THEME, null) } ?: AppTheme.SOFT_FOCUS
    )
    val appTheme: StateFlow<AppTheme> = _appTheme.asStateFlow()

    /** 追踪打卡目标：被选中的打卡项目 id 集合，首页据此展示今日进度卡片 */
    private val _trackedHabitIds = MutableStateFlow(
        prefs.getString(KEY_TRACKED_HABITS, null)
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()
    )
    val trackedHabitIds: StateFlow<Set<String>> = _trackedHabitIds.asStateFlow()

    /** 今日时间环：是否在「今日追踪」卡片边缘显示剩余时间进度环 */
    private val _timeRingEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_TIME_RING_ENABLED, true)
    )
    val timeRingEnabled: StateFlow<Boolean> = _timeRingEnabled.asStateFlow()

    /** 今日时间环：尾部流动动画速度 */
    private val _timeRingSpeed = MutableStateFlow(
        TimeRingSpeed.entries.find { it.name == prefs.getString(KEY_TIME_RING_SPEED, null) }
            ?: TimeRingSpeed.NORMAL
    )
    val timeRingSpeed: StateFlow<TimeRingSpeed> = _timeRingSpeed.asStateFlow()

    fun setTimeRingEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TIME_RING_ENABLED, enabled).apply()
        _timeRingEnabled.value = enabled
    }

    fun setTimeRingSpeed(speed: TimeRingSpeed) {
        prefs.edit().putString(KEY_TIME_RING_SPEED, speed.name).apply()
        _timeRingSpeed.value = speed
    }

    fun setCalendarDisplayMode(mode: CalendarDisplayMode) {
        prefs.edit().putString(KEY_CALENDAR_MODE, mode.key).apply()
        _calendarDisplayMode.value = mode
    }

    fun setTrackedHabitIds(ids: Set<String>) {
        prefs.edit().putString(
            KEY_TRACKED_HABITS,
            if (ids.isEmpty()) null else ids.joinToString(",")
        ).apply()
        _trackedHabitIds.value = ids
    }

    /** 勾选/取消勾选单个追踪目标 */
    fun toggleTrackedHabit(habitId: String, checked: Boolean) {
        setTrackedHabitIds(if (checked) _trackedHabitIds.value + habitId else _trackedHabitIds.value - habitId)
    }

    fun setAppTheme(theme: AppTheme) {
        prefs.edit().putString(KEY_APP_THEME, theme.name).apply()
        _appTheme.value = theme
    }

    companion object {
        private const val PREFS_NAME = "habit_calendar_settings"
        private const val KEY_CALENDAR_MODE = "calendar_display_mode"
        private const val KEY_APP_THEME = "app_theme"
        private const val KEY_TRACKED_HABITS = "tracked_habit_ids"
        private const val KEY_TIME_RING_ENABLED = "time_ring_enabled"
        private const val KEY_TIME_RING_SPEED = "time_ring_speed"

        @Volatile
        private var INSTANCE: Config? = null

        fun getInstance(context: Context): Config {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Config(context).also { INSTANCE = it }
            }
        }
    }
}
