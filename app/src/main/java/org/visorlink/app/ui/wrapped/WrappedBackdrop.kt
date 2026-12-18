package org.visorlink.app.ui.wrapped

import android.content.Context
import android.graphics.RuntimeShader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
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
 * Плавный вектор наклона устройства (x, y в диапазоне [-1..1]) по датчику гравитации/акселерометра.
 * Питает параллакс AGSL-авроры, ледяные блики и 3D-наклон коллекционного постера.
 */
@Composable
fun rememberWrappedDeviceTilt(): State<Offset> {
    val reduceMotion = VlTheme.tokens.reduceMotion
    val context = LocalContext.current
    val tilt = remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(context, reduceMotion) {
        if (reduceMotion) {
            tilt.value = Offset.Zero
            return@DisposableEffect onDispose {}
        }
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
                val gy = ((event.values[1] / SensorManager.GRAVITY_EARTH) - 0.52f).coerceIn(-1f, 1f)
                sx += (gx - sx) * 0.11f
                sy += (gy - sy) * 0.11f
                tilt.value = Offset(sx, sy)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { manager.unregisterListener(listener) }
    }
    return tilt
}

internal data class WrappedPalette(val a: Color, val b: Color, val c: Color)

internal fun wrappedPaletteFor(mode: IdMode, step: Int): WrappedPalette {
    val list = when (mode) {
        IdMode.PROTOGEN -> listOf(
            WrappedPalette(Color(0xFF3DF2FF), Color(0xFFFF4FD8), Color(0xFF5B6BFF)),
            WrappedPalette(Color(0xFF28FFB8), Color(0xFF38BDF8), Color(0xFF7C3AED)),
            WrappedPalette(Color(0xFF3DF2FF), Color(0xFF9B6BFF), Color(0xFF00E5FF)),
            WrappedPalette(Color(0xFFFF3DCB), Color(0xFF3DF2FF), Color(0xFFA855F7)),
            WrappedPalette(Color(0xFFB6FF3D), Color(0xFF3DF2FF), Color(0xFFFF7B3D)),
            WrappedPalette(Color(0xFFA46BFF), Color(0xFF3DF2FF), Color(0xFFFF5BD4)),
            WrappedPalette(Color(0xFF3DF2FF), Color(0xFFFFC94D), Color(0xFFFF4FD8)),
        )
        IdMode.BEAST -> listOf(
            WrappedPalette(Color(0xFFFF8A3D), Color(0xFFE8C27A), Color(0xFF9A3412)),
            WrappedPalette(Color(0xFFFFB03D), Color(0xFFEA580C), Color(0xFFFDE68A)),
            WrappedPalette(Color(0xFF5FD8BC), Color(0xFFFFB03D), Color(0xFF0F766E)),
            WrappedPalette(Color(0xFFFF6E52), Color(0xFFFF94BC), Color(0xFFF59E0B)),
            WrappedPalette(Color(0xFFFF8A3D), Color(0xFFF43F5E), Color(0xFFFACC15)),
            WrappedPalette(Color(0xFFE3C664), Color(0xFFB894FF), Color(0xFFFB923C)),
            WrappedPalette(Color(0xFFE9C46A), Color(0xFFFF8A3D), Color(0xFF38BDF8)),
        )
        IdMode.STANDARD -> listOf(
            WrappedPalette(Color(0xFF38BDF8), Color(0xFF8B5CF6), Color(0xFF0EA5E9)),
            WrappedPalette(Color(0xFF22D3EE), Color(0xFF3B82F6), Color(0xFF6366F1)),
            WrappedPalette(Color(0xFF2DD4BF), Color(0xFF38BDF8), Color(0xFF0284C7)),
            WrappedPalette(Color(0xFFF472B6), Color(0xFFC084FC), Color(0xFF38BDF8)),
            WrappedPalette(Color(0xFFFB923C), Color(0xFFF43F5E), Color(0xFFFACC15)),
            WrappedPalette(Color(0xFF818CF8), Color(0xFF22D3EE), Color(0xFFC084FC)),
            WrappedPalette(Color(0xFFFACC15), Color(0xFF38BDF8), Color(0xFFF472B6)),
        )
    }
    return list[step.coerceIn(0, list.lastIndex)]
}

/**
 * GPU-шейдер AGSL (Android 13+): живая жидкая аврора + ледяные каустики +
 * световая рябь вокруг точки касания пальца + параллакс по гироскопу.
 */
private const val AURORA_AGSL = """
uniform float2 uRes;
uniform float uTime;
uniform float2 uTilt;
uniform float2 uTouch;
uniform float uTouchEnergy;
uniform float uPulse;
uniform float3 uColA;
uniform float3 uColB;
uniform float3 uColC;
uniform float uDarkBase;

half4 main(float2 fragCoord) {
    float2 safeRes = max(uRes, float2(1.0, 1.0));
    float2 uv = fragCoord / safeRes;
    float2 p = uv * 2.0 - float2(1.0, 1.0);
    float aspect = safeRes.x / safeRes.y;
    p.x *= aspect;

    // Параллакс по гироскопу
    float2 q = p + uTilt * float2(0.18, -0.14);

    // Плавные ленты северного сияния (многослойный domain warping)
    float t = uTime * 0.45;
    float w1 = sin(q.x * 2.1 + t + sin(q.y * 1.7 - t * 0.7));
    float w2 = cos(q.y * 2.4 - t * 0.85 + cos(q.x * 1.9 + t * 0.6));
    float ribbonA = exp(-abs(q.y + 0.18 + 0.32 * w1) * (2.6 - uPulse * 0.45));
    float ribbonB = exp(-abs(q.x * 0.65 - q.y * 0.55 + 0.35 * w2) * 2.4);

    // Кристаллические ледяные каустики (тонкая переливающаяся сеть)
    float c1 = sin(q.x * 7.5 + t * 0.9 + w2 * 1.5);
    float c2 = cos(q.y * 7.5 - t * 0.7 + w1 * 1.5);
    float caustic = pow(clamp(0.5 + 0.5 * (c1 * c2), 0.0, 1.0), 4.0) * 0.14;

    // Спокойный глубокий фон и мягкие ленты сияния (не спорят с типографикой и карточками)
    float3 baseBg = mix(float3(0.015, 0.025, 0.068), float3(0.055, 0.028, 0.018), uDarkBase);
    float3 col = baseBg;
    col += uColA * ribbonA * (0.28 + uPulse * 0.10);
    col += uColB * ribbonB * 0.22;
    col += uColC * caustic * (0.35 + ribbonA * 0.4);

    // Интерактивная световая линза и волна ряби вокруг пальца (без ветвления — все uniform активны)
    float te = clamp(uTouchEnergy, 0.0, 1.0);
    float2 tp = (uTouch / safeRes) * 2.0 - float2(1.0, 1.0);
    tp.x *= aspect;
    float dist = length(p - tp);
    float glow = exp(-dist * 3.4) * te * 0.48;
    float ringR = (1.0 - te) * 0.95 + 0.06;
    float ring = exp(-abs(dist - ringR) * 22.0) * te * 0.55;
    col += mix(uColA, float3(1.0, 1.0, 1.0), 0.45) * (glow + ring);

    // Лёгкая кинематографичная виньетка по краям
    float vig = clamp(1.0 - dot(p * float2(0.45, 0.42), p * float2(0.45, 0.42)), 0.32, 1.0);
    col *= vig;
    return half4(half(col.x), half(col.y), half(col.z), half(1.0));
}
"""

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
 * Двухслойный генеративный 60/120fps фон VisorLink Wrapped:
 * 1) GPU AGSL-шейдер (API 33+) с жидкой авророй, ледяными каустиками и интерактивной волной касания
 *    (с плавным Canvas-фоллбэком на API 30–32).
 * 2) HDR-усиленные атмосферные частицы и ударная световая волна для каждой из 7 глав.
 */
@Composable
fun WrappedBackdropCanvas(
    step: Int,
    sceneMs: Long,
    paused: Boolean,
    mode: IdMode,
    tilt: Offset,
    hdr: WrappedHdrState,
    touchPoint: Offset,
    touchEnergy: Float,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = VlTheme.tokens.reduceMotion
    var frameTick by remember { mutableIntStateOf(0) }
    var shaderFailed by remember { mutableStateOf(false) }

    val agslShader = remember(reduceMotion) {
        if (!reduceMotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(AURORA_AGSL) }.getOrNull()
        } else {
            null
        }
    }

    val stars = remember {
        List(105) {
            val z = Random.nextFloat().coerceAtLeast(0.05f)
            StarDot((Random.nextFloat() - 0.5f) * 2.1f, (Random.nextFloat() - 0.5f) * 2.1f, z, z)
        }
    }
    val embers = remember {
        List(64) {
            EmberDot(
                Random.nextFloat(),
                Random.nextFloat(),
                (Random.nextFloat() - 0.5f) * 0.0005f,
                -0.00042f - Random.nextFloat() * 0.00085f,
                1.4f + Random.nextFloat() * 2.6f,
            )
        }
    }
    val sparks = remember { mutableListOf<FireworkSpark>() }
    val stateHolder = remember {
        val initPal = wrappedPaletteFor(mode, 0)
        object {
            var timeSec = 0f
            var pulse = 0f
            var prevStep = -1
            var prevPhase = -1
            var fwCooldown = 0f
            var colorA = initPal.a
            var colorB = initPal.b
            var colorC = initPal.c
        }
    }

    LaunchedEffect(step) {
        if (stateHolder.prevStep != step) {
            stateHolder.prevStep = step
            stateHolder.pulse = 1.3f
            stateHolder.prevPhase = -1
        }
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
                val phase = when {
                    sceneMs < 1900L -> 0
                    sceneMs < 4200L -> 1
                    else -> 2
                }
                if (phase == 1 && stateHolder.prevPhase == 0) {
                    stateHolder.pulse = 1.7f
                }
                stateHolder.prevPhase = phase
                stateHolder.pulse = (stateHolder.pulse - dtMs * 0.0014f).coerceAtLeast(0f)

                val target = wrappedPaletteFor(mode, step)
                stateHolder.colorA = lerpColor(stateHolder.colorA, target.a, 0.065f)
                stateHolder.colorB = lerpColor(stateHolder.colorB, target.b, 0.065f)
                stateHolder.colorC = lerpColor(stateHolder.colorC, target.c, 0.065f)

                if (step == 0 && !paused) {
                    val speed = (0.00055f + (if (sceneMs > 1500L) 0.0013f else 0f) + stateHolder.pulse * 0.0014f) * dtMs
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
                        stateHolder.fwCooldown = if (sceneMs < 4400L) 460f else 920f
                        val cx = 0.16f + Random.nextFloat() * 0.68f
                        val cy = 0.14f + Random.nextFloat() * 0.42f
                        val fwPalette = listOf(Color.White, stateHolder.colorA, stateHolder.colorB, Color(0xFFFACC15), Color(0xFFF472B6))
                        val col = fwPalette[Random.nextInt(fwPalette.size)]
                        for (i in 0 until 32) {
                            val ang = (i / 32f) * (2f * PI.toFloat()) + (Random.nextFloat() - 0.5f) * 0.2f
                            val spd = 2.6f + Random.nextFloat() * 5.6f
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
                        sp.alpha -= 0.014f
                    }
                    if (sp.alpha <= 0f) it.remove()
                }
                frameTick++
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        @Suppress("UNUSED_EXPRESSION")
        frameTick

        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val t = stateHolder.timeSec
        val p = stateHolder.pulse
        val cA = stateHolder.colorA
        val cB = stateHolder.colorB
        val cC = stateHolder.colorC
        val px = tilt.x * 52f
        val py = tilt.y * 38f

        // ── Слой 1: AGSL-шейдер авроры и каустик (API 33+) или градиентный фоллбэк ──
        val drewShader = if (!shaderFailed && agslShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                agslShader.setFloatUniform("uRes", w, h)
                agslShader.setFloatUniform("uTime", t)
                agslShader.setFloatUniform("uTilt", tilt.x, tilt.y)
                agslShader.setFloatUniform("uTouch", touchPoint.x, touchPoint.y)
                agslShader.setFloatUniform("uTouchEnergy", touchEnergy)
                agslShader.setFloatUniform("uPulse", p.coerceIn(0f, 1.5f))
                agslShader.setFloatUniform("uColA", cA.red, cA.green, cA.blue)
                agslShader.setFloatUniform("uColB", cB.red, cB.green, cB.blue)
                agslShader.setFloatUniform("uColC", cC.red, cC.green, cC.blue)
                agslShader.setFloatUniform("uDarkBase", if (mode == IdMode.BEAST) 1f else 0f)
                drawRect(brush = ShaderBrush(agslShader))
                true
            } catch (_: Throwable) {
                shaderFailed = true
                false
            }
        } else {
            false
        }

        if (!drewShader) {
            val baseCol = if (mode == IdMode.BEAST) Color(0xFF100906) else Color(0xFF040712)
            drawRect(baseCol)
            val cx1 = w * (0.5f + sin(t * 0.35f) * 0.16f) + px
            val cy1 = h * (0.35f + cos(t * 0.27f) * 0.14f) + py
            val rad1 = maxOf(w, h) * (0.68f + p * 0.16f)
            drawCircle(
                brush = wrappedRadialGradient(
                    colors = listOf(cA.copy(alpha = 0.42f), cB.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(cx1, cy1),
                    radius = rad1,
                ),
                radius = rad1,
                center = Offset(cx1, cy1),
            )
            val cx2 = w * (0.48f - cos(t * 0.24f) * 0.22f) - px
            val cy2 = h * (0.76f + sin(t * 0.3f) * 0.12f) - py
            val rad2 = maxOf(w, h) * 0.58f
            drawCircle(
                brush = wrappedRadialGradient(
                    colors = listOf(cB.copy(alpha = 0.34f), cC.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(cx2, cy2),
                    radius = rad2,
                ),
                radius = rad2,
                center = Offset(cx2, cy2),
            )
            if (touchEnergy > 0.01f) {
                val r = maxOf(w, h) * (0.14f + (1f - touchEnergy) * 0.32f)
                drawCircle(
                    brush = wrappedRadialGradient(
                        listOf(cA.hdrBoost(hdr, 1.5f).copy(alpha = 0.35f * touchEnergy), Color.Transparent),
                        center = touchPoint,
                        radius = r,
                    ),
                    radius = r,
                    center = touchPoint,
                )
            }
        }

        // ── Слой 2: HDR-усиленные атмосферные частицы по главам ──
        val halfW = w * 0.5f + px * 0.6f
        val halfH = h * 0.5f + py * 0.6f
        val hdrWhite = Color.White.hdrBoost(hdr, 1.55f)
        val hdrA = cA.hdrBoost(hdr, 1.48f)
        val hdrB = cB.hdrBoost(hdr, 1.45f)

        when (step) {
            0 -> {
                for (s in stars) {
                    val sx = halfW + (s.x / s.z) * w * 0.42f
                    val sy = halfH + (s.y / s.z) * h * 0.42f
                    val ox = halfW + (s.x / s.pz) * w * 0.42f
                    val oy = halfH + (s.y / s.pz) * h * 0.42f
                    val alpha = ((1f - s.z) * 1.15f).coerceIn(0f, 0.94f)
                    drawLine(
                        color = hdrWhite.copy(alpha = alpha),
                        start = Offset(ox, oy),
                        end = Offset(sx, sy),
                        strokeWidth = ((1f - s.z) * 3.6f).coerceAtLeast(1.2f),
                    )
                }
            }
            1 -> {
                for (l in 0 until 4) {
                    val path = Path()
                    val baseY = h * (0.58f + l * 0.065f) + py * 0.3f
                    val amp = (22f + l * 10f) * density * (1f + p * 0.65f)
                    var x = 0f
                    while (x <= w + 24f) {
                        val y = baseY + sin(x * 0.0055f + t * (1.25f + l * 0.28f) + l) * amp
                        if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                        x += 24f
                    }
                    drawPath(path, color = hdrA.copy(alpha = 0.26f - l * 0.045f), style = Stroke(width = 2.4f * density))
                }
            }
            2 -> {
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
                                color = hdrA.copy(alpha = (1f - d / (160f * density)) * 0.28f),
                                start = pts[i],
                                end = pts[j],
                                strokeWidth = 1.2f * density,
                            )
                        }
                    }
                    drawCircle(hdrWhite.copy(alpha = 0.78f), radius = 2.5f * density, center = pts[i])
                }
            }
            3 -> {
                for (i in 0 until 15) {
                    val fx = w * ((i * 0.19f + 0.08f) % 0.92f) + sin(t * 0.9f + i) * 26f + px * 0.4f
                    val fy = h * (1.05f - ((t * 0.09f + i * 0.13f) % 1.15f))
                    val r = (18f + (i % 4) * 10f) * density
                    drawCircle(
                        brush = wrappedRadialGradient(
                            listOf((if (i % 2 == 0) hdrA else hdrB).copy(alpha = 0.28f), Color.Transparent),
                            center = Offset(fx, fy),
                            radius = r,
                        ),
                        radius = r,
                        center = Offset(fx, fy),
                    )
                }
            }
            4 -> {
                val emberCol = Color(0xFFFFBE78).hdrBoost(hdr, 1.6f)
                for (em in embers) {
                    drawCircle(
                        color = emberCol.copy(alpha = 0.65f),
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
                        -sin(norm * PI.toFloat() * 3f) * exp(-norm * norm * 3.5f) * (58f + p * 34f) * density
                    } else 0f
                    if (x == 0f) pulsePath.moveTo(x, midY + dy) else pulsePath.lineTo(x, midY + dy)
                    x += 12f
                }
                drawPath(pulsePath, color = hdrA.copy(alpha = 0.44f), style = Stroke(width = 2.6f * density))
            }
            5 -> {
                val rayCount = 10
                val maxR = maxOf(w, h) * 0.85f
                for (i in 0 until rayCount) {
                    val a = (i / rayCount.toFloat()) * (2f * PI.toFloat()) + t * 0.14f
                    drawLine(
                        brush = wrappedLinearGradient(
                            colors = listOf(hdrA.copy(alpha = 0.24f), Color.Transparent),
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
                for (sp in sparks) {
                    drawCircle(
                        color = sp.color.hdrBoost(hdr, 1.65f).copy(alpha = sp.alpha.coerceIn(0f, 1f)),
                        radius = sp.r * density,
                        center = Offset(sp.x * w, sp.y * h),
                    )
                }
            }
        }

        // Расходящаяся HDR ударная волна на кульминации
        if (p > 0.03f) {
            val waveR = (1.7f - p) * maxOf(w, h) * 0.56f
            drawCircle(
                color = hdrWhite.copy(alpha = (p * 0.32f).coerceIn(0f, 0.46f)),
                radius = waveR.coerceAtLeast(12f),
                center = Offset(halfW, halfH),
                style = Stroke(width = 3.2f * density),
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
