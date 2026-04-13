package kai.dreamct.habitcalendar.ui.screens.stats

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.math.absoluteValue
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StatsScreen(
    viewModel: StatsViewModel = viewModel()
) {
    val stats by viewModel.statCards.collectAsState()

    if (stats.isNotEmpty()) {
        // --- 修改点 2：设置卡片间距 pageSpacing ---
        val pagerState = rememberPagerState(pageCount = { stats.size })

        // 自动轮播逻辑
        LaunchedEffect(pagerState) {
            while (true) {
                delay(3000)
                // 只有当不是正在用户拖拽时才自动翻页
                if (!pagerState.isScrollInProgress) {
                    val nextPage = (pagerState.currentPage + 1) % stats.size
                    pagerState.animateScrollToPage(nextPage)
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "习惯追踪概览",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            // --- 修改点 3：Pager 布局优化 ---
            HorizontalPager(
                state = pagerState,
                // 设置内容边距，让左右两边的卡片露出来一点
                contentPadding = PaddingValues(horizontal = 50.dp),
                pageSpacing = 16.dp, // 显式设置页间距，防止粘连
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp) // 使用固定高度，防止宽高比计算导致的抖动
            ) { page ->
                val stat = stats[page]

                // --- 修改点 4：更平滑的动画计算 ---
                // 计算当前页面距离中心的偏移量 (0.0 表示完全居中，1.0 表示在旁边)
                val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction

                // 缩放范围：0.85 -> 1.0 (等比缩放，保护圆角形状)
                val scale = lerp(
                    start = 0.85f,
                    stop = 1f,
                    fraction = 1f - pageOffset.absoluteValue.coerceIn(0f, 1f)
                )
                // 透明度范围：0.6 -> 1.0
                val alpha = lerp(
                    start = 0.6f,
                    stop = 1f,
                    fraction = 1f - pageOffset.absoluteValue.coerceIn(0f, 1f)
                )

                CombinedStatCard(
                    stat = stat,
                    modifier = Modifier
                        .fillMaxSize() // 填满 Pager 给定的固定高度区域
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale // 保持 XY 缩放一致，防止变形
                            this.alpha = alpha
                            // 增加一点 Z 轴阴影变化，中间的浮起来
                            shadowElevation = if(page == pagerState.currentPage) 6.dp.toPx() else 0f
                        }
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // 指示器
            Row(
                Modifier.height(20.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(stats.size) { iteration ->
                    val isSelected = pagerState.currentPage == iteration
                    val color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    val width = if (isSelected) 16.dp else 8.dp // 选中变长

                    Box(
                        modifier = Modifier
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(color)
                            .size(width = width, height = 8.dp)
                    )
                }
            }
        }
    } else {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("暂无数据，快去打卡吧！", color = Color.Gray)
        }
    }
}

@Composable
fun CombinedStatCard(
    stat: HabitStatData,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        // 移除卡片默认颜色，我们在内部自己画背景
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // --- 上半部分：头部颜色块 (展示图标和名字) ---
            Box(
                modifier = Modifier
                    .weight(0.4f) // 占 40% 高度
                    .fillMaxWidth()
                    .background(stat.habit.color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = stat.habit.icon,
                        contentDescription = null,
                        tint = stat.habit.color,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stat.habit.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // --- 下半部分：数据展示 (左右分栏或上下分栏) ---
            // 这里采用简单的垂直排列，清晰明了
            Column(
                modifier = Modifier
                    .weight(0.6f)
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                // 数据行 1：本月累计
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("本月累计", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                        Text("${stat.currentMonth}月", style = MaterialTheme.typography.labelSmall, color = Color.LightGray)
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${stat.monthCount}",
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                            color = stat.habit.color
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("次", style = MaterialTheme.typography.bodyLarge, color = Color.Gray, modifier = Modifier.padding(bottom = 6.dp))
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                // 数据行 2：距离上次
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("距离上次", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)

                    Text(
                        text = stat.durationString,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Medium,
                        color = if(stat.lastCheckIn != null) MaterialTheme.colorScheme.onSurface else Color.Gray
                    )
                }
            }
        }
    }
}