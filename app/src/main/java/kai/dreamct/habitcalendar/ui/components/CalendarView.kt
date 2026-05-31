package kai.dreamct.habitcalendar.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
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
import kai.dreamct.habitcalendar.models.CheckInRecord
import kai.dreamct.habitcalendar.models.HabitType
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarView(
    currentMonth: YearMonth,
    records: List<CheckInRecord>,
    habits: List<HabitType>,
    progressProvider: () -> Float, // 更改为 Lambda 以跳过重组
    onDateClick: (LocalDate) -> Unit,
) {
    // --- 方案一：数据预处理 (仅在 records 或 habits 变化时执行一次) ---
    val recordsMap = remember(records) {
        records.groupBy { it.dateTime.toLocalDate() }
    }
    val habitColorMap = remember(habits) {
        habits.associate { it.id to it.color }
    }

    val daysInMonth = currentMonth.lengthOfMonth()
    val firstDayOfWeek = currentMonth.atDay(1).dayOfWeek.value % 7
    val today = LocalDate.now()
    val density = LocalDensity.current

    val totalCells = firstDayOfWeek + daysInMonth
    val totalRows = (totalCells + 6) / 7
    val rowHeightDp = 52.dp
    val rowHeightPx = with(density) { rowHeightDp.toPx() }

    // --- 方案 3：计算偏移量 ---
    val startRowIndex = remember(currentMonth, totalRows) {
        if (currentMonth == YearMonth.now()) {
            val todayRow = (firstDayOfWeek + today.dayOfMonth - 1) / 7
            // 确保折叠后显示今天所在的行及其上一行
            (todayRow - 1).coerceAtLeast(0).coerceAtMost(totalRows - 2)
        } else {
            // 非本月默认显示最后两行
            (totalRows - 2).coerceAtLeast(0)
        }
    }
    // 目标偏移像素 (折叠时内容上移的距离)
    // 修正：我们要保留 2 行可见，所以平移距离应该是 (startRowIndex) * rowHeightPx
    // 之前的 startRowIndex 计算已经包含了 -1 (即今天所在行的上一行)
    val targetTranslationY = startRowIndex * rowHeightPx

    // --- 方案四：分步显示打卡色块 (减少 GPU 瞬间压力) ---
    // 在折叠态或动画中，只显示今天和昨天的色块
    // 在完全展开后，顺序显示全月色块
    val revealedDaysCount = remember { Animatable(0f) }
    
    // 监听展开状态切换 (通过 snapshotFlow 监听 lambda 返回值的变化)
    LaunchedEffect(currentMonth) {
        androidx.compose.runtime.snapshotFlow { progressProvider() == 1f }
            .collect { isExpanded ->
                if (isExpanded) {
                    revealedDaysCount.snapTo(0f)
                    revealedDaysCount.animateTo(
                        targetValue = daysInMonth.toFloat(),
                        animationSpec = tween(
                            durationMillis = daysInMonth * 100,
                            easing = LinearEasing
                        )
                    )
                } else {
                    revealedDaysCount.snapTo(0f)
                }
            }
    }

    Column {
        // 星期头 (使用 remember 固化，防止动画期间重组)
        val weekDays = remember { listOf("日", "一", "二", "三", "四", "五", "六") }
        Row(Modifier.fillMaxWidth()) {
            weekDays.forEach {
                Text(
                    text = it,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
        }

        // --- 方案五：着色器预热 (Shader Warm-up) ---
        // 在屏幕外渲染一个包含所有绘图元素的单元格，强制系统在动画前完成着色器编译
        Box(
            modifier = Modifier
                .size(1.dp)
                .graphicsLayer { alpha = 0.01f }
                .drawBehind {
                    // 预热 drawArc 和 drawCircle 使用的着色器
                    drawCircle(color = Color.Gray)
                    drawArc(
                        color = Color.Gray,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = true
                    )
                }
        )

        Spacer(modifier = Modifier.height(8.dp))

        // 日期容器
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    // 动态高度计算：104dp(2行) 到 全高
                    val minH = 104.dp.toPx()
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
                    // --- 核心优化：使用 graphicsLayer 处理位移 ---
                    // 这不会触发重组或重新测量，仅仅是视觉上的 GPU 位移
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

                                    // 快速查找数据
                                    val dayRecords = recordsMap[date] ?: emptyList()
                                    val colors = dayRecords.map { habitColorMap[it.habitId] ?: Color.Gray }

                                    CalendarDayCell(
                                        day = day,
                                        isToday = date == today,
                                        recordColors = colors,
                                        scaleProvider = {
                                            val p = progressProvider()
                                            val isRecent = date == today || date == today.minusDays(1)
                                            when {
                                                isRecent -> 1f
                                                p < 1f -> 0f
                                                else -> (revealedDaysCount.value - (day - 1)).coerceIn(0f, 1f)
                                            }
                                        }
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
    scaleProvider: () -> Float,
    onClick: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val onSurface = MaterialTheme.colorScheme.onSurface

    // 使用 graphicsLayer 包装整个单元格，
    // 这样缩放和透明度变化将直接在 GPU 上执行，完全跳过重组和布局阶段
    Box(
        modifier = Modifier
            .size(40.dp)
            .graphicsLayer {
                val s = scaleProvider()
                scaleX = s
                scaleY = s
                // 如果缩放过小则完全不显示，减少不可见元素的绘制开销
                alpha = if (s > 0.01f) 1f else 0f
            }
            .clip(CircleShape)
            .clickable { onClick() }
            .drawBehind {
                val s = scaleProvider()
                val hasRecords = recordColors.isNotEmpty() && s > 0f

                // 绘制打卡圆弧 (背景)
                if (hasRecords) {
                    val sweep = 360f / recordColors.size
                    val factor = if (isToday) 0.8f else 1.0f
                    val r = (size.minDimension / 2) * factor

                    recordColors.forEachIndexed { i, color ->
                        drawArc(
                            color = color,
                            startAngle = i * sweep - 90f,
                            sweepAngle = sweep,
                            useCenter = true,
                            topLeft = androidx.compose.ui.geometry.Offset(center.x - r, center.y - r),
                            size = androidx.compose.ui.geometry.Size(r * 2, r * 2)
                        )
                    }
                }

                // 绘制今日标记
                if (isToday) {
                    if (!hasRecords) {
                        drawCircle(color = primaryColor)
                    } else {
                        drawCircle(
                            color = primaryColor,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // 文字颜色切换逻辑
        // 注意：由于颜色切换是离散的，这里仍会触发少量的重组，
        // 但由于是在 Box 内部且 text 稳定，开销已降至最低
        val s = scaleProvider()
        val showFullRecordStyle = recordColors.isNotEmpty() && s > 0.5f
        Text(
            text = day.toString(),
            color = when {
                isToday && !showFullRecordStyle -> onPrimaryColor
                showFullRecordStyle -> Color.White
                else -> onSurface
            },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
        )
    }
}
