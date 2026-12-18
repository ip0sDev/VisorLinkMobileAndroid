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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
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
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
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
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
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
import org.visorlink.app.ui.components.liquidJelly
import org.visorlink.app.ui.components.rememberLiquidJellyState
import org.visorlink.app.ui.components.rubberBand
import org.visorlink.app.ui.idcard.FrostGiftReveal
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.utils.MaskModeManager
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val SLIDE_DURATIONS = longArrayOf(6000L, 11000L, 12200L, 10200L, 10200L, 9400L, 10000L)
private const val TOTAL_SLIDES = 7
private val WATERMARKS = listOf("2026", "PULSE", "#1", "VIBE", "SIGNAL", "STYLE", "2026")

/**
 * Полноэкранная кинематографичная презентация VisorLink Wrapped 2026 для Android:
 * - Аппаратный HDR (COLOR_MODE_HDR + Extended-sRGB) и Wide Color Gamut на поддерживаемых дисплеях.
 * - Матовое стекло на базе Haze (hazeSource/hazeBlur) и GPU AGSL-аврора с реакцией на касания и гироскоп.
 * - Потоковый стерео-саундтрек + композиционная хаптик-хореография.
 * - Тактильные мини-интерактивы (скраббер волны месяцев, стирание инея #1, фонтаны эмодзи/огня, 3D-постер).
 * - Безоверлапная 3-зонная адаптивная вёрстка без Material 3 IconButton.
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
    val burstController = rememberWrappedBurstController()
    val hazeState = remember { HazeState() }
    val blurReady = rememberWrappedBlurReady()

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
    var widgetInteracting by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    var frostAvailable by remember { mutableStateOf(false) }
    var frostClaimed by remember { mutableStateOf(false) }
    var showFrostReveal by remember { mutableStateOf(false) }
    var booped by remember { mutableStateOf(false) }

    // Интерактивная световая рябь для AGSL-шейдера
    var touchPoint by remember { mutableStateOf(Offset.Zero) }
    val touchEnergy = remember { Animatable(0f) }

    val dragOffsetY = remember { Animatable(0f) }
    val lensFlashAlpha = remember { Animatable(0f) }
    val mutedState = rememberUpdatedState(muted)

    fun pulseShaderRipple(at: Offset) {
        touchPoint = at
        scope.launch {
            touchEnergy.snapTo(1f)
            touchEnergy.animateTo(0f, tween(760, easing = EaseOutCubic))
        }
    }

    DisposableEffect(Unit) {
        onDispose { WrappedSoundEngine.stopAll() }
    }

    val slideDuration = SLIDE_DURATIONS[step.coerceIn(0, TOTAL_SLIDES - 1)]
    val isFinalCompleted = step == TOTAL_SLIDES - 1 && sceneMs >= slideDuration
    val isClockPaused = paused || holding || widgetInteracting || sharing || showFrostReveal || isFinalCompleted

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

    // Потоковый аналоговый стерео-саундтрек
    LaunchedEffect(step, muted, reduceMotion) {
        if (muted || reduceMotion) {
            WrappedSoundEngine.stopMusicBed()
        } else {
            WrappedSoundEngine.playSlidePad(step, muted = false)
        }
    }

    // Аудио-визуально-тактическая партитура каждой главы (без перезапуска на каждом кадре)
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

            if (!riserFired && ms >= riserMs && ms < impactMs) {
                riserFired = true
                WrappedSoundEngine.playRiser(isMuted)
                haptics.performRiserBuildUp()
            }

            if (!boomFired && ms >= impactMs) {
                boomFired = true
                WrappedSoundEngine.playImpact(isMuted)
                if (curStep == 2) haptics.performHeartbeat() else haptics.performRevealImpact()
                scope.launch {
                    lensFlashAlpha.snapTo(0.32f)
                    lensFlashAlpha.animateTo(0f, tween(680, easing = EaseOutCubic))
                }
            }

            if (curStep in 1..5 && curStep != 2 && !act3Fired && ms >= 4200L) {
                act3Fired = true
                haptics.performActPop()
                WrappedSoundEngine.playActChime(high = false, muted = isMuted)
            }
            if (curStep in 1..5 && curStep != 2 && !act4Fired && ms >= 6000L) {
                act4Fired = true
                haptics.performActPop()
                WrappedSoundEngine.playActChime(high = true, muted = isMuted)
            }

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
        widgetInteracting = false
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
    val palette = remember(activeMode, step) { wrappedPaletteFor(activeMode, step) }
    val dragY = dragOffsetY.value
    val dragCornerDp = (dragY / 7f).coerceIn(0f, 30f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        // Активируем edge-to-edge прозрачные системные бары и аппаратный HDR для окна диалога
        val hdr = rememberWrappedHdrState()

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
                // Свайп влево/вправо для смены глав и свайп вниз с резиновым сопротивлением для закрытия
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
                            if (change.isConsumed || widgetInteracting) return@detectDragGestures
                            totalDx += dragAmount.x
                            totalDy += dragAmount.y
                            if (pullingDown || (totalDy > 18f && abs(totalDy) > abs(totalDx) * 1.15f)) {
                                change.consume()
                                pullingDown = true
                                holding = true
                                val damped = rubberBand(totalDy.coerceAtLeast(0f), softLimit = 180f, maxOverflow = 160f)
                                scope.launch { dragOffsetY.snapTo(damped) }
                                val nowCrossed = totalDy > 195f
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
                        onPress = { pos ->
                            pulseShaderRipple(pos)
                            val holdJob = scope.launch {
                                delay(180L)
                                if (!widgetInteracting) {
                                    holding = true
                                    haptics.performHoldPause()
                                }
                            }
                            try {
                                tryAwaitRelease()
                            } finally {
                                holdJob.cancel()
                                holding = false
                            }
                        },
                        onTap = { offset ->
                            if (widgetInteracting) return@detectTapGestures
                            if (step == TOTAL_SLIDES - 1 && sceneMs >= 3900L) return@detectTapGestures
                            val w = size.width.toFloat()
                            when {
                                offset.x < w * 0.28f -> goToSlide(step - 1, fromUser = true)
                                offset.x > w * 0.72f -> goToSlide(step + 1, fromUser = true)
                                else -> {
                                    val impactMs = if (step == 0) 1500L else 1900L
                                    if (sceneMs < impactMs) {
                                        haptics.performClick()
                                        sceneMs = impactMs
                                    } else if (step == 0) {
                                        haptics.performActPop()
                                        WrappedSoundEngine.playPopChord(step, mutedState.value)
                                        burstController.launchSparks(offset, listOf(palette.a, palette.b, Color.White), 14)
                                    } else {
                                        goToSlide(step + 1, fromUser = true)
                                    }
                                }
                            }
                        },
                    )
                },
        ) {
            // ── СЛОЙ 0 (Haze Source): AGSL-аврора, HDR-частицы, водяной знак и вспышка ──
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(hazeState),
            ) {
                WrappedBackdropCanvas(
                    step = step,
                    sceneMs = sceneMs,
                    paused = isClockPaused,
                    mode = activeMode,
                    tilt = deviceTilt,
                    hdr = hdr,
                    touchPoint = touchPoint,
                    touchEnergy = touchEnergy.value,
                )

                // Контрастная виньетка сверху и снизу
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            wrappedVerticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.50f),
                                0.22f to Color.Transparent,
                                0.76f to Color.Transparent,
                                1.0f to Color.Black.copy(alpha = 0.64f),
                            )
                        ),
                )

                // Фоновый гигантский watermark с параллаксом
                val wm = if (step == 0 || step == 6) data.year.toString() else WATERMARKS[step]
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = deviceTilt.x * 20f
                            translationY = deviceTilt.y * 16f
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = wm,
                        fontSize = 112.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-5).sp,
                        color = Color.White.copy(alpha = 0.044f),
                        maxLines = 1,
                    )
                }

                // Угловые HUD-прицелы в режиме Protogen
                if (activeMode == IdMode.PROTOGEN) {
                    val hdrCyan = Color(0xFF3DF2FF).hdrBoost(hdr, 1.45f)
                    Canvas(modifier = Modifier.fillMaxSize().systemBarsPadding().padding(10.dp)) {
                        val corner = 20.dp.toPx()
                        val stroke = 1.6.dp.toPx()
                        val c = hdrCyan.copy(alpha = 0.48f)
                        drawLine(c, Offset(0f, 0f), Offset(corner, 0f), stroke)
                        drawLine(c, Offset(0f, 0f), Offset(0f, corner), stroke)
                        drawLine(c, Offset(size.width, size.height), Offset(size.width - corner, size.height), stroke)
                        drawLine(c, Offset(size.width, size.height), Offset(size.width, size.height - corner), stroke)
                    }
                }

                // HDR Lens Flash на кульминации
                if (lensFlashAlpha.value > 0.005f) {
                    val flashWhite = Color.White.hdrBoost(hdr, 1.8f)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                wrappedRadialGradient(
                                    listOf(
                                        flashWhite.copy(alpha = lensFlashAlpha.value),
                                        palette.a.hdrBoost(hdr, 1.5f).copy(alpha = lensFlashAlpha.value * 0.35f),
                                        Color.Transparent,
                                    )
                                )
                            ),
                    )
                }
            }

            // ── СЛОЙ 1: Безоверлапная 3-зонная вёрстка (Шапка / Сцена / Капсула Линка) ──
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            ) {
                // ── ЗОНА 1: Верхняя панель сторис (строго без наложений) ──
                WrappedTopChrome(
                    step = step,
                    sceneMs = sceneMs,
                    slideDuration = slideDuration,
                    year = data.year,
                    activeMode = activeMode,
                    muted = muted,
                    paused = paused,
                    isFinalCompleted = isFinalCompleted,
                    chromeAlpha = chromeAlpha,
                    hazeState = hazeState,
                    blurReady = blurReady,
                    hdr = hdr,
                    accent = palette.a,
                    onSelectSlide = { goToSlide(it, fromUser = true) },
                    onToggleMute = {
                        haptics.performClick()
                        val nextMuted = !muted
                        muted = nextMuted
                        if (nextMuted) WrappedSoundEngine.stopAll()
                    },
                    onTogglePause = {
                        haptics.performClick()
                        paused = !paused
                    },
                    onClose = {
                        haptics.performClick()
                        onDismiss()
                    },
                )

                // ── ЗОНА 2: Адаптивная сцена главы ──
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val compact = maxHeight < 560.dp
                    val stageMaxWidth = maxWidth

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
                            0 -> ChapterIntro(
                                data = data,
                                sceneMs = sceneMs,
                                mode = activeMode,
                                hdr = hdr,
                                compact = compact,
                            )
                            1 -> ChapterRhythm(
                                data = data,
                                isTeaser = isTeaser,
                                showAct3 = showAct3,
                                showAct4 = showAct4,
                                showPeakBeacon = showPeakBeacon,
                                hazeState = hazeState,
                                blurReady = blurReady,
                                hdr = hdr,
                                accent = palette.a,
                                compact = compact,
                                haptics = haptics,
                                muted = muted,
                                onInteractingChanged = { widgetInteracting = it },
                            )
                            2 -> ChapterInnerCircle(
                                data = data,
                                sceneMs = sceneMs,
                                isTeaser = isTeaser,
                                hazeState = hazeState,
                                blurReady = blurReady,
                                hdr = hdr,
                                accent = palette.a,
                                compact = compact,
                                haptics = haptics,
                                muted = muted,
                                onInteractingChanged = { widgetInteracting = it },
                            )
                            3 -> ChapterEmotions(
                                data = data,
                                isTeaser = isTeaser,
                                showAct3 = showAct3,
                                showAct4 = showAct4,
                                hazeState = hazeState,
                                blurReady = blurReady,
                                hdr = hdr,
                                accent = palette.a,
                                compact = compact,
                                haptics = haptics,
                                muted = muted,
                                burstController = burstController,
                                onPulseRipple = ::pulseShaderRipple,
                            )
                            4 -> ChapterSignal(
                                data = data,
                                isTeaser = isTeaser,
                                showAct3 = showAct3,
                                showAct4 = showAct4,
                                hazeState = hazeState,
                                blurReady = blurReady,
                                hdr = hdr,
                                accent = palette.a,
                                compact = compact,
                                haptics = haptics,
                                muted = muted,
                                burstController = burstController,
                                onPulseRipple = ::pulseShaderRipple,
                            )
                            5 -> ChapterSocial(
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
                                hazeState = hazeState,
                                blurReady = blurReady,
                                hdr = hdr,
                                accent = palette.a,
                                compact = compact,
                                maxStageWidth = stageMaxWidth,
                            )
                            6 -> ChapterFinale(
                                data = data,
                                archetype = archetype,
                                activeMode = activeMode,
                                sceneMs = sceneMs,
                                tilt = deviceTilt,
                                isPreview = isPreview,
                                hasFrostGift = hasFrostGift,
                                sharing = sharing,
                                compact = compact,
                                hazeState = hazeState,
                                blurReady = blurReady,
                                hdr = hdr,
                                haptics = haptics,
                                posterGraphicsLayer = posterGraphicsLayer,
                                onInteractingChanged = { widgetInteracting = it },
                                onShare = {
                                    if (sharing) return@ChapterFinale
                                    haptics.performClick()
                                    sharing = true
                                    scope.launch {
                                        try {
                                            val img = posterGraphicsLayer.toImageBitmap().asAndroidBitmap()
                                            val file = withContext(Dispatchers.IO) {
                                                val safeBmp = if (img.config == Bitmap.Config.HARDWARE) {
                                                    img.copy(Bitmap.Config.ARGB_8888, false) ?: img
                                                } else {
                                                    img
                                                }
                                                val dir = File(context.cacheDir, "wrapped").apply { mkdirs() }
                                                val out = File(dir, "visorlink-wrapped-${data.year}.png")
                                                FileOutputStream(out).use { fos ->
                                                    safeBmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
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

                // ── ЗОНА 3: Плавающая матовая капсула Линка (PROTOGEN / BEAST) ──
                if (isSpecialMode) {
                    val linkColor = if (activeMode == IdMode.BEAST) Color(0xFFFFB03D) else Color(0xFF3DF2FF)
                    val expr = resolveLinkExpr(step, sceneMs, activeMode)
                    val line = when {
                        booped -> stringResource(R.string.wrapped_link_boop)
                        step == 6 && hasFrostGift -> stringResource(R.string.wrapped_link_frost_ready)
                        else -> linkLineFor(step, activeMode)
                    }
                    var linkCenter by remember { mutableStateOf(Offset.Zero) }
                    val compactDock = step == 6 && sceneMs >= 3900L

                    WrappedGlassCard(
                        hazeState = hazeState,
                        blurReady = blurReady,
                        hdr = hdr,
                        accent = linkColor,
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = if (compactDock) 7.dp else 9.dp),
                        onClick = {
                            haptics.performBoop()
                            WrappedSoundEngine.playLinkBoop(muted)
                            burstController.launchSparks(linkCenter, listOf(linkColor, Color.White), 14)
                            pulseShaderRipple(linkCenter)
                            booped = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(chromeAlpha)
                            .padding(top = 4.dp)
                            .onGloballyPositioned { coords ->
                                val pos = coords.positionInRoot()
                                linkCenter = Offset(pos.x + coords.size.width / 2f, pos.y + coords.size.height / 2f)
                            },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF030509))
                                    .border(1.dp, linkColor.hdrBoost(hdr, 1.4f).copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 7.dp, vertical = 5.dp),
                            ) {
                                VlLedFace(
                                    expression = expr,
                                    controller = linkFaceController,
                                    dot = if (compactDock) 1.5.dp else 1.8.dp,
                                    gap = 0.6.dp,
                                    color = linkColor.hdrBoost(hdr, 1.45f),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (activeMode == IdMode.PROTOGEN) "// LINK_UNIT" else "LINK",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.1.sp,
                                    color = linkColor.hdrBoost(hdr, 1.35f),
                                    fontFamily = if (activeMode == IdMode.PROTOGEN) FontFamily.Monospace else FontFamily.Default,
                                    maxLines = 1,
                                )
                                Text(
                                    text = line,
                                    fontSize = 12.sp,
                                    lineHeight = 15.5.sp,
                                    color = Color.White.copy(alpha = 0.92f),
                                    maxLines = if (compactDock) 1 else 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // ── СЛОЙ 2: Физика фонтанов эмодзи и HDR-искр поверх всей сцены ──
            EmojiSparkBurstLayer(controller = burstController, hdr = hdr)

            // ── СЛОЙ 3: Подарочное раскрытие новогодней ID-карты VL Frost ──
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

// ── ЗОНА 1: Верхняя панель сторис ────────────────────────────────────────────────────────────

@Composable
private fun WrappedTopChrome(
    step: Int,
    sceneMs: Long,
    slideDuration: Long,
    year: Int,
    activeMode: IdMode,
    muted: Boolean,
    paused: Boolean,
    isFinalCompleted: Boolean,
    chromeAlpha: Float,
    hazeState: HazeState,
    blurReady: Boolean,
    hdr: WrappedHdrState,
    accent: Color,
    onSelectSlide: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onTogglePause: () -> Unit,
    onClose: () -> Unit,
) {
    val hdrWhite = Color.White.hdrBoost(hdr, 1.55f)
    Column(modifier = Modifier.fillMaxWidth().alpha(chromeAlpha)) {
        // Деликатная ручка свайпа вниз
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 8.dp)
                .width(36.dp)
                .height(3.5.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(Color.White.copy(alpha = 0.42f)),
        )

        // 7-сегментный HDR прогресс-бар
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
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color.White.copy(alpha = 0.22f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectSlide(idx) },
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fill)
                            .background(if (idx == step) hdrWhite else Color.White.copy(alpha = 0.9f)),
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Заголовок слева (weight = 1f) + три чётких 36dp кнопки справа (никогда не наезжают!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val brandText = when (activeMode) {
                IdMode.PROTOGEN -> "// VISOR.SYS · $year"
                IdMode.BEAST -> "VISORLINK BEAST · $year"
                IdMode.STANDARD -> "VISORLINK · $year"
            }
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text = brandText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    fontFamily = if (activeMode == IdMode.PROTOGEN) FontFamily.Monospace else FontFamily.Default,
                    color = Color.White.copy(alpha = 0.94f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (hdr.isHdrActive) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accent.copy(alpha = 0.22f))
                            .border(0.8.dp, accent.hdrBoost(hdr, 1.55f).copy(alpha = 0.72f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 5.dp, vertical = 1.5.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.wrapped_hdr_badge),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = Color.White.hdrBoost(hdr, 1.4f),
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                WrappedCircleControl(
                    icon = if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    hazeState = hazeState,
                    blurReady = blurReady,
                    hdr = hdr,
                    accent = accent,
                    onClick = onToggleMute,
                )
                if (!isFinalCompleted) {
                    WrappedCircleControl(
                        icon = if (paused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = null,
                        hazeState = hazeState,
                        blurReady = blurReady,
                        hdr = hdr,
                        accent = accent,
                        onClick = onTogglePause,
                    )
                }
                WrappedCircleControl(
                    icon = Icons.Default.Close,
                    contentDescription = stringResource(R.string.action_close),
                    hazeState = hazeState,
                    blurReady = blurReady,
                    hdr = hdr,
                    accent = accent,
                    onClick = onClose,
                )
            }
        }
    }
}

// ── Вспомогательные компоненты сцен ──────────────────────────────────────────────────────────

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
                .togetherWith(fadeOut(tween(240)) + slideOutVertically(tween(260)) { -34 })
        },
        label = "teaser_to_stage",
    ) { showingTeaser ->
        if (showingTeaser) teaser() else stage()
    }
}

@Composable
private fun TeaserCenter(kicker: String, text: String, accent: Color, hdr: WrappedHdrState) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(accent.copy(alpha = 0.14f))
                .border(1.dp, accent.hdrBoost(hdr, 1.4f).copy(alpha = 0.45f), RoundedCornerShape(99.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Text(
                text = kicker.uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.6.sp,
                color = Color.White.copy(alpha = 0.92f),
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = text,
            fontSize = 29.sp,
            lineHeight = 35.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.8).sp,
            textAlign = TextAlign.Center,
            color = Color.White,
        )
    }
}

@Composable
private fun CountUpText(
    target: Long,
    durationMs: Int = 1400,
    fontSize: Int = 62,
    haptics: WrappedHaptics? = null,
    muted: Boolean = true,
    brush: Brush = wrappedVerticalGradient(listOf(Color.White, Color.White.copy(alpha = 0.78f))),
) {
    val reduceMotion = VlTheme.tokens.reduceMotion
    val mutedState = rememberUpdatedState(muted)
    val anim = remember(target) { Animatable(if (reduceMotion) target.toFloat() else 0f) }
    val focusProgress = remember(target) { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(target, reduceMotion) {
        if (reduceMotion || target <= 0L) {
            anim.snapTo(target.toFloat())
            focusProgress.snapTo(1f)
            return@LaunchedEffect
        }
        anim.snapTo(0f)
        focusProgress.snapTo(0f)
        launch { focusProgress.animateTo(1f, tween(520, easing = EaseOutCubic)) }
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
        modifier = Modifier.cinematicFocusPull(focusProgress.value, reduceMotion),
        style = TextStyle(
            brush = brush,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-2.4).sp,
        ),
        maxLines = 1,
    )
}

@Composable
private fun FrostedMetricTile(
    value: String,
    label: String,
    hazeState: HazeState,
    blurReady: Boolean,
    hdr: WrappedHdrState,
    icon: ImageVector? = null,
    accent: Color = Color(0xFF38BDF8),
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    WrappedGlassCard(
        hazeState = hazeState,
        blurReady = blurReady,
        hdr = hdr,
        accent = accent,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 11.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = value,
                    fontSize = 19.5.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (trailing != null) {
                    Spacer(Modifier.width(6.dp))
                    trailing()
                }
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = accent.hdrBoost(hdr, 1.35f), modifier = Modifier.size(13.dp))
                }
                Text(
                    text = label,
                    fontSize = 11.5.sp,
                    color = Color.White.copy(alpha = 0.74f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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
        modifier = Modifier.height(15.dp),
    ) {
        listOf(b1, b2, b3, b4).forEach { h ->
            Box(
                modifier = Modifier
                    .width(2.6.dp)
                    .fillMaxHeight(h)
                    .clip(RoundedCornerShape(99.dp))
                    .background(color),
            )
        }
    }
}

// ── ГЛАВА 0: Интро ───────────────────────────────────────────────────────────────────────────

@Composable
private fun ChapterIntro(
    data: WrappedData,
    sceneMs: Long,
    mode: IdMode,
    hdr: WrappedHdrState,
    compact: Boolean,
) {
    val reduceMotion = VlTheme.tokens.reduceMotion
    val pal = wrappedPaletteFor(mode, 0)
    val accent = pal.a.hdrBoost(hdr, 1.48f)
    val secondary = pal.b.hdrBoost(hdr, 1.45f)

    val inf = rememberInfiniteTransition(label = "intro_spin")
    val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(13000, easing = LinearEasing)), label = "spin")
    val pulse by inf.animateFloat(0.92f, 1.08f, infiniteRepeatable(tween(1750), RepeatMode.Reverse), label = "pulse")

    val yearFocus by animateFloatAsState(
        targetValue = if (sceneMs >= 1500L) 1f else 0f,
        animationSpec = tween(560, easing = EaseOutCubic),
        label = "year_focus",
    )

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(pal.a.copy(alpha = 0.14f))
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(99.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.wrapped_intro_kicker).uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.6.sp,
                color = accent,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(if (compact) 20.dp else 28.dp))
        AnimatedContent(
            targetState = sceneMs < 1500L,
            transitionSpec = {
                (fadeIn(tween(420)) + scaleIn(spring(dampingRatio = Spring.DampingRatioLowBouncy), initialScale = 1.3f))
                    .togetherWith(fadeOut(tween(220)) + scaleOut(tween(220), targetScale = 0.78f))
            },
            label = "intro_phase",
        ) { showingEmblem ->
            if (showingEmblem) {
                Box(modifier = Modifier.size(if (compact) 152.dp else 182.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = wrappedRadialGradient(listOf(accent.copy(alpha = 0.34f), Color.Transparent)),
                            radius = size.minDimension * 0.54f * pulse,
                        )
                        rotate(spin) {
                            drawCircle(
                                brush = wrappedSweepGradient(listOf(accent, secondary, Color.Transparent, accent)),
                                radius = size.minDimension / 2f - 4.dp.toPx(),
                                style = Stroke(width = 2.8.dp.toPx()),
                            )
                        }
                        rotate(-spin * 0.65f) {
                            drawCircle(
                                brush = wrappedSweepGradient(listOf(Color.Transparent, secondary.copy(alpha = 0.55f), Color.Transparent)),
                                radius = size.minDimension / 2f - 16.dp.toPx(),
                                style = Stroke(width = 1.6.dp.toPx()),
                            )
                        }
                    }
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = "VisorLink",
                        modifier = Modifier.size(if (compact) 104.dp else 120.dp),
                    )
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = data.year.toString(),
                        modifier = Modifier.cinematicFocusPull(yearFocus, reduceMotion),
                        style = TextStyle(
                            brush = wrappedLinearGradient(listOf(Color.White.hdrBoost(hdr, 1.55f), accent, secondary)),
                            fontSize = if (compact) 88.sp else 108.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-5).sp,
                        ),
                        maxLines = 1,
                    )
                    AnimatedVisibility(visible = sceneMs >= 2500L, enter = fadeIn(tween(600)) + slideInVertically { 28 }) {
                        Text(
                            text = stringResource(R.string.wrapped_intro_sub, data.profile.displayName.ifBlank { "User" }),
                            fontSize = 16.5.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            color = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.padding(top = 12.dp, start = 12.dp, end = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

// ── ГЛАВА 1: Ритм года + интерактивный скраббер 12 месяцев ───────────────────────────────────

@Composable
private fun ChapterRhythm(
    data: WrappedData,
    isTeaser: Boolean,
    showAct3: Boolean,
    showAct4: Boolean,
    showPeakBeacon: Boolean,
    hazeState: HazeState,
    blurReady: Boolean,
    hdr: WrappedHdrState,
    accent: Color,
    compact: Boolean,
    haptics: WrappedHaptics,
    muted: Boolean,
    onInteractingChanged: (Boolean) -> Unit,
) {
    val m = data.messaging
    TeaserToStage(
        isTeaser = isTeaser,
        teaser = {
            TeaserCenter(
                kicker = stringResource(R.string.wrapped_slide1_kicker),
                text = stringResource(R.string.wrapped_teaser1, data.profile.displayName.ifBlank { "User" }, data.year),
                accent = accent,
                hdr = hdr,
            )
        },
        stage = {
            val heroScale by animateFloatAsState(
                targetValue = if (showAct3) 0.76f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
                label = "hero_scale",
            )
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
                    .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedVisibility(visible = showAct3, enter = fadeIn(tween(420))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                        Text(
                            text = stringResource(R.string.wrapped_slide1_kicker).uppercase(),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.4.sp,
                            color = accent.hdrBoost(hdr, 1.35f),
                        )
                        Text(
                            text = stringResource(R.string.wrapped_slide1_title, data.profile.displayName.ifBlank { "User" }),
                            fontSize = if (compact) 20.sp else 23.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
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
                        fontSize = if (compact) 56 else 68,
                        haptics = haptics,
                        muted = muted,
                        brush = wrappedVerticalGradient(listOf(Color.White.hdrBoost(hdr, 1.45f), accent.copy(alpha = 0.85f))),
                    )
                    Text(
                        text = stringResource(R.string.wrapped_total_messages),
                        fontSize = 14.sp,
                        color = Color.White.copy(0.84f),
                        textAlign = TextAlign.Center,
                    )
                }

                AnimatedVisibility(visible = showAct3, enter = fadeIn(tween(480)) + slideInVertically { 28 }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FrostedMetricTile(
                            value = NumberFormat.getIntegerInstance().format(m.sentTotal),
                            label = stringResource(R.string.wrapped_sent),
                            hazeState = hazeState,
                            blurReady = blurReady,
                            hdr = hdr,
                            icon = Icons.AutoMirrored.Filled.Send,
                            accent = accent,
                            modifier = Modifier.weight(1f),
                        )
                        val peakRange = m.peakHour?.let { h ->
                            val s = h.toString().padStart(2, '0')
                            val e = ((h + 1) % 24).toString().padStart(2, '0')
                            "$s:00–$e:00"
                        } ?: "—"
                        FrostedMetricTile(
                            value = peakRange,
                            label = stringResource(R.string.wrapped_peak_hour),
                            hazeState = hazeState,
                            blurReady = blurReady,
                            hdr = hdr,
                            icon = Icons.Default.Schedule,
                            accent = Color(0xFFA78BFA),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                AnimatedVisibility(visible = showAct4, enter = fadeIn(tween(520)) + slideInVertically { 28 }) {
                    InteractiveYearWaveDeck(
                        months = m.months,
                        peakMonth = m.peakMonth,
                        showPeakBeacon = showPeakBeacon,
                        hazeState = hazeState,
                        blurReady = blurReady,
                        hdr = hdr,
                        accent = accent,
                        haptics = haptics,
                        muted = muted,
                        onInteractingChanged = onInteractingChanged,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }
        },
    )
}

// ── ГЛАВА 2: Ближний круг + интерактивное стирание инея #1 ──────────────────────────────────

@Composable
private fun ChapterInnerCircle(
    data: WrappedData,
    sceneMs: Long,
    isTeaser: Boolean,
    hazeState: HazeState,
    blurReady: Boolean,
    hdr: WrappedHdrState,
    accent: Color,
    compact: Boolean,
    haptics: WrappedHaptics,
    muted: Boolean,
    onInteractingChanged: (Boolean) -> Unit,
) {
    val reduceMotion = VlTheme.tokens.reduceMotion
    val m = data.messaging
    val top = m.topPeers.firstOrNull()

    var frostRevealedAtMs by remember(data) { mutableLongStateOf(if (reduceMotion || top == null) 1900L else -1L) }
    val showPodium = top != null && frostRevealedAtMs > 0L && (sceneMs - frostRevealedAtMs >= 1650L || reduceMotion)
    val showVoiceRow = showPodium && (sceneMs - frostRevealedAtMs >= 2400L || reduceMotion)

    val inf = rememberInfiniteTransition(label = "peer_halo")
    val haloScale by inf.animateFloat(0.95f, 1.38f, infiniteRepeatable(tween(1700, easing = EaseOutCubic)), label = "hs")
    val haloAlpha by inf.animateFloat(0.60f, 0f, infiniteRepeatable(tween(1700, easing = EaseOutCubic)), label = "ha")

    TeaserToStage(
        isTeaser = isTeaser,
        teaser = {
            TeaserCenter(
                kicker = stringResource(R.string.wrapped_slide2_kicker),
                text = stringResource(R.string.wrapped_teaser2),
                accent = accent,
                hdr = hdr,
            )
        },
        stage = {
            AnimatedContent(
                targetState = showPodium,
                transitionSpec = {
                    (fadeIn(tween(420)) + scaleIn(tween(460, easing = EaseOutCubic), initialScale = 0.94f))
                        .togetherWith(fadeOut(tween(240)))
                },
                label = "circle_phase",
            ) { showingPodium ->
                if (!showingPodium) {
                    if (top != null) {
                        InteractiveFrostScratchCard(
                            revealed = frostRevealedAtMs > 0L,
                            autoShatterTrigger = sceneMs >= 5200L,
                            hazeState = hazeState,
                            blurReady = blurReady,
                            hdr = hdr,
                            accent = accent,
                            haptics = haptics,
                            muted = muted,
                            onInteractingChanged = onInteractingChanged,
                            onRevealed = {
                                if (frostRevealedAtMs < 0L) frostRevealedAtMs = sceneMs
                            },
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Canvas(modifier = Modifier.size(if (compact) 136.dp else 160.dp)) {
                                        drawCircle(
                                            color = accent.hdrBoost(hdr, 1.55f).copy(alpha = haloAlpha),
                                            radius = (size.minDimension * 0.36f) * haloScale,
                                            style = Stroke(width = 2.2.dp.toPx()),
                                        )
                                    }
                                    PeerAvatar(top, if (compact) 96 else 112, highlight = true, accent = accent, hdr = hdr)
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = top.displayName.ifBlank { top.username },
                                    fontSize = if (compact) 26.sp else 30.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.wrapped_with_peer, top.count),
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accent.hdrBoost(hdr, 1.4f),
                                )
                            }
                        }
                    } else {
                        Text(stringResource(R.string.wrapped_no_peers), fontSize = 16.sp, color = Color.White.copy(0.84f), textAlign = TextAlign.Center)
                    }
                } else {
                    val scrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
                            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
                    ) {
                        Text(
                            text = stringResource(R.string.wrapped_slide2_kicker).uppercase(),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.4.sp,
                            color = accent.hdrBoost(hdr, 1.35f),
                        )
                        Text(
                            text = stringResource(R.string.wrapped_slide2_title),
                            fontSize = if (compact) 21.sp else 24.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                        )
                        Spacer(Modifier.height(12.dp))
                        val second = m.topPeers.getOrNull(1)
                        val third = m.topPeers.getOrNull(2)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PodiumColumn(second, 2, if (compact) 68 else 78, hazeState, blurReady, hdr, accent, Modifier.weight(1f))
                            PodiumColumn(top, 1, if (compact) 94 else 108, hazeState, blurReady, hdr, accent, Modifier.weight(1.18f))
                            PodiumColumn(third, 3, if (compact) 54 else 62, hazeState, blurReady, hdr, accent, Modifier.weight(1f))
                        }

                        AnimatedVisibility(visible = showVoiceRow, enter = fadeIn(tween(460)) + slideInVertically { 24 }) {
                            val mins = (m.voiceSeconds / 60).coerceAtLeast(if (m.voiceSeconds > 0) 1 else 0)
                            val hours = mins / 60
                            val rem = mins % 60
                            val voiceStr = if (hours > 0) "${hours}ч ${rem}м" else "${mins}м"
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                FrostedMetricTile(
                                    value = voiceStr,
                                    label = stringResource(R.string.wrapped_voice_minutes, m.voiceCount),
                                    hazeState = hazeState,
                                    blurReady = blurReady,
                                    hdr = hdr,
                                    icon = Icons.Default.Mic,
                                    accent = accent,
                                    trailing = { LiveEqualizer(accent.hdrBoost(hdr, 1.4f)) },
                                    modifier = Modifier.weight(1f),
                                )
                                FrostedMetricTile(
                                    value = NumberFormat.getIntegerInstance().format(m.mediaCount),
                                    label = stringResource(R.string.wrapped_media_sent),
                                    hazeState = hazeState,
                                    blurReady = blurReady,
                                    hdr = hdr,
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
private fun PodiumColumn(
    peer: WrappedPeer?,
    rank: Int,
    barHeightDp: Int,
    hazeState: HazeState,
    blurReady: Boolean,
    hdr: WrappedHdrState,
    accent: Color,
    modifier: Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (peer != null) {
            if (rank == 1) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = Color(0xFFFACC15).hdrBoost(hdr, 1.5f),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.height(2.dp))
            }
            PeerAvatar(peer, if (rank == 1) 56 else 42, highlight = rank == 1, accent = accent, hdr = hdr)
            Spacer(Modifier.height(5.dp))
            Text(
                text = peer.displayName.ifBlank { peer.username },
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(5.dp))
            val shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 10.dp, bottomEnd = 10.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeightDp.dp)
                    .wrappedFrostedSurface(
                        hazeState = hazeState,
                        blurReady = blurReady,
                        shape = shape,
                        hdr = hdr,
                        accent = if (rank == 1) accent else Color.White,
                        blurRadius = 18.dp,
                        tintColor = if (rank == 1) accent.copy(alpha = 0.24f) else Color(0x520C1426),
                        borderAlpha = if (rank == 1) 0.56f else 0.22f,
                    )
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("#$rank", fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text(
                    text = NumberFormat.getIntegerInstance().format(peer.count),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(0.88f),
                )
            }
        }
    }
}

@Composable
private fun PeerAvatar(
    peer: WrappedPeer,
    sizeDp: Int,
    highlight: Boolean,
    accent: Color,
    hdr: WrappedHdrState,
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(if (highlight) Color(0xFF0F766E) else Color.White.copy(alpha = 0.16f))
            .border(
                width = if (highlight) 2.5.dp else 1.4.dp,
                color = if (highlight) accent.hdrBoost(hdr, 1.5f) else Color.White.copy(alpha = 0.42f),
                shape = CircleShape,
            ),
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

// ── ГЛАВА 3: Эмоции и стиль + интерактивный фонтан реакций и стикеров ────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChapterEmotions(
    data: WrappedData,
    isTeaser: Boolean,
    showAct3: Boolean,
    showAct4: Boolean,
    hazeState: HazeState,
    blurReady: Boolean,
    hdr: WrappedHdrState,
    accent: Color,
    compact: Boolean,
    haptics: WrappedHaptics,
    muted: Boolean,
    burstController: WrappedBurstController,
    onPulseRipple: (Offset) -> Unit,
) {
    val e = data.emotions
    TeaserToStage(
        isTeaser = isTeaser,
        teaser = {
            TeaserCenter(
                kicker = stringResource(R.string.wrapped_slide3_kicker),
                text = stringResource(R.string.wrapped_teaser3),
                accent = accent,
                hdr = hdr,
            )
        },
        stage = {
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
                    .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
            ) {
                AnimatedVisibility(visible = showAct3, enter = fadeIn(tween(420))) {
                    Column(Modifier.padding(bottom = 8.dp)) {
                        Text(
                            text = stringResource(R.string.wrapped_slide3_kicker).uppercase(),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.4.sp,
                            color = accent.hdrBoost(hdr, 1.35f),
                        )
                        Text(
                            text = stringResource(R.string.wrapped_slide3_title),
                            fontSize = if (compact) 21.sp else 24.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                        )
                    }
                }

                if (e.topReactions.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        e.topReactions.forEachIndexed { idx, r ->
                            var chipCenter by remember { mutableStateOf(Offset.Zero) }
                            val jelly = rememberLiquidJellyState(softness = 0.20f)
                            Row(
                                modifier = Modifier
                                    .onGloballyPositioned { coords ->
                                        val pos = coords.positionInRoot()
                                        chipCenter = Offset(pos.x + coords.size.width / 2f, pos.y + coords.size.height / 2f)
                                    }
                                    .liquidJelly(jelly)
                                    .wrappedFrostedSurface(
                                        hazeState = hazeState,
                                        blurReady = blurReady,
                                        shape = RoundedCornerShape(99.dp),
                                        hdr = hdr,
                                        accent = accent,
                                        blurRadius = 16.dp,
                                        tintColor = Color(0x74170B28),
                                        borderAlpha = 0.44f,
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {
                                            jelly.pulse()
                                            haptics.performBoop()
                                            WrappedSoundEngine.playPopChord(idx, muted)
                                            burstController.launchEmoji(chipCenter, r.emoji, count = 11)
                                            onPulseRipple(chipCenter)
                                        },
                                    )
                                    .padding(horizontal = 13.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(r.emoji, fontSize = 19.sp)
                                Text(NumberFormat.getIntegerInstance().format(r.count), fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = showAct3, enter = fadeIn(tween(460)) + scaleIn(initialScale = 0.90f)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CountUpText(
                            target = e.stickerCount.toLong(),
                            fontSize = if (compact) 40 else 48,
                            haptics = haptics,
                            muted = muted,
                            brush = wrappedVerticalGradient(listOf(Color.White.hdrBoost(hdr, 1.45f), accent)),
                        )
                        Text(stringResource(R.string.wrapped_stickers_sent), fontSize = 13.sp, color = Color.White.copy(0.80f))
                    }
                }

                AnimatedVisibility(visible = showAct4, enter = fadeIn(tween(480)) + slideInVertically { 24 }) {
                    Column(Modifier.padding(top = 10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FrostedMetricTile(
                                value = NumberFormat.getIntegerInstance().format(e.reactionsGiven),
                                label = stringResource(R.string.wrapped_reactions_given),
                                hazeState = hazeState,
                                blurReady = blurReady,
                                hdr = hdr,
                                accent = accent,
                                modifier = Modifier.weight(1f),
                            )
                            FrostedMetricTile(
                                value = NumberFormat.getIntegerInstance().format(e.reactionsReceived),
                                label = stringResource(R.string.wrapped_reactions_received),
                                hazeState = hazeState,
                                blurReady = blurReady,
                                hdr = hdr,
                                accent = Color(0xFFC084FC),
                                modifier = Modifier.weight(1f),
                            )
                        }

                        val stickers = e.topStickers.filter { !it.url.isNullOrBlank() || !it.previewUrl.isNullOrBlank() }.take(3)
                        if (stickers.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(stringResource(R.string.wrapped_top_stickers), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(0.76f))
                                Text(stringResource(R.string.wrapped_hint_tap_reactions), fontSize = 10.5.sp, color = accent.copy(alpha = 0.85f))
                            }
                            Spacer(Modifier.height(7.dp))
                            val rankColors = listOf(Color(0xFFFACC15), Color(0xFFCBD5E1), Color(0xFFF59E0B))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                stickers.forEachIndexed { idx, st ->
                                    val rCol = rankColors.getOrElse(idx) { Color.White }
                                    var stCenter by remember { mutableStateOf(Offset.Zero) }
                                    WrappedGlassCard(
                                        hazeState = hazeState,
                                        blurReady = blurReady,
                                        hdr = hdr,
                                        accent = rCol,
                                        cornerRadius = 18.dp,
                                        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 6.dp),
                                        onClick = {
                                            haptics.performBoop()
                                            WrappedSoundEngine.playPopChord(idx + 3, muted)
                                            burstController.launchSparks(stCenter, listOf(rCol, accent, Color.White), 18)
                                            onPulseRipple(stCenter)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .onGloballyPositioned { coords ->
                                                val pos = coords.positionInRoot()
                                                stCenter = Offset(pos.x + coords.size.width / 2f, pos.y + coords.size.height / 2f)
                                            },
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            VlSticker(
                                                url = st.url ?: st.previewUrl,
                                                format = st.format ?: "static",
                                                previewUrl = st.previewUrl,
                                                contentDescription = null,
                                                modifier = Modifier.size(if (compact) 48.dp else 56.dp),
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "×${st.count}",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Black,
                                                color = rCol.hdrBoost(hdr, 1.35f),
                                            )
                                        }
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

// ── ГЛАВА 4: Сигнал и шаги + интерактивное пламя стрика ─────────────────────────────────────

@Composable
private fun ChapterSignal(
    data: WrappedData,
    isTeaser: Boolean,
    showAct3: Boolean,
    showAct4: Boolean,
    hazeState: HazeState,
    blurReady: Boolean,
    hdr: WrappedHdrState,
    accent: Color,
    compact: Boolean,
    haptics: WrappedHaptics,
    muted: Boolean,
    burstController: WrappedBurstController,
    onPulseRipple: (Offset) -> Unit,
) {
    val s = data.signal
    val km = ((s.stepsTotal * 0.75) / 1000.0).let { if (it >= 10) it.roundToInt().toString() else String.format(Locale.US, "%.1f", it) }

    TeaserToStage(
        isTeaser = isTeaser,
        teaser = {
            TeaserCenter(
                kicker = stringResource(R.string.wrapped_slide4_kicker),
                text = stringResource(R.string.wrapped_teaser4),
                accent = accent,
                hdr = hdr,
            )
        },
        stage = {
            val streakScale by animateFloatAsState(
                targetValue = if (showAct3) 0.80f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
                label = "streak_scale",
            )
            var flameCenter by remember { mutableStateOf(Offset.Zero) }
            var stokeCount by remember { mutableIntStateOf(0) }
            val flameJelly = rememberLiquidJellyState(softness = 0.22f, damping = 0.45f)
            val scrollState = rememberScrollState()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
                    .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedVisibility(visible = showAct3, enter = fadeIn(tween(420))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                        Text(
                            text = stringResource(R.string.wrapped_slide4_kicker).uppercase(),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.4.sp,
                            color = accent.hdrBoost(hdr, 1.35f),
                        )
                        Text(
                            text = stringResource(R.string.wrapped_slide4_title),
                            fontSize = if (compact) 21.sp else 24.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                        )
                    }
                }

                // Интерактивное кинетическое пламя стрика
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = streakScale
                            scaleY = streakScale
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                val pos = coords.positionInRoot()
                                flameCenter = Offset(pos.x + coords.size.width / 2f, pos.y + coords.size.height / 2f)
                            }
                            .liquidJelly(flameJelly)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    stokeCount++
                                    flameJelly.pulse(0.24f)
                                    haptics.performBoop()
                                    WrappedSoundEngine.playPopChord(stokeCount, muted)
                                    burstController.launchSparks(
                                        flameCenter,
                                        listOf(Color(0xFFFB923C), Color(0xFFFACC15), Color(0xFFF43F5E), Color.White),
                                        count = 20,
                                    )
                                    onPulseRipple(flameCenter)
                                },
                            ),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(wrappedRadialGradient(listOf(Color(0x66FB923C), Color.Transparent))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color(0xFFFB923C).hdrBoost(hdr, 1.6f),
                                modifier = Modifier.size(44.dp),
                            )
                        }
                        CountUpText(
                            target = s.streakBest.toLong(),
                            fontSize = if (compact) 56 else 68,
                            haptics = haptics,
                            muted = muted,
                            brush = wrappedVerticalGradient(listOf(Color(0xFFFFF7ED).hdrBoost(hdr, 1.5f), Color(0xFFFB923C))),
                        )
                    }
                    Text(stringResource(R.string.wrapped_best_streak), fontSize = 13.5.sp, color = Color.White.copy(0.84f))
                    Text(
                        text = stringResource(R.string.wrapped_hint_tap_flame),
                        fontSize = 10.5.sp,
                        color = accent.copy(alpha = 0.82f),
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }

                AnimatedVisibility(visible = showAct3, enter = fadeIn(tween(480)) + slideInVertically { 24 }) {
                    WrappedGlassCard(
                        hazeState = hazeState,
                        blurReady = blurReady,
                        hdr = hdr,
                        accent = Color(0xFFFBBF24),
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.AutoMirrored.Filled.DirectionsWalk, contentDescription = null, tint = Color(0xFFFBBF24).hdrBoost(hdr, 1.45f), modifier = Modifier.size(20.dp))
                                Text(NumberFormat.getIntegerInstance().format(s.stepsTotal), fontSize = 21.sp, fontWeight = FontWeight.Black, color = Color.White)
                            }
                            Text(stringResource(R.string.wrapped_steps_km, km), fontSize = 12.sp, color = Color.White.copy(0.78f))
                            Spacer(Modifier.height(9.dp))
                            val frac by animateFloatAsState(
                                targetValue = if (showAct4) (s.stepsTotal.toFloat() / 1_500_000f).coerceIn(0.14f, 1f) else 0.04f,
                                animationSpec = tween(1150, easing = EaseOutCubic),
                                label = "steps_bar",
                            )
                            Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(99.dp)).background(Color.White.copy(0.14f))) {
                                Box(
                                    Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(frac)
                                        .background(
                                            wrappedHorizontalGradient(
                                                listOf(Color(0xFFFBBF24).hdrBoost(hdr, 1.45f), Color(0xFFFB7185).hdrBoost(hdr, 1.4f)),
                                            )
                                        ),
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = showAct4, enter = fadeIn(tween(480)) + slideInVertically { 24 }) {
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FrostedMetricTile(
                            value = NumberFormat.getIntegerInstance().format(s.bitsBalance),
                            label = stringResource(R.string.wrapped_bits_balance),
                            hazeState = hazeState,
                            blurReady = blurReady,
                            hdr = hdr,
                            accent = Color(0xFFFB923C),
                            modifier = Modifier.weight(1f),
                        )
                        FrostedMetricTile(
                            value = s.achievementsCount.toString(),
                            label = stringResource(R.string.wrapped_achievements),
                            hazeState = hazeState,
                            blurReady = blurReady,
                            hdr = hdr,
                            icon = Icons.Default.EmojiEvents,
                            accent = Color(0xFFFACC15),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        },
    )
}

// ── ГЛАВА 5: Стиль и подарки (живая 3D ID-карта VlIdCard) ───────────────────────────────────

@Composable
private fun ChapterSocial(
    data: WrappedData,
    liveCard: IdCard?,
    person: IdCardPerson,
    emojis: String,
    isTeaser: Boolean,
    showAct3: Boolean,
    showAct4: Boolean,
    hazeState: HazeState,
    blurReady: Boolean,
    hdr: WrappedHdrState,
    accent: Color,
    compact: Boolean,
    maxStageWidth: androidx.compose.ui.unit.Dp,
) {
    val soc = data.social
    val resolvedCard = liveCard ?: soc.activeCard
    TeaserToStage(
        isTeaser = isTeaser,
        teaser = {
            TeaserCenter(
                kicker = stringResource(R.string.wrapped_slide5_kicker),
                text = stringResource(R.string.wrapped_teaser5),
                accent = accent,
                hdr = hdr,
            )
        },
        stage = {
            val scrollState = rememberScrollState()
            val cardWidth = min(if (compact) 254.dp else 292.dp, maxStageWidth * 0.88f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
                    .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.wrapped_slide5_kicker).uppercase(),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp,
                        color = accent.hdrBoost(hdr, 1.35f),
                    )
                    Text(
                        text = stringResource(R.string.wrapped_slide5_title),
                        fontSize = if (compact) 21.sp else 24.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                    )
                }
                Spacer(Modifier.height(if (compact) 10.dp else 14.dp))
                if (resolvedCard != null) {
                    VlIdCard(
                        card = resolvedCard,
                        person = person,
                        width = cardWidth,
                        emojis = emojis,
                        interactive = true,
                    )
                } else {
                    FrostedMetricTile(
                        value = stringResource(R.string.wrapped_default_skin),
                        label = stringResource(R.string.wrapped_active_skin),
                        hazeState = hazeState,
                        blurReady = blurReady,
                        hdr = hdr,
                        accent = accent,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                AnimatedVisibility(visible = showAct3, enter = fadeIn(tween(480)) + slideInVertically { 24 }) {
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FrostedMetricTile(
                            value = soc.giftsSent.toString(),
                            label = stringResource(R.string.wrapped_gifts_sent),
                            hazeState = hazeState,
                            blurReady = blurReady,
                            hdr = hdr,
                            icon = Icons.Default.CardGiftcard,
                            accent = Color(0xFFF472B6),
                            modifier = Modifier.weight(1f),
                        )
                        FrostedMetricTile(
                            value = soc.giftsReceived.toString(),
                            label = stringResource(R.string.wrapped_gifts_received),
                            hazeState = hazeState,
                            blurReady = blurReady,
                            hdr = hdr,
                            icon = Icons.Default.CardGiftcard,
                            accent = Color(0xFF38BDF8),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                val group = data.messaging.topGroup
                AnimatedVisibility(visible = showAct4 && group != null, enter = fadeIn(tween(480)) + slideInVertically { 24 }) {
                    if (group != null) {
                        FrostedMetricTile(
                            value = group.name,
                            label = "${stringResource(R.string.wrapped_top_group)} · ${group.count}",
                            hazeState = hazeState,
                            blurReady = blurReady,
                            hdr = hdr,
                            accent = accent,
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        )
                    }
                }
            }
        },
    )
}

// ── ГЛАВА 6: Финал + 3D-постер + безоверлапный док действий ─────────────────────────────────

@Composable
private fun ChapterFinale(
    data: WrappedData,
    archetype: WrappedArchetype,
    activeMode: IdMode,
    sceneMs: Long,
    tilt: Offset,
    isPreview: Boolean,
    hasFrostGift: Boolean,
    sharing: Boolean,
    compact: Boolean,
    hazeState: HazeState,
    blurReady: Boolean,
    hdr: WrappedHdrState,
    haptics: WrappedHaptics,
    posterGraphicsLayer: GraphicsLayer,
    onInteractingChanged: (Boolean) -> Unit,
    onShare: () -> Unit,
    onClaimFrost: () -> Unit,
) {
    val reduceMotion = VlTheme.tokens.reduceMotion
    val phase = when {
        sceneMs < 1900L -> 0
        sceneMs < 3900L -> 1
        else -> 2
    }
    val title = archetypeTitle(archetype)
    val desc = archetypeDesc(archetype)

    val spotlightFocus by animateFloatAsState(
        targetValue = if (phase >= 1) 1f else 0f,
        animationSpec = tween(560, easing = EaseOutCubic),
        label = "arch_focus",
    )

    AnimatedContent(
        targetState = phase,
        transitionSpec = {
            (fadeIn(tween(460)) + scaleIn(tween(500, easing = EaseOutCubic), initialScale = 0.91f))
                .togetherWith(fadeOut(tween(240)))
        },
        label = "finale_phase",
    ) { curPhase ->
        when (curPhase) {
            0 -> TeaserCenter("VISORLINK ${data.year}", stringResource(R.string.wrapped_teaser6), archetype.accent, hdr)
            1 -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .cinematicFocusPull(spotlightFocus, reduceMotion),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.wrapped_your_archetype).uppercase(),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.6.sp,
                    color = archetype.accent.hdrBoost(hdr, 1.45f),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = title,
                    fontSize = if (compact) 34.sp else 40.sp,
                    lineHeight = if (compact) 38.sp else 44.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    color = Color.White.hdrBoost(hdr, 1.3f),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = desc,
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    textAlign = TextAlign.Center,
                    color = Color.White.copy(0.86f),
                )
            }
            else -> {
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(scrollState, enabled = scrollState.maxValue > 0),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
                ) {
                    InteractiveHoloPoster(
                        data = data,
                        archetype = archetype,
                        archetypeTitle = title,
                        archetypeDesc = desc,
                        activeMode = activeMode,
                        gyroTilt = tilt,
                        hdr = hdr,
                        sharing = sharing,
                        compact = compact,
                        posterGraphicsLayer = posterGraphicsLayer,
                        haptics = haptics,
                        onInteractingChanged = onInteractingChanged,
                    )

                    Text(
                        text = stringResource(R.string.wrapped_hint_tilt_poster),
                        fontSize = 10.5.sp,
                        color = Color.White.copy(alpha = 0.62f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    // Безоверлапный док действий (кастомные WrappedActionButton 48dp)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WrappedActionButton(
                            hazeState = hazeState,
                            blurReady = blurReady,
                            hdr = hdr,
                            enabled = !sharing,
                            primary = true,
                            accent = archetype.accent,
                            onClick = onShare,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = Color(0xFF0B1220), modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.wrapped_share),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0B1220),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (hasFrostGift) {
                            WrappedActionButton(
                                hazeState = hazeState,
                                blurReady = blurReady,
                                hdr = hdr,
                                primary = false,
                                accent = Color(0xFF6BE6FF),
                                gradient = listOf(Color(0xFF0E4D8A), Color(0xFF1A6FA8), Color(0xFF0C3B66)),
                                onClick = onClaimFrost,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CardGiftcard,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD166).hdrBoost(hdr, 1.45f),
                                    modifier = Modifier.size(19.dp),
                                )
                                Text(
                                    text = stringResource(R.string.wrapped_claim_frost_btn),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFF0F9FF),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    if (isPreview) {
                        Text(
                            text = stringResource(R.string.wrapped_preview_note),
                            fontSize = 10.5.sp,
                            color = Color.White.copy(0.56f),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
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
