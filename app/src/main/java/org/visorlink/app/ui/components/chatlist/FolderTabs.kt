package org.visorlink.app.ui.components.chatlist

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.visorlink.app.data.model.ChatFolder
import org.visorlink.app.ui.theme.LocalUiExperiment2612
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.ui.theme.vlInset

/**
 * Горизонтальная полоска папок чатов над списком диалогов (PRO-возможность).
 * Вкладка «Все», папки с эмодзи и счётчиками непрочитанных, кнопка настройки.
 */
@Composable
fun FolderTabs(
    folders: List<ChatFolder>,
    activeFolderId: String?,
    unreadByFolder: Map<String, Int>,
    totalUnread: Int,
    onSelect: (String?) -> Unit,
    onManage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Row(
        modifier = modifier
            .horizontalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FolderTabChip(
            title = "Все",
            emoji = "",
            badgeCount = totalUnread,
            selected = activeFolderId == null,
            onClick = { onSelect(null) }
        )

        for (folder in folders) {
            val count = unreadByFolder[folder.id] ?: 0
            FolderTabChip(
                title = folder.name,
                emoji = folder.emoji,
                badgeCount = count,
                selected = activeFolderId == folder.id,
                onClick = { onSelect(folder.id) }
            )
        }

        FolderManageChip(
            hasFolders = folders.isNotEmpty(),
            onClick = onManage
        )
    }
}

@Composable
private fun FolderTabChip(
    title: String,
    emoji: String,
    badgeCount: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = VlTheme.tokens
    val cs = MaterialTheme.colorScheme
    val dark = tokens.isDark
    val uiExperiment = LocalUiExperiment2612.current
    val pill = if (uiExperiment) CircleShape else tokens.shapes.pill
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = if (tokens.reduceMotion) snap() else spring(dampingRatio = 0.62f, stiffness = 480f),
        label = "folder_chip_scale"
    )

    val bgColor by animateColorAsState(
        targetValue = when {
            uiExperiment && selected -> cs.secondaryContainer
            uiExperiment -> if (dark) cs.surfaceContainer else cs.surfaceContainerLowest
            selected -> tokens.selectionFill
            tokens.structure.enabled -> if (dark) cs.surfaceContainer.copy(alpha = 0.82f) else cs.surfaceContainerLow.copy(alpha = 0.92f)
            else -> cs.surfaceContainerHighest.copy(alpha = 0.45f)
        },
        animationSpec = tween(200),
        label = "tab_bg"
    )

    val contentColor by animateColorAsState(
        targetValue = when {
            uiExperiment && selected -> cs.onSecondaryContainer
            selected -> cs.primary
            else -> cs.onSurfaceVariant
        },
        animationSpec = tween(200),
        label = "tab_content_color"
    )

    val chipBorder = if (uiExperiment) {
        BorderStroke(
            0.75.dp,
            Brush.verticalGradient(
                listOf(
                    if (selected) cs.primary.copy(alpha = if (dark) 0.28f else 0.22f)
                    else Color.White.copy(alpha = if (dark) 0.14f else 0.82f),
                    if (selected) cs.primary.copy(alpha = 0.12f)
                    else cs.outlineVariant.copy(alpha = if (dark) 0.20f else 0.24f),
                )
            )
        )
    } else null

    Row(
        modifier = Modifier
            .height(34.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(
                if (uiExperiment && !selected) {
                    Modifier.shadow(
                        elevation = 2.dp,
                        shape = pill,
                        ambientColor = Color.Black.copy(alpha = if (dark) 0.20f else 0.08f),
                        spotColor = Color.Black.copy(alpha = if (dark) 0.24f else 0.10f),
                    )
                } else Modifier
            )
            .clip(pill)
            .background(bgColor, pill)
            .then(
                if (chipBorder != null) Modifier.border(chipBorder, pill)
                else Modifier.vlInset(tokens.structure, pill)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = if (uiExperiment) 14.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (emoji.isNotEmpty()) {
            Text(text = emoji, fontSize = 14.sp)
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor
        )

        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selected) cs.primary else cs.surfaceContainerHighest)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = if (badgeCount > 99) "99+" else "$badgeCount",
                    transitionSpec = {
                        if (tokens.reduceMotion) EnterTransition.None togetherWith ExitTransition.None
                        else (slideInVertically(spring(dampingRatio = 0.72f, stiffness = 500f)) { -it / 2 } + fadeIn(tween(120))) togetherWith
                            (slideOutVertically(tween(100)) { it / 2 } + fadeOut(tween(80)))
                    },
                    label = "folder_badge_count"
                ) { badgeText ->
                    Text(
                        text = badgeText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) cs.onPrimary else cs.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderManageChip(
    hasFolders: Boolean,
    onClick: () -> Unit
) {
    val tokens = VlTheme.tokens
    val cs = MaterialTheme.colorScheme
    val dark = tokens.isDark
    val uiExperiment = LocalUiExperiment2612.current
    val pill = if (uiExperiment) CircleShape else tokens.shapes.pill
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = if (tokens.reduceMotion) snap() else spring(dampingRatio = 0.60f, stiffness = 480f),
        label = "folder_manage_scale"
    )
    val iconRotation by animateFloatAsState(
        targetValue = if (isPressed) 32f else 0f,
        animationSpec = if (tokens.reduceMotion) snap() else spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "folder_manage_rot"
    )

    Row(
        modifier = Modifier
            .height(34.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(
                if (uiExperiment) {
                    Modifier.shadow(
                        elevation = 2.dp,
                        shape = pill,
                        ambientColor = Color.Black.copy(alpha = if (dark) 0.20f else 0.08f),
                        spotColor = Color.Black.copy(alpha = if (dark) 0.24f else 0.10f),
                    )
                } else Modifier
            )
            .clip(pill)
            .background(
                if (uiExperiment) {
                    if (dark) cs.surfaceContainer else cs.surfaceContainerLowest
                } else {
                    cs.surfaceContainerHighest.copy(alpha = 0.35f)
                },
                pill
            )
            .then(
                if (uiExperiment) {
                    Modifier.border(
                        0.75.dp,
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (dark) 0.14f else 0.82f),
                                cs.outlineVariant.copy(alpha = if (dark) 0.20f else 0.24f),
                            )
                        ),
                        pill
                    )
                } else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = if (hasFolders) Icons.Default.Settings else Icons.Default.Add,
            contentDescription = "Управление папками",
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer { rotationZ = iconRotation },
            tint = cs.onSurfaceVariant
        )
        if (!hasFolders) {
            Text(
                text = "Папка",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant
            )
        }
    }
}
