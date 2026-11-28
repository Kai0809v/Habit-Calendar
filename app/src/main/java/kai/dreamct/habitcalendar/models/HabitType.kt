package kai.dreamct.habitcalendar.models

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.graphics.vector.ImageVector
import kai.dreamct.habitcalendar.data.local.entity.HabitEntity
import java.time.LocalDate
import java.time.LocalDateTime

enum class CheckInType(val displayName: String) {
    SINGLE("单日单次"),
    MULTIPLE("单日多次"),
    DURATION("时长记录")
}

data class HabitTypeConfig(
    val type: CheckInType = CheckInType.SINGLE,
    val dailyTargetCount: Int = 1,
    val defaultDurationMinutes: Int = 60,
    val dailyTargetMinutes: Int = 120,
    val allowManualDurationEdit: Boolean = true
)

data class HabitType(
    val id: String,
    val name: String,
    val color: Color,
    val icon: ImageVector,
    val config: HabitTypeConfig = HabitTypeConfig()
) {
    val isSingleCheckIn: Boolean get() = config.type == CheckInType.SINGLE
    val isDurationType: Boolean get() = config.type == CheckInType.DURATION
}

data class CheckInRecord(
    val id: String = java.util.UUID.randomUUID().toString(),
    val dateTime: LocalDateTime,
    val habitId: String,
    val durationMinutes: Int? = null
)

data class HabitSummary(
    val habit: HabitType,
    val todayCount: Int,
    val totalCount: Int,
    val todayDurationMinutes: Int,
    val totalDurationMinutes: Int,
    val todayCompletion: Float = 0f,   // 今日完成度 0f..1f
    val totalCompletion: Float = 0f    // 历史平均每日完成度 0f..1f
)

data class ChartDataPoint(
    val label: String,
    val date: LocalDate,
    val values: Map<String, Float>
)

enum class TimeScale(val displayName: String) {
    DAY("日"), WEEK("周"), MONTH("月")
}

enum class ChartMetric(val displayName: String) {
    COUNT("次数"), DURATION("时长"), COMPLETION("完成率")
}

val COMMON_COLORS = listOf(
    Color(0xFFEF5350), Color(0xFFEC407A), Color(0xFFAB47BC), Color(0xFF7E57C2),
    Color(0xFF5C6BC0), Color(0xFF42A5F5), Color(0xFF29B6F6), Color(0xFF26C6DA),
    Color(0xFF26A69A), Color(0xFF66BB6A), Color(0xFF9CCC65), Color(0xFFD4E157),
    Color(0xFFFFEE58), Color(0xFFFFCA28), Color(0xFFFFA726), Color(0xFFFF7043),
)

val COMMON_ICONS = listOf(
    Icons.Default.Book, Icons.Default.Psychology, Icons.Default.Code,
    Icons.Default.SelfImprovement, Icons.Default.Wash, Icons.Default.FitnessCenter,
    Icons.Default.Star, Icons.Default.Favorite, Icons.Default.Brush,
    Icons.Default.MusicNote, Icons.Default.DirectionsRun, Icons.Default.DirectionsBike,
    Icons.Default.Restaurant, Icons.Default.LocalDrink, Icons.Default.Bedtime,
    Icons.Default.WbSunny, Icons.Default.CheckCircle, Icons.Default.Edit,
    Icons.Default.CameraAlt, Icons.Default.Coffee
)

// ---- HabitType <-> HabitEntity 转换 ----

/** HabitType 转 HabitEntity 用于数据库存储 */
fun HabitType.toEntity(sortOrder: Int = 0): HabitEntity {
    val iconIdx = COMMON_ICONS.indexOfFirst { it == this.icon }.coerceAtLeast(0)
    return HabitEntity(
        id = this.id,
        name = this.name,
        colorArgb = this.color.toArgb().toLong(),
        iconIndex = iconIdx,
        typeName = this.config.type.name,
        dailyTargetCount = this.config.dailyTargetCount,
        defaultDurationMinutes = this.config.defaultDurationMinutes,
        dailyTargetMinutes = this.config.dailyTargetMinutes,
        allowManualDurationEdit = this.config.allowManualDurationEdit,
        sortOrder = sortOrder
    )
}

/** HabitEntity 转 HabitType 用于 UI 层 */
fun HabitEntity.toHabitType(): HabitType {
    val type = runCatching { CheckInType.valueOf(this.typeName) }.getOrNull() ?: CheckInType.SINGLE
    val icon = COMMON_ICONS.getOrElse(this.iconIndex) { COMMON_ICONS[0] }
    val color = Color(this.colorArgb.toInt())
    return HabitType(
        id = this.id,
        name = this.name,
        color = color,
        icon = icon,
        config = HabitTypeConfig(
            type = type,
            dailyTargetCount = this.dailyTargetCount,
            defaultDurationMinutes = this.defaultDurationMinutes,
            dailyTargetMinutes = this.dailyTargetMinutes,
            allowManualDurationEdit = this.allowManualDurationEdit
        )
    )
}

// 默认习惯列表，首次启动时作为种子数据写入数据库
val DEFAULT_HABITS = listOf(
    HabitType(
        id = "1", name = "阅读", color = Color(0xFF64B5F6), icon = Icons.Default.Book,
        config = HabitTypeConfig(type = CheckInType.SINGLE)
    ),
    HabitType(
        id = "2", name = "学习", color = Color(0xFF81C784), icon = Icons.Default.Psychology,
        config = HabitTypeConfig(
            type = CheckInType.DURATION,
            defaultDurationMinutes = 60,
            dailyTargetMinutes = 180,
            dailyTargetCount = 3,
            allowManualDurationEdit = true
        )
    ),
    HabitType(
        id = "3", name = "编程", color = Color(0xFFFFB74D), icon = Icons.Default.Code,
        config = HabitTypeConfig(type = CheckInType.MULTIPLE, dailyTargetCount = 3)
    ),
    HabitType(
        id = "4", name = "冥想", color = Color(0xFFBA68C8), icon = Icons.Default.SelfImprovement,
        config = HabitTypeConfig(type = CheckInType.SINGLE)
    ),
    HabitType(
        id = "5", name = "洗头", color = Color(0xFFAED581), icon = Icons.Default.Wash,
        config = HabitTypeConfig(type = CheckInType.SINGLE)
    ),
    HabitType(
        id = "6", name = "锻炼", color = Color(0xFFEF5350), icon = Icons.Default.FitnessCenter,
        config = HabitTypeConfig(type = CheckInType.MULTIPLE, dailyTargetCount = 2)
    ),
)

/** 运行时可变的习惯列表，由 HomeViewModel 从数据库加载后填充 */
val MOCK_HABITS = mutableStateListOf<HabitType>()
