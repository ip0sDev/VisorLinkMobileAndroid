package org.visorlink.app.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.visorlink.app.ui.theme.VlDepth
import org.visorlink.app.ui.theme.VlPressStyle
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.ui.theme.motionSpec
import org.visorlink.app.ui.theme.vlHairline
import org.visorlink.app.ui.theme.vlKeycapBackground
import org.visorlink.app.ui.theme.vlStructure

/**
 * Базовый контейнер приложения.
 *
 * Компонент объявляет **роль** поверхности (кликабельная / принимающая ввод /
 * элемент группы), а как эту роль отрисовать — решает тема через
 * `VlTheme.tokens`:
 *  - MATERIAL3 — плоская заливка + лёгкий scale при нажатии (как было);
 *  - BIOLUME — неоморфный рельеф: raised в покое, inset при нажатии и у полей
 *    ввода (§4.1), плюс нейтральная грань `outlineVariant` у карточек (§7).
 *
 * Подпись сознательно не меняется: экраны вызывают `VlSurface` одинаково для
 * любой темы и ничего про тему не знают.
 */
@Composable
fun VlSurface(
    modifier: Modifier = Modifier,
    isButton: Boolean = false,
    isInput: Boolean = false,
    customRadius: Dp? = null,
    overrideColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    index: Int = 0,
    total: Int = 1,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val tokens = VlTheme.tokens
    val isM3EExp = org.visorlink.app.ui.theme.LocalUiExperiment2613.current

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // M3E × VisorLink (2613): выразительные тональные карточки с shape-morph, мягким бликом и тонким контуром
    if (isM3EExp) {
        val isDark = cs.surface.luminance() < 0.5f
        val targetRadius = customRadius ?: if (isButton) 22.dp else 24.dp
        val morphedRadius by animateDpAsState(
            targetValue = if (isPressed && onClick != null && !isInput) (targetRadius - 8.dp).coerceAtLeast(10.dp) else targetRadius,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
            label = "vlsurface_m3e_radius",
        )
        val m3eShape: Shape = if (total <= 1) {
            RoundedCornerShape(morphedRadius)
        } else {
            val smallR = 6.dp
            when (index) {
                0 -> RoundedCornerShape(topStart = morphedRadius, topEnd = morphedRadius, bottomStart = smallR, bottomEnd = smallR)
                total - 1 -> RoundedCornerShape(topStart = smallR, topEnd = smallR, bottomStart = morphedRadius, bottomEnd = morphedRadius)
                else -> RoundedCornerShape(smallR)
            }
        }
        val m3eScale by animateFloatAsState(
            targetValue = if (isPressed && onClick != null && !isInput) 0.975f else 1f,
            animationSpec = spring(dampingRatio = 0.74f, stiffness = 500f),
            label = "vlsurface_m3e_scale",
        )
        val m3eBg = overrideColor ?: when {
            isInput -> cs.surfaceContainerHighest
            isButton -> cs.secondaryContainer
            else -> cs.surfaceContainerLow
        }
        val clickMod = if (onClick != null) {
            Modifier.clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
        } else Modifier

        Box(
            modifier = modifier
                .scale(m3eScale)
                .clip(m3eShape)
                .background(m3eBg, m3eShape)
                .then(
                    if (overrideColor == null && !isInput) {
                        Modifier
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = if (isDark) 0.04f else 0.24f),
                                        Color.Transparent
                                    )
                                ),
                                m3eShape
                            )
                            .border(
                                0.75.dp,
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = if (isDark) 0.11f else 0.65f),
                                        cs.outlineVariant.copy(alpha = 0.14f)
                                    )
                                ),
                                m3eShape
                            )
                    } else Modifier
                )
                .then(clickMod)
                .padding(contentPadding),
            contentAlignment = Alignment.Center,
        ) { content() }
        return
    }

    // Радиусы всегда из токенов: ограничение темы (у Forge v2 — maxRadius) должно
    // распространяться в том числе на скругления элементов группы.
    val baseRadius = customRadius ?: if (isButton) {
        tokens.shapes.buttonRadius
    } else {
        tokens.shapes.cardRadius
    }

    // Скругления элемента группы: у крайних — большой радиус снаружи, внутренние
    // углы схлопываются до 4dp. Работает одинаково в обеих темах.
    val shape: Shape = if (total <= 1) {
        VlTheme.tokens.shapes.adapt(RoundedCornerShape(baseRadius))
    } else {
        val smallR = 4.dp
        when (index) {
            0 -> VlTheme.tokens.shapes.adapt(RoundedCornerShape(topStart = baseRadius, topEnd = baseRadius, bottomStart = smallR, bottomEnd = smallR))
            total - 1 -> VlTheme.tokens.shapes.adapt(RoundedCornerShape(topStart = smallR, topEnd = smallR, bottomStart = baseRadius, bottomEnd = baseRadius))
            else -> VlTheme.tokens.shapes.adapt(RoundedCornerShape(smallR))
        }
    }

    // §4.1: то, что «принимает» (поле ввода) или уже нажато — врезано;
    // остальное — приподнято. В M3 оба варианта дают no-op.
    val depth = when {
        !tokens.structure.enabled -> VlDepth.Flat
        isInput -> VlDepth.Inset
        isPressed -> VlDepth.Inset
        else -> VlDepth.Raised
    }

    // Каждая тема нажимается по-своему: M3E сжимается, Biolume меняет рельеф.
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !isInput && tokens.motion.pressStyle == VlPressStyle.SCALE) {
            tokens.motion.pressScale
        } else {
            1f
        },
        animationSpec = tokens.motion.motionSpec(),
        label = "vlsurface_scale",
    )

    val clickModifier = if (onClick != null) {
        Modifier.clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    } else {
        Modifier
    }

    val bg = overrideColor ?: when {
        // §3.1: и карточки, и поля в покое сидят на surfaceContainer — рельеф
        // различает их роли, а не заливка.
        tokens.structure.enabled -> cs.surfaceContainer
        isInput -> cs.surfaceContainerHighest
        else -> cs.surfaceContainerLow
    }

    // Грань нужна там, где рельеф может не прочитаться (§3.1). На цветной заливке
    // (overrideColor) не рисуем: там уже есть свой контур.
    val hairlineModifier = if (tokens.structure.enabled && !isInput && overrideColor == null) {
        Modifier.vlHairline(cs.outlineVariant, shape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .scale(scale)
            .vlStructure(tokens.structure, depth, shape)
            .clip(shape)
            .vlKeycapBackground(tokens.structure, bg, shape, depth)
            .then(hairlineModifier)
            .then(clickModifier)
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) { content() }
}
