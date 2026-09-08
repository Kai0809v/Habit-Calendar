package kai.dreamct.habitcalendar

import android.content.Context
import kai.dreamct.habitcalendar.models.CalendarDisplayMode
import kai.dreamct.habitcalendar.ui.theme.AppTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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

    fun setCalendarDisplayMode(mode: CalendarDisplayMode) {
        prefs.edit().putString(KEY_CALENDAR_MODE, mode.key).apply()
        _calendarDisplayMode.value = mode
    }

    fun setAppTheme(theme: AppTheme) {
        prefs.edit().putString(KEY_APP_THEME, theme.name).apply()
        _appTheme.value = theme
    }

    companion object {
        private const val PREFS_NAME = "habit_calendar_settings"
        private const val KEY_CALENDAR_MODE = "calendar_display_mode"
        private const val KEY_APP_THEME = "app_theme"

        @Volatile
        private var INSTANCE: Config? = null

        fun getInstance(context: Context): Config {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Config(context).also { INSTANCE = it }
            }
        }
    }
}
