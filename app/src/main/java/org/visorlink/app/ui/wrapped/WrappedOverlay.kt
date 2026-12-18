package org.visorlink.app.ui.wrapped

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import org.visorlink.app.R
import org.visorlink.app.data.idcard.IdCard
import org.visorlink.app.data.idcard.IdMode
import org.visorlink.app.data.model.WrappedArchetype
import org.visorlink.app.data.model.WrappedData
import org.visorlink.app.data.model.WrappedPeer
import org.visorlink.app.data.repository.IdCardRepository
import org.visorlink.app.data.repository.IdCardState
import org.visorlink.app.data.repository.UserRepository
import org.visorlink.app.data.repository.card
import org.visorlink.app.ui.components.VlSticker
import org.visorlink.app.ui.components.idcard.IdCardPerson
import org.visorlink.app.ui.components.idcard.VlIdCard
import org.visorlink.app.ui.components.led.VlLedExpression
import org.visorlink.app.ui.components.led.VlLedFace
import org.visorlink.app.ui.components.led.rememberLedFaceController
import org.visorlink.app.ui.idcard.FrostGiftReveal
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.utils.MaskModeManager
import java.io.File
import java.io.FileOutputStream
import java.text.DateFormatSymbols
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val SLIDE_DURATIONS = longArrayOf(5800L, 10400L, 10200L, 9800L, 10000L, 8800L, 9800L)
private const val TOTAL_SLIDES = 7
private val WATERMARKS = listOf("2026", "PULSE", "#1", "VIBE", "SIGNAL", "STYLE", "2026")
private val MONTH_SHORT_RU = listOf("Я", "Ф", "М", "А", "М", "И", "И", "А", "С", "О", "Н", "Д")
private val MONTH_SHORT_EN = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")

/**
 * Полноэкранная кинематографичная презентация VisorLink Wrapped для Android:
 * - Студийный стерео-саунд (WrappedSoundEngine: пэды, riser, impact, count-ticks, арпеджио).
 * - Композиционный хаптик (WrappedHaptics: нарастающий riser, thud, heartbeat, count-ticks, фанфара).
 * - Нативные жесты (тап слева/справа/центр, свайп влево/вправо, свайп вниз со скруглением и порогом, удержание паузы).
 * - Гироскопический параллакс фона и 3D-наклон коллекционного постера.
 */
@Composable
fun WrappedOverlay(
    data: WrappedData,
    uid: String,
    isPreview: Boolean = false,
    forceFrost: Boolean = false,
    onDismiss: () -> Unit,
    idCardRepo: IdCardRepository = koinInject(),
    userRepo: UserRepository = koinInject(),
    maskModeManager: MaskModeManager = koinInject(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberWrappedHaptics()
    val reduceMotion = VlTheme.tokens.reduceMotion
    val deviceTilt by rememberWrappedDeviceTilt()

    val maskState by maskModeManager.state.collectAsStateWithLifecycle()
    val masked = maskState.active
    val cardStateFlow = remember(uid) { idCardRepo.cardFlow(uid) }
    val cardState by cardStateFlow.collectAsStateWithLifecycle(initialValue = IdCardState.Loading)
    val liveCard = cardState.card
    val currentUser by remember(uid) { userRepo.currentUserFlow() }.collectAsStateWithLifecycle(initialValue = null)

    val activeMode = remember(liveCard, masked) {
        if (masked) IdMode.STANDARD else (liveCard?.mode ?: IdMode.STANDARD)
    }
    val isSpecialMode = activeMode == IdMode.PROTOGEN || activeMode == IdMode.BEAST

    var step by remember { mutableIntStateOf(0) }
    var sceneMs by remember { mutableLongStateOf(if (reduceMotion) SLIDE_DURATIONS[0] else 0L) }
    var paused by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(false) }
    var holding by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    var frostAvailable by remember { mutableStateOf(false) }
    var frostClaimed by remember { mutableStateOf(false) }
    var showFrostReveal by remember { mutableStateOf(false) }
    var booped by remember { mutableStateOf(false) }
    val dragOffsetY = remember { Animatable(0f) }

    val lensFlashAlpha = remember { Animatable(0f) }
    val mutedState = rememberUpdatedState(muted)

    // Освобождаем аудио-треки при закрытии презентации
    DisposableEffect(Unit) {
        onDispose { WrappedSoundEngine.stopAll() }
    }

    val slideDuration = SLIDE_DURATIONS[step.coerceIn(0, TOTAL_SLIDES - 1)]
    val isFinalCompleted = step == TOTAL_SLIDES - 1 && sceneMs >= slideDuration
    val isClockPaused = paused || holding || sharing || showFrostReveal || isFinalCompleted

    // Плавно приглушаем фоновый саундтрек во время паузы или удержания
    LaunchedEffect(isClockPaused) {
        WrappedSoundEngine.setMusicDucked(isClockPaused)
    }

    val chromeAlpha by animateFloatAsState(
        targetValue = if (holding) 0.14f else 1f,
        animationSpec = tween(180),
        label = "chrome_alpha",
    )

    // Проверка доступности новогодней ID-карты VL Frost
    LaunchedEffect(uid, isPreview) {
        if (!isPreview && uid.isNotBlank()) {
            frostAvailable = try {
                idCardRepo.frostGiftAvailable()
            } catch (_: Exception) {
                false
            }
        }
    }
    val hasFrostGift = (frostAvailable || forceFrost) && !frostClaimed

    // Потоковый аналоговый стерео-саундтрек на каждый слайд
    LaunchedEffect(step, muted, reduceMotion) {
        if (muted || reduceMotion) {
            WrappedSoundEngine.stopMusicBed()
        } else {
            WrappedSoundEngine.playSlidePad(step, muted = false)
        }
    }

    // Аудио-визуально-тактильная партитура каждого слайда (без перезапуска на каждом кадре)
    LaunchedEffect(step, reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        val curStep = step
        val impactMs = if (curStep == 0) 1500L else 1900L
        val riserMs = (impactMs - 1100L).coerceAtLeast(350L)

        var riserFired = false
        var boomFired = false
        var act3Fired = false
        var act4Fired = false
        var finaleFired = false

        snapshotFlow { sceneMs }.collect { ms ->
            val isMuted = mutedState.value

            // Восходящий riser перед кульминацией
            if (!riserFired && ms >= riserMs && ms < impactMs) {
                riserFired = true
                WrappedSoundEngine.playRiser(isMuted)
                haptics.performRiserBuildUp()
            }

            // Кульминация: удар, вспышка, хаптик
            if (!boomFired && ms >= impactMs) {
                boomFired = true
                WrappedSoundEngine.playImpact(isMuted)
                if (curStep == 2) haptics.performHeartbeat() else haptics.performRevealImpact()
                scope.launch {
                    lensFlashAlpha.snapTo(0.32f)
                    lensFlashAlpha.animateTo(0f, tween(680, easing = EaseOutCubic))
                }
            }

            // Появление актов с деталями
            if (curStep in 1..5 && !act3Fired && ms >= 4200L) {
                act3Fired = true
                haptics.performActPop()
                WrappedSoundEngine.playActChime(high = false, muted = isMuted)
            }
            if (curStep in 1..5 && !act4Fired && ms >= 6000L) {
                act4Fired = true
                haptics.performActPop()
                WrappedSoundEngine.playActChime(high = true, muted = isMuted)
            }

            // Финальное арпеджио и фанфара
            if (curStep == TOTAL_SLIDES - 1 && !finaleFired && ms >= 3900L) {
                finaleFired = true
                WrappedSoundEngine.playFinaleArpeggio(isMuted)
                haptics.performFinaleFanfare()
                scope.launch {
                    lensFlashAlpha.snapTo(0.36f)
                    lensFlashAlpha.animateTo(0f, tween(800, easing = EaseOutCubic))
                }
            }
        }
    }

    fun goToSlide(target: Int, fromUser: Boolean = false) {
        val clamped = target.coerceIn(0, TOTAL_SLIDES - 1)
        if (clamped == step && fromUser) return
        if (fromUser) {
            val forward = clamped > step
            haptics.performSlideStep(forward)
            WrappedSoundEngine.playSwipeTick(forward, muted)
        }
        step = clamped
        sceneMs = if (reduceMotion) SLIDE_DURATIONS[clamped] else 0L
    }

    // Таймлайн на withFrameNanos
    LaunchedEffect(step, isClockPaused, reduceMotion) {
        if (reduceMotion) {
            sceneMs = slideDuration
            return@LaunchedEffect
        }
        if (isClockPaused) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                val dtMs = if (lastNs == 0L) 16L else ((ns - lastNs) / 1_000_000L).coerceIn(1L, 80L)
                lastNs = ns
                val next = sceneMs + dtMs
                if (next >= slideDuration) {
                    if (step < TOTAL_SLIDES - 1) {
                        goToSlide(step + 1, fromUser = false)
                    } else {
                        sceneMs = slideDuration
                    }
                } else {
                    sceneMs = next
                }
            }
        }
    }

    val linkFaceController = rememberLedFaceController()
    LaunchedEffect(booped) {
        if (booped) {
            linkFaceController.flash(VlLedExpression.BOOP, 1100L)
            delay(1100L)
            booped = false
        }
    }

    val posterGraphicsLayer = rememberGraphicsLayer()
    val archetype = remember(data) { data.resolveArchetype() }
    val bgBaseColor = if (activeMode == IdMode.BEAST) Color(0xFF100906) else Color(0xFF040712)
    val dragY = dragOffsetY.value
    val dragCornerDp = (dragY / 7f).coerceIn(0f, 30f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (1f - (dragY / 680f)).coerceIn(0.25f, 1f)))
                .offset { IntOffset(0, dragY.roundToInt().coerceAtLeast(0)) }
                .graphicsLayer {
                    val s = (1f - (dragY / 2200f)).coerceIn(0.88f, 1f)
                    scaleX = s
                    scaleY = s
                }
                .clip(RoundedCornerShape(dragCornerDp.dp))
                .background(bgBaseColor)
                // Свайп влево/вправо для смены слайдов и свайп вниз со щелчком порога для закрытия
                .pointerInput(Unit) {
                    var totalDx = 0f
                    var totalDy = 0f
                    var crossedDismiss = false
                    var pullingDown = false
                    detectDragGestures(
                        onDragStart = {
                            totalDx = 0f
                            totalDy = 0f
                            crossedDismiss = false
                            pullingDown = false
                        },
                        onDragCancel = {
                            holding = false
                            pullingDown = false
                            scope.launch {
                                dragOffsetY.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
                            }
                        },
                        onDragEnd = {
                            holding = false
                            if (crossedDismiss) {
                                onDismiss()
                            } else {
                                if (!pullingDown && abs(totalDx) > 105f && abs(totalDx) > abs(totalDy)) {
                                    if (totalDx < 0) goToSlide(step + 1, fromUser = true)
                                    else goToSlide(step - 1, fromUser = true)
                                }
                                scope.launch {
                                    dragOffsetY.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
                                }
                            }
                            pullingDown = false
                        },
                        onDrag = { change, dragAmount ->
                            if (change.isConsumed) return@detectDragGestures
                            totalDx += dragAmount.x
                            totalDy += dragAmount.y
                            if (pullingDown || (totalDy > 18f && abs(totalDy) > abs(totalDx) * 1.15f)) {
                                change.consume()
                                pullingDown = true
                                holding = true
                                scope.launch { dragOffsetY.snapTo((totalDy * 0.72f).coerceAtLeast(0f)) }
                                val nowCrossed = totalDy > 190f
                                if (nowCrossed && !crossedDismiss) {
                                    crossedDismiss = true
                                    haptics.performThreshold()
                                } else if (!nowCrossed && crossedDismiss) {
                                    crossedDismiss = false
                                }
                            } else if (abs(totalDx) > 22f && abs(totalDx) > abs(totalDy) * 1.15f) {
                                change.consume()
                            }
                        },
                    )
                }
                // Тап по левой/правой трети, ускорение по центру, удержание (>180 мс) для паузы
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            val holdJob = scope.launch {
                                delay(180L)
                                holding = true
                                haptics.performHoldPause()
                            }
                            try {
                                tryAwaitRelease()
                            } finally {
                                holdJob.cancel()
                                holding = false
                            }
                        },
                        onTap = { offset ->
                            if (step == TOTAL_SLIDES - 1 && sceneMs >= 3900L) return@detectTapGestures
                            val w = size.width.toFloat()
                            when {
                                offset.x < w * 0.30f -> goToSlide(step - 1, fromUser = true)
                                offset.x > w * 0.70f -> goToSlide(step + 1, fromUser = true)
                                else -> {
                                    val impactMs = if (step == 0) 1500L else 1900L
                                    if (sceneMs < impactMs) {
                                        haptics.performClick()
                                        sceneMs = impactMs
                                    } else {
                                        goToSlide(step + 1, fromUser = true)
                                    }
                                }
                            }
                        },
                    )
                },
        ) {
            WrappedBackdropCanvas(
                step = step,
                sceneMs = sceneMs,
                paused = isClockPaused,
                mode = activeMode,
                tilt = deviceTilt,
            )

            // Мягкая виньетка сверху и снизу для кристальной читаемости
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.48f),
                            0.20f to Color.Transparent,
                            0.78f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.62f),
                        )
                    ),
            )

            // Фоновый гигантский watermark с лёгким параллаксом
            val wm = if (step == 0 || step == 6) data.year.toString() else WATERMARKS[step]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = deviceTilt.x * 18f
                        translationY = deviceTilt.y * 14f
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = wm,
                    fontSize = 114.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-5).sp,
                    color = Color.White.copy(alpha = 0.042f),
                    maxLines = 1,
                )
            }

            // Угловые HUD-прицелы в режиме Protogen
            if (activeMode == IdMode.PROTOGEN) {
                Canvas(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(12.dp)) {
                    val corner = 22.dp.toPx()
                    val stroke = 1.8.dp.toPx()
                    val cyan = Color(0xFF3DF2FF).copy(alpha = 0.44f)
                    drawLine(cyan, Offset(0f, 0f), Offset(corner, 0f), stroke)
                    drawLine(cyan, Offset(0f, 0f), Offset(0f, corner), stroke)
                    drawLine(cyan, Offset(size.width, size.height), Offset(size.width - corner, size.height), stroke)
                    drawLine(cyan, Offset(size.width, size.height), Offset(size.width, size.height - corner), stroke)
                }
            }

            // Световая вспышка Lens Flash на кульминации
            if (lensFlashAlpha.value > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color.White.copy(alpha = lensFlashAlpha.value),
                                    Color(0xFF38BDF8).copy(alpha = lensFlashAlpha.value * 0.35f),
                                    Color.Transparent,
                                )
                            )
                        ),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                // Деликатная ручка-индикатор свайпа вниз
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .alpha(chromeAlpha * 0.55f)
                        .padding(bottom = 8.dp)
                        .width(36.dp)
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color.White.copy(alpha = 0.45f)),
                )

                // ── Шапка сторис ──
                Column(modifier = Modifier.alpha(chromeAlpha)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        val ratio = (sceneMs.toFloat() / slideDuration.toFloat()).coerceIn(0f, 1f)
                        for (idx in 0 until TOTAL_SLIDES) {
                            val fill = when {
                                idx < step -> 1f
                                idx == step -> ratio
                                else -> 0f
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(Color.White.copy(alpha = 0.24f))
                                    .clickable { goToSlide(idx, fromUser = true) },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(fill)
                                        .background(Color.White),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val brandText = when (activeMode) {
                            IdMode.PROTOGEN -> "// VISOR.SYS · ${data.year}"
                            IdMode.BEAST -> "VISORLINK BEAST · ${data.year}"
                            IdMode.STANDARD -> "VISORLINK · ${data.year}"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_launcher_foreground),
                                contentDescription = null,
                                modifier = Modifier.size(26.dp),
                            )
                            Text(
                                text = brandText,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp,
                                fontFamily = if (activeMode == IdMode.PROTOGEN) FontFamily.Monospace else FontFamily.Default,
                                color = Color.White.copy(alpha = 0.92f),
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TopCircleAction(
                                icon = if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                onClick = {
                                    haptics.performClick()
                                    val nextMuted = !muted
                                    muted = nextMuted
                                    if (nextMuted) WrappedSoundEngine.stopAll()
                                },
                            )
                            if (!isFinalCompleted) {
                                TopCircleAction(
                                    icon = if (paused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    onClick = {
                                        haptics.performClick()
                                        paused = !paused
                                    },
                                )
                            }
                            TopCircleAction(
                                icon = Icons.Default.Close,
                                contentDescription = stringResource(R.string.action_close),
                                onClick = {
                                    haptics.performClick()
                                    onDismiss()
                                },
                            )
                        }
                    }
                }

                // ── Центральная сцена с плавным AnimatedContent ──
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            (fadeIn(tween(340)) + scaleIn(tween(380, easing = EaseOutCubic), initialScale = 0.94f))
                                .togetherWith(fadeOut(tween(220)) + scaleOut(tween(240), targetScale = 1.03f))
                        },
                        label = "wrapped_slide_transition",
                    ) { currentStep ->
                        val isTeaser = sceneMs < 1900L
                        val showAct3 = sceneMs >= 4200L
                        val showAct4 = sceneMs >= 6000L
                        val showPeakBeacon = sceneMs >= 7400L

                        when (currentStep) {
                            0 -> SlideIntro(data, sceneMs, activeMode)
                            1 -> SlideRhythm(data, isTeaser, showAct3, showAct4, showPeakBeacon, haptics, muted)
                            2 -> SlideInnerCircle(data, isTeaser, showAct3, showAct4)
                            3 -> SlideEmotions(data, isTeaser, showAct3, showAct4, haptics, muted)
                            4 -> SlideSignal(data, isTeaser, showAct3, showAct4, haptics, muted)
                            5 -> SlideSocial(
                                data = data,
                                liveCard = liveCard,
                                person = IdCardPerson(
                                    displayName = data.profile.displayName.ifBlank { currentUser?.displayName ?: "User" },
                                    username = data.profile.username.ifBlank { currentUser?.username ?: "" },
                                    avatarUrl = data.profile.avatarUrl ?: currentUser?.avatarUrl,
                                ),
                                emojis = (currentUser?.customization?.get("emojis") as? String).orEmpty(),
                                isTeaser = isTeaser,
                                showAct3 = showAct3,
                                showAct4 = showAct4,
                            )
                            6 -> SlideFinale(
                                data = data,
                                archetype = archetype,
                                activeMode = activeMode,
                                sceneMs = sceneMs,
                                tilt = deviceTilt,
                                isPreview = isPreview,
                                hasFrostGift = hasFrostGift,
                                sharing = sharing,
                                posterGraphicsLayer = posterGraphicsLayer,
                                onShare = {
                                    if (sharing) return@SlideFinale
                                    haptics.performClick()
                                    sharing = true
                                    scope.launch {
                                        try {
                                            val img = posterGraphicsLayer.toImageBitmap().asAndroidBitmap()
                                            val file = withContext(Dispatchers.IO) {
                                                val dir = File(context.cacheDir, "wrapped").apply { mkdirs() }
                                                val out = File(dir, "visorlink-wrapped-${data.year}.png")
                                                FileOutputStream(out).use { fos ->
                                                    img.compress(Bitmap.CompressFormat.PNG, 95, fos)
                                                }
                                                out
                                            }
                                            val uri = FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                file,
                                            )
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "image/png"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                putExtra(Intent.EXTRA_TEXT, context.getString(R.string.wrapped_share_text, data.year))
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            haptics.performSuccess()
                                            context.startActivity(Intent.createChooser(intent, null))
                                        } catch (_: Exception) {
                                            haptics.performError()
                                        } finally {
                                            sharing = false
                                        }
                                    }
                                },
                                onClaimFrost = {
                                    haptics.performActPop()
                                    showFrostReveal = true
                                },
                            )
                        }
                    }
                }

                // ── Компактная капсула Линка в режимах Protogen / Beast ──
                if (isSpecialMode) {
                    val linkColor = if (activeMode == IdMode.BEAST) Color(0xFFFFB03D) else Color(0xFF3DF2FF)
                    val expr = resolveLinkExpr(step, sceneMs, activeMode)
                    val line = when {
                        booped -> stringResource(R.string.wrapped_link_boop)
                        step == 6 && hasFrostGift -> stringResource(R.string.wrapped_link_frost_ready)
                        else -> linkLineFor(step, activeMode)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(chromeAlpha)
                            .padding(top = 6.dp, bottom = 4.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xC2080D18))
                            .border(
                                1.dp,
                                Brush.horizontalGradient(listOf(linkColor.copy(alpha = 0.45f), Color.White.copy(alpha = 0.12f))),
                                RoundedCornerShape(18.dp),
                            )
                            .clickable {
                                haptics.performBoop()
                                WrappedSoundEngine.playLinkBoop(muted)
                                booped = true
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF030509))
                                .border(1.dp, linkColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            VlLedFace(
                                expression = expr,
                                controller = linkFaceController,
                                dot = 1.8.dp,
                                gap = 0.6.dp,
                                color = linkColor,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (activeMode == IdMode.PROTOGEN) "// LINK_UNIT" else "LINK",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.1.sp,
                                color = linkColor,
                                fontFamily = if (activeMode == IdMode.PROTOGEN) FontFamily.Monospace else FontFamily.Default,
                            )
                            Text(
                                text = line,
                                fontSize = 12.5.sp,
                                lineHeight = 16.sp,
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (showFrostReveal) {
                FrostGiftReveal(
                    uid = uid,
                    onDismiss = {
                        showFrostReveal = false
                        frostClaimed = true
                        frostAvailable = false
                    },
                )
            }
        }
    }
}

/** Плавный переход между тизером (Акт 1) и раскрытием сцены (Акт 2+) без рывков вёрстки. */
@Composable
private fun TeaserToStage(
    isTeaser: Boolean,
    teaser: @Composable () -> Unit,
    stage: @Composable () -> Unit,
) {
    AnimatedContent(
        targetState = isTeaser,
        transitionSpec = {
            (fadeIn(tween(460)) + scaleIn(tween(520, easing = EaseOutCubic), initialScale = 0.92f))
                .togetherWith(fadeOut(tween(260)) + slideOutVertically(tween(280)) { -36 })
        },
        label = "teaser_to_stage",
    ) { showingTeaser ->
        if (showingTeaser) teaser() else stage()
    }
}

@Composable
private fun TopCircleAction(
    icon: ImageVector,
    contentDescription: String? = null,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.36f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
    ) {
        Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(17.dp))
    }
}

/** Анимированный счётчик с синхронизированными тактильными и аудио микро-тиками. */
@Composable
private fun CountUpText(
    target: Long,
    durationMs: Int = 1450,
    fontSize: Int = 62,
    haptics: WrappedHaptics? = null,
    muted: Boolean = true,
    brush: Brush = Brush.verticalGradient(listOf(Color.White, Color.White.copy(alpha = 0.74f))),
) {
    val reduceMotion = VlTheme.tokens.reduceMotion
    val mutedState = rememberUpdatedState(muted)
    val anim = remember(target) { Animatable(if (reduceMotion) target.toFloat() else 0f) }

    LaunchedEffect(target, reduceMotion) {
        if (reduceMotion || target <= 0L) {
            anim.snapTo(target.toFloat())
            return@LaunchedEffect
        }
        anim.snapTo(0f)
        // Запускаем серию лёгких тактильных и хрустальных тиков параллельно накрутке
        val tickJob = if (haptics != null) {
            launch {
                val ticks = 9
                val stepMs = (durationMs * 0.72f / ticks).toLong().coerceAtLeast(65L)
                for (i in 1..ticks) {
                    delay(stepMs)
                    val p = i.toFloat() / ticks
                    haptics.performCountTick(p)
                    WrappedSoundEngine.playCountTick(p, mutedState.value)
                }
            }
        } else null
        anim.animateTo(target.toFloat(), animationSpec = tween(durationMs, easing = EaseOutCubic))
        tickJob?.cancel()
        haptics?.performCountLock()
    }

    val formatted = remember(anim.value) {
        NumberFormat.getIntegerInstance().format(anim.value.roundToInt().coerceAtLeast(0))
    }
    Text(
        text = formatted,
        style = TextStyle(
            brush = brush,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-2.5).sp,
        ),
    )
}

@Composable
private fun TeaserCenter(kicker: String, text: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(Color.White.copy(alpha = 0.09f))
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(99.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Text(
                text = kicker.uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.5.sp,
                color = Color.White.copy(alpha = 0.88f),
            )
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = text,
            fontSize = 30.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.8).sp,
            textAlign = TextAlign.Center,
            color = Color.White,
        )
    }
}

@Composable
private fun GlassMetricCard(
    value: String,
    label: String,
    icon: ImageVector? = null,
    accent: Color = Color(0xFF38BDF8),
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0x940C1324))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.06f))),
                shape = RoundedCornerShape(20.dp),
            )
            .padding(horizontal = 14.dp, vertical = 13.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = value,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailing != null) trailing()
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
            }
            Text(
                text = label,
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.74f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LiveEqualizer(color: Color) {
    val inf = rememberInfiniteTransition(label = "eq")
    val b1 by inf.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "b1")
    val b2 by inf.animateFloat(1f, 0.28f, infiniteRepeatable(tween(340), RepeatMode.Reverse), label = "b2")
    val b3 by inf.animateFloat(0.35f, 0.95f, infiniteRepeatable(tween(490), RepeatMode.Reverse), label = "b3")
    val b4 by inf.animateFloat(0.85f, 0.25f, infiniteRepeatable(tween(380), RepeatMode.Reverse), label = "b4")
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(16.dp),
    ) {
        listOf(b1, b2, b3, b4).forEach { h ->
            Box(
                modifier = Modifier
                    .width(2.8.dp)
                    .fillMaxHeight(h)
                    .clip(RoundedCornerShape(99.dp))
                    .background(color),
            )
        }
    }
}

@Composable
private fun SlideIntro(data: WrappedData, sceneMs: Long, mode: IdMode) {
    val accent = when (mode) {
        IdMode.PROTOGEN -> Color(0xFF3DF2FF)
        IdMode.BEAST -> Color(0xFFFFB03D)
        IdMode.STANDARD -> Color(0xFF7DD3FC)
    }
    val secondary = when (mode) {
        IdMode.PROTOGEN -> Color(0xFFFF4FD8)
        IdMode.BEAST -> Color(0xFFFF6E52)
        IdMode.STANDARD -> Color(0xFFC4B5FD)
    }
    val inf = rememberInfiniteTransition(label = "intro_spin")
    val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "spin")
    val pulse by inf.animateFloat(0.92f, 1.08f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "pulse")

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(accent.copy(alpha = 0.14f))
                .border(1.dp, accent.copy(alpha = 0.36f), RoundedCornerShape(99.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.wrapped_intro_kicker).uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.6.sp,
                color = accent,
            )
        }
        Spacer(Modifier.height(26.dp))
        AnimatedContent(
            targetState = sceneMs < 1500L,
            transitionSpec = {
                (fadeIn(tween(420)) + scaleIn(spring(dampingRatio = Spring.DampingRatioLowBouncy), initialScale = 1.35f))
                    .togetherWith(fadeOut(tween(240)) + scaleOut(tween(240), targetScale = 0.78f))
            },
            label = "intro_phase",
        ) { showingEmblem ->
            if (showingEmblem) {
                Box(modifier = Modifier.size(174.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.28f), Color.Transparent)),
                            radius = size.minDimension * 0.52f * pulse,
                        )
                        rotate(spin) {
                            drawCircle(
                                brush = Brush.sweepGradient(listOf(accent, secondary, Color.Transparent, accent)),
                                radius = size.minDimension / 2f - 4.dp.toPx(),
                                style = Stroke(width = 2.6.dp.toPx()),
                            )
                        }
                        rotate(-spin * 0.65f) {
                            drawCircle(
                                brush = Brush.sweepGradient(listOf(Color.Transparent, secondary.copy(alpha = 0.5f), Color.Transparent)),
                                radius = size.minDimension / 2f - 16.dp.toPx(),
                                style = Stroke(width = 1.5.dp.toPx()),
                            )
                        }
                    }
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = "VisorLink",
                        modifier = Modifier.size(118.dp),
                    )
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = data.year.toString(),
                        style = TextStyle(
                            brush = Brush.linearGradient(listOf(Color.White, accent, secondary)),
                            fontSize = 108.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-5).sp,
                        ),
                    )
                    AnimatedVisibility(visible = sceneMs >= 2600L, enter = fadeIn(tween(600)) + slideInVertically { 28 }) {
                        Text(
                            text = stringResource(R.string.wrapped_intro_sub, data.profile.displayName.ifBlank { "User" }),
                            fontSize = 17.sp,
                            lineHeight = 23.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            color = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.padding(top = 14.dp, start = 12.dp, end = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlideRhythm(
    data: WrappedData,
    isTeaser: Boolean,
    showAct3: Boolean,
    showAct4: Boolean,
    showPeakBeacon: Boolean,
    haptics: WrappedHaptics,
    muted: Boolean,
) {
    val m = data.messaging
    TeaserToStage(
        isTeaser = isTeaser,
        teaser = {
            TeaserCenter(
                kicker = stringResource(R.string.wrapped_slide1_kicker),
                text = stringResource(R.string.wrapped_teaser1, data.profile.displayName.ifBlank { "User" }, data.year),
            )
        },
        stage = {
            val heroScale by animateFloatAsState(
                targetValue = if (showAct3) 0.72f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
                label = "hero_scale",
            )
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
                    .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
            ) {
                AnimatedVisibility(visible = showAct3, enter = fadeIn(tween(420))) {
                    Column(Modifier.padding(bottom = 6.dp)) {
                        Text(stringResource(R.string.wrapped_slide1_kicker).uppercase(), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp, color = Color(0xFF7DD3FC))
                        Text(stringResource(R.string.wrapped_slide1_title, data.profile.displayName.ifBlank { "User" }), fontSize = 23.sp, fontWeight = FontWeight.Black, color = Color.White)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = heroScale
                            scaleY = heroScale
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CountUpText(
                        target = (m.sentTotal + m.receivedTotal).toLong(),
                        fontSize = 68,
                        haptics = haptics,
                        muted = muted,
                    )
                    Text(stringResource(R.string.wrapped_total_messages), fontSize = 15.sp, color = Color.White.copy(0.84f))
                }

                AnimatedVisibility(visible = showAct3, enter = fadeIn(tween(480)) + slideInVertically { 28 }) {
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassMetricCard(
                            value = NumberFormat.getIntegerInstance().format(m.sentTotal),
                            label = stringResource(R.string.wrapped_sent),
                            icon = Icons.AutoMirrored.Filled.Send,
                            accent = Color(0xFF38BDF8),
                            modifier = Modifier.weight(1f),
                        )
                        val peakRange = m.peakHour?.let { h ->
                            val s = h.toString().padStart(2, '0')
                            val e = ((h + 1) % 24).toString().padStart(2, '0')
                            "$s:00–$e:00"
                        } ?: "—"
                        GlassMetricCard(
                            value = peakRange,
                            label = stringResource(R.string.wrapped_peak_hour),
                            icon = Icons.Default.Schedule,
                            accent = Color(0xFFA78BFA),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                AnimatedVisibility(visible = showAct4, enter = fadeIn(tween(520)) + slideInVertically { 28 }) {
                    val months = if (m.months.size == 12) m.months else List(12) { 0 }
                    val isEn = Locale.getDefault().language.equals("en", ignoreCase = true)
                    val labels = if (isEn) MONTH_SHORT_EN else MONTH_SHORT_RU
                    val peakName = m.peakMonth?.let { idx ->
                        DateFormatSymbols.getInstance(Locale.getDefault()).months.getOrNull(idx)
                    } ?: "—"

                    val waveProgress = remember { Animatable(0f) }
                    LaunchedEffect(Unit) {
                        waveProgress.animateTo(1f, tween(1350, easing = EaseOutCubic))
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0x9E080E1C))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                            .padding(14.dp),
                    ) {
                        Text(
                            text = "${stringResource(R.string.wrapped_peak_month)}: ${if (showPeakBeacon) peakName.replaceFirstChar { it.uppercase() } else "..."}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.92f),
                        )
                        Spacer(Modifier.height(10.dp))
                        Canvas(modifier = Modifier.fillMaxWidth().height(84.dp)) {
                            val w = size.width
                            val h = size.height
                            val maxVal = months.maxOrNull()?.coerceAtLeast(1) ?: 1
                            val pts = months.mapIndexed { i, v ->
                                Offset((i / 11f) * w, h - 10f - (v.toFloat() / maxVal) * (h - 20f))
                            }
                            val fullPath = Path().apply {
                                moveTo(pts[0].x, pts[0].y)
                                for (i in 0 until pts.lastIndex) {
                                    val cx = (pts[i].x + pts[i + 1].x) / 2f
                                    cubicTo(cx, pts[i].y, cx, pts[i + 1].y, pts[i + 1].x, pts[i + 1].y)
                                }
                            }
                            val areaPath = Path().apply {
                                addPath(fullPath)
                                lineTo(w, h)
                                lineTo(0f, h)
                                close()
                            }
                            drawPath(
                                areaPath,
                                brush = Brush.verticalGradient(listOf(Color(0xFF38BDF8).copy(alpha = 0.38f * waveProgress.value), Color.Transparent)),
                            )
                            val drawn = Path()
                            val pm = PathMeasure().apply { setPath(fullPath, false) }
                            val segLen = pm.length * waveProgress.value
                            pm.getSegment(0f, segLen, drawn, true)
                            drawPath(drawn, color = Color.White, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

                            // Светящаяся «комета» на острие рисуемой волны
                            if (waveProgress.value in 0.02f..0.98f) {
                                val tip = pm.getPosition(segLen)
                                drawCircle(Color(0xFF38BDF8).copy(alpha = 0.5f), radius = 9.dp.toPx(), center = tip)
                                drawCircle(Color.White, radius = 3.8.dp.toPx(), center = tip)
                            }

                            if (showPeakBeacon && m.peakMonth != null && m.peakMonth in pts.indices) {
                                val pt = pts[m.peakMonth]
                                drawCircle(Color(0xFF38BDF8).copy(alpha = 0.38f), radius = 13.dp.toPx(), center = pt)
                                drawCircle(Color.White, radius = 5.dp.toPx(), center = pt)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            labels.forEachIndexed { idx, lbl ->
                                val isPeak = showPeakBeacon && idx == m.peakMonth
                                Text(
                                    text = lbl,
                                    fontSize = 10.sp,
                                    fontWeight = if (isPeak) FontWeight.Black else FontWeight.Medium,
                                    color = if (isPeak) Color.White else Color.White.copy(alpha = 0.5f),
                                )
                            }
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun SlideInnerCircle(
    data: WrappedData,
    isTeaser: Boolean,
    showAct3: Boolean,
    showAct4: Boolean,
) {
    val m = data.messaging
    val top = m.topPeers.firstOrNull()
    val inf = rememberInfiniteTransition(label = "peer_halo")
    val haloScale by inf.animateFloat(0.95f, 1.38f, infiniteRepeatable(tween(1700, easing = EaseOutCubic)), label = "hs")
    val haloAlpha by inf.animateFloat(0.55f, 0f, infiniteRepeatable(tween(1700, easing = EaseOutCubic)), label = "ha")

    TeaserToStage(
        isTeaser = isTeaser,
        teaser = { TeaserCenter(stringResource(R.string.wrapped_slide2_kicker), stringResource(R.string.wrapped_teaser2)) },
        stage = {
            AnimatedContent(
                targetState = showAct3,
                transitionSpec = {
                    (fadeIn(tween(420)) + scaleIn(tween(460, easing = EaseOutCubic), initialScale = 0.94f))
                        .togetherWith(fadeOut(tween(240)))
                },
                label = "circle_phase",
            ) { showingPodium ->
                if (!showingPodium) {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (top != null) {
                            Box(contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.size(164.dp)) {
                                    drawCircle(
                                        color = Color(0xFF5EEAD4).copy(alpha = haloAlpha),
                                        radius = (size.minDimension * 0.36f) * haloScale,
                                        style = Stroke(width = 2.dp.toPx()),
                                    )
                                }
                                PeerAvatar(top, 116, highlight = true)
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(top.displayName.ifBlank { top.username }, fontSize = 32.sp, fontWeight = FontWeight.Black, color = Color.White)
                            Spacer(Modifier.height(4.dp))
                            Text(stringResource(R.string.wrapped_with_peer, top.count), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF5EEAD4))
                        } else {
                            Text(stringResource(R.string.wrapped_no_peers), fontSize = 16.sp, color = Color.White.copy(0.8f))
                        }
                    }
                } else {
                    val scrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
                            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
                    ) {
                        Text(stringResource(R.string.wrapped_slide2_kicker).uppercase(), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp, color = Color(0xFF5EEAD4))
                        Text(stringResource(R.string.wrapped_slide2_title), fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White)
                        Spacer(Modifier.height(14.dp))
                        if (top != null) {
                            val second = m.topPeers.getOrNull(1)
                            val third = m.topPeers.getOrNull(2)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                PodiumColumn(second, 2, 78, Modifier.weight(1f))
                                PodiumColumn(top, 1, 110, Modifier.weight(1.18f))
                                PodiumColumn(third, 3, 62, Modifier.weight(1f))
                            }
                        }
                        AnimatedVisibility(visible = showAct4, enter = fadeIn(tween(480)) + slideInVertically { 28 }) {
                            val mins = (m.voiceSeconds / 60).coerceAtLeast(if (m.voiceSeconds > 0) 1 else 0)
                            val hours = mins / 60
                            val rem = mins % 60
                            val voiceStr = if (hours > 0) "${hours}ч ${rem}м" else "${mins}м"
                            Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                GlassMetricCard(
                                    value = voiceStr,
                                    label = stringResource(R.string.wrapped_voice_minutes, m.voiceCount),
                                    icon = Icons.Default.Mic,
                                    accent = Color(0xFF5EEAD4),
                                    trailing = { LiveEqualizer(Color(0xFF5EEAD4)) },
                                    modifier = Modifier.weight(1f),
                                )
                                GlassMetricCard(
                                    value = NumberFormat.getIntegerInstance().format(m.mediaCount),
                                    label = stringResource(R.string.wrapped_media_sent),
                                    icon = Icons.Default.Image,
                                    accent = Color(0xFF38BDF8),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun PodiumColumn(peer: WrappedPeer?, rank: Int, barHeightDp: Int, modifier: Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (peer != null) {
            if (rank == 1) {
                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(18.dp))
                Spacer(Modifier.height(2.dp))
            }
            PeerAvatar(peer, if (rank == 1) 60 else 44, highlight = rank == 1)
            Spacer(Modifier.height(6.dp))
            Text(peer.displayName.ifBlank { peer.username }, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeightDp.dp)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 10.dp, bottomEnd = 10.dp))
                    .background(
                        if (rank == 1) Brush.verticalGradient(listOf(Color(0x702DD4BF), Color(0x1E38BDF8)))
                        else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.04f)))
                    )
                    .border(
                        1.dp,
                        Color.White.copy(alpha = if (rank == 1) 0.44f else 0.16f),
                        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 10.dp, bottomEnd = 10.dp),
                    )
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("#$rank", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text(NumberFormat.getIntegerInstance().format(peer.count), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(0.88f))
            }
        }
    }
}

@Composable
private fun PeerAvatar(peer: WrappedPeer, sizeDp: Int, highlight: Boolean = false) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(if (highlight) Color(0xFF0F766E) else Color.White.copy(alpha = 0.18f))
            .border(if (highlight) 2.5.dp else 1.5.dp, if (highlight) Color(0xFF5EEAD4) else Color.White.copy(alpha = 0.4f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (!peer.avatarUrl.isNullOrBlank()) {
            AsyncImage(model = peer.avatarUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Text(
                text = (peer.displayName.firstOrNull() ?: peer.username.firstOrNull() ?: '?').uppercaseChar().toString(),
                fontSize = (sizeDp * 0.36f).sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SlideEmotions(
    data: WrappedData,
    isTeaser: Boolean,
    showAct3: Boolean,
    showAct4: Boolean,
    haptics: WrappedHaptics,
    muted: Boolean,
) {
    val e = data.emotions
    TeaserToStage(
        isTeaser = isTeaser,
        teaser = { TeaserCenter(stringResource(R.string.wrapped_slide3_kicker), stringResource(R.string.wrapped_teaser3)) },
        stage = {
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
                    .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
            ) {
                AnimatedVisibility(visible = showAct3, enter = fadeIn(tween(420))) {
                    Column(Modifier.padding(bottom = 10.dp)) {
                        Text(stringResource(R.string.wrapped_slide3_kicker).uppercase(), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp, color = Color(0xFFF472B6))
                        Text(stringResource(R.string.wrapped_slide3_title), fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White)
                    }
                }

                if (e.topReactions.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        e.topReactions.forEach { r ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(Color(0xA6160A24))
                                    .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(99.dp))
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(r.emoji, fontSize = 20.sp)
                                Text(NumberFormat.getIntegerInstance().format(r.count), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = showAct3, enter = fadeIn(tween(480)) + scaleIn(initialScale = 0.88f)) {
                    Column(Modifier.padding(top = 14.dp)) {
                        CountUpText(target = e.stickerCount.toLong(), fontSize = 46, haptics = haptics, muted = muted)
                        Text(stringResource(R.string.wrapped_stickers_sent), fontSize = 14.sp, color = Color.White.copy(0.82f))
                    }
                }

                AnimatedVisibility(visible = showAct4, enter = fadeIn(tween(480)) + slideInVertically { 24 }) {
                    Column(Modifier.padding(top = 12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassMetricCard(NumberFormat.getIntegerInstance().format(e.reactionsGiven), stringResource(R.string.wrapped_reactions_given), modifier = Modifier.weight(1f))
                            GlassMetricCard(NumberFormat.getIntegerInstance().format(e.reactionsReceived), stringResource(R.string.wrapped_reactions_received), modifier = Modifier.weight(1f))
                        }

                        val stickers = e.topStickers.filter { !it.url.isNullOrBlank() || !it.previewUrl.isNullOrBlank() }.take(3)
                        if (stickers.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text(stringResource(R.string.wrapped_top_stickers), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(0.76f))
                            Spacer(Modifier.height(8.dp))
                            val rankColors = listOf(Color(0xFFFACC15), Color(0xFFCBD5E1), Color(0xFFF59E0B))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                stickers.forEachIndexed { idx, st ->
                                    val rCol = rankColors.getOrElse(idx) { Color.White }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(Color(0x940D1426))
                                            .border(1.dp, rCol.copy(alpha = 0.34f), RoundedCornerShape(18.dp))
                                            .padding(vertical = 10.dp, horizontal = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        VlSticker(
                                            url = st.url ?: st.previewUrl,
                                            format = st.format ?: "static",
                                            previewUrl = st.previewUrl,
                                            contentDescription = null,
                                            modifier = Modifier.size(60.dp),
                                        )
                                        Spacer(Modifier.height(5.dp))
                                        Text(
                                            text = "×${st.count}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Black,
                                            color = rCol,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun SlideSignal(
    data: WrappedData,
    isTeaser: Boolean,
    showAct3: Boolean,
    showAct4: Boolean,
    haptics: WrappedHaptics,
    muted: Boolean,
) {
    val s = data.signal
    val km = ((s.stepsTotal * 0.75) / 1000.0).let { if (it >= 10) it.roundToInt().toString() else String.format(Locale.US, "%.1f", it) }

    TeaserToStage(
        isTeaser = isTeaser,
        teaser = { TeaserCenter(stringResource(R.string.wrapped_slide4_kicker), stringResource(R.string.wrapped_teaser4)) },
        stage = {
            val streakScale by animateFloatAsState(
                targetValue = if (showAct3) 0.72f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
                label = "streak_scale",
            )
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
                    .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
            ) {
                AnimatedVisibility(visible = showAct3, enter = fadeIn(tween(420))) {
                    Column(Modifier.padding(bottom = 8.dp)) {
                        Text(stringResource(R.string.wrapped_slide4_kicker).uppercase(), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp, color = Color(0xFFFB923C))
                        Text(stringResource(R.string.wrapped_slide4_title), fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White)
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = streakScale
                            scaleY = streakScale
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = Color(0xFFFB923C), modifier = Modifier.size(46.dp))
                        CountUpText(
                            target = s.streakBest.toLong(),
                            fontSize = 68,
                            haptics = haptics,
                            muted = muted,
                            brush = Brush.verticalGradient(listOf(Color(0xFFFFF7ED), Color(0xFFFB923C))),
                        )
                    }
                    Text(stringResource(R.string.wrapped_best_streak), fontSize = 14.sp, color = Color.White.copy(0.82f))
                }
                AnimatedVisibility(visible = showAct3, enter = fadeIn(tween(480)) + slideInVertically { 24 }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0x940D1426))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                            .padding(14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.AutoMirrored.Filled.DirectionsWalk, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(20.dp))
                            Text(NumberFormat.getIntegerInstance().format(s.stepsTotal), fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White)
                        }
                        Text(stringResource(R.string.wrapped_steps_km, km), fontSize = 12.5.sp, color = Color.White.copy(0.78f))
                        Spacer(Modifier.height(10.dp))
                        val frac by animateFloatAsState(
                            targetValue = if (showAct4) (s.stepsTotal.toFloat() / 1_500_000f).coerceIn(0.14f, 1f) else 0.04f,
                            animationSpec = tween(1200, easing = EaseOutCubic),
                            label = "steps_bar",
                        )
                        Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(99.dp)).background(Color.White.copy(0.14f))) {
                            Box(
                                Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(frac)
                                    .background(Brush.horizontalGradient(listOf(Color(0xFFFBBF24), Color(0xFFFB7185)))),
                            )
                        }
                    }
                }
                AnimatedVisibility(visible = showAct4, enter = fadeIn(tween(480)) + slideInVertically { 24 }) {
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassMetricCard(NumberFormat.getIntegerInstance().format(s.bitsBalance), stringResource(R.string.wrapped_bits_balance), modifier = Modifier.weight(1f))
                        GlassMetricCard(s.achievementsCount.toString(), stringResource(R.string.wrapped_achievements), icon = Icons.Default.EmojiEvents, accent = Color(0xFFFACC15), modifier = Modifier.weight(1f))
                    }
                }
            }
        },
    )
}

@Composable
private fun SlideSocial(
    data: WrappedData,
    liveCard: IdCard?,
    person: IdCardPerson,
    emojis: String,
    isTeaser: Boolean,
    showAct3: Boolean,
    showAct4: Boolean,
) {
    val soc = data.social
    val resolvedCard = liveCard ?: soc.activeCard
    TeaserToStage(
        isTeaser = isTeaser,
        teaser = { TeaserCenter(stringResource(R.string.wrapped_slide5_kicker), stringResource(R.string.wrapped_teaser5)) },
        stage = {
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
                    .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.wrapped_slide5_kicker).uppercase(), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp, color = Color(0xFFA5B4FC))
                    Text(stringResource(R.string.wrapped_slide5_title), fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White)
                }
                Spacer(Modifier.height(14.dp))
                if (resolvedCard != null) {
                    VlIdCard(
                        card = resolvedCard,
                        person = person,
                        width = 290.dp,
                        emojis = emojis,
                        interactive = true,
                    )
                } else {
                    GlassMetricCard(stringResource(R.string.wrapped_default_skin), stringResource(R.string.wrapped_active_skin), modifier = Modifier.fillMaxWidth())
                }
                AnimatedVisibility(visible = showAct3, enter = fadeIn(tween(480)) + slideInVertically { 24 }) {
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassMetricCard(soc.giftsSent.toString(), stringResource(R.string.wrapped_gifts_sent), icon = Icons.Default.CardGiftcard, accent = Color(0xFFF472B6), modifier = Modifier.weight(1f))
                        GlassMetricCard(soc.giftsReceived.toString(), stringResource(R.string.wrapped_gifts_received), icon = Icons.Default.CardGiftcard, accent = Color(0xFF38BDF8), modifier = Modifier.weight(1f))
                    }
                }
                val group = data.messaging.topGroup
                AnimatedVisibility(visible = showAct4 && group != null, enter = fadeIn(tween(480)) + slideInVertically { 24 }) {
                    if (group != null) {
                        GlassMetricCard(group.name, "${stringResource(R.string.wrapped_top_group)} · ${group.count}", modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
                    }
                }
            }
        },
    )
}

@Composable
private fun SlideFinale(
    data: WrappedData,
    archetype: WrappedArchetype,
    activeMode: IdMode,
    sceneMs: Long,
    tilt: Offset,
    isPreview: Boolean,
    hasFrostGift: Boolean,
    sharing: Boolean,
    posterGraphicsLayer: GraphicsLayer,
    onShare: () -> Unit,
    onClaimFrost: () -> Unit,
) {
    val phase = when {
        sceneMs < 1900L -> 0
        sceneMs < 3900L -> 1
        else -> 2
    }
    val title = archetypeTitle(archetype)
    val desc = archetypeDesc(archetype)
    val km = ((data.signal.stepsTotal * 0.75) / 1000.0).let {
        if (it >= 10) it.roundToInt().toString() else String.format(Locale.US, "%.1f", it)
    }
    val topPeerName = data.messaging.topPeers.firstOrNull()?.displayName ?: "—"

    AnimatedContent(
        targetState = phase,
        transitionSpec = {
            (fadeIn(tween(480)) + scaleIn(tween(520, easing = EaseOutCubic), initialScale = 0.90f))
                .togetherWith(fadeOut(tween(260)))
        },
        label = "finale_phase",
    ) { curPhase ->
        when (curPhase) {
            0 -> TeaserCenter("VISORLINK ${data.year}", stringResource(R.string.wrapped_teaser6))
            1 -> Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.wrapped_your_archetype).uppercase(), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp, color = archetype.accent)
                Spacer(Modifier.height(12.dp))
                Text(title, fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, color = Color.White)
                Spacer(Modifier.height(14.dp))
                Text(desc, fontSize = 15.5.sp, lineHeight = 22.sp, textAlign = TextAlign.Center, color = Color.White.copy(0.86f))
            }
            else -> {
                val inf = rememberInfiniteTransition(label = "poster_shimmer")
                val shimmerX by inf.animateFloat(-0.6f, 1.6f, infiniteRepeatable(tween(3400, easing = LinearEasing)), label = "sx")

                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(scrollState, enabled = scrollState.maxValue > 0),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Внешняя 3D-обёртка реагирует на гироскоп; внутренняя записывается ровно для PNG-экспорта
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                if (!sharing) {
                                    rotationY = tilt.x * 8.5f
                                    rotationX = -tilt.y * 7.5f
                                    cameraDistance = 14f * density
                                }
                            },
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .drawWithContent {
                                    posterGraphicsLayer.record {
                                        this@drawWithContent.drawContent()
                                    }
                                    drawLayer(posterGraphicsLayer)
                                }
                                .clip(RoundedCornerShape(26.dp))
                                .background(Brush.linearGradient(listOf(archetype.gradTop, archetype.gradMid, archetype.gradBot)))
                                .border(
                                    1.2.dp,
                                    Brush.linearGradient(listOf(Color.White.copy(alpha = 0.38f), archetype.accent.copy(alpha = 0.48f))),
                                    RoundedCornerShape(26.dp),
                                ),
                        ) {
                            // Тонкий голографический блик поверх постера
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val x = shimmerX * size.width
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.10f), Color.Transparent),
                                        start = Offset(x - size.width * 0.28f, 0f),
                                        end = Offset(x + size.width * 0.28f, size.height),
                                    ),
                                )
                            }

                            Box(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                                Text(
                                    text = data.year.toString(),
                                    fontSize = 54.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White.copy(alpha = 0.14f),
                                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 24.dp),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        val badge = when (activeMode) {
                                            IdMode.PROTOGEN -> "QC // PROTOGEN"
                                            IdMode.BEAST -> "BEAST WRAPPED"
                                            IdMode.STANDARD -> "VISORLINK WRAPPED"
                                        }
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(Color.White.copy(alpha = 0.18f))
                                                .padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Image(painter = painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text(text = badge, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                        }
                                        Text("@${data.profile.username.ifBlank { "visorlink" }}", fontSize = 12.sp, color = Color.White.copy(0.84f))
                                    }
                                    Column {
                                        Text(stringResource(R.string.wrapped_your_archetype), fontSize = 11.5.sp, color = Color.White.copy(0.75f))
                                        Text(title, fontSize = 25.sp, fontWeight = FontWeight.Black, color = Color.White)
                                        Text(desc, fontSize = 12.5.sp, lineHeight = 17.sp, color = Color.White.copy(0.86f))
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PosterCell(NumberFormat.getIntegerInstance().format(data.messaging.sentTotal), stringResource(R.string.wrapped_sent), Modifier.weight(1f))
                                        PosterCell(data.signal.streakBest.toString(), stringResource(R.string.wrapped_best_streak), Modifier.weight(1f))
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PosterCell("$km km", stringResource(R.string.wrapped_steps_label), Modifier.weight(1f))
                                        PosterCell(topPeerName, stringResource(R.string.wrapped_top_peer), Modifier.weight(1f))
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(data.profile.displayName.ifBlank { "User" }, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(0.76f))
                                        Text("visorlink.org · ${data.year}", fontSize = 11.sp, color = Color.White.copy(0.72f))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Button(
                        onClick = onShare,
                        enabled = !sharing,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0F172A)),
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.wrapped_share), fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                    }

                    if (hasFrostGift) {
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onClaimFrost,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A5C94), contentColor = Color(0xFFF0F9FF)),
                        ) {
                            Icon(Icons.Default.CardGiftcard, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.wrapped_claim_frost_btn), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    if (isPreview) {
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.wrapped_preview_note), fontSize = 11.sp, color = Color.White.copy(0.58f), textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun PosterCell(value: String, label: String, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(Color.Black.copy(alpha = 0.30f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(13.dp))
            .padding(10.dp),
    ) {
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, fontSize = 11.sp, color = Color.White.copy(0.74f), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun resolveLinkExpr(step: Int, sceneMs: Long, mode: IdMode): VlLedExpression = when (step) {
    0 -> if (sceneMs < 1500L) VlLedExpression.SCAN else VlLedExpression.PARTY
    1 -> if (sceneMs < 1900L) VlLedExpression.SCAN else VlLedExpression.WIDE
    2 -> VlLedExpression.HEART
    3 -> if (mode == IdMode.BEAST) VlLedExpression.CAT else VlLedExpression.HAPPY
    4 -> VlLedExpression.COOL
    5 -> if (mode == IdMode.PROTOGEN) VlLedExpression.GLITCH else VlLedExpression.HAPPY
    else -> VlLedExpression.PARTY
}

@Composable
private fun linkLineFor(step: Int, mode: IdMode): String {
    val res = if (mode == IdMode.PROTOGEN) {
        when (step) {
            0 -> R.string.wrapped_link_proto_s0
            1 -> R.string.wrapped_link_proto_s1
            2 -> R.string.wrapped_link_proto_s2
            3 -> R.string.wrapped_link_proto_s3
            4 -> R.string.wrapped_link_proto_s4
            5 -> R.string.wrapped_link_proto_s5
            else -> R.string.wrapped_link_proto_s6
        }
    } else {
        when (step) {
            0 -> R.string.wrapped_link_beast_s0
            1 -> R.string.wrapped_link_beast_s1
            2 -> R.string.wrapped_link_beast_s2
            3 -> R.string.wrapped_link_beast_s3
            4 -> R.string.wrapped_link_beast_s4
            5 -> R.string.wrapped_link_beast_s5
            else -> R.string.wrapped_link_beast_s6
        }
    }
    return stringResource(res)
}

@Composable
private fun archetypeTitle(a: WrappedArchetype): String = stringResource(
    when (a) {
        WrappedArchetype.NIGHT_OWL -> R.string.wrapped_arch_night_owl_title
        WrappedArchetype.EARLY_BIRD -> R.string.wrapped_arch_early_bird_title
        WrappedArchetype.VOICE_MASTER -> R.string.wrapped_arch_voice_master_title
        WrappedArchetype.SIGNAL_ENGINE -> R.string.wrapped_arch_signal_engine_title
        WrappedArchetype.EMOTION_COLLECTOR -> R.string.wrapped_arch_emotion_collector_title
        WrappedArchetype.LINK_ARCHITECT -> R.string.wrapped_arch_link_architect_title
    },
)

@Composable
private fun archetypeDesc(a: WrappedArchetype): String = stringResource(
    when (a) {
        WrappedArchetype.NIGHT_OWL -> R.string.wrapped_arch_night_owl_desc
        WrappedArchetype.EARLY_BIRD -> R.string.wrapped_arch_early_bird_desc
        WrappedArchetype.VOICE_MASTER -> R.string.wrapped_arch_voice_master_desc
        WrappedArchetype.SIGNAL_ENGINE -> R.string.wrapped_arch_signal_engine_desc
        WrappedArchetype.EMOTION_COLLECTOR -> R.string.wrapped_arch_emotion_collector_desc
        WrappedArchetype.LINK_ARCHITECT -> R.string.wrapped_arch_link_architect_desc
    },
)
