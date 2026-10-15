package kai.dreamct.habitcalendar.ui.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import java.time.LocalDateTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 打卡进度动画效果（预留设置接口）。
 *
 * TODO(设置): 后续开发中可在「设置-打卡管理」下新增"打卡动画效果"选项：
 *  1. 在 Config 中仿照 KEY_APP_THEME 增加持久化字段（如 KEY_PROGRESS_ANIMATION）；
 *  2. 在 HomeScreen 等调用处读取用户选择，作为 style 参数传入
 *     [animateCheckInProgress] / [DropletSplashEffect]；
 *  3. 新增动画效果时在此枚举中扩展即可。
 */
enum class ProgressAnimationStyle(val displayName: String) {
    /** 平滑过渡 + 水滴溅射粒子 */
    SPLASH("水滴溅射"),

    /** 仅平滑过渡，无粒子效果 */
    SMOOTH("仅平滑"),

    /** 无动画，进度瞬间变化 */
    NONE("无动画")
}

/** 一次打卡事件，用于触发主界面各处的打卡反馈动画（进度溅射、日历单元格动画等） */
data class CheckInEvent(
    val habitId: String,
    val dateTime: LocalDateTime,
    /** 事件序号：保证同一事件只触发一次动画 */
    val seq: Long
)

/**
 * 平滑动画进度值：目标进度变化时缓慢过渡（低刚度弹簧，完成时带轻微回弹）。
 *
 * @param targetProgress 目标进度（0f..1f）
 * @param style 动画效果，预留设置项接口，见 [ProgressAnimationStyle]
 */
@Composable
fun animateCheckInProgress(
    targetProgress: Float,
    style: ProgressAnimationStyle = ProgressAnimationStyle.SPLASH,
): Float {
    if (style == ProgressAnimationStyle.NONE) return targetProgress
    val value by animateFloatAsState(
        targetValue = targetProgress.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "CheckInProgress"
    )
    return value
}

/**
 * 水滴溅射粒子效果：trigger 变化一次，就从 origin（相对父容器的比例位置）向四周
 * 溅射一圈水滴——粒子飞散、受重力下坠、缩小并淡出，中心伴随一圈冲击波。
 *
 * TODO(设置): 粒子数量 / 飞散半径 / 时长可后续做成设置项。
 *
 * @param trigger 触发器，变化一次播放一次（通常传打卡事件 seq，0 表示不播放）
 * @param color 水滴颜色（一般传打卡项目的颜色）
 * @param originFraction 溅射原点相对父容器的比例位置（0..1）
 * @param spreadFraction 飞散距离，相对父容器较小边
 */
@Composable
fun DropletSplashEffect(
    trigger: Long,
    color: Color,
    modifier: Modifier = Modifier,
    style: ProgressAnimationStyle = ProgressAnimationStyle.SPLASH,
    particleCount: Int = 12,
    originFraction: Offset = Offset(0.5f, 0.5f),
    spreadFraction: Float = 0.55f,
    durationMillis: Int = 650,
) {
    if (style == ProgressAnimationStyle.NONE || trigger <= 0L) return

    val burst = remember { Animatable(1f) }
    var seed by remember { mutableIntStateOf(0) }

    LaunchedEffect(trigger) {
        seed = trigger.toInt()
        burst.snapTo(0f)
        burst.animateTo(1f, animationSpec = tween(durationMillis, easing = FastOutSlowInEasing))
    }

    Canvas(modifier) {
        val p = burst.value
        if (p >= 1f) return@Canvas
        drawSplash(p, seed, color, particleCount, originFraction, spreadFraction)
    }
}

/**
 * 绘制一帧溅射粒子。Random 以 seed 固定，保证每一帧粒子轨迹稳定不抖动。
 */
private fun DrawScope.drawSplash(
    p: Float,
    seed: Int,
    color: Color,
    particleCount: Int,
    originFraction: Offset,
    spreadFraction: Float,
) {
    val origin = Offset(size.width * originFraction.x, size.height * originFraction.y)
    val maxDist = size.minDimension * spreadFraction
    val random = Random(seed)

    // 中心冲击波：快速扩大并淡出
    drawCircle(
        color = color.copy(alpha = (1f - p) * 0.30f),
        radius = size.minDimension * 0.10f * (0.4f + p),
        center = origin
    )

    // 水滴粒子：向外飞散 + 重力下坠 + 缩小淡出
    repeat(particleCount) { i ->
        val angle = (2.0 * PI * i / particleCount).toFloat() +
                (random.nextFloat() - 0.5f) * 0.7f
        val speed = 0.6f + random.nextFloat() * 0.4f
        val dist = maxDist * speed * p
        val gravity = size.minDimension * 0.06f * p * p
        val pos = Offset(
            origin.x + cos(angle) * dist,
            origin.y + sin(angle) * dist + gravity
        )
        val radius = size.minDimension *
                (0.020f + random.nextFloat() * 0.018f) * (1f - p)
        drawCircle(
            color = color.copy(alpha = 1f - p),
            radius = radius.coerceAtLeast(0.5f),
            center = pos
        )
    }
}
