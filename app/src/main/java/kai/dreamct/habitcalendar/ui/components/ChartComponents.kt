package kai.dreamct.habitcalendar.ui.components

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kai.dreamct.habitcalendar.models.ChartDataPoint
import kai.dreamct.habitcalendar.models.ChartMetric
import kai.dreamct.habitcalendar.models.HabitType
import kai.dreamct.habitcalendar.models.TimeScale
import kai.dreamct.habitcalendar.ui.theme.naturalShadow
import kotlin.math.roundToInt

// ==================== 工具函数 ====================

/**
 * 将指标数值格式化为可读字符串
 * - COUNT: "X 次"
 * - DURATION: 分钟 -> "Xh Ym" / "Xh" / "Ym"
 */
fun formatMetricValue(metric: ChartMetric, value: Float): String {
    val intVal = value.toInt()
    return when (metric) {
        ChartMetric.COUNT -> "$intVal 次"
        ChartMetric.DURATION -> {
            val hours = intVal / 60
            val minutes = intVal % 60
            when {
                hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
                hours > 0 -> "${hours}h"
                else -> "${minutes}m"
            }
        }
    }
}

// ==================== 时间尺度选择器 ====================

/**
 * 时间尺度选择器（日 / 周 / 月），使用 Material3 SegmentedButton
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeScaleSelector(
    selected: TimeScale,
    onSelected: (TimeScale) -> Unit
) {
    val options = TimeScale.entries
    val primaryColor = MaterialTheme.colorScheme.inversePrimary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier.fillMaxWidth()
    ) {
        options.forEachIndexed { index, scale ->
            SegmentedButton(
                selected = selected == scale,
                onClick = { onSelected(scale) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = primaryColor,
                    activeContentColor = onPrimaryColor
                )
            ) {
                Text(text = scale.displayName)
            }
        }
    }
}

// ==================== 指标选择器 ====================

/**
 * 指标选择器（次数 / 时长），仅当存在时长类习惯时才显示时长选项
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetricSelector(
    selected: ChartMetric,
    onSelected: (ChartMetric) -> Unit,
    habits: List<HabitType>
) {
    val hasDurationHabit = habits.any { it.isDurationType }
    val options = if (hasDurationHabit) ChartMetric.entries.toList() else listOf(ChartMetric.COUNT)
    val primaryColor = MaterialTheme.colorScheme.inversePrimary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier.fillMaxWidth()
    ) {
        options.forEachIndexed { index, metric ->
            SegmentedButton(
                selected = selected == metric,
                onClick = { onSelected(metric) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = primaryColor,
                    activeContentColor = onPrimaryColor
                )
            ) {
                Text(text = metric.displayName)
            }
        }
    }
}

// ==================== ChartDetailTag ====================

/**
 * 点击柱子或数据点后弹出的详情浮层
 * 显示：日期标签、每个习惯的项目名 + 数值（按指标格式化）
 */
@RequiresApi(Build.VERSION_CODES.N)
@Composable
fun ChartDetailTag(
    dataPoint: ChartDataPoint,
    habits: List<HabitType>,
    metric: ChartMetric,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tagShape = RoundedCornerShape(20.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .naturalShadow(elevation = 10.dp, shape = tagShape, alpha = 0.15f),
        shape = tagShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // 左侧色条强调
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(20.dp)
                        .background(
                            MaterialTheme.colorScheme.primary,
                            RoundedCornerShape(2.dp)
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = dataPoint.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { onDismiss() }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "关闭",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            habits.forEach { habit ->
                val value = dataPoint.values[habit.id] ?: 0f
                if (value > 0f) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(habit.color, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = habit.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = habit.color.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = formatMetricValue(metric, value),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = habit.color,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==================== 公共：X 轴标签行 ====================

/**
 * X 轴标签行，与画布使用相同左右内边距以保证与柱子/折线点对齐
 */
@Composable
private fun XAxisLabels(data: List<ChartDataPoint>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
    ) {
        data.forEach { point ->
            Text(
                text = point.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// ==================== BarChartCard ====================

/**
 * 柱状图卡片
 * - 每个 ChartDataPoint 在 X 轴等宽位置
 * - 多习惯柱子分组并排显示，颜色取 habit.color
 * - Y 轴自动计算最大值
 * - 点击柱子弹出 ChartDetailTag 浮层
 */
@Composable
fun BarChartCard(
    data: List<ChartDataPoint>,
    habits: List<HabitType>,
    metric: ChartMetric,
    onBarClick: (ChartDataPoint) -> Unit
) {
    var selectedPoint by remember { mutableStateOf<ChartDataPoint?>(null) }
    // 数据变化时清除选中态
    LaunchedEffect(data) { selectedPoint = null }

    val cardShape = RoundedCornerShape(20.dp)
    val hasData = data.isNotEmpty() && data.any { it.values.values.any { v -> v > 0f } }
    // 堆叠柱状图：maxValue 取各时间点所有习惯值之和的最大值
    val maxValue = remember(data, metric) {
        (data.maxOfOrNull { it.values.values.sum() } ?: 0f).coerceAtLeast(1f)
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .naturalShadow(elevation = 6.dp, shape = cardShape, alpha = 0.08f),
            shape = cardShape,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.BarChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "柱状图 · ${metric.displayName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))

                if (!hasData) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "暂无记录",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    BarChartCanvas(
                        data = data,
                        habits = habits,
                        maxValue = maxValue,
                        onBarClick = { point ->
                            selectedPoint = point
                            onBarClick(point)
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    XAxisLabels(data)
                }
            }
        }

        // 详情浮层 + 透明遮罩（点击外部关闭）
        selectedPoint?.let { point ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { selectedPoint = null }
            )
            ChartDetailTag(
                dataPoint = point,
                habits = habits,
                metric = metric,
                onDismiss = { selectedPoint = null },
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

/**
 * 堆叠柱状图画布
 * - 每个时间点一根柱子，多个习惯的值从下往上堆叠
 */
@Composable
private fun BarChartCanvas(
    data: List<ChartDataPoint>,
    habits: List<HabitType>,
    maxValue: Float,
    onBarClick: (ChartDataPoint) -> Unit
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .pointerInput(data) {
                detectTapGestures { offset ->
                    val leftPad = 8.dp.toPx()
                    val rightPad = 8.dp.toPx()
                    val plotW = size.width - leftPad - rightPad
                    if (data.isNotEmpty() && plotW > 0f) {
                        val slotWidth = plotW / data.size
                        val index = ((offset.x - leftPad) / slotWidth)
                            .roundToInt()
                            .coerceIn(0, data.size - 1)
                        onBarClick(data[index])
                    }
                }
            }
    ) {
        val leftPad = 8.dp.toPx()
        val rightPad = 8.dp.toPx()
        val topPad = 8.dp.toPx()
        val bottomPad = 6.dp.toPx()
        val plotLeft = leftPad
        val plotW = size.width - leftPad - rightPad
        val plotH = size.height - topPad - bottomPad
        val plotTop = topPad
        val plotBottom = size.height - bottomPad

        // 水平网格线
        val gridCount = 4
        for (g in 0..gridCount) {
            val y = plotTop + plotH * (g.toFloat() / gridCount)
            drawLine(
                color = gridColor,
                start = Offset(plotLeft, y),
                end = Offset(plotLeft + plotW, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val slotWidth = plotW / data.size
        val barWidth = slotWidth * 0.5f
        val corner = (barWidth * 0.2f).coerceAtMost(6.dp.toPx())

        data.forEachIndexed { i, point ->
            val slotCenter = plotLeft + slotWidth * (i + 0.5f)
            val barLeft = slotCenter - barWidth / 2f

            // 从下往上堆叠每个习惯的值
            var stackedHeight = 0f
            habits.forEach { habit ->
                val value = point.values[habit.id] ?: 0f
                if (value > 0f) {
                    val segH = (value / maxValue) * plotH
                    val segTop = plotBottom - stackedHeight - segH
                    drawRoundRect(
                        color = habit.color,
                        topLeft = Offset(barLeft, segTop),
                        size = Size(barWidth, segH.coerceAtLeast(2.dp.toPx())),
                        cornerRadius = CornerRadius(corner, corner)
                    )
                    stackedHeight += segH
                }
            }
        }
    }
}

// ==================== LineChartCard ====================

/**
 * 曲线图卡片
 * - 每个习惯一条折线，颜色取 habit.color
 * - 数据点用小圆圈标记
 * - 点击数据点弹出 ChartDetailTag 浮层
 */
@Composable
fun LineChartCard(
    data: List<ChartDataPoint>,
    habits: List<HabitType>,
    metric: ChartMetric,
    onBarClick: (ChartDataPoint) -> Unit
) {
    var selectedPoint by remember { mutableStateOf<ChartDataPoint?>(null) }
    // 数据变化时清除选中态
    LaunchedEffect(data) { selectedPoint = null }

    val cardShape = RoundedCornerShape(20.dp)
    val hasData = data.isNotEmpty() && data.any { it.values.values.any { v -> v > 0f } }
    val maxValue = remember(data, metric) {
        (data.maxOfOrNull { it.values.values.maxOrNull() ?: 0f } ?: 0f).coerceAtLeast(1f)
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .naturalShadow(elevation = 6.dp, shape = cardShape, alpha = 0.08f),
            shape = cardShape,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ShowChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "曲线图 · ${metric.displayName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))

                if (!hasData) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "暂无记录",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LineChartCanvas(
                        data = data,
                        habits = habits,
                        maxValue = maxValue,
                        onPointClick = { point ->
                            selectedPoint = point
                            onBarClick(point)
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    XAxisLabels(data)
                }
            }
        }

        // 详情浮层 + 透明遮罩（点击外部关闭）
        selectedPoint?.let { point ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { selectedPoint = null }
            )
            ChartDetailTag(
                dataPoint = point,
                habits = habits,
                metric = metric,
                onDismiss = { selectedPoint = null },
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

/**
 * 曲线图画布
 */
@Composable
private fun LineChartCanvas(
    data: List<ChartDataPoint>,
    habits: List<HabitType>,
    maxValue: Float,
    onPointClick: (ChartDataPoint) -> Unit
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .pointerInput(data) {
                detectTapGestures { offset ->
                    val leftPad = 8.dp.toPx()
                    val rightPad = 8.dp.toPx()
                    val plotW = size.width - leftPad - rightPad
                    if (data.isNotEmpty() && plotW > 0f) {
                        val slotWidth = plotW / data.size
                        val index = ((offset.x - leftPad) / slotWidth)
                            .roundToInt()
                            .coerceIn(0, data.size - 1)
                        onPointClick(data[index])
                    }
                }
            }
    ) {
        val leftPad = 8.dp.toPx()
        val rightPad = 8.dp.toPx()
        val topPad = 8.dp.toPx()
        val bottomPad = 6.dp.toPx()
        val plotLeft = leftPad
        val plotW = size.width - leftPad - rightPad
        val plotH = size.height - topPad - bottomPad
        val plotTop = topPad
        val plotBottom = size.height - bottomPad

        // 水平网格线
        val gridCount = 4
        for (g in 0..gridCount) {
            val y = plotTop + plotH * (g.toFloat() / gridCount)
            drawLine(
                color = gridColor,
                start = Offset(plotLeft, y),
                end = Offset(plotLeft + plotW, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val slotWidth = plotW / data.size
        val pointRadius = 4.dp.toPx()

        // 第一遍：绘制所有折线
        habits.forEach { habit ->
            val path = Path()
            data.forEachIndexed { i, point ->
                val x = plotLeft + slotWidth * (i + 0.5f)
                val value = point.values[habit.id] ?: 0f
                val y = plotBottom - (value / maxValue) * plotH
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = habit.color,
                style = Stroke(width = 2.5.dp.toPx())
            )
        }

        // 第二遍：在折线之上绘制数据点圆圈（仅非零值）
        habits.forEach { habit ->
            data.forEachIndexed { i, point ->
                val value = point.values[habit.id] ?: 0f
                if (value > 0f) {
                    val x = plotLeft + slotWidth * (i + 0.5f)
                    val y = plotBottom - (value / maxValue) * plotH
                    drawCircle(
                        color = habit.color,
                        radius = pointRadius,
                        center = Offset(x, y)
                    )
                }
            }
        }
    }
}
