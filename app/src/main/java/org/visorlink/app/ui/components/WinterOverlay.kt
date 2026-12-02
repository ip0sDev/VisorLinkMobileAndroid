package org.visorlink.app.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.isActive
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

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

/**
 * Новогодний оверлей поверх приложения (включается флагом `winter_theme_enabled`):
 * - тонкая полоса северного сияния под статус-баром
 * - лёгкий снегопад на Canvas с учётом `reduceMotion` и светлой/тёмной темы
 * - наклонный дрейф снега и Shake-to-Snowglobe по акселерометру (вихрь, искры и тактильная отдача)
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

    // Переливающаяся полоска северного сияния в самом верху контента
    val auroraShift = if (!reduceMotion) {
        val transition = rememberInfiniteTransition(label = "winter_aurora")
        val shift by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(7000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "aurora_shift",
        )
        shift
    } else {
        0.5f
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    Brush.horizontalGradient(
                        0f to Color(0xFF4FD8F7).copy(alpha = 0.72f),
                        (0.32f + 0.16f * auroraShift) to Color(0xFFFFD166).copy(alpha = 0.8f),
                        (0.66f + 0.14f * auroraShift) to Color(0xFF8C6BFF).copy(alpha = 0.72f),
                        1f to Color(0xFF5EEAD4).copy(alpha = 0.72f),
                    )
                )
        )

        if (!reduceMotion) {
            WinterSnowCanvas(
                context = context,
                isDark = isDark,
                onShake = { haptic.perform(HapticType.SUCCESS, true) },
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
    val sensorState = remember { floatArrayOf(0f, 0f) } // [0]=tiltX, [1]=swirlBoost
    var frameTick by remember { mutableLongStateOf(0L) }

    // Подписка на акселерометр только пока оверлей активен: наклон сносит снег, встряхивание запускает Snowglobe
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
                    // Плавный боковой дрейф от наклона телефона влево-вправо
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
        // Читаем frameTick, чтобы Canvas обновлялся синхронно с vsync
        @Suppress("UNUSED_VARIABLE")
        val tick = frameTick

        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        if (flakes.isEmpty()) {
            repeat(44) {
                flakes.add(
                    SnowFlake(
                        x = Random.nextFloat() * w,
                        y = Random.nextFloat() * h,
                        radius = (1.5f + Random.nextFloat() * 2.5f) * density,
                        vx = (Random.nextFloat() - 0.5f) * 0.6f * density,
                        vy = (0.7f + Random.nextFloat() * 1.1f) * density,
                        alpha = 0.22f + Random.nextFloat() * 0.45f,
                        star = Random.nextFloat() < 0.24f,
                    )
                )
            }
        }

        // Если сработал Shake-to-Snowglobe — подбрасываем снежинки и спавним искры в центре экрана
        if (sensorState[1] >= 0.99f) {
            sensorState[1] = 0.95f
            for (f in flakes) {
                f.vx = (Random.nextFloat() - 0.5f) * 10f * density
                f.vy = -(2.5f + Random.nextFloat() * 5.5f) * density
            }
            val palette = listOf(Color(0xFFFFFFFF), Color(0xFF4FD8F7), Color(0xFFFFD166))
            repeat(28) { i ->
                val ang = (2f * PI.toFloat() * i) / 28f + (Random.nextFloat() - 0.5f) * 0.35f
                val spd = (2.2f + Random.nextFloat() * 4.5f) * density
                sparks.add(
                    WinterSpark(
                        x = w * 0.5f,
                        y = h * 0.42f,
                        vx = cos(ang) * spd,
                        vy = sin(ang) * spd - 1.2f * density,
                        life = 1f,
                        decay = 0.018f + Random.nextFloat() * 0.015f,
                        radius = (1.8f + Random.nextFloat() * 2.2f) * density,
                        color = palette[i % palette.size],
                    )
                )
            }
        } else {
            sensorState[1] *= 0.96f
        }

        val tiltWind = sensorState[0] * 1.1f * density
        val baseColor = if (isDark) Color(0xFFE1F5FF) else Color(0xFF5A91BE)

        for (f in flakes) {
            if (sensorState[1] > 0.05f) {
                f.vy += 0.16f * density
                f.vx *= 0.97f
            } else {
                val targetVy = (0.9f + (f.radius / density) * 0.25f) * density
                f.vy += (targetVy - f.vy) * 0.04f
            }

            f.y += f.vy
            f.x += f.vx + tiltWind + sin(f.y * 0.01f) * 0.35f * density

            if (f.y > h + 12f) {
                f.y = -10f
                f.x = Random.nextFloat() * w
            } else if (f.y < -18f) {
                f.y = h
            }
            if (f.x > w + 12f) f.x = -10f
            else if (f.x < -12f) f.x = w + 10f

            val col = baseColor.copy(alpha = f.alpha)
            if (f.star) {
                val r = f.radius * 1.45f
                drawLine(col, Offset(f.x - r, f.y), Offset(f.x + r, f.y), strokeWidth = 1.1f * density)
                drawLine(col, Offset(f.x, f.y - r), Offset(f.x, f.y + r), strokeWidth = 1.1f * density)
            } else {
                drawCircle(col, radius = f.radius, center = Offset(f.x, f.y))
            }
        }

        val it = sparks.listIterator()
        while (it.hasNext()) {
            val s = it.next()
            s.x += s.vx
            s.y += s.vy
            s.vy += 0.12f * density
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
