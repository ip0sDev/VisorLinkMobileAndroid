package org.visorlink.app.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.visorlink.app.R
import org.visorlink.app.ui.theme.VlTheme

/**
 * Кнопка верхней панели в едином M3E-стиле парящих пилюль (аналогично [VlPillIconButton]).
 * Использует `defaultMinSize` 44dp, чтобы текстовые кнопки («Пропустить», «Сохранить») растягивались в пилюлю.
 */
@Composable
fun VlTopAppBarButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(10.dp),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.surface.luminance() < 0.5f
    val matte = isVlMatte()
    val isPressed by interactionSource.collectIsPressedAsState()

    val press by animateFloatAsState(
        targetValue = if (isPressed && enabled) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "vltopbarbtn_pill_press",
    )
    val m3eCorner by animateDpAsState(
        targetValue = if (isPressed && enabled) 14.dp else 22.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "vltopbarbtn_pill_corner",
    )
    val shape = RoundedCornerShape(m3eCorner)
    val pillBg = (if (isDark) cs.surfaceContainerHigh else cs.surfaceContainerLowest).copy(
        alpha = if (matte) (if (isDark) 0.92f else 0.96f) else 1f
    )
    val pillBorder = BorderStroke(
        0.75.dp,
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (isDark) 0.16f else 0.82f),
                cs.outlineVariant.copy(alpha = if (isDark) 0.22f else 0.26f),
            )
        )
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                val s = 1f - 0.05f * press
                scaleX = s
                scaleY = s
            }
            .clip(shape)
            .vlBackdropBlur(),
        shape = shape,
        color = pillBg,
        shadowElevation = 5.dp,
        border = pillBorder,
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                )
                .padding(contentPadding),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides if (enabled) cs.onSurface else cs.onSurface.copy(alpha = 0.38f),
            ) {
                content()
            }
        }
    }
}

/**
 * Верхняя панель в едином M3E-стиле парящих пилюль (аналогично [VlPillTopBar]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VlTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    colors: TopAppBarColors? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.surface.luminance() < 0.5f
    val matte = isVlMatte()
    val pillBg = (if (isDark) cs.surfaceContainerHigh else cs.surfaceContainerLowest).copy(
        alpha = if (matte) (if (isDark) 0.92f else 0.96f) else 1f
    )
    val pillBorder = BorderStroke(
        0.75.dp,
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (isDark) 0.16f else 0.82f),
                cs.outlineVariant.copy(alpha = if (isDark) 0.22f else 0.26f),
            )
        )
    )
    val titleStyle = MaterialTheme.typography.titleLarge.copy(
        fontSize = 19.sp,
        fontWeight = FontWeight.Black,
        color = cs.onSurface,
        letterSpacing = (-0.4).sp,
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (navigationIcon != null) {
                navigationIcon()
            }
            Surface(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(CircleShape)
                    .vlBackdropBlur(),
                shape = CircleShape,
                color = pillBg,
                shadowElevation = 5.dp,
                border = pillBorder,
            ) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 44.dp)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    MaterialTheme(
                        typography = MaterialTheme.typography.copy(titleLarge = titleStyle)
                    ) {
                        CompositionLocalProvider(
                            LocalTextStyle provides titleStyle,
                            LocalContentColor provides cs.onSurface,
                        ) {
                            title()
                        }
                    }
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
        )
    }
}

/**
 * Круглая парящая пилюля-кнопка 44dp для заголовка [VlPillTopBar] (единый стиль с шапкой списка чатов).
 */
@Composable
fun VlPillIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.surface.luminance() < 0.5f
    val matte = isVlMatte()
    val pillBg = (if (isDark) cs.surfaceContainerHigh else cs.surfaceContainerLowest).copy(
        alpha = if (matte) (if (isDark) 0.92f else 0.96f) else 1f
    )
    val pillBorder = BorderStroke(
        0.75.dp,
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (isDark) 0.16f else 0.82f),
                cs.outlineVariant.copy(alpha = if (isDark) 0.22f else 0.26f),
            )
        )
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = pillBg,
        shadowElevation = 5.dp,
        border = pillBorder,
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .vlBackdropBlur(),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) tint else tint.copy(alpha = 0.38f),
                modifier = Modifier.size(21.dp),
            )
        }
    }
}

/**
 * Парящий M3E-заголовок пилюлями в едином стиле с шапкой [org.visorlink.app.ui.screens.chatlist.ChatListScreen].
 */
@Composable
fun VlPillTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    onNavigateBack: (() -> Unit)? = null,
    isScrolled: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.surface.luminance() < 0.5f
    val matte = isVlMatte()
    val reduceMotion = VlTheme.tokens.reduceMotion
    val pillBg = (if (isDark) cs.surfaceContainerHigh else cs.surfaceContainerLowest).copy(
        alpha = if (matte) (if (isDark) 0.92f else 0.96f) else 1f
    )
    val pillBorder = BorderStroke(
        0.75.dp,
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (isDark) 0.16f else 0.82f),
                cs.outlineVariant.copy(alpha = if (isDark) 0.22f else 0.26f),
            )
        )
    )
    val pillScale by animateFloatAsState(
        targetValue = if (isScrolled) 0.96f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "pill_topbar_scale",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onNavigateBack != null) {
                VlPillIconButton(
                    onClick = onNavigateBack,
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                )
            }
            Surface(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = pillScale
                        scaleY = pillScale
                    }
                    .clip(CircleShape)
                    .vlBackdropBlur(),
                shape = CircleShape,
                color = pillBg,
                shadowElevation = if (isScrolled) 8.dp else 5.dp,
                border = pillBorder,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (leadingIcon != null) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = title,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.4).sp,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
        )
    }
}
