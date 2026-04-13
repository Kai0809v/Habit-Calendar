package kai.dreamct.habitcalendar.ui.screens.home


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kai.dreamct.habitcalendar.models.CheckInRecord
import kai.dreamct.habitcalendar.models.MOCK_HABITS
import kai.dreamct.habitcalendar.models.HabitType
import kai.dreamct.habitcalendar.ui.components.CalendarView
import java.time.LocalDate
import java.time.YearMonth
import androidx.compose.ui.window.Dialog

import java.time.format.DateTimeFormatter

// @Preview(showBackground = true)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel
) {
    // 1. 观察数据库数据
    // 优化：直接观察 ViewModel 转换好的 UI 数据，UI 层不再处理 Entity
    val uiRecords by viewModel.uiRecords.collectAsState()

    // --- 选中的日期 ---
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }

    //  ViewModel 状态 (日历当前显示的月份)
    val currentMonth by viewModel.currentMonth.collectAsState()

    // 获取当前日期用于标题显示
    val today = remember { LocalDate.now() }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // 1. 顶部随机一言
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
            ) {
//                Icon(
//                    imageVector = Icons.Default.Lightbulb,
//                    contentDescription = null,
//                    modifier = Modifier
//                        .size(24.dp)
//                        .padding(start = 3.dp)
//                )
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("每日一言", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "“自律即自由。”",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            // 2. 月份标题
            // 优化：这里显示的是"今天"的日期，还是"当前日历视图"的月份？
            // 通常日历应用上方显示的是当前选中的月份，这里保持显示当前真实日期
            Text(
                text = "${today.year}年" +
                        " ${today.monthValue}月" +
                        " ${today.dayOfMonth}日",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            MonthHeader(
                currentMonth = currentMonth,
                onPrevious = { viewModel.onPreviousMonth() },
                onNext = { viewModel.onNextMonth() }
            )

            // 3. 核心日历组件
            CalendarView(
                currentMonth = currentMonth,
                records = uiRecords, // 使用来自 ViewModel 的统一数据源
                habits = MOCK_HABITS,
                onDateClick = { date ->
                    // 这里可以弹出 BottomSheet 显示当天详情
                    selectedDate = date
                    println("Clicked: $date")
                }
            )
        }

        // 弹窗逻辑
        if (selectedDate != null) {
            // 筛选出当天的记录
            // 注意：uiRecords 已经是 List<CheckInRecord>，可以直接使用
            val daysRecords = uiRecords.filter { it.dateTime.toLocalDate() == selectedDate }

            DayDetailDialog(
                date = selectedDate!!,
                records = daysRecords,
                habits = MOCK_HABITS,
                onDismiss = { selectedDate = null } // 关闭时清空选中状态
            )
        }

    }
}

// 新增：日期详情弹窗
@Composable
fun DayDetailDialog(
    date: LocalDate,
    records: List<CheckInRecord>,
    habits: List<HabitType>,
    onDismiss: () -> Unit
) {
    // 简单的日期和时间格式化
    // 优化：使用 remember 缓存 Formatter，避免重组时重复创建
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 标题：显示当前日期
                Text(
                    text = "${date.monthValue}月${date.dayOfMonth}日 打卡记录",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                if (records.isEmpty()) {
                    Text("今天还没有打卡哦", color = Color.Gray, modifier = Modifier.padding(vertical = 8.dp))
                } else {
                    // 列表展示每一条记录
                    records.forEach { record ->
                        val habit = habits.find { it.id == record.habitId }
                        if (habit != null) {
                            DetailItem(record = record, habit = habit, formatter = timeFormatter)
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}

// 新增：单条记录的 UI (圆角矩形：左色块 | 时间 | 事件名)
@Composable
fun DetailItem(
    record: CheckInRecord,
    habit: HabitType,
    formatter: DateTimeFormatter
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp)), // 裁剪圆角
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. 左边：事件颜色条
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(12.dp) // 颜色条宽度
                .background(habit.color)
        )

        // 2. 中间：时间
        Text(
            text = record.dateTime.format(formatter),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp),
            color = MaterialTheme.colorScheme.onSurface
        )

        // 3. 右边：事件名称
        Text(
            text = habit.name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.weight(1f))

        // 右侧补一个小图标
        Icon(
            imageVector = habit.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp).size(20.dp)
        )
    }
}
// --- 新增组件：月份导航头 ---
@Composable
fun MonthHeader(
    currentMonth: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // 上个月按钮
        IconButton(onClick = onPrevious) {
            Icon(
                // 注意：根据你的 Compose 版本，图标可能是 Icons.AutoMirrored.Filled.KeyboardArrowLeft
                // 如果报错，尝试 Icons.Default.ChevronLeft
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "上个月"
            )
        }

        // 月份标题 (加粗显示)
        Text(
            text = "${currentMonth.year}年 ${currentMonth.monthValue}月",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        // 下个月按钮
        IconButton(onClick = onNext) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "下个月"
            )
        }
    }
}