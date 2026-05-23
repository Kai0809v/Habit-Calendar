package kai.dreamct.habitcalendar.ui.screens.stats

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import kai.dreamct.habitcalendar.models.MOCK_HABITS
import kai.dreamct.habitcalendar.ui.theme.naturalShadow
import java.time.LocalDate

@Composable
fun StatsScreen(
    viewModel: StatsViewModel = viewModel()
) {
    val stats by viewModel.statCards.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = "数据统计",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 24.dp)
        )

        if (stats.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("暂无数据，快去打卡吧！", color = Color.Gray)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 120.dp) // 增加高度避让
            ) {
                items(stats) { stat ->
                    HabitCard(stat = stat)
                }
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
        border = BorderStroke(1.dp, stat.habit.color.copy(alpha = 0.2f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    // 在左侧绘制 8dp 宽的色块
                    drawRect(
                        color = stat.habit.color,
                        topLeft = Offset.Zero,
                        size = Size(8.dp.toPx(), size.height)
                    )
                }
                .padding(start = 8.dp) // 为左侧色块留出空间
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // 顶部行：图标、名称、连续天数、展开按钮
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(stat.habit.color.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = stat.habit.icon,
                            contentDescription = null,
                            tint = stat.habit.color,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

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
                                    tint = Color(0xFFFF9800),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = " 连续 ${stat.streak} 天",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFF9800)
                                )
                            }
                        }
                    }

                    IconButton(onClick = { isExpanded = !isExpanded }) {
                        Icon(
                            imageVector = Icons.Default.ExpandMore,
                            contentDescription = "展开",
                            modifier = Modifier.rotate(rotationState)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 2. 数据概览行
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatItem(label = "本月累计", value = "${stat.monthCount}次", color = stat.habit.color)
                    StatItem(label = "距离上次", value = stat.durationString, color = MaterialTheme.colorScheme.onSurface)
                    StatItem(label = "累计总量", value = "${stat.totalCount}次", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                // 3. 展开部分：贡献图 (使用 AnimatedVisibility 直接控制高度，不再需要 Card 额外动画)
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessLow)) + fadeIn(),
                    exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessLow)) + fadeOut()
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(24.dp))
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
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = color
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
                            count == 0 -> 0.05f
                            count == 1 -> 0.3f
                            count == 2 -> 0.6f
                            else -> 1f
                        }

                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(2.dp))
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

