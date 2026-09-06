package kai.dreamct.habitcalendar.ui.screens.stats

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import kai.dreamct.habitcalendar.models.ChartMetric
import kai.dreamct.habitcalendar.models.HabitSummary
import kai.dreamct.habitcalendar.models.HabitType
import kai.dreamct.habitcalendar.models.MOCK_HABITS
import kai.dreamct.habitcalendar.ui.components.BarChartCard
import kai.dreamct.habitcalendar.ui.components.LineChartCard
import kai.dreamct.habitcalendar.ui.components.MetricSelector
import kai.dreamct.habitcalendar.ui.components.TimeScaleSelector
import kai.dreamct.habitcalendar.ui.components.formatMetricValue
import kai.dreamct.habitcalendar.ui.theme.naturalShadow
import java.time.LocalDate

@Composable
fun StatsScreen(
    viewModel: StatsViewModel = viewModel()
) {
    val stats by viewModel.statCards.collectAsState()
    var selectedTab by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "数据统计",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "查看你的习惯坚持情况",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("数据视图") },
                selectedContentColor = MaterialTheme.colorScheme.primary,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("习惯统计") },
                selectedContentColor = MaterialTheme.colorScheme.primary,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (selectedTab) {
            0 -> DataViewTab(viewModel)
            1 -> HabitsTab(stats)
        }
    }
}

/**
 * Tab1：数据视图 —— 时间尺度 / 指标选择 + 汇总卡片 + 柱状图 + 曲线图
 */
@Composable
private fun DataViewTab(viewModel: StatsViewModel) {
    val summaries by viewModel.summaries.collectAsState()
    val barData by viewModel.barChartData.collectAsState()
    val lineData by viewModel.lineChartData.collectAsState()
    val timeScale by viewModel.timeScale.collectAsState()
    val metric by viewModel.metric.collectAsState()
    val habits = MOCK_HABITS
    val hasDuration = habits.any { it.isDurationType }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        // 时间尺度选择器（日 / 周 / 月）
        item { TimeScaleSelector(timeScale, viewModel::setTimeScale) }

        // 指标选择器（仅当存在时长类习惯时显示时长选项）
        if (hasDuration) {
            item { MetricSelector(metric, viewModel::setMetric, habits) }
        }

        // 习惯汇总卡片（横向滚动）
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                items(summaries) { summary ->
                    SummaryCard(habit = summary.habit, summary = summary, metric = metric)
                }
            }
        }

        // 柱状图
        item {
            BarChartCard(
                data = barData,
                habits = habits,
                metric = metric,
                onBarClick = {}
            )
        }

        // 曲线图
        item {
            LineChartCard(
                data = lineData,
                habits = habits,
                metric = metric,
                onBarClick = {}
            )
        }
    }
}

/**
 * Tab2：习惯统计 —— 保留原有 LazyColumn + HabitCard
 */
@Composable
private fun HabitsTab(stats: List<HabitStatData>) {
    if (stats.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "暂无数据，快去打卡吧！",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            items(stats) { stat ->
                HabitCard(stat = stat)
            }
        }
    }
}

/**
 * 习惯汇总小卡片（数据视图 Tab 顶部横向滚动使用）
 */
@Composable
private fun SummaryCard(habit: HabitType, summary: HabitSummary, metric: ChartMetric) {
    val shape = RoundedCornerShape(18.dp)
    val todayVal: Float = when (metric) {
        ChartMetric.COUNT -> summary.todayCount.toFloat()
        ChartMetric.DURATION -> summary.todayDurationMinutes.toFloat()
    }
    val totalVal: Float = when (metric) {
        ChartMetric.COUNT -> summary.totalCount.toFloat()
        ChartMetric.DURATION -> summary.totalDurationMinutes.toFloat()
    }

    Card(
        modifier = Modifier
            .width(150.dp)
            .naturalShadow(elevation = 4.dp, shape = shape, alpha = 0.08f),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, habit.color.copy(alpha = 0.15f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(
                        color = habit.color,
                        topLeft = Offset.Zero,
                        size = Size(6.dp.toPx(), size.height)
                    )
                }
                .padding(start = 6.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(habit.color.copy(alpha = 0.12f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = habit.icon,
                            contentDescription = null,
                            tint = habit.color,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = habit.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = formatMetricValue(metric, todayVal),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = habit.color
                )
                Text(
                    text = "今日",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "累计 ${formatMetricValue(metric, totalVal)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
fun HabitCard(stat: HabitStatData, initialExpanded: Boolean = false) {
    var isExpanded by remember { mutableStateOf(initialExpanded) }
    val rotationState by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f)
    val cardShape = RoundedCornerShape(24.dp)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .naturalShadow(elevation = 6.dp, shape = cardShape, alpha = 0.08f),
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, stat.habit.color.copy(alpha = 0.15f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(
                        color = stat.habit.color,
                        topLeft = Offset.Zero,
                        size = Size(8.dp.toPx(), size.height)
                    )
                }
                .padding(start = 8.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                // 顶部行
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(stat.habit.color.copy(alpha = 0.12f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = stat.habit.icon,
                            contentDescription = null,
                            tint = stat.habit.color,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stat.habit.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (stat.streak > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "连续 ${stat.streak} 天",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(36.dp)
                    ) {
                        IconButton(onClick = { isExpanded = !isExpanded }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = "展开",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.rotate(rotationState)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // 数据概览行
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatItem(label = "本月累计", value = "${stat.monthCount}次", color = stat.habit.color)
                    StatItem(label = "距离上次", value = stat.durationString, color = MaterialTheme.colorScheme.onSurface)
                    StatItem(label = "累计总量", value = "${stat.totalCount}次", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                // 展开部分
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessLow)) + fadeIn(),
                    exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessLow)) + fadeOut()
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(20.dp))
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "打卡分布 (近6个月)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        ContributionGrid(
                            contributionData = stat.contributionData,
                            baseColor = stat.habit.color
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
    }
}

@Composable
fun ContributionGrid(
    contributionData: Map<LocalDate, Int>,
    baseColor: Color
) {
    val today = LocalDate.now()
    val weeksToShow = 24
    val startDate = today.minusWeeks(weeksToShow.toLong()).with(java.time.DayOfWeek.SUNDAY)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        for (w in 0 until weeksToShow) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                for (d in 0 until 7) {
                    val currentDate = startDate.plusWeeks(w.toLong()).plusDays(d.toLong())

                    if (currentDate.isAfter(today)) {
                        Box(modifier = Modifier.size(10.dp))
                    } else {
                        val count = contributionData[currentDate] ?: 0
                        val alpha = when {
                            count == 0 -> 0.06f
                            count == 1 -> 0.35f
                            count == 2 -> 0.65f
                            else -> 1f
                        }

                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(2.5.dp))
                                .background(baseColor.copy(alpha = alpha))
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HabitCardPreview() {
    val sampleHabit = MOCK_HABITS.first()
    val sampleData = HabitStatData(
        habit = sampleHabit,
        monthCount = 12,
        totalCount = 156,
        streak = 5,
        isCheckedInToday = true,
        lastCheckIn = java.time.LocalDateTime.now(),
        durationString = "刚刚",
        contributionData = mapOf(
            LocalDate.now() to 1,
            LocalDate.now().minusDays(1) to 2,
            LocalDate.now().minusDays(3) to 1
        )
    )

    MaterialTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            HabitCard(stat = sampleData)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HabitCardExpandedPreview() {
    val sampleHabit = MOCK_HABITS.last()
    val today = LocalDate.now()
    val sampleData = HabitStatData(
        habit = sampleHabit,
        monthCount = 20,
        totalCount = 312,
        streak = 14,
        isCheckedInToday = false,
        lastCheckIn = java.time.LocalDateTime.now().minusDays(1),
        durationString = "昨天",
        contributionData = (0..60).associate {
            today.minusDays(it.toLong()) to (0..3).random()
        }
    )

    MaterialTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            HabitCard(stat = sampleData, initialExpanded = true)
        }
    }
}
