package org.visorlink.app.ui.components.chatlist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Tag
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import org.visorlink.app.R
import org.visorlink.app.ui.components.LaunchedEffectAfterFirst
import org.visorlink.app.ui.components.VlFab
import org.visorlink.app.ui.components.VlMorphShape
import org.visorlink.app.ui.components.isVlMatte
import org.visorlink.app.ui.components.liquidJelly
import org.visorlink.app.ui.components.rememberLiquidJellyState
import org.visorlink.app.ui.components.vlBackdropBlur
import org.visorlink.app.ui.theme.LocalChatListPillRefresh
import org.visorlink.app.ui.theme.VlCurves
import org.visorlink.app.ui.theme.VlDepth
import org.visorlink.app.ui.theme.VlDurations
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.ui.theme.vlKeycapBackground
import org.visorlink.app.ui.theme.vlStructure
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic

@Composable
fun ChatListFab(
    showMenu: Boolean,
    hapticEnabled: Boolean,
    onToggle: () -> Unit,
    onNewChat: () -> Unit,
    onNewGroup: () -> Unit,
    onFindChannel: () -> Unit
) {
    val haptic = rememberHaptic()
    val tokens = VlTheme.tokens
    val cs = MaterialTheme.colorScheme
    val uiExperiment = org.visorlink.app.ui.theme.LocalUiExperiment2612.current

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val fabItems = listOf(
            Triple(Icons.Rounded.Tag, stringResource(R.string.chatlist_fab_find_channel), onFindChannel),
            Triple(Icons.Rounded.Group, stringResource(R.string.chatlist_fab_new_group), onNewGroup),
            Triple(Icons.Rounded.PersonAdd, stringResource(R.string.chatlist_fab_new_chat), onNewChat)
        )

        val menuChipBg = cs.surfaceContainerHighest
        val menuChipText = cs.onSurface
        val menuIconBg = cs.primary
        val menuIconTint = cs.onPrimary

        fabItems.forEachIndexed { index, (icon, label, action) ->
            // Нижний пункт ближе к FAB вылетает первым; на закрытие складывается сверху вниз
            val reverseIndex = fabItems.lastIndex - index
            val enterDelay = reverseIndex * 35
            val exitDelay = index * 25

            val enterTransition = if (tokens.reduceMotion) {
                EnterTransition.None
            } else {
                slideInVertically(
                    initialOffsetY = { (it * (reverseIndex + 1) * 0.55f).toInt() },
                    animationSpec = if (tokens.glitchMotion) {
                        tween(VlDurations.D2, delayMillis = enterDelay, easing = VlCurves.Key)
                    } else {
                        spring(
                            dampingRatio = 0.74f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    }
                ) + scaleIn(
                    initialScale = 0.72f,
                    transformOrigin = TransformOrigin(1f, 0.5f),
                    animationSpec = if (tokens.glitchMotion) {
                        tween(VlDurations.D2, delayMillis = enterDelay, easing = VlCurves.Key)
                    } else {
                        spring(
                            dampingRatio = 0.76f,
                            stiffness = Spring.StiffnessMedium
                        )
                    }
                ) + fadeIn(tween(VlDurations.D1, delayMillis = enterDelay))
            }

            val exitTransition = if (tokens.reduceMotion) {
                ExitTransition.None
            } else {
                slideOutVertically(
                    targetOffsetY = { (it * (reverseIndex + 1) * 0.35f).toInt() },
                    animationSpec = tween(VlDurations.D1, delayMillis = exitDelay, easing = VlCurves.Exit)
                ) + scaleOut(
                    targetScale = 0.74f,
                    transformOrigin = TransformOrigin(1f, 0.5f),
                    animationSpec = tween(VlDurations.D1, delayMillis = exitDelay, easing = VlCurves.Exit)
                ) + fadeOut(tween(100, delayMillis = exitDelay))
            }

            AnimatedVisibility(
                visible = showMenu,
                enter = enterTransition,
                exit = exitTransition
            ) {
                FabMenuItem(
                    icon = icon,
                    label = label,
                    onClick = { haptic.perform(HapticType.CLICK, hapticEnabled); action() },
                    chipBg = menuChipBg,
                    chipText = menuChipText,
                    iconBg = menuIconBg,
                    iconTint = menuIconTint
                )
            }
        }

        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()

        val openProgress by animateFloatAsState(
            targetValue = if (showMenu) 1f else 0f,
            animationSpec = when {
                tokens.reduceMotion -> snap()
                tokens.glitchMotion -> tween(VlDurations.D2, easing = VlCurves.Key)
                else -> spring(dampingRatio = 0.72f, stiffness = 360f)
            },
            label = "fab_open_progress"
        )

        val pressProgress by animateFloatAsState(
            targetValue = if (isPressed) 1f else 0f,
            animationSpec = if (tokens.reduceMotion) snap() else tween(durationMillis = 100),
            label = "fab_press_progress"
        )

        val fabJelly = rememberLiquidJellyState(softness = 0.08f, damping = 0.72f, stiffness = 320f)
        val allowJelly = !tokens.reduceMotion && !tokens.glitchMotion && !uiExperiment

        LaunchedEffectAfterFirst(isPressed) {
            if (allowJelly) {
                if (isPressed) {
                    fabJelly.hold(0.08f)
                } else {
                    fabJelly.release(0.05f)
                }
            }
        }
        LaunchedEffectAfterFirst(showMenu) {
            if (allowJelly) {
                fabJelly.pulse(0.07f)
            }
        }

        // Закрытый FAB — главный акцент темы; открытый — нейтральная кнопка отмены,
        // чтобы пункты speed-dial меню выше визуально доминировали.
        val fabContainerColor by animateColorAsState(
            targetValue = if (showMenu) cs.surfaceContainerHighest else cs.primary,
            animationSpec = if (tokens.reduceMotion) snap() else tween(VlDurations.D1),
            label = "fab_bg"
        )
        val fabContentColor by animateColorAsState(
            targetValue = if (showMenu) cs.onSurface else cs.onPrimary,
            animationSpec = if (tokens.reduceMotion) snap() else tween(VlDurations.D1),
            label = "fab_fg"
        )

        // В Biolume/M3E: сбалансированный сквиркл (18dp -> 14dp при нажатии),
        // плавно морфирующий в круг-кнопку отмены при раскрытии. В Forge — приборная клавиша.
        val closedRestShape = remember(tokens.isForge) {
            RoundedCornerShape(18.dp)
        }
        val closedPressedShape = remember {
            RoundedCornerShape(14.dp)
        }
        val openShape = remember(tokens.isForge, tokens.shapes) {
            if (tokens.isForge) tokens.shapes.button else CircleShape
        }
        val baseClosedShape = VlMorphShape(closedRestShape, closedPressedShape, pressProgress)
        val isM3E = org.visorlink.app.ui.theme.LocalUiExperiment2613.current
        val pillRefresh = LocalChatListPillRefresh.current
        val isDarkBar = cs.surface.luminance() < 0.5f
        val matte = isVlMatte()
        val m3ePillMode = isM3E && pillRefresh

        // При включённых pill и m3e рефрешах кнопка карандашика повторяет язык парящих пилюль и нижнего дока
        val m3eFabRadius by androidx.compose.animation.core.animateDpAsState(
            targetValue = if (m3ePillMode || isPressed || showMenu) 29.dp else 20.dp,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
            label = "m3e_fab_radius"
        )
        val fabShape = when {
            !uiExperiment -> VlMorphShape(baseClosedShape, openShape, openProgress.coerceIn(0f, 1f))
            isM3E -> tokens.shapes.adapt(RoundedCornerShape(m3eFabRadius))
            else -> CircleShape
        }
        val resolvedFabBg = when {
            m3ePillMode && showMenu -> (if (isDarkBar) cs.surfaceContainerHigh else cs.surfaceContainerLowest).copy(
                alpha = if (matte) (if (isDarkBar) 0.84f else 0.92f) else 0.96f
            )
            isM3E && !showMenu -> cs.primaryContainer
            else -> fabContainerColor
        }
        val resolvedFabFg = if (isM3E && !showMenu) cs.onPrimaryContainer else fabContentColor
        val pillFabBorder = if (m3ePillMode) {
            BorderStroke(
                0.75.dp,
                Brush.verticalGradient(
                    if (showMenu) {
                        listOf(
                            Color.White.copy(alpha = if (isDarkBar) 0.16f else 0.82f),
                            cs.outlineVariant.copy(alpha = if (isDarkBar) 0.22f else 0.26f),
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = if (isDarkBar) 0.22f else 0.65f),
                            cs.primary.copy(alpha = if (isDarkBar) 0.24f else 0.18f),
                        )
                    }
                )
            )
        } else null

        val fabLabel = stringResource(if (showMenu) R.string.action_close else R.string.chatlist_fab_new_chat)

        val fabShadowMod = when {
            m3ePillMode -> Modifier
                .shadow(
                    elevation = 6.dp,
                    shape = fabShape,
                    ambientColor = cs.primary.copy(alpha = if (showMenu) 0.12f else 0.24f),
                    spotColor = Color.Black.copy(alpha = 0.18f)
                )
                .clip(fabShape)
                .vlBackdropBlur()
                .then(if (pillFabBorder != null) Modifier.border(pillFabBorder, fabShape) else Modifier)
            uiExperiment && isM3E && !showMenu -> Modifier.shadow(
                elevation = 8.dp,
                shape = fabShape,
                ambientColor = cs.primary.copy(alpha = 0.26f),
                spotColor = Color.Black.copy(alpha = 0.18f)
            )
            uiExperiment && !isM3E && !showMenu -> Modifier.shadow(
                elevation = 12.dp,
                shape = fabShape,
                ambientColor = cs.primary.copy(alpha = 0.42f),
                spotColor = cs.primary.copy(alpha = 0.34f)
            )
            else -> Modifier
        }

        VlFab(
            onClick = { haptic.perform(HapticType.SELECTION, hapticEnabled); onToggle() },
            modifier = Modifier
                .semantics { contentDescription = fabLabel }
                .then(fabShadowMod)
                .then(if (allowJelly) Modifier.liquidJelly(fabJelly) else Modifier),
            size = when {
                isM3E -> 58.dp
                uiExperiment -> 54.dp
                else -> 56.dp
            },
            containerColor = resolvedFabBg,
            glowActive = !showMenu && !uiExperiment,
            shape = fabShape,
            interactionSource = interactionSource,
            hapticEnabled = false
        ) {
            val t = openProgress.coerceIn(0f, 1f)
            // Единая связка вращения + кросс-масштаба без мёртвых состояний внутри AnimatedContent
            val editAlpha = (1f - t / 0.55f).coerceIn(0f, 1f)
            val editScale = 0.45f + 0.55f * editAlpha
            val closeAlpha = ((t - 0.35f) / 0.65f).coerceIn(0f, 1f)
            val closeScale = 0.45f + 0.55f * closeAlpha
            val twistAngle = lerp(-90f, 0f, openProgress)

            Box(contentAlignment = Alignment.Center) {
                if (editAlpha > 0.01f) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = resolvedFabFg,
                        modifier = Modifier
                            .size(23.dp)
                            .graphicsLayer {
                                alpha = editAlpha
                                scaleX = editScale
                                scaleY = editScale
                                rotationZ = (1f - editAlpha) * 42f
                            }
                    )
                }
                if (closeAlpha > 0.01f) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = resolvedFabFg,
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer {
                                alpha = closeAlpha
                                scaleX = closeScale
                                scaleY = closeScale
                                rotationZ = twistAngle
                            }
                    )
                }
            }
        }
    }
}

@Composable
private fun FabMenuItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    chipBg: Color,
    chipText: Color,
    iconBg: Color,
    iconTint: Color
) {
    val tokens = VlTheme.tokens
    val uiExperiment = org.visorlink.app.ui.theme.LocalUiExperiment2612.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    if (uiExperiment) {
        val cs = MaterialTheme.colorScheme
        val isM3E = org.visorlink.app.ui.theme.LocalUiExperiment2613.current
        val pillRefresh = LocalChatListPillRefresh.current
        val m3ePillMode = isM3E && pillRefresh
        val isDarkBar = cs.surface.luminance() < 0.5f
        val matte = isVlMatte()

        val itemScale by animateFloatAsState(
            targetValue = if (isPressed && !tokens.reduceMotion) 0.93f else 1f,
            animationSpec = if (tokens.reduceMotion) snap() else spring(dampingRatio = 0.62f, stiffness = 480f),
            label = "fab_exp_item_scale"
        )
        val chipShape = if (m3ePillMode) tokens.shapes.adapt(CircleShape) else RoundedCornerShape(14.dp)
        val miniShape = if (m3ePillMode) tokens.shapes.adapt(CircleShape) else RoundedCornerShape(12.dp)
        val resolvedChipBg = if (m3ePillMode) {
            (if (isDarkBar) cs.surfaceContainerHigh else cs.surfaceContainerLowest).copy(
                alpha = if (matte) (if (isDarkBar) 0.82f else 0.90f) else 0.96f
            )
        } else cs.surfaceContainerHigh
        val resolvedChipBorder = if (m3ePillMode) {
            BorderStroke(
                0.75.dp,
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDarkBar) 0.16f else 0.82f),
                        cs.outlineVariant.copy(alpha = if (isDarkBar) 0.22f else 0.26f),
                    )
                )
            )
        } else BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.22f))
        val resolvedMiniBg = if (m3ePillMode) cs.primaryContainer else iconBg
        val resolvedMiniTint = if (m3ePillMode) cs.onPrimaryContainer else iconTint

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .graphicsLayer {
                    scaleX = itemScale
                    scaleY = itemScale
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
        ) {
            androidx.compose.material3.Surface(
                modifier = if (m3ePillMode) Modifier.clip(chipShape).vlBackdropBlur() else Modifier,
                shape = chipShape,
                color = resolvedChipBg,
                shadowElevation = if (m3ePillMode) 5.dp else 0.dp,
                tonalElevation = if (m3ePillMode) 0.dp else 2.dp,
                border = resolvedChipBorder,
            ) {
                Text(
                    text = label,
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (m3ePillMode) FontWeight.SemiBold else FontWeight.Medium,
                    color = chipText
                )
            }
            androidx.compose.material3.Surface(
                modifier = Modifier.size(if (m3ePillMode) 42.dp else 40.dp),
                shape = miniShape,
                color = resolvedMiniBg,
                shadowElevation = if (m3ePillMode) 5.dp else 0.dp,
                tonalElevation = if (m3ePillMode) 0.dp else 2.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = resolvedMiniTint,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
        return
    }

    val itemScale by animateFloatAsState(
        targetValue = if (isPressed && !tokens.reduceMotion) 0.94f else 1f,
        animationSpec = if (tokens.reduceMotion) snap() else tween(durationMillis = 90),
        label = "fab_item_scale"
    )

    val chipShape = if (tokens.isForge) tokens.shapes.chip else tokens.shapes.pill
    val chipDepth = if (isPressed && tokens.structure.keycap) VlDepth.Inset
    else if (tokens.structure.enabled) VlDepth.Raised
    else VlDepth.Flat
    val miniFabShape = if (tokens.isForge) tokens.shapes.chip else CircleShape

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer { scaleX = itemScale; scaleY = itemScale }
                .then(
                    if (tokens.structure.enabled) Modifier.vlStructure(tokens.structure, chipDepth, chipShape)
                    else Modifier
                )
                .clip(chipShape)
                .vlKeycapBackground(tokens.structure, chipBg, chipShape, chipDepth),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = chipText
            )
        }

        // Отключаем свой VlEntrance и свечение у мини-FAB, чтобы пункты не отставали от пилюль и не нарушали §10
        VlFab(
            onClick = onClick,
            size = 42.dp,
            containerColor = iconBg,
            glowActive = false,
            shape = miniFabShape,
            interactionSource = interactionSource,
            hapticEnabled = false,
            animateEntrance = false
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
