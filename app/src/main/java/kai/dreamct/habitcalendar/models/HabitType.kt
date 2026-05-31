package kai.dreamct.habitcalendar.models

import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableStateListOf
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

// 常用颜色库
val COMMON_COLORS = listOf(
    Color(0xFFEF5350), // 红色
    Color(0xFFEC407A), // 粉色
    Color(0xFFAB47BC), // 紫色
    Color(0xFF7E57C2), // 深紫
    Color(0xFF5C6BC0), // 靛蓝
    Color(0xFF42A5F5), // 蓝色
    Color(0xFF29B6F6), // 浅蓝
    Color(0xFF26C6DA), // 青色
    Color(0xFF26A69A), // 蓝绿
    Color(0xFF66BB6A), // 绿色
    Color(0xFF9CCC65), // 浅绿
    Color(0xFFD4E157), // 柠檬黄
    Color(0xFFFFEE58), // 黄色
    Color(0xFFFFCA28), // 琥珀色
    Color(0xFFFFA726), // 橙色
    Color(0xFFFF7043), // 深橙
)

// 常用图标库
val COMMON_ICONS = listOf(
    Icons.Default.Book,
    Icons.Default.Psychology,
    Icons.Default.Code,
    Icons.Default.SelfImprovement,
    Icons.Default.Wash,
    Icons.Default.FitnessCenter,
    Icons.Default.Star,
    Icons.Default.Favorite,
    Icons.Default.Brush,
    Icons.Default.MusicNote,
    Icons.Default.DirectionsRun,
    Icons.Default.DirectionsBike,
    Icons.Default.Restaurant,
    Icons.Default.LocalDrink,
    Icons.Default.Bedtime,
    Icons.Default.WbSunny,
    Icons.Default.CheckCircle,
    Icons.Default.Edit,
    Icons.Default.CameraAlt,
    Icons.Default.Coffee
)

// 模拟数据（实际开发中应从 Repository/Room 获取）
val MOCK_HABITS = mutableStateListOf(
    HabitType("1", "阅读", Color(0xFF64B5F6), Icons.Default.Book), // 蓝
    HabitType("2", "学习", Color(0xFF81C784), Icons.Default.Psychology), // 绿
    HabitType("3", "编程", Color(0xFFFFB74D), Icons.Default.Code), // 橙
    HabitType("4", "冥想", Color(0xFFBA68C8), Icons.Default.SelfImprovement), // 紫
    HabitType("5", "洗头", Color(0xFFAED581), Icons.Default.Wash), // 黄
    HabitType("6", "锻炼", Color(0xFFEF5350), Icons.Default.FitnessCenter),
)
