package kai.dreamct.habitcalendar.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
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
    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(data) { selectedIndex = null }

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
    val selectedPoint = selectedIndex?.let { data.getOrNull(it) }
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
                    selectedIndex = null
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
                        selectedIndex = selectedIndex,
                        onSelect = { selectedIndex = it }
                    )
                    TrendChartStyle.LINE -> LineTrendCanvas(
                        data = data,
                        habits = habits,
                        selectedIndex = selectedIndex,
                        onSelect = { selectedIndex = it }
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                XAxisLabels(data = data, selectedIndex = selectedIndex)
                Spacer(modifier = Modifier.height(12.dp))
                TrendLegend(habits = habits)
                selectedPoint?.let { point ->
                    Spacer(modifier = Modifier.height(12.dp))
                    TrendDetailPanel(
                        dataPoint = point,
                        habits = habits,
                        metric = metric,
                        onDismiss = { selectedIndex = null }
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
    dataPoint: ChartDataPoint,
    habits: List<HabitType>,
    metric: ChartMetric,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = dataPoint.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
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

            val entries = habits.map { it to (dataPoint.values[it.id] ?: 0f) }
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

@Composable
private fun BarTrendCanvas(
    data: List<ChartDataPoint>,
    habits: List<HabitType>,
    selectedIndex: Int?,
    onSelect: (Int?) -> Unit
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
            .pointerInput(data, selectedIndex) {
                detectTapGestures { offset ->
                    val horizontalPadding = PLOT_HORIZONTAL_PADDING_DP.dp.toPx()
                    val plotWidth = size.width - horizontalPadding * 2f
                    if (data.isNotEmpty() && plotWidth > 0f) {
                        val slotWidth = plotWidth / data.size
                        val index = ((offset.x - horizontalPadding) / slotWidth)
                            .roundToInt()
                            .coerceIn(0, data.size - 1)
                        onSelect(if (index == selectedIndex) null else index)
                    }
                }
            }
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

        // 选中槽整列高亮（画在柱子下方，避免遮挡数据）
        selectedIndex?.let { index ->
            if (index in data.indices) {
                val inset = 2.dp.toPx()
                drawRoundRect(
                    color = highlightColor,
                    topLeft = Offset(
                        plotLeft + slotWidth * index + inset,
                        plotTop
                    ),
                    size = Size(
                        (slotWidth - inset * 2f).coerceAtLeast(1f),
                        plotHeight
                    ),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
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
    selectedIndex: Int?,
    onSelect: (Int?) -> Unit
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
    val surfaceColor = MaterialTheme.colorScheme.surface
    val animatedData = animateChartData(data)
    val maxValue = (animatedData.maxOfOrNull { point ->
        point.values.values.maxOrNull() ?: 0f
    } ?: 0f).coerceAtLeast(1f)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(CHART_HEIGHT_DP.dp)
            .pointerInput(data, selectedIndex) {
                detectTapGestures { offset ->
                    val horizontalPadding = PLOT_HORIZONTAL_PADDING_DP.dp.toPx()
                    val plotWidth = size.width - horizontalPadding * 2f
                    if (data.isNotEmpty() && plotWidth > 0f) {
                        val slotWidth = plotWidth / data.size
                        val index = ((offset.x - horizontalPadding) / slotWidth)
                            .roundToInt()
                            .coerceIn(0, data.size - 1)
                        onSelect(if (index == selectedIndex) null else index)
                    }
                }
            }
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

        // 先画所有面积，再画折线，避免后画的面积遮住前面的线
        habits.forEach { habit ->
            val firstX = plotLeft + slotWidth * 0.5f
            val firstValue = animatedData.firstOrNull()?.values?.get(habit.id) ?: 0f
            val areaPath = Path().apply {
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
            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        habit.color.copy(alpha = 0.10f),
                        habit.color.copy(alpha = 0f)
                    ),
                    startY = plotTop,
                    endY = plotBottom
                )
            )
        }

        habits.forEach { habit ->
            val path = Path()
            animatedData.forEachIndexed { index, point ->
                val x = plotLeft + slotWidth * (index + 0.5f)
                val y = plotBottom - ((point.values[habit.id] ?: 0f) / maxValue) * plotHeight
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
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

        // 选中槽竖向指示线
        selectedIndex?.let { index ->
            if (index in data.indices) {
                val x = plotLeft + slotWidth * (index + 0.5f)
                drawLine(
                    color = indicatorColor,
                    start = Offset(x, plotTop),
                    end = Offset(x, plotBottom),
                    strokeWidth = 2.dp.toPx(),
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
                    val isSelected = index == selectedIndex
                    drawCircle(
                        color = habit.color,
                        radius = if (isSelected) 5.dp.toPx() else 3.dp.toPx(),
                        center = Offset(x, y)
                    )
                    if (isSelected) {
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
private fun XAxisLabels(data: List<ChartDataPoint>, selectedIndex: Int?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PLOT_HORIZONTAL_PADDING_DP.dp)
    ) {
        data.forEachIndexed { index, point ->
            val selected = index == selectedIndex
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
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
