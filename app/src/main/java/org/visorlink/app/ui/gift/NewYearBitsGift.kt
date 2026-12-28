package org.visorlink.app.ui.gift

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Toll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.visorlink.app.R
import org.visorlink.app.data.repository.NewYearBitsRepository
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.ui.wrapped.WrappedActionButton
import org.visorlink.app.ui.wrapped.WrappedCircleControl
import org.visorlink.app.ui.wrapped.WrappedGlassCard
import org.visorlink.app.ui.wrapped.WrappedHdrState
import org.visorlink.app.ui.wrapped.hdrBoost
import org.visorlink.app.ui.wrapped.rememberWrappedBlurReady
import org.visorlink.app.ui.wrapped.rememberWrappedDeviceTilt
import org.visorlink.app.ui.wrapped.rememberWrappedHdrState
import org.visorlink.app.ui.wrapped.wrappedLinearGradient
import org.visorlink.app.ui.wrapped.wrappedRadialGradient
import org.visorlink.app.ui.wrapped.wrappedVerticalGradient
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val NY_GOLD = Color(0xFFFFD166)
private val NY_CHAMPAGNE = Color(0xFFFFF1C1)
private val NY_AMBER = Color(0xFFF59E0B)
private val NY_ICE = Color(0xFF7DD3FC)
private val NY_PINK = Color(0xFFF472B6)
private val NY_AMETHYST = Color(0xFFA78BFA)
private val NY_INK_DARK = Color(0xFF1A1204)

/**
 * AGSL GPU-шейдер новогодней авроры (Android 13+):
 * тёплые золотые и шампань-ленты северного сияния + ледяные каустики + гироскоп-параллакс + вспышка зарядки.
 */
private const val NY_AURORA_AGSL = """
uniform float2 uRes;
uniform float uTime;
uniform float2 uTilt;
uniform float uEnergy;

half4 main(float2 fragCoord) {
    float2 safeRes = max(uRes, float2(1.0, 1.0));
    float2 uv = fragCoord / safeRes;
    float2 p = uv * 2.0 - float2(1.0, 1.0);
    p.x *= safeRes.x / safeRes.y;

    float2 q = p + uTilt * float2(0.18, -0.14);
    float t = uTime * 0.42;

    float w1 = sin(q.x * 2.0 + t + sin(q.y * 1.6 - t * 0.65));
    float w2 = cos(q.y * 2.2 - t * 0.78 + cos(q.x * 1.8 + t * 0.55));
    float ribbonGold = exp(-abs(q.y + 0.16 + 0.34 * w1) * (2.5 - uEnergy * 0.45));
    float ribbonIce  = exp(-abs(q.x * 0.58 - q.y * 0.52 + 0.36 * w2) * 2.35);

    float c1 = sin(q.x * 7.2 + t * 0.85 + w2 * 1.4);
    float c2 = cos(q.y * 7.2 - t * 0.65 + w1 * 1.4);
    float caustic = pow(clamp(0.5 + 0.5 * (c1 * c2), 0.0, 1.0), 4.5) * 0.14;

    float3 baseBg = mix(float3(0.016, 0.025, 0.068), float3(0.042, 0.032, 0.018), clamp(uEnergy * 0.4, 0.0, 0.4));
    float3 colGold = float3(1.00, 0.80, 0.34);
    float3 colIce  = float3(0.38, 0.78, 1.00);
    float3 colWarm = float3(1.00, 0.93, 0.74);

    float3 col = baseBg;
    col += colGold * ribbonGold * (0.28 + uEnergy * 0.24);
    col += colIce  * ribbonIce  * (0.20 + uEnergy * 0.10);
    col += colWarm * caustic    * (0.40 + ribbonGold * 0.55);

    float vig = clamp(1.0 - dot(uv - float2(0.5, 0.5), uv - float2(0.5, 0.5)) * 1.15, 0.28, 1.0);
    col *= vig;
    return half4(col, 1.0);
}
"""

private class NyFlake(
    var x: Float,
    var y: Float,
    val r: Float,
    val vy: Float,
    val vx: Float,
    val phase: Float,
    val warm: Boolean,
)

private class NyBokeh(
    var x: Float,
    var y: Float,
    val r: Float,
    val vy: Float,
    val phase: Float,
    val warm: Boolean,
)

private class NyRocket(
    var x: Float,
    var y: Float,
    val vx: Float,
    var vy: Float,
    val targetY: Float,
    val color: Color,
    val trail: ArrayDeque<Offset> = ArrayDeque(10),
)

private class NySpark(
    var x: Float,
    var y: Float,
    var px: Float,
    var py: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    var alpha: Float,
    val decay: Float,
    val size: Float,
    val isCoin: Boolean,
    var rot: Float,
    val spin: Float,
)

/**
 * Баннер новогоднего подарка 2000 Bits над списком чатов (активен 31 декабря).
 */
@Composable
fun NewYearBitsBanner(
    uid: String,
    onOpenReveal: () -> Unit,
    modifier: Modifier = Modifier,
    repo: NewYearBitsRepository = koinInject(),
) {
    var available by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun checkStatus() {
        scope.launch {
            available = repo.status().available
        }
    }

    LaunchedEffect(uid) {
        checkStatus()
        while (true) {
            delay(300_000L)
            checkStatus()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) checkStatus()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (!available) return

    val infiniteTransition = rememberInfiniteTransition(label = "ny_bits_banner_glow")
    val glow by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow",
    )

    val shape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(18.dp))
    val haptic = rememberHaptic()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(
                width = 1.2.dp,
                color = NY_GOLD.copy(alpha = 0.36f + 0.42f * glow),
                shape = shape,
            )
            .clickable {
                haptic.perform(HapticType.CLICK, true)
                onOpenReveal()
            }
            .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(VlTheme.tokens.shapes.adapt(CircleShape))
                    .background(Brush.linearGradient(listOf(NY_CHAMPAGNE, NY_GOLD, NY_AMBER))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CardGiftcard,
                    contentDescription = null,
                    tint = NY_INK_DARK,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.ny_bits_banner_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.ny_bits_banner_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = NY_GOLD,
            )
        }
    }
}

/**
 * Полноэкранный кинематографичный 4-главный новогодний показ 31 декабря (+2 000 Bits)
 * на движке VisorLink Wrapped: аппаратный HDR, AGSL-аврора, гироскоп, Haze-стекло и ракетные салюты.
 */
@Composable
fun NewYearBitsReveal(
    onDismiss: () -> Unit,
    onClaimed: () -> Unit = {},
    demoPreview: Boolean = false,
    repo: NewYearBitsRepository = koinInject(),
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        NewYearBitsStoryHost(
            onDismiss = onDismiss,
            onClaimed = onClaimed,
            demoPreview = demoPreview,
            repo = repo,
        )
    }
}

@Composable
private fun NewYearBitsStoryHost(
    onDismiss: () -> Unit,
    onClaimed: () -> Unit,
    demoPreview: Boolean,
    repo: NewYearBitsRepository,
) {
    val hdr = rememberWrappedHdrState()
    val blurReady = rememberWrappedBlurReady()
    val hazeState = remember { HazeState() }
    val tilt by rememberWrappedDeviceTilt()
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()

    var chapter by remember { mutableIntStateOf(0) } // 0: Вступление, 1: Пожелание, 2: Зажги полночь, 3: Гранд-финал
    var chapterProgress by remember { mutableFloatStateOf(0f) }
    var charge by remember { mutableFloatStateOf(0f) }
    var isHolding by remember { mutableStateOf(false) }
    var isClaiming by remember { mutableStateOf(false) }
    var alreadyClaimed by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var targetAmount by remember { mutableIntStateOf(NewYearBitsRepository.DEFAULT_AMOUNT) }

    val flashAnim = remember { Animatable(0f) }
    val countAnim = remember { Animatable(0f) }

    fun triggerReveal() {
        if (isClaiming || chapter == 3) return
        isClaiming = true
        errorMessage = null
        charge = 1f
        haptic.perform(HapticType.SUCCESS, true)
        scope.launch {
            val started = System.currentTimeMillis()
            try {
                var already = false
                if (!demoPreview) {
                    val res = repo.claim()
                    already = res.already
                    targetAmount = res.amount
                }
                val elapsed = System.currentTimeMillis() - started
                if (elapsed < 420L) delay(420L - elapsed)
                alreadyClaimed = already
                chapter = 3
                if (!demoPreview) onClaimed()
                launch {
                    flashAnim.snapTo(1f)
                    flashAnim.animateTo(0f, tween(820, easing = EaseOutCubic))
                }
                launch {
                    countAnim.snapTo(0f)
                    countAnim.animateTo(1f, tween(1550, easing = EaseOutCubic))
                }
            } catch (e: Exception) {
                isClaiming = false
                isHolding = false
                charge = 0f
                errorMessage = e.message ?: "Не удалось получить подарок"
            }
        }
    }

    // Авто-прогресс глав 0 и 1 (как в Wrapped)
    LaunchedEffect(chapter) {
        if (chapter > 1) {
            chapterProgress = if (chapter == 3) 1f else charge
            return@LaunchedEffect
        }
        val durationMs = if (chapter == 0) 4600L else 5000L
        val startNanos = withFrameNanos { it }
        while (true) {
            val elapsedMs = (withFrameNanos { it } - startNanos) / 1_000_000f
            val p = (elapsedMs / durationMs).coerceIn(0f, 1f)
            chapterProgress = p
            if (p >= 1f) {
                chapter += 1
                break
            }
        }
    }

    // Интерактивная зарядка капсулы при удержании в главе 2 с нарастающим хаптиком
    LaunchedEffect(chapter, isHolding, isClaiming) {
        if (chapter != 2 || isClaiming) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        var lastTickBucket = -1
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = now
            val next = if (isHolding) (charge + dt * 0.90f).coerceAtMost(1f) else (charge - dt * 1.45f).coerceAtLeast(0f)
            charge = next
            val bucket = (next * 6f).toInt()
            if (isHolding && bucket > lastTickBucket && bucket in 1..5) {
                lastTickBucket = bucket
                haptic.perform(HapticType.CLICK, true)
            }
            if (next >= 1f && isHolding) {
                triggerReveal()
                break
            }
            if (!isHolding && next <= 0f) break
        }
    }

    val formattedCount = remember(countAnim.value, targetAmount) {
        val current = (targetAmount * countAnim.value).toInt()
        NumberFormat.getIntegerInstance(Locale.getDefault()).format(current)
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF040711))) {
        // 1. Полноэкранный HDR-фон: AGSL аврора + снег + тёплое боке + ракетные салюты со шлейфами
        NewYearHdrBackdrop(
            chapter = chapter,
            charge = charge,
            tilt = tilt,
            hdr = hdr,
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState),
        )

        // 2. HDR-вспышка при вскрытии подарка
        if (flashAnim.value > 0.01f) {
            val flashAlpha = flashAnim.value
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        wrappedRadialGradient(
                            listOf(
                                Color.White.hdrBoost(hdr, 1.9f).copy(alpha = flashAlpha * 0.92f),
                                NY_GOLD.hdrBoost(hdr, 1.6f).copy(alpha = flashAlpha * 0.52f),
                                Color.Transparent,
                            )
                        )
                    )
            )
        }

        // 3. Основной интерфейс 4-главного показа
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Верхняя панель: 4 сегмента прогресса + бейдж + кнопка закрытия
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    repeat(4) { idx ->
                        val frac = when {
                            idx < chapter -> 1f
                            idx == chapter -> if (idx == 2) charge else chapterProgress
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(frac.coerceIn(0f, 1f))
                                    .background(
                                        wrappedLinearGradient(
                                            listOf(
                                                NY_CHAMPAGNE.hdrBoost(hdr, 1.35f),
                                                NY_GOLD.hdrBoost(hdr, 1.45f),
                                                NY_ICE.hdrBoost(hdr, 1.3f),
                                            )
                                        )
                                    ),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WrappedGlassCard(
                            hazeState = hazeState,
                            blurReady = blurReady,
                            hdr = hdr,
                            accent = NY_GOLD,
                            cornerRadius = 999.dp,
                            blurRadius = 16.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = NY_GOLD.hdrBoost(hdr, 1.4f),
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = stringResource(R.string.ny_bits_date_badge),
                                    color = NY_CHAMPAGNE,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                )
                            }
                        }

                        if (demoPreview) {
                            WrappedGlassCard(
                                hazeState = hazeState,
                                blurReady = blurReady,
                                hdr = hdr,
                                accent = NY_ICE,
                                cornerRadius = 999.dp,
                                blurRadius = 16.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = "DEMO",
                                    color = NY_ICE,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                )
                            }
                        }
                    }

                    WrappedCircleControl(
                        icon = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        hazeState = hazeState,
                        blurReady = blurReady,
                        hdr = hdr,
                        accent = NY_GOLD,
                        onClick = onDismiss,
                    )
                }
            }

            // Центральная сцена
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = chapter,
                    transitionSpec = {
                        (fadeIn(tween(420)) + slideInVertically(tween(460, easing = EaseOutCubic)) { it / 10 })
                            .togetherWith(fadeOut(tween(260)) + slideOutVertically(tween(260)) { -it / 16 })
                    },
                    label = "ny_bits_chapter",
                ) { step ->
                    when (step) {
                        0 -> StoryChapterView(
                            eyebrow = stringResource(R.string.ny_bits_ch0_eyebrow),
                            headline = stringResource(R.string.ny_bits_ch0_title),
                            lines = listOf(
                                stringResource(R.string.ny_bits_ch0_line1) to Color.White.copy(alpha = 0.92f),
                                stringResource(R.string.ny_bits_ch0_line2) to Color.White.copy(alpha = 0.74f),
                            ),
                            hazeState = hazeState,
                            blurReady = blurReady,
                            hdr = hdr,
                        )

                        1 -> StoryChapterView(
                            eyebrow = stringResource(R.string.ny_bits_ch1_eyebrow),
                            headline = stringResource(R.string.ny_bits_ch1_title),
                            lines = listOf(
                                stringResource(R.string.ny_bits_ch1_line1) to Color.White.copy(alpha = 0.92f),
                                stringResource(R.string.ny_bits_ch1_line2) to Color.White.copy(alpha = 0.76f),
                                stringResource(R.string.ny_bits_ch1_line3) to NY_CHAMPAGNE.hdrBoost(hdr, 1.35f),
                            ),
                            hazeState = hazeState,
                            blurReady = blurReady,
                            hdr = hdr,
                        )

                        2 -> IgniteMidnightChapter(
                            charge = charge,
                            isHolding = isHolding,
                            isClaiming = isClaiming,
                            errorMessage = errorMessage,
                            hdr = hdr,
                            onHoldingChanged = { holding -> isHolding = holding },
                        )

                        else -> GrandFinaleChapter(
                            formattedCount = formattedCount,
                            tilt = tilt,
                            demoPreview = demoPreview,
                            alreadyClaimed = alreadyClaimed,
                            hazeState = hazeState,
                            blurReady = blurReady,
                            hdr = hdr,
                        )
                    }
                }
            }

            // Нижняя панель действий WrappedActionButton
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 18.dp),
            ) {
                when (chapter) {
                    0, 1 -> WrappedActionButton(
                        hazeState = hazeState,
                        blurReady = blurReady,
                        hdr = hdr,
                        primary = false,
                        accent = NY_GOLD,
                        onClick = {
                            haptic.perform(HapticType.CLICK, true)
                            chapter += 1
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.ny_bits_next_cta),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = NY_CHAMPAGNE,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    2 -> WrappedActionButton(
                        hazeState = hazeState,
                        blurReady = blurReady,
                        hdr = hdr,
                        primary = true,
                        enabled = !isClaiming,
                        accent = NY_GOLD,
                        gradient = listOf(NY_CHAMPAGNE.hdrBoost(hdr, 1.3f), NY_GOLD.hdrBoost(hdr, 1.4f), NY_AMBER),
                        onClick = { triggerReveal() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = NY_INK_DARK,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                if (isClaiming) R.string.ny_bits_opening_cta else R.string.ny_bits_open_cta
                            ),
                            color = NY_INK_DARK,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                        )
                    }

                    else -> WrappedActionButton(
                        hazeState = hazeState,
                        blurReady = blurReady,
                        hdr = hdr,
                        primary = true,
                        accent = NY_GOLD,
                        gradient = listOf(NY_CHAMPAGNE.hdrBoost(hdr, 1.3f), NY_GOLD.hdrBoost(hdr, 1.4f), NY_AMBER),
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = NY_INK_DARK,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.ny_bits_done_cta),
                            color = NY_INK_DARK,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryChapterView(
    eyebrow: String,
    headline: String,
    lines: List<Pair<String, Color>>,
    hazeState: HazeState,
    blurReady: Boolean,
    hdr: WrappedHdrState,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = eyebrow.uppercase(),
            color = NY_GOLD.hdrBoost(hdr, 1.3f).copy(alpha = 0.88f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.8.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = headline,
            color = NY_CHAMPAGNE.hdrBoost(hdr, 1.35f),
            fontSize = 32.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.8).sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        WrappedGlassCard(
            hazeState = hazeState,
            blurReady = blurReady,
            hdr = hdr,
            accent = NY_GOLD,
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 22.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                lines.forEachIndexed { idx, (text, color) ->
                    Text(
                        text = text,
                        color = color,
                        fontSize = if (idx == 0) 16.sp else 14.5.sp,
                        lineHeight = 23.sp,
                        fontWeight = if (idx == lines.lastIndex && lines.size == 3) FontWeight.SemiBold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun IgniteMidnightChapter(
    charge: Float,
    isHolding: Boolean,
    isClaiming: Boolean,
    errorMessage: String?,
    hdr: WrappedHdrState,
    onHoldingChanged: (Boolean) -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "ny_vault_shake")
    val shake by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(110, easing = LinearEasing), RepeatMode.Reverse),
        label = "shake",
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.ny_bits_ch2_eyebrow).uppercase(),
            color = NY_GOLD.hdrBoost(hdr, 1.3f).copy(alpha = 0.88f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.8.sp,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.ny_bits_ch2_title),
            color = NY_CHAMPAGNE.hdrBoost(hdr, 1.35f),
            fontSize = 32.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.8).sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))

        Box(
            modifier = Modifier
                .size(210.dp)
                .pointerInput(isClaiming) {
                    detectTapGestures(
                        onPress = {
                            if (!isClaiming) {
                                onHoldingChanged(true)
                                tryAwaitRelease()
                                onHoldingChanged(false)
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val glowRadius = size.minDimension * (0.52f + charge * 0.20f)
                drawCircle(
                    brush = wrappedRadialGradient(
                        listOf(
                            NY_GOLD.hdrBoost(hdr, 1.65f).copy(alpha = 0.35f + charge * 0.35f),
                            NY_ICE.hdrBoost(hdr, 1.3f).copy(alpha = 0.14f + charge * 0.12f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = glowRadius,
                    ),
                    radius = glowRadius,
                    center = center,
                )

                val strokePx = 4.5.dp.toPx()
                val ringDiameter = size.minDimension - 22.dp.toPx()
                val topLeft = Offset((size.width - ringDiameter) / 2f, (size.height - ringDiameter) / 2f)
                drawArc(
                    color = NY_CHAMPAGNE.copy(alpha = 0.22f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = Size(ringDiameter, ringDiameter),
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
                if (charge > 0.005f) {
                    drawArc(
                        brush = wrappedLinearGradient(
                            listOf(
                                NY_CHAMPAGNE.hdrBoost(hdr, 1.6f),
                                NY_GOLD.hdrBoost(hdr, 1.7f),
                                NY_ICE.hdrBoost(hdr, 1.5f),
                            )
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * charge,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(ringDiameter, ringDiameter),
                        style = Stroke(width = strokePx + 1.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            val coreShape = RoundedCornerShape(34.dp)
            Box(
                modifier = Modifier
                    .size(124.dp)
                    .graphicsLayer {
                        val s = 1f + charge * 0.11f
                        scaleX = s
                        scaleY = s
                        rotationZ = if (isHolding || isClaiming) shake * 4f else 0f
                    }
                    .clip(coreShape)
                    .background(
                        wrappedLinearGradient(
                            listOf(
                                NY_CHAMPAGNE.hdrBoost(hdr, 1.4f),
                                NY_GOLD.hdrBoost(hdr, 1.45f),
                                NY_AMBER,
                            )
                        ),
                        coreShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CardGiftcard,
                        contentDescription = null,
                        tint = NY_INK_DARK,
                        modifier = Modifier.size(44.dp),
                    )
                    Text(
                        text = when {
                            isClaiming -> "…"
                            isHolding -> "${(charge * 100).toInt()}%"
                            else -> stringResource(R.string.ny_bits_hold_label).uppercase()
                        },
                        color = NY_INK_DARK,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.ny_bits_hold_hint),
            color = Color.White.copy(alpha = 0.78f),
            fontSize = 13.5.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        if (errorMessage != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.5.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun GrandFinaleChapter(
    formattedCount: String,
    tilt: Offset,
    demoPreview: Boolean,
    alreadyClaimed: Boolean,
    hazeState: HazeState,
    blurReady: Boolean,
    hdr: WrappedHdrState,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.ny_bits_ch3_eyebrow).uppercase(),
            color = NY_GOLD.hdrBoost(hdr, 1.45f),
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.8.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))

        // 3D-наклоняемая коллекционная HDR-карточка подарка (реагирует на гироскоп)
        WrappedGlassCard(
            hazeState = hazeState,
            blurReady = blurReady,
            hdr = hdr,
            accent = NY_GOLD.hdrBoost(hdr, 1.5f),
            cornerRadius = 30.dp,
            blurRadius = 26.dp,
            tintColor = Color(0x8810182E),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    rotationY = (tilt.x * 9f).coerceIn(-10f, 10f)
                    rotationX = (-tilt.y * 8f).coerceIn(-9f, 9f)
                    cameraDistance = 14f * density
                },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "VISORLINK NEW YEAR",
                        color = NY_CHAMPAGNE.copy(alpha = 0.80f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp,
                    )
                    Text(
                        text = "31.12.2026",
                        color = NY_CHAMPAGNE.copy(alpha = 0.80f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.2.sp,
                    )
                }

                Spacer(Modifier.height(18.dp))

                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(
                            wrappedLinearGradient(
                                listOf(
                                    NY_CHAMPAGNE.hdrBoost(hdr, 1.5f),
                                    NY_GOLD.hdrBoost(hdr, 1.6f),
                                    NY_AMBER,
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Toll,
                        contentDescription = null,
                        tint = NY_INK_DARK,
                        modifier = Modifier.size(32.dp),
                    )
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "+$formattedCount",
                        color = NY_CHAMPAGNE.hdrBoost(hdr, 1.75f),
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-1.6).sp,
                    )
                    Text(
                        text = "BITS",
                        color = NY_GOLD.hdrBoost(hdr, 1.55f),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.4.sp,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.ny_bits_wish_quote),
                    color = Color.White.copy(alpha = 0.90f),
                    fontSize = 14.5.sp,
                    lineHeight = 21.sp,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = when {
                        demoPreview -> stringResource(R.string.ny_bits_demo_desc)
                        alreadyClaimed -> stringResource(R.string.ny_bits_already_desc)
                        else -> stringResource(R.string.ny_bits_claimed_desc)
                    },
                    color = NY_ICE.copy(alpha = 0.86f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * Полноэкранный живой HDR-фон: AGSL-шейдер северного сияния (Android 13+) + падающий снег +
 * тёплое боке + непрерывные ракетные салюты со шлейфами в финальной главе.
 */
@Composable
private fun NewYearHdrBackdrop(
    chapter: Int,
    charge: Float,
    tilt: Offset,
    hdr: WrappedHdrState,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = VlTheme.tokens.reduceMotion
    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                RuntimeShader(NY_AURORA_AGSL)
            } catch (_: Throwable) {
                null
            }
        } else null
    }
    val shaderBrush = remember(shader) { shader?.let { ShaderBrush(it) } }

    var tick by remember { mutableIntStateOf(0) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }

    val rnd = remember { Random(20261231) }
    val flakes = remember {
        List(58) {
            NyFlake(
                x = rnd.nextFloat(),
                y = rnd.nextFloat(),
                r = 1.0f + rnd.nextFloat() * 2.4f,
                vy = 0.045f + rnd.nextFloat() * 0.095f,
                vx = (rnd.nextFloat() - 0.5f) * 0.025f,
                phase = rnd.nextFloat() * 6.28f,
                warm = rnd.nextFloat() < 0.36f,
            )
        }
    }
    val bokehs = remember {
        List(12) {
            NyBokeh(
                x = rnd.nextFloat(),
                y = rnd.nextFloat(),
                r = 26f + rnd.nextFloat() * 52f,
                vy = 0.015f + rnd.nextFloat() * 0.032f,
                phase = rnd.nextFloat() * 6.28f,
                warm = rnd.nextFloat() < 0.72f,
            )
        }
    }
    val rockets = remember { mutableListOf<NyRocket>() }
    val sparks = remember { mutableListOf<NySpark>() }
    var nextVolleySec by remember { mutableFloatStateOf(-1f) }

    val fwPalette = remember(hdr) {
        listOf(
            NY_GOLD.hdrBoost(hdr, 1.85f),
            NY_CHAMPAGNE.hdrBoost(hdr, 1.85f),
            NY_ICE.hdrBoost(hdr, 1.75f),
            NY_PINK.hdrBoost(hdr, 1.70f),
            NY_AMETHYST.hdrBoost(hdr, 1.65f),
            Color.White.hdrBoost(hdr, 1.90f),
        )
    }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        val start = withFrameNanos { it }
        var prev = start
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - prev) / 1_000_000_000f).coerceIn(0f, 0.05f)
            prev = now
            elapsedSec = (now - start) / 1_000_000_000f

            // Обновляем снег и боке в нормализованных координатах [0..1]
            val speedMult = 1f + charge * 1.5f
            for (f in flakes) {
                f.y += f.vy * dt * speedMult
                f.x += (f.vx + sin(elapsedSec * 0.9f + f.phase) * 0.012f) * dt
                if (f.y > 1.03f) {
                    f.y = -0.03f
                    f.x = rnd.nextFloat()
                }
                if (f.x < -0.03f) f.x = 1.03f else if (f.x > 1.03f) f.x = -0.03f
            }
            for (b in bokehs) {
                b.y -= b.vy * dt
                if (b.y < -0.12f) {
                    b.y = 1.12f
                    b.x = rnd.nextFloat()
                }
            }

            // В финальной главе запускаем и обновляем ракетные салюты
            if (chapter == 3) {
                fun explode(nx: Float, ny: Float, col: Color, count: Int) {
                    repeat(count) { i ->
                        val angle = (2.0 * PI * i / count + (rnd.nextFloat() - 0.5f) * 0.24).toFloat()
                        val spd = 0.16f + rnd.nextFloat() * 0.42f
                        val isCoin = rnd.nextFloat() < 0.20f
                        sparks.add(
                            NySpark(
                                x = nx,
                                y = ny,
                                px = nx,
                                py = ny,
                                vx = cos(angle) * spd,
                                vy = sin(angle) * spd - 0.05f,
                                color = if (isCoin) NY_GOLD.hdrBoost(hdr, 1.85f) else col,
                                alpha = 1f,
                                decay = 0.55f + rnd.nextFloat() * 0.45f,
                                size = if (isCoin) 4.5f + rnd.nextFloat() * 2.5f else 1.8f + rnd.nextFloat() * 2.2f,
                                isCoin = isCoin,
                                rot = rnd.nextFloat() * 360f,
                                spin = (rnd.nextFloat() - 0.5f) * 320f,
                            )
                        )
                    }
                }

                if (nextVolleySec < 0f) {
                    explode(0.50f, 0.42f, fwPalette[0], 72)
                    rockets.add(NyRocket(0.24f, 1.04f, 0.02f, -1.15f, 0.24f, fwPalette[2]))
                    rockets.add(NyRocket(0.76f, 1.04f, -0.02f, -1.18f, 0.22f, fwPalette[3]))
                    nextVolleySec = elapsedSec + 1.15f
                } else if (elapsedSec >= nextVolleySec) {
                    rockets.add(
                        NyRocket(
                            x = 0.16f + rnd.nextFloat() * 0.68f,
                            y = 1.04f,
                            vx = (rnd.nextFloat() - 0.5f) * 0.08f,
                            vy = -(0.95f + rnd.nextFloat() * 0.35f),
                            targetY = 0.16f + rnd.nextFloat() * 0.26f,
                            color = fwPalette[rnd.nextInt(fwPalette.size)],
                        )
                    )
                    nextVolleySec = elapsedSec + 1.25f + rnd.nextFloat() * 0.65f
                }

                val rIt = rockets.iterator()
                while (rIt.hasNext()) {
                    val r = rIt.next()
                    r.trail.addLast(Offset(r.x, r.y))
                    if (r.trail.size > 9) r.trail.removeFirst()
                    r.x += r.vx * dt
                    r.y += r.vy * dt
                    r.vy *= (1f - 0.35f * dt)
                    if (r.y <= r.targetY || r.vy > -0.18f) {
                        explode(r.x, r.y, r.color, 56)
                        rIt.remove()
                    }
                }

                val sIt = sparks.iterator()
                while (sIt.hasNext()) {
                    val p = sIt.next()
                    p.px = p.x
                    p.py = p.y
                    p.x += p.vx * dt
                    p.y += p.vy * dt
                    p.vx *= (1f - 1.15f * dt)
                    p.vy = p.vy * (1f - 1.15f * dt) + (if (p.isCoin) 0.28f else 0.20f) * dt
                    p.rot += p.spin * dt
                    p.alpha -= p.decay * dt
                    if (p.alpha <= 0f) sIt.remove()
                }
            }
            tick++
        }
    }

    val energy = when (chapter) {
        2 -> 0.35f + charge * 0.90f
        3 -> 1.0f
        else -> 0.45f
    }

    Canvas(modifier = modifier) {
        @Suppress("UNUSED_EXPRESSION")
        tick

        if (shader != null && shaderBrush != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            shader.setFloatUniform("uRes", size.width, size.height)
            shader.setFloatUniform("uTime", elapsedSec)
            shader.setFloatUniform("uTilt", tilt.x, tilt.y)
            shader.setFloatUniform("uEnergy", energy)
            drawRect(brush = shaderBrush)
        } else {
            drawRect(
                brush = wrappedVerticalGradient(
                    listOf(Color(0xFF050916), Color(0xFF0A142B), Color(0xFF040711))
                )
            )
            drawCircle(
                brush = wrappedRadialGradient(
                    listOf(NY_GOLD.hdrBoost(hdr, 1.4f).copy(alpha = 0.22f * energy), Color.Transparent),
                    center = Offset(size.width * 0.3f, size.height * 0.25f),
                    radius = size.maxDimension * 0.55f,
                ),
                radius = size.maxDimension * 0.55f,
                center = Offset(size.width * 0.3f, size.height * 0.25f),
            )
            drawCircle(
                brush = wrappedRadialGradient(
                    listOf(NY_ICE.hdrBoost(hdr, 1.3f).copy(alpha = 0.18f * energy), Color.Transparent),
                    center = Offset(size.width * 0.78f, size.height * 0.34f),
                    radius = size.maxDimension * 0.50f,
                ),
                radius = size.maxDimension * 0.50f,
                center = Offset(size.width * 0.78f, size.height * 0.34f),
            )
        }

        // Тёплое парящее боке
        for (b in bokehs) {
            val bx = (b.x * size.width) + sin(elapsedSec * 0.6f + b.phase) * 14.dp.toPx()
            val by = b.y * size.height
            val rPx = b.r.dp.toPx()
            val a = (0.045f + 0.04f * (0.5f + 0.5f * sin(elapsedSec * 1.1f + b.phase))) * (if (chapter == 3) 1.35f else 1f)
            val baseCol = if (b.warm) NY_CHAMPAGNE.hdrBoost(hdr, 1.4f) else NY_ICE.hdrBoost(hdr, 1.3f)
            drawCircle(
                brush = wrappedRadialGradient(
                    listOf(baseCol.copy(alpha = a), Color.Transparent),
                    center = Offset(bx, by),
                    radius = rPx,
                ),
                radius = rPx,
                center = Offset(bx, by),
            )
        }

        // Падающий снег и золотые искры
        for (f in flakes) {
            val twinkle = 0.45f + 0.55f * sin(elapsedSec * 2.4f + f.phase)
            val col = if (f.warm) NY_CHAMPAGNE.hdrBoost(hdr, 1.45f) else Color.White.hdrBoost(hdr, 1.25f)
            drawCircle(
                color = col.copy(alpha = 0.45f * twinkle),
                radius = f.r.dp.toPx(),
                center = Offset(f.x * size.width, f.y * size.height),
            )
        }

        // Ракеты салюта со шлейфами
        for (r in rockets) {
            val pts = r.trail
            for (i in 1 until pts.size) {
                val frac = i.toFloat() / pts.size
                drawLine(
                    color = r.color.copy(alpha = frac * 0.75f),
                    start = Offset(pts[i - 1].x * size.width, pts[i - 1].y * size.height),
                    end = Offset(pts[i].x * size.width, pts[i].y * size.height),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        // Искры салюта со шлейфами и золотые ромбы Bits
        for (p in sparks) {
            val a = p.alpha.coerceIn(0f, 1f)
            val cx = p.x * size.width
            val cy = p.y * size.height
            if (p.isCoin) {
                val rPx = p.size.dp.toPx()
                rotate(degrees = p.rot, pivot = Offset(cx, cy)) {
                    val path = Path().apply {
                        moveTo(cx, cy - rPx)
                        lineTo(cx + rPx * 0.72f, cy)
                        lineTo(cx, cy + rPx)
                        lineTo(cx - rPx * 0.72f, cy)
                        close()
                    }
                    drawPath(path = path, color = p.color.copy(alpha = a))
                }
            } else {
                drawLine(
                    color = p.color.copy(alpha = a),
                    start = Offset(p.px * size.width, p.py * size.height),
                    end = Offset(cx, cy),
                    strokeWidth = p.size.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}
