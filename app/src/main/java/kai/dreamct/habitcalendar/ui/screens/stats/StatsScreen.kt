package kai.dreamct.habitcalendar.ui.screens.stats

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import kai.dreamct.habitcalendar.models.ChartMetric
import kai.dreamct.habitcalendar.models.HabitSummary
import kai.dreamct.habitcalendar.models.HabitType
import kai.dreamct.habitcalendar.models.MOCK_HABITS
import kai.dreamct.habitcalendar.ui.components.TrendChartCard
import kai.dreamct.habitcalendar.ui.components.formatMetricValue
import kai.dreamct.habitcalendar.ui.theme.layeredBorder
import kai.dreamct.habitcalendar.ui.theme.naturalShadow
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun StatsScreen(
    viewModel: StatsViewModel = viewModel()
) {
    var selectedTab by rememberSaveable { mutableStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "数据统计",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "截至今天 · 实时汇总",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatsTabSwitcher(selected = selectedTab, onSelect = { selectedTab = it })
        }

        Spacer(modifier = Modifier.height(20.dp))

        when (selectedTab) {
            0 -> OverviewTab(viewModel)
            else -> HabitsTab(viewModel)
        }
    }
}

/** 顶栏右侧的分段切换器：概览 / 习惯 */
@Composable
private fun StatsTabSwitcher(selected: Int, onSelect: (Int) -> Unit) {
    val labels = listOf("概览", "习惯")
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            labels.forEachIndexed { index, label ->
                val isSelected = index == selected
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent
                        )
                        .clickable { onSelect(index) }
                        .padding(horizontal = 16.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

// ==================== 概览页 ====================

@Composable
private fun OverviewTab(viewModel: StatsViewModel) {
    val overview by viewModel.overview.collectAsState()
    val summaries by viewModel.summaries.collectAsState()
    val stats by viewModel.statCards.collectAsState()
    val chartData by viewModel.barChartData.collectAsState()
    val habits by viewModel.habits.collectAsState()
    val timeScale by viewModel.timeScale.collectAsState()
    val metric by viewModel.metric.collectAsState()
    val trackedIds by viewModel.trackedHabitIds.collectAsState()
    val trackedBriefs by viewModel.trackedGoalsBrief.collectAsState()
    val habitDayStats by viewModel.habitDayStats.collectAsState()
    // 当前打开打卡日历的习惯（null 表示未打开）
    var calendarHabit by remember { mutableStateOf<HabitType?>(null) }
    // 卡片存在与否只依赖同步可得的追踪配置；数据未就绪时先用习惯缓存占位，
    // 避免异步数据到达后才插入 item 导致卡片突然出现
    val briefs = if (trackedBriefs.isNotEmpty()) {
        trackedBriefs
    } else {
        MOCK_HABITS
            .filter { it.id in trackedIds }
            .map { habit ->
                TrackedGoalBrief(
                    habit = habit,
                    todayCompletion = 0f,
                    weekCompletions = List(7) { 0f },
                    weekAchievedDays = 0,
                    streak = 0
                )
            }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(20.dp),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item { OverviewCard(overview) }

        if (trackedIds.isNotEmpty()) {
            item {
                TrackedGoalsBriefCard(
                    briefs = briefs,
                    placeholderCount = trackedIds.size
                )
            }
        }

        item {
            TrendChartCard(
                data = chartData,
                habits = habits,
                metric = metric,
                timeScale = timeScale,
                onTimeScaleChange = viewModel::setTimeScale,
                onMetricChange = viewModel::setMetric
            )
        }

        item {
            HabitsRankingCard(
                summaries = summaries,
                stats = stats,
                metric = metric,
                onHabitClick = { habit ->
                    viewModel.setCalendarHabit(habit.id)
                    calendarHabit = habit
                }
            )
        }
    }

    calendarHabit?.let { habit ->
        HabitCalendarDialog(
            habit = habit,
            dayStats = habitDayStats,
            initialMetric = metric,
            onDismiss = {
                calendarHabit = null
                viewModel.setCalendarHabit(null)
            }
        )
    }
}

/** 唯一渐变焦点卡：今日完成度 + 较昨日变化 + 近 7 天迷你柱 + 三项摘要 */
@Composable
private fun OverviewCard(overview: StatsOverview) {
    val shape = RoundedCornerShape(24.dp)
    val gradient = rememberOverviewGradient()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .naturalShadow(elevation = 10.dp, shape = shape, alpha = 0.06f)
            .clip(shape)
            .background(gradient)
            .padding(20.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "今日完成度",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${(overview.todayCompletion * 100).roundToInt()}%",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        DeltaPill(
                            today = overview.todayCompletion,
                            yesterday = overview.yesterdayCompletion,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                }
                Last7DayBars(overview.last7DayCounts)
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                OverviewStat(
                    label = "最长当前连续",
                    value = "${overview.longestStreak} 天",
                    modifier = Modifier.weight(1f)
                )
                OverviewDivider()
                OverviewStat(
                    label = "近 7 天打卡",
                    value = "${overview.last7DayCounts.sum()} 次",
                    modifier = Modifier.weight(1f)
                )
                OverviewDivider()
                OverviewStat(
                    label = "今日时长",
                    value = formatMetricValue(
                        ChartMetric.DURATION,
                        overview.todayDurationMinutes.toFloat()
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DeltaPill(
    today: Float,
    yesterday: Float,
    modifier: Modifier = Modifier
) {
    val delta = ((today - yesterday) * 100).roundToInt()
    val icon = when {
        delta > 0 -> Icons.Default.ArrowUpward
        delta < 0 -> Icons.Default.ArrowDownward
        else -> Icons.Default.Remove
    }
    val text = when {
        delta > 0 -> "较昨日 +$delta%"
        delta < 0 -> "较昨日 -${abs(delta)}%"
        else -> "较昨日持平"
    }

    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/** 近 7 天迷你柱：最后一根代表今天 */
@Composable
private fun Last7DayBars(counts: List<Int>) {
    val max = (counts.maxOrNull() ?: 0).coerceAtLeast(1)
    val hasAny = counts.any { it > 0 }
    val inactiveColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)

    Column(horizontalAlignment = Alignment.End) {
        Row(
            modifier = Modifier.height(40.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            counts.forEachIndexed { index, count ->
                val isToday = index == counts.lastIndex
                val barHeight = (8f + 30f * count / max).dp
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height(barHeight)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (isToday && hasAny) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                inactiveColor
                            }
                        )
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "近 7 天",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun OverviewStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun OverviewDivider() {
    Box(
        modifier = Modifier
            .width(0.5.dp)
            .height(24.dp)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
    )
}

/** 降低强度的三色渐变，避免与每日一言卡抢视觉重心 */
@Composable
private fun rememberOverviewGradient(): Brush {
    val scheme = MaterialTheme.colorScheme
    val isLight = scheme.surface.luminance() > 0.5f
    return remember(
        isLight,
        scheme.surface,
        scheme.primaryContainer,
        scheme.tertiaryContainer,
        scheme.secondaryContainer
    ) {
        Brush.linearGradient(
            colors = if (isLight) {
                listOf(
                    lerp(scheme.surface, scheme.primaryContainer, 0.75f),
                    lerp(scheme.surface, scheme.tertiaryContainer, 0.55f),
                    lerp(scheme.surface, scheme.secondaryContainer, 0.72f)
                )
            } else {
                listOf(
                    lerp(scheme.surface, scheme.primaryContainer, 0.45f),
                    lerp(scheme.surface, scheme.primaryContainer, 0.22f)
                )
            },
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }
}

// ==================== 追踪目标简报 ====================

/**
 * 追踪打卡目标数据简报：卡片底色由各目标的项目颜色依次拼接成渐变
 * （如 A、B 两个目标 → A 色渐变 + B 色渐变），内容为各目标今日进度与连续天数。
 */
@Composable
private fun TrackedGoalsBriefCard(
    briefs: List<TrackedGoalBrief>,
    placeholderCount: Int = briefs.size
) {
    val shape = RoundedCornerShape(22.dp)
    val gradient = rememberTrackedGoalsGradient(briefs.map { it.habit.color })
    val achievedToday = briefs.count { it.todayCompletion >= 1f }
    val totalCount = if (briefs.isEmpty()) placeholderCount else briefs.size

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .naturalShadow(elevation = 8.dp, shape = shape, alpha = 0.06f)
            .clip(shape)
            .background(gradient)
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "追踪目标",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "今日 $achievedToday/$totalCount 项达标",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (briefs.isEmpty()) {
                // 习惯缓存也尚未加载时的兜底骨架，占位高度与真实行一致
                repeat(totalCount.coerceAtLeast(1)) { index ->
                    if (index > 0) Spacer(modifier = Modifier.height(16.dp))
                    TrackedGoalBriefSkeletonRow()
                }
            } else {
                briefs.forEachIndexed { index, brief ->
                    if (index > 0) Spacer(modifier = Modifier.height(16.dp))
                    TrackedGoalBriefRow(brief = brief)
                }
            }
        }
    }
}

/**
 * 单个追踪目标：今日百分比 + 当前连续 + 近 7 天迷你柱趋势 + 本周达标天数。
 * 与下方「习惯分项」的进度条列表区分开，这里用趋势柱表达一周走势。
 */
@Composable
private fun TrackedGoalBriefRow(brief: TrackedGoalBrief) {
    val habit = brief.habit
    val animatedToday by animateFloatAsState(
        targetValue = brief.todayCompletion.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "trackedBriefToday"
    )
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val todayTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = habit.icon,
                    contentDescription = null,
                    tint = habit.color,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = habit.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (brief.streak > 0) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "连续 ${brief.streak} 天",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = "${(animatedToday * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
                modifier = Modifier.widthIn(min = 38.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.Bottom) {
            // 与标题文字左对齐（28dp 图标 + 10dp 间距）
            Spacer(modifier = Modifier.width(38.dp))

            Row(
                modifier = Modifier
                    .width(112.dp)
                    .height(20.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                brief.weekCompletions.forEachIndexed { index, completion ->
                    val value = completion.coerceIn(0f, 1f)
                    val isToday = index == brief.weekCompletions.lastIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height((3f + 17f * value).dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                when {
                                    value > 0f && isToday -> habit.color
                                    value > 0f -> habit.color.copy(alpha = 0.42f)
                                    isToday -> todayTrackColor
                                    else -> trackColor
                                }
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = "7 天达标 ${brief.weekAchievedDays} 天",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

/** 简报数据尚未就绪时的骨架行，尺寸与 [TrackedGoalBriefRow] 保持一致避免高度跳动 */
@Composable
private fun TrackedGoalBriefSkeletonRow() {
    val blockColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(blockColor, CircleShape)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(blockColor)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row {
            Spacer(modifier = Modifier.width(38.dp))
            Box(
                modifier = Modifier
                    .width(112.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(blockColor)
            )
        }
    }
}

/**
 * 追踪目标简报的拼接渐变：每个目标贡献两段自身颜色（浅 → 深），
 * 多目标时按顺序首尾相接，形成 A 色渐变 + B 色渐变 + … 的卡片底色。
 * 颜色以低比例混入表面色，只留若有似无的色彩氛围，避免多色拼接显得花哨。
 */
@Composable
private fun rememberTrackedGoalsGradient(colors: List<Color>): Brush {
    val scheme = MaterialTheme.colorScheme
    val isLight = scheme.surface.luminance() > 0.5f
    return remember(colors, isLight, scheme.surface) {
        val stops = colors.flatMap { base ->
            if (isLight) {
                listOf(
                    lerp(scheme.surface, base, 0.14f),
                    lerp(scheme.surface, base, 0.26f)
                )
            } else {
                listOf(
                    lerp(scheme.surface, base, 0.16f),
                    lerp(scheme.surface, base, 0.30f)
                )
            }
        }.ifEmpty {
            listOf(scheme.surface, scheme.surface)
        }
        Brush.linearGradient(
            colors = stops,
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }
}

// ==================== 习惯分项排行 ====================

@Composable
private fun HabitsRankingCard(
    summaries: List<HabitSummary>,
    stats: List<HabitStatData>,
    metric: ChartMetric,
    onHabitClick: (HabitType) -> Unit
) {
    val streakById = stats.associate { it.habit.id to it.streak }
    val ranked = summaries.sortedWith(
        compareByDescending<HabitSummary> { it.todayCompletion }
            .thenByDescending { streakById[it.habit.id] ?: 0 }
    )
    val cardShape = RoundedCornerShape(22.dp)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "习惯分项",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "今日 · 按完成度",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surface,
            border = layeredBorder()
        ) {
            if (ranked.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "还没有习惯",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "添加习惯后，这里会按今日完成度排序",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column {
                    ranked.forEachIndexed { index, summary ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        }
                        HabitRankingRow(
                            summary = summary,
                            streak = streakById[summary.habit.id] ?: 0,
                            metric = metric,
                            onClick = { onHabitClick(summary.habit) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitRankingRow(
    summary: HabitSummary,
    streak: Int,
    metric: ChartMetric,
    onClick: () -> Unit
) {
    val habit = summary.habit
    val value = when (metric) {
        ChartMetric.COUNT -> summary.todayCount.toFloat()
        ChartMetric.DURATION -> summary.todayDurationMinutes.toFloat()
        ChartMetric.COMPLETION -> summary.todayCompletion
    }
    val isCompleted = summary.todayCompletion >= 1f
    val status = when {
        isCompleted -> "今日达标"
        streak > 0 -> "连续 $streak 天"
        else -> "待完成"
    }
    val animatedFraction by animateFloatAsState(
        targetValue = summary.todayCompletion.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "rankingProgress"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(habit.color.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = habit.icon,
                contentDescription = null,
                tint = habit.color,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatMetricValue(metric, value),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = habit.color
                )
            }
            Spacer(modifier = Modifier.height(7.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CompletionBar(
                    fraction = animatedFraction,
                    color = habit.color,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCompleted) {
                        habit.color
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    textAlign = TextAlign.End,
                    modifier = Modifier.widthIn(min = 52.dp)
                )
            }
        }
    }
}

@Composable
private fun CompletionBar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    Canvas(
        modifier = modifier
            .height(6.dp)
            .clip(CircleShape)
    ) {
        val corner = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = trackColor,
            size = size,
            cornerRadius = corner
        )
        if (fraction > 0f) {
            drawRoundRect(
                color = color,
                size = Size(size.width * fraction, size.height),
                cornerRadius = corner
            )
        }
    }
}

// ==================== 单习惯打卡日历 ====================

/**
 * 单一习惯的打卡日历：只展示该习惯有记录的日期，
 * 支持在次数 / 时长 / 完成度之间切换，单元格颜色深浅按所选指标归一化。
 */
@Composable
private fun HabitCalendarDialog(
    habit: HabitType,
    dayStats: Map<LocalDate, HabitDayStat>,
    initialMetric: ChartMetric,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var month by remember { mutableStateOf(YearMonth.now()) }
    var metric by remember { mutableStateOf(initialMetric) }
    val currentMonth = YearMonth.now()

    // 当前月份有记录的日期，用于汇总与颜色归一化
    val monthStats = dayStats.filterKeys { YearMonth.from(it) == month }
    val maxCount = monthStats.values.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
    val maxMinutes = monthStats.values.maxOfOrNull { it.durationMinutes }?.coerceAtLeast(1) ?: 1

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colorScheme.surface,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                // 头部：习惯图标 + 名称
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(habit.color.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = habit.icon,
                            contentDescription = null,
                            tint = habit.color,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = habit.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "打卡日历",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "关闭",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 月份切换
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { month = month.minusMonths(1) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "上个月",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = "${month.year}年${month.monthValue}月",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    val canGoNext = month < currentMonth
                    IconButton(
                        onClick = { if (canGoNext) month = month.plusMonths(1) },
                        enabled = canGoNext,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "下个月",
                            tint = colorScheme.onSurfaceVariant.copy(alpha = if (canGoNext) 1f else 0.3f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                CalendarMetricChips(selected = metric, onSelect = { metric = it })

                Spacer(modifier = Modifier.height(10.dp))

                // 星期表头
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("一", "二", "三", "四", "五", "六", "日").forEach { day ->
                        Text(
                            text = day,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 月视图：有记录的日期画格子并显示数值，无记录仅保留日期数字
                val leadingEmpty = month.atDay(1).dayOfWeek.value - 1
                val daysInMonth = month.lengthOfMonth()
                val weeks = (leadingEmpty + daysInMonth + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(weeks) { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            repeat(7) { columnIndex ->
                                val cellIndex = week * 7 + columnIndex
                                val dayOfMonth = cellIndex - leadingEmpty + 1
                                val cellModifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                val inMonth = dayOfMonth in 1..daysInMonth
                                val stat = if (inMonth) dayStats[month.atDay(dayOfMonth)] else null
                                when {
                                    !inMonth -> Box(modifier = cellModifier)
                                    stat == null -> Box(
                                        modifier = cellModifier,
                                        contentAlignment = Alignment.Center
                                    ) {
                                        // 无记录：保留日期数字，不画底色、不显示数值
                                        Text(
                                            text = "$dayOfMonth",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colorScheme.onSurface.copy(alpha = 0.38f)
                                        )
                                    }
                                    else -> {
                                        val intensity = when (metric) {
                                            ChartMetric.COUNT -> stat.count / maxCount.toFloat()
                                            ChartMetric.DURATION -> stat.durationMinutes / maxMinutes.toFloat()
                                            ChartMetric.COMPLETION -> stat.completion
                                        }.coerceIn(0f, 1f)
                                        Box(
                                            modifier = cellModifier
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(
                                                    habit.color.copy(alpha = 0.12f + 0.45f * intensity)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = "$dayOfMonth",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colorScheme.onSurface.copy(alpha = 0.6f)
                                                )
                                                Text(
                                                    text = habitDayCellText(stat, metric),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colorScheme.onSurface,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val recordDays = monthStats.size
                val totalCount = monthStats.values.sumOf { it.count }
                val totalMinutes = monthStats.values.sumOf { it.durationMinutes }
                Text(
                    text = buildString {
                        append("本月 $recordDays 天有记录 · $totalCount 次")
                        if (totalMinutes > 0) append(" · $totalMinutes 分钟")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** 日历指标切换：次数 / 时长 / 完成度 */
@Composable
private fun CalendarMetricChips(
    selected: ChartMetric,
    onSelect: (ChartMetric) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ChartMetric.entries.forEach { metric ->
            val isSelected = metric == selected
            Surface(
                shape = CircleShape,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                } else {
                    Color.Transparent
                },
                contentColor = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onSelect(metric) }
            ) {
                Text(
                    text = when (metric) {
                        ChartMetric.COMPLETION -> "完成度"
                        else -> metric.displayName
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

/** 日历单元格数值：按所选指标展示次数 / 时长 / 完成度 */
private fun habitDayCellText(stat: HabitDayStat, metric: ChartMetric): String = when (metric) {
    ChartMetric.COUNT -> "${stat.count}次"
    ChartMetric.DURATION -> "${stat.durationMinutes}分"
    ChartMetric.COMPLETION -> "${(stat.completion * 100).roundToInt()}%"
}

// ==================== 习惯页 ====================

@Composable
private fun HabitsTab(viewModel: StatsViewModel) {
    val stats by viewModel.statCards.collectAsState()
    val summaries by viewModel.summaries.collectAsState()

    if (stats.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.BarChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "还没有统计数据",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "完成一次打卡后，这里会显示你的坚持",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        val completed = summaries.count { it.todayCompletion >= 1f }
        val longest = stats.maxOf { it.streak }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            item {
                Text(
                    text = "${stats.size} 个习惯 · 今日 $completed 项达标 · 最长连续 $longest 天",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(stats, key = { it.habit.id }) { stat ->
                HabitCard(stat = stat)
            }
        }
    }
}

@Composable
private fun HabitCard(stat: HabitStatData, initialExpanded: Boolean = false) {
    var isExpanded by remember { mutableStateOf(initialExpanded) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "expandArrow"
    )
    val cardShape = RoundedCornerShape(22.dp)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        color = MaterialTheme.colorScheme.surface,
        border = layeredBorder(lightAlpha = 0.35f, darkAlpha = 0.8f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // 头部：图标 + 名称 + 今日状态胶囊 + 展开箭头（整行可点击）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { isExpanded = !isExpanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(
                            stat.habit.color.copy(alpha = 0.10f),
                            RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = stat.habit.icon,
                        contentDescription = null,
                        tint = stat.habit.color,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Text(
                    text = stat.habit.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                TodayStatusPill(done = stat.isCheckedInToday, color = stat.habit.color)

                Spacer(modifier = Modifier.width(4.dp))

                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "收起" else "展开",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(arrowRotation)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 常显：当前连续 / 历史最长
            Row(verticalAlignment = Alignment.CenterVertically) {
                StreakBlock(
                    label = "当前连续",
                    days = stat.streak,
                    valueColor = if (stat.streak > 0) {
                        stat.habit.color
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(0.5.dp)
                        .height(30.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                StreakBlock(
                    label = "历史最长",
                    days = stat.bestStreak,
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessLow)
                ) + fadeIn(),
                exit = shrinkVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessLow)
                ) + fadeOut()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiniStatTile(
                            label = "本月累计",
                            value = "${stat.monthCount} 次",
                            modifier = Modifier.weight(1f)
                        )
                        MiniStatTile(
                            label = "累计总量",
                            value = "${stat.totalCount} 次",
                            modifier = Modifier.weight(1f)
                        )
                        MiniStatTile(
                            label = "距离上次",
                            value = stat.durationString,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "打卡分布（近 6 个月）",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        HeatLegend(baseColor = stat.habit.color)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    ContributionGrid(
                        contributionData = stat.contributionData,
                        baseColor = stat.habit.color
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayStatusPill(done: Boolean, color: Color) {
    Surface(
        shape = CircleShape,
        color = if (done) {
            color.copy(alpha = 0.12f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (done) color else MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Text(
            text = if (done) "已打卡" else "待打卡",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (done) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun StreakBlock(
    label: String,
    days: Int,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = if (days > 0) "$days" else "—",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
            if (days > 0) {
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "天",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MiniStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HeatLegend(baseColor: Color) {
    val levels = listOf(
        MaterialTheme.colorScheme.surfaceContainerHighest,
        baseColor.copy(alpha = 0.35f),
        baseColor.copy(alpha = 0.65f),
        baseColor
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "少",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            levels.forEach { color ->
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(color)
                )
            }
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "多",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ContributionGrid(
    contributionData: Map<LocalDate, Int>,
    baseColor: Color
) {
    val today = LocalDate.now()
    // 26 周 ≈ 6 个月，与 ViewModel 的贡献数据过滤口径一致
    val weeksToShow = 26
    val startDate = today.minusWeeks(weeksToShow.toLong())
        .with(java.time.DayOfWeek.SUNDAY)
    val emptyColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        for (week in 0 until weeksToShow) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                for (day in 0 until 7) {
                    val date = startDate.plusWeeks(week.toLong()).plusDays(day.toLong())
                    if (date.isAfter(today)) {
                        Box(modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f))
                    } else {
                        val count = contributionData[date] ?: 0
                        val alpha = when {
                            count == 0 -> 0f
                            count == 1 -> 0.35f
                            count == 2 -> 0.65f
                            else -> 1f
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (count == 0) emptyColor else baseColor.copy(alpha = alpha)
                                )
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HabitCardPreview() {
    val sampleHabit = MOCK_HABITS.first()
    val sampleData = HabitStatData(
        habit = sampleHabit,
        monthCount = 12,
        totalCount = 156,
        streak = 5,
        bestStreak = 21,
        isCheckedInToday = true,
        lastCheckIn = LocalDateTime.now(),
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
private fun HabitCardExpandedPreview() {
    val sampleHabit = MOCK_HABITS.last()
    val today = LocalDate.now()
    val sampleData = HabitStatData(
        habit = sampleHabit,
        monthCount = 20,
        totalCount = 312,
        streak = 14,
        bestStreak = 28,
        isCheckedInToday = false,
        lastCheckIn = LocalDateTime.now().minusDays(1),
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
