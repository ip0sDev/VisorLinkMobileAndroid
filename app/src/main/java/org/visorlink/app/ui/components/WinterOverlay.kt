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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import kotlinx.coroutines.android.awaitFrame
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
    val star: Boolean,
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

// Точная четвёрка оттенков из winter.css (.winter-bulb:nth-child(4n+...))
internal val GarlandPaletteDark = listOf(
    Color(0xFFFFD166), // тёплое шампанское золото
    Color(0xFF4FD8F7), // крио-циан
    Color(0xFFFF5C77), // зимняя ягода
    Color(0xFF5EEAD4), // хвоя / северная мята
)

internal val GarlandPaletteLight = listOf(
    Color(0xFFD97706),
    Color(0xFF0EA5E9),
    Color(0xFFE11D48),
    Color(0xFF0D9488),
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
    val tokens = VlTheme.tokens
    val isDark = tokens.isDark
    val reduceMotion = tokens.reduceMotion
    val context = LocalContext.current

    // Положение фокуса подсветки льда по датчику гравитации/акселерометра (гироскопический параллакс)
    var focusX by remember { mutableFloatStateOf(0f) }
    var focusY by remember { mutableFloatStateOf(0f) }

    DisposableEffect(context, reduceMotion) {
        if (reduceMotion) return@DisposableEffect onDispose {}
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            ?: return@DisposableEffect onDispose {}
        val sensor = manager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            ?: return@DisposableEffect onDispose {}
        var smoothX = 0f
        var smoothY = 0f
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val gx = (event.values[0] / SensorManager.GRAVITY_EARTH).coerceIn(-1f, 1f)
                // Нейтральный наклон телефона в руке ~45° (gy ≈ 0.55)
                val gy = ((event.values[1] / SensorManager.GRAVITY_EARTH) - 0.52f).coerceIn(-1f, 1f)
                val targetX = (-gx * 1.35f).coerceIn(-1f, 1f)
                val targetY = (gy * 1.35f).coerceIn(-1f, 1f)
                smoothX += (targetX - smoothX) * 0.12f
                smoothY += (targetY - smoothY) * 0.12f
                focusX = smoothX
                focusY = smoothY
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { manager.unregisterListener(listener) }
    }

    val sweep = if (!reduceMotion) {
        val transition = rememberInfiniteTransition(label = "winter_holo_sweep")
        val s by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(14000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "sweep",
        )
        s
    } else {
        0.5f
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val ice = if (isDark) Color(0xFF4FD8F7) else Color(0xFF0B789E)
        val warm = if (isDark) Color(0xFFFFD166) else Color(0xFFD97706)
        val auraTopAlpha = if (isDark) 0.14f else 0.07f
        val auraBotAlpha = if (isDark) 0.08f else 0.05f

        // Угловая северная аура (--ambient-aura-1 / --ambient-aura-2 из winter.css)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ice.copy(alpha = auraTopAlpha), Color.Transparent),
                center = Offset(w * 0.85f, h * 0.10f),
                radius = w * 0.85f,
            ),
            radius = w * 0.85f,
            center = Offset(w * 0.85f, h * 0.10f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(warm.copy(alpha = auraBotAlpha), Color.Transparent),
                center = Offset(w * 0.14f, h * 0.88f),
                radius = w * 0.78f,
            ),
            radius = w * 0.78f,
            center = Offset(w * 0.14f, h * 0.88f),
        )

        // Диагональный голографический шёлк (118°, смещается при наклоне телефона)
        val sheenOffset = (sweep - 0.5f) * w * 0.65f + focusX * w * 0.25f
        val holoAlpha = if (isDark) 0.055f else 0.038f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    ice.copy(alpha = holoAlpha),
                    Color.White.copy(alpha = holoAlpha * 0.85f),
                    warm.copy(alpha = holoAlpha * 0.7f),
                    Color(0xFFA5B4FC).copy(alpha = holoAlpha * 0.75f),
                    Color.Transparent,
                ),
                start = Offset(-w * 0.2f + sheenOffset, h * 0.15f),
                end = Offset(w * 1.1f + sheenOffset, h * 0.75f),
            )
        )

        // Тончайший паттерн снежинок и кристаллов льда с фокусом по гироскопу/наклону
        val tile = 116f * density
        val cols = (w / tile).toInt() + 1
        val rows = (h / tile).toInt() + 1
        val centerX = w * (0.5f + focusX * 0.36f)
        val centerY = h * (0.44f + focusY * 0.32f + 0.04f * sweep)
        val focusRadius = (w * 0.52f).coerceAtLeast(1f)
        val strokeBase = if (isDark) Color(0xFF9EE6FF) else Color(0xFF0B789E)
        val basePatternAlpha = if (isDark) 0.15f else 0.095f

        // Мягкое пятно ледяного фонарика в точке фокуса
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ice.copy(alpha = if (isDark) 0.085f else 0.045f), Color.Transparent),
                center = Offset(centerX, centerY),
                radius = focusRadius,
            ),
            radius = focusRadius,
            center = Offset(centerX, centerY),
        )

        for (r in 0..rows) {
            for (c in 0..cols) {
                val ox = c * tile
                val oy = r * tile
                val sx = ox + tile * 0.28f
                val sy = oy + tile * 0.28f
                val distFrac = (hypot(sx - centerX, sy - centerY) / focusRadius).coerceIn(0f, 1f)
                val mask = (1f - distFrac) * (1f - distFrac) * 0.88f + 0.12f
                val a = basePatternAlpha * mask
                if (a > 0.008f) {
                    drawMicroSnowflake(Offset(sx, sy), 9f * density, strokeBase.copy(alpha = a), 0.9f * density)
                    val sx2 = ox + tile * 0.76f
                    val sy2 = oy + tile * 0.72f
                    drawMicroSnowflake(Offset(sx2, sy2), 6.5f * density, strokeBase.copy(alpha = a * 0.75f), 0.8f * density)
                    drawCircle(
                        color = warm.copy(alpha = a * 1.3f),
                        radius = 1.2f * density,
                        center = Offset(ox + tile * 0.75f, oy + tile * 0.24f),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawMicroSnowflake(center: Offset, arm: Float, color: Color, strokeW: Float) {
    val diag = arm * 0.707f
    drawLine(color, Offset(center.x, center.y - arm), Offset(center.x, center.y + arm), strokeW, StrokeCap.Round)
    drawLine(color, Offset(center.x - arm, center.y), Offset(center.x + arm, center.y), strokeW, StrokeCap.Round)
    drawLine(color, Offset(center.x - diag, center.y - diag), Offset(center.x + diag, center.y + diag), strokeW, StrokeCap.Round)
    drawLine(color, Offset(center.x + diag, center.y - diag), Offset(center.x - diag, center.y + diag), strokeW, StrokeCap.Round)
}

/**
 * Ювелирная интерактивная гирлянда-ксилофон (порт `WinterGarland.jsx` + `.winter-garland` из `winter.css`).
 * Размещается СТРОГО под нижней кромкой топбара (`ChatListScreen` / `ChatScreen`), чтобы не перекрывать текст шапки.
 */
@Composable
fun WinterGarland(
    enabled: Boolean,
    modifier: Modifier = Modifier,
    bulbCount: Int = 12,
) {
    if (!enabled) return
    val tokens = VlTheme.tokens
    val isDark = tokens.isDark
    val reduceMotion = tokens.reduceMotion
    val context = LocalContext.current

    // Положение фокуса подсветки льда по датчику гравитации/акселерометра (гироскопический параллакс)
    var focusX by remember { mutableFloatStateOf(0f) }
    var focusY by remember { mutableFloatStateOf(0f) }

    DisposableEffect(context, reduceMotion) {
        if (reduceMotion) return@DisposableEffect onDispose {}
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            ?: return@DisposableEffect onDispose {}
        val sensor = manager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            ?: return@DisposableEffect onDispose {}
        var smoothX = 0f
        var smoothY = 0f
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val gx = (event.values[0] / SensorManager.GRAVITY_EARTH).coerceIn(-1f, 1f)
                // Нейтральный наклон телефона в руке ~45° (gy ≈ 0.55)
                val gy = ((event.values[1] / SensorManager.GRAVITY_EARTH) - 0.52f).coerceIn(-1f, 1f)
                val targetX = (-gx * 1.35f).coerceIn(-1f, 1f)
                val targetY = (gy * 1.35f).coerceIn(-1f, 1f)
                smoothX += (targetX - smoothX) * 0.12f
                smoothY += (targetY - smoothY) * 0.12f
                focusX = smoothX
                focusY = smoothY
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { manager.unregisterListener(listener) }
    }
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()

    val swings = remember(bulbCount) { List(bulbCount) { Animatable(0f) } }
    val flashes = remember(bulbCount) { mutableStateListOf<Float>().apply { repeat(bulbCount) { add(0f) } } }
    val rootOffset = remember { floatArrayOf(0f, 0f) }
    val lastDragIdx = remember { intArrayOf(-1) }

    val breathePhase = if (!reduceMotion) {
        val transition = rememberInfiniteTransition(label = "garland_breathe")
        val v by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(3400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "breathe",
        )
        v
    } else {
        0f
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

        // Тонкая полупрозрачная нить с 6 мягкими провисами (как SVG path в WinterGarland.jsx)
        val arcs = 6
        val arcW = w / arcs
        val wirePath = Path().apply {
            moveTo(0f, 1.5f * density)
            for (s in 0 until arcs) {
                val x0 = s * arcW
                quadraticTo(x0 + arcW * 0.5f, 7.5f * density, x0 + arcW, 1.8f * density)
            }
        }
        drawPath(
            path = wirePath,
            color = if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF0F1D2A).copy(alpha = 0.14f),
            style = Stroke(width = 0.95f * density, cap = StrokeCap.Round),
        )

        val pad = 14f * density
        val usable = (w - pad * 2f).coerceAtLeast(1f)
        val step = usable / bulbCount

        for (i in 0 until bulbCount) {
            val cx = pad + step * (i + 0.5f)
            val localWave = (cx / arcW) % 1f
            val wireY = 1.6f * density + (4f * localWave * (1f - localWave)) * 5.6f * density

            val color = palette[i % palette.size]
            // Асинхронное дыхание от 0.42 до 0.96 (как @keyframes winter-bulb-breathe)
            val breathe = 0.42f + 0.54f * ((sin(breathePhase - i * 0.85f) + 1f) * 0.5f)
            val flash = flashes[i]
            val angle = swings[i].value

            rotate(degrees = angle, pivot = Offset(cx, wireY)) {
                // Миниатюрный аккуратный держатель 3.4 × 2.6 dp (никаких длинных серых палок!)
                val capW = 3.4f * density
                val capH = 2.6f * density
                drawRoundRect(
                    color = if (isDark) Color.White.copy(alpha = 0.26f) else Color(0xFF1E293B).copy(alpha = 0.28f),
                    topLeft = Offset(cx - capW * 0.5f, wireY),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(1f * density, 1f * density),
                )

                // Стеклянная капля лампочки 6.2 × 8.8 dp
                val scale = 1f + flash * 0.28f
                val bulbW = 6.2f * density * scale
                val bulbH = 8.8f * density * scale
                val bulbTop = wireY + capH - 0.6f * density
                val bulbCenter = Offset(cx, bulbTop + bulbH * 0.52f)

                // Двухслойное мягкое свечение вокруг капли
                val glowR = (10f + flash * 8f) * density
                val glowAlpha = ((if (isDark) 0.38f else 0.22f) * breathe + flash * 0.45f).coerceIn(0f, 0.9f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = glowAlpha), Color.Transparent),
                        center = bulbCenter,
                        radius = glowR,
                    ),
                    radius = glowR,
                    center = bulbCenter,
                )

                // Тело стеклянной капли
                drawOval(
                    color = color.copy(alpha = (breathe + flash * 0.5f).coerceIn(0.38f, 1f)),
                    topLeft = Offset(cx - bulbW * 0.5f, bulbTop),
                    size = Size(bulbW, bulbH),
                )

                // Тонкий стеклянный блик слева-сверху
                drawOval(
                    color = Color.White.copy(alpha = 0.65f * breathe),
                    topLeft = Offset(cx - bulbW * 0.26f, bulbTop + bulbH * 0.16f),
                    size = Size(bulbW * 0.26f, bulbH * 0.34f),
                )
            }
        }
    }
}

/**
 * Глобальный зимний оверлей поверх приложения:
 * - тончайшая 2dp кромка северного сияния по верхнему краю
 * - невесомый снегопад на Canvas + Shake-to-Snowglobe + разлёт искр из WinterFxBus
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

    val auroraShift = if (!reduceMotion) {
        val transition = rememberInfiniteTransition(label = "winter_aurora")
        val shift by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(8000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "aurora_shift",
        )
        shift
    } else {
        0.5f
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

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    Brush.horizontalGradient(
                        0f to Color(0xFF4FD8F7).copy(alpha = 0.78f),
                        (0.32f + 0.16f * auroraShift) to Color(0xFFFFD166).copy(alpha = 0.82f),
                        (0.66f + 0.14f * auroraShift) to Color(0xFF8C6BFF).copy(alpha = 0.76f),
                        1f to Color(0xFF5EEAD4).copy(alpha = 0.78f),
                    )
                )
        )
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
        while (isActive) {
            awaitFrame()
            frameTick++
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        @Suppress("UNUSED_VARIABLE")
        val tick = frameTick

        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        if (flakes.isEmpty()) {
            repeat(40) {
                flakes.add(
                    SnowFlake(
                        x = Random.nextFloat() * w,
                        y = Random.nextFloat() * h,
                        radius = (1.3f + Random.nextFloat() * 2.1f) * density,
                        vx = (Random.nextFloat() - 0.5f) * 0.55f * density,
                        vy = (0.65f + Random.nextFloat() * 0.95f) * density,
                        alpha = if (isDark) (0.18f + Random.nextFloat() * 0.36f) else (0.14f + Random.nextFloat() * 0.26f),
                        star = Random.nextFloat() < 0.22f,
                    )
                )
            }
        }

        val burstsCopy = synchronized(pendingBursts) {
            if (pendingBursts.isEmpty()) null
            else pendingBursts.toList().also { pendingBursts.clear() }
        }
        if (burstsCopy != null) {
            val defaultPalette = listOf(Color(0xFFFFFFFF), Color(0xFF4FD8F7), Color(0xFFFFD166), Color(0xFF5EEAD4))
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
                            decay = 0.022f + Random.nextFloat() * 0.016f,
                            radius = (1.6f + Random.nextFloat() * 1.9f) * density,
                            color = b.color ?: defaultPalette[i % defaultPalette.size],
                        )
                    )
                }
            }
        }

        if (sensorState[1] >= 0.99f) {
            sensorState[1] = 0.95f
            for (f in flakes) {
                f.vx = (Random.nextFloat() - 0.5f) * 9f * density
                f.vy = -(2.2f + Random.nextFloat() * 5.0f) * density
            }
            val palette = listOf(Color(0xFFFFFFFF), Color(0xFF4FD8F7), Color(0xFFFFD166))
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
        val baseColor = if (isDark) Color(0xFFE1F5FF) else Color(0xFF3E78A6)

        for (f in flakes) {
            if (sensorState[1] > 0.05f) {
                f.vy += 0.15f * density
                f.vx *= 0.97f
            } else {
                val targetVy = (0.85f + (f.radius / density) * 0.22f) * density
                f.vy += (targetVy - f.vy) * 0.04f
            }

            f.y += f.vy
            f.x += f.vx + tiltWind + sin(f.y * 0.01f) * 0.32f * density

            if (f.y > h + 12f) {
                f.y = -10f
                f.x = Random.nextFloat() * w
            } else if (f.y < -18f) {
                f.y = h
                f.x = Random.nextFloat() * w
            }
            if (f.x < -12f) f.x = w + 10f
            if (f.x > w + 12f) f.x = -10f

            val c = baseColor.copy(alpha = f.alpha)
            if (f.star) {
                val r = f.radius * 1.3f
                drawLine(c, Offset(f.x - r, f.y), Offset(f.x + r, f.y), strokeWidth = 1.0f * density)
                drawLine(c, Offset(f.x, f.y - r), Offset(f.x, f.y + r), strokeWidth = 1.0f * density)
            } else {
                drawCircle(c, radius = f.radius, center = Offset(f.x, f.y))
            }
        }

        val it = sparks.listIterator()
        while (it.hasNext()) {
            val s = it.next()
            s.x += s.vx
            s.y += s.vy
            s.vy += 0.08f * density
            s.vx *= 0.985f
            s.life -= s.decay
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
