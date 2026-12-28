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
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RocketLaunch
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LayerOutsets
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
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.visorlink.app.R
import org.visorlink.app.data.repository.FlagsRepository
import org.visorlink.app.data.repository.NewYearBitsClaimResult
import org.visorlink.app.data.repository.NewYearBitsRepository
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.ui.wrapped.WrappedActionButton
import org.visorlink.app.ui.wrapped.WrappedCircleControl
import org.visorlink.app.ui.wrapped.WrappedGlassCard
import org.visorlink.app.ui.wrapped.WrappedHdrState
import org.visorlink.app.ui.wrapped.WrappedSoundEngine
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
import kotlin.math.ceil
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

private const val HOLD_DURATION_SEC = 5.2f

/**
 * Хранит флаг автозапуска новогоднего показа в текущей сессии приложения,
 * чтобы 31 декабря показ открывался автоматически ровно один раз при входе.
 */
object NewYearBitsAutoLaunch {
    @Volatile
    private var shownForUid: String? = null

    fun markShown(uid: String) {
        shownForUid = uid
    }

    fun wasShown(uid: String): Boolean = shownForUid == uid
}

/**
 * Хранит флаг автопоказа отдельного попапа `2026_visual_refresh_final` в текущей сессии.
 */
object VisualRefreshFinalAutoLaunch {
    @Volatile
    private var shown: Boolean = false

    fun markShown() {
        shown = true
    }

    fun wasShown(): Boolean = shown

    fun reset() {
        shown = false
    }
}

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

    float3 baseBg = mix(float3(0.016, 0.025, 0.068), float3(0.048, 0.034, 0.018), clamp(uEnergy * 0.42, 0.0, 0.42));
    float3 colGold = float3(1.00, 0.80, 0.34);
    float3 colIce  = float3(0.38, 0.78, 1.00);
    float3 colWarm = float3(1.00, 0.93, 0.74);

    float3 col = baseBg;
    col += colGold * ribbonGold * (0.28 + uEnergy * 0.26);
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
 * на движке VisorLink Wrapped: плавный интро-занавес с золотой HDR-ёлкой, минимальный звук,
 * личное поздравление от IposDev, 5-секундное удержание с фоновым начислением и ракетные салюты.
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
    flagsRepository: FlagsRepository = koinInject(),
) {
    val hdr = rememberWrappedHdrState()
    val blurReady = rememberWrappedBlurReady()
    val hazeState = remember { HazeState() }
    val tilt by rememberWrappedDeviceTilt()
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()
    val appFlags by flagsRepository.flags.collectAsStateWithLifecycle()

    // Если сегодня выставленное число в Hermes `2026_visual_refresh_final` и обновление ещё не принято —
    // добавляем 5-ю страницу (chapter == 4) сразу после вручения подарка.
    val showVisualRefreshPage = remember(appFlags.visualRefreshFinalDay, appFlags.visualRefreshFinalAccepted) {
        appFlags.isVisualRefreshFinalToday() && !appFlags.visualRefreshFinalAccepted
    }
    val totalChapters = if (showVisualRefreshPage) 5 else 4

    val introProgress = remember { Animatable(0f) }
    var introDone by remember { mutableStateOf(false) }

    var chapter by remember { mutableIntStateOf(0) } // 0: Путь VisorLink, 1: Пожелание IposDev, 2: Удержание 5с, 3: Гранд-финал, 4: Новый VisorLink
    var chapterProgress by remember { mutableFloatStateOf(0f) }
    var charge by remember { mutableFloatStateOf(0f) }
    var isHolding by remember { mutableStateOf(false) }
    var isFinalizing by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(false) }
    var alreadyClaimed by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var targetAmount by remember { mutableIntStateOf(NewYearBitsRepository.DEFAULT_AMOUNT) }

    var bgClaimDeferred by remember { mutableStateOf<Deferred<NewYearBitsClaimResult>?>(null) }
    var bgClaimCompleted by remember { mutableStateOf<NewYearBitsClaimResult?>(null) }

    val flashAnim = remember { Animatable(0f) }
    val countAnim = remember { Animatable(0f) }

    DisposableEffect(Unit) {
        onDispose { WrappedSoundEngine.stopAll() }
    }

    // Интро-занавес: плавное затемнение -> разгорается золотая HDR-ёлка -> переход к Главе 0
    LaunchedEffect(Unit) {
        WrappedSoundEngine.playSlidePad(0, muted = muted)
        introProgress.animateTo(1f, tween(2850, easing = LinearEasing))
        introDone = true
    }

    // Мягкий звук на переходах глав
    LaunchedEffect(chapter, introDone, muted) {
        if (!introDone || muted) return@LaunchedEffect
        when (chapter) {
            0 -> WrappedSoundEngine.playActChime(high = false, muted = false)
            1 -> WrappedSoundEngine.playSlidePad(2, muted = false)
            2 -> WrappedSoundEngine.playSlidePad(4, muted = false)
        }
    }

    fun ensureBackgroundClaim() {
        if (demoPreview || bgClaimDeferred != null || bgClaimCompleted != null) return
        bgClaimDeferred = scope.async {
            val res = repo.claim()
            bgClaimCompleted = res
            res
        }
    }

    fun finishReveal() {
        if (isFinalizing || chapter == 3) return
        isFinalizing = true
        errorMessage = null
        charge = 1f
        haptic.perform(HapticType.SUCCESS, true)
        scope.launch {
            try {
                var already = false
                if (!demoPreview) {
                    val res = bgClaimCompleted ?: run {
                        ensureBackgroundClaim()
                        bgClaimDeferred!!.await()
                    }
                    already = res.already
                    targetAmount = res.amount
                }
                alreadyClaimed = already
                chapter = 3
                if (!demoPreview) onClaimed()
                WrappedSoundEngine.playImpact(muted)
                launch {
                    delay(240L)
                    WrappedSoundEngine.playFinaleArpeggio(muted)
                }
                launch {
                    flashAnim.snapTo(1f)
                    flashAnim.animateTo(0f, tween(850, easing = EaseOutCubic))
                }
                launch {
                    countAnim.snapTo(0f)
                    countAnim.animateTo(1f, tween(1650, easing = EaseOutCubic))
                }
            } catch (e: Exception) {
                bgClaimDeferred = null
                isFinalizing = false
                isHolding = false
                charge = 0f
                errorMessage = e.message ?: "Не удалось получить подарок"
            }
        }
    }

    // Авто-прогресс глав 0 и 1 после интро-ёлки
    LaunchedEffect(chapter, introDone) {
        if (!introDone) return@LaunchedEffect
        if (chapter > 1) {
            chapterProgress = if (chapter == 3) 1f else charge
            return@LaunchedEffect
        }
        val durationMs = if (chapter == 0) 5800L else 5600L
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

    // 5.2-секундное удержание в главе 2 с нарастающим хаптиком, звуком и фоновым вызовом функции
    LaunchedEffect(chapter, isHolding, isFinalizing) {
        if (chapter != 2 || isFinalizing) return@LaunchedEffect
        if (isHolding) {
            WrappedSoundEngine.playRiser(muted)
        }
        var lastNanos = withFrameNanos { it }
        var lastHapticBucket = (charge * 14f).toInt()
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = now
            val next = if (isHolding) {
                (charge + dt / HOLD_DURATION_SEC).coerceAtMost(1f)
            } else {
                (charge - dt * 0.65f).coerceAtLeast(0f)
            }
            charge = next
            if (isHolding && next >= 0.12f) {
                ensureBackgroundClaim()
            }
            val bucket = (next * 14f).toInt()
            if (isHolding && bucket > lastHapticBucket && bucket in 1..13) {
                lastHapticBucket = bucket
                haptic.perform(if (next > 0.72f) HapticType.SELECTION else HapticType.CLICK, true)
            }
            if (next >= 1f && isHolding) {
                finishReveal()
                break
            }
            if (!isHolding && next <= 0f) break
        }
    }

    val formattedCount = remember(countAnim.value, targetAmount) {
        val current = (targetAmount * countAnim.value).toInt()
        NumberFormat.getIntegerInstance(Locale.getDefault()).format(current)
    }

    val curtainAlpha = if (!introDone) {
        (introProgress.value / 0.18f).coerceIn(0f, 1f)
    } else 1f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = curtainAlpha }
            .background(Color(0xFF040711))
    ) {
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

        // 2. Интро-занавес: плавно разгорающаяся ёлка на золотом HDR-фоне
        if (!introDone) {
            NewYearIntroTreeCurtain(
                progress = introProgress.value,
                hdr = hdr,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // 3. HDR-вспышка при вскрытии подарка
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

        // 4. Основной интерфейс 4-главного показа
        if (introDone) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Верхняя панель: 4 сегмента прогресса + бейдж + звук + закрытие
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
                        repeat(totalChapters) { idx ->
                            val frac = when {
                                idx < chapter -> 1f
                                idx == chapter -> if (idx == 2) charge else if (idx >= 3) 1f else chapterProgress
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

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WrappedCircleControl(
                                icon = if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                hazeState = hazeState,
                                blurReady = blurReady,
                                hdr = hdr,
                                accent = NY_GOLD,
                                onClick = {
                                    muted = !muted
                                    if (muted) WrappedSoundEngine.stopAll()
                                },
                            )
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
                                    stringResource(R.string.ny_bits_ch1_line2) to Color.White.copy(alpha = 0.80f),
                                    stringResource(R.string.ny_bits_ch1_line3) to NY_CHAMPAGNE.hdrBoost(hdr, 1.35f),
                                ),
                                hazeState = hazeState,
                                blurReady = blurReady,
                                hdr = hdr,
                            )

                            2 -> IgniteMidnightChapter(
                                charge = charge,
                                isHolding = isHolding,
                                isFinalizing = isFinalizing,
                                errorMessage = errorMessage,
                                hdr = hdr,
                                onHoldingChanged = { holding -> isHolding = holding },
                            )

                            3 -> GrandFinaleChapter(
                                formattedCount = formattedCount,
                                tilt = tilt,
                                demoPreview = demoPreview,
                                alreadyClaimed = alreadyClaimed,
                                hazeState = hazeState,
                                blurReady = blurReady,
                                hdr = hdr,
                            )

                            else -> VisualRefreshFinalChapter(
                                hazeState = hazeState,
                                blurReady = blurReady,
                                hdr = hdr,
                            )
                        }
                    }
                }

                // Нижняя панель действий: на странице подарка (глава 2) кнопки снизу НЕТ!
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

                        3 -> WrappedActionButton(
                            hazeState = hazeState,
                            blurReady = blurReady,
                            hdr = hdr,
                            primary = true,
                            accent = NY_GOLD,
                            gradient = listOf(NY_CHAMPAGNE.hdrBoost(hdr, 1.3f), NY_GOLD.hdrBoost(hdr, 1.4f), NY_AMBER),
                            onClick = {
                                if (showVisualRefreshPage) {
                                    haptic.perform(HapticType.CLICK, true)
                                    WrappedSoundEngine.playActChime(high = true, muted = muted)
                                    chapter = 4
                                } else {
                                    onDismiss()
                                }
                            },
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

                        4 -> WrappedActionButton(
                            hazeState = hazeState,
                            blurReady = blurReady,
                            hdr = hdr,
                            primary = true,
                            accent = NY_ICE,
                            gradient = listOf(NY_CHAMPAGNE.hdrBoost(hdr, 1.35f), NY_GOLD.hdrBoost(hdr, 1.45f), NY_ICE.hdrBoost(hdr, 1.35f)),
                            onClick = {
                                haptic.perform(HapticType.SUCCESS, true)
                                flagsRepository.acceptVisualRefreshFinal()
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RocketLaunch,
                                contentDescription = null,
                                tint = NY_INK_DARK,
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.visual_refresh_final_cta),
                                color = NY_INK_DARK,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                            )
                        }

                        else -> Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

/**
 * Плавная интро-сцена запуска: сначала мягкое затемнение, затем в центре разгорается
 * стилизованная ёлка на золотом HDR-фоне и растворяется в основной сцене.
 */
@Composable
private fun NewYearIntroTreeCurtain(
    progress: Float,
    hdr: WrappedHdrState,
    modifier: Modifier = Modifier,
) {
    // Появление 0.14..0.38, удержание 0.38..0.74, растворение 0.74..1.0
    val treeAlpha = when {
        progress < 0.14f -> 0f
        progress < 0.38f -> (progress - 0.14f) / 0.24f
        progress < 0.74f -> 1f
        else -> (1f - (progress - 0.74f) / 0.26f).coerceIn(0f, 1f)
    }
    val treeScale = when {
        progress < 0.38f -> 0.78f + 0.22f * ((progress - 0.14f).coerceAtLeast(0f) / 0.24f)
        progress < 0.74f -> 1f + 0.05f * ((progress - 0.38f) / 0.36f)
        else -> 1.05f + 0.30f * ((progress - 0.74f) / 0.26f)
    }

    Box(
        modifier = modifier
            .background(
                wrappedRadialGradient(
                    listOf(
                        NY_GOLD.hdrBoost(hdr, 1.65f).copy(alpha = 0.28f * treeAlpha),
                        Color(0xE80A0E1C).copy(alpha = 0.92f * treeAlpha),
                        Color(0xFA03060E).copy(alpha = treeAlpha),
                    )
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Золотой HDR-ореол рисуем на полноэкранном Canvas, чтобы его не обрезала
        // прямоугольная граница слоя Column (190×210 dp) при alpha/scale анимации.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glowRadius = 150.dp.toPx() * treeScale
            val glowCenter = Offset(size.width / 2f, size.height / 2f - 16.dp.toPx())
            drawCircle(
                brush = wrappedRadialGradient(
                    listOf(
                        NY_CHAMPAGNE.hdrBoost(hdr, 1.85f).copy(alpha = 0.58f * treeAlpha),
                        NY_GOLD.hdrBoost(hdr, 1.65f).copy(alpha = 0.28f * treeAlpha),
                        Color.Transparent,
                    ),
                    center = glowCenter,
                    radius = glowRadius,
                ),
                radius = glowRadius,
                center = glowCenter,
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.graphicsLayer {
                alpha = treeAlpha
                scaleX = treeScale
                scaleY = treeScale
                outsets = LayerOutsets(32.dp, 32.dp, 32.dp, 32.dp)
            },
        ) {
            Canvas(modifier = Modifier.size(width = 190.dp, height = 210.dp)) {
                val cx = size.width / 2f

                val treeBrush = wrappedVerticalGradient(
                    listOf(
                        NY_CHAMPAGNE.hdrBoost(hdr, 1.55f),
                        NY_GOLD.hdrBoost(hdr, 1.45f),
                        NY_AMBER,
                    )
                )

                // Звезда на макушке
                val starY = size.height * 0.12f
                val starR = 14.dp.toPx()
                val starPath = Path().apply {
                    for (i in 0 until 10) {
                        val r = if (i % 2 == 0) starR else starR * 0.45f
                        val a = (-PI / 2.0 + i * PI / 5.0).toFloat()
                        val px = cx + cos(a) * r
                        val py = starY + sin(a) * r
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(starPath, color = Color.White.hdrBoost(hdr, 1.95f))

                // 3 яруса стилизованной золотой ёлки
                fun drawTier(topY: Float, botY: Float, halfW: Float, alpha: Float) {
                    val p = Path().apply {
                        moveTo(cx, size.height * topY)
                        lineTo(cx + size.width * halfW, size.height * botY)
                        lineTo(cx - size.width * halfW, size.height * botY)
                        close()
                    }
                    drawPath(p, brush = treeBrush, alpha = alpha)
                }
                drawTier(0.19f, 0.42f, 0.20f, 0.96f)
                drawTier(0.34f, 0.63f, 0.30f, 0.92f)
                drawTier(0.51f, 0.84f, 0.40f, 0.88f)

                // Ствол
                val trunkW = 20.dp.toPx()
                val trunkH = 18.dp.toPx()
                drawRoundRect(
                    color = Color(0xFFB45309),
                    topLeft = Offset(cx - trunkW / 2f, size.height * 0.84f),
                    size = Size(trunkW, trunkH),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                )

                // HDR-огоньки на ёлке
                val ornaments = listOf(
                    Triple(0.50f, 0.32f, Color.White.hdrBoost(hdr, 1.9f)),
                    Triple(0.41f, 0.51f, NY_ICE.hdrBoost(hdr, 1.8f)),
                    Triple(0.60f, 0.54f, NY_CHAMPAGNE.hdrBoost(hdr, 1.9f)),
                    Triple(0.35f, 0.73f, NY_CHAMPAGNE.hdrBoost(hdr, 1.9f)),
                    Triple(0.53f, 0.71f, NY_PINK.hdrBoost(hdr, 1.8f)),
                    Triple(0.67f, 0.76f, NY_ICE.hdrBoost(hdr, 1.8f)),
                )
                for ((ox, oy, col) in ornaments) {
                    drawCircle(
                        color = col,
                        radius = 4.dp.toPx(),
                        center = Offset(size.width * ox, size.height * oy),
                    )
                }
            }

            Text(
                text = "VISORLINK • 31 ДЕКАБРЯ",
                color = NY_CHAMPAGNE.hdrBoost(hdr, 1.45f),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.4.sp,
            )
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
    isFinalizing: Boolean,
    errorMessage: String?,
    hdr: WrappedHdrState,
    onHoldingChanged: (Boolean) -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "ny_vault_shake")
    val shake by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(95, easing = LinearEasing), RepeatMode.Reverse),
        label = "shake",
    )
    val remainingSec = ceil((1f - charge) * HOLD_DURATION_SEC).toInt().coerceAtLeast(1)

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
        Spacer(Modifier.height(26.dp))

        Box(
            modifier = Modifier
                .size(226.dp)
                .pointerInput(isFinalizing) {
                    detectTapGestures(
                        onPress = {
                            if (!isFinalizing) {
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
                val glowRadius = size.minDimension * (0.50f + charge * 0.34f)
                drawCircle(
                    brush = wrappedRadialGradient(
                        listOf(
                            NY_GOLD.hdrBoost(hdr, 1.75f).copy(alpha = 0.35f + charge * 0.45f),
                            NY_ICE.hdrBoost(hdr, 1.35f).copy(alpha = 0.14f + charge * 0.16f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = glowRadius,
                    ),
                    radius = glowRadius,
                    center = center,
                )

                val strokePx = (4.5f + charge * 2.5f).dp.toPx()
                val ringDiameter = size.minDimension - 22.dp.toPx()
                val topLeft = Offset((size.width - ringDiameter) / 2f, (size.height - ringDiameter) / 2f)
                drawArc(
                    color = NY_CHAMPAGNE.copy(alpha = 0.22f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = Size(ringDiameter, ringDiameter),
                    style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round),
                )
                if (charge > 0.005f) {
                    drawArc(
                        brush = wrappedLinearGradient(
                            listOf(
                                NY_CHAMPAGNE.hdrBoost(hdr, 1.65f),
                                NY_GOLD.hdrBoost(hdr, 1.75f),
                                NY_ICE.hdrBoost(hdr, 1.55f),
                            )
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * charge,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(ringDiameter, ringDiameter),
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }
            }

            val coreShape = RoundedCornerShape(36.dp)
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .graphicsLayer {
                        val s = 1f + charge * 0.16f
                        scaleX = s
                        scaleY = s
                        rotationZ = if (isHolding || isFinalizing) shake * (2.5f + charge * 5.5f) else 0f
                    }
                    .clip(coreShape)
                    .background(
                        wrappedLinearGradient(
                            listOf(
                                NY_CHAMPAGNE.hdrBoost(hdr, 1.45f),
                                NY_GOLD.hdrBoost(hdr, 1.5f),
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
                        modifier = Modifier.size(46.dp),
                    )
                    Text(
                        text = when {
                            isFinalizing -> "…"
                            isHolding -> "${(charge * 100).toInt()}%"
                            else -> stringResource(R.string.ny_bits_hold_label).uppercase()
                        },
                        color = NY_INK_DARK,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            text = if (isHolding) {
                stringResource(R.string.ny_bits_hold_remaining, remainingSec)
            } else {
                stringResource(R.string.ny_bits_hold_hint)
            },
            color = Color.White.copy(alpha = 0.80f),
            fontSize = 14.sp,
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
                        text = "VISORLINK • IPOSDEV",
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
private fun VisualRefreshFinalChapter(
    hazeState: HazeState,
    blurReady: Boolean,
    hdr: WrappedHdrState,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.visual_refresh_final_eyebrow).uppercase(),
            color = NY_ICE.hdrBoost(hdr, 1.4f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.8.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.visual_refresh_final_title),
            color = NY_CHAMPAGNE.hdrBoost(hdr, 1.4f),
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
            accent = NY_ICE.hdrBoost(hdr, 1.4f),
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 24.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(
                            wrappedLinearGradient(
                                listOf(
                                    NY_CHAMPAGNE.hdrBoost(hdr, 1.45f),
                                    NY_GOLD.hdrBoost(hdr, 1.5f),
                                    NY_ICE.hdrBoost(hdr, 1.45f),
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = NY_INK_DARK,
                        modifier = Modifier.size(32.dp),
                    )
                }

                Text(
                    text = stringResource(R.string.visual_refresh_final_desc),
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 15.5.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * Отдельный полноэкранный попап `2026_visual_refresh_final`, который всплывает сам
 * после выставленного в Hermes числа (вне подарочного показа), пока пользователь не нажмёт «Поехали!».
 */
@Composable
fun VisualRefreshFinalDialog(
    onDismiss: () -> Unit,
    flagsRepository: FlagsRepository = koinInject(),
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val hdr = rememberWrappedHdrState()
        val blurReady = rememberWrappedBlurReady()
        val hazeState = remember { HazeState() }
        val tilt by rememberWrappedDeviceTilt()
        val haptic = rememberHaptic()

        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF040711))) {
            NewYearHdrBackdrop(
                chapter = 1,
                charge = 0.25f,
                tilt = tilt,
                hdr = hdr,
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(hazeState),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    WrappedCircleControl(
                        icon = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        hazeState = hazeState,
                        blurReady = blurReady,
                        hdr = hdr,
                        accent = NY_ICE,
                        onClick = onDismiss,
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    VisualRefreshFinalChapter(
                        hazeState = hazeState,
                        blurReady = blurReady,
                        hdr = hdr,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                ) {
                    WrappedActionButton(
                        hazeState = hazeState,
                        blurReady = blurReady,
                        hdr = hdr,
                        primary = true,
                        accent = NY_ICE,
                        gradient = listOf(NY_CHAMPAGNE.hdrBoost(hdr, 1.35f), NY_GOLD.hdrBoost(hdr, 1.45f), NY_ICE.hdrBoost(hdr, 1.35f)),
                        onClick = {
                            haptic.perform(HapticType.SUCCESS, true)
                            flagsRepository.acceptVisualRefreshFinal()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RocketLaunch,
                            contentDescription = null,
                            tint = NY_INK_DARK,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.visual_refresh_final_cta),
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

            val speedMult = 1f + charge * 2.5f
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
                b.y -= b.vy * dt * (1f + charge * 1.4f)
                if (b.y < -0.12f) {
                    b.y = 1.12f
                    b.x = rnd.nextFloat()
                }
            }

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

    val chargeCurve = charge * charge
    val energy = when (chapter) {
        2 -> 0.35f + charge * 0.65f + chargeCurve * 0.65f
        3 -> 1.05f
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
                    listOf(NY_GOLD.hdrBoost(hdr, 1.4f).copy(alpha = (0.22f * energy).coerceAtMost(0.45f)), Color.Transparent),
                    center = Offset(size.width * 0.3f, size.height * 0.25f),
                    radius = size.maxDimension * 0.55f,
                ),
                radius = size.maxDimension * 0.55f,
                center = Offset(size.width * 0.3f, size.height * 0.25f),
            )
            drawCircle(
                brush = wrappedRadialGradient(
                    listOf(NY_ICE.hdrBoost(hdr, 1.3f).copy(alpha = (0.18f * energy).coerceAtMost(0.38f)), Color.Transparent),
                    center = Offset(size.width * 0.78f, size.height * 0.34f),
                    radius = size.maxDimension * 0.50f,
                ),
                radius = size.maxDimension * 0.50f,
                center = Offset(size.width * 0.78f, size.height * 0.34f),
            )
        }

        for (b in bokehs) {
            val bx = (b.x * size.width) + sin(elapsedSec * 0.6f + b.phase) * 14.dp.toPx()
            val by = b.y * size.height
            val rPx = b.r.dp.toPx()
            val a = (0.045f + 0.04f * (0.5f + 0.5f * sin(elapsedSec * 1.1f + b.phase))) * (if (chapter == 3) 1.35f else 1f + charge * 0.7f)
            val baseCol = if (b.warm) NY_CHAMPAGNE.hdrBoost(hdr, 1.4f) else NY_ICE.hdrBoost(hdr, 1.3f)
            drawCircle(
                brush = wrappedRadialGradient(
                    listOf(baseCol.copy(alpha = a.coerceAtMost(0.22f)), Color.Transparent),
                    center = Offset(bx, by),
                    radius = rPx,
                ),
                radius = rPx,
                center = Offset(bx, by),
            )
        }

        for (f in flakes) {
            val twinkle = 0.45f + 0.55f * sin(elapsedSec * 2.4f + f.phase)
            val col = if (f.warm) NY_CHAMPAGNE.hdrBoost(hdr, 1.45f) else Color.White.hdrBoost(hdr, 1.25f)
            drawCircle(
                color = col.copy(alpha = 0.45f * twinkle),
                radius = f.r.dp.toPx(),
                center = Offset(f.x * size.width, f.y * size.height),
            )
        }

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
