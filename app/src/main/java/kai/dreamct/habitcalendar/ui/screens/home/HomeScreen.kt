package kai.dreamct.habitcalendar.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.luminance

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kai.dreamct.habitcalendar.TimeRingSpeed
import kai.dreamct.habitcalendar.models.CalendarDisplayMode
import kai.dreamct.habitcalendar.models.CheckInRecord
import kai.dreamct.habitcalendar.models.CheckInType
import kai.dreamct.habitcalendar.models.HabitType
import kai.dreamct.habitcalendar.models.MOCK_HABITS
import kai.dreamct.habitcalendar.ui.components.CalendarView
import kai.dreamct.habitcalendar.ui.components.TimeRingOverlay
import kai.dreamct.habitcalendar.ui.animation.CheckInEvent
import kai.dreamct.habitcalendar.ui.animation.DropletSplashEffect
import kai.dreamct.habitcalendar.ui.animation.animateCheckInProgress
import kai.dreamct.habitcalendar.ui.animation.rememberDayChangeScale
import kai.dreamct.habitcalendar.ui.animation.rememberRemainingDayProgress
import kai.dreamct.habitcalendar.ui.animation.rememberTimeRingTailPulse
import kai.dreamct.habitcalendar.ui.theme.naturalShadow
import kai.dreamct.habitcalendar.ui.theme.layeredBorder
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel
) {
    val uiRecords by viewModel.uiRecords.collectAsState()
    val currentMonth by viewModel.currentMonth.collectAsState()
    val isCalendarExpanded by viewModel.isCalendarExpanded.collectAsState()
    val calendarDisplayMode by viewModel.calendarDisplayMode.collectAsState()
    val trackedHabitIds by viewModel.trackedHabitIds.collectAsState()
    val timeRingEnabled by viewModel.timeRingEnabled.collectAsState()
    val timeRingSpeed by viewModel.timeRingSpeed.collectAsState()
    val checkInEvent by viewModel.lastCheckInEvent.collectAsState()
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

    // 跨天时自动刷新日期，让主界面数据与「今日追踪」卡片进入新的一天
    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            val current = LocalDate.now()
            if (current != today) today = current
        }
    }
    val isShowingTodayMonth = currentMonth == YearMonth.now()
    val scrollState = rememberScrollState()

    // 今日完成数据（包含时长信息，供 DURATION 类型汇总）
    val todayRecords by remember(uiRecords) {
        derivedStateOf { uiRecords.filter { it.dateTime.toLocalDate() == today } }
    }
    // 追踪打卡目标：从现有打卡项目中筛选出被追踪的（设置里未选择时不展示卡片）
    val trackedHabits = MOCK_HABITS.filter { it.id in trackedHabitIds }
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
                // 底部留足空间：底部导航栏(64dp+24dp) + 间距
                .padding(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. 顶部合并卡片（日期 + 每日一言）
            HomeTopCard(today = today)

            // 2. 追踪打卡目标卡片（未设置追踪目标时不展示）
            if (trackedHabits.isNotEmpty()) {
                Column {
                    SectionHeader(title = "今日追踪", subtitle = "完成进度一览")
                    Spacer(modifier = Modifier.height(12.dp))
                    TrackedGoalsCard(
                        goals = trackedHabits,
                        todayRecords = todayRecords,
                        checkInEvent = checkInEvent,
                        today = today,
                        timeRingEnabled = timeRingEnabled,
                        timeRingSpeed = timeRingSpeed
                    )
                }
            }

            // 3. 今日习惯快捷打卡
            TodayHabitsSection(
                habits = MOCK_HABITS,
                todayRecords = todayRecords,
                checkInEvent = checkInEvent,
                onCheckIn = { habit -> viewModel.addCheckIn(habit) },
                onDurationCheckIn = { habit -> durationDialogHabit = habit }
            )

            // 4. 日历卡片
            Column {
                SectionHeader(title = "打卡日历", subtitle = "按月查看打卡记录")
                Spacer(modifier = Modifier.height(12.dp))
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
                    onDateClick = { date -> selectedDate = date },
                    recentCheckIn = checkInEvent
                )
            }
        }

        // 底部抽屉详情
        if (selectedDate != null) {
            val daysRecords = uiRecords.filter { it.dateTime.toLocalDate() == selectedDate }

            ModalBottomSheet(
                onDismissRequest = { selectedDate = null },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                // 不使用内置 dragHandle：Material3 会在其外层套 TooltipBox + clickable，
                // 按压/长按时会画出无圆角的矩形涟漪和「拖动手柄」气泡。
                // 滑块仍可拖动——拖拽手势绑定在整个 sheet 表面上。
                dragHandle = null
            ) {
                // 自绘拖动手柄（视觉与内置一致，但无矩形状态层）
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(32.dp)
                            .height(4.dp)
                            .background(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(2.dp)
                            )
                    )
                }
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

/**
 * 每日一言卡片的三段式渐变，时间环复用同一套配色。
 * 浅色模式下「同色 + 透明度」渐变会混入浅色页面背景而不可见，
 * 因此使用 primary/tertiary/secondary container；暗色模式保持淡出效果。
 */
@Composable
private fun rememberDailyQuoteGradient(): Brush {
    val isLightScheme = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val tertiaryContainer = MaterialTheme.colorScheme.tertiaryContainer
    val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer
    return remember(isLightScheme, primaryContainer, tertiaryContainer, secondaryContainer) {
        Brush.linearGradient(
            colors = if (isLightScheme) {
                listOf(primaryContainer, tertiaryContainer, secondaryContainer)
            } else {
                listOf(primaryContainer, primaryContainer.copy(alpha = 0.6f))
            },
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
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
                    .background(rememberDailyQuoteGradient())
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

// ==================== 追踪打卡目标卡片 ====================

/**
 * 板块小节标题：统一主界面各板块（今日追踪/今日习惯/打卡日历）的标题层级，
 * 形成一致的扫读锚点。
 */
@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * 追踪打卡目标卡片：左侧为总进度圆环（圆环内为任务列表图标，下方 m/n 项），
 * 右侧为各目标的图标 + 名称/百分比 + 进度条。未设置追踪目标时不展示。
 *
 * 开启「今日时间环」后，卡片边缘会叠加一圈剩余时间进度环（见 [TimeRingOverlay]），
 * 日期变为新的一天时卡片伴随一次收缩回弹动画。
 */
@Composable
fun TrackedGoalsCard(
    goals: List<HabitType>,
    todayRecords: List<CheckInRecord>,
    checkInEvent: CheckInEvent? = null,
    today: LocalDate = LocalDate.now(),
    timeRingEnabled: Boolean = true,
    timeRingSpeed: TimeRingSpeed = TimeRingSpeed.NORMAL
) {
    // 各目标的今日进度（0f..1f）
    val goalProgress = goals.map { it to todayProgressOf(it, todayRecords) }
    val completedCount = goalProgress.count { it.second >= 1f }
    val totalCount = goalProgress.size
    val overallProgress = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f
    val allCompleted = completedCount == totalCount
    val ringColor = if (allCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val cardShape = RoundedCornerShape(24.dp)
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    // 今日时间环：跨天缩放反馈 + 随时间推进的剩余时间进度
    val dayChangeScale = rememberDayChangeScale(today)
    val remainingDay = rememberRemainingDayProgress(timeRingEnabled)
    val animatedRemaining by animateFloatAsState(
        targetValue = remainingDay,
        animationSpec = tween(durationMillis = 1_000, easing = LinearEasing),
        label = "TimeRingRemaining"
    )
    val tailPulse = if (timeRingEnabled) {
        rememberTimeRingTailPulse(timeRingSpeed.pulsePeriodMillis)
    } else 0f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = dayChangeScale
                scaleY = dayChangeScale
            }
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .naturalShadow(elevation = 4.dp, shape = cardShape, alpha = 0.07f),
            shape = cardShape,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = layeredBorder()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 左侧较窄容器：圆环进度 + m/n 项
                Column(
                    modifier = Modifier.width(72.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .drawBehind {
                                val strokeWidth = 4.dp.toPx()
                                val ringRadius = (size.minDimension - strokeWidth) / 2

                                // 背景环
                                drawCircle(
                                    color = trackColor,
                                    radius = ringRadius,
                                    style = Stroke(width = strokeWidth)
                                )

                                // 进度环
                                if (overallProgress > 0f) {
                                    drawArc(
                                        color = ringColor,
                                        startAngle = -90f,
                                        sweepAngle = overallProgress * 360f,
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
                        Icon(
                            imageVector = Icons.Default.Checklist,
                            contentDescription = "追踪打卡目标",
                            tint = ringColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "$completedCount/$totalCount 项",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                // 右侧较宽容器：各目标进度列表
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    goalProgress.forEach { (habit, progress) ->
                        TrackedGoalRow(habit = habit, progress = progress, checkInEvent = checkInEvent)
                    }
                }
            }
        }

        // 边缘时间环：外缘与卡片边缘重合，光晕/脉冲允许略微溢出卡片以增强存在感
        if (timeRingEnabled) {
            TimeRingOverlay(
                remaining = animatedRemaining,
                pulse = tailPulse,
                brush = rememberDailyQuoteGradient(),
                cornerRadius = 24.dp,
                strokeWidth = 6.dp,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

/** 追踪目标单行：左侧目标图标，右侧名称/百分比 + 对应颜色进度条 */
@Composable
private fun TrackedGoalRow(
    habit: HabitType,
    progress: Float,
    checkInEvent: CheckInEvent? = null
) {
    // 进度平滑动画，百分比跟随动画值滚动
    // （预留接口：ProgressAnimationStyle 可接入设置切换/关闭，见 ui.animation 包）
    val animatedProgress = animateCheckInProgress(progress)
    val percent = (animatedProgress.coerceIn(0f, 1f) * 100).roundToInt()

    // 水滴溅射触发：仅响应属于当前习惯的打卡事件
    var splashTrigger by remember { mutableStateOf(0L) }
    LaunchedEffect(checkInEvent) {
        if (checkInEvent?.habitId == habit.id) {
            splashTrigger = checkInEvent.seq
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(habit.color.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = habit.icon,
                contentDescription = habit.name,
                tint = habit.color,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Box(modifier = Modifier.weight(1f)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = habit.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelMedium,
                        color = habit.color,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(habit.color.copy(alpha = 0.15f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                            .clip(RoundedCornerShape(3.dp))
                            .background(habit.color)
                    )
                }
            }

            // 水滴溅射层：从进度条末端向外溅射
            DropletSplashEffect(
                trigger = splashTrigger,
                color = habit.color,
                modifier = Modifier.matchParentSize(),
                originFraction = Offset(progress.coerceIn(0f, 1f), 0.8f),
                spreadFraction = 0.9f
            )
        }
    }
}

/** 计算某习惯今日进度（0f..1f），SINGLE 看 0/1，MULTIPLE 看次数，DURATION 看累计时长 */
private fun todayProgressOf(habit: HabitType, todayRecords: List<CheckInRecord>): Float {
    val todayCount = todayRecords.count { it.habitId == habit.id }
    val todayMinutes = todayRecords
        .filter { it.habitId == habit.id }
        .sumOf { it.durationMinutes ?: 0 }
    return when (habit.config.type) {
        CheckInType.SINGLE -> if (todayCount > 0) 1f else 0f
        CheckInType.MULTIPLE ->
            (todayCount.toFloat() / habit.config.dailyTargetCount).coerceIn(0f, 1f)
        CheckInType.DURATION ->
            (todayMinutes.toFloat() / habit.config.dailyTargetMinutes).coerceIn(0f, 1f)
    }
}

@Composable
fun TodayHabitsSection(
    habits: List<HabitType>,
    todayRecords: List<CheckInRecord>,
    checkInEvent: CheckInEvent? = null,
    onCheckIn: (HabitType) -> Unit,
    onDurationCheckIn: (HabitType) -> Unit
) {
    Column {
        SectionHeader(title = "今日习惯", subtitle = "点击快速打卡")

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
                    checkInEvent = checkInEvent,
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
    checkInEvent: CheckInEvent? = null,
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

    // 进度平滑动画（目标值用于完成态判断，绘制用动画值）
    // （预留接口：ProgressAnimationStyle 可接入设置切换/关闭，见 ui.animation 包）
    val animatedProgress = animateCheckInProgress(progress)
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

    // 水滴溅射触发：仅响应属于当前习惯的打卡事件
    var splashTrigger by remember { mutableStateOf(0L) }
    LaunchedEffect(checkInEvent) {
        if (checkInEvent?.habitId == habit.id) {
            splashTrigger = checkInEvent.seq
        }
    }

    Card(
        modifier = Modifier
            .width(108.dp)
            .height(150.dp)
            // 次级卡片：阴影降为 2dp，与大卡（4dp）拉开层级
            .naturalShadow(elevation = 2.dp, shape = RoundedCornerShape(24.dp), alpha = 0.07f)
            .clickable(enabled = canCheckIn, onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = cardBackground),
        border = layeredBorder(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

        Box(modifier = Modifier.fillMaxSize()) {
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
                            if (animatedProgress > 0f) {
                                drawArc(
                                    color = ringColor,
                                    startAngle = -90f,
                                    sweepAngle = (animatedProgress * 360f).coerceAtMost(360f),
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

            // 水滴溅射层：从圆环中心向外溅射
            DropletSplashEffect(
                trigger = splashTrigger,
                color = habit.color,
                modifier = Modifier.matchParentSize(),
                originFraction = Offset(0.5f, 0.36f),
                spreadFraction = 0.55f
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
            // 按打卡项目分组：同一天同一项目的多次打卡合并到一个卡片中展示
            val grouped = records
                .groupBy { it.habitId }
                .mapNotNull { (_, habitRecords) ->
                    val habit = habits.find { it.id == habitRecords.first().habitId }
                        ?: return@mapNotNull null
                    habit to habitRecords.sortedBy { it.dateTime }
                }
                .sortedBy { it.second.first().dateTime }

            grouped.forEach { (habit, habitRecords) ->
                DetailItem(habit = habit, records = habitRecords, formatter = timeFormatter)
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

/**
 * 单个打卡项目的当日详情卡片：
 * 同一天多次打卡合并展示——总次数 + 每次的打卡时间（时长类附带每次时长）。
 */
@Composable
fun DetailItem(
    habit: HabitType,
    records: List<CheckInRecord>,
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
                Spacer(modifier = Modifier.height(8.dp))
                // 每次打卡一行：时间（标签）+ 1 次（普通文本）+ 时长（标签）
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    records.forEach { record ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DetailChip(text = record.dateTime.format(formatter), color = habit.color)
                            Text(
                                text = "1 次",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            record.durationMinutes?.let { minutes ->
                                DetailChip(text = "$minutes 分钟", color = habit.color)
                            }
                        }
                    }
                }
            }

            DetailChip(
                text = if (records.size > 1) "共 ${records.size} 次" else "已完成",
                color = habit.color,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

/** 日期详情中的小标签（时间 / 次数 / 时长共用同一底色样式） */
@Composable
private fun DetailChip(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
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
    onDateClick: (LocalDate) -> Unit,
    recentCheckIn: CheckInEvent? = null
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
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = layeredBorder()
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
                    recentCheckIn = recentCheckIn,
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
    val sampleRecords = listOf(
        CheckInRecord("1", java.time.LocalDateTime.now().withHour(9), sampleHabit.id, 25),
        CheckInRecord("2", java.time.LocalDateTime.now().withHour(20), sampleHabit.id, 30)
    )
    val formatter = DateTimeFormatter.ofPattern("HH:mm")

    MaterialTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            DetailItem(habit = sampleHabit, records = sampleRecords, formatter = formatter)
        }
    }
}
