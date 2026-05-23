package kai.dreamct.habitcalendar.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 一个更自然的阴影效果，通过调整环境光(Ambient)和点光源(Spot)的颜色来实现
 */
fun Modifier.naturalShadow(
    elevation: Dp = 8.dp,
    shape: Shape,
    alpha: Float = 0.1f
): Modifier = this.shadow(
    elevation = elevation,
    shape = shape,
    ambientColor = Color.Black.copy(alpha = alpha),
    spotColor = Color.Black.copy(alpha = alpha * 2)
)
