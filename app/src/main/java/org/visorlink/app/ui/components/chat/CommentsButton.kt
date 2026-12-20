package org.visorlink.app.ui.components.chat

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.visorlink.app.R
import org.visorlink.app.data.model.Message
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic

@Composable
fun CommentsButton(
    post: Message,
    channelAllowsComments: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    embedded: Boolean = false,
) {
    val allowed = channelAllowsComments && post.commentsEnabled != false
    val contentAlpha = if (allowed) 1f else 0.4f

    val haptic = rememberHaptic()
    val label = when {
        !allowed -> stringResource(R.string.comments_off)
        post.commentsCount == 0 -> stringResource(R.string.comments_leave)
        post.commentsCount == 1 -> stringResource(R.string.comments_count_one)
        else -> stringResource(R.string.comments_count_many, post.commentsCount)
    }

    val uiExperiment = org.visorlink.app.ui.theme.LocalUiExperiment2612.current
    val isM3E = org.visorlink.app.ui.theme.LocalUiExperiment2613.current

    // Вшитая строка комментариев в стиле Telegram (внутри тела пузыря, без отдельной коробки)
    if (embedded) {
        val cs = MaterialTheme.colorScheme
        val hasComments = post.commentsCount > 0 && allowed
        val accent = if (allowed) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.45f)
        Column(modifier = modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 0.6.dp,
                color = cs.outlineVariant.copy(alpha = 0.30f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = allowed) {
                        haptic.perform(HapticType.CLICK, true)
                        onClick()
                    }
                    .padding(horizontal = 2.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Icon(
                        Icons.Default.ChatBubbleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = accent,
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        fontWeight = if (hasComments || isM3E) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                    )
                }
                if (allowed) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                        tint = accent.copy(alpha = 0.72f),
                    )
                }
            }
        }
        return
    }

    // Экспериментальный стиль (2612 / 2613): выразительная кнопка-пилюля с shape-morph при нажатии
    if (uiExperiment) {
        val cs = MaterialTheme.colorScheme
        val isDark = cs.surface.luminance() < 0.5f
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val corner by animateDpAsState(
            targetValue = if (isPressed && allowed) 10.dp else if (isM3E) 20.dp else 16.dp,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
            label = "comments_btn_corner",
        )
        val scale by animateFloatAsState(
            targetValue = if (isPressed && allowed) 0.97f else 1f,
            animationSpec = spring(dampingRatio = 0.74f, stiffness = 500f),
            label = "comments_btn_scale",
        )
        val btnShape = RoundedCornerShape(corner)
        val hasComments = post.commentsCount > 0 && allowed
        val bg = when {
            !allowed -> cs.surfaceContainerLow.copy(alpha = 0.45f)
            isM3E && hasComments -> cs.secondaryContainer.copy(alpha = if (isDark) 0.78f else 0.88f)
            isM3E -> cs.surfaceContainerHigh.copy(alpha = if (isDark) 0.85f else 0.94f)
            else -> cs.surfaceContainerHigh.copy(alpha = if (isDark) 0.76f else 0.88f)
        }
        val fg = when {
            !allowed -> cs.onSurfaceVariant.copy(alpha = 0.45f)
            isM3E && hasComments -> cs.onSecondaryContainer
            else -> cs.onSurface
        }
        Row(
            modifier = modifier
                .padding(top = 5.dp)
                .widthIn(max = 270.dp)
                .fillMaxWidth()
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .clip(btnShape)
                .background(bg, btnShape)
                .border(
                    0.75.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isDark) 0.14f else 0.65f),
                            if (hasComments) cs.primary.copy(alpha = 0.22f) else cs.outlineVariant.copy(alpha = 0.18f),
                        )
                    ),
                    btnShape
                )
                .clickable(
                    enabled = allowed,
                    interactionSource = interactionSource,
                    indication = null,
                ) {
                    haptic.perform(HapticType.CLICK, true)
                    onClick()
                }
                .padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            if (hasComments) cs.primary.copy(alpha = 0.16f)
                            else cs.onSurfaceVariant.copy(alpha = 0.10f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.ChatBubbleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                        tint = if (hasComments) cs.primary else fg.copy(alpha = 0.8f),
                    )
                }
                Spacer(Modifier.width(9.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = fg,
                    fontWeight = if (isM3E) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
            }
            if (allowed) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                    tint = fg.copy(alpha = 0.6f),
                )
            }
        }
        return
    }

    // Forge v2: не отдельная плашка под постом, а строка-ссылка терминала. Коробка под каждым
    // постом спорила с контуром самого пузыря
    if (VlTheme.tokens.structure.hardShadow != null) {
        val color = MaterialTheme.colorScheme.primary.copy(alpha = contentAlpha)
        Row(
            modifier = modifier
                .padding(top = 6.dp, start = 4.dp)
                .clickable(enabled = allowed) {
                    haptic.perform(HapticType.CLICK, true)
                    onClick()
                }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("> " + label.uppercase(), style = org.visorlink.app.ui.theme.ForgeV2SectionLabel, color = color)
            if (allowed) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, modifier = Modifier.size(14.dp), tint = color)
            }
        }
        return
    }

    Surface(
        onClick = {
            haptic.perform(HapticType.CLICK, true)
            onClick()
        },
        enabled = allowed,
        shape = VlTheme.tokens.shapes.chip,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (allowed) 0.6f else 0.2f),
        border = BorderStroke(
            width = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        modifier = modifier
            .padding(top = 4.dp)
            .widthIn(max = 270.dp)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.ChatBubbleOutline, null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = contentAlpha)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                    fontWeight = FontWeight.Bold
                )
            }
            if (allowed) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight, null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }
        }
    }
}
