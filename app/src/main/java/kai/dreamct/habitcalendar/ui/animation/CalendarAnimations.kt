package kai.dreamct.habitcalendar.ui.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

/**
 * 日历打卡动画效果（预留设置接口）。
 *
 * 日历单元格不是进度条组件，无法复用 [ProgressAnimationStyle]，
 * 因此为两种日历样式分别设计了独立的打卡动画：
 * - 圆点样式（CalendarDayCellDots）→ [CalendarAnimationStyle.COVER_SHRINK]
 * - 扇形样式（CalendarDayCellPie） → [CalendarAnimationStyle.SWEEP]
 *
 * TODO(设置): 后续可在「设置-日历设置」中新增"打卡动画"选项：
 *  1. 在 Config 中持久化用户选择；
 *  2. 在 CalendarView / CalendarDayCell 调用处将 style 传入
 *     [DotsCoverShrinkAnimation] / [PieSweepAnimation]，即可切换或关闭动画。
 */
enum class CalendarAnimationStyle(val displayName: String) {
    /** 圆点样式：今日色块从中心被打卡项目色块覆盖，再收缩成小圆点 */
    COVER_SHRINK("覆盖收缩"),

    /** 扇形样式：打卡项目颜色扫出整圆；当日已有更早打卡时扫出新增圆弧 */
    SWEEP("扇形展开"),

    /** 关闭动画 */
    NONE("无动画")
}

/**
 * 圆点样式打卡动画层：叠加在今日单元格上绘制。
 *
 * 阶段一（0 ~ 0.45）：打卡项目色圆从单元格中心扩大，覆盖整个今日选中色块；
 * 阶段二（0.45 ~ 1）：色圆收缩并汇聚到新圆点位置，与静态圆点无缝衔接。
 *
 * @param trigger 触发器（打卡事件 seq），变化一次播放一次
 * @param dotOffset 新圆点相对单元格中心的偏移（px），由调用方按圆点行布局计算
 * @param dotRadiusPx 最终收缩成的圆点半径（px），需与静态圆点一致
 * @param onFinished 播放完成回调，调用方据此恢复静态圆点渲染
 */
@Composable
fun DotsCoverShrinkAnimation(
    trigger: Long,
    color: Color,
    dotOffset: Offset,
    dotRadiusPx: Float,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    style: CalendarAnimationStyle = CalendarAnimationStyle.COVER_SHRINK,
) {
    if (style == CalendarAnimationStyle.NONE || trigger <= 0L) return

    val phase = remember { Animatable(1f) }

    LaunchedEffect(trigger) {
        phase.snapTo(0f)
        phase.animateTo(1f, animationSpec = tween(durationMillis = 900, easing = LinearEasing))
        onFinished()
    }

    Canvas(modifier) {
        val t = phase.value
        if (t >= 1f) return@Canvas
        val cellRadius = size.minDimension / 2f
        val growEnd = 0.45f

        if (t < growEnd) {
            // 阶段一：从中心扩大，覆盖今日色块
            val eased = FastOutSlowInEasing.transform(t / growEnd)
            val r = cellRadius * eased
            if (r > 0f) drawCircle(color = color, radius = r, center = center)
        } else {
            // 阶段二：收缩并汇聚到新圆点位置
            val eased = FastOutSlowInEasing.transform((t - growEnd) / (1f - growEnd))
            val r = cellRadius + (dotRadiusPx - cellRadius) * eased
            val pos = Offset(
                center.x + dotOffset.x * eased,
                center.y + dotOffset.y * eased
            )
            drawCircle(color = color, radius = r, center = pos)
        }
    }
}

/**
 * 扇形样式打卡动画层：打卡项目颜色从起始角扫出扇形填充。
 * 当日首次打卡扫出整圆（sweepAngle = 360°）；
 * 当日已有更早打卡时，只扫出新增的那一块圆弧扇区。
 *
 * @param startAngle 扇区起始角（-90f 为 12 点方向）
 * @param sweepAngle 目标扫过角度：整圆传 360°，圆弧扇区传 360° / 记录数
 * @param radiusFraction 扇形半径相对单元格的比例（今日为 0.78f，需与静态绘制一致）
 * @param onFinished 播放完成回调，调用方据此恢复静态扇区渲染
 */
@Composable
fun PieSweepAnimation(
    trigger: Long,
    color: Color,
    startAngle: Float,
    sweepAngle: Float,
    radiusFraction: Float,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    style: CalendarAnimationStyle = CalendarAnimationStyle.SWEEP,
) {
    if (style == CalendarAnimationStyle.NONE || trigger <= 0L) return

    val progress = remember { Animatable(0f) }

    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(
            1f,
            animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing)
        )
        onFinished()
    }

    Canvas(modifier) {
        val t = progress.value
        if (t <= 0f) return@Canvas
        val r = (size.minDimension / 2f) * radiusFraction
        drawArc(
            color = color,
            startAngle = startAngle,
            sweepAngle = sweepAngle * t,
            useCenter = true,
            topLeft = Offset(center.x - r, center.y - r),
            size = Size(r * 2f, r * 2f)
        )
    }
}
