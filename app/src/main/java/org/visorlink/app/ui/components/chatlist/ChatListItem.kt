package org.visorlink.app.ui.components.chatlist

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.visorlink.app.R
import org.visorlink.app.ui.components.VlMorphShape
import org.visorlink.app.ui.components.led.VlLedDigits
import org.visorlink.app.ui.components.led.VlLedScreen
import org.visorlink.app.ui.components.led.VlLedTyping
import org.visorlink.app.ui.theme.VlDepth
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.ui.theme.vlHairline
import org.visorlink.app.ui.theme.vlKeycapBackground
import org.visorlink.app.ui.theme.vlRaised
import org.visorlink.app.ui.theme.vlStructure
import org.visorlink.app.ui.theme.vlTableRow
import org.visorlink.app.data.model.Chat
import org.visorlink.app.data.model.ChatType
import org.visorlink.app.data.model.UserProfile
import org.visorlink.app.data.model.isLastMessageRead
import org.visorlink.app.ui.components.AvatarWithPresence
import org.visorlink.app.ui.components.CachedImage
import org.visorlink.app.ui.components.terminalData
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun MessageStatusIcon(
    isRead: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = VlTheme.tokens
    if (isRead) {
        // Двойная галочка (✓✓)
        Icon(
            painter = painterResource(id = R.drawable.ic_check_double),
            contentDescription = "Прочитано",
            tint = tokens.led?.color ?: MaterialTheme.colorScheme.primary,
            modifier = modifier.size(16.dp, 11.dp)
        )
    } else {
        // Одинарная галочка (✓)
        Icon(
            painter = painterResource(id = R.drawable.ic_check_single),
            contentDescription = "Отправлено",
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = modifier.size(13.dp, 11.dp)
        )
    }
}

@Composable
fun ChatListItem(
    chat: Chat,
    chatType: ChatType,
    currentUid: String,
    otherProfile: UserProfile?,
    draftText: String?,
    unreadCount: Int = 0,
    isSavedMessages: Boolean = false,
    isTyping: Boolean = false,
    /** Строка «Приглашения»: своя иконка и заголовок, вместо последнего сообщения — [previewOverride]. */
    isInvites: Boolean = false,
    previewOverride: String? = null,
    onClick: () -> Unit
) {
    if (org.visorlink.app.ui.theme.LocalUiExperiment2612.current) {
        CleanChatListItem(
            chat = chat,
            chatType = chatType,
            currentUid = currentUid,
            otherProfile = otherProfile,
            draftText = draftText,
            unreadCount = unreadCount,
            isSavedMessages = isSavedMessages,
            isTyping = isTyping,
            isInvites = isInvites,
            previewOverride = previewOverride,
            onClick = onClick
        )
        return
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val cs = MaterialTheme.colorScheme
    val tokens = VlTheme.tokens
    val isDark = cs.surface.luminance() < 0.5f

    // Плавный прогресс нажатия: читаемое вжатие (100 мс) + мягкий упругий возврат вместо 2-кадрового рывка
    val press by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = when {
            tokens.reduceMotion -> snap()
            isPressed -> tween(durationMillis = 100, easing = FastOutSlowInEasing)
            else -> spring(dampingRatio = 0.65f, stiffness = 320f)
        },
        label = "item_press"
    )
    val pressClamped = press.coerceIn(0f, 1f)
    val pressTarget = if (tokens.structure.keycap) tokens.motion.pressScale else 0.968f
    val itemScale = if (tokens.reduceMotion) 1f else 1f - (1f - pressTarget) * press

    val pressedCardShape = remember(tokens.isForge) {
        RoundedCornerShape(if (tokens.isForge) 18.dp else 12.dp)
    }
    val shape = VlMorphShape(tokens.shapes.card, pressedCardShape, pressClamped)

    val titleColor = cs.onSurface
    val subColor = cs.onSurfaceVariant

    val isOwnLast = !isSavedMessages && !isInvites && (chat.lastMessageSenderId == currentUid ||
            chat.lastMessageInfo()?.senderId == currentUid)
    val isRead = remember(chat, currentUid) {
        isLastMessageRead(chat, currentUid)
    }

    val depth = when {
        !tokens.structure.enabled -> VlDepth.Flat
        tokens.structure.keycap && press > 0.4f -> VlDepth.Inset
        else -> VlDepth.Raised
    }

    val baseCardColor = remember(tokens.structure.enabled, isDark, cs) {
        if (tokens.structure.enabled) {
            if (isDark) cs.surfaceContainer else cs.surfaceContainerLow
        } else {
            if (isDark) cs.surfaceVariant.copy(alpha = 0.45f) else cs.surface
        }
    }
    val pressedCardColor = remember(baseCardColor, cs, isDark) {
        val highlight = if (isDark) cs.surfaceContainerHigh else cs.surfaceContainerHighest
        lerp(baseCardColor, lerp(highlight, cs.primary, 0.08f), 0.78f)
    }
    val cardColor = lerp(baseCardColor, pressedCardColor, pressClamped)

    val cardBorder = remember(tokens.structure.enabled, isDark, cs) {
        if (tokens.structure.enabled) {
            val topColor = if (isDark) cs.outlineVariant.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.45f)
            val bottomColor = if (isDark) cs.outlineVariant.copy(alpha = 0.04f) else cs.outlineVariant.copy(alpha = 0.10f)
            BorderStroke(1.dp, Brush.verticalGradient(listOf(topColor, bottomColor)))
        } else {
            BorderStroke(
                1.dp,
                if (isDark) cs.outlineVariant.copy(alpha = 0.15f) else cs.outlineVariant.copy(alpha = 0.35f)
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(vertical = 3.dp)
            .graphicsLayer {
                scaleX = itemScale
                scaleY = itemScale
            }
            .then(
                if (tokens.structure.enabled) {
                    Modifier.vlStructure(tokens.structure, depth, shape)
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .vlKeycapBackground(tokens.structure, cardColor, shape, depth)
            .border(cardBorder, shape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (tokens.structure.enabled && !tokens.structure.keycap) {
                        val gTop = if (isDark) cs.surfaceContainerHigh.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.18f)
                        val gBottom = Color.Transparent
                        Modifier.background(Brush.verticalGradient(listOf(gTop, gBottom)))
                    } else Modifier
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(42.dp)) {
                if (isInvites) {
                    InvitesIcon(size = 42.dp)
                } else if (isSavedMessages) {
                    SavedMessagesIcon(size = 42.dp)
                } else {
                    when (chatType) {
                        ChatType.DIRECT, ChatType.EMERGENCY -> {
                            val otherUsername = chat.otherUsername(currentUid)
                            val isFaulty = otherProfile?.uid == "bot_faultywire" || otherUsername == "faultywire"
                            val resolvedAvatarUrl = otherProfile?.avatarUrl?.takeIf { it.isNotBlank() }
                                ?: chat.otherAvatarUrl(currentUid)?.takeIf { it.isNotBlank() }
                                ?: chat.avatarUrl?.takeIf { it.isNotBlank() }
                            AvatarWithPresence(
                                avatarUrl = resolvedAvatarUrl,
                                displayName = chat.otherDisplayName(currentUid),
                                isOnline = otherProfile?.online ?: false,
                                size = 42.dp,
                                isFaultyWireBot = isFaulty
                            )
                        }
                        ChatType.GROUP, ChatType.CHANNEL -> GroupChannelAvatar(
                            avatarUrl = chat.avatarUrl?.takeIf { it.isNotBlank() },
                            name = chat.name,
                            isChannel = chatType == ChatType.CHANNEL,
                            size = 42.dp
                        )
                    }
                }
            }

            Spacer(Modifier.width(11.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (chatType == ChatType.EMERGENCY) {
                            Text("🛡️", fontSize = 12.sp)
                        } else if (chatType != ChatType.DIRECT && !isSavedMessages) {
                            Text(if (chatType == ChatType.CHANNEL) "📢" else if (chat.isForumActive) "💬" else "👥", fontSize = 11.sp)
                        }
                        val otherUsername = if (chatType == ChatType.DIRECT || chatType == ChatType.EMERGENCY) chat.otherUsername(currentUid) else ""
                        val isOfficial = chatType == ChatType.DIRECT && (
                            otherProfile?.botBadge == "official" ||
                            otherProfile?.uid == "bot_faultywire" ||
                            otherUsername == "faultywire"
                        )
                        Text(
                            text = when {
                                isInvites -> stringResource(R.string.notifications_title)
                                isSavedMessages -> stringResource(R.string.saved_messages_title)
                                chatType == ChatType.EMERGENCY -> {
                                    val name = chat.otherDisplayName(currentUid).ifEmpty { chat.name }
                                    "$name [SOS]"
                                }
                                chatType == ChatType.DIRECT -> chat.otherDisplayName(currentUid).ifEmpty { "@$otherUsername" }
                                else -> chat.name
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isOfficial) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = "Official Bot",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    chat.lastMessageAt?.let {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            formatTime(it.toDate()),
                            style = MaterialTheme.typography.labelSmall.terminalData(),
                            color = subColor,
                            fontSize = 11.sp
                        )
                    }
                }
                Spacer(Modifier.height(1.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (isTyping) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (tokens.led != null) 8.dp else 4.dp)
                            ) {
                                if (tokens.led != null) {
                                    VlLedTyping()
                                } else {
                                    Text(text = "✍️", fontSize = 12.sp)
                                }
                                Text(
                                    text = stringResource(R.string.chat_typing),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.led?.color ?: cs.primary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        } else if (!draftText.isNullOrEmpty()) {
                            Row {
                                Text(
                                    stringResource(R.string.chatlist_draft_prefix),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.error,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = draftText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isOwnLast) {
                                    MessageStatusIcon(isRead = isRead)
                                    Spacer(Modifier.width(5.dp))
                                }
                                val tradePreview = stringResource(R.string.preview_id_trade)
                                val messageText = remember(chat.lastMessage, tradePreview) {
                                    if (org.visorlink.app.data.model.isIdTradePreview(chat.lastMessage)) tradePreview
                                    else org.visorlink.app.utils.MarkdownTextParser.stripMarkdown(chat.lastMessageText())
                                }
                                Text(
                                    text = previewOverride
                                        ?: if (messageText.isNotEmpty()) messageText else stringResource(R.string.chatlist_no_messages),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                        }
                    }
                    if (unreadCount > 0) {
                        Spacer(Modifier.width(8.dp))
                        ChatUnreadBadge(count = unreadCount)
                    }
                }
            }
        }
    }
}

@Composable
fun ChatUnreadBadge(
    count: Int,
    modifier: Modifier = Modifier,
    muted: Boolean = false,
) {
    if (count <= 0) return
    val tokens = VlTheme.tokens
    val cs = MaterialTheme.colorScheme
    val text = if (count > 99) "99+" else count.toString()

    // В Forge непрочитанные показываем как LED-счетчик на темном стекле (порт Flutter `_UnreadBadge`)
    if (tokens.led != null) {
        VlLedScreen(
            modifier = modifier,
            radius = 7.dp,
            padding = PaddingValues(horizontal = 5.dp, vertical = 3.dp),
        ) {
            VlLedDigits(
                text = text,
                color = if (muted) cs.onSurfaceVariant else tokens.led.color,
            )
        }
        return
    }

    Surface(
        modifier = modifier
            .height(20.dp)
            .widthIn(min = 20.dp),
        shape = tokens.shapes.pill,
        color = if (muted) cs.surfaceContainerHighest else cs.primary,
        contentColor = if (muted) cs.onSurfaceVariant else cs.onPrimary
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                ),
                color = if (muted) cs.onSurfaceVariant else cs.onPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun GroupChannelAvatar(
    avatarUrl: String?,
    name: String,
    isChannel: Boolean,
    size: Dp = 48.dp
) {
    val bgBrush = if (isChannel) Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFF8B5CF6)))
    else Brush.linearGradient(listOf(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.tertiaryContainer))

    val textColor = if (isChannel) Color.White else MaterialTheme.colorScheme.onSecondaryContainer

    val shape = VlTheme.tokens.shapes.avatar

    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(bgBrush),
        contentAlignment = Alignment.Center
    ) {
        if (!avatarUrl.isNullOrEmpty()) {
            CachedImage(
                model = avatarUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else if (isChannel && org.visorlink.app.ui.theme.LocalUiExperiment2612.current) {
            Icon(
                imageVector = Icons.Default.Campaign,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size((size.value * 0.48f).dp)
            )
        } else {
            Text(
                text = if (isChannel) "📢" else (name.firstOrNull()?.uppercase() ?: "G"),
                fontSize = (size.value * 0.38f).sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
    }
}

@Composable
fun SavedMessagesIcon(size: Dp) = SpecialChatIcon(Icons.Default.Bookmark, size)

/** Иконка строки «Приглашения» — та же плашка, что у «Избранного». */
@Composable
fun InvitesIcon(size: Dp) = SpecialChatIcon(Icons.Default.GroupAdd, size)

@Composable
private fun SpecialChatIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, size: Dp) {
    val accent = MaterialTheme.colorScheme.primary
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val bgGradient = Brush.linearGradient(
        colors = listOf(
            accent.copy(alpha = if (isDark) 0.35f else 0.25f),
            accent.copy(alpha = if (isDark) 0.15f else 0.05f)
        )
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.3f else 0.6f),
            Color.Transparent,
            accent.copy(alpha = 0.4f)
        )
    )

    val shape = VlTheme.tokens.shapes.avatar

    Box(
        modifier = Modifier
            .size(size)
            .background(bgGradient, shape)
            .border(1.5.dp, borderBrush, shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size((size.value * 0.45f).dp),
            tint = accent
        )
    }
}

/**
 * Выразительная, но чистая строка чата под флагом `vl_ui_expirement_2612` (V2):
 * мягкие скруглённые строки без табличных полосок, крупные аватары 52dp,
 * тактильный отклик нажатия и тонированное выделение непрочитанных чатов.
 */
@Composable
private fun CleanChatListItem(
    chat: Chat,
    chatType: ChatType,
    currentUid: String,
    otherProfile: UserProfile?,
    draftText: String?,
    unreadCount: Int,
    isSavedMessages: Boolean,
    isTyping: Boolean,
    isInvites: Boolean,
    previewOverride: String?,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cs = MaterialTheme.colorScheme
    val tokens = VlTheme.tokens
    val isDark = cs.surface.luminance() < 0.5f
    val accentColor = tokens.led?.color ?: cs.primary
    val hasUnread = unreadCount > 0
    val variant = org.visorlink.app.ui.theme.LocalUiExperimentVariant.current

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) (if (variant == 3) 0.992f else 0.985f) else 1f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 540f),
        label = "clean_chat_row_press"
    )

    val rowShape = when (variant) {
        2 -> RoundedCornerShape(20.dp)
        3 -> RoundedCornerShape(0.dp)
        4, 5 -> RoundedCornerShape(22.dp)
        else -> RoundedCornerShape(16.dp)
    }
    val rowBg = when (variant) {
        2 -> when {
            isPressed -> cs.surfaceContainerHigh
            hasUnread -> cs.surfaceContainer
            else -> cs.surfaceContainerLow
        }
        3 -> when {
            isPressed -> cs.onSurface.copy(alpha = 0.06f)
            hasUnread -> accentColor.copy(alpha = if (isDark) 0.06f else 0.04f)
            else -> Color.Transparent
        }
        4 -> when {
            isPressed -> cs.surfaceContainerHigh
            hasUnread -> if (isDark) cs.surfaceContainerHigh else cs.surfaceContainerLowest
            else -> if (isDark) cs.surfaceContainer else cs.surfaceContainerLowest
        }
        5 -> when {
            isPressed -> cs.surfaceContainerHighest.copy(alpha = if (isDark) 0.56f else 0.68f)
            hasUnread -> cs.surfaceContainerHigh.copy(alpha = if (isDark) 0.52f else 0.66f)
            else -> cs.surfaceContainerLow.copy(alpha = if (isDark) 0.42f else 0.54f)
        }
        else -> when {
            isPressed -> cs.onSurface.copy(alpha = 0.06f)
            hasUnread -> accentColor.copy(alpha = if (isDark) 0.08f else 0.055f)
            else -> Color.Transparent
        }
    }
    val rowShadowMod = when (variant) {
        4 -> Modifier.shadow(
            elevation = if (isPressed) 2.dp else if (hasUnread) 12.dp else 5.dp,
            shape = rowShape,
            ambientColor = accentColor.copy(alpha = if (hasUnread) 0.36f else 0.14f),
            spotColor = Color.Black.copy(alpha = if (isDark) 0.50f else 0.24f)
        )
        5 -> Modifier.shadow(
            elevation = if (isPressed) 3.dp else if (hasUnread) 14.dp else 7.dp,
            shape = rowShape,
            ambientColor = accentColor.copy(alpha = if (hasUnread) 0.45f else 0.18f),
            spotColor = if (hasUnread) accentColor.copy(alpha = 0.32f) else Color.Black.copy(alpha = 0.30f)
        )
        else -> Modifier
    }
    val avatarSize = if (variant == 3) 44.dp else 52.dp
    val avatarClipShape = when (variant) {
        2 -> RoundedCornerShape(16.dp)
        3 -> RoundedCornerShape(10.dp)
        else -> CircleShape
    }

    val isOwnLast = !isSavedMessages && !isInvites && (chat.lastMessageSenderId == currentUid ||
            chat.lastMessageInfo()?.senderId == currentUid)
    val isRead = remember(chat, currentUid) { isLastMessageRead(chat, currentUid) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = when (variant) {
                    2, 4, 5 -> 12.dp
                    3 -> 0.dp
                    else -> 8.dp
                },
                vertical = when (variant) {
                    2 -> 4.dp
                    4, 5 -> 5.dp
                    3 -> 0.dp
                    else -> 2.dp
                }
            )
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(rowShadowMod)
            .clip(rowShape)
            .background(rowBg, rowShape)
            .then(
                when (variant) {
                    2 -> Modifier.border(
                        0.75.dp,
                        if (hasUnread) accentColor.copy(alpha = 0.28f) else cs.outlineVariant.copy(alpha = 0.16f),
                        rowShape
                    )
                    4 -> Modifier
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isDark) 0.08f else 0.55f),
                                    Color.Transparent
                                )
                            ),
                            rowShape
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    if (hasUnread) accentColor.copy(alpha = 0.42f) else Color.White.copy(alpha = if (isDark) 0.18f else 0.90f),
                                    cs.outlineVariant.copy(alpha = 0.12f)
                                )
                            ),
                            rowShape
                        )
                    5 -> Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isDark) 0.12f else 0.36f),
                                    Color.Transparent,
                                    if (hasUnread) accentColor.copy(alpha = 0.16f) else Color.Transparent
                                )
                            ),
                            rowShape
                        )
                        .border(
                            1.1.dp,
                            Brush.linearGradient(
                                listOf(
                                    if (hasUnread) accentColor.copy(alpha = 0.58f) else Color.White.copy(alpha = if (isDark) 0.28f else 0.85f),
                                    if (hasUnread) Color.White.copy(alpha = 0.30f) else cs.outlineVariant.copy(alpha = 0.18f),
                                    if (hasUnread) accentColor.copy(alpha = 0.32f) else Color.White.copy(alpha = if (isDark) 0.08f else 0.40f)
                                )
                            ),
                            rowShape
                        )
                    else -> Modifier
                }
            )
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (variant == 3) 14.dp else 10.dp,
                    vertical = if (variant == 3) 10.dp else 9.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Акцентная вертикальная метка непрочитанного в вариантах Editorial (2) и Precision (3)
            if ((variant == 2 || variant == 3) && hasUnread) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(if (variant == 3) 34.dp else 28.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Spacer(Modifier.width(8.dp))
            }
            Box(
                modifier = Modifier
                    .size(avatarSize)
                    .then(if (variant == 2 || variant == 3) Modifier.clip(avatarClipShape) else Modifier)
            ) {
                if (isInvites) {
                    InvitesIcon(size = avatarSize)
                } else if (isSavedMessages) {
                    SavedMessagesIcon(size = avatarSize)
                } else {
                    when (chatType) {
                        ChatType.DIRECT, ChatType.EMERGENCY -> {
                            val otherUsername = chat.otherUsername(currentUid)
                            val isFaulty = otherProfile?.uid == "bot_faultywire" || otherUsername == "faultywire"
                            val resolvedAvatarUrl = otherProfile?.avatarUrl?.takeIf { it.isNotBlank() }
                                ?: chat.otherAvatarUrl(currentUid)?.takeIf { it.isNotBlank() }
                                ?: chat.avatarUrl?.takeIf { it.isNotBlank() }
                            AvatarWithPresence(
                                avatarUrl = resolvedAvatarUrl,
                                displayName = chat.otherDisplayName(currentUid),
                                isOnline = otherProfile?.online ?: false,
                                size = avatarSize,
                                isFaultyWireBot = isFaulty
                            )
                        }
                        ChatType.GROUP, ChatType.CHANNEL -> GroupChannelAvatar(
                            avatarUrl = chat.avatarUrl?.takeIf { it.isNotBlank() },
                            name = chat.name,
                            isChannel = chatType == ChatType.CHANNEL,
                            size = avatarSize
                        )
                    }
                }
            }

            Spacer(Modifier.width(13.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Векторные иконки типа чата вместо эмодзи
                        if (chatType == ChatType.EMERGENCY) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        } else if (chatType != ChatType.DIRECT && !isSavedMessages) {
                            Icon(
                                imageVector = when {
                                    chatType == ChatType.CHANNEL -> Icons.Default.Campaign
                                    chat.isForumActive -> Icons.Default.Forum
                                    else -> Icons.Default.Group
                                },
                                contentDescription = null,
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        val otherUsername = if (chatType == ChatType.DIRECT || chatType == ChatType.EMERGENCY) chat.otherUsername(currentUid) else ""
                        val isOfficial = chatType == ChatType.DIRECT && (
                            otherProfile?.botBadge == "official" ||
                            otherProfile?.uid == "bot_faultywire" ||
                            otherUsername == "faultywire"
                        )
                        Text(
                            text = when {
                                isInvites -> stringResource(R.string.notifications_title)
                                isSavedMessages -> stringResource(R.string.saved_messages_title)
                                chatType == ChatType.EMERGENCY -> {
                                    val name = chat.otherDisplayName(currentUid).ifEmpty { chat.name }
                                    "$name [SOS]"
                                }
                                chatType == ChatType.DIRECT -> chat.otherDisplayName(currentUid).ifEmpty { "@$otherUsername" }
                                else -> chat.name
                            },
                            fontSize = 16.sp,
                            fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.SemiBold,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isOfficial) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = "Official Bot",
                                tint = cs.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    chat.lastMessageAt?.let {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = formatTime(it.toDate()),
                            style = MaterialTheme.typography.labelSmall.terminalData(),
                            color = if (hasUnread) accentColor else cs.onSurfaceVariant.copy(alpha = 0.75f),
                            fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 12.sp
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (isTyping) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (tokens.led != null) {
                                    VlLedTyping()
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.chat_typing),
                                    fontSize = 14.sp,
                                    color = accentColor,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else if (!draftText.isNullOrEmpty()) {
                            Row {
                                Text(
                                    text = stringResource(R.string.chatlist_draft_prefix),
                                    fontSize = 14.sp,
                                    color = cs.error,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = draftText,
                                    fontSize = 14.sp,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isOwnLast) {
                                    MessageStatusIcon(isRead = isRead)
                                    Spacer(Modifier.width(5.dp))
                                }
                                val tradePreview = stringResource(R.string.preview_id_trade)
                                val messageText = remember(chat.lastMessage, tradePreview) {
                                    if (org.visorlink.app.data.model.isIdTradePreview(chat.lastMessage)) tradePreview
                                    else org.visorlink.app.utils.MarkdownTextParser.stripMarkdown(chat.lastMessageText())
                                }
                                Text(
                                    text = previewOverride
                                        ?: if (messageText.isNotEmpty()) messageText else stringResource(R.string.chatlist_no_messages),
                                    fontSize = 14.sp,
                                    color = if (hasUnread) cs.onSurface.copy(alpha = 0.88f) else cs.onSurfaceVariant.copy(alpha = 0.85f),
                                    fontWeight = if (hasUnread) FontWeight.Medium else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                        }
                    }
                    if (hasUnread) {
                        Spacer(Modifier.width(8.dp))
                        if (variant == 3) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(cs.onSurface)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = cs.surface,
                                    maxLines = 1
                                )
                            }
                        } else {
                            ChatUnreadBadge(count = unreadCount)
                        }
                    }
                }
            }
        }
        if (variant == 3) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.75.dp)
                    .background(cs.outlineVariant.copy(alpha = 0.25f))
            )
        }
    }
}

private fun formatTime(date: Date): String {
    val now = Calendar.getInstance()
    val cal = Calendar.getInstance().apply { time = date }
    return when {
        now.get(Calendar.DATE) == cal.get(Calendar.DATE) ->
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
        now.get(Calendar.WEEK_OF_YEAR) == cal.get(Calendar.WEEK_OF_YEAR) ->
            SimpleDateFormat("EEE", Locale.getDefault()).format(date)
        else -> SimpleDateFormat("dd/MM/yy", Locale.getDefault()).format(date)
    }
}
