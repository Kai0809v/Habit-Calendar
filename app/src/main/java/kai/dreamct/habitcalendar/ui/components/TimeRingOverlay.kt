package kai.dreamct.habitcalendar.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.min

/**
 * 今日时间环：沿卡片圆角边缘绘制一圈"今日剩余时间"进度弧。
 *
 * - 起点固定在卡片上边缘的正中间（时钟 12 点位置）；
 * - 弧长 = 今日剩余时间比例，随时间推移前沿顺时针推进、进度由 1 变 0；
 * - 进度弧外缘与卡片边缘重合，线宽整体向内展开；
 * - 前沿（非起点端）带彗尾光晕、扩散脉冲与光点，体现时间正在流逝。
 *
 * @param remaining 今日剩余时间比例（1f..0f）
 * @param pulse 尾部流动脉冲值（0f..1f 循环）
 * @param brush 进度弧与光点使用的渐变画刷（与「每日一言」卡片同款）
 * @param cornerRadius 与卡片一致的圆角半径
 * @param strokeWidth 进度弧线宽（外缘贴合卡片边缘，向内展开）
 */
@Composable
fun TimeRingOverlay(
    remaining: Float,
    pulse: Float,
    brush: Brush,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    strokeWidth: Dp = 6.dp,
) {
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
    val headHighlight = Color.White.copy(alpha = 0.9f)

    Canvas(modifier) {
        val stroke = strokeWidth.toPx()
        // 外缘与卡片边缘重合：路径中心线只内缩半个线宽
        val inset = stroke / 2f
        if (size.width <= stroke || size.height <= stroke) return@Canvas

        val rect = Rect(inset, inset, size.width - inset, size.height - inset)
        val radius = (cornerRadius.toPx() - inset).coerceAtLeast(0f)

        // 路径从 12 点位置开始、顺时针绕行一整圈
        val perimeter = Path().apply { addRoundRectPerimeter(rect, radius) }

        // 轨道底环
        drawPath(perimeter, trackColor, style = Stroke(stroke))

        val measure = PathMeasure().apply { setPath(perimeter, false) }
        val total = measure.length
        if (total <= 0f) return@Canvas

        val remainingClamped = remaining.coerceIn(0f, 1f)
        if (remainingClamped <= 0.001f) return@Canvas

        // 剩余时间弧：从"此刻"（已流逝位置）顺时针一直画到 12 点
        // 线端用 Butt：12 点交汇处与卡片边缘齐平，前沿由光点收尾
        val headDistance = (1f - remainingClamped) * total
        val arc = Path()
        if (measure.getSegment(headDistance, total, arc, true)) {
            drawPath(arc, brush = brush, style = Stroke(stroke, cap = StrokeCap.Butt))
        }

        // 彗尾光晕：外层宽柔光 + 内层亮尾，双层叠加让前沿更醒目
        val trailLength = min(total * 0.09f, total - headDistance)
        if (trailLength > 1f) {
            val trail = Path()
            if (measure.getSegment(headDistance, headDistance + trailLength, trail, true)) {
                drawPath(
                    path = trail,
                    brush = brush,
                    alpha = 0.16f,
                    style = Stroke(stroke * 3.4f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = trail,
                    brush = brush,
                    alpha = 0.40f,
                    style = Stroke(stroke * 1.7f, cap = StrokeCap.Round)
                )
            }
        }

        // 尾部流动光点：扩散脉冲外圈 + 光晕 + 实心光点 + 白色高光核心
        val head = measure.getPosition(headDistance)

        // 脉冲光晕：向外扩散并淡出
        drawCircle(
            brush = brush,
            alpha = (1f - pulse) * 0.35f,
            radius = stroke * (1.0f + 1.8f * pulse),
            center = head
        )
        // 脉冲外圈：扩散中的细圆环
        drawCircle(
            brush = brush,
            alpha = (1f - pulse) * 0.70f,
            radius = stroke * (0.8f + 2.0f * pulse),
            center = head,
            style = Stroke(width = stroke * 0.5f, cap = StrokeCap.Round)
        )
        // 光点外发光
        drawCircle(
            brush = brush,
            alpha = 0.35f,
            radius = stroke * 1.6f,
            center = head
        )
        // 实心光点
        drawCircle(brush = brush, radius = stroke, center = head)
        // 高光核心
        drawCircle(color = headHighlight, radius = stroke * 0.38f, center = head)
    }
}

/**
 * 构造从矩形上边缘中点开始、顺时针绕行一圈的圆角矩形周长路径。
 * （默认的 addRoundRect 起点在左上角，无法直接对应时钟 12 点位置）
 */
private fun Path.addRoundRectPerimeter(rect: Rect, radius: Float) {
    val r = radius.coerceAtMost(min(rect.width, rect.height) / 2f)
    val left = rect.left
    val top = rect.top
    val right = rect.right
    val bottom = rect.bottom
    val centerX = rect.center.x

    moveTo(centerX, top)
    // 上边缘右半段 + 右上圆角
    lineTo(right - r, top)
    arcTo(Rect(right - 2 * r, top, right, top + 2 * r), -90f, 90f, false)
    // 右边缘 + 右下圆角
    lineTo(right, bottom - r)
    arcTo(Rect(right - 2 * r, bottom - 2 * r, right, bottom), 0f, 90f, false)
    // 下边缘 + 左下圆角
    lineTo(left + r, bottom)
    arcTo(Rect(left, bottom - 2 * r, left + 2 * r, bottom), 90f, 90f, false)
    // 左边缘 + 左上圆角
    lineTo(left, top + r)
    arcTo(Rect(left, top, left + 2 * r, top + 2 * r), 180f, 90f, false)
    // 上边缘左半段，回到 12 点起点
    lineTo(centerX, top)
}
