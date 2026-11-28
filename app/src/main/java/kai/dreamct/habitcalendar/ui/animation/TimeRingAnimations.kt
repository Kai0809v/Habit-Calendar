package kai.dreamct.habitcalendar.ui.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime

private const val SECONDS_PER_DAY = 24f * 60f * 60f

/** 当前时刻的今日剩余时间比例：1f（00:00）→ 0f（24:00） */
fun remainingDayFraction(): Float =
    (1f - LocalTime.now().toSecondOfDay() / SECONDS_PER_DAY).coerceIn(0f, 1f)

/**
 * 今日剩余时间比例，每秒刷新一次，驱动「今日时间环」的进度弧。
 *
 * @param enabled 关闭时停止刷新，避免无意义的定时任务
 */
@Composable
fun rememberRemainingDayProgress(enabled: Boolean = true): Float {
    var remaining by remember { mutableStateOf(remainingDayFraction()) }
    LaunchedEffect(enabled) {
        if (!enabled) return@LaunchedEffect
        while (true) {
            remaining = remainingDayFraction()
            delay(1_000L)
        }
    }
    return remaining
}

/**
 * 时间环尾部的流动脉冲值（0f..1f 循环），体现在流逝的"此刻"。
 *
 * @param periodMillis 一次脉冲的周期，由设置中的动画速度决定
 */
@Composable
fun rememberTimeRingTailPulse(periodMillis: Int): Float {
    val transition = rememberInfiniteTransition(label = "TimeRing")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(periodMillis.coerceAtLeast(200), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "TimeRingTailPulse"
    )
    return pulse
}

/**
 * 跨天反馈：日期变为新的一天时，返回一个收缩后回弹的缩放值，
 * 让「今日追踪」卡片以一次轻微的"刷新"动画进入新的一天。
 * 首次组合不播放动画。
 */
@Composable
fun rememberDayChangeScale(today: LocalDate): Float {
    val scale = remember { Animatable(1f) }
    var lastDay by remember { mutableStateOf(today) }
    LaunchedEffect(today) {
        if (lastDay != today) {
            lastDay = today
            scale.snapTo(0.97f)
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
    }
    return scale.value
}
