package kai.dreamct.habitcalendar.ui.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import kai.dreamct.habitcalendar.models.ChartDataPoint

/**
 * 图表数值过渡动画
 *
 * 当图表数据变化（切换时间尺度 / 指标 / 打卡更新）时，
 * 柱高与折线点位不再瞬间跳变，而是以弹簧动画平滑过渡到新值，
 * 与主界面打卡动画共享同一套弹簧设计语言。
 *
 * 实现方式：为每个 (数据点, 习惯) 组合维护一个 Animatable，
 * 数据到达时从当前值 animateTo 新目标值。
 */
@Composable
fun animateChartData(data: List<ChartDataPoint>): List<ChartDataPoint> {
    // key -> Animatable 的扁平表，键为 "数据点下标:习惯id"
    val animatables = remember { mutableMapOf<String, Animatable<Float, *>>() }

    data.forEachIndexed { index, point ->
        point.values.forEach { (habitId, target) ->
            val key = "$index:$habitId"
            val animatable = animatables.getOrPut(key) {
                // 首次出现：从目标值开始，避免首帧从 0 弹出
                Animatable(target)
            }
            LaunchedEffect(key, target) {
                animatable.animateTo(
                    target,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    // 每帧读取动画值重组出新数据列表
    return data.mapIndexed { index, point ->
        val animatedValues = point.values.mapValues { (habitId, _) ->
            val animatable = animatables["${index}:${habitId}"]
            animatable?.value ?: point.values[habitId] ?: 0f
        }
        point.copy(values = animatedValues)
    }
}
