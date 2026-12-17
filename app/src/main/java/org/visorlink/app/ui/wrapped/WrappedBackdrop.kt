package org.visorlink.app.ui.wrapped

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.visorlink.app.data.idcard.IdMode
import org.visorlink.app.ui.theme.VlTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Процедурный синтезатор для VisorLink Wrapped (AudioTrack, без внешних аудиофайлов):
 * тёплые аккорды на переключение слайдов, sub-bass удар на кульминации, арпеджио в финале и буп Линка.
 */
object WrappedSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val slideChords = arrayOf(
        doubleArrayOf(130.81, 196.0, 261.63, 329.63),
        doubleArrayOf(146.83, 220.0, 293.66, 349.23),
        doubleArrayOf(164.81, 246.94, 329.63, 392.0),
        doubleArrayOf(174.61, 261.63, 349.23, 440.0),
        doubleArrayOf(196.0, 293.66, 392.0, 493.88),
        doubleArrayOf(220.0, 329.63, 440.0, 523.25),
        doubleArrayOf(261.63, 329.63, 392.0, 523.25),
    )

    fun playChord(step: Int, muted: Boolean) {
        if (muted) return
        val freqs = slideChords[abs(step) % slideChords.size]
        scope.launch { playSynth(freqs, durationMs = 1100, volume = 0.12f, sweepDown = false) }
    }

    fun playBoom(muted: Boolean) {
        if (muted) return
        scope.launch { playSynth(doubleArrayOf(115.0, 56.0), durationMs = 460, volume = 0.18f, sweepDown = true) }
    }

    fun playFinale(muted: Boolean) {
        if (muted) return
        scope.launch {
            playSynth(doubleArrayOf(523.25, 659.25, 783.99, 1046.5), durationMs = 950, volume = 0.14f, sweepDown = false)
        }
    }

    fun playLinkBoop(muted: Boolean) {
        if (muted) return
        scope.launch { playSynth(doubleArrayOf(680.0, 920.0), durationMs = 160, volume = 0.14f, sweepDown = false) }
    }

    private fun playSynth(freqs: DoubleArray, durationMs: Int, volume: Float, sweepDown: Boolean) {
        try {
            val sampleRate = 22050
            val count = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(count)
            val norm = 1.0 / freqs.size
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val attack = (i / 220.0).coerceAtMost(1.0)
                val decay = exp(-t * (if (sweepDown) 6.5 else 3.2))
                var sample = 0.0
                for (f in freqs) {
                    val freq = if (sweepDown) f * (1.0 - 0.35 * (t / (durationMs / 1000.0))) else f
                    sample += sin(2.0 * PI * freq * t)
                }
                pcm[i] = (sample * norm * attack * decay * volume * Short.MAX_VALUE)
                    .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 50L)
            track.release()
        } catch (_: Exception) {
            // Аудио опционально
        }
    }
}

private data class WrappedPalette(val a: Color, val b: Color)

private fun paletteFor(mode: IdMode, step: Int): WrappedPalette {
    val list = when (mode) {
        IdMode.PROTOGEN -> listOf(
            WrappedPalette(Color(0xFF3DF2FF), Color(0xFFFF4FD8)),
            WrappedPalette(Color(0xFF3DFFB8), Color(0xFF5B9BFF)),
            WrappedPalette(Color(0xFF3DF2FF), Color(0xFF9B6BFF)),
            WrappedPalette(Color(0xFFFF3DCB), Color(0xFF3DF2FF)),
            WrappedPalette(Color(0xFFB6FF3D), Color(0xFF3DF2FF)),
            WrappedPalette(Color(0xFFA46BFF), Color(0xFF3DF2FF)),
            WrappedPalette(Color(0xFF3DF2FF), Color(0xFFFFC94D)),
        )
        IdMode.BEAST -> listOf(
            WrappedPalette(Color(0xFFFF8A3D), Color(0xFFE8C27A)),
            WrappedPalette(Color(0xFFFFB03D), Color(0xFFDDA36A)),
            WrappedPalette(Color(0xFF5FD8BC), Color(0xFFFFB03D)),
            WrappedPalette(Color(0xFFFF6E52), Color(0xFFFF94BC)),
            WrappedPalette(Color(0xFFFF8A3D), Color(0xFFF43F5E)),
            WrappedPalette(Color(0xFFE3C664), Color(0xFFB894FF)),
            WrappedPalette(Color(0xFFE9C46A), Color(0xFFFF8A3D)),
        )
        IdMode.STANDARD -> listOf(
            WrappedPalette(Color(0xFF38BDF8), Color(0xFF8B5CF6)),
            WrappedPalette(Color(0xFF22D3EE), Color(0xFF3B82F6)),
            WrappedPalette(Color(0xFF2DD4BF), Color(0xFF38BDF8)),
            WrappedPalette(Color(0xFFF472B6), Color(0xFFC084FC)),
            WrappedPalette(Color(0xFFFB923C), Color(0xFFF43F5E)),
            WrappedPalette(Color(0xFF818CF8), Color(0xFF22D3EE)),
            WrappedPalette(Color(0xFFFACC15), Color(0xFF38BDF8)),
        )
    }
    return list[step.coerceIn(0, list.lastIndex)]
}

private class StarDot(var x: Float, var y: Float, var z: Float, var pz: Float)
private class EmberDot(var x: Float, var y: Float, var vx: Float, var vy: Float, var r: Float)
private class FireworkSpark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var alpha: Float,
    val r: Float,
    val color: Color,
)

/**
 * Полноэкранный генеративный 60fps Canvas-фон для 7 сцен Wrapped
 * с гироскопическим/наклонным параллаксом и ударной волной на кульминациях.
 */
@Composable
fun WrappedBackdropCanvas(
    step: Int,
    sceneMs: Long,
    paused: Boolean,
    mode: IdMode,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = VlTheme.tokens.reduceMotion
    val context = LocalContext.current

    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableIntStateOf(0) }

    // Гироскоп / датчик гравитации для мягкого параллакса сцены
    DisposableEffect(context, reduceMotion) {
        if (reduceMotion) return@DisposableEffect onDispose {}
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            ?: return@DisposableEffect onDispose {}
        val sensor = manager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            ?: return@DisposableEffect onDispose {}
        var sx = 0f
        var sy = 0f
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val gx = (-event.values[0] / SensorManager.GRAVITY_EARTH).coerceIn(-1f, 1f)
                val gy = ((event.values[1] / SensorManager.GRAVITY_EARTH) - 0.5f).coerceIn(-1f, 1f)
                sx += (gx - sx) * 0.1f
                sy += (gy - sy) * 0.1f
                tiltX = sx
                tiltY = sy
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { manager.unregisterListener(listener) }
    }

    val stars = remember {
        List(90) {
            val z = Random.nextFloat().coerceAtLeast(0.05f)
            StarDot((Random.nextFloat() - 0.5f) * 2.1f, (Random.nextFloat() - 0.5f) * 2.1f, z, z)
        }
    }
    val embers = remember {
        List(56) {
            EmberDot(
                Random.nextFloat(),
                Random.nextFloat(),
                (Random.nextFloat() - 0.5f) * 0.0005f,
                -0.0004f - Random.nextFloat() * 0.0008f,
                1.4f + Random.nextFloat() * 2.4f,
            )
        }
    }
    val sparks = remember { mutableListOf<FireworkSpark>() }
    val stateHolder = remember {
        object {
            var timeSec = 0f
            var pulse = 0f
            var prevStep = -1
            var prevPhase = -1
            var fwCooldown = 0f
            var colorA = paletteFor(mode, 0).a
            var colorB = paletteFor(mode, 0).b
        }
    }

    LaunchedEffect(step, sceneMs) {
        if (stateHolder.prevStep != step) {
            stateHolder.prevStep = step
            stateHolder.pulse = 1.25f
            stateHolder.prevPhase = -1
        }
        val phase = when {
            sceneMs < 1900L -> 0
            sceneMs < 4200L -> 1
            else -> 2
        }
        if (phase == 1 && stateHolder.prevPhase == 0) {
            stateHolder.pulse = 1.55f
        }
        stateHolder.prevPhase = phase
    }

    LaunchedEffect(paused, reduceMotion, step) {
        if (reduceMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                val dtMs = if (lastNs == 0L) 16f else ((ns - lastNs) / 1_000_000f).coerceIn(1f, 50f)
                lastNs = ns
                if (!paused) {
                    stateHolder.timeSec += dtMs * 0.001f
                }
                stateHolder.pulse = (stateHolder.pulse - dtMs * 0.0015f).coerceAtLeast(0f)

                val target = paletteFor(mode, step)
                stateHolder.colorA = lerpColor(stateHolder.colorA, target.a, 0.06f)
                stateHolder.colorB = lerpColor(stateHolder.colorB, target.b, 0.06f)

                if (step == 0 && !paused) {
                    val speed = (0.00055f + (if (sceneMs > 1500L) 0.0011f else 0f) + stateHolder.pulse * 0.0012f) * dtMs
                    for (s in stars) {
                        s.pz = s.z
                        s.z -= speed
                        if (s.z <= 0.02f) {
                            s.x = (Random.nextFloat() - 0.5f) * 2.1f
                            s.y = (Random.nextFloat() - 0.5f) * 2.1f
                            s.z = 1f
                            s.pz = 1f
                        }
                    }
                }

                if (step == 4 && !paused) {
                    for (em in embers) {
                        em.x = (em.x + em.vx * dtMs + 1f) % 1f
                        em.y += em.vy * dtMs * (1f + stateHolder.pulse)
                        if (em.y < -0.05f) {
                            em.y = 1.05f
                            em.x = Random.nextFloat()
                        }
                    }
                }

                if (step == 6 && sceneMs >= 1800L && !paused) {
                    stateHolder.fwCooldown -= dtMs
                    if (stateHolder.fwCooldown <= 0f) {
                        stateHolder.fwCooldown = if (sceneMs < 4400L) 520f else 980f
                        val cx = 0.18f + Random.nextFloat() * 0.64f
                        val cy = 0.16f + Random.nextFloat() * 0.42f
                        val fwPalette = listOf(Color.White, stateHolder.colorA, stateHolder.colorB, Color(0xFFFACC15), Color(0xFFF472B6))
                        val col = fwPalette[Random.nextInt(fwPalette.size)]
                        for (i in 0 until 28) {
                            val ang = (i / 28f) * (2f * PI.toFloat()) + (Random.nextFloat() - 0.5f) * 0.2f
                            val spd = 2.5f + Random.nextFloat() * 5.2f
                            sparks.add(FireworkSpark(cx, cy, cos(ang) * spd, sin(ang) * spd, 1f, 2.2f + Random.nextFloat() * 2.4f, col))
                        }
                    }
                }
                val it = sparks.listIterator()
                while (it.hasNext()) {
                    val sp = it.next()
                    if (!paused) {
                        sp.x += sp.vx * 0.0018f
                        sp.y += sp.vy * 0.0012f
                        sp.vx *= 0.98f
                        sp.vy = sp.vy * 0.98f + 0.08f
                        sp.alpha -= 0.015f
                    }
                    if (sp.alpha <= 0f) it.remove()
                }
                frameTick++
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Триггерим перерисовку на каждый кадр
        @Suppress("UNUSED_EXPRESSION")
        frameTick

        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val t = stateHolder.timeSec
        val p = stateHolder.pulse
        val cA = stateHolder.colorA
        val cB = stateHolder.colorB
        val px = tiltX * 42f
        val py = tiltY * 32f

        // Базовые движущиеся цветовые облака
        val cx1 = w * (0.5f + sin(t * 0.35f) * 0.16f) + px
        val cy1 = h * (0.36f + cos(t * 0.27f) * 0.14f) + py
        val rad1 = maxOf(w, h) * (0.65f + p * 0.14f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(cA.copy(alpha = 0.36f), cB.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(cx1, cy1),
                radius = rad1,
            ),
            radius = rad1,
            center = Offset(cx1, cy1),
        )

        val cx2 = w * (0.48f - cos(t * 0.24f) * 0.22f) - px
        val cy2 = h * (0.76f + sin(t * 0.3f) * 0.12f) - py
        val rad2 = maxOf(w, h) * 0.54f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(cB.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(cx2, cy2),
                radius = rad2,
            ),
            radius = rad2,
            center = Offset(cx2, cy2),
        )

        val halfW = w * 0.5f + px * 0.6f
        val halfH = h * 0.5f + py * 0.6f

        when (step) {
            0 -> {
                // 3D Starfield Warp-туннель
                for (s in stars) {
                    val sx = halfW + (s.x / s.z) * w * 0.42f
                    val sy = halfH + (s.y / s.z) * h * 0.42f
                    val ox = halfW + (s.x / s.pz) * w * 0.42f
                    val oy = halfH + (s.y / s.pz) * h * 0.42f
                    val alpha = ((1f - s.z) * 1.15f).coerceIn(0f, 0.9f)
                    drawLine(
                        color = Color.White.copy(alpha = alpha),
                        start = Offset(ox, oy),
                        end = Offset(sx, sy),
                        strokeWidth = ((1f - s.z) * 3.5f).coerceAtLeast(1.2f),
                    )
                }
            }
            1 -> {
                // Многослойные неоновые синт-волны
                for (l in 0 until 4) {
                    val path = Path()
                    val baseY = h * (0.58f + l * 0.065f) + py * 0.3f
                    val amp = (24f + l * 10f) * density * (1f + p * 0.65f)
                    var x = 0f
                    while (x <= w + 24f) {
                        val y = baseY + sin(x * 0.0055f + t * (1.25f + l * 0.28f) + l) * amp
                        if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                        x += 24f
                    }
                    drawPath(path, color = cA.copy(alpha = 0.24f - l * 0.04f), style = Stroke(width = 2.4f * density))
                }
            }
            2 -> {
                // Гравитационное созвездие связей
                val minDim = min(w, h)
                val pts = List(22) { i ->
                    val ang = (i / 22f) * (2f * PI.toFloat()) + t * (if (i % 2 == 0) 0.12f else -0.10f)
                    val dist = minDim * (0.16f + (i % 5) * 0.07f) * (1f + p * 0.12f)
                    Offset(halfW + cos(ang) * dist, halfH + sin(ang) * dist * 0.85f)
                }
                for (i in pts.indices) {
                    for (j in i + 1 until pts.size) {
                        val d = hypot(pts[i].x - pts[j].x, pts[i].y - pts[j].y)
                        if (d < 160f * density) {
                            drawLine(
                                color = cA.copy(alpha = (1f - d / (160f * density)) * 0.25f),
                                start = pts[i],
                                end = pts[j],
                                strokeWidth = 1.2f * density,
                            )
                        }
                    }
                    drawCircle(Color.White.copy(alpha = 0.68f), radius = 2.5f * density, center = pts[i])
                }
            }
            3 -> {
                // Парящие светящиеся сферы эмоций
                for (i in 0 until 14) {
                    val fx = w * ((i * 0.19f + 0.08f) % 0.92f) + sin(t * 0.9f + i) * 26f + px * 0.4f
                    val fy = h * (1.05f - ((t * 0.09f + i * 0.13f) % 1.15f))
                    val r = (18f + (i % 4) * 10f) * density
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf((if (i % 2 == 0) cA else cB).copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(fx, fy),
                            radius = r,
                        ),
                        radius = r,
                        center = Offset(fx, fy),
                    )
                }
            }
            4 -> {
                // Огненные искры и бегущий кардио-пульс Сигнала
                for (em in embers) {
                    drawCircle(
                        color = Color(0xFFFFBE78).copy(alpha = 0.55f),
                        radius = em.r * density,
                        center = Offset(em.x * w + px * 0.4f, em.y * h),
                    )
                }
                val pulsePath = Path()
                val midY = h * 0.52f
                val pulseX = ((t * 0.42f) % 1.3f - 0.15f) * w
                var x = 0f
                while (x <= w + 12f) {
                    val dist = abs(x - pulseX)
                    val dy = if (dist < 75f * density) {
                        val norm = (x - pulseX) / (75f * density)
                        -sin(norm * PI.toFloat() * 3f) * exp(-norm * norm * 3.5f) * (58f + p * 32f) * density
                    } else 0f
                    if (x == 0f) pulsePath.moveTo(x, midY + dy) else pulsePath.lineTo(x, midY + dy)
                    x += 12f
                }
                drawPath(pulsePath, color = cA.copy(alpha = 0.36f), style = Stroke(width = 2.4f * density))
            }
            5 -> {
                // Призматические лучи (God Rays)
                val rayCount = 10
                val maxR = maxOf(w, h) * 0.85f
                for (i in 0 until rayCount) {
                    val a = (i / rayCount.toFloat()) * (2f * PI.toFloat()) + t * 0.14f
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(cA.copy(alpha = 0.22f), Color.Transparent),
                            start = Offset(halfW, halfH),
                            end = Offset(halfW + cos(a) * maxR, halfH + sin(a) * maxR),
                        ),
                        start = Offset(halfW, halfH),
                        end = Offset(halfW + cos(a) * maxR, halfH + sin(a) * maxR),
                        strokeWidth = 34f * density,
                    )
                }
            }
            6 -> {
                // Фейерверки
                for (sp in sparks) {
                    drawCircle(
                        color = sp.color.copy(alpha = sp.alpha.coerceIn(0f, 1f)),
                        radius = sp.r * density,
                        center = Offset(sp.x * w, sp.y * h),
                    )
                }
            }
        }

        // Ударная световая волна на кульминациях
        if (p > 0.03f) {
            val waveR = (1.6f - p) * maxOf(w, h) * 0.55f
            drawCircle(
                color = Color.White.copy(alpha = (p * 0.26f).coerceIn(0f, 0.4f)),
                radius = waveR.coerceAtLeast(12f),
                center = Offset(halfW, halfH),
                style = Stroke(width = 3f * density),
            )
        }
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = a.alpha + (b.alpha - a.alpha) * t,
)
