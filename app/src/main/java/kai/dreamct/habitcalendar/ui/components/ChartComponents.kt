package kai.dreamct.habitcalendar.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kai.dreamct.habitcalendar.models.ChartDataPoint
import kai.dreamct.habitcalendar.models.ChartMetric
import kai.dreamct.habitcalendar.models.HabitType
import kai.dreamct.habitcalendar.models.TimeScale
import kai.dreamct.habitcalendar.ui.animation.animateChartData
import kai.dreamct.habitcalendar.ui.theme.layeredBorder
import kai.dreamct.habitcalendar.ui.theme.naturalShadow
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt

// ==================== 工具函数 ====================

/**
 * 将指标数值格式化为可读字符串
 * - COUNT: "X 次"
 * - DURATION: 分钟 -> "Xh Ym" / "Xh" / "Ym"
 * - COMPLETION: 0f..1f -> "XX%"
 */
fun formatMetricValue(metric: ChartMetric, value: Float): String {
    return when (metric) {
        ChartMetric.COUNT -> "${value.toInt()} 次"
        ChartMetric.DURATION -> {
            val intVal = value.toInt()
            val hours = intVal / 60
            val minutes = intVal % 60
            when {
                hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
                hours > 0 -> "${hours}h"
                else -> "${minutes}m"
            }
        }
        ChartMetric.COMPLETION -> "${(value * 100).roundToInt()}%"
    }
}

private fun timeScaleRangeLabel(scale: TimeScale): String = when (scale) {
    TimeScale.DAY -> "近 7 天"
    TimeScale.WEEK -> "近 7 周"
    TimeScale.MONTH -> "近 7 个月"
}

// ==================== 趋势卡 ====================

private enum class TrendChartStyle { BAR, LINE }

/**
 * 趋势卡片：把「时间尺度 / 指标 / 柱线切换」收进同一张卡内。
 * - 头部：标题 + 范围副标题 + 柱/线图标切换
 * - 紧凑胶囊：日 / 周 / 月，次数 / 时长 / 完成率
 * - 图表：弱网格 + 圆角堆叠柱或平滑折线，选中槽有竖向指示线
 * - 图例：习惯色点 + 名称；点击图表后在图例下方内联展示明细
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrendChartCard(
    data: List<ChartDataPoint>,
    habits: List<HabitType>,
    metric: ChartMetric,
    timeScale: TimeScale,
    onTimeScaleChange: (TimeScale) -> Unit,
    onMetricChange: (ChartMetric) -> Unit,
    modifier: Modifier = Modifier
) {
    var chartStyle by remember { mutableStateOf(TrendChartStyle.BAR) }
    var selection by remember { mutableStateOf<IntRange?>(null) }
    LaunchedEffect(data) { selection = null }

    val hasDuration = habits.any { it.isDurationType }
    LaunchedEffect(hasDuration) {
        if (metric == ChartMetric.DURATION && !hasDuration) {
            onMetricChange(ChartMetric.COUNT)
        }
    }
    val metricOptions = buildList {
        add(ChartMetric.COUNT)
        if (hasDuration) add(ChartMetric.DURATION)
        add(ChartMetric.COMPLETION)
    }

    val hasData = data.isNotEmpty() && data.any { point -> point.values.values.any { it > 0f } }
    val selectedRange = if (data.isEmpty()) {
        null
    } else {
        selection?.let { range ->
            range.first.coerceIn(0, data.lastIndex)..range.last.coerceIn(0, data.lastIndex)
        }
    }
    val currentSelection = rememberUpdatedState(selection)
    val toggleSelection: (Int) -> Unit = { index ->
        val current = currentSelection.value
        selection = if (current != null && current.first == index && current.last == index) {
            null
        } else {
            index..index
        }
    }
    val haptic = LocalHapticFeedback.current
    val rangeTick: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    val cardShape = RoundedCornerShape(22.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .naturalShadow(elevation = 4.dp, shape = cardShape, alpha = 0.05f),
        shape = cardShape,
        color = MaterialTheme.colorScheme.surface,
        border = layeredBorder()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "趋势",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${timeScaleRangeLabel(timeScale)} · ${metric.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ChartStyleToggle(selected = chartStyle) {
                    chartStyle = it
                    selection = null
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TimeScale.entries.forEach { scale ->
                    CompactPill(
                        text = scale.displayName,
                        selected = scale == timeScale,
                        onClick = { onTimeScaleChange(scale) }
                    )
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(14.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                )
                metricOptions.forEach { option ->
                    CompactPill(
                        text = option.displayName,
                        selected = option == metric,
                        onClick = { onMetricChange(option) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (!hasData) {
                TrendEmptyState()
            } else {
                when (chartStyle) {
                    TrendChartStyle.BAR -> BarTrendCanvas(
                        data = data,
                        habits = habits,
                        selection = selectedRange,
                        onTap = toggleSelection,
                        onScrub = { selection = it..it },
                        onRangeStart = { selection = it..it },
                        onRangeChange = { selection = it },
                        onRangeTick = rangeTick
                    )
                    TrendChartStyle.LINE -> LineTrendCanvas(
                        data = data,
                        habits = habits,
                        selection = selectedRange,
                        onTap = toggleSelection,
                        onScrub = { selection = it..it },
                        onRangeStart = { selection = it..it },
                        onRangeChange = { selection = it },
                        onRangeTick = rangeTick
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                XAxisLabels(
                    data = data,
                    selection = selectedRange,
                    onSelect = toggleSelection
                )
                Spacer(modifier = Modifier.height(12.dp))
                TrendLegend(habits = habits)
                selectedRange?.let { range ->
                    Spacer(modifier = Modifier.height(12.dp))
                    TrendDetailPanel(
                        data = data,
                        range = range,
                        habits = habits,
                        metric = metric,
                        onDismiss = { selection = null }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChartStyleToggle(
    selected: TrendChartStyle,
    onChange: (TrendChartStyle) -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            StyleToggleItem(
                icon = Icons.Default.BarChart,
                description = "柱状图",
                selected = selected == TrendChartStyle.BAR,
                onClick = { onChange(TrendChartStyle.BAR) }
            )
            StyleToggleItem(
                icon = Icons.AutoMirrored.Filled.ShowChart,
                description = "折线图",
                selected = selected == TrendChartStyle.LINE,
                onClick = { onChange(TrendChartStyle.LINE) }
            )
        }
    }
}

@Composable
private fun StyleToggleItem(
    icon: ImageVector,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(
                if (selected) MaterialTheme.colorScheme.surface else Color.Transparent
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun CompactPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            Color.Transparent
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun TrendEmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.BarChart,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "暂无记录",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "完成一次打卡后，这里会出现趋势",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrendLegend(habits: List<HabitType>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        habits.forEach { habit ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(habit.color, CircleShape)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TrendDetailPanel(
    data: List<ChartDataPoint>,
    range: IntRange,
    habits: List<HabitType>,
    metric: ChartMetric,
    onDismiss: () -> Unit
) {
    if (data.isEmpty()) return
    val start = range.first.coerceIn(data.indices)
    val end = range.last.coerceIn(data.indices)
    val isSingle = start == end
    val dayCount = end - start + 1
    val title = if (isSingle) {
        data[start].label
    } else {
        "${data[start].label} – ${data[end].label}"
    }
    val entries = habits.map { habit ->
        var sum = 0f
        for (index in start..end) {
            sum += data[index].values[habit.id] ?: 0f
        }
        val value = if (metric == ChartMetric.COMPLETION && !isSingle) sum / dayCount else sum
        habit to value
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (!isSingle) {
                    Text(
                        text = "$dayCount 天",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "关闭",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            if (!isSingle) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (metric == ChartMetric.COMPLETION) "区间平均" else "区间合计",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (entries.none { it.second > 0f }) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "该时段暂无记录",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Spacer(modifier = Modifier.height(4.dp))
                entries.filter { it.second > 0f }.forEach { (habit, value) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(habit.color, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = habit.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatMetricValue(metric, value),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = habit.color
                        )
                    }
                }
            }
        }
    }
}

// ==================== 图表画布 ====================

private const val PLOT_HORIZONTAL_PADDING_DP = 8
private const val CHART_HEIGHT_DP = 176

private fun DrawScope.drawTrendGrid(
    color: Color,
    plotLeft: Float,
    plotTop: Float,
    plotWidth: Float,
    plotHeight: Float
) {
    val steps = 4
    for (i in 0..steps) {
        val y = plotTop + plotHeight * (i.toFloat() / steps)
        drawLine(
            color = color,
            start = Offset(plotLeft, y),
            end = Offset(plotLeft + plotWidth, y),
            strokeWidth = 1.dp.toPx()
        )
    }
}

/**
 * 趋势图统一手势：
 * - 点击：选中 / 取消单个槽位
 * - 横向滑动：跟随手指连续选中并展示详情
 * - 长按：立即选中并展示详情；继续左右滑动进入区间统计，切换槽位时轻微震动
 * - 纵向滑动不拦截，交还给外层列表滚动
 */
private fun Modifier.trendChartGestures(
    dataSize: Int,
    onTap: (Int) -> Unit,
    onScrub: (Int) -> Unit,
    onRangeStart: (Int) -> Unit,
    onRangeChange: (IntRange) -> Unit,
    onRangeTick: () -> Unit
): Modifier = pointerInput(dataSize) {
    if (dataSize <= 0) return@pointerInput

    val horizontalPadding = PLOT_HORIZONTAL_PADDING_DP.dp.toPx()

    fun indexAt(x: Float): Int {
        val plotWidth = size.width - horizontalPadding * 2f
        if (plotWidth <= 0f) return 0
        val slotWidth = plotWidth / dataSize
        // 按槽位区间取整：槽位 i 覆盖 [i * slotWidth, (i + 1) * slotWidth)
        return ((x - horizontalPadding) / slotWidth).toInt().coerceIn(0, dataSize - 1)
    }

    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var released = false
        var moved = false
        var horizontalDominant = false

        val longPressTimedOut = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                    released = true
                    break
                }
                val delta = change.position - down.position
                if (delta.getDistance() > viewConfiguration.touchSlop) {
                    moved = true
                    horizontalDominant = abs(delta.x) >= abs(delta.y)
                    break
                }
            }
        } == null

        if (longPressTimedOut) {
            // 长按选中，随后左右滑动形成区间
            val anchor = indexAt(down.position.x)
            onRangeStart(anchor)
            var lastIndex = anchor
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                val index = indexAt(change.position.x)
                if (index != lastIndex) {
                    lastIndex = index
                    onRangeChange(minOf(anchor, index)..maxOf(anchor, index))
                    onRangeTick()
                }
                change.consume()
                if (!change.pressed) break
            }
            return@awaitEachGesture
        }

        if (released) {
            onTap(indexAt(down.position.x))
            return@awaitEachGesture
        }

        if (!moved || !horizontalDominant) {
            // 纵向滑动：不消费事件，让 LazyColumn 正常滚动
            return@awaitEachGesture
        }

        // 普通横向滑动：跟随手指位置连续选中
        var lastIndex = indexAt(down.position.x)
        onScrub(lastIndex)
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            val index = indexAt(change.position.x)
            if (index != lastIndex) {
                lastIndex = index
                onScrub(index)
            }
            change.consume()
            if (!change.pressed) break
        }
    }
}

@Composable
private fun BarTrendCanvas(
    data: List<ChartDataPoint>,
    habits: List<HabitType>,
    selection: IntRange?,
    onTap: (Int) -> Unit,
    onScrub: (Int) -> Unit,
    onRangeStart: (Int) -> Unit,
    onRangeChange: (IntRange) -> Unit,
    onRangeTick: () -> Unit
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f)
    val animatedData = animateChartData(data)
    val maxValue = (animatedData.maxOfOrNull { point -> point.values.values.sum() } ?: 0f)
        .coerceAtLeast(1f)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(CHART_HEIGHT_DP.dp)
            .trendChartGestures(
                dataSize = data.size,
                onTap = onTap,
                onScrub = onScrub,
                onRangeStart = onRangeStart,
                onRangeChange = onRangeChange,
                onRangeTick = onRangeTick
            )
    ) {
        val horizontalPadding = PLOT_HORIZONTAL_PADDING_DP.dp.toPx()
        val topPadding = 8.dp.toPx()
        val bottomPadding = 4.dp.toPx()
        val plotLeft = horizontalPadding
        val plotWidth = size.width - horizontalPadding * 2f
        val plotHeight = size.height - topPadding - bottomPadding
        val plotTop = topPadding
        val plotBottom = size.height - bottomPadding

        drawTrendGrid(gridColor, plotLeft, plotTop, plotWidth, plotHeight)

        val slotWidth = plotWidth / data.size
        val barWidth = slotWidth * 0.46f
        val cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())

        // 选中范围整列高亮（画在柱子下方，避免遮挡数据）
        selection?.let { range ->
            val first = range.first.coerceIn(data.indices)
            val last = range.last.coerceIn(data.indices)
            val inset = 2.dp.toPx()
            val left = plotLeft + slotWidth * first + inset
            val right = plotLeft + slotWidth * (last + 1) - inset
            drawRoundRect(
                color = highlightColor,
                topLeft = Offset(left, plotTop),
                size = Size(
                    (right - left).coerceAtLeast(1f),
                    plotHeight
                ),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
        }

        animatedData.forEachIndexed { index, point ->
            val slotCenter = plotLeft + slotWidth * (index + 0.5f)
            val barLeft = slotCenter - barWidth / 2f
            var stackedHeight = 0f

            habits.forEach { habit ->
                val value = point.values[habit.id] ?: 0f
                if (value > 0f) {
                    val segmentHeight = (value / maxValue) * plotHeight
                    val segmentTop = plotBottom - stackedHeight - segmentHeight
                    drawRoundRect(
                        color = habit.color,
                        topLeft = Offset(barLeft, segmentTop),
                        size = Size(barWidth, segmentHeight.coerceAtLeast(2.dp.toPx())),
                        cornerRadius = cornerRadius
                    )
                    stackedHeight += segmentHeight
                }
            }
        }
    }
}

@Composable
private fun LineTrendCanvas(
    data: List<ChartDataPoint>,
    habits: List<HabitType>,
    selection: IntRange?,
    onTap: (Int) -> Unit,
    onScrub: (Int) -> Unit,
    onRangeStart: (Int) -> Unit,
    onRangeChange: (IntRange) -> Unit,
    onRangeTick: () -> Unit
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
    val rangeEdgeColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
    val surfaceColor = MaterialTheme.colorScheme.surface
    val animatedData = animateChartData(data)
    val maxValue = (animatedData.maxOfOrNull { point ->
        point.values.values.maxOrNull() ?: 0f
    } ?: 0f).coerceAtLeast(1f)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(CHART_HEIGHT_DP.dp)
            .trendChartGestures(
                dataSize = data.size,
                onTap = onTap,
                onScrub = onScrub,
                onRangeStart = onRangeStart,
                onRangeChange = onRangeChange,
                onRangeTick = onRangeTick
            )
    ) {
        val horizontalPadding = PLOT_HORIZONTAL_PADDING_DP.dp.toPx()
        val topPadding = 8.dp.toPx()
        val bottomPadding = 4.dp.toPx()
        val plotLeft = horizontalPadding
        val plotWidth = size.width - horizontalPadding * 2f
        val plotHeight = size.height - topPadding - bottomPadding
        val plotTop = topPadding
        val plotBottom = size.height - bottomPadding
        val slotWidth = plotWidth / data.size

        drawTrendGrid(gridColor, plotLeft, plotTop, plotWidth, plotHeight)

        // 先构建面积与折线路径，便于选中区间内按习惯颜色二次加深
        val areaPaths = habits.map { habit ->
            val firstX = plotLeft + slotWidth * 0.5f
            val firstValue = animatedData.firstOrNull()?.values?.get(habit.id) ?: 0f
            val path = Path().apply {
                moveTo(firstX, plotBottom)
                lineTo(firstX, plotBottom - (firstValue / maxValue) * plotHeight)
                animatedData.forEachIndexed { index, point ->
                    val x = plotLeft + slotWidth * (index + 0.5f)
                    val y = plotBottom - ((point.values[habit.id] ?: 0f) / maxValue) * plotHeight
                    lineTo(x, y)
                }
                lineTo(plotLeft + slotWidth * (animatedData.lastIndex + 0.5f), plotBottom)
                close()
            }
            habit to path
        }
        val linePaths = habits.map { habit ->
            val path = Path()
            animatedData.forEachIndexed { index, point ->
                val x = plotLeft + slotWidth * (index + 0.5f)
                val y = plotBottom - ((point.values[habit.id] ?: 0f) / maxValue) * plotHeight
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            habit to path
        }

        fun areaBrush(color: Color, alpha: Float) = Brush.verticalGradient(
            colors = listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)),
            startY = plotTop,
            endY = plotBottom
        )

        // 基础面积
        areaPaths.forEach { (habit, path) ->
            drawPath(path = path, brush = areaBrush(habit.color, 0.10f))
        }

        val selectedFirst = selection?.let { it.first.coerceIn(data.indices) }
        val selectedLast = selection?.let { it.last.coerceIn(data.indices) }
        val selectedRange = if (selectedFirst != null && selectedLast != null) {
            selectedFirst..selectedLast
        } else {
            null
        }
        val isMultiRange = selectedFirst != null && selectedLast != null &&
            selectedFirst != selectedLast
        val rangeInset = 2.dp.toPx()
        val rangeLeft = if (selectedFirst != null) {
            plotLeft + slotWidth * selectedFirst + rangeInset
        } else {
            0f
        }
        val rangeRight = if (selectedLast != null) {
            plotLeft + slotWidth * (selectedLast + 1) - rangeInset
        } else {
            0f
        }

        // 区间内按习惯颜色加深面积，不使用整块背景色
        if (isMultiRange) {
            clipRect(left = rangeLeft, top = plotTop, right = rangeRight, bottom = plotBottom) {
                areaPaths.forEach { (habit, path) ->
                    drawPath(path = path, brush = areaBrush(habit.color, 0.26f))
                }
            }
        }

        // 折线
        linePaths.forEach { (habit, path) ->
            drawPath(
                path = path,
                color = habit.color,
                style = Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        // 区间内加粗各自折线，进一步强化对应习惯颜色
        if (isMultiRange) {
            clipRect(left = rangeLeft, top = plotTop, right = rangeRight, bottom = plotBottom) {
                linePaths.forEach { (habit, path) ->
                    drawPath(
                        path = path,
                        color = habit.color,
                        style = Stroke(
                            width = 3.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
        }

        // 单点竖向指示线 / 区间边界线
        if (selectedFirst != null && selectedLast != null) {
            if (selectedFirst == selectedLast) {
                val x = plotLeft + slotWidth * (selectedFirst + 0.5f)
                drawLine(
                    color = indicatorColor,
                    start = Offset(x, plotTop),
                    end = Offset(x, plotBottom),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            } else {
                drawLine(
                    color = rangeEdgeColor,
                    start = Offset(rangeLeft, plotTop),
                    end = Offset(rangeLeft, plotBottom),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = rangeEdgeColor,
                    start = Offset(rangeRight, plotTop),
                    end = Offset(rangeRight, plotBottom),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // 数据点
        habits.forEach { habit ->
            animatedData.forEachIndexed { index, point ->
                val value = point.values[habit.id] ?: 0f
                if (value > 0f) {
                    val x = plotLeft + slotWidth * (index + 0.5f)
                    val y = plotBottom - (value / maxValue) * plotHeight
                    val isSelected = selectedRange?.contains(index) == true
                    drawCircle(
                        color = habit.color,
                        radius = if (isSelected) 4.dp.toPx() else 3.dp.toPx(),
                        center = Offset(x, y)
                    )
                    if (isSelected && selectedFirst == selectedLast) {
                        drawCircle(
                            color = surfaceColor,
                            radius = 2.dp.toPx(),
                            center = Offset(x, y)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun XAxisLabels(
    data: List<ChartDataPoint>,
    selection: IntRange?,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PLOT_HORIZONTAL_PADDING_DP.dp)
    ) {
        data.forEachIndexed { index, point ->
            val selected = selection?.contains(index) == true
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 30.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = point.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
