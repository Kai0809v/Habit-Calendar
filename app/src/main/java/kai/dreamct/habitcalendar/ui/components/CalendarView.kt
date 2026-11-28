package kai.dreamct.habitcalendar.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.minDimension
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import kai.dreamct.habitcalendar.models.CalendarDisplayMode
import kai.dreamct.habitcalendar.models.CheckInRecord
import kai.dreamct.habitcalendar.models.HabitType
import kai.dreamct.habitcalendar.ui.animation.CheckInEvent
import kai.dreamct.habitcalendar.ui.animation.DotsCoverShrinkAnimation
import kai.dreamct.habitcalendar.ui.animation.PieSweepAnimation
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarView(
    currentMonth: YearMonth,
    records: List<CheckInRecord>,
    habits: List<HabitType>,
    progressProvider: () -> Float,
    displayMode: CalendarDisplayMode = CalendarDisplayMode.DOTS,
    recentCheckIn: CheckInEvent? = null,
    onDateClick: (LocalDate) -> Unit,
) {
    val recordsMap = remember(records) {
        records.groupBy { it.dateTime.toLocalDate() }
    }
    // 用 toList() 作为 key：MOCK_HABITS 是 mutableStateListOf，引用不变但内容会变
    val habitsSnapshot = habits.toList()
    val habitColorMap = remember(habitsSnapshot) {
        habitsSnapshot.associate { it.id to it.color }
    }

    val daysInMonth = currentMonth.lengthOfMonth()
    val firstDayOfWeek = currentMonth.atDay(1).dayOfWeek.value % 7
    val today = LocalDate.now()
    val density = LocalDensity.current

    val totalCells = firstDayOfWeek + daysInMonth
    val totalRows = (totalCells + 6) / 7
    val rowHeightDp = 54.dp
    val rowHeightPx = with(density) { rowHeightDp.toPx() }

    val startRowIndex = remember(currentMonth, totalRows) {
        if (currentMonth == YearMonth.now()) {
            val todayRow = (firstDayOfWeek + today.dayOfMonth - 1) / 7
            (todayRow - 1).coerceAtLeast(0).coerceAtMost(totalRows - 2)
        } else {
            (totalRows - 2).coerceAtLeast(0)
        }
    }
    val targetTranslationY = startRowIndex * rowHeightPx

    Column {
        val weekDays = remember { listOf("日", "一", "二", "三", "四", "五", "六") }
        Row(Modifier.fillMaxWidth()) {
            weekDays.forEach {
                Text(
                    text = it,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }

        val warmUpPrimary = MaterialTheme.colorScheme.primary
        val warmUpSecondary = MaterialTheme.colorScheme.secondary
        Box(
            modifier = Modifier
                .size(1.dp)
                .graphicsLayer { alpha = 0.01f }
                .drawBehind {
                    drawCircle(color = warmUpPrimary)
                    drawArc(
                        color = warmUpSecondary,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = true
                    )
                }
        )

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val minH = 108.dp.toPx()
                    val maxH = totalRows * rowHeightPx
                    val currentH = androidx.compose.ui.util.lerp(minH, maxH, progressProvider()).toInt()

                    val placeable = measurable.measure(
                        constraints.copy(
                            minHeight = maxH.toInt(),
                            maxHeight = maxH.toInt()
                        )
                    )
                    layout(placeable.width, currentH) {
                        placeable.placeRelative(0, 0)
                    }
                }
                .clipToBounds()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = -targetTranslationY * (1f - progressProvider())
                    }
            ) {
                repeat(totalRows) { rowIndex ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(rowHeightDp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(7) { columnIndex ->
                            val cellIndex = rowIndex * 7 + columnIndex
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                if (cellIndex in firstDayOfWeek until totalCells) {
                                    val day = cellIndex - firstDayOfWeek + 1
                                    val date = currentMonth.atDay(day)

                                    val dayRecords = recordsMap[date] ?: emptyList()
                                    // 同一打卡项目一天内多次打卡只算一个视觉事件
                                    val dayHabitIds = dayRecords.map { it.habitId }.distinct()
                                    val colors = dayHabitIds.map {
                                        habitColorMap[it] ?: MaterialTheme.colorScheme.outline
                                    }

                                    // 打卡事件只命中对应日期的单元格（事件总是发生在今天）
                                    val eventDate = recentCheckIn?.dateTime?.toLocalDate()
                                    val cellEvent = recentCheckIn?.takeIf { eventDate == date }
                                    val cellEventIndex = cellEvent?.let { ev ->
                                        dayHabitIds.indexOf(ev.habitId)
                                    } ?: -1
                                    val cellEventColor = cellEvent?.let { ev -> habitColorMap[ev.habitId] }
                                    // 当日该打卡项目已有记录：播放动画，但不新增圆点/扇区
                                    val isRepeatEvent = cellEvent != null && cellEventIndex >= 0 &&
                                        dayRecords.count { it.habitId == cellEvent.habitId } > 1

                                    CalendarDayCell(
                                        day = day,
                                        isToday = date == today,
                                        recordColors = colors,
                                        displayMode = displayMode,
                                        recentCheckIn = cellEvent,
                                        newRecordIndex = cellEventIndex,
                                        eventColor = cellEventColor,
                                        isRepeatEvent = isRepeatEvent
                                    ) { onDateClick(date) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarDayCell(
    day: Int,
    isToday: Boolean,
    recordColors: List<Color>,
    displayMode: CalendarDisplayMode = CalendarDisplayMode.DOTS,
    recentCheckIn: CheckInEvent? = null,
    newRecordIndex: Int = -1,
    eventColor: Color? = null,
    isRepeatEvent: Boolean = false,
    onClick: () -> Unit
) {
    when (displayMode) {
        CalendarDisplayMode.DOTS -> CalendarDayCellDots(
            day = day,
            isToday = isToday,
            recordColors = recordColors,
            recentCheckIn = recentCheckIn,
            newRecordIndex = newRecordIndex,
            eventColor = eventColor,
            isRepeatEvent = isRepeatEvent,
            onClick = onClick
        )
        CalendarDisplayMode.PIE -> CalendarDayCellPie(
            day = day,
            isToday = isToday,
            recordColors = recordColors,
            recentCheckIn = recentCheckIn,
            newRecordIndex = newRecordIndex,
            eventColor = eventColor,
            isRepeatEvent = isRepeatEvent,
            onClick = onClick
        )
    }
}

@Composable
private fun CalendarDayCellDots(
    day: Int,
    isToday: Boolean,
    recordColors: List<Color>,
    recentCheckIn: CheckInEvent? = null,
    newRecordIndex: Int = -1,
    eventColor: Color? = null,
    isRepeatEvent: Boolean = false,
    onClick: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val hasRecords = recordColors.isNotEmpty()

    // —— 打卡动画（覆盖收缩，预留接口：CalendarAnimationStyle 可接入设置切换/关闭）——
    val event = recentCheckIn
    var finishedSeq by remember { mutableStateOf(0L) }
    val animating = event != null && event.seq != finishedSeq

    // 圆点行几何参数（与下方静态绘制保持一致，供动画汇聚使用）
    val dotRadiusPx = with(LocalDensity.current) { 2.2.dp.toPx() }
    val dotSpacingPx = with(LocalDensity.current) { 5.2.dp.toPx() }
    val dotYOffsetPx = with(LocalDensity.current) { 10.5.dp.toPx() }
    val maxVisibleDots = 3

    // 新记录圆点位置（相对单元格中心）
    val dotOffsetPx = remember(newRecordIndex, recordColors.size, dotRadiusPx, dotSpacingPx) {
        if (newRecordIndex < 0) {
            Offset.Zero
        } else {
            val visibleCount = minOf(recordColors.size, maxVisibleDots)
            val idx = minOf(newRecordIndex, maxVisibleDots - 1)
            val totalWidth = visibleCount * dotSpacingPx - (dotSpacingPx - dotRadiusPx * 2)
            Offset(
                x = -totalWidth / 2f + dotRadiusPx + idx * dotSpacingPx,
                y = dotYOffsetPx
            )
        }
    }

    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .clickable { onClick() }
            .drawBehind {
                // 今天：实心主色圆底，白色数字
                if (isToday) {
                    drawCircle(color = primaryColor)
                }

                // 打卡记录用小圆点展示，避免色块与今日选中态冲突
                if (hasRecords) {
                    val visibleColors = recordColors.take(maxVisibleDots)
                    val totalWidth = visibleColors.size * dotSpacingPx - (dotSpacingPx - dotRadiusPx * 2)
                    var startX = center.x - totalWidth / 2 + dotRadiusPx
                    val dotY = center.y + dotYOffsetPx

                    visibleColors.forEachIndexed { index, color ->
                        // 动画播放期间暂不绘制新圆点，由覆盖层动画呈现；
                        // 重复打卡不新增圆点，静态圆点始终保留
                        val isAnimatingDot = animating && !isRepeatEvent &&
                            index == minOf(newRecordIndex, maxVisibleDots - 1)
                        if (!isAnimatingDot) {
                            drawCircle(
                                color = color,
                                radius = dotRadiusPx,
                                center = Offset(startX, dotY)
                            )
                        }
                        startX += dotSpacingPx
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = day.toString(),
            color = if (isToday) Color.White else onSurface,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
        )

        // 打卡动画覆盖层：色块从中心覆盖今日圆，再收缩成小圆点
        if (animating && eventColor != null && newRecordIndex >= 0) {
            DotsCoverShrinkAnimation(
                trigger = event.seq,
                color = eventColor,
                dotOffset = dotOffsetPx,
                dotRadiusPx = dotRadiusPx,
                onFinished = { finishedSeq = event.seq },
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

@Composable
private fun CalendarDayCellPie(
    day: Int,
    isToday: Boolean,
    recordColors: List<Color>,
    recentCheckIn: CheckInEvent? = null,
    newRecordIndex: Int = -1,
    eventColor: Color? = null,
    isRepeatEvent: Boolean = false,
    onClick: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val hasRecords = recordColors.isNotEmpty()

    // —— 打卡动画（扇形展开，预留接口：CalendarAnimationStyle 可接入设置切换/关闭）——
    val event = recentCheckIn
    var finishedSeq by remember { mutableStateOf(0L) }
    val animating = event != null && event.seq != finishedSeq
    // 每个打卡项目占一块扇区（同一天重复打卡不增加扇区数）
    val sweepPerSlice = if (hasRecords) 360f / recordColors.size else 360f
    // 当日首次打卡扫出整圆；已有更早打卡时只扫出新增扇区圆弧
    val isFullCircle = recordColors.size == 1
    // 重复打卡不新增扇区，仅用高亮色重扫已有扇区作为反馈
    val suppressIndex = if (animating && !isRepeatEvent) newRecordIndex else -1

    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .clickable { onClick() }
            .drawBehind {
                // 无记录的今天：绘制浅色背景
                if (isToday && !hasRecords) {
                    drawCircle(color = primaryColor.copy(alpha = 0.12f))
                }

                // 绘制打卡圆弧
                if (hasRecords) {
                    val factor = if (isToday) 0.78f else 1.0f
                    val r = (size.minDimension / 2) * factor

                    recordColors.forEachIndexed { i, color ->
                        // 动画播放期间暂不绘制新扇区，由覆盖层动画扫出
                        if (i != suppressIndex) {
                            drawArc(
                                color = color,
                                startAngle = i * sweepPerSlice - 90f,
                                sweepAngle = sweepPerSlice,
                                useCenter = true,
                                topLeft = Offset(center.x - r, center.y - r),
                                size = Size(r * 2, r * 2)
                            )
                        }
                    }
                }

                // 今日外圈标记
                if (isToday) {
                    if (!hasRecords) {
                        drawCircle(
                            color = primaryColor,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    } else {
                        drawCircle(
                            color = primaryColor,
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = day.toString(),
            color = when {
                isToday && !hasRecords -> primaryColor
                // 首次打卡动画期间底色尚未铺满，文字暂用主色保证可读（重复打卡无此问题）
                isToday && animating && isFullCircle && !isRepeatEvent -> primaryColor
                hasRecords -> Color.White
                else -> onSurface
            },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
        )

        // 打卡动画覆盖层：打卡项目颜色扫出整圆 / 新增圆弧扇区；
        // 重复打卡时用高亮色重扫已有扇区，只做反馈、不新增扇区
        if (animating && eventColor != null && newRecordIndex >= 0) {
            PieSweepAnimation(
                trigger = event.seq,
                color = if (isRepeatEvent) Color.White.copy(alpha = 0.30f) else eventColor,
                startAngle = if (isFullCircle) -90f else newRecordIndex * sweepPerSlice - 90f,
                sweepAngle = if (isFullCircle) 360f else sweepPerSlice,
                radiusFraction = if (isToday) 0.78f else 1.0f,
                onFinished = { finishedSeq = event.seq },
                modifier = Modifier.matchParentSize()
            )
        }
    }
}
