package kai.dreamct.habitcalendar.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kai.dreamct.habitcalendar.models.CheckInRecord
import kai.dreamct.habitcalendar.models.HabitType
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarView(
    currentMonth: YearMonth,
    records: List<CheckInRecord>,
    habits: List<HabitType>,
    onDateClick: (LocalDate) -> Unit
) {
    val daysInMonth = currentMonth.lengthOfMonth()
    val firstDayOfWeek = currentMonth.atDay(1).dayOfWeek.value % 7 // 0=Sun, 1=Mon...

    // 获取今天的日期用于对比
    val today = LocalDate.now()

    Column {
        // 星期头
        Row(Modifier.fillMaxWidth()) {
            listOf("日", "一", "二", "三", "四", "五", "六").forEach {
                Text(
                    text = it,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 日期网格
        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            contentPadding = PaddingValues(vertical = 8.dp),
            // 使用 wrapContentHeight 避免在 Column 中无限高度问题
            modifier = Modifier.height(350.dp)
        ) {
            // 填充空白
            items(firstDayOfWeek) {
                Spacer(modifier = Modifier.aspectRatio(1f))
            }

            // 填充日期
            items(daysInMonth) { index ->
                val day = index + 1
                val date = currentMonth.atDay(day)
                val daysRecords = records.filter { it.dateTime.toLocalDate() == date }

                CalendarDayCell(
                    day = day,
                    isToday = date == today, // 传入是否是今天
                    records = daysRecords,
                    habits = habits,
                    onClick = { onDateClick(date) }
                )
            }
        }
    }
}

@Composable
fun CalendarDayCell(
    day: Int,
    isToday: Boolean, // 新增参数
    records: List<CheckInRecord>,
    habits: List<HabitType>,
    onClick: () -> Unit
) {
    // 获取当前主题颜色
    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = Modifier
            .padding(4.dp)
            .aspectRatio(1f)
            .clip(CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val hasRecords = records.isNotEmpty()

            // --- 1. 绘制背景/高亮 ---
            if (isToday) {
                if (!hasRecords) {
                    // 情况 A: 今天，且【无】打卡 -> 画实心圆背景
                    drawCircle(color = primaryColor)
                } else {
                    // 情况 B: 今天，且【有】打卡 -> 画外圈描边 (为了不遮挡扇形)
                    // 使用 inset 稍微往内缩一点，防止边缘被 clip 切掉
                    drawCircle(
                        color = primaryColor,
                        style = Stroke(width = 2.5.dp.toPx()) // 加粗描边
                    )
                }
            }

            // --- 2. 绘制扇形统计图 (如果有记录) ---
            if (hasRecords) {
                val sweepAngle = 360f / records.size
                // 如果是今天且有记录，扇形稍微缩小一点点，让出位置给外面的圈圈，更有层次感
                val scaleFactor = if (isToday) 0.85f else 1.0f
                val radius = size.minDimension / 2 * scaleFactor

                records.forEachIndexed { index, record ->
                    val habitColor = habits.find { it.id == record.habitId }?.color ?: Color.Gray

                    drawArc(
                        color = habitColor,
                        startAngle = index * sweepAngle - 90f,
                        sweepAngle = sweepAngle,
                        useCenter = true,
                        // 自定义 Size 以实现缩放效果
                        topLeft = center.minus(androidx.compose.ui.geometry.Offset(radius, radius)),
                        size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2)
                    )
                }
            }
        }

        // --- 3. 绘制日期数字 ---
        // 颜色逻辑：
        // - 今天且没记录 -> 白色 (onPrimary)
        // - 有记录 (无论是不是今天) -> 白色 (因为扇形通常颜色较深)
        // - 普通日子没记录 -> 黑色 (onSurface)
        val textColor = when {
            isToday && records.isEmpty() -> onPrimaryColor
            records.isNotEmpty() -> Color.White
            else -> onSurfaceColor
        }

        // 如果是今天，字体加粗
        val fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Normal

        Text(
            text = day.toString(),
            color = textColor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = fontWeight
        )
    }
}