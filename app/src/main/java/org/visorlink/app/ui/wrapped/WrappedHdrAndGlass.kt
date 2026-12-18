package org.visorlink.app.ui.wrapped

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.os.Build
import android.view.Window
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import org.visorlink.app.ui.components.liquidJelly
import org.visorlink.app.ui.components.rememberLiquidJellyState
import org.visorlink.app.ui.theme.VlTheme

/**
 * Состояние аппаратного HDR и широкого цветового охвата окна Wrapped.
 */
@Immutable
data class WrappedHdrState(
    val isHdrActive: Boolean = false,
    val isWideGamut: Boolean = false,
    val headroom: Float = 1f,
)

/**
 * Усиливает яркость цвета в пространстве Extended-sRGB (> 1.0 SDR) на HDR-дисплеях.
 * На обычных SDR-экранах возвращает исходный цвет без искажений.
 */
fun Color.hdrBoost(hdr: WrappedHdrState, boost: Float = 1.45f): Color {
    if (!hdr.isHdrActive || boost <= 1f) return this
    val eff = boost.coerceIn(1f, hdr.headroom.coerceAtLeast(1.1f))
    val ext = convert(ColorSpaces.ExtendedSrgb)
    return Color(
        red = (ext.red * eff).coerceIn(0f, 2.3f),
        green = (ext.green * eff).coerceIn(0f, 2.3f),
        blue = (ext.blue * eff).coerceIn(0f, 2.3f),
        alpha = ext.alpha,
        colorSpace = ColorSpaces.ExtendedSrgb,
    )
}

/**
 * Приводит все цвета градиента к одному цветовому пространству.
 * Android `GradientShader.detectColorSpace(long[])` бросает `IllegalArgumentException`,
 * если в одном градиенте смешаны `EXTENDED_SRGB` (после `hdrBoost`) и `SRGB` (например `Color.Transparent`).
 */
fun unifyGradientColors(colors: List<Color>): List<Color> {
    if (colors.none { it.colorSpace != ColorSpaces.Srgb }) return colors
    return colors.map { if (it.colorSpace == ColorSpaces.ExtendedSrgb) it else it.convert(ColorSpaces.ExtendedSrgb) }
}

private fun unifyGradientStops(stops: Array<out Pair<Float, Color>>): Array<Pair<Float, Color>> {
    if (stops.none { it.second.colorSpace != ColorSpaces.Srgb }) {
        return Array(stops.size) { stops[it] }
    }
    return Array(stops.size) { i ->
        val (f, c) = stops[i]
        f to if (c.colorSpace == ColorSpaces.ExtendedSrgb) c else c.convert(ColorSpaces.ExtendedSrgb)
    }
}

fun wrappedLinearGradient(
    colors: List<Color>,
    start: Offset = Offset.Zero,
    end: Offset = Offset.Infinite,
): Brush = Brush.linearGradient(colors = unifyGradientColors(colors), start = start, end = end)

fun wrappedHorizontalGradient(colors: List<Color>): Brush =
    Brush.horizontalGradient(colors = unifyGradientColors(colors))

fun wrappedVerticalGradient(colors: List<Color>): Brush =
    Brush.verticalGradient(colors = unifyGradientColors(colors))

fun wrappedVerticalGradient(vararg colorStops: Pair<Float, Color>): Brush =
    Brush.verticalGradient(colorStops = unifyGradientStops(colorStops))

fun wrappedRadialGradient(
    colors: List<Color>,
    center: Offset = Offset.Unspecified,
    radius: Float = Float.POSITIVE_INFINITY,
): Brush = Brush.radialGradient(colors = unifyGradientColors(colors), center = center, radius = radius)

fun wrappedSweepGradient(
    colors: List<Color>,
    center: Offset = Offset.Unspecified,
): Brush = Brush.sweepGradient(colors = unifyGradientColors(colors), center = center)

/**
 * Настраивает edge-to-edge прозрачные системные панели для окна Dialog и активирует
 * аппаратный режим HDR (COLOR_MODE_HDR + desiredHdrHeadroom на API 34+) либо Wide Color Gamut,
 * аккуратно восстанавливая исходные параметры при закрытии презентации.
 */
@Composable
fun rememberWrappedHdrState(): WrappedHdrState {
    val view = LocalView.current
    val context = LocalContext.current
    var hdrState by remember { mutableStateOf(WrappedHdrState()) }

    DisposableEffect(view, context) {
        val dialogWindow = (view.parent as? DialogWindowProvider)?.window
        val activityWindow = context.findActivity()?.window
        val targetWindow = dialogWindow ?: activityWindow

        // Прозрачный edge-to-edge для окна диалога, чтобы systemBarsPadding работал идеально
        if (dialogWindow != null) {
            try {
                WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
                setTransparentSystemBars(dialogWindow)
                WindowInsetsControllerCompat(dialogWindow, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            } catch (_: Throwable) {
            }
        }

        val display = runCatching { view.display }.getOrNull()
        val supportsHdr = runCatching {
            val baseHdr = display?.isHdr == true
            val ratioHdr = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                display?.isHdrSdrRatioAvailable == true
            baseHdr || ratioHdr
        }.getOrDefault(false)
        val supportsWide = runCatching { display?.isWideColorGamut == true }.getOrDefault(false)

        val savedMode = targetWindow?.let { w -> runCatching { w.colorMode }.getOrDefault(ActivityInfo.COLOR_MODE_DEFAULT) }
        val savedHeadroom = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            targetWindow?.let { w -> runCatching { w.desiredHdrHeadroom }.getOrDefault(0f) }
        } else {
            null
        }

        var activatedHdr = false
        if (targetWindow != null) {
            try {
                when {
                    supportsHdr -> {
                        targetWindow.colorMode = ActivityInfo.COLOR_MODE_HDR
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            targetWindow.desiredHdrHeadroom = 2.0f
                        }
                        activatedHdr = true
                    }
                    supportsWide -> {
                        targetWindow.colorMode = ActivityInfo.COLOR_MODE_WIDE_COLOR_GAMUT
                    }
                }
            } catch (_: Throwable) {
            }
        }

        hdrState = WrappedHdrState(
            isHdrActive = activatedHdr,
            isWideGamut = supportsWide || activatedHdr,
            headroom = if (activatedHdr) 1.85f else 1f,
        )

        onDispose {
            if (targetWindow != null) {
                try {
                    savedMode?.let { targetWindow.colorMode = it }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        savedHeadroom?.let { targetWindow.desiredHdrHeadroom = it }
                    }
                } catch (_: Throwable) {
                }
            }
        }
    }

    return hdrState
}

@Suppress("DEPRECATION")
private fun setTransparentSystemBars(window: Window) {
    if (Build.VERSION.SDK_INT < 35) {
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Прогрев Haze RenderEffect со второго кадра, чтобы первый кадр презентации не дёргался.
 */
@Composable
fun rememberWrappedBlurReady(): Boolean {
    val reduceMotion = VlTheme.tokens.reduceMotion
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            ready = false
        } else {
            withFrameNanos { }
            ready = true
        }
    }
    return ready
}

/**
 * Модификатор матового стекла Wrapped на базе Haze с защитой от лага первого кадра.
 */
fun Modifier.wrappedFrostedSurface(
    hazeState: HazeState,
    blurReady: Boolean,
    shape: Shape,
    hdr: WrappedHdrState,
    accent: Color = Color(0xFF7DD3FC),
    blurRadius: Dp = 20.dp,
    tintColor: Color = Color(0x5E090F1E),
    borderAlpha: Float = 0.22f,
): Modifier {
    val blurred = if (blurReady) {
        this
            .clip(shape)
            .hazeBlur(
                input = HazeInput.Sources(hazeState),
                performanceMode = HazePerformanceMode.Balanced,
                style = HazeBlurStyle {
                    blurEnabled(true)
                    blurRadius(blurRadius)
                    noiseFactor(0f)
                    backgroundColor(Color(0xFF060A15))
                },
            )
    } else {
        this.clip(shape)
    }

    val topSpecular = Color.White.hdrBoost(hdr, 1.18f).copy(alpha = borderAlpha)
    val midSpecular = accent.copy(alpha = borderAlpha * 0.35f)
    val botShadow = Color.White.copy(alpha = 0.04f)

    return blurred
        .background(
            wrappedLinearGradient(
                listOf(
                    accent.copy(alpha = 0.06f),
                    tintColor,
                    Color(0x70060B17),
                )
            )
        )
        .border(
            width = 0.8.dp,
            brush = wrappedLinearGradient(listOf(topSpecular, midSpecular, botShadow)),
            shape = shape,
        )
}

/**
 * Матовая стеклянная карточка VisorLink Wrapped (Haze backdrop blur + спекулярная HDR-кромка).
 */
@Composable
fun WrappedGlassCard(
    hazeState: HazeState,
    blurReady: Boolean,
    hdr: WrappedHdrState,
    modifier: Modifier = Modifier,
    accent: Color = Color(0xFF7DD3FC),
    cornerRadius: Dp = 22.dp,
    blurRadius: Dp = 22.dp,
    tintColor: Color = Color(0x6E0A1122),
    contentPadding: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val jelly = rememberLiquidJellyState(softness = 0.12f)
    val clickMod = if (onClick != null) {
        Modifier
            .liquidJelly(jelly)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    jelly.pulse()
                    onClick()
                },
            )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(clickMod)
            .wrappedFrostedSurface(
                hazeState = hazeState,
                blurReady = blurReady,
                shape = shape,
                hdr = hdr,
                accent = accent,
                blurRadius = blurRadius,
                tintColor = tintColor,
            )
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Круглая матовая кнопка управления строго 36×36 dp без Material3 IconButton (48dp),
 * чтобы кнопки в шапке никогда не налезали друг на друга и на заголовок.
 */
@Composable
fun WrappedCircleControl(
    icon: ImageVector,
    contentDescription: String?,
    hazeState: HazeState,
    blurReady: Boolean,
    hdr: WrappedHdrState,
    accent: Color = Color.White,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val jelly = rememberLiquidJellyState(softness = 0.18f)
    Box(
        modifier = modifier
            .size(36.dp)
            .liquidJelly(jelly)
            .wrappedFrostedSurface(
                hazeState = hazeState,
                blurReady = blurReady,
                shape = CircleShape,
                hdr = hdr,
                accent = accent,
                blurRadius = 16.dp,
                tintColor = Color(0x78091020),
                borderAlpha = 0.34f,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    jelly.pulse()
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * Кастомная тактильная кнопка действия Wrapped (48 dp) с желейной пружиной и HDR-подсветкой.
 * Не использует stock Material 3 Button — гарантированно предсказуемые габариты и отступы.
 */
@Composable
fun WrappedActionButton(
    hazeState: HazeState,
    blurReady: Boolean,
    hdr: WrappedHdrState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = true,
    accent: Color = Color(0xFF7DD3FC),
    gradient: List<Color>? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    val jelly = rememberLiquidJellyState(softness = 0.14f)
    val bgMod = when {
        gradient != null -> Modifier
            .clip(shape)
            .background(wrappedHorizontalGradient(gradient))
            .border(
                1.2.dp,
                wrappedLinearGradient(
                    listOf(
                        Color.White.hdrBoost(hdr, 1.45f).copy(alpha = 0.72f),
                        accent.hdrBoost(hdr, 1.35f).copy(alpha = 0.36f),
                    )
                ),
                shape,
            )
        primary -> Modifier
            .clip(shape)
            .background(Color.White.hdrBoost(hdr, 1.18f))
            .border(1.dp, Color.White.copy(alpha = 0.85f), shape)
        else -> Modifier.wrappedFrostedSurface(
            hazeState = hazeState,
            blurReady = blurReady,
            shape = shape,
            hdr = hdr,
            accent = accent,
            blurRadius = 18.dp,
            tintColor = Color(0x880B162C),
            borderAlpha = 0.52f,
        )
    }

    Row(
        modifier = modifier
            .height(48.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .liquidJelly(jelly)
            .then(bgMod)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    jelly.pulse()
                    onClick()
                },
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        content = content,
    )
}

/**
 * Кинематографичный «наезд фокуса» камеры (API 31+ RenderEffect blur 16dp -> 0dp + масштаб).
 */
fun Modifier.cinematicFocusPull(
    progress: Float,
    reduceMotion: Boolean = false,
): Modifier {
    val p = progress.coerceIn(0f, 1f)
    val radiusDp = (1f - p) * 14f
    val blurMod = if (!reduceMotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radiusDp >= 0.5f) {
        Modifier.blur(radiusDp.dp)
    } else {
        Modifier
    }
    return this
        .then(blurMod)
        .graphicsLayer {
            alpha = p
            val sc = 0.91f + 0.09f * p
            scaleX = sc
            scaleY = sc
        }
}
