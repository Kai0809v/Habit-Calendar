package kai.dreamct.habitcalendar.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kai.dreamct.habitcalendar.models.CalendarDisplayMode
import kai.dreamct.habitcalendar.models.CheckInRecord
import kai.dreamct.habitcalendar.models.CheckInType
import kai.dreamct.habitcalendar.models.HabitType
import kai.dreamct.habitcalendar.models.MOCK_HABITS
import kai.dreamct.habitcalendar.ui.components.CalendarView
import kai.dreamct.habitcalendar.ui.theme.naturalShadow
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel
) {
    val uiRecords by viewModel.uiRecords.collectAsState()
    val currentMonth by viewModel.currentMonth.collectAsState()
    val isCalendarExpanded by viewModel.isCalendarExpanded.collectAsState()
    val calendarDisplayMode by viewModel.calendarDisplayMode.collectAsState()
    val sheetState = rememberModalBottomSheetState()
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }

    val expansionProgress by animateFloatAsState(
        targetValue = if (isCalendarExpanded) 1f else 0f,
        animationSpec = spring(
            stiffness = Spring.StiffnessLow,
            dampingRatio = Spring.DampingRatioMediumBouncy
        ),
        label = "ExpansionProgress"
    )

    val today = remember { LocalDate.now() }
    val isShowingTodayMonth = currentMonth == YearMonth.now()
    val scrollState = rememberScrollState()

    // 今日完成数据（包含时长信息，供 DURATION 类型汇总）
    val todayRecords by remember(uiRecords) {
        derivedStateOf { uiRecords.filter { it.dateTime.toLocalDate() == today } }
    }
    // 时长输入对话框当前关联的习惯（非 null 即显示对话框）
    var durationDialogHabit by remember { mutableStateOf<HabitType?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 20.dp)
                .padding(top = 24.dp)
                // 底部留足空间：底部导航栏(64dp+24dp) + 打卡卡片区(142dp) + 间距
                .padding(bottom = 280.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. 顶部合并卡片（日期 + 每日一言）
            HomeTopCard(today = today)

            // 2. 日历卡片（页面主体）
            CalendarCard(
                currentMonth = currentMonth,
                isExpanded = isCalendarExpanded,
                expansionProgress = expansionProgress,
                records = uiRecords,
                habits = MOCK_HABITS,
                displayMode = calendarDisplayMode,
                showJumpButton = !isShowingTodayMonth,
                onPreviousMonth = { viewModel.onPreviousMonth() },
                onNextMonth = { viewModel.onNextMonth() },
                onJumpToToday = { viewModel.jumpToToday() },
                onToggleExpand = { viewModel.setCalendarExpanded(!isCalendarExpanded) },
                onDateClick = { date -> selectedDate = date }
            )

            // 3. 今日习惯快捷打卡
            TodayHabitsSection(
                habits = MOCK_HABITS,
                todayRecords = todayRecords,
                onCheckIn = { habit -> viewModel.addCheckIn(habit) },
                onDurationCheckIn = { habit -> durationDialogHabit = habit }
            )
        }

        // 底部抽屉详情
        if (selectedDate != null) {
            val daysRecords = uiRecords.filter { it.dateTime.toLocalDate() == selectedDate }

            ModalBottomSheet(
                onDismissRequest = { selectedDate = null },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                dragHandle = { BottomSheetDefaults.DragHandle() }
            ) {
                DayDetailContent(
                    date = selectedDate!!,
                    records = daysRecords,
                    habits = MOCK_HABITS
                )
            }
        }

        // 时长记录类习惯的打卡对话框
        durationDialogHabit?.let { habit ->
            DurationInputDialog(
                habit = habit,
                onDismiss = { durationDialogHabit = null },
                onConfirm = { minutes ->
                    viewModel.addCheckIn(habit = habit, durationMinutes = minutes)
                    durationDialogHabit = null
                }
            )
        }
    }
}

@Composable
fun HomeTopCard(today: LocalDate) {
    val greeting = when (java.time.LocalTime.now().hour) {
        in 5..11 -> "早上好"
        in 12..17 -> "下午好"
        else -> "晚上好"
    }

    val weekDay = when (today.dayOfWeek.value) {
        1 -> "周一"
        2 -> "周二"
        3 -> "周三"
        4 -> "周四"
        5 -> "周五"
        6 -> "周六"
        else -> "周日"
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // 日期 + 问候：拉大对比，日期作为页面主标题
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = "${today.monthValue}月${today.dayOfMonth}日",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                letterSpacing = (-0.5).sp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "$weekDay · $greeting",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 每日一言：独立卡片，柔和渐变背景，避免卡片嵌套
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✦",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "每日一言",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "勉力躬行，力求上乘",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun TodayHabitsSection(
    habits: List<HabitType>,
    todayRecords: List<CheckInRecord>,
    onCheckIn: (HabitType) -> Unit,
    onDurationCheckIn: (HabitType) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "今日习惯",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "点击快速打卡",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(habits, key = { it.id }) { habit ->
                // 今日该习惯的打卡次数（SINGLE / MULTIPLE 用）
                val todayCount = todayRecords.count { it.habitId == habit.id }
                // 今日该习惯累计时长分钟（DURATION 用，汇总所有记录的 durationMinutes）
                val todayMinutes = todayRecords
                    .filter { it.habitId == habit.id }
                    .sumOf { it.durationMinutes ?: 0 }
                // 根据打卡类型决定点击行为：时长类型弹出输入框，其余直接打卡
                val onClick: () -> Unit = when (habit.config.type) {
                    CheckInType.DURATION -> { { onDurationCheckIn(habit) } }
                    else -> { { onCheckIn(habit) } }
                }
                HabitQuickCard(
                    habit = habit,
                    todayCount = todayCount,
                    todayMinutes = todayMinutes,
                    onClick = onClick
                )
            }
        }
    }
}

@Composable
fun HabitQuickCard(
    habit: HabitType,
    todayCount: Int,
    todayMinutes: Int,
    onClick: () -> Unit
) {
    val config = habit.config
    val progress: Float
    val progressText: String
    val canCheckIn: Boolean

    when (config.type) {
        CheckInType.SINGLE -> {
            val done = todayCount > 0
            progress = if (done) 1f else 0f
            progressText = "${if (done) 1 else 0}/1"
            canCheckIn = !done
        }
        CheckInType.MULTIPLE -> {
            val target = config.dailyTargetCount
            progress = (todayCount.toFloat() / target).coerceIn(0f, 1f)
            progressText = "$todayCount/$target"
            canCheckIn = todayCount < target
        }
        CheckInType.DURATION -> {
            val target = config.dailyTargetMinutes
            progress = (todayMinutes.toFloat() / target).coerceIn(0f, 1f)
            progressText = formatDurationProgress(todayMinutes, target)
            canCheckIn = true
        }
    }

    val isCompleted = progress >= 1f
    val ringColor = if (isCompleted) MaterialTheme.colorScheme.secondary else habit.color
    val cardBackground = if (isCompleted) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val contentColor = if (isCompleted) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Card(
        modifier = Modifier
            .width(108.dp)
            .height(150.dp)
            .clickable(enabled = canCheckIn, onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = cardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isCompleted) 0.dp else 1.dp)
    ) {
        val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // 图标 + 环形进度
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .drawBehind {
                        val strokeWidth = 3.5.dp.toPx()
                        val ringRadius = (size.minDimension - strokeWidth) / 2

                        // 背景环
                        drawCircle(
                            color = trackColor,
                            radius = ringRadius,
                            style = Stroke(width = strokeWidth)
                        )

                        // 进度环
                        if (progress > 0f) {
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = progress * 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidth),
                                topLeft = Offset(
                                    (size.width - ringRadius * 2) / 2,
                                    (size.height - ringRadius * 2) / 2
                                ),
                                size = Size(ringRadius * 2, ringRadius * 2)
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            ringColor.copy(alpha = 0.12f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCompleted) Icons.Default.Check else habit.icon,
                        contentDescription = habit.name,
                        tint = ringColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = habit.name,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = progressText,
                style = MaterialTheme.typography.labelSmall,
                color = if (isCompleted) MaterialTheme.colorScheme.secondary
                       else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

// 格式化时长类打卡的进度文本，例如 "2h 0m / 3h"
private fun formatDurationProgress(minutes: Int, targetMinutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    val targetH = targetMinutes / 60
    val targetM = targetMinutes % 60
    val currentStr = if (h > 0) "${h}h ${m}m" else "${m}m"
    val targetStr = when {
        targetH > 0 && targetM > 0 -> "${targetH}h ${targetM}m"
        targetH > 0 -> "${targetH}h"
        else -> "${targetM}m"
    }
    return "$currentStr / $targetStr"
}

// 时长记录类打卡的输入对话框
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DurationInputDialog(
    habit: HabitType,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val config = habit.config
    // 默认值取习惯配置中的默认时长
    var minutesText by remember {
        mutableStateOf(config.defaultDurationMinutes.toString())
    }
    // 是否允许手动编辑时长
    val isEditable = config.allowManualDurationEdit

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "打卡 - ${habit.name}") },
        text = {
            Column {
                Text(
                    text = "时长（分钟）",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { input ->
                        if (isEditable) {
                            // 仅允许输入数字，最多 4 位
                            minutesText = input.filter { it.isDigit() }.take(4)
                        }
                    },
                    enabled = isEditable,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                if (!isEditable) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "当前习惯不可编辑时长，使用默认时长",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val minutes = minutesText.toIntOrNull() ?: config.defaultDurationMinutes
                onConfirm(minutes)
            }) {
                Text("确认")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@Composable
fun DayDetailContent(
    date: LocalDate,
    records: List<CheckInRecord>,
    habits: List<HabitType>
) {
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val weekDay = when (date.dayOfWeek.value) {
        1 -> "周一"
        2 -> "周二"
        3 -> "周三"
        4 -> "周四"
        5 -> "周五"
        6 -> "周六"
        else -> "周日"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 48.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "${date.monthValue}月${date.dayOfMonth}日",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = weekDay,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${records.size} 次打卡",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (records.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "今天还没有打卡哦",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }
        } else {
            records.sortedBy { it.dateTime }.forEach { record ->
                val habit = habits.find { it.id == record.habitId }
                if (habit != null) {
                    DetailItem(record = record, habit = habit, formatter = timeFormatter)
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
fun DetailItem(
    record: CheckInRecord,
    habit: HabitType,
    formatter: DateTimeFormatter
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
        ),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(habit.color.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = habit.icon,
                    contentDescription = null,
                    tint = habit.color,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = record.dateTime.format(formatter),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = habit.color.copy(alpha = 0.12f),
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text(
                    text = "已完成",
                    style = MaterialTheme.typography.labelMedium,
                    color = habit.color,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun MonthHeader(
    currentMonth: YearMonth,
    showJumpButton: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onJumpToToday: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "${currentMonth.year}年 ${currentMonth.monthValue}月",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // 回到今天按钮
            AnimatedVisibility(
                visible = showJumpButton,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    IconButton(onClick = onJumpToToday, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Default.Today,
                            contentDescription = "回到今天",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(36.dp)
            ) {
                IconButton(onClick = onPrevious, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "上个月",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(36.dp)
            ) {
                IconButton(onClick = onNext, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "下个月",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CalendarCard(
    currentMonth: YearMonth,
    isExpanded: Boolean,
    expansionProgress: Float,
    records: List<CheckInRecord>,
    habits: List<HabitType>,
    displayMode: CalendarDisplayMode,
    showJumpButton: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToToday: () -> Unit,
    onToggleExpand: () -> Unit,
    onDateClick: (LocalDate) -> Unit
) {
    val cardShape = RoundedCornerShape(28.dp)
    val calendarScale by animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0.98f,
        animationSpec = spring(
            stiffness = Spring.StiffnessMedium,
            dampingRatio = Spring.DampingRatioMediumBouncy
        ),
        label = "CalendarScale"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .naturalShadow(elevation = 4.dp, shape = cardShape, alpha = 0.07f),
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            MonthHeader(
                currentMonth = currentMonth,
                showJumpButton = showJumpButton,
                onPrevious = onPreviousMonth,
                onNext = onNextMonth,
                onJumpToToday = onJumpToToday
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = calendarScale
                        scaleY = calendarScale
                    }
            ) {
                CalendarView(
                    currentMonth = currentMonth,
                    records = records,
                    habits = habits,
                    progressProvider = { expansionProgress },
                    displayMode = displayMode,
                    onDateClick = onDateClick
                )

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val icon = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown
                    val desc = if (isExpanded) "折叠" else "展开"
                    IconButton(
                        onClick = onToggleExpand,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = desc,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

// ==================== Previews ====================

@Preview(showBackground = true)
@Composable
fun HomeTopCardPreview() {
    MaterialTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            HomeTopCard(today = LocalDate.now())
        }
    }
}

@Preview(showBackground = true)
@Composable
fun TodayHabitsSectionPreview() {
    MaterialTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            TodayHabitsSection(
                habits = MOCK_HABITS,
                todayRecords = listOf(
                    // SINGLE（阅读）：已打卡 1 次
                    CheckInRecord(
                        id = "p1",
                        dateTime = java.time.LocalDateTime.now(),
                        habitId = MOCK_HABITS.first().id
                    ),
                    // MULTIPLE（编程）：已打卡 2 次，目标 3
                    CheckInRecord(
                        id = "p2",
                        dateTime = java.time.LocalDateTime.now(),
                        habitId = MOCK_HABITS[2].id
                    ),
                    CheckInRecord(
                        id = "p3",
                        dateTime = java.time.LocalDateTime.now(),
                        habitId = MOCK_HABITS[2].id
                    ),
                    // DURATION（学习）：累计 120 分钟，目标 180
                    CheckInRecord(
                        id = "p4",
                        dateTime = java.time.LocalDateTime.now(),
                        habitId = MOCK_HABITS[1].id,
                        durationMinutes = 120
                    )
                ),
                onCheckIn = {},
                onDurationCheckIn = {}
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DetailItemPreview() {
    val sampleHabit = MOCK_HABITS.first()
    val sampleRecord = CheckInRecord("1", java.time.LocalDateTime.now(), sampleHabit.id)
    val formatter = DateTimeFormatter.ofPattern("HH:mm")

    MaterialTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            DetailItem(record = sampleRecord, habit = sampleHabit, formatter = formatter)
        }
    }
}
