package org.visorlink.app.ui.components.chatlist

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import org.koin.compose.koinInject
import org.visorlink.app.data.model.SyncState
import org.visorlink.app.data.repository.FlagsRepository
import org.visorlink.app.ui.components.led.*
import org.visorlink.app.ui.theme.VlTheme
import java.util.Calendar

/** Праздничное поздравление Линка по дате: 25 дек и 7 янв — Рождество, 31 дек — 1 янв — Новый год. */
data class HolidayGreeting(
    val text: String,
    val expression: VlLedExpression,
)

fun holidayGreeting(
    monthZeroBased: Int,
    dayOfMonth: Int,
    language: String = "ru",
): HolidayGreeting? {
    val en = language.equals("en", ignoreCase = true)
    return when {
        (monthZeroBased == Calendar.DECEMBER && dayOfMonth == 25) ||
            (monthZeroBased == Calendar.JANUARY && dayOfMonth == 7) ->
            HolidayGreeting(if (en) "MERRY CHRISTMAS!" else "С РОЖДЕСТВОМ!", VlLedExpression.PARTY)
        (monthZeroBased == Calendar.DECEMBER && dayOfMonth == 31) ||
            (monthZeroBased == Calendar.JANUARY && dayOfMonth == 1) ->
            HolidayGreeting(if (en) "HAPPY NEW YEAR!" else "С НОВЫМ ГОДОМ!", VlLedExpression.PARTY)
        else -> null
    }
}

/**
 * Выражение мордочки по состоянию связи: нет сети — спит, синхронизация — глаза бегают.
 */
fun chatBoardExpression(
    online: Boolean,
    sync: SyncState,
    holiday: HolidayGreeting? = null,
    winterTheme: Boolean = false,
): VlLedExpression {
    if (!online) return VlLedExpression.SLEEPY
    if (sync != SyncState.SYNCED) return VlLedExpression.SCAN
    return holiday?.expression ?: if (winterTheme) VlLedExpression.FROST else VlLedExpression.HAPPY
}

/**
 * Сегменты бегущей строки табло.
 */
fun chatBoardSegments(
    unread: Int,
    online: Boolean,
    sync: SyncState,
    holiday: HolidayGreeting? = null,
): List<String> = buildList {
    if (holiday != null) add(holiday.text)
    if (!online) add("ОФЛАЙН")
    add(if (unread > 0) "$unread НОВЫХ" else "НЕТ НОВЫХ")
    add(
        when (sync) {
            SyncState.SYNCED -> "СИНХР OK"
            SyncState.WAITING_FOR_NETWORK -> "ЖДУ СЕТЬ"
            SyncState.CONNECTING -> "СВЯЗЬ…"
            SyncState.UPDATING -> "СИНХР…"
        }
    )
}

/**
 * Число на счётчике: больше трёх знаков табло не вмещает.
 */
fun chatBoardCount(unread: Int): String = if (unread > 999) "999+" else unread.toString()

private val GiftClosedRows = listOf(
    "....###....",
    "...#...#...",
    "..#.....#..",
    ".#########.",
    ".####.####.",
    ".####.####.",
    ".####.####.",
    ".####.####.",
    ".####.####.",
    ".####.####.",
    ".#########.",
)

private val GiftOpenRows = listOf(
    "#.##...##.#",
    ".#..#.#..#.",
    "..###.###..",
    "###########",
    "#####.#####",
    "...........",
    ".####.####.",
    ".####.####.",
    ".####.####.",
    ".####.####.",
    ".#########.",
)

/**
 * Пиксельный подарок на LED-матрице: кадры меняются раз в 650 мс.
 */
@Composable
fun IonLedGift(
    modifier: Modifier = Modifier,
    dot: Dp = 2.5.dp,
    gap: Dp = 1.dp,
) {
    val tokens = VlTheme.tokens
    var open by remember { mutableStateOf(false) }

    LaunchedEffect(tokens.reduceMotion) {
        if (!tokens.reduceMotion) {
            while (isActive) {
                delay(650)
                open = !open
            }
        }
    }

    VlLedMatrix(
        rows = if (open) GiftOpenRows else GiftClosedRows,
        dot = dot,
        gap = gap,
        modifier = modifier.semantics {
            contentDescription = "Подарок VL Ion"
        }
    )
}

/**
 * LED-табло в шапке списка чатов (только Forge): талисман, счётчик новых сообщений
 * и бегущая строка состояния.
 */
@Composable
fun ChatBoardView(
    unread: Int,
    online: Boolean,
    sync: SyncState,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    pill: Boolean = false,
    gift: Boolean = false,
    onGift: (() -> Unit)? = null,
    face: VlLedFaceController? = null,
    flagsRepository: FlagsRepository = koinInject(),
) {
    val flags by flagsRepository.flags.collectAsStateWithLifecycle()
    val winterTheme = org.visorlink.app.ui.theme.LocalWinterThemeActive.current || (flags.winterTheme && org.visorlink.app.ui.theme.LocalViewerTheme.current == null)
    val lang = LocalConfiguration.current.locales[0].language
    val holiday = remember(lang) {
        val cal = Calendar.getInstance()
        holidayGreeting(cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH), lang)
    }

    val expression = chatBoardExpression(online = online, sync = sync, holiday = holiday, winterTheme = winterTheme)
    val status = chatBoardSegments(unread = unread, online = online, sync = sync, holiday = holiday).joinToString(" · ")
    val giftStatus = listOf("VL ION", "НАЖМИ, ЧТОБЫ ОТКРЫТЬ").joinToString(" · ")

    val localFace = rememberLedFaceController()
    val effectiveFace = face ?: localFace

    val mascotClickModifier = Modifier
        .semantics {
            role = Role.Button
            contentDescription = "Талисман"
        }
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {
                val clickExpr = if (holiday != null || winterTheme) VlLedExpression.FROST else VlLedExpression.BOOP
                effectiveFace.flash(clickExpr, durationMs = 1200L)
                if (winterTheme) {
                    org.visorlink.app.ui.components.WinterSoundSynth.playBulbChime(2)
                    org.visorlink.app.ui.components.WinterFxBus.triggerFireworks(count = 16)
                }
            }
        )

    val boardModifier = if (gift && onGift != null) {
        modifier
            .semantics {
                role = Role.Button
                contentDescription = "Подарок VL Ion"
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onGift
            )
    } else {
        modifier
    }

    if (pill) {
        val cs = MaterialTheme.colorScheme
        val tokens = VlTheme.tokens
        val isDark = tokens.isDark
        val ledColor = tokens.led?.color ?: cs.primary
        val screenColor = tokens.led?.screen ?: cs.surfaceContainerHighest
        val outerShape = CircleShape
        val outerBg = if (isDark) cs.surfaceContainer else cs.surfaceContainerLowest
        val pillInteraction = remember { MutableInteractionSource() }
        val pillPressed by pillInteraction.collectIsPressedAsState()
        val pillScale by animateFloatAsState(
            targetValue = if (pillPressed) 0.97f else 1f,
            animationSpec = if (tokens.reduceMotion) snap() else spring(dampingRatio = 0.65f, stiffness = 460f),
            label = "led_pill_scale",
        )
        val innerBorderColor by animateColorAsState(
            targetValue = when {
                !online -> cs.error.copy(alpha = if (isDark) 0.45f else 0.35f)
                sync != SyncState.SYNCED -> cs.primary.copy(alpha = if (isDark) 0.40f else 0.30f)
                else -> ledColor.copy(alpha = if (isDark) 0.22f else 0.14f)
            },
            animationSpec = if (tokens.reduceMotion) snap() else tween(260),
            label = "led_pill_border",
        )
        val outerBorder = BorderStroke(
            0.75.dp,
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (isDark) 0.14f else 0.82f),
                    cs.outlineVariant.copy(alpha = if (isDark) 0.20f else 0.24f),
                )
            )
        )
        val clickablePillModifier = if (gift && onGift != null) {
            modifier
                .semantics {
                    role = Role.Button
                    contentDescription = "Подарок VL Ion"
                }
                .clickable(
                    interactionSource = pillInteraction,
                    indication = null,
                    onClick = onGift
                )
        } else {
            modifier.clickable(
                interactionSource = pillInteraction,
                indication = null,
                onClick = {
                    val clickExpr = if (holiday != null || winterTheme) VlLedExpression.FROST else VlLedExpression.BOOP
                    effectiveFace.flash(clickExpr, durationMs = 1200L)
                    if (winterTheme) {
                        org.visorlink.app.ui.components.WinterSoundSynth.playBulbChime(2)
                        org.visorlink.app.ui.components.WinterFxBus.triggerFireworks(count = 16)
                    }
                }
            )
        }
        Box(
            modifier = clickablePillModifier
                .graphicsLayer {
                    scaleX = pillScale
                    scaleY = pillScale
                }
                .shadow(
                    elevation = 2.dp,
                    shape = outerShape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.22f else 0.08f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.28f else 0.10f),
                )
                .clip(outerShape)
                .background(outerBg, outerShape)
                .border(outerBorder, outerShape)
                .padding(horizontal = 5.dp, vertical = 5.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(screenColor, CircleShape)
                    .border(0.75.dp, innerBorderColor, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VlLedFace(
                    expression = expression,
                    controller = effectiveFace,
                    dot = 1.5.dp,
                    gap = 0.5.dp,
                    interactive = false,
                    modifier = mascotClickModifier,
                )
                if (gift) {
                    IonLedGift(dot = 1.5.dp, gap = 0.5.dp)
                }
                Box(modifier = Modifier.weight(1f)) {
                    VlLedMarquee(
                        text = if (gift) "ПОДАРОК · $giftStatus" else status,
                        dot = 1.5.dp,
                        gap = 0.5.dp,
                    )
                }
            }
        }
        return
    }

    if (compact) {
        VlLedScreen(
            modifier = boardModifier,
            radius = 14.dp,
            padding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VlLedFace(
                    expression = expression,
                    controller = effectiveFace,
                    dot = 1.5.dp,
                    gap = 0.5.dp,
                    interactive = false,
                    modifier = mascotClickModifier,
                )
                if (gift) {
                    IonLedGift(dot = 1.5.dp, gap = 0.5.dp)
                }
                Box(modifier = Modifier.weight(1f)) {
                    VlLedMarquee(
                        text = if (gift) "ПОДАРОК · $giftStatus" else status,
                        dot = 1.5.dp,
                        gap = 0.5.dp,
                    )
                }
            }
        }
        return
    }

    VlLedScreen(
        modifier = boardModifier,
        radius = 18.dp,
        padding = PaddingValues(12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VlLedFace(
                expression = expression,
                controller = effectiveFace,
                dot = 3.dp,
                gap = 1.dp,
                interactive = false,
                modifier = mascotClickModifier,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (gift) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val narrow = maxWidth < 190.dp
                        val giftDot = if (narrow) 2.dp else 2.5.dp
                        val giftGap = if (narrow) 0.75.dp else 1.dp
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(if (narrow) 8.dp else 10.dp)
                        ) {
                            IonLedGift(dot = giftDot, gap = giftGap)
                            VlLedText("ПОДАРОК", dot = giftDot, gap = giftGap)
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VlLedText(chatBoardCount(unread), dot = 3.dp, gap = 1.dp)
                        VlLedText("НОВЫХ", dot = 1.5.dp, gap = 0.75.dp)
                    }
                }
                VlLedMarquee(
                    text = if (gift) giftStatus else status,
                    dot = 2.dp,
                    gap = 1.dp,
                )
            }
        }
    }
}

/**
 * Табло с подключением контроллера и реакцией на непрочитанные / подарки.
 */
@Composable
fun ChatBoard(
    unread: Int,
    online: Boolean,
    sync: SyncState,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    pill: Boolean = false,
    gift: Boolean = false,
    onGift: (() -> Unit)? = null,
) {
    val face = rememberLedFaceController()

    // При увеличении числа непрочитанных мигаем сердечком
    var prevUnread by remember { mutableIntStateOf(unread) }
    LaunchedEffect(unread) {
        if (unread > prevUnread) {
            face.flash(VlLedExpression.HEART, 1200L)
        }
        prevUnread = unread
    }

    // Пока доступен подарок — периодически подмигиваем сердечком
    LaunchedEffect(gift) {
        if (gift) {
            while (isActive) {
                delay(6000)
                face.flash(VlLedExpression.HEART, 1400L)
            }
        }
    }

    ChatBoardView(
        unread = unread,
        online = online,
        sync = sync,
        modifier = modifier,
        compact = compact,
        pill = pill,
        gift = gift,
        onGift = onGift,
        face = face,
    )
}
