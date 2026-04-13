package kai.dreamct.habitcalendar.ui.components
// 轮盘选择器
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kai.dreamct.habitcalendar.models.HabitType
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// 轮盘尺寸
private val CONTAINER_SIZE = 240.dp//容器
// 扇形半径为容器尺寸的 0.8 倍
private val SECTOR_RADIUS_DP = CONTAINER_SIZE * 0.8f / 2 // 直径转半径（dp 单位）
private val MIN_DRAG_DISTANCE = 20.dp
private val MAX_DRAG_DISTANCE = 150.dp

@Composable
fun WheelPicker(
    habits: List<HabitType>,
    touchPosition: Offset,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val sectorAngle = 360f / habits.size
    val minDistancePx = with(density) { MIN_DRAG_DISTANCE.toPx() }
    val maxDistancePx = with(density) { MAX_DRAG_DISTANCE.toPx() }

    // --- 1. 计算当前选中项 ---
    val touchDistance = sqrt(touchPosition.x * touchPosition.x + touchPosition.y * touchPosition.y)
    val angleRad = atan2(touchPosition.y, touchPosition.x)
    val angleDeg = (angleRad * (180 / PI)).toFloat()
    val dragAngle = (angleDeg + 360) % 360
    val normalizedAngle = (dragAngle + 90) % 360

    val isSelecting = touchDistance in minDistancePx..maxDistancePx

    val selectedIndex = if (isSelecting) {
        ((normalizedAngle / sectorAngle).toInt() % habits.size).coerceIn(0, habits.lastIndex)
    } else {
        -1
    }

    // 震动
    LaunchedEffect(selectedIndex) {
        if (selectedIndex != -1) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    // 核心布局：使用 Alignment.Center 确保所有层级重叠在圆心
    Box(modifier = modifier.size(CONTAINER_SIZE), contentAlignment = Alignment.Center) {

        // --- 层级 A: 背景扇形 ---
        Canvas(modifier = Modifier.fillMaxSize()) {
            // 转换为像素单位（复用顶部声明的扇形半径）
            val sectorRadiusPx = with(density) { SECTOR_RADIUS_DP.toPx() }
            val arcSize = sectorRadiusPx * 2f // 扇形所在矩形的尺寸（直径）
            // 计算平移量使扇形在画布中居中
            val translateX = (size.width - arcSize) / 2f
            val translateY = (size.height - arcSize) / 2f

            habits.forEachIndexed { index, habit ->
                val isSelected = index == selectedIndex

                // 关键点：扇形是从 -90 度开始画的 (12点钟方向)
                val startAngle = index * sectorAngle - 90f
                // 计算扇形中轴线的弧度
                val midAngleRad = (startAngle + sectorAngle / 2) * (PI / 180)

                // 扇形弹出向量
                val popOutDistance = if (isSelected) 30f else 0f
                val dx = popOutDistance * cos(midAngleRad).toFloat()
                val dy = popOutDistance * sin(midAngleRad).toFloat()

                withTransform({
                    // 先平移到居中位置，再叠加弹出偏移
                    translate(translateX + dx, translateY + dy)
                }) {
                    drawArc(
                        color = if (isSelected) habit.color else habit.color.copy(alpha = 0.9f),
                        startAngle = startAngle,
                        sweepAngle = sectorAngle,
                        useCenter = true, // 填充到圆心
                        size = Size(arcSize, arcSize) // 使用计算的扇形尺寸
                    )

                    if (isSelected) {
                        drawArc(
                            color = Color.White,
                            startAngle = startAngle,
                            sweepAngle = sectorAngle,
                            useCenter = true,
                            size = Size(arcSize, arcSize), // 选中状态边框同样使用新尺寸
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }
            }
        }

        // --- 层级 B: 图标 (绝对对齐) ---
        // 新逻辑：图标放在扇形半径的 70% 处（可根据视觉效果调整比例）
        val baseDistance = SECTOR_RADIUS_DP * 0.7f

        habits.forEachIndexed { index, habit ->
            val isSelected = index == selectedIndex

            // 1. 角度计算：必须与 Canvas 完全一致！
            val startAngle = index * sectorAngle - 90f
            val midAngleRad = (startAngle + sectorAngle / 2) * (PI / 180)


            // 弹出动画：与扇形移动距离保持比例一致
            val popOutOffset by animateDpAsState(
                targetValue = if (isSelected) 12.dp else 0.dp,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "pos"
            )

            // 缩放动画
            val iconScale by animateFloatAsState(
                targetValue = if (isSelected) 1.4f else 1.0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "scale"
            )

            // 3. 极坐标转直角坐标
            val currentDistance = baseDistance + popOutOffset
            val xOffset = currentDistance * cos(midAngleRad).toFloat()
            val yOffset = currentDistance * sin(midAngleRad).toFloat()

            // 4. 放置图标
            Icon(
                imageVector = habit.icon,
                contentDescription = habit.name,
                tint = Color.White,
                modifier = Modifier
                    .size(24.dp) // 固定图标大小
                    .scale(iconScale)
                    .offset {
                        IntOffset(xOffset.roundToPx(), yOffset.roundToPx())
                    }
            )
        }

        // --- 层级 C: 文字 ---
        if (selectedIndex != -1) {
            Text(
                text = habits[selectedIndex].name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-CONTAINER_SIZE / 2) - 40.dp)
            )
        }
    }
}

// 辅助函数
fun calculateSelectedHabit(touchPosition: Offset, habits: List<HabitType>, density: androidx.compose.ui.unit.Density): HabitType? {
    val minDistancePx = with(density) { MIN_DRAG_DISTANCE.toPx() }
    val maxDistancePx = with(density) { MAX_DRAG_DISTANCE.toPx() }
    val touchDistance = sqrt(touchPosition.x * touchPosition.x + touchPosition.y * touchPosition.y)

    if (touchDistance < minDistancePx || touchDistance > maxDistancePx) return null

    val sectorAngle = 360f / habits.size
    val angleRad = atan2(touchPosition.y, touchPosition.x)
    val angleDeg = (angleRad * (180 / PI)).toFloat()
    val dragAngle = (angleDeg + 360) % 360
    val normalizedAngle = (dragAngle + 90) % 360
    val index = ((normalizedAngle / sectorAngle).toInt() % habits.size).coerceIn(0, habits.lastIndex)

    return habits[index]
}