package org.visorlink.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import org.visorlink.app.ui.theme.VlTheme
import kotlin.math.roundToInt

/**
 * Фоновое цветное свечение.
 *
 * Строго монохромное: используется исключительно текущий акцентный цвет пользователя
 * (overrideAccent или cs.primary), без посторонних цветов (secondary/tertiary),
 * чтобы исключить грязную смесь оттенков на фоне.
 */
@Composable
fun VlAmbientGlow(
    modifier: Modifier = Modifier,
    overrideAccent: Color? = null,
    simplifiedGraphics: Boolean = false
) {
    if (simplifiedGraphics) return

    val tokens = VlTheme.tokens
    // В экспериментальных режимах отключаем постоянную 60fps-анимацию фоновых пятен,
    // чтобы они не дергали Haze-блюр на статичных экранах
    if (tokens.reduceMotion || tokens.isForge || org.visorlink.app.ui.theme.LocalUiExperiment2612.current) return

    val cs = MaterialTheme.colorScheme
    val isDark = cs.surface.luminance() < 0.5f

    // Текущий акцентный цвет пользователя
    val accent = overrideAccent ?: cs.primary

    // Мягкие, чистые полупрозрачности только из акцентного цвета
    val alpha1 = if (tokens.isBiolume) {
        if (isDark) 0.04f else 0.035f
    } else {
        if (isDark) 0.08f else 0.045f
    }
    val alpha2 = if (tokens.isBiolume) {
        if (isDark) 0.03f else 0.025f
    } else {
        if (isDark) 0.06f else 0.035f
    }
    val alpha3 = if (tokens.isBiolume) {
        if (isDark) 0.025f else 0.02f
    } else {
        if (isDark) 0.04f else 0.025f
    }

    val c1 = remember(accent, alpha1) { accent.copy(alpha = alpha1) }
    val c2 = remember(accent, alpha2) { accent.copy(alpha = alpha2) }
    val c3 = remember(accent, alpha3) { accent.copy(alpha = alpha3) }

    val brush1 = remember(c1) { Brush.radialGradient(listOf(c1, Color.Transparent)) }
    val brush2 = remember(c2) { Brush.radialGradient(listOf(c2, Color.Transparent)) }
    val brush3 = remember(c3) { Brush.radialGradient(listOf(c3, Color.Transparent)) }

    val infiniteTransition = rememberInfiniteTransition(label = "glow_mesh")

    // Плавные случайные орбиты для каждой цветовой сферы
    val o1x by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 80f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Reverse),
        label = "o1x"
    )
    val o1y by infiniteTransition.animateFloat(
        initialValue = -50f, targetValue = 30f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Reverse),
        label = "o1y"
    )

    val o2x by infiniteTransition.animateFloat(
        initialValue = -40f, targetValue = 40f,
        animationSpec = infiniteRepeatable(tween(6500, easing = LinearEasing), RepeatMode.Reverse),
        label = "o2x"
    )
    val o2y by infiniteTransition.animateFloat(
        initialValue = 60f, targetValue = -20f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
        label = "o2y"
    )

    val o3x by infiniteTransition.animateFloat(
        initialValue = -30f, targetValue = 60f,
        animationSpec = infiniteRepeatable(tween(7500, easing = LinearEasing), RepeatMode.Reverse),
        label = "o3x"
    )
    val o3y by infiniteTransition.animateFloat(
        initialValue = -30f, targetValue = 50f,
        animationSpec = infiniteRepeatable(tween(8500, easing = LinearEasing), RepeatMode.Reverse),
        label = "o3y"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                // Аппаратная изоляция слоя для исключения рекомпозиции родительских контейнеров
                clip = false
            }
    ) {
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .size(350.dp)
                .graphicsLayer {
                    translationX = o1x.dp.toPx()
                    translationY = o1y.dp.toPx()
                }
                .background(brush1, VlTheme.tokens.shapes.adapt(CircleShape))
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .size(400.dp)
                .graphicsLayer {
                    translationX = o2x.dp.toPx()
                    translationY = o2y.dp.toPx()
                }
                .background(brush2, VlTheme.tokens.shapes.adapt(CircleShape))
        )
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .size(300.dp)
                .graphicsLayer {
                    translationX = o3x.dp.toPx()
                    translationY = o3y.dp.toPx()
                }
                .background(brush3, VlTheme.tokens.shapes.adapt(CircleShape))
        )
    }
}
