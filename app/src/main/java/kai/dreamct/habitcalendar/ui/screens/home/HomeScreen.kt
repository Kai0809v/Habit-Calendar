package kai.dreamct.habitcalendar.ui.screens.home


import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kai.dreamct.habitcalendar.models.CheckInRecord
import kai.dreamct.habitcalendar.models.MOCK_HABITS
import kai.dreamct.habitcalendar.models.HabitType
import kai.dreamct.habitcalendar.ui.components.CalendarView
import kai.dreamct.habitcalendar.ui.theme.naturalShadow
import java.time.LocalDate
import java.time.YearMonth
import androidx.compose.ui.window.Dialog

import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel
) {
    // 1. 观察数据库数据
    val uiRecords by viewModel.uiRecords.collectAsState()

    // --- 选中的日期 ---
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    val sheetState = rememberModalBottomSheetState()

    //  ViewModel 状态 (日历当前显示的月份)
    val currentMonth by viewModel.currentMonth.collectAsState()

    // --- 日历折叠状态 (连接到 ViewModel) ---
    val isCalendarExpanded by viewModel.isCalendarExpanded.collectAsState()

    // 获取当前日期用于标题显示
    val today = remember { LocalDate.now() }
    val isShowingTodayMonth = currentMonth == YearMonth.now()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .padding(bottom = 112.dp) // 增加高度避让 (64 + 24 + 24)
        ) {
            // 1. 顶部：欢迎语和日期 (更现代的 Header)
            HomeHeader(
                today = today,
                showJumpButton = !isShowingTodayMonth,
                onJumpToToday = { viewModel.jumpToToday() }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 2. 每日一言 (同步日历状态)
            QuoteCard(isExpanded = isCalendarExpanded)

            Spacer(modifier = Modifier.height(24.dp))

            // 3. 月份导航与标题
            MonthHeader(
                currentMonth = currentMonth,
                onPrevious = { viewModel.onPreviousMonth() },
                onNext = { viewModel.onNextMonth() }
            )

            // 4. 核心日历组件
            val calendarScale by animateFloatAsState(targetValue = if (isCalendarExpanded) 1f else 0.98f)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(calendarScale)
                    .animateContentSize() // 展开/折叠动画
            ) {
                CalendarView(
                    currentMonth = currentMonth,
                    records = uiRecords,
                    habits = MOCK_HABITS,
                    isExpanded = isCalendarExpanded,
                    onDateClick = { date ->
                        selectedDate = date
                    }
                )

                // 展开/折叠切换按钮
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = { viewModel.setCalendarExpanded(!isCalendarExpanded) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (isCalendarExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (isCalendarExpanded) "折叠" else "展开",
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }

        // 5. 底部抽屉 (代替 Dialog)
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
    }
}

@Composable
fun HomeHeader(
    today: LocalDate,
    showJumpButton: Boolean,
    onJumpToToday: () -> Unit
) {
    val greeting = when (java.time.LocalTime.now().hour) {
        in 5..11 -> "早上好"
        in 12..17 -> "下午好"
        else -> "晚上好"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = greeting,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${today.monthValue}月${today.dayOfMonth}日",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // 回到今天按钮 (仅在非本月时显示)
        AnimatedVisibility(
            visible = showJumpButton,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            FilledTonalIconButton(
                onClick = onJumpToToday,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Today,
                    contentDescription = "回到今天",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
fun QuoteCard(isExpanded: Boolean) {
    val padding by animateDpAsState(targetValue = if (isExpanded) 20.dp else 12.dp)
    val cardShape = RoundedCornerShape(24.dp)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .naturalShadow(elevation = 8.dp, shape = cardShape)
            .animateContentSize(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
        ),
        shape = cardShape
    ) {
        Row(
            modifier = Modifier.padding(padding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(if (isExpanded) 40.dp else 32.dp)
                    .background(MaterialTheme.colorScheme.secondary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Lightbulb,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.size(if (isExpanded) 20.dp else 16.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                if (isExpanded) {
                    Text(
                        text = "每日一言",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                    )
                }
                Text(
                    text = "“自律即自由。”",
                    style = if (isExpanded) MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium) else MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
fun DayDetailContent(
    date: LocalDate,
    records: List<CheckInRecord>,
    habits: List<HabitType>
) {
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 48.dp) // 给底部留点空间
    ) {
        Text(
            text = "${date.monthValue}月${date.dayOfMonth}日 打卡记录",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        if (records.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "今天还没有打卡哦",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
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
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .height(IntrinsicSize.Min), // 让 Row 紧贴内容高度，方便画垂直条
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. 左侧粗色块
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .fillMaxHeight()
                    .background(habit.color)
            )

            Row(
                modifier = Modifier
                    .padding(12.dp)
                    .weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 2. 图标背景
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(habit.color.copy(alpha = 0.2f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = habit.icon,
                        contentDescription = null,
                        tint = habit.color,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                // 3. 标题和时间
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

                // 4. 右侧状态
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = habit.color,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// --- 新增组件：月份导航头 ---
@Composable
fun MonthHeader(
    currentMonth: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.padding(bottom = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // 上个月按钮
            IconButton(onClick = onPrevious) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "上个月",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            // 月份标题 (加粗显示)
            Text(
                text = "${currentMonth.year}年 ${currentMonth.monthValue}月",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // 下个月按钮
            IconButton(onClick = onNext) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "下个月",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HomeHeaderPreview() {
    MaterialTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            HomeHeader(
                today = LocalDate.now(),
                showJumpButton = true,
                onJumpToToday = {}
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun QuoteCardPreview() {
    MaterialTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            QuoteCard(isExpanded = true)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun QuoteCardShrunkPreview() {
    MaterialTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            QuoteCard(isExpanded = false)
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
