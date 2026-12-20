package org.visorlink.app.ui.components

import android.graphics.BlurMaskFilter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.visorlink.app.ui.theme.VlDepth
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.ui.theme.vlKeycapBackground
import org.visorlink.app.ui.theme.vlStructure

/**
 * Кнопка верхней панели (Flutter `wrapButton` в `VlTopAppBar`):
 * приподнятая плитка 12dp со скруглением, световым градиентом клавиши, гранью outlineVariant и отступом 8dp.
 */
@Composable
fun VlTopAppBarButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(8.dp),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit,
) {
    val tokens = VlTheme.tokens
    val cs = MaterialTheme.colorScheme
    val dark = tokens.isDark
    val isPressed by interactionSource.collectIsPressedAsState()

    // Экспериментальный редизайн: в 2613 — тональная морфящаяся кнопка M3E, в 2612 — чистая плоская
    if (org.visorlink.app.ui.theme.LocalUiExperiment2612.current) {
        val isM3E = org.visorlink.app.ui.theme.LocalUiExperiment2613.current
        val press by animateFloatAsState(
            targetValue = if (isPressed && enabled) 1f else 0f,
            animationSpec = if (isM3E) spring(dampingRatio = 0.72f, stiffness = 480f)
            else androidx.compose.animation.core.tween(durationMillis = 100),
            label = "vltopbarbtn_clean_press",
        )
        val m3eCorner by androidx.compose.animation.core.animateDpAsState(
            targetValue = if (isPressed && enabled) 12.dp else 20.dp,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
            label = "vltopbarbtn_m3e_corner",
        )
        val cleanShape = androidx.compose.foundation.shape.RoundedCornerShape(if (isM3E) m3eCorner else 12.dp)
        val cleanBg = if (isM3E) {
            cs.surfaceContainerHigh.copy(alpha = if (isPressed && enabled) 0.96f else 0.74f)
        } else {
            cs.onSurface.copy(alpha = if (isPressed && enabled) 0.08f else 0f)
        }
        Box(
            modifier = modifier
                .defaultMinSize(minWidth = if (isM3E) 40.dp else 38.dp, minHeight = if (isM3E) 40.dp else 38.dp)
                .graphicsLayer {
                    val s = 1f - 0.05f * press
                    scaleX = s; scaleY = s
                }
                .clip(cleanShape)
                .background(cleanBg, cleanShape)
                .then(
                    if (isM3E) {
                        Modifier.border(
                            0.75.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (dark) 0.14f else 0.72f),
                                    cs.outlineVariant.copy(alpha = 0.18f)
                                )
                            ),
                            cleanShape
                        )
                    } else Modifier
                )
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                )
                .padding(contentPadding),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides if (enabled) cs.onSurface else cs.onSurface.copy(alpha = 0.38f),
            ) {
                content()
            }
        }
        return
    }
    val shape = tokens.shapes.rounded(12.dp)
    val depth = if (tokens.structure.enabled) {
        if (isPressed && enabled) VlDepth.Inset else VlDepth.Raised
    } else VlDepth.Flat
    // Плавное сжатие при нажатии
    val press by animateFloatAsState(
        targetValue = if (isPressed && enabled) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 480f),
        label = "vltopbarbtn_press",
    )
    // Кнопки полупрозрачные: сквозь них читается матовый бар (F vl_chrome.dart:146-148)
    val color = if (tokens.structure.enabled) {
        if (dark) cs.surfaceContainer.copy(alpha = 0.8f) else cs.surfaceContainerLow.copy(alpha = 0.9f)
    } else cs.surfaceContainerHighest.copy(alpha = 0.50f)
    val borderColor = cs.outlineVariant.copy(alpha = if (dark) 0.15f else 0.30f)

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 36.dp, minHeight = 36.dp)
            .graphicsLayer {
                val s = 1f - 0.05f * press
                scaleX = s; scaleY = s
            }
            .then(
                if (tokens.structure.enabled) Modifier.vlStructure(tokens.structure, depth, shape)
                else Modifier
            )
            .clip(shape)
            .vlKeycapBackground(tokens.structure, color, shape, depth)
            .border(1.dp, borderColor, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (enabled) cs.onSurface else cs.onSurface.copy(alpha = 0.38f),
        ) {
            content()
        }
    }
}

/**
 * Верхняя панель (порт Flutter `VlTopAppBar`).
 * Полноширинный бар с высотой 56dp, тонким LED-свечением снизу и единым стилем плиточных кнопок.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VlTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    colors: TopAppBarColors? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    val tokens = VlTheme.tokens
    val cs = MaterialTheme.colorScheme
    val uiExperiment = org.visorlink.app.ui.theme.LocalUiExperiment2612.current
    val isM3E = org.visorlink.app.ui.theme.LocalUiExperiment2613.current
    // Матовый бар (F vl_chrome.dart:197-230): в Biolume/Forge и в 2613 — настоящий backdrop blur
    // поверх него — полупрозрачный tint. При «убрать анимации» — сплошная поверхность.
    val matte = isVlMatte()
    val bgColor = when {
        isM3E -> cs.surface.copy(alpha = if (matte) (if (tokens.isDark) 0.78f else 0.86f) else 0.98f)
        uiExperiment -> cs.surface.copy(alpha = if (matte) 0.90f else 1f)
        matte -> cs.surface.copy(alpha = if (tokens.isDark) 0.70f else 0.85f)
        else -> cs.surface
    }

    val titleStyle = when {
        isM3E -> MaterialTheme.typography.titleLarge.copy(
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = cs.onSurface,
            letterSpacing = (-0.4).sp,
        )
        uiExperiment -> MaterialTheme.typography.titleLarge.copy(
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
            color = cs.onSurface,
            letterSpacing = (-0.1).sp,
        )
        tokens.isForge -> MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Light,
            color = cs.onSurface,
            letterSpacing = 0.sp,
        )
        else -> MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.ExtraBold,
            color = cs.onSurface,
            letterSpacing = (-0.2).sp,
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .vlBackdropBlur()
            .background(bgColor)
    ) {
        Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isM3E) 62.dp else 56.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (navigationIcon != null) {
                    Box(
                        modifier = Modifier.padding(start = 12.dp, end = if (isM3E) 8.dp else 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        navigationIcon()
                    }
                } else {
                    Spacer(Modifier.width(if (isM3E) 18.dp else 16.dp))
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (isM3E) {
                        // Переопределяем titleLarge локально, чтобы вложенные экраны,
                        // явно задающие style = MaterialTheme.typography.titleLarge, получили M3E-заголовок
                        MaterialTheme(
                            typography = MaterialTheme.typography.copy(titleLarge = titleStyle)
                        ) {
                            CompositionLocalProvider(
                                LocalTextStyle provides titleStyle,
                                LocalContentColor provides cs.onSurface,
                            ) {
                                title()
                            }
                        }
                    } else {
                        CompositionLocalProvider(
                            LocalTextStyle provides titleStyle,
                            LocalContentColor provides cs.onSurface,
                        ) {
                            title()
                        }
                    }
                }

                Row(
                    modifier = Modifier.padding(end = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
        }
        VlBottomLedHairline(modifier = Modifier.align(Alignment.BottomCenter))
    }
}

/**
 * Тонкая нижняя LED-линия со свечением для шапок и панелей (Forge / Biolume с LED).
 */
@Composable
fun VlBottomLedHairline(modifier: Modifier = Modifier) {
    val tokens = VlTheme.tokens
    val cs = MaterialTheme.colorScheme
    val ledColor = tokens.led?.color ?: cs.primary
    val hasLed = tokens.led != null || tokens.isForge

    // Под флагом редизайна убираем размытое неоновое свечение шапки, оставляя тонкий чёткий разделитель
    if (org.visorlink.app.ui.theme.LocalUiExperiment2612.current) {
        if (tokens.isForge) {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                cs.outlineVariant.copy(alpha = 0.08f),
                                ledColor.copy(alpha = 0.45f),
                                cs.outlineVariant.copy(alpha = 0.08f),
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(cs.outlineVariant.copy(alpha = 0.22f))
            )
        }
        return
    }

    if (hasLed && !tokens.reduceMotion) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .drawBehind {
                    val blurPx = 6.dp.toPx()
                    val dy = 1.dp.toPx()
                    drawIntoCanvas { canvas ->
                        val paint = android.graphics.Paint().apply {
                            isAntiAlias = true
                            color = ledColor.copy(alpha = 0.35f).toArgb()
                            maskFilter = BlurMaskFilter(blurPx * 0.57735f + 0.5f, BlurMaskFilter.Blur.NORMAL)
                        }
                        canvas.nativeCanvas.drawRect(0f, dy, size.width, size.height + dy, paint)
                    }
                }
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            cs.outlineVariant.copy(alpha = 0.08f),
                            ledColor.copy(alpha = 0.75f),
                            cs.outlineVariant.copy(alpha = 0.08f),
                        )
                    )
                )
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(cs.outlineVariant.copy(alpha = if (tokens.isDark) 0.20f else 0.35f))
        )
    }
}
