package kai.dreamct.habitcalendar.models

/**
 * 日历日期单元格的显示样式
 */
enum class CalendarDisplayMode(
    val key: String,
    val displayName: String,
    val description: String
) {
    DOTS(
        key = "dots",
        displayName = "圆点样式",
        description = "数字下方用小圆点表示当天打卡记录"
    ),
    PIE(
        key = "pie",
        displayName = "扇形样式",
        description = "用彩色扇形填充表示当天打卡记录"
    );

    companion object {
        fun fromKey(key: String?): CalendarDisplayMode {
            return entries.find { it.key == key } ?: DOTS
        }
    }
}
