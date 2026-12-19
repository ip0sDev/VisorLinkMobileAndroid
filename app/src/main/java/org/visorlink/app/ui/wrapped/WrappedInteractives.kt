package org.visorlink.app.ui.wrapped

import android.graphics.Paint
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch
import org.visorlink.app.R
import org.visorlink.app.data.idcard.IdMode
import org.visorlink.app.data.model.WrappedArchetype
import org.visorlink.app.data.model.WrappedData
import org.visorlink.app.ui.theme.IdCardMaterials
import org.visorlink.app.ui.theme.VlTheme
import java.text.DateFormatSymbols
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private val MONTH_LABELS_RU = listOf("Я", "Ф", "М", "А", "М", "И", "И", "А", "С", "О", "Н", "Д")
private val MONTH_LABELS_EN = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")

// ── 1. Физика фонтанов эмодзи и HDR-искр (главы 3, 4 и буп Линка) ─────────────────────────

internal class BurstParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var rot: Float,
    val vRot: Float,
    var life: Float,
    val sizePx: Float,
    val emoji: String?,
    val color: Color,
)

@Stable
class WrappedBurstController {
    internal val particles = mutableListOf<BurstParticle>()
    internal var version by mutableIntStateOf(0)

    /** Запускает фонтан эмодзи из точки [origin]. */
    fun launchEmoji(origin: Offset, emoji: String, count: Int = 10) {
        if (emoji.isBlank()) return
        repeat(count) {
            val ang = (-PI * 0.85 + Random.nextDouble() * PI * 0.70).toFloat()
            val spd = 340f + Random.nextFloat() * 480f
            particles.add(
                BurstParticle(
                    x = origin.x + (Random.nextFloat() - 0.5f) * 24f,
                    y = origin.y,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd - 140f,
                    rot = (Random.nextFloat() - 0.5f) * 32f,
                    vRot = (Random.nextFloat() - 0.5f) * 260f,
                    life = 1f,
                    sizePx = 42f + Random.nextFloat() * 24f,
                    emoji = emoji,
                    color = Color.White,
                )
            )
        }
        if (particles.size > 90) particles.subList(0, particles.size - 90).clear()
        version++
    }

    /** Запускает взрыв HDR-искр (огонь, кибер-буп, стикеры). */
    fun launchSparks(origin: Offset, colors: List<Color>, count: Int = 18) {
        if (colors.isEmpty()) return
        repeat(count) { i ->
            val ang = (i / count.toFloat()) * (2f * PI.toFloat()) + (Random.nextFloat() - 0.5f) * 0.35f
            val spd = 220f + Random.nextFloat() * 540f
            particles.add(
                BurstParticle(
                    x = origin.x,
                    y = origin.y,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd - 110f,
                    rot = 0f,
                    vRot = 0f,
                    life = 1f,
                    sizePx = 5f + Random.nextFloat() * 7f,
                    emoji = null,
                    color = colors[i % colors.size],
                )
            )
        }
        if (particles.size > 110) particles.subList(0, particles.size - 110).clear()
        version++
    }
}

@Composable
fun rememberWrappedBurstController(): WrappedBurstController = remember { WrappedBurstController() }

/** Полноэкранный прозрачный слой физики для эмодзи и HDR-искр. */
@Composable
fun EmojiSparkBurstLayer(
    controller: WrappedBurstController,
    hdr: WrappedHdrState,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = VlTheme.tokens.reduceMotion
    var frameTick by remember { mutableIntStateOf(0) }
    val textPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
    }

    LaunchedEffect(controller.version, reduceMotion) {
        if (reduceMotion) {
            controller.particles.clear()
            return@LaunchedEffect
        }
        var lastNs = 0L
        while (controller.particles.isNotEmpty()) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
                lastNs = ns
                val it = controller.particles.listIterator()
                while (it.hasNext()) {
                    val p = it.next()
                    p.x += p.vx * dt
                    p.y += p.vy * dt
                    p.vy += 980f * dt
                    p.vx *= 0.985f
                    p.rot += p.vRot * dt
                    p.life -= dt * 0.92f
                    if (p.life <= 0f) it.remove()
                }
                frameTick++
            }
        }
    }

    if (controller.particles.isEmpty()) return

    Canvas(modifier = modifier.fillMaxSize()) {
        @Suppress("UNUSED_EXPRESSION")
        frameTick
        for (p in controller.particles) {
            val alpha = (p.life * 1.4f).coerceIn(0f, 1f)
            if (p.emoji != null) {
                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.save()
                    canvas.nativeCanvas.translate(p.x, p.y)
                    canvas.nativeCanvas.rotate(p.rot)
                    textPaint.textSize = p.sizePx * (0.72f + 0.35f * alpha)
                    textPaint.alpha = (alpha * 255).roundToInt().coerceIn(0, 255)
                    canvas.nativeCanvas.drawText(p.emoji, 0f, textPaint.textSize * 0.35f, textPaint)
                    canvas.nativeCanvas.restore()
                }
            } else {
                val c = p.color.hdrBoost(hdr, 1.65f)
                drawCircle(
                    color = c.copy(alpha = alpha * 0.35f),
                    radius = p.sizePx * 2.1f,
                    center = Offset(p.x, p.y),
                )
                drawCircle(
                    color = c.copy(alpha = alpha),
                    radius = p.sizePx * alpha.coerceAtLeast(0.35f),
                    center = Offset(p.x, p.y),
                )
            }
        }
    }
}

// ── 2. Глава 1: Интерактивный скраббер волны 12 месяцев ────────────────────────────────────

/**
 * Интерактивная матовая карточка волны активности за 12 месяцев:
 * ведение пальца по оси X перемещает HDR-курсор, играет пентатоническую ноту по высоте месяца,
 * отдаёт тактильные деления и ставит таймер истории на паузу, пока пользователь изучает год.
 */
@Composable
fun InteractiveYearWaveDeck(
    months: List<Int>,
    peakMonth: Int?,
    showPeakBeacon: Boolean,
    hazeState: HazeState,
    blurReady: Boolean,
    hdr: WrappedHdrState,
    accent: Color,
    haptics: WrappedHaptics,
    muted: Boolean,
    onInteractingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeMonths = remember(months) { if (months.size == 12) months else List(12) { months.getOrElse(it) { 0 } } }
    val maxVal = remember(safeMonths) { safeMonths.maxOrNull()?.coerceAtLeast(1) ?: 1 }
    val isEn = Locale.getDefault().language.equals("en", ignoreCase = true)
    val shortLabels = if (isEn) MONTH_LABELS_EN else MONTH_LABELS_RU
    val fullMonths = remember { DateFormatSymbols.getInstance(Locale.getDefault()).months }

    val mutedState = rememberUpdatedState(muted)
    val interactCb = rememberUpdatedState(onInteractingChanged)

    var scrubbedMonth by remember { mutableStateOf<Int?>(null) }
    val waveProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        waveProgress.animateTo(1f, tween(1250, easing = EaseOutCubic))
    }

    val activeMonth = scrubbedMonth ?: if (showPeakBeacon) peakMonth else null
    val activeTitle = if (activeMonth != null && activeMonth in 0..11) {
        val mName = fullMonths.getOrNull(activeMonth)?.replaceFirstChar { it.uppercase() } ?: shortLabels[activeMonth]
        val cnt = NumberFormat.getIntegerInstance().format(safeMonths[activeMonth])
        "$mName · $cnt"
    } else {
        stringResource(R.string.wrapped_hint_scrub_wave)
    }

    val hdrAccent = accent.hdrBoost(hdr, 1.55f)
    val hdrWhite = Color.White.hdrBoost(hdr, 1.45f)

    WrappedGlassCard(
        hazeState = hazeState,
        blurReady = blurReady,
        hdr = hdr,
        accent = accent,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.wrapped_peak_month),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (scrubbedMonth != null) accent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.10f))
                        .border(1.dp, accent.copy(alpha = if (scrubbedMonth != null) 0.7f else 0.25f), RoundedCornerShape(99.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = activeTitle,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .pointerInput(safeMonths) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var lockedHorizontal = false
                            var startX = down.position.x
                            var startY = down.position.y
                            var lastIdx = -1
                            val slop = viewConfiguration.touchSlop

                            fun selectAt(xPx: Float) {
                                val frac = (xPx / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val idx = (frac * 11f).roundToInt().coerceIn(0, 11)
                                if (idx != lastIdx) {
                                    lastIdx = idx
                                    scrubbedMonth = idx
                                    val norm = (safeMonths[idx].toFloat() / maxVal).coerceIn(0f, 1f)
                                    haptics.performScrubDetent(norm)
                                    WrappedSoundEngine.playScrubNote(idx, norm, mutedState.value)
                                }
                            }

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        if (!lockedHorizontal) {
                                            selectAt(change.position.x)
                                        }
                                        break
                                    }
                                    val dx = change.position.x - startX
                                    val dy = change.position.y - startY
                                    if (!lockedHorizontal) {
                                        if (abs(dy) > slop && abs(dy) > abs(dx) * 1.15f) {
                                            // Вертикальный свайп отдаём родителю (закрытие)
                                            break
                                        }
                                        if (abs(dx) > slop) {
                                            lockedHorizontal = true
                                            interactCb.value(true)
                                        }
                                    }
                                    if (lockedHorizontal) {
                                        change.consume()
                                        selectAt(change.position.x)
                                    }
                                }
                            } finally {
                                scrubbedMonth = null
                                interactCb.value(false)
                            }
                        }
                    },
            ) {
                val w = size.width
                val h = size.height
                if (w <= 1f || h <= 1f) return@Canvas
                val topPad = 14.dp.toPx()
                val botPad = 10.dp.toPx()
                val usableH = (h - topPad - botPad).coerceAtLeast(10f)

                val pts = safeMonths.mapIndexed { i, v ->
                    val x = (i / 11f) * w
                    val norm = v.toFloat() / maxVal
                    Offset(x, h - botPad - norm * usableH)
                }

                // Мягкие 12 столбцов эквалайзера на фоне
                val barW = (w / 24f).coerceAtLeast(3.dp.toPx())
                pts.forEachIndexed { idx, pt ->
                    val isSel = idx == activeMonth
                    val barH = ((h - botPad) - pt.y) * waveProgress.value
                    drawRoundRect(
                        color = if (isSel) hdrAccent.copy(alpha = 0.52f) else Color.White.copy(alpha = 0.12f),
                        topLeft = Offset(pt.x - barW / 2f, h - botPad - barH),
                        size = Size(barW, barH.coerceAtLeast(3.dp.toPx())),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                    )
                }

                // Сплайн-волна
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
                    brush = wrappedVerticalGradient(
                        listOf(accent.copy(alpha = 0.34f * waveProgress.value), Color.Transparent),
                    ),
                )

                val drawn = Path()
                val pm = PathMeasure().apply { setPath(fullPath, false) }
                val segLen = pm.length * waveProgress.value
                pm.getSegment(0f, segLen, drawn, true)
                drawPath(
                    drawn,
                    color = hdrWhite,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )

                // Комета при первичной отрисовке волны
                if (waveProgress.value in 0.02f..0.98f && pm.length > 0f) {
                    val tip = pm.getPosition(segLen)
                    if (tip.isSpecified) {
                        drawCircle(hdrAccent.copy(alpha = 0.55f), radius = 10.dp.toPx(), center = tip)
                        drawCircle(hdrWhite, radius = 4.dp.toPx(), center = tip)
                    }
                }

                // HDR-лазерный курсор на выбранном или пиковом месяце
                if (activeMonth != null && activeMonth in pts.indices) {
                    val pt = pts[activeMonth]
                    drawLine(
                        brush = wrappedVerticalGradient(listOf(hdrAccent.copy(alpha = 0.85f), Color.Transparent)),
                        start = Offset(pt.x, 0f),
                        end = Offset(pt.x, h),
                        strokeWidth = 1.6.dp.toPx(),
                    )
                    drawCircle(hdrAccent.copy(alpha = 0.42f), radius = 13.dp.toPx(), center = pt)
                    drawCircle(hdrWhite, radius = 5.dp.toPx(), center = pt)
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                shortLabels.forEachIndexed { idx, lbl ->
                    val isSel = idx == activeMonth
                    Text(
                        text = lbl,
                        fontSize = 10.5.sp,
                        fontWeight = if (isSel) FontWeight.Black else FontWeight.Medium,
                        color = if (isSel) hdrWhite else Color.White.copy(alpha = 0.50f),
                    )
                }
            }
        }
    }
}

// ── 3. Глава 2: Замёрзшее стекло — «Потрите лёд, чтобы открыть #1» ──────────────────────────

private class IceShard(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var alpha: Float,
    val size: Float,
)

/**
 * Интерактивная ледяная шторка поверх #1 собеседника:
 * проведение пальцем стирает ячейки инея, сыплет ледяные осколки, хрустит и вибрирует;
 * при ≥38% расчистки (или авто-расколе по таймеру) стекло взрывается в HDR-вспышке.
 */
@Composable
fun InteractiveFrostScratchCard(
    revealed: Boolean,
    autoShatterTrigger: Boolean,
    hazeState: HazeState,
    blurReady: Boolean,
    hdr: WrappedHdrState,
    accent: Color,
    haptics: WrappedHaptics,
    muted: Boolean,
    onInteractingChanged: (Boolean) -> Unit,
    onRevealed: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reduceMotion = VlTheme.tokens.reduceMotion
    val cols = 7
    val rows = 5
    val totalCells = cols * rows

    val cleared = remember { BooleanArray(totalCells) }
    var clearedCount by remember { mutableIntStateOf(if (revealed || reduceMotion) totalCells else 0) }
    var shattered by remember { mutableStateOf(revealed || reduceMotion) }
    var shardTick by remember { mutableIntStateOf(0) }
    val shards = remember { mutableListOf<IceShard>() }
    val mutedState = rememberUpdatedState(muted)
    val onRevealedState = rememberUpdatedState(onRevealed)
    val onInteractState = rememberUpdatedState(onInteractingChanged)

    fun triggerShatter(cx: Float, cy: Float) {
        if (shattered) return
        shattered = true
        clearedCount = totalCells
        haptics.performFrostShatter()
        WrappedSoundEngine.playIceShatter(mutedState.value)
        repeat(28) { i ->
            val a = (i / 28f) * (2f * PI.toFloat()) + (Random.nextFloat() - 0.5f) * 0.25f
            val spd = 190f + Random.nextFloat() * 440f
            shards.add(IceShard(cx, cy, cos(a) * spd, sin(a) * spd - 90f, 1f, 3.5f + Random.nextFloat() * 6f))
        }
        shardTick++
        onRevealedState.value()
    }

    LaunchedEffect(autoShatterTrigger, reduceMotion) {
        if (autoShatterTrigger && !shattered) {
            triggerShatter(0.5f, 0.5f)
        }
    }

    LaunchedEffect(shardTick, reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        var lastNs = 0L
        while (shards.isNotEmpty()) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
                lastNs = ns
                val it = shards.listIterator()
                while (it.hasNext()) {
                    val s = it.next()
                    s.x += s.vx * dt
                    s.y += s.vy * dt
                    s.vy += 680f * dt
                    s.alpha -= dt * 1.45f
                    if (s.alpha <= 0f) it.remove()
                }
                shardTick++
            }
        }
    }

    val clearedFrac = (clearedCount.toFloat() / totalCells).coerceIn(0f, 1f)
    val innerBlurDp = if (shattered || reduceMotion) 0f else (1f - clearedFrac) * 20f

    WrappedGlassCard(
        hazeState = hazeState,
        blurReady = blurReady,
        hdr = hdr,
        accent = accent,
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (!shattered) {
                        Modifier.pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                onInteractState.value(true)

                                fun scratchAt(pos: Offset) {
                                    if (shattered) return
                                    val w = size.width.coerceAtLeast(1)
                                    val h = size.height.coerceAtLeast(1)
                                    val c = ((pos.x / w) * cols).toInt().coerceIn(0, cols - 1)
                                    val r = ((pos.y / h) * rows).toInt().coerceIn(0, rows - 1)
                                    var newlyCleared = 0
                                    for (dc in -1..1) {
                                        for (dr in -1..1) {
                                            if (abs(dc) + abs(dr) > 1) continue
                                            val nc = c + dc
                                            val nr = r + dr
                                            if (nc in 0 until cols && nr in 0 until rows) {
                                                val idx = nr * cols + nc
                                                if (!cleared[idx]) {
                                                    cleared[idx] = true
                                                    newlyCleared++
                                                }
                                            }
                                        }
                                    }
                                    if (newlyCleared > 0) {
                                        clearedCount += newlyCleared
                                        val frac = clearedCount.toFloat() / totalCells
                                        haptics.performFrostScratch()
                                        WrappedSoundEngine.playIceCrack(frac, mutedState.value)
                                        repeat(4) {
                                            shards.add(
                                                IceShard(
                                                    x = pos.x,
                                                    y = pos.y,
                                                    vx = (Random.nextFloat() - 0.5f) * 280f,
                                                    vy = -60f - Random.nextFloat() * 190f,
                                                    alpha = 0.95f,
                                                    size = 2.5f + Random.nextFloat() * 4f,
                                                )
                                            )
                                        }
                                        shardTick++
                                        if (frac >= 0.38f) {
                                            triggerShatter(pos.x, pos.y)
                                        }
                                    }
                                }

                                scratchAt(down.position)
                                try {
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!ch.pressed) break
                                        ch.consume()
                                        scratchAt(ch.position)
                                    }
                                } finally {
                                    onInteractState.value(false)
                                }
                            }
                        }
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            // Содержимое (#1 собеседник) с динамическим размытием подо льдом
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp)
                    .then(
                        if (innerBlurDp > 0.4f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.blur(innerBlurDp.dp)
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center,
            ) {
                content()
            }

            // Процедурный иней и трещины поверх нерасчищенных ячеек
            if (!shattered || shards.isNotEmpty()) {
                val hdrIce = Color(0xFFA5F3FC).hdrBoost(hdr, 1.55f)
                val hdrWhite = Color.White.hdrBoost(hdr, 1.45f)
                Canvas(modifier = Modifier.matchParentSize()) {
                    @Suppress("UNUSED_EXPRESSION")
                    shardTick
                    val w = size.width
                    val h = size.height
                    if (!shattered) {
                        val cellW = w / cols
                        val cellH = h / rows
                        for (r in 0 until rows) {
                            for (c in 0 until cols) {
                                val idx = r * cols + c
                                if (cleared[idx]) continue
                                val cx = (c + 0.5f) * cellW
                                val cy = (r + 0.5f) * cellH
                                drawCircle(
                                    brush = wrappedRadialGradient(
                                        colors = listOf(
                                            Color(0xD6C8F4FF),
                                            Color(0x887DD3FC),
                                            Color.Transparent,
                                        ),
                                        center = Offset(cx, cy),
                                        radius = maxOf(cellW, cellH) * 0.95f,
                                    ),
                                    radius = maxOf(cellW, cellH) * 0.95f,
                                    center = Offset(cx, cy),
                                )
                                // Кристальная грань
                                if ((r + c) % 2 == 0) {
                                    val rad = minOf(cellW, cellH) * 0.34f
                                    drawLine(
                                        color = hdrWhite.copy(alpha = 0.55f),
                                        start = Offset(cx - rad, cy - rad * 0.4f),
                                        end = Offset(cx + rad, cy + rad * 0.4f),
                                        strokeWidth = 1.2.dp.toPx(),
                                    )
                                    drawLine(
                                        color = hdrIce.copy(alpha = 0.45f),
                                        start = Offset(cx, cy - rad),
                                        end = Offset(cx, cy + rad),
                                        strokeWidth = 1.dp.toPx(),
                                    )
                                }
                            }
                        }
                    }

                    // Разлетающиеся HDR-осколки льда
                    for (sh in shards) {
                        val px = if (sh.x in 0f..1f && sh.y in 0f..1f) sh.x * w else sh.x
                        val py = if (sh.x in 0f..1f && sh.y in 0f..1f) sh.y * h else sh.y
                        val a = sh.alpha.coerceIn(0f, 1f)
                        drawCircle(hdrIce.copy(alpha = a * 0.45f), radius = sh.size * 2.1f, center = Offset(px, py))
                        drawCircle(hdrWhite.copy(alpha = a), radius = sh.size, center = Offset(px, py))
                    }
                }
            }

            // Приглашение потереть иней
            if (!shattered) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color(0xA6050B18))
                        .border(0.8.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(99.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.wrapped_hint_scratch_ice),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

// ── 4. Глава 6: Интерактивный 3D-голографический коллекционный постер ───────────────────────

/**
 * Коллекционная карточка архетипа Wrapped 2026:
 * - Физическое 3D-вращение пальцем + гироскоп с пружинным возвратом и трещоткой каждые 15°.
 * - Переливающаяся радужная фольга (IdCardMaterials.UniqueFoil) + HDR-блик.
 * - Строгая безоверлапная сетка внутри карточки: никаких наплывов «2026» на заголовок.
 * - Отдельная запись [posterGraphicsLayer] до 3D-поворота для кристально ровного PNG-экспорта.
 */
@Composable
fun InteractiveHoloPoster(
    data: WrappedData,
    archetype: WrappedArchetype,
    archetypeTitle: String,
    archetypeDesc: String,
    activeMode: IdMode,
    gyroTilt: Offset,
    hdr: WrappedHdrState,
    sharing: Boolean,
    compact: Boolean,
    posterGraphicsLayer: GraphicsLayer,
    haptics: WrappedHaptics,
    onInteractingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val rotX = remember { Animatable(0f) }
    val rotY = remember { Animatable(0f) }
    var dragRx by remember { mutableFloatStateOf(0f) }
    var dragRy by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var lastDetent by remember { mutableIntStateOf(0) }
    val interactCb = rememberUpdatedState(onInteractingChanged)

    val inf = rememberInfiniteTransition(label = "holo_sweep")
    // Плавный «пинг-понг» без скачка при перезапуске цикла
    val shimmer by inf.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shimmer",
    )

    val curRx = if (dragging) dragRx else rotX.value
    val curRy = if (dragging) dragRy else rotY.value
    val totalRx = if (sharing) 0f else (curRx - gyroTilt.y * 6.5f).coerceIn(-16f, 16f)
    val totalRy = if (sharing) 0f else (curRy + gyroTilt.x * 8.0f).coerceIn(-18f, 18f)
    val foilShift = ((totalRy / 18f) * 0.35f + shimmer * 0.65f)

    val km = remember(data.signal.stepsTotal) {
        val v = (data.signal.stepsTotal * 0.75) / 1000.0
        if (v >= 10) v.roundToInt().toString() else String.format(Locale.US, "%.1f", v)
    }
    val topPeerName = data.messaging.topPeers.firstOrNull()?.displayName?.ifBlank { "—" } ?: "—"
    val badge = when (activeMode) {
        IdMode.PROTOGEN -> "QC // PROTOGEN"
        IdMode.BEAST -> "BEAST WRAPPED"
        IdMode.STANDARD -> "VISORLINK WRAPPED"
    }

    val shape = RoundedCornerShape(26.dp)

    // Запас пространства под 3D-перспективу, чтобы углы никогда не резались границами Scroll/AnimatedContent
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 14.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    dragRx = rotX.value
                    dragRy = rotY.value
                    dragging = true
                    interactCb.value(true)
                    try {
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) break
                            val delta = ch.positionChange()
                            if (abs(delta.x) > 0.5f || abs(delta.y) > 0.5f) {
                                ch.consume()
                                dragRy = (dragRy + delta.x * 0.14f).coerceIn(-16f, 16f)
                                dragRx = (dragRx - delta.y * 0.12f).coerceIn(-13f, 13f)
                                val det = floor((dragRy + dragRx) / 12f).toInt()
                                if (det != lastDetent) {
                                    lastDetent = det
                                    haptics.performCardDetent((abs(delta.x) / 18f).coerceIn(0f, 1f))
                                }
                            }
                        }
                    } finally {
                        val releaseRx = dragRx
                        val releaseRy = dragRy
                        dragging = false
                        interactCb.value(false)
                        scope.launch {
                            rotY.snapTo(releaseRy)
                            rotY.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
                        }
                        scope.launch {
                            rotX.snapTo(releaseRx)
                            rotX.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        // Внешняя 3D-обёртка (только экранный рендер, не искажает PNG-экспорт)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    rotationX = totalRx
                    rotationY = totalRy
                    val pressScale = if (dragging) 0.985f else 1f
                    scaleX = pressScale
                    scaleY = pressScale
                    cameraDistance = 18f * density
                    clip = false
                },
        ) {
            // Записываемый плоский постер для PNG-экспорта (скругление строго внутри записи)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithContent {
                        posterGraphicsLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(posterGraphicsLayer)
                    }
                    .clip(shape)
                    .background(
                        wrappedLinearGradient(
                            colors = listOf(archetype.gradTop, archetype.gradMid, archetype.gradBot),
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        brush = wrappedLinearGradient(
                            listOf(
                                Color.White.hdrBoost(hdr, 1.35f).copy(alpha = 0.45f),
                                archetype.accent.hdrBoost(hdr, 1.25f).copy(alpha = 0.35f),
                                Color.White.copy(alpha = 0.10f),
                            )
                        ),
                        shape = shape,
                    ),
            ) {
                // Мягкий голографический блик (без BlendMode.Screen — стабильно в Extended-sRGB и HDR)
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    if (w <= 1f || h <= 1f) return@Canvas
                    val sx = foilShift * w
                    drawRect(
                        brush = wrappedLinearGradient(
                            colors = listOf(Color.Transparent) +
                                IdCardMaterials.UniqueFoil.map { it.copy(alpha = 0.08f) } +
                                listOf(Color.Transparent),
                            start = Offset(sx - w * 0.42f, 0f),
                            end = Offset(sx + w * 0.42f, h),
                        ),
                    )
                    val hdrBeam = Color.White.hdrBoost(hdr, 1.4f)
                    drawRect(
                        brush = wrappedLinearGradient(
                            colors = listOf(Color.Transparent, hdrBeam.copy(alpha = 0.12f), Color.Transparent),
                            start = Offset(sx - w * 0.16f, 0f),
                            end = Offset(sx + w * 0.16f, h),
                        ),
                    )
                }

                // Строгая вёрстка без единого абсолютного наложения текста
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = if (compact) 14.dp else 18.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 13.dp),
                ) {
                    // Строка 1: Бейдж режима слева + Год 2026 справа (гарантированно без наложений)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(99.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(99.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_launcher_foreground),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = badge,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(Modifier.size(8.dp))

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(Color.Black.copy(alpha = 0.34f))
                                .border(0.8.dp, archetype.accent.copy(alpha = 0.55f), RoundedCornerShape(99.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = data.year.toString(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                color = archetype.accent.hdrBoost(hdr, 1.35f),
                            )
                        }
                    }

                    // Строка 2: Архетип
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "${stringResource(R.string.wrapped_your_archetype).uppercase()} · @${data.profile.username.ifBlank { "visorlink" }}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = archetype.accent.hdrBoost(hdr, 1.3f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = archetypeTitle,
                            fontSize = if (compact) 22.sp else 26.sp,
                            lineHeight = if (compact) 25.sp else 29.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = archetypeDesc,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = Color.White.copy(alpha = 0.86f),
                            maxLines = if (compact) 2 else 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Строка 3: Сетка 2×2 статистики
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HoloPosterCell(
                                value = NumberFormat.getIntegerInstance().format(data.messaging.sentTotal),
                                label = stringResource(R.string.wrapped_sent),
                                modifier = Modifier.weight(1f),
                            )
                            HoloPosterCell(
                                value = data.signal.streakBest.toString(),
                                label = stringResource(R.string.wrapped_best_streak),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HoloPosterCell(
                                value = "$km km",
                                label = stringResource(R.string.wrapped_steps_label),
                                modifier = Modifier.weight(1f),
                            )
                            HoloPosterCell(
                                value = topPeerName,
                                label = stringResource(R.string.wrapped_top_peer),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Строка 4: Подвал карточки
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = data.profile.displayName.ifBlank { "User" },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.84f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = "visorlink.org · ${data.year}",
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color.White.copy(alpha = 0.68f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HoloPosterCell(value: String, label: String, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.34f))
            .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = value,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            fontSize = 10.5.sp,
            color = Color.White.copy(alpha = 0.74f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
