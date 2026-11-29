// ui/aegis/AegisBody.kt
package org.visorlink.app.ui.aegis

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import androidx.annotation.DrawableRes
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import org.visorlink.app.R
import org.visorlink.app.data.model.aegis.LinkAction
import org.visorlink.app.data.model.aegis.LinkEmotion
import org.visorlink.app.data.model.aegis.VisorIcon
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Цвет свечения LED-визора и ядер брони в зависимости от эмоции и иконки.
 */
internal fun linkVisorColor(emotion: LinkEmotion, visorIcon: VisorIcon?): Color = when {
    visorIcon == VisorIcon.HEART -> Color(0xFFFF4D8D)
    emotion == LinkEmotion.OFFENDED || visorIcon == VisorIcon.ANGRY -> Color(0xFFFF453A)
    emotion == LinkEmotion.PARTY -> Color(0xFF2EE59D)
    emotion == LinkEmotion.HAPPY -> Color(0xFF35C7E8)
    emotion == LinkEmotion.CURIOUS -> Color(0xFF3DF2FF)
    emotion == LinkEmotion.CONFUSED || visorIcon == VisorIcon.QUESTION -> Color(0xFFFFB340)
    emotion == LinkEmotion.CONCERNED || visorIcon == VisorIcon.CROSS -> Color(0xFFFF6B4A)
    emotion == LinkEmotion.SAD -> Color(0xFF4A90FF)
    emotion == LinkEmotion.SLEEPY || visorIcon == VisorIcon.ZZZ -> Color(0xFFA76BFF)
    else -> Color(0xFF35C7E8)
}

/** Кэш декодированных текстур Линка: декодируются на Dispatchers.IO, без фризов на Main Thread. */
internal object LinkTextureCache {
    private val cache = ConcurrentHashMap<Int, ImageBitmap>()

    @Composable
    fun rememberBitmap(@DrawableRes resId: Int): ImageBitmap? {
        val context = LocalContext.current
        var bitmap by remember(resId) { mutableStateOf(cache[resId]) }
        LaunchedEffect(resId) {
            if (bitmap == null) {
                bitmap = cache[resId] ?: withContext(Dispatchers.IO) {
                    BitmapFactory.decodeResource(context.resources, resId)?.asImageBitmap()?.also {
                        cache[resId] = it
                    }
                }
            }
        }
        return bitmap
    }
}

/**
 * Анимированный маскот-протоген Линк на слоистых текстурах.
 */
@Composable
fun AnimatedProtogen(
    emotion: LinkEmotion,
    visorIcon: VisorIcon?,
    isPressed: Boolean,
    modifier: Modifier = Modifier,
    isPetting: Boolean = false,
    @DrawableRes faceOverrideRes: Int? = null
) {
    val reduceMotion = VlTheme.tokens.reduceMotion
    val targetColor = remember(emotion, visorIcon) { linkVisorColor(emotion, visorIcon) }
    val visorColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(420),
        label = "visor_color"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "protogen_life")
    val breathPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_phase"
    )
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2f).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    var isBlinking by remember { mutableStateOf(false) }
    var earTwitch by remember { mutableFloatStateOf(0f) }
    var frameAlt by remember { mutableStateOf(false) }
    LaunchedEffect(reduceMotion, emotion, isPetting) {
        if (reduceMotion) return@LaunchedEffect
        while (true) {
            delay(650)
            frameAlt = !frameAlt
        }
    }
    LaunchedEffect(reduceMotion, emotion) {
        if (reduceMotion) return@LaunchedEffect
        while (true) {
            delay(Random.nextLong(2400, 5200))
            if (emotion != LinkEmotion.SLEEPY && visorIcon != VisorIcon.ZZZ) {
                isBlinking = true
                delay(120)
                isBlinking = false
                // Иногда двойное моргание или лёгкое подёргивание ухом
                if (Random.nextFloat() < 0.28f) {
                    delay(90)
                    isBlinking = true
                    delay(100)
                    isBlinking = false
                }
            }
            if (Random.nextFloat() < 0.45f) {
                earTwitch = if (Random.nextBoolean()) -6f else 6f
                delay(180)
                earTwitch = 0f
            }
        }
    }

    val targetLeftEar = when (emotion) {
        LinkEmotion.SAD, LinkEmotion.SLEEPY -> 14f
        LinkEmotion.CONCERNED -> 9f
        LinkEmotion.OFFENDED -> 12f
        LinkEmotion.CONFUSED -> -4f
        LinkEmotion.CURIOUS -> -7f
        LinkEmotion.HAPPY, LinkEmotion.PARTY -> -5f
        else -> 2f
    } + earTwitch

    val targetRightEar = when (emotion) {
        LinkEmotion.SAD, LinkEmotion.SLEEPY -> 14f
        LinkEmotion.CONCERNED -> 9f
        LinkEmotion.OFFENDED -> 12f
        LinkEmotion.CONFUSED -> 11f
        LinkEmotion.CURIOUS -> 5f
        LinkEmotion.HAPPY, LinkEmotion.PARTY -> -5f
        else -> 2f
    } - earTwitch * 0.5f

    val leftEarAngle by animateFloatAsState(
        targetValue = if (isPressed || isPetting) -9f else targetLeftEar,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 260f),
        label = "left_ear"
    )
    val rightEarAngle by animateFloatAsState(
        targetValue = if (isPressed || isPetting) -9f else targetRightEar,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 260f),
        label = "right_ear"
    )

    val targetHeadTilt = when {
        isPetting -> 4f
        emotion == LinkEmotion.CONFUSED -> -6f
        emotion == LinkEmotion.CURIOUS -> 4f
        emotion == LinkEmotion.SAD -> -3f
        else -> 0f
    }
    val headTilt by animateFloatAsState(
        targetValue = targetHeadTilt,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 200f),
        label = "head_tilt"
    )

    val squishX by animateFloatAsState(
        targetValue = if (isPressed) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 500f),
        label = "squish_x"
    )
    val squishY by animateFloatAsState(
        targetValue = if (isPressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 500f),
        label = "squish_y"
    )
    val blinkScaleY by animateFloatAsState(
        targetValue = if (isBlinking) 0.08f else 1f,
        animationSpec = tween(durationMillis = 70),
        label = "blink_y"
    )

    val faceRes = remember(emotion, visorIcon, isPressed, isPetting, frameAlt, faceOverrideRes) {
        faceOverrideRes ?: resolveLinkFaceDrawable(emotion, visorIcon, isPressed, isPetting, frameAlt)
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 120.dp, minHeight = 120.dp)
            .aspectRatio(1f, matchHeightConstraintsFirst = true)
            .graphicsLayer {
                val breath = if (reduceMotion) 0.5f else breathPhase
                scaleX = squishX
                scaleY = squishY
                rotationZ = headTilt + (breath - 0.5f) * 1.4f
                translationY = (breath - 0.5f) * 3f
                transformOrigin = TransformOrigin(0.5f, 0.85f)
            },
        contentAlignment = Alignment.Center
    ) {
        // Неоновый ореол за головой под цвет эмоции (перерисовывается только при смене цвета, прозрачность — на GPU)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val breath = if (reduceMotion) 0.5f else breathPhase
                    alpha = 0.78f + breath * 0.22f
                }
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        visorColor.copy(alpha = 0.30f),
                        visorColor.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.48f),
                    radius = size.minDimension * 0.48f
                )
            )
        }

        val earLeftBmp = LinkTextureCache.rememberBitmap(R.drawable.link_ear_left)
        val earRightBmp = LinkTextureCache.rememberBitmap(R.drawable.link_ear_right)
        val bodyBmp = LinkTextureCache.rememberBitmap(R.drawable.link_body)
        val faceBmp = LinkTextureCache.rememberBitmap(faceRes)
        val glareBmp = LinkTextureCache.rememberBitmap(R.drawable.link_visor_glare)

        // Уши под головой (независимое покачивание и прижатие при тапе/глажке)
        if (earLeftBmp != null) {
            Image(
                bitmap = earLeftBmp,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val breath = if (reduceMotion) 0.5f else breathPhase
                        rotationZ = -leftEarAngle + (breath - 0.5f) * 2.2f
                        transformOrigin = TransformOrigin(0.32f, 0.34f)
                    }
            )
        }
        if (earRightBmp != null) {
            Image(
                bitmap = earRightBmp,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val breath = if (reduceMotion) 0.5f else breathPhase
                        rotationZ = rightEarAngle - (breath - 0.5f) * 2.2f
                        transformOrigin = TransformOrigin(0.68f, 0.34f)
                    }
            )
        }

        // Основа: шлем, мех, воротник, боковые диоды
        if (bodyBmp != null) {
            Image(
                bitmap = bodyBmp,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Живое LED-лицо с морганием
        if (faceBmp != null) {
            Image(
                bitmap = faceBmp,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleY = blinkScaleY
                        transformOrigin = TransformOrigin(0.5f, 0.52f)
                    }
            )
        }

        // Стеклянный блик визора поверх LED-лица
        if (glareBmp != null) {
            Image(
                bitmap = glareBmp,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@DrawableRes
private fun resolveLinkFaceDrawable(
    emotion: LinkEmotion,
    visorIcon: VisorIcon?,
    isPressed: Boolean,
    isPetting: Boolean,
    frameAlt: Boolean
): Int = when {
    isPressed -> R.drawable.link_face_touch_glass
    isPetting -> if (frameAlt) R.drawable.link_face_boop_1 else R.drawable.link_face_boop_2
    visorIcon == VisorIcon.HEART -> R.drawable.link_face_boop_2
    visorIcon == VisorIcon.ZZZ || emotion == LinkEmotion.SLEEPY -> R.drawable.link_face_sleepy
    visorIcon == VisorIcon.ANGRY || emotion == LinkEmotion.OFFENDED ->
        if (frameAlt) R.drawable.link_face_offended_2 else R.drawable.link_face_offended_1
    visorIcon == VisorIcon.QUESTION || emotion == LinkEmotion.CONFUSED ->
        if (frameAlt) R.drawable.link_face_confused_2 else R.drawable.link_face_confused_1
    visorIcon == VisorIcon.CROSS || emotion == LinkEmotion.CONCERNED ->
        if (frameAlt) R.drawable.link_face_concerned_2 else R.drawable.link_face_concerned_1
    visorIcon == VisorIcon.DOTS || emotion == LinkEmotion.CURIOUS -> R.drawable.link_face_curious
    emotion == LinkEmotion.SAD -> if (frameAlt) R.drawable.link_face_sad_2 else R.drawable.link_face_sad_1
    emotion == LinkEmotion.PARTY -> R.drawable.link_face_party
    emotion == LinkEmotion.HAPPY -> R.drawable.link_face_happy
    else -> R.drawable.link_face_idle
}

@Composable
fun AegisAura(
    action: LinkAction,
    emotion: LinkEmotion,
    visorIcon: VisorIcon?,
    message: String = "",
    onDismiss: (wasOffended: Boolean) -> Unit,
    onBoop: () -> Unit = {},
    onPet: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var isPressed by remember { mutableStateOf(false) }
    var petAccumulator by remember { mutableFloatStateOf(0f) }

    // Кастомная позиция, куда юзер прикрепил Линка
    var customPosition by remember { mutableStateOf<IntOffset?>(null) }

    val haptic = rememberHaptic()
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current

    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }

    val infiniteTransition = rememberInfiniteTransition(label = "hover")
    val hoverY by infiniteTransition.animateFloat(
        initialValue = -6f, targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "hover_y"
    )

    // Если движок прислал новую команду движения (не IDLE), сбрасываем кастомную позицию
    LaunchedEffect(action) {
        if (action != LinkAction.IDLE) {
            customPosition = null
        }
    }

    // Базовые позиции от движка
    val engineBaseOffset = remember(action, screenWidthPx, screenHeightPx) {
        when (action) {
            LinkAction.HUG_EDGE -> IntOffset(
                (-25 * density.density).toInt(),
                (screenHeightPx * 0.4f).toInt()
            )
            LinkAction.PEEK -> IntOffset(
                (screenWidthPx - 80 * density.density).toInt(),
                (screenHeightPx * 0.15f).toInt()
            )
            LinkAction.SIT -> IntOffset(
                (screenWidthPx * 0.6f).toInt(),
                (screenHeightPx - 160 * density.density).toInt()
            )
            LinkAction.WAVE -> IntOffset(
                (screenWidthPx * 0.3f).toInt(),
                (screenHeightPx * 0.4f).toInt()
            )
            else -> IntOffset(
                (screenWidthPx * 0.1f).toInt(),
                (screenHeightPx * 0.6f).toInt()
            )
        }
    }

    // Активная позиция: либо куда юзер прилепил, либо куда сказал движок
    val activeBaseOffset = customPosition ?: engineBaseOffset

    val animatedX by animateFloatAsState(
        targetValue = if (isDragging) activeBaseOffset.x + offsetX else activeBaseOffset.x.toFloat(),
        animationSpec = if (isDragging) snap() else spring(dampingRatio = 0.7f, stiffness = 200f),
        label = "x"
    )
    val animatedY by animateFloatAsState(
        targetValue = if (isDragging) activeBaseOffset.y + offsetY else activeBaseOffset.y.toFloat() + hoverY,
        animationSpec = if (isDragging) snap() else spring(dampingRatio = 0.7f, stiffness = 200f),
        label = "y"
    )

    val rotation by animateFloatAsState(
        targetValue = if (isDragging) (offsetX * 0.05f).coerceIn(-15f, 15f) else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f),
        label = "aegis_rotation"
    )

    Box(
        modifier = modifier
            .offset { IntOffset(animatedX.roundToInt(), animatedY.roundToInt()) }
            .graphicsLayer { rotationZ = rotation }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedVisibility(
                visible = message.isNotEmpty(),
                enter = scaleIn(spring(dampingRatio = 0.6f)) + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = VlTheme.tokens.shapes.button,
                    shadowElevation = 4.dp,
                    modifier = Modifier.padding(bottom = 8.dp).widthIn(max = 220.dp)
                ) {
                    Text(
                        text = message,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Box(modifier = Modifier.size(120.dp)) {
                AnimatedProtogen(
                    emotion = emotion,
                    visorIcon = visorIcon,
                    isPressed = isPressed || isDragging,
                    modifier = Modifier.fillMaxSize()
                )

                // ── ЗОНА ГОЛОВЫ (Тапы и Глажка) ──
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(70.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isPressed = true
                                    tryAwaitRelease()
                                    isPressed = false
                                },
                                onTap = {
                                    haptic.perform(HapticType.REACTION, true)
                                    onBoop()
                                },
                                onLongPress = {
                                    haptic.perform(HapticType.LONG_PRESS, true)
                                    onDismiss(false) // Убрать долгим нажатием
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { petAccumulator = 0f },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    petAccumulator += abs(dragAmount)
                                    // Порог глажки снижен со 150 до 60
                                    if (petAccumulator > 60f) {
                                        onPet()
                                        haptic.perform(HapticType.SELECTION, true)
                                        petAccumulator = 0f
                                    }
                                }
                            )
                        }
                )

                // ── ЗОНА ТЕЛА (Перетаскивание и Снаппинг) ──
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(60.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isPressed = true
                                    tryAwaitRelease()
                                    isPressed = false
                                },
                                onTap = {
                                    haptic.perform(HapticType.REACTION, true)
                                    onBoop()
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = {
                                    isDragging = true
                                    haptic.perform(HapticType.SELECTION, true)
                                },
                                onDragEnd = {
                                    isDragging = false
                                    isPressed = false

                                    // ── ЛОГИКА МАГНИТНОГО СНАППИНГА ──
                                    val dropX = activeBaseOffset.x + offsetX
                                    val dropY = activeBaseOffset.y + offsetY

                                    val aegisSize = 120 * density.density
                                    val bottomBarOffset = 160 * density.density // Высота бара ввода + отступ

                                    // Вычисляем расстояния до 3-х магнитных зон
                                    val distLeft = dropX
                                    val distRight = screenWidthPx - dropX - aegisSize
                                    val distBottom = screenHeightPx - dropY - bottomBarOffset

                                    val minDist = minOf(distLeft, distRight, distBottom)

                                    val snapX: Float
                                    val snapY: Float

                                    when (minDist) {
                                        distBottom -> {
                                            // Прилипает к боттом бару (можно двигать по X)
                                            snapX = dropX.coerceIn(0f, screenWidthPx - aegisSize)
                                            snapY = screenHeightPx - bottomBarOffset
                                        }
                                        distLeft -> {
                                            // Прилипает к сообщениям слева (можно двигать по Y)
                                            snapX = -25f * density.density
                                            snapY = dropY.coerceIn(0f, screenHeightPx - bottomBarOffset)
                                        }
                                        else -> {
                                            // Прилипает к своим сообщениям справа
                                            snapX = screenWidthPx - 80f * density.density
                                            snapY = dropY.coerceIn(0f, screenHeightPx - bottomBarOffset)
                                        }
                                    }

                                    customPosition = IntOffset(snapX.roundToInt(), snapY.roundToInt())
                                    offsetX = 0f
                                    offsetY = 0f

                                    haptic.perform(HapticType.SUCCESS, true)
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    offsetX += dragAmount.x
                                    offsetY += dragAmount.y
                                }
                            )
                        }
                )
            }
        }
    }
}