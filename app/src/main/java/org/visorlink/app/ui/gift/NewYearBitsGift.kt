package org.visorlink.app.ui.gift

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Toll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.visorlink.app.R
import org.visorlink.app.data.repository.NewYearBitsRepository
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val NY_GOLD = Color(0xFFFFD166)
private val NY_AMBER = Color(0xFFF59E0B)
private val NY_ICE = Color(0xFF7DD3FC)
private val NY_PINK = Color(0xFFF472B6)
private val NY_CARD_TOP = Color(0xFF18223A)
private val NY_CARD_BOTTOM = Color(0xFF0E1322)
private val NY_INK_DARK = Color(0xFF1A1204)

private enum class NewYearBitsPhase { SEALED, OPENING, REVEALED }

private data class FireworkParticle(
    val originXFrac: Float,
    val originYFrac: Float,
    val angle: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val delayFrac: Float,
    val isCoin: Boolean,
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
                    .background(Brush.linearGradient(listOf(NY_GOLD, NY_AMBER))),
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
 * Полноэкранный диалог-анимация новогоднего подарка 2000 Bits (31 декабря).
 * В [demoPreview] проигрывает всю анимацию без обращения к серверу (для меню разработчика).
 */
@Composable
fun NewYearBitsReveal(
    onDismiss: () -> Unit,
    onClaimed: () -> Unit = {},
    demoPreview: Boolean = false,
    repo: NewYearBitsRepository = koinInject(),
) {
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()
    val tokens = VlTheme.tokens

    var phase by remember { mutableStateOf(NewYearBitsPhase.SEALED) }
    var alreadyClaimed by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var targetAmount by remember { mutableIntStateOf(NewYearBitsRepository.DEFAULT_AMOUNT) }

    val burstAnim = remember { Animatable(0f) }
    val countAnim = remember { Animatable(0f) }
    val flashAnim = remember { Animatable(0f) }

    val infinite = rememberInfiniteTransition(label = "ny_bits_orbit")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(12_000, easing = LinearEasing)),
        label = "orbit",
    )
    val shake by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(140, easing = LinearEasing), RepeatMode.Reverse),
        label = "shake",
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse",
    )

    // Генерируем 3 залпа салюта + золотые ромбы-монетки Bits
    val particles = remember {
        val rnd = Random(20261231)
        val palette = listOf(NY_GOLD, NY_AMBER, Color.White, NY_ICE, NY_PINK)
        val origins = listOf(
            Triple(0.50f, 0.44f, 0.00f),
            Triple(0.24f, 0.28f, 0.16f),
            Triple(0.76f, 0.26f, 0.30f),
            Triple(0.50f, 0.22f, 0.44f),
        )
        buildList {
            origins.forEachIndexed { idx, (ox, oy, dFrac) ->
                val count = if (idx == 0) 64 else 38
                repeat(count) { i ->
                    val angle = (2.0 * PI * i / count + (rnd.nextFloat() - 0.5f) * 0.25).toFloat()
                    val isCoin = rnd.nextFloat() < 0.24f
                    add(
                        FireworkParticle(
                            originXFrac = ox,
                            originYFrac = oy,
                            angle = angle,
                            speed = (0.14f + rnd.nextFloat() * 0.36f) * if (idx == 0) 1.2f else 0.95f,
                            size = if (isCoin) 6f + rnd.nextFloat() * 4f else 2.5f + rnd.nextFloat() * 3.5f,
                            color = if (isCoin) NY_GOLD else palette[rnd.nextInt(palette.size)],
                            delayFrac = dFrac,
                            isCoin = isCoin,
                            spin = (rnd.nextFloat() - 0.5f) * 360f,
                        )
                    )
                }
            }
        }
    }

    LaunchedEffect(phase) {
        if (phase == NewYearBitsPhase.REVEALED) {
            haptic.perform(HapticType.SUCCESS, true)
            launch {
                flashAnim.snapTo(1f)
                flashAnim.animateTo(0f, tween(520, easing = EaseOutCubic))
            }
            launch {
                burstAnim.snapTo(0f)
                burstAnim.animateTo(1f, tween(2400, easing = LinearEasing))
            }
            launch {
                countAnim.snapTo(0f)
                countAnim.animateTo(1f, tween(1300, easing = EaseOutCubic))
            }
        }
    }

    fun openGift() {
        if (phase != NewYearBitsPhase.SEALED) return
        errorMessage = null
        phase = NewYearBitsPhase.OPENING
        haptic.perform(HapticType.CLICK, true)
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
                if (elapsed < 850L) delay(850L - elapsed)
                alreadyClaimed = already
                phase = NewYearBitsPhase.REVEALED
                if (!demoPreview) onClaimed()
            } catch (e: Exception) {
                phase = NewYearBitsPhase.SEALED
                errorMessage = e.message ?: "Не удалось получить подарок"
            }
        }
    }

    val formattedCount = remember(countAnim.value, targetAmount) {
        val current = (targetAmount * countAnim.value).toInt()
        NumberFormat.getIntegerInstance(Locale.getDefault()).format(current)
    }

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
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xE0121C34),
                            Color(0xF2070B14),
                        )
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            // Слой салютов и золотых монет Bits
            if (phase == NewYearBitsPhase.REVEALED && burstAnim.value > 0f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val tGlobal = burstAnim.value
                    val minDim = size.minDimension
                    for (p in particles) {
                        val localT = ((tGlobal - p.delayFrac) / (1f - p.delayFrac)).coerceIn(0f, 1f)
                        if (localT <= 0f || localT >= 1f) continue
                        val eased = 1f - (1f - localT) * (1f - localT)
                        val dist = p.speed * minDim * eased
                        val gravityOffset = 0.24f * minDim * localT * localT
                        val cx = size.width * p.originXFrac + cos(p.angle) * dist
                        val cy = size.height * p.originYFrac + sin(p.angle) * dist + gravityOffset
                        val alpha = (1f - localT).coerceIn(0f, 1f)

                        if (p.isCoin) {
                            val r = p.size.dp.toPx()
                            rotate(degrees = p.spin * localT, pivot = Offset(cx, cy)) {
                                val path = Path().apply {
                                    moveTo(cx, cy - r)
                                    lineTo(cx + r * 0.72f, cy)
                                    lineTo(cx, cy + r)
                                    lineTo(cx - r * 0.72f, cy)
                                    close()
                                }
                                drawPath(path = path, color = p.color.copy(alpha = alpha))
                            }
                        } else {
                            drawCircle(
                                color = p.color.copy(alpha = alpha),
                                radius = p.size.dp.toPx(),
                                center = Offset(cx, cy),
                            )
                        }
                    }
                }
            }

            val cardShape = tokens.shapes.adapt(RoundedCornerShape(28.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .clip(cardShape)
                    .background(Brush.verticalGradient(listOf(NY_CARD_TOP, NY_CARD_BOTTOM)), cardShape)
                    .border(
                        width = 1.2.dp,
                        color = NY_GOLD.copy(alpha = if (phase == NewYearBitsPhase.REVEALED) 0.65f else 0.34f),
                        shape = cardShape,
                    )
                    .padding(horizontal = 24.dp, vertical = 26.dp),
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Бейджи даты и демо-режима
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val badgeShape = tokens.shapes.adapt(CircleShape)
                        Row(
                            modifier = Modifier
                                .clip(badgeShape)
                                .background(NY_GOLD.copy(alpha = 0.16f), badgeShape)
                                .border(0.8.dp, NY_GOLD.copy(alpha = 0.4f), badgeShape)
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = NY_GOLD,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = stringResource(R.string.ny_bits_date_badge),
                                color = NY_GOLD,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (demoPreview) {
                            Row(
                                modifier = Modifier
                                    .clip(badgeShape)
                                    .background(NY_ICE.copy(alpha = 0.16f), badgeShape)
                                    .border(0.8.dp, NY_ICE.copy(alpha = 0.4f), badgeShape)
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = "DEMO",
                                    color = NY_ICE,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Центральная сцена: орбитальные кольца, вспышка и эмблема
                    Box(
                        modifier = Modifier.size(152.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(NY_GOLD.copy(alpha = 0.30f), Color.Transparent),
                                    center = center,
                                    radius = size.minDimension * 0.56f * pulse,
                                ),
                                radius = size.minDimension * 0.56f * pulse,
                                center = center,
                            )
                            rotate(degrees = orbitAngle, pivot = center) {
                                drawCircle(
                                    color = NY_GOLD.copy(alpha = 0.34f),
                                    radius = size.minDimension * 0.44f,
                                    center = center,
                                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
                                )
                            }
                            rotate(degrees = -orbitAngle * 1.4f, pivot = center) {
                                drawArc(
                                    color = NY_ICE.copy(alpha = 0.42f),
                                    startAngle = 0f,
                                    sweepAngle = 110f,
                                    useCenter = false,
                                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                                )
                                drawArc(
                                    color = NY_GOLD.copy(alpha = 0.45f),
                                    startAngle = 180f,
                                    sweepAngle = 110f,
                                    useCenter = false,
                                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                                )
                            }
                            if (flashAnim.value > 0.01f) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = flashAnim.value * 0.9f),
                                            NY_GOLD.copy(alpha = flashAnim.value * 0.45f),
                                            Color.Transparent,
                                        ),
                                        center = center,
                                        radius = size.minDimension * (0.4f + (1f - flashAnim.value) * 0.65f),
                                    ),
                                    radius = size.minDimension * (0.4f + (1f - flashAnim.value) * 0.65f),
                                    center = center,
                                )
                            }
                        }

                        val emblemShape = tokens.shapes.adapt(
                            if (phase == NewYearBitsPhase.REVEALED) CircleShape else RoundedCornerShape(28.dp)
                        )
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .graphicsLayer {
                                    rotationZ = if (phase == NewYearBitsPhase.OPENING) shake * 6f else 0f
                                    val s = when (phase) {
                                        NewYearBitsPhase.OPENING -> 1.05f
                                        NewYearBitsPhase.REVEALED -> 1.02f
                                        NewYearBitsPhase.SEALED -> 1f
                                    }
                                    scaleX = s
                                    scaleY = s
                                }
                                .clip(emblemShape)
                                .background(
                                    Brush.linearGradient(listOf(NY_GOLD, NY_AMBER)),
                                    emblemShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (phase == NewYearBitsPhase.REVEALED) {
                                    Icons.Rounded.Toll
                                } else {
                                    Icons.Rounded.CardGiftcard
                                },
                                contentDescription = null,
                                tint = NY_INK_DARK,
                                modifier = Modifier.size(44.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    if (phase == NewYearBitsPhase.REVEALED) {
                        Text(
                            text = stringResource(R.string.ny_bits_revealed_title),
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(12.dp))

                        val amountShape = tokens.shapes.adapt(RoundedCornerShape(20.dp))
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn() + scaleIn(initialScale = 0.8f),
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(amountShape)
                                    .background(NY_GOLD.copy(alpha = 0.14f), amountShape)
                                    .border(1.dp, NY_GOLD.copy(alpha = 0.42f), amountShape)
                                    .padding(horizontal = 22.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "+$formattedCount",
                                    color = NY_GOLD,
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-1).sp,
                                )
                                Text(
                                    text = "BITS",
                                    color = NY_GOLD.copy(alpha = 0.9f),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(bottom = 5.dp),
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = when {
                                demoPreview -> stringResource(R.string.ny_bits_demo_desc)
                                alreadyClaimed -> stringResource(R.string.ny_bits_already_desc)
                                else -> stringResource(R.string.ny_bits_claimed_desc)
                            },
                            color = Color.White.copy(alpha = 0.76f),
                            fontSize = 13.5.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp,
                        )
                        Spacer(Modifier.height(20.dp))

                        val btnShape = tokens.shapes.adapt(RoundedCornerShape(18.dp))
                        Surface(
                            onClick = onDismiss,
                            shape = btnShape,
                            color = NY_GOLD,
                            contentColor = NY_INK_DARK,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.ny_bits_done_cta),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                )
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.ny_bits_banner_title),
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.ny_bits_sealed_desc),
                            color = Color.White.copy(alpha = 0.76f),
                            fontSize = 13.5.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp,
                        )
                        if (errorMessage != null) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = errorMessage!!,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Spacer(Modifier.height(20.dp))

                        val btnShape = tokens.shapes.adapt(RoundedCornerShape(18.dp))
                        Surface(
                            onClick = { openGift() },
                            enabled = phase == NewYearBitsPhase.SEALED,
                            shape = btnShape,
                            color = NY_GOLD,
                            contentColor = NY_INK_DARK,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(
                                        if (phase == NewYearBitsPhase.OPENING) R.string.ny_bits_opening_cta
                                        else R.string.ny_bits_open_cta
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
