package org.visorlink.app.ui.components

import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.blur.BlurStop
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Прогрессивный блюр на верхнем и нижнем краях контента через нативный Compose 1.13 API
 * (`Modifier.blur` + `BlurRadiusSpec.verticalGradient`).
 *
 * На Android < 13 (API 33) плавный градиентный блюр не поддерживается платформой — возвращается без эффекта.
 */
fun Modifier.progressiveEdgeBlur(
    topBlur: Dp = 10.dp,
    bottomBlur: Dp = 10.dp,
    topThreshold: Float = 0.05f,
    bottomThreshold: Float = 0.05f,
    enabled: Boolean = true
): Modifier {
    if (!enabled) return this
    if (topBlur <= 0.dp && bottomBlur <= 0.dp) return this
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return this

    val topEnd = topThreshold.coerceIn(0.01f, 0.45f)
    val bottomStart = (1f - bottomThreshold.coerceIn(0.01f, 0.45f)).coerceAtLeast(topEnd + 0.01f)

    return this.blur {
        blurRadiusSpec = BlurRadiusSpec.verticalGradient(
            listOf(
                BlurStop(fraction = 0f, radius = topBlur.coerceAtLeast(0.dp)),
                BlurStop(fraction = topEnd, radius = 0.dp),
                BlurStop(fraction = bottomStart, radius = 0.dp),
                BlurStop(fraction = 1f, radius = bottomBlur.coerceAtLeast(0.dp)),
            )
        )
        edgeTreatment = BlurredEdgeTreatment.Rectangle
    }
}
