package kai.dreamct.habitcalendar.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 习惯配置实体 —— 持久化存储习惯的类型、目标、颜色、图标等配置
 * colorArgb: Color.toArgb() 的 Long 值
 * iconIndex: 在 COMMON_ICONS 列表中的索引
 * typeName: CheckInType 枚举名
 */
@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorArgb: Long,
    val iconIndex: Int,
    val typeName: String,
    val dailyTargetCount: Int,
    val defaultDurationMinutes: Int,
    val dailyTargetMinutes: Int,
    val allowManualDurationEdit: Boolean,
    val sortOrder: Int = 0
)
