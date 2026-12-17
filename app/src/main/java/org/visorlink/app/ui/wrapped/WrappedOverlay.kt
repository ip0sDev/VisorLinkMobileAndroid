package org.visorlink.app.ui.wrapped

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.MaskModeManager
import org.visorlink.app.utils.rememberHaptic
import java.io.File
import java.io.FileOutputStream
import java.text.DateFormatSymbols
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private val SLIDE_DURATIONS = longArrayOf(5800L, 10400L, 10200L, 9600L, 10000L, 8800L, 9600L)
private const val TOTAL_SLIDES = 7
private val WATERMARKS = listOf("2026", "PULSE", "#1", "VIBE", "SIGNAL", "STYLE", "2026")

/**
 * Полноэкранная поэтапная презентация VisorLink Wrapped (Android Compose):
 * 7 генеративных сцен, процедурный звук, 3-актная подача, интерактивный Линк,
 * реальная VlIdCard, топ стикеров VlSticker, шаринг PNG-постера и подарок VL Frost.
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
    val haptic = rememberHaptic()
    val reduceMotion = VlTheme.tokens.reduceMotion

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

    val slideDuration = SLIDE_DURATIONS[step.coerceIn(0, TOTAL_SLIDES - 1)]
    val isFinalCompleted = step == TOTAL_SLIDES - 1 && sceneMs >= slideDuration
    val isClockPaused = paused || holding || sharing || showFrostReveal || isFinalCompleted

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

    // Звук при смене слайда
    LaunchedEffect(step, muted) {
        if (!reduceMotion) WrappedSoundEngine.playChord(step, muted)
    }

    // Кульминационный удар + финал
    var boomStep by remember { mutableIntStateOf(-1) }
    var finalePlayed by remember { mutableStateOf(false) }
    LaunchedEffect(sceneMs, step, muted) {
        if (reduceMotion) return@LaunchedEffect
        val triggerMs = if (step == 0) 1500L else 1900L
        if (sceneMs >= triggerMs && boomStep != step) {
            boomStep = step
            WrappedSoundEngine.playBoom(muted)
        }
        if (step == TOTAL_SLIDES - 1 && sceneMs >= 3900L && !finalePlayed) {
            finalePlayed = true
            WrappedSoundEngine.playFinale(muted)
        }
    }

    fun goToSlide(target: Int) {
        val clamped = target.coerceIn(0, TOTAL_SLIDES - 1)
        boomStep = -1
        if (clamped != TOTAL_SLIDES - 1) finalePlayed = false
        step = clamped
        sceneMs = if (reduceMotion) SLIDE_DURATIONS[clamped] else 0L
    }

    // Таймлайн сцены на withFrameNanos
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
                        goToSlide(step + 1)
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
                .background(if (activeMode == IdMode.BEAST) Color(0xFF100906) else Color(0xFF040712))
                .pointerInput(step, sceneMs) {
                    detectTapGestures(
                        onPress = {
                            holding = true
                            tryAwaitRelease()
                            holding = false
                        },
                        onTap = { offset ->
                            if (step == TOTAL_SLIDES - 1 && sceneMs >= 3900L) return@detectTapGestures
                            val w = size.width.toFloat()
                            if (offset.x < w * 0.28f) {
                                goToSlide(step - 1)
                            } else if (offset.x > w * 0.72f) {
                                goToSlide(step + 1)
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
            )

            // Фоновый гигантский watermark
            val wm = if (step == 0 || step == 6) data.year.toString() else WATERMARKS[step]
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = wm,
                    fontSize = 116.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-4).sp,
                    color = Color.White.copy(alpha = 0.035f),
                    maxLines = 1,
                )
            }

            // Угловые HUD-рамки в режиме Protogen
            if (activeMode == IdMode.PROTOGEN) {
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    val corner = 26.dp.toPx()
                    val stroke = 2.dp.toPx()
                    val cyan = Color(0xFF3DF2FF).copy(alpha = 0.45f)
                    drawLine(cyan, Offset(0f, 0f), Offset(corner, 0f), stroke)
                    drawLine(cyan, Offset(0f, 0f), Offset(0f, corner), stroke)
                    drawLine(cyan, Offset(size.width, size.height), Offset(size.width - corner, size.height), stroke)
                    drawLine(cyan, Offset(size.width, size.height), Offset(size.width, size.height - corner), stroke)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.systemBars)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                // Прогресс-бары сторис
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
                                .background(Color.White.copy(alpha = 0.2f))
                                .clickable { goToSlide(idx) },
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

                // Верхняя панель: бренд + звук/пауза/закрытие
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val brandText = when (activeMode) {
                        IdMode.PROTOGEN -> "// VISOR.SYS // WRAPPED ${data.year}"
                        IdMode.BEAST -> "VISORLINK BEAST • ${data.year}"
                        IdMode.STANDARD -> "VISORLINK WRAPPED ${data.year}"
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = brandText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.2.sp,
                            fontFamily = if (activeMode == IdMode.PROTOGEN) FontFamily.Monospace else FontFamily.Default,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { muted = !muted }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        if (!isFinalCompleted) {
                            IconButton(onClick = { paused = !paused }, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    imageVector = if (paused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // Основная сцена (по центру экрана)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center,
                ) {
                    val isTeaser = sceneMs < 1900L
                    val showAct3 = sceneMs >= 4200L
                    val showAct4 = sceneMs >= 6000L
                    val showPeakBeacon = sceneMs >= 7400L

                    when (step) {
                        0 -> SlideIntro(data, sceneMs, activeMode)
                        1 -> SlideRhythm(data, isTeaser, showAct3, showAct4, showPeakBeacon)
                        2 -> SlideInnerCircle(data, isTeaser, showAct3, showAct4)
                        3 -> SlideEmotions(data, isTeaser, showAct3, showAct4)
                        4 -> SlideSignal(data, isTeaser, showAct3, showAct4)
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
                            isPreview = isPreview,
                            hasFrostGift = hasFrostGift,
                            sharing = sharing,
                            posterGraphicsLayer = posterGraphicsLayer,
                            onShare = {
                                if (sharing) return@SlideFinale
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
                                        context.startActivity(Intent.createChooser(intent, null))
                                    } catch (_: Exception) {
                                        // Игнорируем ошибку шаринга
                                    } finally {
                                        sharing = false
                                    }
                                }
                            },
                            onClaimFrost = { showFrostReveal = true },
                        )
                    }
                }

                // Интерактивный Линк-ведущий в режимах Protogen и Beast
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
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xE004070D))
                                .border(1.5.dp, linkColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                .clickable {
                                    haptic.perform(HapticType.CLICK)
                                    WrappedSoundEngine.playLinkBoop(muted)
                                    booped = true
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            VlLedFace(
                                expression = expr,
                                controller = linkFaceController,
                                dot = 2.dp,
                                gap = 0.7.dp,
                                color = linkColor,
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomEnd = 14.dp, bottomStart = 4.dp))
                                .background(Color(0xA60F172A))
                                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = if (activeMode == IdMode.PROTOGEN) "// LINK_UNIT" else "LINK",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp,
                                color = linkColor,
                                fontFamily = if (activeMode == IdMode.PROTOGEN) FontFamily.Monospace else FontFamily.Default,
                            )
                            Text(
                                text = line,
                                fontSize = 12.5.sp,
                                lineHeight = 16.sp,
                                color = Color.White.copy(alpha = 0.92f),
                            )
                        }
                    }
                }

                // Нижняя навигация
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    OutlinedButton(
                        onClick = { goToSlide(step - 1) },
                        enabled = step > 0,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White,
                            disabledContentColor = Color.White.copy(alpha = 0.3f),
                        ),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.wrapped_prev), fontSize = 13.sp)
                    }

                    Text(
                        text = "${step + 1} / $TOTAL_SLIDES",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.72f),
                    )

                    OutlinedButton(
                        onClick = { if (step == TOTAL_SLIDES - 1) onDismiss() else goToSlide(step + 1) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    ) {
                        Text(
                            text = if (step == TOTAL_SLIDES - 1) stringResource(R.string.action_close) else stringResource(R.string.wrapped_next),
                            fontSize = 13.sp,
                        )
                        if (step < TOTAL_SLIDES - 1) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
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

@Composable
private fun CountUpText(
    target: Long,
    durationMs: Int = 1400,
    fontSize: Int = 58,
) {
    val anim = remember(target) { Animatable(0f) }
    LaunchedEffect(target) {
        anim.snapTo(0f)
        anim.animateTo(target.toFloat(), animationSpec = tween(durationMs, easing = EaseOutCubic))
    }
    val formatted = remember(anim.value) {
        NumberFormat.getIntegerInstance().format(anim.value.roundToInt().coerceAtLeast(0))
    }
    Text(
        text = formatted,
        fontSize = fontSize.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = (-2).sp,
        color = Color.White,
    )
}

@Composable
private fun TeaserCenter(kicker: String, text: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(Color.White.copy(alpha = 0.1f))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(99.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Text(
                text = kicker.uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.4.sp,
                color = Color.White.copy(alpha = 0.84f),
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = text,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            color = Color.White,
        )
    }
}

@Composable
private fun GlassTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.085f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            .padding(14.dp),
    ) {
        Text(text = value, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(3.dp))
        Text(text = label, fontSize = 12.sp, color = Color.White.copy(alpha = 0.76f), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SlideIntro(data: WrappedData, sceneMs: Long, mode: IdMode) {
    val accent = when (mode) {
        IdMode.PROTOGEN -> Color(0xFF3DF2FF)
        IdMode.BEAST -> Color(0xFFFFB03D)
        IdMode.STANDARD -> Color(0xFF7DD3FC)
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.wrapped_intro_kicker).uppercase(),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.5.sp,
            color = accent,
        )
        Spacer(Modifier.height(20.dp))
        if (sceneMs < 1500L) {
            Box(
                modifier = Modifier
                    .size(124.dp)
                    .clip(CircleShape)
                    .border(2.dp, accent.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(52.dp))
            }
        } else {
            Text(
                text = data.year.toString(),
                fontSize = 96.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-4).sp,
                color = Color.White,
            )
            AnimatedVisibility(visible = sceneMs >= 2600L, enter = fadeIn() + slideInVertically { 24 }) {
                Text(
                    text = stringResource(R.string.wrapped_intro_sub, data.profile.displayName.ifBlank { "User" }),
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.padding(top = 12.dp),
                )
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
) {
    val m = data.messaging
    if (isTeaser) {
        TeaserCenter(
            kicker = stringResource(R.string.wrapped_slide1_kicker),
            text = stringResource(R.string.wrapped_teaser1, data.profile.displayName.ifBlank { "User" }, data.year),
        )
        return
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        AnimatedVisibility(visible = showAct3, enter = fadeIn()) {
            Column(Modifier.padding(bottom = 10.dp)) {
                Text(stringResource(R.string.wrapped_slide1_kicker).uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(0.7f))
                Text(stringResource(R.string.wrapped_slide1_title, data.profile.displayName.ifBlank { "User" }), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = if (showAct3) Alignment.Start else Alignment.CenterHorizontally,
        ) {
            CountUpText(target = (m.sentTotal + m.receivedTotal).toLong(), fontSize = if (showAct3) 44 else 64)
            Text(stringResource(R.string.wrapped_total_messages), fontSize = 14.sp, color = Color.White.copy(0.82f))
        }

        AnimatedVisibility(visible = showAct3, enter = fadeIn() + slideInVertically { 28 }) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassTile(
                    value = NumberFormat.getIntegerInstance().format(m.sentTotal),
                    label = stringResource(R.string.wrapped_sent),
                    modifier = Modifier.weight(1f),
                )
                val peakRange = m.peakHour?.let { h ->
                    val s = h.toString().padStart(2, '0')
                    val e = ((h + 1) % 24).toString().padStart(2, '0')
                    "$s:00–$e:00"
                } ?: "—"
                GlassTile(value = peakRange, label = stringResource(R.string.wrapped_peak_hour), modifier = Modifier.weight(1f))
            }
        }

        AnimatedVisibility(visible = showAct4, enter = fadeIn() + slideInVertically { 28 }) {
            val months = if (m.months.size == 12) m.months else List(12) { 0 }
            val peakName = m.peakMonth?.let { idx ->
                DateFormatSymbols.getInstance(Locale.getDefault()).months.getOrNull(idx)
            } ?: "—"

            val waveProgress = remember { Animatable(0f) }
            LaunchedEffect(Unit) {
                waveProgress.animateTo(1f, tween(1300, easing = EaseOutCubic))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black.copy(alpha = 0.34f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                    .padding(14.dp),
            ) {
                Text(
                    text = "${stringResource(R.string.wrapped_peak_month)}: ${if (showPeakBeacon) peakName else "..."}",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.9f),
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
                    val drawn = Path()
                    val pm = PathMeasure().apply { setPath(fullPath, false) }
                    pm.getSegment(0f, pm.length * waveProgress.value, drawn, true)
                    drawPath(drawn, color = Color.White, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

                    if (showPeakBeacon && m.peakMonth != null && m.peakMonth in pts.indices) {
                        val pt = pts[m.peakMonth]
                        drawCircle(Color.White.copy(alpha = 0.28f), radius = 10.dp.toPx(), center = pt)
                        drawCircle(Color.White, radius = 4.5.dp.toPx(), center = pt)
                    }
                }
            }
        }
    }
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
    if (isTeaser) {
        TeaserCenter(stringResource(R.string.wrapped_slide2_kicker), stringResource(R.string.wrapped_teaser2))
        return
    }
    if (!showAct3) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (top != null) {
                PeerAvatar(top, 108)
                Spacer(Modifier.height(14.dp))
                Text(top.displayName.ifBlank { top.username }, fontSize = 30.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text(stringResource(R.string.wrapped_with_peer, top.count), fontSize = 15.sp, color = Color.White.copy(0.82f))
            } else {
                Text(stringResource(R.string.wrapped_no_peers), fontSize = 16.sp, color = Color.White.copy(0.8f))
            }
        }
        return
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.wrapped_slide2_kicker).uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(0.7f))
        Text(stringResource(R.string.wrapped_slide2_title), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        Spacer(Modifier.height(12.dp))
        if (top != null) {
            val second = m.topPeers.getOrNull(1)
            val third = m.topPeers.getOrNull(2)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PodiumColumn(second, 2, 76, Modifier.weight(1f))
                PodiumColumn(top, 1, 104, Modifier.weight(1.15f))
                PodiumColumn(third, 3, 60, Modifier.weight(1f))
            }
        }
        AnimatedVisibility(visible = showAct4, enter = fadeIn() + slideInVertically { 28 }) {
            val mins = (m.voiceSeconds / 60).coerceAtLeast(if (m.voiceSeconds > 0) 1 else 0)
            val hours = mins / 60
            val rem = mins % 60
            val voiceStr = if (hours > 0) "${hours}ч ${rem}м" else "${mins}м"
            Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassTile(voiceStr, stringResource(R.string.wrapped_voice_minutes, m.voiceCount), Modifier.weight(1f))
                GlassTile(NumberFormat.getIntegerInstance().format(m.mediaCount), stringResource(R.string.wrapped_media_sent), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PodiumColumn(peer: WrappedPeer?, rank: Int, barHeightDp: Int, modifier: Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (peer != null) {
            PeerAvatar(peer, if (rank == 1) 58 else 44)
            Spacer(Modifier.height(6.dp))
            Text(peer.displayName.ifBlank { peer.username }, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeightDp.dp)
                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 8.dp, bottomEnd = 8.dp))
                    .background(if (rank == 1) Color(0xFF2DD4BF).copy(alpha = 0.28f) else Color.White.copy(alpha = 0.12f))
                    .border(1.dp, Color.White.copy(alpha = if (rank == 1) 0.35f else 0.16f), RoundedCornerShape(14.dp))
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("#$rank", fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text(NumberFormat.getIntegerInstance().format(peer.count), fontSize = 11.sp, color = Color.White.copy(0.84f))
            }
        }
    }
}

@Composable
private fun PeerAvatar(peer: WrappedPeer, sizeDp: Int) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.18f))
            .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (!peer.avatarUrl.isNullOrBlank()) {
            AsyncImage(model = peer.avatarUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Text(
                text = (peer.displayName.firstOrNull() ?: peer.username.firstOrNull() ?: '?').uppercaseChar().toString(),
                fontSize = (sizeDp * 0.36f).sp,
                fontWeight = FontWeight.ExtraBold,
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
) {
    val e = data.emotions
    if (isTeaser) {
        TeaserCenter(stringResource(R.string.wrapped_slide3_kicker), stringResource(R.string.wrapped_teaser3))
        return
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        AnimatedVisibility(visible = showAct3, enter = fadeIn()) {
            Column(Modifier.padding(bottom = 10.dp)) {
                Text(stringResource(R.string.wrapped_slide3_kicker).uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(0.7f))
                Text(stringResource(R.string.wrapped_slide3_title), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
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
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(99.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(r.emoji, fontSize = 20.sp)
                        Text(NumberFormat.getIntegerInstance().format(r.count), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }

        AnimatedVisibility(visible = showAct3, enter = fadeIn() + scaleIn(initialScale = 0.85f)) {
            Column(Modifier.padding(top = 14.dp)) {
                CountUpText(target = e.stickerCount.toLong(), fontSize = 44)
                Text(stringResource(R.string.wrapped_stickers_sent), fontSize = 14.sp, color = Color.White.copy(0.82f))
            }
        }

        AnimatedVisibility(visible = showAct4, enter = fadeIn() + slideInVertically { 24 }) {
            Column(Modifier.padding(top = 12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassTile(NumberFormat.getIntegerInstance().format(e.reactionsGiven), stringResource(R.string.wrapped_reactions_given), Modifier.weight(1f))
                    GlassTile(NumberFormat.getIntegerInstance().format(e.reactionsReceived), stringResource(R.string.wrapped_reactions_received), Modifier.weight(1f))
                }

                val stickers = e.topStickers.filter { !it.url.isNullOrBlank() || !it.previewUrl.isNullOrBlank() }.take(3)
                if (stickers.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.wrapped_top_stickers), fontSize = 12.sp, color = Color.White.copy(0.75f))
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        stickers.forEach { st ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.085f))
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                VlSticker(
                                    url = st.url ?: st.previewUrl,
                                    format = st.format ?: "static",
                                    previewUrl = st.previewUrl,
                                    contentDescription = null,
                                    modifier = Modifier.size(56.dp),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text("×${st.count}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(0.88f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SlideSignal(
    data: WrappedData,
    isTeaser: Boolean,
    showAct3: Boolean,
    showAct4: Boolean,
) {
    val s = data.signal
    if (isTeaser) {
        TeaserCenter(stringResource(R.string.wrapped_slide4_kicker), stringResource(R.string.wrapped_teaser4))
        return
    }
    val km = ((s.stepsTotal * 0.75) / 1000.0).let { if (it >= 10) it.roundToInt().toString() else String.format(Locale.US, "%.1f", it) }
    Column(modifier = Modifier.fillMaxWidth()) {
        AnimatedVisibility(visible = showAct3, enter = fadeIn()) {
            Column(Modifier.padding(bottom = 10.dp)) {
                Text(stringResource(R.string.wrapped_slide4_kicker).uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(0.7f))
                Text(stringResource(R.string.wrapped_slide4_title), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = if (showAct3) Alignment.Start else Alignment.CenterHorizontally,
        ) {
            CountUpText(target = s.streakBest.toLong(), fontSize = if (showAct3) 44 else 68)
            Text(stringResource(R.string.wrapped_best_streak), fontSize = 14.sp, color = Color.White.copy(0.82f))
        }
        AnimatedVisibility(visible = showAct3, enter = fadeIn() + slideInVertically { 24 }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.085f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
            ) {
                Text(NumberFormat.getIntegerInstance().format(s.stepsTotal), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                Text(stringResource(R.string.wrapped_steps_km, km), fontSize = 12.5.sp, color = Color.White.copy(0.78f))
                Spacer(Modifier.height(8.dp))
                val frac = (s.stepsTotal.toFloat() / 1_500_000f).coerceIn(0.12f, 1f)
                Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(99.dp)).background(Color.White.copy(0.15f))) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(if (showAct4) frac else 0.05f)
                            .background(Brush.horizontalGradient(listOf(Color(0xFFFBBF24), Color(0xFFFB7185)))),
                    )
                }
            }
        }
        AnimatedVisibility(visible = showAct4, enter = fadeIn() + slideInVertically { 24 }) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassTile(NumberFormat.getIntegerInstance().format(s.bitsBalance), stringResource(R.string.wrapped_bits_balance), Modifier.weight(1f))
                GlassTile(s.achievementsCount.toString(), stringResource(R.string.wrapped_achievements), Modifier.weight(1f))
            }
        }
    }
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
    if (isTeaser) {
        TeaserCenter(stringResource(R.string.wrapped_slide5_kicker), stringResource(R.string.wrapped_teaser5))
        return
    }
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.wrapped_slide5_kicker).uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(0.7f))
            Text(stringResource(R.string.wrapped_slide5_title), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
        Spacer(Modifier.height(12.dp))
        if (resolvedCard != null) {
            VlIdCard(
                card = resolvedCard,
                person = person,
                width = 300.dp,
                emojis = emojis,
                interactive = true,
            )
        } else {
            GlassTile(stringResource(R.string.wrapped_default_skin), stringResource(R.string.wrapped_active_skin), Modifier.fillMaxWidth())
        }
        AnimatedVisibility(visible = showAct3, enter = fadeIn() + slideInVertically { 24 }) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassTile(soc.giftsSent.toString(), stringResource(R.string.wrapped_gifts_sent), Modifier.weight(1f))
                GlassTile(soc.giftsReceived.toString(), stringResource(R.string.wrapped_gifts_received), Modifier.weight(1f))
            }
        }
        val group = data.messaging.topGroup
        AnimatedVisibility(visible = showAct4 && group != null, enter = fadeIn() + slideInVertically { 24 }) {
            if (group != null) {
                GlassTile(group.name, "${stringResource(R.string.wrapped_top_group)} • ${group.count}", Modifier.fillMaxWidth().padding(top = 10.dp))
            }
        }
    }
}

@Composable
private fun SlideFinale(
    data: WrappedData,
    archetype: WrappedArchetype,
    activeMode: IdMode,
    sceneMs: Long,
    isPreview: Boolean,
    hasFrostGift: Boolean,
    sharing: Boolean,
    posterGraphicsLayer: androidx.compose.ui.graphics.layer.GraphicsLayer,
    onShare: () -> Unit,
    onClaimFrost: () -> Unit,
) {
    if (sceneMs < 1900L) {
        TeaserCenter("VISORLINK ${data.year}", stringResource(R.string.wrapped_teaser6))
        return
    }
    val title = archetypeTitle(archetype)
    val desc = archetypeDesc(archetype)
    if (sceneMs < 3900L) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.wrapped_your_archetype).uppercase(), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, color = Color.White.copy(0.75f))
            Spacer(Modifier.height(10.dp))
            Text(title, fontSize = 36.sp, lineHeight = 40.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, color = Color.White)
            Spacer(Modifier.height(12.dp))
            Text(desc, fontSize = 15.sp, lineHeight = 21.sp, textAlign = TextAlign.Center, color = Color.White.copy(0.86f))
        }
        return
    }

    val km = ((data.signal.stepsTotal * 0.75) / 1000.0).let {
        if (it >= 10) it.roundToInt().toString() else String.format(Locale.US, "%.1f", it)
    }
    val topPeerName = data.messaging.topPeers.firstOrNull()?.displayName ?: "—"

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    posterGraphicsLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(posterGraphicsLayer)
                }
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(archetype.gradTop, archetype.gradMid, archetype.gradBot)))
                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
                .padding(20.dp),
        ) {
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
                    Text(
                        text = badge,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(Color.White.copy(alpha = 0.18f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                    Text("@${data.profile.username.ifBlank { "visorlink" }}", fontSize = 12.sp, color = Color.White.copy(0.8f))
                }
                Column {
                    Text(stringResource(R.string.wrapped_your_archetype), fontSize = 11.5.sp, color = Color.White.copy(0.75f))
                    Text(title, fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White)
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
                    Text(data.profile.displayName.ifBlank { "User" }, fontSize = 11.sp, color = Color.White.copy(0.7f))
                    Text("visorlink.org • ${data.year}", fontSize = 11.sp, color = Color.White.copy(0.7f))
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Button(
            onClick = onShare,
            enabled = !sharing,
            modifier = Modifier.fillMaxWidth().height(46.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0F172A)),
        ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.wrapped_share), fontWeight = FontWeight.Bold)
        }

        if (hasFrostGift) {
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onClaimFrost,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A5C94), contentColor = Color(0xFFF0F9FF)),
            ) {
                Icon(Icons.Default.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.wrapped_claim_frost_btn), fontWeight = FontWeight.Bold)
            }
        }

        if (isPreview) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.wrapped_preview_note), fontSize = 11.sp, color = Color.White.copy(0.58f), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun PosterCell(value: String, label: String, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.28f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
            .padding(10.dp),
    ) {
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
