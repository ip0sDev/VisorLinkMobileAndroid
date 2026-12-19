package org.visorlink.app.ui.idcard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.visorlink.app.R
import org.visorlink.app.data.idcard.IdSkin
import org.visorlink.app.data.idcard.IdSkinWearer
import org.visorlink.app.data.repository.IdCardRepository
import org.visorlink.app.data.repository.IdCardState
import org.visorlink.app.data.repository.UserRepository
import org.visorlink.app.data.repository.card
import org.visorlink.app.ui.components.idcard.IdCardPerson
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val FROST_ICE = Color(0xFF6BE6FF)
private val FROST_GOLD = Color(0xFFFFD166)
private val FROST_GLOW = Color(0xFFC8F3FF)

/**
 * Новогодний баннер над списком чатов (20 декабря — 1 января, флаг `vl_frost_claim`):
 * пульсирует ледяным цианом и проверяет `frostGiftAvailable` раз в 5 минут и при ON_RESUME.
 */
@Composable
fun FrostGiftBanner(
    uid: String,
    onOpenReveal: () -> Unit,
    modifier: Modifier = Modifier,
    repo: IdCardRepository = koinInject()
) {
    var available by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun checkAvailability() {
        scope.launch {
            try {
                available = repo.frostGiftAvailable()
            } catch (_: Exception) {
                available = false
            }
        }
    }

    LaunchedEffect(uid) {
        checkAvailability()
        while (true) {
            delay(300_000L) // 5 минут
            checkAvailability()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                checkAvailability()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (!available) return

    val infiniteTransition = rememberInfiniteTransition(label = "frost_glow")
    val glowFrac by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    val shape = RoundedCornerShape(18.dp)
    val haptic = rememberHaptic()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(
                width = 1.2.dp,
                color = FROST_ICE.copy(alpha = 0.35f + 0.4f * glowFrac),
                shape = shape
            )
            .clickable {
                haptic.perform(HapticType.CLICK, true)
                onOpenReveal()
            }
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Canvas(modifier = Modifier.size(40.dp)) {
                drawFrostGiftBox(size, lid = 0f, glow = 0.28f, wobble = 0f)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.idcard_frost_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.idcard_frost_banner_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = FROST_ICE.copy(alpha = 0.92f)
            )
        }
    }
}

/**
 * Диалог раскрытия новогоднего подарка VL Frost:
 * 1. Зимняя коробка трясётся (мин. 1.4 с), пока идёт сетевой запрос claimFrostGift.
 * 2. Взрыв ледяных, золотых и белых искр, крышка слетает.
 * 3. 3D-разворот лимитированной карты VL Frost.
 * 4. Кнопки «Оставить» и «Надеть».
 */
@Composable
fun FrostGiftReveal(
    uid: String,
    onDismiss: () -> Unit,
    demoPreview: Boolean = false,
    repo: IdCardRepository = koinInject(),
    users: UserRepository = koinInject()
) {
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()

    var skin by remember { mutableStateOf<IdSkin?>(null) }
    var error by remember { mutableStateOf<Throwable?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    var isEquipped by remember { mutableStateOf(false) }

    val burstAnim = remember { Animatable(0f) }

    val infiniteShake = rememberInfiniteTransition(label = "frost_box_shake")
    val shakeVal by infiniteShake.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(250, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shake"
    )

    val profile by remember(uid) { users.userProfileFlow(uid) }.collectAsStateWithLifecycle(initialValue = null)
    val cardState by remember(uid) { repo.cardFlow(uid) }.collectAsStateWithLifecycle(initialValue = IdCardState.Loading)
    val card = cardState.card

    LaunchedEffect(Unit) {
        val startTime = System.currentTimeMillis()
        try {
            val claimed = if (demoPreview) {
                val now = System.currentTimeMillis()
                val traits = org.visorlink.app.data.idcard.IdCardGenerator.generateTraits(20270101L)
                IdSkin(
                    id = "demo_vl_frost",
                    serial = "VL-FROST-2027",
                    traits = traits,
                    edition = org.visorlink.app.data.idcard.IdEdition.EPIC,
                    mintedAt = now,
                    obtainedAt = now,
                    origin = org.visorlink.app.data.idcard.IdSkinOrigin.GIFT,
                    custom = org.visorlink.app.data.idcard.IdCustomLook(
                        base = "#0E243C",
                        primary = "#6BE6FF",
                        secondary = "#FFD166",
                        holo = null,
                        label = "VL Frost · 2027",
                        pattern = org.visorlink.app.data.idcard.IdPattern.VL_FROST,
                    ),
                )
            } else {
                repo.claimFrostGift()
            }
            val elapsed = System.currentTimeMillis() - startTime
            if (elapsed < 1400L) delay(1400L - elapsed)

            skin = claimed
            haptic.perform(HapticType.SUCCESS, true)
            burstAnim.animateTo(1f, tween(1900, easing = LinearEasing))
        } catch (e: Throwable) {
            val elapsed = System.currentTimeMillis() - startTime
            if (elapsed < 1400L) delay(1400L - elapsed)
            error = e
        }
    }

    fun equip() {
        val s = skin ?: return
        if (isBusy) return
        isBusy = true
        scope.launch {
            try {
                if (!demoPreview) {
                    repo.equipSkin(s.id)
                }
                haptic.perform(HapticType.CLICK, true)
                isEquipped = true
                delay(500)
                onDismiss()
            } catch (e: Throwable) {
                error = e
                isBusy = false
            }
        }
    }

    val wearer = card?.wearer(profile) ?: IdSkinWearer()
    val person = profile?.idCardPerson() ?: IdCardPerson(null, null, null)

    IdOverlay(onDismiss = { if (!isBusy) onDismiss() }, dismissible = !isBusy) {
        OverlayKicker(stringResource(R.string.idcard_frost_kicker).uppercase())
        OverlayTitle(stringResource(R.string.idcard_frost_title))

        val b = burstAnim.value
        val stageWidth = 280.dp
        val stageHeight = 220.dp

        Box(
            modifier = Modifier
                .width(stageWidth)
                .height(stageHeight),
            contentAlignment = Alignment.Center
        ) {
            // Вспышка ледяных и золотых искр
            if (skin != null && b > 0f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawFrostBurst(size, b)
                }
            }

            // Подарочная зимняя коробка
            val boxFade = if (skin == null) 1f else (1f - ((b - 0.25f) / 0.3f)).coerceIn(0f, 1f)
            if (boxFade > 0f) {
                val wobble = if (skin == null) shakeVal * 0.12f else 0f
                val lid = (b / 0.3f).coerceIn(0f, 1f)
                Canvas(
                    modifier = Modifier
                        .size(110.dp)
                        .graphicsLayer { alpha = boxFade }
                ) {
                    drawFrostGiftBox(
                        size,
                        lid = EaseOut.transform(lid),
                        glow = if (skin == null) 0.18f else b.coerceIn(0f, 1f),
                        wobble = wobble
                    )
                }
            }

            // 3D-разворот полученной карты
            if (skin != null) {
                val cardT = EaseOutBack.transform(((b - 0.28f) / 0.55f).coerceIn(0f, 1f))
                if (cardT > 0f) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                rotationY = (1f - cardT) * 180f
                                scaleX = 0.55f + 0.45f * cardT
                                scaleY = 0.55f + 0.45f * cardT
                                alpha = cardT
                            }
                    ) {
                        IdSkinThumb(
                            look = skin!!.look,
                            wearer = wearer,
                            person = person,
                            mintedAt = skin!!.mintedAt,
                            width = stageWidth,
                            interactive = b >= 1f
                        )
                    }
                }
            }
        }

        if (skin == null && error == null) {
            MutedText(stringResource(R.string.idcard_frost_opening))
        }

        if (skin != null) {
            EditionChip(skin!!.edition, large = true)
        }

        if (error != null) {
            SkinError(skinErrorText(error!!))
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 12.dp)
        ) {
            if (skin == null && error != null) {
                SkinActionButton(stringResource(R.string.action_cancel), onDismiss, primary = false)
            }
            if (skin != null) {
                SkinActionButton(stringResource(R.string.idskin_roll_keep), onDismiss, primary = false, enabled = !isBusy)
                SkinActionButton(
                    text = when {
                        isEquipped -> stringResource(R.string.idskin_equipped)
                        isBusy -> stringResource(R.string.idskin_equipping)
                        else -> stringResource(R.string.idskin_roll_equip)
                    },
                    onClick = ::equip,
                    enabled = !isBusy && !isEquipped,
                    icon = Icons.Default.Check
                )
            }
        }
    }
}

// ── Рисование новогодней коробки (зимний сапфир + золотая лента + ледяная LED-точка) ──

private fun DrawScope.drawFrostGiftBox(size: Size, lid: Float, glow: Float, wobble: Float) {
    val w = size.width
    val h = size.height

    translate(w / 2f, h * 0.9f) {
        rotate(wobble * 180f / PI.toFloat()) {
            translate(-w / 2f, -h * 0.9f) {
                val bodyTop = h * 0.42f
                val bodyRect = Rect(w * 0.14f, bodyTop, w * 0.86f, bodyTop + h * 0.48f)

                if (glow > 0f) {
                    val radius = w * (0.35f + 0.52f * glow)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(FROST_GLOW.copy(alpha = 0.88f * glow), Color.Transparent),
                            center = Offset(w / 2f, bodyTop),
                            radius = radius
                        ),
                        radius = radius,
                        center = Offset(w / 2f, bodyTop)
                    )
                }

                // Корпус коробки
                val body = Path().apply {
                    addRoundRect(RoundRect(bodyRect, CornerRadius(w * 0.07f)))
                }
                drawPath(
                    body,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF1D4D73), Color(0xFF0C2238)),
                        start = bodyRect.topLeft,
                        end = bodyRect.bottomRight
                    )
                )

                // Золотая лента
                val ribbonW = w * 0.14f
                drawRect(
                    color = FROST_GOLD,
                    topLeft = Offset(w / 2f - ribbonW / 2f, bodyTop),
                    size = Size(ribbonW, bodyRect.height)
                )

                // Крышка с бантом
                val lift = lid * h * 0.55f
                translate(w / 2f, h * 0.36f) {
                    rotate(-lid * 28f) {
                        translate(-w / 2f, -h * 0.36f - lift) {
                            val lidRect = Rect(w * 0.08f, h * 0.28f, w * 0.92f, h * 0.44f)
                            val lidPath = Path().apply {
                                addRoundRect(RoundRect(lidRect, CornerRadius(w * 0.06f)))
                            }
                            drawPath(
                                lidPath,
                                brush = Brush.linearGradient(
                                    colors = listOf(Color(0xFF286999), Color(0xFF133352)),
                                    start = lidRect.topLeft,
                                    end = lidRect.bottomRight
                                )
                            )
                            drawRect(
                                color = FROST_GOLD,
                                topLeft = Offset(w / 2f - ribbonW / 2f, lidRect.top),
                                size = Size(ribbonW, lidRect.height)
                            )
                            drawOval(
                                color = FROST_GOLD,
                                topLeft = Offset(w * 0.29f, h * 0.145f),
                                size = Size(w * 0.22f, h * 0.15f),
                                style = Stroke(width = w * 0.06f, cap = StrokeCap.Round)
                            )
                            drawOval(
                                color = FROST_GOLD,
                                topLeft = Offset(w * 0.49f, h * 0.145f),
                                size = Size(w * 0.22f, h * 0.15f),
                                style = Stroke(width = w * 0.06f, cap = StrokeCap.Round)
                            )
                        }
                    }
                }

                // Ледяной LED-индикатор на корпусе
                drawCircle(FROST_ICE, radius = w * 0.036f, center = Offset(w * 0.3f, bodyTop + h * 0.24f))
            }
        }
    }
}

// ── Взрыв ледяных и золотых искр при раскрытии ──

private data class FrostBurstPart(val angle: Float, val speed: Float, val size: Float, val hue: Int, val star: Boolean)

private val FROST_BURST_PARTS = List(48) { i ->
    val r = Random(i * 6173 + 11)
    FrostBurstPart(
        angle = r.nextFloat() * 2f * PI.toFloat(),
        speed = 0.35f + r.nextFloat() * 0.78f,
        size = 1.5f + r.nextFloat() * 3.5f,
        hue = r.nextInt(3),
        star = r.nextFloat() < 0.42f
    )
}

private fun DrawScope.drawFrostBurst(size: Size, t: Float) {
    if (t <= 0f) return
    val c = Offset(size.width / 2f, size.height / 2f)
    val r = size.minDimension / 2f
    val out = EaseOutCubic.transform(t.coerceIn(0f, 1f))

    val ringAlpha = (1f - t).coerceIn(0f, 1f)
    drawCircle(
        color = FROST_ICE.copy(alpha = ringAlpha),
        radius = r * (0.1f + 0.82f * out),
        center = c,
        style = Stroke(width = 3f * (1f - t) * density)
    )

    val colors = listOf(FROST_ICE, FROST_GOLD, Color.White)
    for (p in FROST_BURST_PARTS) {
        val d = out * p.speed * r * 1.85f
        val pos = c + Offset(cos(p.angle) * d, sin(p.angle) * d + t * t * r * 0.32f)
        val a = (1f - t).coerceIn(0f, 1f)
        val color = colors[p.hue].copy(alpha = a)

        if (p.star) {
            val s = p.size * 2.2f * density
            val path = Path().apply {
                moveTo(pos.x, pos.y - s)
                quadraticBezierTo(pos.x + s * 0.16f, pos.y - s * 0.16f, pos.x + s, pos.y)
                quadraticBezierTo(pos.x + s * 0.16f, pos.y + s * 0.16f, pos.x, pos.y + s)
                quadraticBezierTo(pos.x - s * 0.16f, pos.y + s * 0.16f, pos.x - s, pos.y)
                quadraticBezierTo(pos.x - s * 0.16f, pos.y - s * 0.16f, pos.x, pos.y - s)
                close()
            }
            drawPath(path, color)
        } else {
            drawCircle(color, radius = p.size * density, center = pos)
        }
    }
}
