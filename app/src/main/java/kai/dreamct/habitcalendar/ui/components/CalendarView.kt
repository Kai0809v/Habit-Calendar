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
    isExpanded: Boolean = true, // 是否展开
    onDateClick: (LocalDate) -> Unit
) {
    val daysInMonth = currentMonth.lengthOfMonth()
    val firstDayOfWeek = currentMonth.atDay(1).dayOfWeek.value % 7 // 0=Sun, 1=Mon...

    // 获取今天的日期用于对比
    val today = LocalDate.now()

    // 计算总天数（包含填充）
    val totalCells = firstDayOfWeek + daysInMonth
    val totalRows = (totalCells + 6) / 7
    
    // 如果折叠，我们只显示最后两行（或者当前日期所在的行及其前一行）
    val startCellIndex = if (isExpanded) 0 else {
        if (currentMonth == YearMonth.now()) {
            val todayCellIndex = firstDayOfWeek + today.dayOfMonth - 1
            val todayRow = todayCellIndex / 7
            val startRow = (todayRow - 1).coerceAtLeast(0)
            startRow * 7
        } else {
            ((totalRows - 2) * 7).coerceAtLeast(0)
        }
    }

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
        val calendarHeight = if (isExpanded) 350.dp else 130.dp

        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            contentPadding = PaddingValues(vertical = 8.dp),
            modifier = Modifier.height(calendarHeight)
        ) {
            val cellCount = if (isExpanded) totalCells else 14
            
            items(cellCount) { index ->
                val absoluteIndex = startCellIndex + index
                if (absoluteIndex < firstDayOfWeek) {
                    Spacer(modifier = Modifier.aspectRatio(1f))
                } else if (absoluteIndex < totalCells) {
                    val day = absoluteIndex - firstDayOfWeek + 1
                    val date = currentMonth.atDay(day)
                    val daysRecords = records.filter { it.dateTime.toLocalDate() == date }

                    CalendarDayCell(
                        day = day,
                        isToday = date == today,
                        records = daysRecords,
                        habits = habits,
                        onClick = { onDateClick(date) }
                    )
                } else {
                    Spacer(modifier = Modifier.aspectRatio(1f))
                }
            }
        }
    }
}

@Composable
fun CalendarDayCell(
    day: Int,
    isToday: Boolean,
    records: List<CheckInRecord>,
    habits: List<HabitType>,
    onClick: () -> Unit
) {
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

            if (isToday) {
                if (!hasRecords) {
                    drawCircle(color = primaryColor)
                } else {
                    drawCircle(
                        color = primaryColor,
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }
            }

            if (hasRecords) {
                val sweepAngle = 360f / records.size
                val scaleFactor = if (isToday) 0.85f else 1.0f
                val radius = size.minDimension / 2 * scaleFactor

                records.forEachIndexed { index, record ->
                    val habitColor = habits.find { it.id == record.habitId }?.color ?: Color.Gray

                    drawArc(
                        color = habitColor,
                        startAngle = index * sweepAngle - 90f,
                        sweepAngle = sweepAngle,
                        useCenter = true,
                        topLeft = center.minus(androidx.compose.ui.geometry.Offset(radius, radius)),
                        size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2)
                    )
                }
            }
        }

        val textColor = when {
            isToday && records.isEmpty() -> onPrimaryColor
            records.isNotEmpty() -> Color.White
            else -> onSurfaceColor
        }

        val fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Normal

        Text(
            text = day.toString(),
            color = textColor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = fontWeight
        )
    }
}
