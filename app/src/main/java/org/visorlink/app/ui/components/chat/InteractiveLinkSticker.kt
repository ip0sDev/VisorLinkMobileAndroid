package org.visorlink.app.ui.components.chat

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.visorlink.app.R
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic
import kotlin.math.abs
import kotlin.random.Random

/**
 * Позы встроенного интерактивного стикерпака Линка (`url = "link:<key>"`, `format = "link"`).
 */
enum class LinkStickerPose(
    val key: String,
    val emoji: String,
    @DrawableRes val primaryFace: Int,
    @DrawableRes val altFace: Int?,
    val glowColor: Color,
    val leftEarRest: Float = 2f,
    val rightEarRest: Float = 2f,
    val headTiltRest: Float = 0f,
    val allowBlink: Boolean = true,
) {
    HAPPY("happy", "😊", R.drawable.link_face_happy, null, Color(0xFF35E88A), -5f, -5f, 2f),
    BOOP("boop", "❤️", R.drawable.link_face_boop_2, R.drawable.link_face_boop_1, Color(0xFFFF4D8D), -8f, -8f, 3f),
    PARTY("party", "🎉", R.drawable.link_face_party, null, Color(0xFF2EE59D), -7f, -7f, -3f),
    WAVE("wave", "👋", R.drawable.link_face_wave, null, Color(0xFF2EE59D), -4f, -8f, 5f),
    PEEK("peek", "👀", R.drawable.link_face_peek, null, Color(0xFF35C7E8), -6f, 4f, -4f),
    CURIOUS("curious", "🤔", R.drawable.link_face_curious, null, Color(0xFF3DF2FF), -7f, 6f, 5f),
    CONFUSED("confused", "❓", R.drawable.link_face_confused_1, R.drawable.link_face_confused_2, Color(0xFFFFB340), -4f, 11f, -6f),
    CONCERNED("concerned", "❗", R.drawable.link_face_concerned_1, R.drawable.link_face_concerned_2, Color(0xFFFF6B4A), 9f, 9f, -2f),
    SAD("sad", "🥺", R.drawable.link_face_sad_1, R.drawable.link_face_sad_2, Color(0xFF4A90FF), 14f, 14f, -4f),
    OFFENDED("offended", "💢", R.drawable.link_face_offended_1, R.drawable.link_face_offended_2, Color(0xFFFF453A), 12f, 12f, 3f),
    SLEEPY("sleepy", "💤", R.drawable.link_face_sleepy, null, Color(0xFFA76BFF), 14f, 14f, -5f, allowBlink = false),
    TOUCH("touch", "😖", R.drawable.link_face_touch_glass, null, Color(0xFF35C7E8), -10f, -10f, 0f, allowBlink = false),
    SIT("sit", "😌", R.drawable.link_face_sit, null, Color(0xFF35C7E8), 2f, 2f, 0f),
    HEITREL("heitrel", "⚡", R.drawable.link_face_heitrel, null, Color(0xFFE6F0FF), -4f, -4f, 0f),
    EAT_CACHE("eat_cache", "💾", R.drawable.link_face_eat_cache, R.drawable.link_face_boop_1, Color(0xFF2EE59D), -5f, -5f, 2f, allowBlink = false),
    IDLE("idle", "🤖", R.drawable.link_face_idle, null, Color(0xFF35C7E8), 2f, 2f, 0f);

    companion object {
        fun fromUrl(url: String?): LinkStickerPose {
            if (url.isNullOrBlank()) return HAPPY
            val raw = when {
                url.startsWith("link:") -> url.removePrefix("link:")
                url.startsWith("link_") -> url.removePrefix("link_")
                else -> url
            }.lowercase()
            return entries.firstOrNull { it.key == raw } ?: HAPPY
        }
    }
}

private val LinkBoopReactions = mapOf(
    LinkStickerPose.HAPPY to (LinkStickerPose.BOOP to LinkStickerPose.PARTY),
    LinkStickerPose.BOOP to (LinkStickerPose.TOUCH to LinkStickerPose.PARTY),
    LinkStickerPose.PARTY to (LinkStickerPose.BOOP to LinkStickerPose.HAPPY),
    LinkStickerPose.WAVE to (LinkStickerPose.HAPPY to LinkStickerPose.BOOP),
    LinkStickerPose.PEEK to (LinkStickerPose.TOUCH to LinkStickerPose.HAPPY),
    LinkStickerPose.CURIOUS to (LinkStickerPose.HAPPY to LinkStickerPose.BOOP),
    LinkStickerPose.CONFUSED to (LinkStickerPose.CURIOUS to LinkStickerPose.HAPPY),
    LinkStickerPose.CONCERNED to (LinkStickerPose.BOOP to LinkStickerPose.HAPPY),
    LinkStickerPose.SAD to (LinkStickerPose.BOOP to LinkStickerPose.HAPPY),
    LinkStickerPose.OFFENDED to (LinkStickerPose.TOUCH to LinkStickerPose.BOOP),
    LinkStickerPose.SLEEPY to (LinkStickerPose.PEEK to LinkStickerPose.OFFENDED),
    LinkStickerPose.TOUCH to (LinkStickerPose.BOOP to LinkStickerPose.PARTY),
    LinkStickerPose.SIT to (LinkStickerPose.WAVE to LinkStickerPose.HAPPY),
    LinkStickerPose.HEITREL to (LinkStickerPose.CURIOUS to LinkStickerPose.BOOP),
    LinkStickerPose.EAT_CACHE to (LinkStickerPose.HAPPY to LinkStickerPose.PARTY),
    LinkStickerPose.IDLE to (LinkStickerPose.HAPPY to LinkStickerPose.BOOP),
)

/**
 * Интерактивный анимированный стикер Линка.
 *
 * - При `animate = false` (сетка пикера, таб-бар) рендерится статично без корутин.
 * - При `animate = true` (чат, превью) играет живая idle-анимация: дыхание, покачивание
 *   и случайные подёргивания ушей, моргание и чередование парных кадров эмоций.
 * - При `interactive = true` реагирует на тап (boop с комбо `+N` и ответной эмоцией)
 *   и на горизонтальный свайп (глажка с сердечками).
 */
@Composable
fun InteractiveLinkSticker(
    pose: LinkStickerPose,
    modifier: Modifier = Modifier,
    size: Dp? = null,
    animate: Boolean = true,
    interactive: Boolean = true,
) {
    val tokens = VlTheme.tokens
    val still = !animate || tokens.reduceMotion

    val sizedModifier = if (size != null) modifier.size(size) else modifier.aspectRatio(1f, matchHeightConstraintsFirst = true)

    // Лёгкий статичный рендер для пикера и reduceMotion
    if (still && !interactive) {
        Box(modifier = sizedModifier, contentAlignment = Alignment.Center) {
            StaticLinkLayers(faceRes = pose.primaryFace)
        }
        return
    }

    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()

    val infiniteTransition = rememberInfiniteTransition(label = "link_sticker_idle")
    val breathPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "link_sticker_breath"
    )

    var isBlinking by remember(pose) { mutableStateOf(false) }
    var earTwitch by remember(pose) { mutableFloatStateOf(0f) }
    var frameAlt by remember(pose) { mutableStateOf(false) }

    var overridePose by remember(pose) { mutableStateOf<LinkStickerPose?>(null) }
    var isPetting by remember(pose) { mutableStateOf(false) }
    var petAccum by remember(pose) { mutableFloatStateOf(0f) }
    var combo by remember(pose) { mutableIntStateOf(0) }
    var shownCombo by remember(pose) { mutableIntStateOf(0) }

    var reactionJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var squashJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var popJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    val squashFactor = remember { Animatable(1f) }
    val popProgress = remember { Animatable(1f) }

    LaunchedEffect(combo) {
        if (combo > 0) {
            delay(900)
            combo = 0
        }
    }

    val activePose = when {
        isPetting -> LinkStickerPose.BOOP
        overridePose != null -> overridePose!!
        else -> pose
    }

    // Парная анимация кадров для двухкадровых эмоций
    LaunchedEffect(still, activePose) {
        if (still || activePose.altFace == null) {
            frameAlt = false
            return@LaunchedEffect
        }
        while (true) {
            delay(650)
            frameAlt = !frameAlt
        }
    }

    // Idle-жизнь: случайное моргание и подёргивания ушами (со стартовым сдвигом, чтобы несколько стикеров не моргали синхронно)
    LaunchedEffect(still, pose) {
        if (still) return@LaunchedEffect
        delay(Random.nextLong(600, 2600))
        while (true) {
            if (activePose.allowBlink && !isPetting) {
                isBlinking = true
                delay(115)
                isBlinking = false
                if (Random.nextFloat() < 0.25f) {
                    delay(90)
                    isBlinking = true
                    delay(100)
                    isBlinking = false
                }
            }
            if (Random.nextFloat() < 0.5f) {
                earTwitch = if (Random.nextBoolean()) -7f else 7f
                delay(180)
                earTwitch = 0f
            }
            delay(Random.nextLong(2200, 4800))
        }
    }

    val triggerBoop: () -> Unit = {
        combo++
        shownCombo = combo
        val overload = combo % 5 == 0
        val pair = LinkBoopReactions[pose] ?: (LinkStickerPose.BOOP to LinkStickerPose.PARTY)
        val reaction = if (overload) LinkStickerPose.TOUCH else (if (combo % 2 != 0) pair.first else pair.second)

        haptic.perform(if (overload) HapticType.SUCCESS else HapticType.REACTION, true)

        reactionJob?.cancel()
        reactionJob = scope.launch {
            overridePose = reaction
            delay(if (overload) 1300L else 950L)
            overridePose = null
        }

        if (!still) {
            squashJob?.cancel()
            squashJob = scope.launch {
                squashFactor.animateTo(0.86f, tween(85, easing = FastOutSlowInEasing))
                squashFactor.animateTo(1.06f, tween(135, easing = FastOutSlowInEasing))
                squashFactor.animateTo(1.0f, tween(160, easing = FastOutSlowInEasing))
            }
            popJob?.cancel()
            popJob = scope.launch {
                popProgress.snapTo(0f)
                popProgress.animateTo(1f, tween(900, easing = LinearEasing))
            }
        }
    }

    val glowColor by animateColorAsState(
        targetValue = activePose.glowColor,
        animationSpec = tween(320),
        label = "link_sticker_glow"
    )
    val leftEarAngle by animateFloatAsState(
        targetValue = if (isPetting || overridePose == LinkStickerPose.TOUCH) -10f else (activePose.leftEarRest + earTwitch),
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 280f),
        label = "link_sticker_left_ear"
    )
    val rightEarAngle by animateFloatAsState(
        targetValue = if (isPetting || overridePose == LinkStickerPose.TOUCH) -10f else (activePose.rightEarRest - earTwitch * 0.5f),
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 280f),
        label = "link_sticker_right_ear"
    )
    val headTilt by animateFloatAsState(
        targetValue = if (isPetting) 5f else activePose.headTiltRest,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 220f),
        label = "link_sticker_tilt"
    )
    val blinkScaleY by animateFloatAsState(
        targetValue = if (isBlinking) 0.08f else 1f,
        animationSpec = tween(70),
        label = "link_sticker_blink"
    )

    val faceRes = if (frameAlt && activePose.altFace != null) activePose.altFace!! else activePose.primaryFace

    val gestureModifier = if (interactive) {
        Modifier
            .semantics {
                this.contentDescription = "Стикер Линк ${pose.emoji}, нажми для бупа"
                this.role = Role.Button
            }
            .pointerInput(pose) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var dragged = false
                    petAccum = 0f

                    val dragStart = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                        dragged = true
                        change.consume()
                    }

                    if (dragStart != null && dragged) {
                        isPetting = true
                        horizontalDrag(dragStart.id) { change ->
                            val dx = change.position.x - change.previousPosition.x
                            change.consume()
                            petAccum += abs(dx)
                            if (petAccum > 42f) {
                                petAccum = 0f
                                haptic.perform(HapticType.SELECTION, true)
                            }
                        }
                        isPetting = false
                    } else {
                        val released = currentEvent.changes.any {
                            it.id == down.id && !it.pressed && !it.isConsumed
                        }
                        if (released) triggerBoop()
                    }
                }
            }
    } else Modifier

    Box(
        modifier = sizedModifier.then(gestureModifier),
        contentAlignment = Alignment.Center
    ) {
        // Неоновый ореол за головой (прозрачность на GPU без рекомпозиции)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val breath = if (still) 0.5f else breathPhase
                    alpha = 0.78f + breath * 0.22f
                }
        ) {
            val canvasSize = this.size
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowColor.copy(alpha = 0.28f),
                        glowColor.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(canvasSize.width * 0.5f, canvasSize.height * 0.48f),
                    radius = canvasSize.minDimension * 0.48f
                )
            )
        }

        // Живые слои Линка
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val breath = if (still) 0.5f else breathPhase
                    val v = squashFactor.value
                    scaleX = 2f - v
                    scaleY = v
                    rotationZ = headTilt + (breath - 0.5f) * 1.6f
                    translationY = (breath - 0.5f) * 3f
                    transformOrigin = TransformOrigin(0.5f, 0.88f)
                },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.link_ear_left),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val breath = if (still) 0.5f else breathPhase
                        rotationZ = -leftEarAngle + (breath - 0.5f) * 2.4f
                        transformOrigin = TransformOrigin(0.32f, 0.34f)
                    }
            )
            Image(
                painter = painterResource(R.drawable.link_ear_right),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val breath = if (still) 0.5f else breathPhase
                        rotationZ = rightEarAngle - (breath - 0.5f) * 2.4f
                        transformOrigin = TransformOrigin(0.68f, 0.34f)
                    }
            )
            Image(
                painter = painterResource(R.drawable.link_body),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            Image(
                painter = painterResource(faceRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleY = blinkScaleY
                        transformOrigin = TransformOrigin(0.5f, 0.52f)
                    }
            )
            Image(
                painter = painterResource(R.drawable.link_visor_glare),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Всплывающий счётчик серии бупов +N
        if (interactive && shownCombo > 0 && popProgress.value < 1f) {
            val t = popProgress.value
            val alpha = if (t < 0.65f) 1f else (1f - (t - 0.65f) / 0.35f)
            val rise = -26f * (1f - (1f - t) * (1f - t))
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 6.dp)
                    .graphicsLayer {
                        this.alpha = alpha
                        translationY = rise
                    }
                    .clip(tokens.shapes.chip)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                    .border(1.dp, glowColor.copy(alpha = 0.7f), tokens.shapes.chip)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "+$shownCombo",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = glowColor
                )
            }
        }
    }
}

@Composable
private fun StaticLinkLayers(@DrawableRes faceRes: Int) {
    Image(painter = painterResource(R.drawable.link_ear_left), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
    Image(painter = painterResource(R.drawable.link_ear_right), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
    Image(painter = painterResource(R.drawable.link_body), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
    Image(painter = painterResource(faceRes), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
    Image(painter = painterResource(R.drawable.link_visor_glare), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
}
