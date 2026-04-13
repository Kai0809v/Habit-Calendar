package kai.dreamct.habitcalendar.models

import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import java.time.LocalDate
import java.time.LocalDateTime

// 习惯类型（例如：读书、运动）
data class HabitType(
    val id: String,
    val name: String,
    val color: Color,
    val icon: ImageVector
)

// 打卡记录
data class CheckInRecord(
    val id: String = java.util.UUID.randomUUID().toString(),
    val dateTime: LocalDateTime,
    val habitId: String
)

// 模拟数据（实际开发中应从 Repository/Room 获取）
val MOCK_HABITS = listOf(
    HabitType("1", "阅读", Color(0xFF64B5F6), Icons.Default.Book), // 蓝
    HabitType("2", "学习", Color(0xFF81C784), Icons.Default.Psychology), // 绿
    HabitType("3", "编程", Color(0xFFFFB74D), Icons.Default.Code), // 橙
    HabitType("4", "冥想", Color(0xFFBA68C8), Icons.Default.SelfImprovement), // 紫
    HabitType("5", "洗头", Color(0xFFAED581), Icons.Default.Wash), // 黄
    HabitType("6", "锻炼", Color(0xFFEF5350), Icons.Default.FitnessCenter),
)