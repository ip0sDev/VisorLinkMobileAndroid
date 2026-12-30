package org.visorlink.app.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Событие залпа искр/салюта на новогоднем Canvas (x, y в координатах окна; null — по центру). */
data class WinterBurstEvent(
    val x: Float? = null,
    val y: Float? = null,
    val count: Int = 22,
    val color: Color? = null,
)

/** Шина праздничных эффектов: гирлянда, попап и тап по талисману запускают искры. */
object WinterFxBus {
    internal val bursts = MutableSharedFlow<WinterBurstEvent>(extraBufferCapacity = 16)

    fun triggerFireworks(x: Float? = null, y: Float? = null, count: Int = 24, color: Color? = null) {
        bursts.tryEmit(WinterBurstEvent(x = x, y = y, count = count, color = color))
    }
}

/**
 * Хрустальный синтезатор гирлянды-ксилофона (чистая синусоида пентатоники с мягким затуханием,
 * один в один как Web Audio API в WinterGarland.jsx на вебе).
 */
object WinterSoundSynth {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val pentatonic = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.0, 1046.5, 1174.66, 1318.51)

    fun playBulbChime(index: Int) {
        val freq = pentatonic[abs(index) % pentatonic.size]
        scope.launch { playTone(doubleArrayOf(freq, freq * 2.0), durationMs = 420, volume = 0.16f) }
    }

    fun playFestiveChord() {
        scope.launch {
            playTone(doubleArrayOf(523.25, 659.25, 783.99, 1046.5), durationMs = 640, volume = 0.16f)
        }
    }

    private fun playTone(freqs: DoubleArray, durationMs: Int, volume: Float) {
        try {
            val sampleRate = 22050
            val numSamples = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(numSamples)
            val norm = 1.0 / freqs.size
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val attack = (i / 140.0).coerceAtMost(1.0)
                val decay = exp(-t * 7.2)
                var sample = 0.0
                for (fIdx in freqs.indices) {
                    val weight = if (fIdx == 0) 1.0 else 0.28
                    sample += sin(2.0 * PI * freqs[fIdx] * t) * weight
                }
                val value = (sample * norm * attack * decay * volume * Short.MAX_VALUE)
                    .roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                pcm[i] = value.toShort()
            }
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuf, pcm.size * 2))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 30L)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Звук декоративный
        }
    }
}

private class SnowFlake(
    var x: Float,
    var y: Float,
    val radius: Float,
    var vx: Float,
    var vy: Float,
    val alpha: Float,
    /** 0 — дальняя пыльца инея, 1 — мягкая снежинка/боке, 2 — 6-лучевой кристалл. */
    val kind: Int,
    /** 0.35..1.0 — глубина для параллакса, скорости и мягкости. */
    val depth: Float,
    val phase: Float,
    var rotation: Float,
    val rotSpeed: Float,
)

private class WinterSpark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val decay: Float,
    val radius: Float,
    val color: Color,
)

// Благородная ювелирная палитра «Северный хрусталь» (шампань, жемчуг, лунный лёд)
// вместо кричащего RGB-светофора — сохраняем имена для совместимости с WinterThemePromoDialog.
internal val GarlandPaletteDark = listOf(
    Color(0xFFF6E2B3), // тёплое шампанское
    Color(0xFFE1F3FF), // ледяной жемчуг
    Color(0xFF9ED8FF), // лунный сапфир
    Color(0xFFD8E6F5), // серебристый иней
)

internal val GarlandPaletteLight = listOf(
    Color(0xFFC79B50), // матовое шампанское золото
    Color(0xFF4CA4C6), // ледяной аквамарин
    Color(0xFF7CAEC4), // перламутровый иней
    Color(0xFF9AA8B5), // холодная платина
)

/**
 * Деликатный голографический крио-фон (порт `.chat-window::before` + `--ambient-aura` из `winter.css`):
 * - мягкая угловая северная аура, не спорящая с карточками и текстом
 * - медленно скользящий диагональный голографический блик (prism sheen)
 * - тончайшая микро-гравировка снежинок с радиальным затуханием к краям
 */
@Composable
fun WinterHolographicBackdrop(
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!enabled) return
    val isDark = VlTheme.tokens.isDark

    // Кэшируем градиенты и разреженную сетку кристаллов один раз при изменении размера экрана:
    // 0 рекомпозиций, 0 датчиков и 0 лишних пересчётов backdrop-блюра Haze на статичном экране.
    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@drawWithCache onDrawBehind { }

                val ice = if (isDark) Color(0xFF8CD9F8) else Color(0xFF3E8EB0)
                val pearl = if (isDark) Color(0xFFE8F4FF) else Color(0xFFBBDCEE)
                val champagne = if (isDark) Color(0xFFF6E2B3) else Color(0xFFC79B50)
                val auraTopAlpha = if (isDark) 0.12f else 0.055f
                val auraBotAlpha = if (isDark) 0.07f else 0.04f
                val holoAlpha = if (isDark) 0.048f else 0.032f

                val topAuraCenter = Offset(w * 0.86f, h * 0.08f)
                val topAuraRadius = w * 0.88f
                val topAuraBrush = Brush.radialGradient(
                    colors = listOf(ice.copy(alpha = auraTopAlpha), Color.Transparent),
                    center = topAuraCenter,
                    radius = topAuraRadius,
                )
                val botAuraCenter = Offset(w * 0.12f, h * 0.90f)
                val botAuraRadius = w * 0.78f
                val botAuraBrush = Brush.radialGradient(
                    colors = listOf(champagne.copy(alpha = auraBotAlpha), Color.Transparent),
                    center = botAuraCenter,
                    radius = botAuraRadius,
                )
                val sheenBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        ice.copy(alpha = holoAlpha * 0.85f),
                        pearl.copy(alpha = holoAlpha),
                        champagne.copy(alpha = holoAlpha * 0.55f),
                        Color.Transparent,
                    ),
                    start = Offset(-w * 0.15f, h * 0.12f),
                    end = Offset(w * 1.1f, h * 0.78f),
                )

                val tile = 180f * density
                val cols = (w / tile).toInt() + 1
                val rows = (h / tile).toInt() + 1
                val strokeColor = (if (isDark) Color(0xFFC5E8FA) else Color(0xFF2D7696))
                    .copy(alpha = if (isDark) 0.09f else 0.055f)
                val dotColor = champagne.copy(alpha = if (isDark) 0.10f else 0.06f)

                onDrawBehind {
                    drawCircle(brush = topAuraBrush, radius = topAuraRadius, center = topAuraCenter)
                    drawCircle(brush = botAuraBrush, radius = botAuraRadius, center = botAuraCenter)
                    drawRect(brush = sheenBrush)

                    for (r in 0..rows) {
                        for (c in 0..cols) {
                            val ox = c * tile
                            val oy = r * tile
                            drawCrystalSnowflake(
                                center = Offset(ox + tile * 0.28f, oy + tile * 0.30f),
                                arm = 8.5f * density,
                                color = strokeColor,
                                strokeW = 0.75f * density,
                                withBranches = false,
                            )
                            drawCircle(
                                color = dotColor,
                                radius = 1.15f * density,
                                center = Offset(ox + tile * 0.76f, oy + tile * 0.24f),
                            )
                        }
                    }
                }
            }
    )
}

/** Изящный 6-лучевой кристалл снежинки (опционально с мини-ветками на лучах). */
private fun DrawScope.drawCrystalSnowflake(
    center: Offset,
    arm: Float,
    color: Color,
    strokeW: Float,
    withBranches: Boolean = false,
) {
    val branchPos = arm * 0.62f
    val branchLen = arm * 0.30f
    for (k in 0 until 3) {
        val angleRad = (k * 60.0) * (PI / 180.0)
        val dx = cos(angleRad).toFloat()
        val dy = sin(angleRad).toFloat()
        drawLine(
            color = color,
            start = Offset(center.x - dx * arm, center.y - dy * arm),
            end = Offset(center.x + dx * arm, center.y + dy * arm),
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
        )
        if (withBranches) {
            val a1 = angleRad + 0.58
            val a2 = angleRad - 0.58
            for (side in intArrayOf(-1, 1)) {
                val bx = center.x + dx * branchPos * side
                val by = center.y + dy * branchPos * side
                drawLine(
                    color = color,
                    start = Offset(bx, by),
                    end = Offset(bx + cos(a1).toFloat() * branchLen * side, by + sin(a1).toFloat() * branchLen * side),
                    strokeWidth = strokeW * 0.85f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = color,
                    start = Offset(bx, by),
                    end = Offset(bx + cos(a2).toFloat() * branchLen * side, by + sin(a2).toFloat() * branchLen * side),
                    strokeWidth = strokeW * 0.85f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

/** Тонкая 4-лучевая звёздочка-искра для пиков мерцания на гирлянде. */
private fun DrawScope.drawTinySparkle(center: Offset, radius: Float, color: Color, strokeW: Float) {
    drawLine(color, Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), strokeW, StrokeCap.Round)
    drawLine(color, Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), strokeW, StrokeCap.Round)
}

/**
 * Невесомая морозная вуаль под топбаром второстепенных экранов (Лента, Дневник, Музыка, Настройки, Профиль):
 * вместо гирлянды и цветного страйпа — мягкий холодный воздух и деликатная хрустальная кромка с затуханием по краям.
 */
@Composable
fun WinterFrostEdge(
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!enabled) return
    val isDark = VlTheme.tokens.isDark
    val pearl = if (isDark) Color(0xFFDCEEFF) else Color(0xFFFFFFFF)
    val ice = if (isDark) Color(0xFF9ED8FF) else Color(0xFF6CB4D1)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .background(
                Brush.verticalGradient(
                    listOf(
                        ice.copy(alpha = if (isDark) 0.14f else 0.09f),
                        Color.Transparent,
                    )
                )
            )
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(0.75.dp)
                .background(
                    Brush.horizontalGradient(
                        0f to Color.Transparent,
                        0.20f to pearl.copy(alpha = if (isDark) 0.18f else 0.45f),
                        0.50f to ice.copy(alpha = if (isDark) 0.34f else 0.35f),
                        0.80f to pearl.copy(alpha = if (isDark) 0.18f else 0.45f),
                        1f to Color.Transparent,
                    )
                )
        )
    }
}

/**
 * Ювелирная интерактивная гирлянда-ксилофон («шампань и лёд» вместо пёстрого светофора).
 * Размещается под нижней кромкой топбара (`ChatListScreen` / `ChatScreen`).
 */
@Composable
fun WinterGarland(
    enabled: Boolean,
    modifier: Modifier = Modifier,
    bulbCount: Int = 11,
) {
    if (!enabled) return
    val tokens = VlTheme.tokens
    val isDark = tokens.isDark
    val reduceMotion = tokens.reduceMotion
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()

    val swings = remember(bulbCount) { List(bulbCount) { Animatable(0f) } }
    val flashes = remember(bulbCount) { mutableStateListOf<Float>().apply { repeat(bulbCount) { add(0f) } } }
    val rootOffset = remember { floatArrayOf(0f, 0f) }
    val lastDragIdx = remember { intArrayOf(-1) }

    // State читается только внутри Canvas (фаза рисования — 0 рекомпозиций/сек)
    val breatheState = if (!reduceMotion) {
        val transition = rememberInfiniteTransition(label = "garland_breathe")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(3400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "breathe",
        )
    } else {
        remember { mutableLongStateOf(0L) }
    }

    val palette = if (isDark) GarlandPaletteDark else GarlandPaletteLight

    fun triggerBulb(idx: Int, localX: Float, localY: Float) {
        if (idx !in 0 until bulbCount) return
        haptic.perform(HapticType.CLICK, true)
        WinterSoundSynth.playBulbChime(idx)
        val color = palette[idx % palette.size]
        WinterFxBus.triggerFireworks(
            x = rootOffset[0] + localX,
            y = rootOffset[1] + localY,
            count = 9,
            color = color,
        )
        scope.launch {
            flashes[idx] = 1f
            swings[idx].snapTo(if (idx % 2 == 0) 20f else -20f)
            swings[idx].animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.38f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            flashes[idx] = 0f
        }
    }

    val wirePathCache = remember { Path() }
    val wireBrushCache = remember(isDark) {
        val wc = if (isDark) Color(0xFFE1F3FF) else Color(0xFF1E3A52)
        Brush.horizontalGradient(
            0f to Color.Transparent,
            0.10f to wc.copy(alpha = if (isDark) 0.16f else 0.12f),
            0.50f to wc.copy(alpha = if (isDark) 0.22f else 0.16f),
            0.90f to wc.copy(alpha = if (isDark) 0.16f else 0.12f),
            1f to Color.Transparent,
        )
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                rootOffset[0] = pos.x
                rootOffset[1] = pos.y
            }
            .pointerInput(bulbCount) {
                detectTapGestures { offset ->
                    val pad = 12f * density
                    val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                    val idx = (((offset.x - pad) / usable) * bulbCount).toInt().coerceIn(0, bulbCount - 1)
                    triggerBulb(idx, offset.x, offset.y)
                }
            }
            .pointerInput(bulbCount) {
                detectHorizontalDragGestures(
                    onDragEnd = { lastDragIdx[0] = -1 },
                    onDragCancel = { lastDragIdx[0] = -1 },
                    onHorizontalDrag = { change, _ ->
                        val pad = 12f * density
                        val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                        val idx = (((change.position.x - pad) / usable) * bulbCount).toInt().coerceIn(0, bulbCount - 1)
                        if (idx != lastDragIdx[0]) {
                            lastDragIdx[0] = idx
                            triggerBulb(idx, change.position.x, change.position.y)
                        }
                    },
                )
            },
    ) {
        val w = size.width
        if (w <= 0f) return@Canvas
        val breathePhase = if (!reduceMotion) (breatheState.value as? Float ?: 0f) else 0f

        // Изящная серебристая нить с мягким затуханием к краям экрана
        val arcs = 5
        val arcW = w / arcs
        wirePathCache.reset()
        wirePathCache.moveTo(0f, 1.2f * density)
        for (s in 0 until arcs) {
            val x0 = s * arcW
            wirePathCache.quadraticTo(x0 + arcW * 0.5f, 7.2f * density, x0 + arcW, 1.4f * density)
        }
        val wireColor = if (isDark) Color(0xFFE1F3FF) else Color(0xFF1E3A52)
        drawPath(
            path = wirePathCache,
            brush = wireBrushCache,
            style = Stroke(width = 0.72f * density, cap = StrokeCap.Round),
        )

        val pad = 20f * density
        val usable = (w - pad * 2f).coerceAtLeast(1f)
        val step = usable / bulbCount

        for (i in 0 until bulbCount) {
            val cx = pad + step * (i + 0.5f)
            val edgeFade = ((minOf(cx, w - cx) / (w * 0.12f)).coerceIn(0f, 1f))
            val localWave = (cx / arcW) % 1f
            val wireY = 1.3f * density + (4f * localWave * (1f - localWave)) * 5.6f * density

            val color = palette[i % palette.size]
            val breathe = 0.38f + 0.57f * ((sin(breathePhase - i * 0.92f) + 1f) * 0.5f)
            val flash = flashes[i]
            val angle = swings[i].value

            rotate(degrees = angle, pivot = Offset(cx, wireY)) {
                val capW = 2.6f * density
                val capH = 2.0f * density
                drawRoundRect(
                    color = wireColor.copy(alpha = (if (isDark) 0.32f else 0.26f) * edgeFade),
                    topLeft = Offset(cx - capW * 0.5f, wireY),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(1f * density, 1f * density),
                )

                val scale = 1f + flash * 0.30f
                val bulbW = 4.6f * density * scale
                val bulbH = 6.8f * density * scale
                val bulbTop = wireY + capH - 0.4f * density
                val bulbCenter = Offset(cx, bulbTop + bulbH * 0.52f)

                // Без аллокаций Brush.radialGradient на каждый кадр
                val glowR = (10.0f + flash * 8f) * density
                val glowAlpha = (((if (isDark) 0.34f else 0.18f) * breathe + flash * 0.42f) * edgeFade).coerceIn(0f, 0.85f)
                drawCircle(
                    color = color.copy(alpha = glowAlpha * 0.36f),
                    radius = glowR,
                    center = bulbCenter,
                )
                drawOval(
                    color = color.copy(alpha = ((breathe + flash * 0.45f) * edgeFade).coerceIn(0.28f, 1f)),
                    topLeft = Offset(cx - bulbW * 0.5f, bulbTop),
                    size = Size(bulbW, bulbH),
                )
                drawOval(
                    color = Color.White.copy(alpha = 0.72f * breathe * edgeFade),
                    topLeft = Offset(cx - bulbW * 0.24f, bulbTop + bulbH * 0.16f),
                    size = Size(bulbW * 0.28f, bulbH * 0.32f),
                )
                if (breathe > 0.82f || flash > 0.08f) {
                    val sparkleStrength = maxOf(((breathe - 0.82f) / 0.18f), flash).coerceIn(0f, 1f)
                    drawTinySparkle(
                        center = bulbCenter,
                        radius = (3.6f + sparkleStrength * 2.8f) * density,
                        color = Color.White.copy(alpha = sparkleStrength * 0.70f * edgeFade),
                        strokeW = 0.7f * density,
                    )
                }
            }
        }
    }
}

/**
 * Глобальный зимний оверлей «Северный хрусталь» поверх приложения:
 * - мягкая лунно-ледяная вуаль сверху (вместо жёсткого радужного 2dp страйпа)
 * - кинематографичный многослойный снегопад с боке и 6-лучевыми кристаллами
 * - Shake-to-Snowglobe + разлёт искр из WinterFxBus
 */
@Composable
fun WinterOverlay(
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!enabled) return

    val tokens = VlTheme.tokens
    val isDark = tokens.isDark
    val reduceMotion = tokens.reduceMotion
    val haptic = rememberHaptic()
    val context = LocalContext.current

    val topVeilBrush = remember(isDark) {
        val ice = if (isDark) Color(0xFF9ED8FF) else Color(0xFF5DAAC9)
        Brush.verticalGradient(
            0f to ice.copy(alpha = if (isDark) 0.11f else 0.065f),
            1f to Color.Transparent,
        )
    }
    val topEdgeBrush = remember(isDark) {
        val ice = if (isDark) Color(0xFF9ED8FF) else Color(0xFF5DAAC9)
        val pearl = if (isDark) Color(0xFFEAF5FF) else Color(0xFFFFFFFF)
        val champagne = if (isDark) Color(0xFFF6E2B3) else Color(0xFFC79B50)
        Brush.horizontalGradient(
            0f to Color.Transparent,
            0.29f to pearl.copy(alpha = if (isDark) 0.28f else 0.55f),
            0.58f to champagne.copy(alpha = if (isDark) 0.34f else 0.28f),
            0.81f to ice.copy(alpha = if (isDark) 0.26f else 0.32f),
            1f to Color.Transparent,
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (!reduceMotion) {
            WinterSnowCanvas(
                context = context,
                isDark = isDark,
                onShake = {
                    haptic.perform(HapticType.SUCCESS, true)
                    WinterSoundSynth.playFestiveChord()
                },
            )
        }

        // Статичный отсвет лунного инея сверху (без бесконечной рекомпозиции оверлея)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(14.dp)
                .background(topVeilBrush)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(0.8.dp)
                    .background(topEdgeBrush)
            )
        }
    }
}

@Composable
private fun WinterSnowCanvas(
    context: Context,
    isDark: Boolean,
    onShake: () -> Unit,
) {
    val flakes = remember { mutableListOf<SnowFlake>() }
    val sparks = remember { mutableListOf<WinterSpark>() }
    val pendingBursts = remember { mutableListOf<WinterBurstEvent>() }
    val sensorState = remember { floatArrayOf(0f, 0f) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var frameDt by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(Unit) {
        WinterFxBus.bursts.collect { burst ->
            synchronized(pendingBursts) {
                pendingBursts.add(burst)
            }
        }
    }

    DisposableEffect(context) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (manager == null || accel == null) {
            onDispose { }
        } else {
            var lastShakeMs = 0L
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val ax = event.values[0]
                    val ay = event.values[1]
                    val az = event.values[2]
                    sensorState[0] = (-ax / 9.81f).coerceIn(-1.2f, 1.2f)

                    val gForce = sqrt(ax * ax + ay * ay + az * az) / SensorManager.GRAVITY_EARTH
                    val now = System.currentTimeMillis()
                    if (gForce > 2.35f && now - lastShakeMs > 2400L) {
                        lastShakeMs = now
                        sensorState[1] = 1f
                        onShake()
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            manager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
            onDispose { manager.unregisterListener(listener) }
        }
    }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (isActive) {
            withFrameNanos { frameNanos ->
                frameDt = if (lastNanos == 0L) {
                    1f
                } else {
                    ((frameNanos - lastNanos) / 16_666_667f).coerceIn(0.25f, 3f)
                }
                lastNanos = frameNanos
                frameTick++
            }
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        @Suppress("UNUSED_VARIABLE")
        val tick = frameTick
        val dt = frameDt

        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        if (flakes.isEmpty()) {
            repeat(24) {
                val roll = Random.nextFloat()
                val kind = when {
                    roll < 0.45f -> 0 // дальняя пыльца инея
                    roll < 0.82f -> 1 // мягкий средний / боке-снег
                    else -> 2         // 6-лучевой кристалл
                }
                val depth = when (kind) {
                    0 -> 0.35f + Random.nextFloat() * 0.25f
                    1 -> 0.55f + Random.nextFloat() * 0.45f
                    else -> 0.65f + Random.nextFloat() * 0.35f
                }
                flakes.add(
                    SnowFlake(
                        x = Random.nextFloat() * w,
                        y = Random.nextFloat() * h,
                        radius = when (kind) {
                            0 -> (1.0f + Random.nextFloat() * 1.1f) * density
                            1 -> (2.0f + Random.nextFloat() * 2.6f) * density
                            else -> (3.0f + Random.nextFloat() * 2.0f) * density
                        },
                        vx = (Random.nextFloat() - 0.5f) * 0.42f * density * depth,
                        vy = (0.45f + 0.85f * depth) * density,
                        alpha = when (kind) {
                            0 -> if (isDark) (0.14f + Random.nextFloat() * 0.18f) else (0.10f + Random.nextFloat() * 0.14f)
                            1 -> if (isDark) (0.18f + Random.nextFloat() * 0.26f) else (0.14f + Random.nextFloat() * 0.20f)
                            else -> if (isDark) (0.24f + Random.nextFloat() * 0.28f) else (0.16f + Random.nextFloat() * 0.20f)
                        },
                        kind = kind,
                        depth = depth,
                        phase = Random.nextFloat() * 2f * PI.toFloat(),
                        rotation = Random.nextFloat() * 360f,
                        rotSpeed = (Random.nextFloat() - 0.5f) * 0.38f,
                    )
                )
            }
        }

        val burstsCopy = synchronized(pendingBursts) {
            if (pendingBursts.isEmpty()) null
            else pendingBursts.toList().also { pendingBursts.clear() }
        }
        if (burstsCopy != null) {
            val defaultPalette = listOf(Color(0xFFFFFFFF), Color(0xFFE1F3FF), Color(0xFFF6E2B3), Color(0xFF9ED8FF))
            for (b in burstsCopy) {
                val cx = b.x ?: (w * 0.5f)
                val cy = b.y ?: (h * 0.38f)
                repeat(b.count) { i ->
                    val ang = (2f * PI.toFloat() * i) / b.count + (Random.nextFloat() - 0.5f) * 0.4f
                    val spd = (1.6f + Random.nextFloat() * 3.8f) * density
                    sparks.add(
                        WinterSpark(
                            x = cx,
                            y = cy,
                            vx = cos(ang) * spd,
                            vy = sin(ang) * spd - 0.7f * density,
                            life = 1f,
                            decay = 0.024f + Random.nextFloat() * 0.016f,
                            radius = (1.5f + Random.nextFloat() * 1.8f) * density,
                            color = b.color ?: defaultPalette[i % defaultPalette.size],
                        )
                    )
                }
            }
        }

        if (sensorState[1] >= 0.99f) {
            sensorState[1] = 0.95f
            for (f in flakes) {
                f.vx = (Random.nextFloat() - 0.5f) * 9f * density * f.depth
                f.vy = -(2.0f + Random.nextFloat() * 4.8f) * density * f.depth
            }
            val palette = listOf(Color(0xFFFFFFFF), Color(0xFFE1F3FF), Color(0xFFF6E2B3))
            repeat(26) { i ->
                val ang = (2f * PI.toFloat() * i) / 26f + (Random.nextFloat() - 0.5f) * 0.35f
                val spd = (2.0f + Random.nextFloat() * 4.2f) * density
                sparks.add(
                    WinterSpark(
                        x = w * 0.5f,
                        y = h * 0.42f,
                        vx = cos(ang) * spd,
                        vy = sin(ang) * spd - 1.1f * density,
                        life = 1f,
                        decay = 0.019f + Random.nextFloat() * 0.014f,
                        radius = (1.7f + Random.nextFloat() * 2.0f) * density,
                        color = palette[i % palette.size],
                    )
                )
            }
        } else {
            sensorState[1] *= 0.96f
        }

        val tiltWind = sensorState[0] * 1.0f * density
        val baseColor = if (isDark) Color(0xFFEAF6FF) else Color(0xFF4A82A8)

        for (f in flakes) {
            if (sensorState[1] > 0.05f) {
                f.vy += 0.14f * dt * density * f.depth
                f.vx *= 0.94f
            } else {
                val targetVy = (0.48f + 0.90f * f.depth) * density
                f.vy += (targetVy - f.vy) * 0.08f
            }

            f.y += f.vy * dt
            f.x += (f.vx + tiltWind * f.depth + sin(f.y * 0.0085f + f.phase) * 0.36f * density * f.depth) * dt
            f.rotation += f.rotSpeed * dt

            if (f.y > h + 16f) {
                f.y = -14f
                f.x = Random.nextFloat() * w
            } else if (f.y < -22f) {
                f.y = h + 10f
                f.x = Random.nextFloat() * w
            }
            if (f.x < -16f) f.x = w + 12f
            if (f.x > w + 16f) f.x = -12f

            val c = baseColor.copy(alpha = f.alpha)
            when (f.kind) {
                0 -> drawCircle(c, radius = f.radius, center = Offset(f.x, f.y))
                // 2 простых круга вместо Brush.radialGradient — 0 аллокаций нативных шейдеров на кадр
                1 -> {
                    drawCircle(c.copy(alpha = f.alpha * 0.32f), radius = f.radius * 1.45f, center = Offset(f.x, f.y))
                    drawCircle(c, radius = f.radius * 0.72f, center = Offset(f.x, f.y))
                }
                else -> drawCrystalSnowflake(
                    center = Offset(f.x, f.y),
                    arm = f.radius * 1.15f,
                    color = c,
                    strokeW = 0.85f * density,
                    withBranches = false,
                )
            }
        }

        val it = sparks.listIterator()
        while (it.hasNext()) {
            val s = it.next()
            s.x += s.vx * dt
            s.y += s.vy * dt
            s.vy += 0.08f * dt * density
            s.vx *= 0.97f
            s.life -= s.decay * dt
            if (s.life <= 0f) {
                it.remove()
            } else {
                drawCircle(
                    color = s.color.copy(alpha = s.life.coerceIn(0f, 1f)),
                    radius = s.radius * s.life,
                    center = Offset(s.x, s.y),
                )
            }
        }
    }
}
