package org.visorlink.app.ui.components.chat

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionState
import com.google.accompanist.permissions.isGranted
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel
import org.visorlink.app.R
import org.visorlink.app.data.model.ChatType
import org.visorlink.app.data.model.StickerItem
import org.visorlink.app.ui.components.WinterFxBus
import org.visorlink.app.ui.components.isVlMatte
import org.visorlink.app.ui.components.stickers.StickerPickerContent
import org.visorlink.app.ui.components.vlBackdropBlur
import org.visorlink.app.ui.screens.chat.ChatUiState
import org.visorlink.app.ui.screens.stickers.StickerPackViewModel
import org.visorlink.app.ui.theme.LocalUiExperiment2613
import org.visorlink.app.ui.theme.LocalWinterThemeActive
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic

/**
 * Парящая цельная капсула ввода под флагом `vl_ui_expirement_2612` (V2):
 * - матовая капсула 48dp с тонким световым бликом поверх мягкого нижнего градиента;
 * - внутри слева — стикеры/клавиатура, по центру — текст, справа — скрепка вложений;
 * - ответ/редактирование органично прирастает сверху внутри той же капсулы;
 * - справа снаружи — уравновешенная круглая кнопка 48dp (Отправить или Микрофон с удержанием и замком);
 * - панель стикеров открывается под строкой ввода, не скрывая набранный текст.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalPermissionsApi::class)
@Composable
fun CleanChatBottomBar(
    uiState: ChatUiState,
    inputText: String,
    canSendMessage: Boolean,
    canSendMedia: Boolean,
    canSendStickers: Boolean = true,
    hapticEnabled: Boolean,
    showStickerSheet: Boolean,
    audioPermission: PermissionState,
    focusRequester: FocusRequester,
    onInputChange: (String) -> Unit,
    onAttach: () -> Unit,
    onStickerClick: () -> Unit,
    onCloseStickers: () -> Unit,
    onSend: () -> Unit,
    onStartRecord: () -> Unit,
    onRequestAudioPerm: () -> Unit,
    onCancelRecord: () -> Unit,
    onSendRecord: () -> Unit,
    onClearReply: () -> Unit,
    onCancelEdit: () -> Unit,
    onJoinChannel: () -> Unit,
    onStickerSelected: (packId: String, sticker: StickerItem) -> Unit,
    onOpenScheduled: () -> Unit,
    onSchedule: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val tokens = VlTheme.tokens
    val haptic = rememberHaptic()
    val keyboardController = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val matte = isVlMatte()
    val isDark = cs.surface.luminance() < 0.5f
    val isM3E = LocalUiExperiment2613.current
    val winterActive = LocalWinterThemeActive.current
    val sendBtnPos = remember { floatArrayOf(0f, 0f) }

    // ── 1. Канал: неподписанный гость ─────────────────────────────────────────
    if (uiState.chatType == ChatType.CHANNEL && !uiState.isChannelMember) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            shape = RoundedCornerShape(22.dp),
            color = cs.surfaceContainerHigh.copy(alpha = if (matte) 0.90f else 1f),
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.20f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.chat?.name ?: "",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.channel_subscribers_count, uiState.chat?.memberCount ?: 0),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onJoinChannel,
                    enabled = !uiState.isJoiningChannel,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary)
                ) {
                    if (uiState.isJoiningChannel) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = cs.onPrimary
                        )
                    } else {
                        Text(stringResource(R.string.channel_subscribe))
                    }
                }
            }
        }
        return
    }

    // ── 2. Канал: подписчик без прав публикации ───────────────────────────────
    if (uiState.chatType == ChatType.CHANNEL && !canSendMessage) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = CircleShape,
                color = cs.surfaceContainerHigh.copy(alpha = 0.86f),
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.18f))
            ) {
                Text(
                    text = stringResource(R.string.channel_only_admins_post),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
        return
    }

    // ── 3. Личный чат с блокировкой ───────────────────────────────────────────
    if (uiState.isBlockedDirect) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = CircleShape,
                color = cs.surfaceContainerHigh.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.18f))
            ) {
                Text(
                    text = stringResource(
                        if (uiState.blockedByPeer) R.string.chat_blocked_by_peer else R.string.chat_blocked_by_me
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
        return
    }

    // Состояние удержания / замка записи ГС и подсказки при быстром тапе
    var isRecordLocked by remember { mutableStateOf(false) }
    var isHoldingMic by remember { mutableStateOf(false) }
    var showHoldHint by remember { mutableStateOf(false) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var recordingSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(uiState.isRecording) {
        if (!uiState.isRecording) {
            isRecordLocked = false
            isHoldingMic = false
            dragOffsetX = 0f
            dragOffsetY = 0f
            recordingSeconds = 0
        } else {
            recordingSeconds = 0
            while (true) {
                delay(1000)
                recordingSeconds++
            }
        }
    }

    LaunchedEffect(showHoldHint) {
        if (showHoldHint) {
            delay(1800)
            showHoldHint = false
        }
    }

    BackHandler(enabled = showStickerSheet) {
        onCloseStickers()
    }

    val currentOnStartRecord by rememberUpdatedState(onStartRecord)
    val currentOnCancelRecord by rememberUpdatedState(onCancelRecord)
    val currentOnSendRecord by rememberUpdatedState(onSendRecord)
    val currentOnRequestAudioPerm by rememberUpdatedState(onRequestAudioPerm)
    val currentHapticEnabled by rememberUpdatedState(hapticEnabled)
    val hasAudioPermission by rememberUpdatedState(audioPermission.status.isGranted)
    val canStartVoice by rememberUpdatedState(!uiState.isCooldown && !uiState.isBotGenerating && canSendMedia)

    val cancelThresholdPx = with(density) { 100.dp.toPx() }
    val lockThresholdPx = with(density) { 60.dp.toPx() }

    val isBot = uiState.otherUser?.isBot == true
    val maxChars = if (isBot) 600 else 2000
    val showCharCounter = (maxChars - inputText.length) <= 150
    val hasTextOrEdit = inputText.isNotBlank() || uiState.editingMessage != null
    val showPrimaryAction = hasTextOrEdit || (uiState.isRecording && isRecordLocked)
    val sendEnabled = !uiState.isCooldown && !uiState.isBotGenerating && (!isBot || inputText.length <= 600)

    // Editorial Glass + лёгкая глубина (2612) vs Material 3 Expressive (2613)
    val accentColor = tokens.led?.color ?: cs.primary
    val capsuleShape = RoundedCornerShape(if (isM3E) 28.dp else 22.dp)
    val actionBtnSize = if (isM3E) 50.dp else 48.dp
    // В M3E кнопка действия меняет форму: сквиркл 18dp в покое микрофона -> круг 25dp при удержании/отправке
    val m3eActionCorner by animateDpAsState(
        targetValue = if (showPrimaryAction || isHoldingMic) 25.dp else 18.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "m3e_chat_action_corner"
    )
    val actionBtnShape = RoundedCornerShape(if (isM3E) m3eActionCorner else 16.dp)
    val capsuleBg = if (isM3E) {
        cs.surfaceContainerHighest.copy(
            alpha = if (matte) (if (isDark) 0.80f else 0.88f) else 0.96f
        )
    } else {
        (if (isDark) cs.surfaceContainerHigh else cs.surfaceContainerLowest).copy(
            alpha = if (matte) (if (isDark) 0.78f else 0.88f) else 0.96f
        )
    }
    val capsuleShadowMod = if (isM3E) {
        Modifier.shadow(
            elevation = 8.dp,
            shape = capsuleShape,
            ambientColor = accentColor.copy(alpha = 0.16f),
            spotColor = Color.Black.copy(alpha = if (isDark) 0.34f else 0.16f)
        )
    } else {
        Modifier.shadow(
            elevation = 14.dp,
            shape = capsuleShape,
            ambientColor = accentColor.copy(alpha = 0.22f),
            spotColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.22f)
        )
    }
    val actionShadowMod = if (isM3E) {
        Modifier.shadow(
            elevation = 7.dp,
            shape = actionBtnShape,
            ambientColor = (if (isHoldingMic) cs.tertiary else accentColor).copy(alpha = 0.30f),
            spotColor = Color.Black.copy(alpha = if (isDark) 0.32f else 0.16f)
        )
    } else {
        Modifier.shadow(
            elevation = 10.dp,
            shape = actionBtnShape,
            ambientColor = accentColor.copy(alpha = 0.40f),
            spotColor = accentColor.copy(alpha = 0.30f)
        )
    }
    val capsuleBorder = remember(isDark, cs, tokens.isForge, accentColor, winterActive) {
        BorderStroke(
            if (winterActive) 0.9.dp else 1.dp,
            Brush.verticalGradient(
                when {
                    winterActive -> listOf(
                        Color(0xFFEAF6FF).copy(alpha = if (isDark) 0.34f else 0.95f),
                        Color(0xFFF6E2B3).copy(alpha = if (isDark) 0.16f else 0.34f),
                        Color(0xFF9ED8FF).copy(alpha = if (isDark) 0.18f else 0.28f),
                    )
                    tokens.isForge -> listOf(
                        accentColor.copy(alpha = 0.30f),
                        cs.outlineVariant.copy(alpha = if (isDark) 0.16f else 0.24f),
                        accentColor.copy(alpha = 0.16f),
                    )
                    else -> listOf(
                        Color.White.copy(alpha = if (isDark) 0.22f else 0.90f),
                        cs.outlineVariant.copy(alpha = if (isDark) 0.16f else 0.24f),
                        accentColor.copy(alpha = 0.16f),
                    )
                }
            )
        )
    }

    // Мягкий нижний градиент, чтобы обои и сообщения красиво уходили под парящую капсулу
    val bottomFadeBrush = remember(cs, showStickerSheet) {
        if (showStickerSheet) {
            Brush.verticalGradient(listOf(Color.Transparent, cs.surface.copy(alpha = 0.85f)))
        } else {
            Brush.verticalGradient(listOf(Color.Transparent, cs.background.copy(alpha = 0.55f)))
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(bottomFadeBrush)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Плавающая подсказка «Удерживайте для записи» или индикатор свайпа вверх для замка
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 12.dp, bottom = 6.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = showHoldHint && !uiState.isRecording,
                enter = fadeIn(tween(140)),
                exit = fadeOut(tween(140))
            ) {
                Surface(
                    shape = CircleShape,
                    color = cs.inverseSurface,
                    contentColor = cs.inverseOnSurface,
                    tonalElevation = 3.dp
                ) {
                    Text(
                        text = stringResource(R.string.chat_hold_to_record_hint),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = isHoldingMic && uiState.isRecording && !isRecordLocked,
                enter = fadeIn(tween(120)),
                exit = fadeOut(tween(100))
            ) {
                val lockProgress = (-dragOffsetY / lockThresholdPx).coerceIn(0f, 1f)
                Surface(
                    modifier = Modifier.graphicsLayer {
                        translationY = (dragOffsetY * 0.45f).coerceAtLeast(-46f)
                    },
                    shape = CircleShape,
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.25f)),
                    tonalElevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = if (lockProgress > 0.7f) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = null,
                            tint = if (lockProgress > 0.7f) accentColor else cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        val restriction = when {
            uiState.myMember?.banned == true -> stringResource(R.string.you_are_banned_from_this_chat)
            uiState.myMember?.muted == true -> stringResource(R.string.you_are_muted)
            else -> null
        }
        AnimatedVisibility(
            visible = restriction != null,
            enter = expandVertically(tween(160)) + fadeIn(tween(120)),
            exit = shrinkVertically(tween(120)) + fadeOut(tween(100))
        ) {
            Surface(
                color = cs.errorContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = restriction ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        // ── Парящий ряд: Цельная капсула ввода + Уравновешенный круг действия 48dp ──
        if (canSendMessage) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                // Цельная капсула ввода: матовый блюр + деликатный верхний блик и световой контур
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .then(capsuleShadowMod)
                        .clip(capsuleShape)
                        .vlBackdropBlur()
                        .background(capsuleBg, capsuleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isM3E) (if (isDark) 0.06f else 0.34f) else (if (isDark) 0.08f else 0.42f)),
                                    Color.Transparent
                                )
                            ),
                            capsuleShape
                        )
                        .border(capsuleBorder, capsuleShape)
                ) {
                    // Полоса ответа на сообщение внутри капсулы
                    AnimatedVisibility(
                        visible = uiState.replyingTo != null,
                        enter = expandVertically(tween(160)) + fadeIn(tween(120)),
                        exit = shrinkVertically(tween(130)) + fadeOut(tween(100))
                    ) {
                        uiState.replyingTo?.let { msg ->
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        Modifier
                                            .width(3.dp)
                                            .height(28.dp)
                                            .background(accentColor, CircleShape)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = "@${msg.senderUsername}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accentColor,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = msg.text ?: stringResource(R.string.image),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = onClearReply, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Default.Close, stringResource(R.string.action_cancel), tint = cs.onSurfaceVariant, modifier = Modifier.size(17.dp))
                                    }
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    thickness = 0.5.dp,
                                    color = cs.outlineVariant.copy(alpha = 0.16f)
                                )
                            }
                        }
                    }

                    // Полоса редактирования внутри капсулы
                    AnimatedVisibility(
                        visible = uiState.editingMessage != null,
                        enter = expandVertically(tween(160)) + fadeIn(tween(120)),
                        exit = shrinkVertically(tween(130)) + fadeOut(tween(100))
                    ) {
                        uiState.editingMessage?.let { msg ->
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        Modifier
                                            .width(3.dp)
                                            .height(28.dp)
                                            .background(accentColor, CircleShape)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Icon(Icons.Default.Edit, null, tint = accentColor, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.action_edit),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accentColor,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = msg.text ?: msg.caption ?: "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = onCancelEdit, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Default.Close, stringResource(R.string.action_cancel), tint = cs.onSurfaceVariant, modifier = Modifier.size(17.dp))
                                    }
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    thickness = 0.5.dp,
                                    color = cs.outlineVariant.copy(alpha = 0.16f)
                                )
                            }
                        }
                    }

                    // Индикатор загрузки вложения
                    AnimatedVisibility(visible = uiState.isUploading) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                            color = accentColor,
                            trackColor = Color.Transparent
                        )
                    }

                    // Полоса генерации ответа AI-бота
                    AnimatedVisibility(visible = uiState.isBotGenerating) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 2.dp,
                                color = accentColor
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.bot_generating_banner),
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor
                            )
                        }
                    }

                    // Основная строка внутри капсулы (48dp)
                    if (uiState.isRecording) {
                        val dotAlpha by rememberInfiniteTransition(label = "clean_rec_dot").animateFloat(
                            initialValue = 1f,
                            targetValue = 0.25f,
                            animationSpec = infiniteRepeatable(tween(550, easing = LinearEasing), RepeatMode.Reverse),
                            label = "clean_rec_dot_alpha"
                        )
                        val timeStr = "${recordingSeconds / 60}:${(recordingSeconds % 60).toString().padStart(2, '0')}"

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isRecordLocked) {
                                IconButton(
                                    onClick = {
                                        haptic.perform(HapticType.ERROR, hapticEnabled)
                                        onCancelRecord()
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.action_cancel),
                                        tint = cs.error,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                            }

                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(cs.error.copy(alpha = dotAlpha))
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = timeStr,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface
                            )
                            Spacer(Modifier.width(12.dp))
                            if (!isRecordLocked) {
                                val slideAlpha = (1f + dragOffsetX / cancelThresholdPx).coerceIn(0.2f, 1f)
                                Row(
                                    modifier = Modifier.graphicsLayer {
                                        translationX = (dragOffsetX * 0.35f).coerceAtLeast(-46f)
                                        alpha = slideAlpha
                                    },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronLeft,
                                        contentDescription = null,
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.chat_slide_to_cancel),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.chat_recording_label),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            // Слева внутри капсулы — Стикеры / Клавиатура
                            if (canSendStickers) {
                                IconButton(
                                    onClick = {
                                        haptic.perform(HapticType.CLICK, hapticEnabled)
                                        if (showStickerSheet) {
                                            onCloseStickers()
                                            focusRequester.requestFocus()
                                            keyboardController?.show()
                                        } else {
                                            onStickerClick()
                                        }
                                    },
                                    enabled = !uiState.isBotGenerating,
                                    modifier = Modifier
                                        .padding(bottom = 3.dp)
                                        .size(42.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showStickerSheet) Icons.Default.Keyboard else Icons.Outlined.EmojiEmotions,
                                        contentDescription = stringResource(R.string.sticker),
                                        tint = when {
                                            uiState.isBotGenerating -> cs.onSurfaceVariant.copy(alpha = 0.38f)
                                            showStickerSheet -> accentColor
                                            else -> cs.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                            } else {
                                Spacer(Modifier.width(12.dp))
                            }

                            // Текстовое поле
                            BasicTextField(
                                value = inputText,
                                onValueChange = {
                                    if (!isBot || it.length <= 600) onInputChange(it)
                                    else onInputChange(it.take(600))
                                },
                                enabled = !uiState.isBotGenerating,
                                cursorBrush = SolidColor(accentColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(focusRequester)
                                    .onFocusChanged { focusState ->
                                        if (focusState.isFocused && showStickerSheet) {
                                            onCloseStickers()
                                        }
                                    }
                                    .padding(vertical = 13.dp, horizontal = 2.dp),
                                maxLines = 6,
                                textStyle = TextStyle(
                                    color = if (uiState.isBotGenerating) cs.onSurface.copy(alpha = 0.5f) else cs.onSurface,
                                    fontSize = 15.5.sp,
                                    lineHeight = 20.sp
                                ),
                                decorationBox = { inner ->
                                    if (inputText.isEmpty()) {
                                        Text(
                                            text = if (uiState.isBotGenerating) stringResource(R.string.bot_generating_placeholder)
                                            else stringResource(R.string.chat_input_placeholder),
                                            fontSize = 15.5.sp,
                                            color = cs.onSurfaceVariant.copy(alpha = 0.62f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    inner()
                                }
                            )

                            // Счётчик символов появляется только за < 150 символов до лимита
                            if (showCharCounter) {
                                Text(
                                    text = "${inputText.length}/$maxChars",
                                    style = tokens.data.dataSmall,
                                    fontSize = 11.sp,
                                    color = if (inputText.length >= maxChars) cs.error else cs.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 14.dp, end = 4.dp)
                                )
                            }

                            // Отложенные сообщения (если есть)
                            if (uiState.scheduledMessages.isNotEmpty() && inputText.isEmpty()) {
                                val hasFailed = uiState.scheduledMessages.any { it.failed }
                                IconButton(
                                    onClick = {
                                        haptic.perform(HapticType.CLICK, hapticEnabled)
                                        onOpenScheduled()
                                    },
                                    modifier = Modifier
                                        .padding(bottom = 3.dp)
                                        .size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = if (hasFailed) Icons.Default.Warning else Icons.Default.AccessTime,
                                        contentDescription = stringResource(R.string.chat_scheduled_title),
                                        tint = if (hasFailed) cs.error else accentColor,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }

                            // Справа внутри капсулы — Скрепка вложений
                            if (canSendMedia) {
                                IconButton(
                                    onClick = {
                                        haptic.perform(HapticType.CLICK, hapticEnabled)
                                        onAttach()
                                    },
                                    enabled = !uiState.isCooldown && !uiState.isBotGenerating,
                                    modifier = Modifier
                                        .padding(bottom = 3.dp)
                                        .size(42.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AttachFile,
                                        contentDescription = stringResource(R.string.action_upload),
                                        tint = if (uiState.isBotGenerating) cs.onSurfaceVariant.copy(alpha = 0.38f) else cs.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .rotate(45f)
                                    )
                                }
                            } else {
                                Spacer(Modifier.width(8.dp))
                            }
                        }
                    }
                }

                Spacer(Modifier.width(8.dp))

                // ── Уравновешенная кнопка действия (в 2613 — M3E shape-morph 18dp <-> 25dp) ──
                if (showPrimaryAction) {
                    val isSendingLockedVoice = uiState.isRecording && isRecordLocked
                    val activeEnabled = if (isSendingLockedVoice) true else sendEnabled
                    val btnBg = if (activeEnabled) {
                        if (isM3E) cs.primary else accentColor
                    } else cs.surfaceVariant
                    val btnFg = if (activeEnabled) cs.onPrimary else cs.onSurfaceVariant
                    Box(
                        modifier = Modifier
                            .size(actionBtnSize)
                            .onGloballyPositioned { coords ->
                                val pos = coords.positionInRoot()
                                sendBtnPos[0] = pos.x + coords.size.width * 0.5f
                                sendBtnPos[1] = pos.y + coords.size.height * 0.5f
                            }
                            .then(actionShadowMod)
                            .clip(actionBtnShape)
                            .background(btnBg, actionBtnShape)
                            .combinedClickable(
                                enabled = activeEnabled,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    haptic.perform(HapticType.CLICK, hapticEnabled)
                                    if (winterActive && !isSendingLockedVoice && uiState.editingMessage == null) {
                                        // Нежный хрустальный залп искр при отправке сообщения в новогодней теме
                                        WinterFxBus.triggerFireworks(
                                            x = sendBtnPos[0],
                                            y = sendBtnPos[1],
                                            count = 8,
                                        )
                                    }
                                    if (isSendingLockedVoice) onSendRecord() else onSend()
                                },
                                onLongClick = if (!isSendingLockedVoice && onSchedule != null && uiState.editingMessage == null) {
                                    {
                                        haptic.perform(HapticType.LONG_PRESS, hapticEnabled)
                                        onSchedule()
                                    }
                                } else null
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (!isSendingLockedVoice && uiState.editingMessage != null) Icons.Default.Check else Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.action_send),
                            tint = btnFg,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                } else {
                    // Контейнер микрофона остаётся смонтированным на всё время удержания (!isRecordLocked)
                    val micScale by animateFloatAsState(
                        targetValue = if (isHoldingMic) 1.16f else 1f,
                        animationSpec = spring(dampingRatio = 0.80f, stiffness = 500f),
                        label = "clean_mic_scale"
                    )
                    val pulseRing by rememberInfiniteTransition(label = "mic_pulse_ring").animateFloat(
                        initialValue = 1.0f,
                        targetValue = 1.38f,
                        animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse),
                        label = "mic_pulse_scale"
                    )
                    val micBg = when {
                        isHoldingMic -> if (isM3E) cs.tertiary else accentColor
                        uiState.isBotGenerating -> cs.surfaceVariant
                        isM3E -> cs.secondaryContainer
                        else -> if (isDark) cs.surfaceContainerHigh else cs.primaryContainer
                    }
                    val micTint = when {
                        isHoldingMic -> if (isM3E) cs.onTertiary else cs.onPrimary
                        uiState.isBotGenerating -> cs.onSurfaceVariant.copy(alpha = 0.4f)
                        isM3E -> cs.onSecondaryContainer
                        else -> if (isDark) accentColor else cs.onPrimaryContainer
                    }
                    Box(
                        modifier = Modifier.size(actionBtnSize),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isHoldingMic) {
                            Box(
                                modifier = Modifier
                                    .size(actionBtnSize)
                                    .graphicsLayer {
                                        scaleX = pulseRing
                                        scaleY = pulseRing
                                        alpha = 0.25f
                                    }
                                    .clip(actionBtnShape)
                                    .background(if (isM3E) cs.tertiary else accentColor, actionBtnShape)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(actionBtnSize)
                                .graphicsLayer {
                                    scaleX = micScale
                                    scaleY = micScale
                                }
                                .then(actionShadowMod)
                                .clip(actionBtnShape)
                                .background(micBg, actionBtnShape)
                                .then(
                                    if (!isHoldingMic && !uiState.isBotGenerating) {
                                        Modifier.border(
                                            1.dp,
                                            if (isM3E) cs.onSecondaryContainer.copy(alpha = 0.14f) else accentColor.copy(alpha = 0.24f),
                                            actionBtnShape
                                        )
                                    } else Modifier
                                )
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        if (!canStartVoice) return@awaitEachGesture

                                        if (!hasAudioPermission) {
                                            while (true) {
                                                val ev = awaitPointerEvent()
                                                if (ev.changes.none { it.pressed }) break
                                            }
                                            currentOnRequestAudioPerm()
                                            return@awaitEachGesture
                                        }

                                        var releasedEarly = false
                                        val earlyUp = withTimeoutOrNull(160L) {
                                            while (true) {
                                                val ev = awaitPointerEvent()
                                                if (ev.changes.none { it.pressed }) {
                                                    releasedEarly = true
                                                    break
                                                }
                                            }
                                        }
                                        if (releasedEarly || earlyUp != null) {
                                            haptic.perform(HapticType.CLICK, currentHapticEnabled)
                                            showHoldHint = true
                                            return@awaitEachGesture
                                        }

                                        val startedAt = SystemClock.uptimeMillis()
                                        isHoldingMic = true
                                        dragOffsetX = 0f
                                        dragOffsetY = 0f
                                        haptic.perform(HapticType.LONG_PRESS, currentHapticEnabled)
                                        currentOnStartRecord()

                                        var cancelled = false
                                        var locked = false
                                        var totalDx = 0f
                                        var totalDy = 0f
                                        try {
                                            while (true) {
                                                val ev = awaitPointerEvent()
                                                val change = ev.changes.firstOrNull() ?: break
                                                if (!change.pressed) break
                                                val dx = change.position.x - change.previousPosition.x
                                                val dy = change.position.y - change.previousPosition.y
                                                change.consume()
                                                totalDx += dx
                                                totalDy += dy
                                                dragOffsetX = totalDx.coerceAtMost(0f)
                                                dragOffsetY = totalDy.coerceAtMost(0f)

                                                if (totalDx < -cancelThresholdPx) {
                                                    cancelled = true
                                                    haptic.perform(HapticType.ERROR, currentHapticEnabled)
                                                    currentOnCancelRecord()
                                                    break
                                                }
                                                if (totalDy < -lockThresholdPx) {
                                                    locked = true
                                                    haptic.perform(HapticType.THRESHOLD, currentHapticEnabled)
                                                    isRecordLocked = true
                                                    break
                                                }
                                            }
                                        } finally {
                                            isHoldingMic = false
                                            dragOffsetX = 0f
                                            dragOffsetY = 0f
                                        }

                                        if (!cancelled && !locked) {
                                            if (SystemClock.uptimeMillis() - startedAt < 400L) {
                                                currentOnCancelRecord()
                                                showHoldHint = true
                                            } else {
                                                haptic.perform(HapticType.SUCCESS, currentHapticEnabled)
                                                currentOnSendRecord()
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = stringResource(R.string.chat_input_record),
                                tint = micTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        // ── Встроенная скруглённая панель стикеров ПОД парящей капсулой ──
        AnimatedVisibility(
            visible = showStickerSheet,
            enter = expandVertically(tween(190)) + fadeIn(tween(150)),
            exit = shrinkVertically(tween(150)) + fadeOut(tween(100))
        ) {
            val stickerVm: StickerPackViewModel = koinViewModel()
            val stickerUiState by stickerVm.uiState.collectAsStateWithLifecycle()
            val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp),
                shape = sheetShape,
                color = cs.surface,
                border = BorderStroke(0.75.dp, cs.outlineVariant.copy(alpha = 0.16f))
            ) {
                StickerPickerContent(
                    userPacks = stickerUiState.userPacks,
                    storePacks = stickerUiState.storePacks,
                    isLoading = stickerUiState.isLoading,
                    currentUid = stickerVm.currentUid,
                    onStickerSelected = { packId, sticker ->
                        stickerVm.recordPackUsage(packId)
                        onStickerSelected(packId, sticker)
                    },
                    onDeletePack = { packId, isOwner ->
                        stickerVm.deletePack(packId, isOwner)
                    },
                    onInstallPack = { packId ->
                        stickerVm.addForeignPack(packId) {}
                    },
                    onClose = {
                        haptic.perform(HapticType.CLICK, hapticEnabled)
                        onCloseStickers()
                    }
                )
            }
        }
    }
}
