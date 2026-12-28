package org.visorlink.app.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LayerOutsets
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.visorlink.app.R
import org.visorlink.app.ui.components.led.VlLedDot
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic
import org.visorlink.app.ui.theme.VlDepth
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.ui.theme.vlHairline
import org.visorlink.app.ui.theme.vlInset
import org.visorlink.app.ui.theme.vlKeycapBackground
import org.visorlink.app.ui.theme.vlRaised
import org.visorlink.app.ui.theme.vlSignalGlow
import kotlin.math.abs

/**
 * Нижняя навигация — плавающая панель в стиле Biolume с неоморфным желейным бегунком
 * (Liquid Runner).
 */
@Composable
fun VlNavigationBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    diaryEnabled: Boolean,
    discoverEnabled: Boolean,
    musicEnabled: Boolean = false,
    onOpenDiary: () -> Unit,
    onOpenMusic: () -> Unit = {},
    /** Вкладка «Профиль» (флаг `enable_profile_navbar`) — последняя, значок ID-карты. */
    profileEnabled: Boolean = false,
    /** Вкладка «Сигнал» (флаг `enable_signal_tab`) — значок пульса; включённый профиль прячет. */
    signalEnabled: Boolean = false,
    /** Постоянная вкладка «Настройки» (объединяет Профиль и Настройки под флагом `vl_ui_expirement_2612`). */
    settingsEnabled: Boolean = false,
    /** Принудительно сплошной непрозрачный фон (для вкладок без backdrop-блюра контента). */
    solidBackground: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (org.visorlink.app.ui.theme.LocalUiExperiment2612.current) {
        CleanExperimentNavBar(
            selectedTab = selectedTab,
            onTabSelected = onTabSelected,
            diaryEnabled = diaryEnabled,
            discoverEnabled = discoverEnabled,
            musicEnabled = musicEnabled,
            onOpenDiary = onOpenDiary,
            onOpenMusic = onOpenMusic,
            signalEnabled = signalEnabled,
            settingsEnabled = settingsEnabled,
            solidBackground = solidBackground,
            modifier = modifier,
        )
        return
    }

    val tokens = VlTheme.tokens
    if (tokens.isForge) {
        ForgeKeyDock(
            selectedTab = selectedTab,
            onTabSelected = onTabSelected,
            diaryEnabled = diaryEnabled,
            discoverEnabled = discoverEnabled,
            musicEnabled = musicEnabled,
            onOpenDiary = onOpenDiary,
            onOpenMusic = onOpenMusic,
            profileEnabled = profileEnabled,
            signalEnabled = signalEnabled,
            modifier = modifier,
        )
        return
    }

    val cs = MaterialTheme.colorScheme
    val isDark = cs.surface.luminance() < 0.5f
    val barShape: Shape = tokens.shapes.bar

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                start = 24.dp,
                end = 24.dp,
                top = 8.dp,
                bottom = 16.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        NeumorphicLiquidNavBarContent(
            selectedTab = selectedTab,
            onTabSelected = onTabSelected,
            diaryEnabled = diaryEnabled,
            discoverEnabled = discoverEnabled,
            musicEnabled = musicEnabled,
            onOpenDiary = onOpenDiary,
            onOpenMusic = onOpenMusic,
            profileEnabled = profileEnabled,
            signalEnabled = signalEnabled,
            solidBackground = solidBackground,
            barShape = barShape
        )
    }
}

/** Номер вкладки «Профиль» в MainScreen (0 — чаты, 1 — каналы, 2 — дневник, 3 — музыка). */
const val NAV_TAB_PROFILE = 4

/** Вкладка «Сигнал» (флаг `enable_signal_tab`): стрик, шаги, достижения. Слот забирает у профиля. */
const val NAV_TAB_SIGNAL = 5

/** Вкладка «Настройки» (объединяет Профиль и Настройки под флагом `vl_ui_expirement_2612`). */
const val NAV_TAB_SETTINGS = 6

/**
 * Парящий Editorial Glass док с лёгкой глубиной под флагом `vl_ui_expirement_2612`:
 * компактный матовый стеклянный остров (`vlBackdropBlur` + мягкая тень + верхний блик),
 * внутри которого активная вкладка раскрывается в контрастную акцентную пилюлю без желейной болтанки.
 */
@Composable
private fun CleanExperimentNavBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    diaryEnabled: Boolean,
    discoverEnabled: Boolean,
    musicEnabled: Boolean,
    onOpenDiary: () -> Unit,
    onOpenMusic: () -> Unit,
    signalEnabled: Boolean,
    settingsEnabled: Boolean,
    solidBackground: Boolean,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val tokens = VlTheme.tokens
    val haptic = rememberHaptic()
    val useBlur = isVlMatte() && !solidBackground
    val isDark = cs.surface.luminance() < 0.5f

    val chatsLabel = stringResource(R.string.nav_tab_chats)
    val feedLabel = stringResource(R.string.feed_title)
    val musicLabel = stringResource(R.string.nav_tab_music)
    val diaryLabel = stringResource(R.string.diary_title)
    val signalLabel = stringResource(R.string.signal_title)
    val settingsLabel = stringResource(R.string.settings_title)

    val navTabs = remember(
        chatsLabel, feedLabel, musicLabel, diaryLabel, signalLabel, settingsLabel,
        diaryEnabled, discoverEnabled, musicEnabled, signalEnabled, settingsEnabled,
        onOpenDiary, onOpenMusic
    ) {
        buildList {
            add(VlNavTabDef(0, Icons.Outlined.ChatBubbleOutline, Icons.Filled.ChatBubble, chatsLabel) { onTabSelected(0) })
            if (discoverEnabled) {
                add(VlNavTabDef(1, Icons.Outlined.Explore, Icons.Filled.Explore, feedLabel) { onTabSelected(1) })
            }
            if (musicEnabled) {
                add(VlNavTabDef(3, Icons.Default.Audiotrack, Icons.Default.Audiotrack, musicLabel, onOpenMusic))
            }
            if (diaryEnabled) {
                add(VlNavTabDef(2, Icons.Default.Edit, Icons.Default.Edit, diaryLabel, onOpenDiary))
            }
            if (signalEnabled) {
                add(VlNavTabDef(NAV_TAB_SIGNAL, IcSignal, IcSignal, signalLabel) { onTabSelected(NAV_TAB_SIGNAL) })
            }
            if (settingsEnabled) {
                add(VlNavTabDef(NAV_TAB_SETTINGS, Icons.Outlined.Settings, Icons.Filled.Settings, settingsLabel) { onTabSelected(NAV_TAB_SETTINGS) })
            }
        }
    }

    val isM3E = org.visorlink.app.ui.theme.LocalUiExperiment2613.current
    val accentColor = tokens.led?.color ?: cs.primary
    val dockShape = CircleShape

    // ── Вариация 2613: Google Material 3 Expressive + единые поверхности с топбаром и карточками ──
    if (isM3E) {
        val winterActive = org.visorlink.app.ui.theme.LocalWinterThemeActive.current
        val m3eDockBg = if (useBlur) {
            (if (isDark) cs.surfaceContainerHigh else cs.surfaceContainerLowest).copy(
                alpha = if (isDark) 0.80f else 0.90f
            )
        } else {
            if (isDark) cs.surfaceContainerHigh else cs.surfaceContainerLowest
        }
        val m3eDockBorder = remember(isDark, cs, tokens.isForge, accentColor, winterActive) {
            BorderStroke(
                0.75.dp,
                Brush.verticalGradient(
                    when {
                        winterActive -> listOf(
                            Color(0xFFEAF6FF).copy(alpha = if (isDark) 0.30f else 0.92f),
                            Color(0xFFF6E2B3).copy(alpha = if (isDark) 0.16f else 0.28f),
                            cs.outlineVariant.copy(alpha = if (isDark) 0.18f else 0.22f),
                        )
                        tokens.isForge -> listOf(
                            accentColor.copy(alpha = 0.30f),
                            cs.outlineVariant.copy(alpha = if (isDark) 0.22f else 0.26f),
                        )
                        else -> listOf(
                            Color.White.copy(alpha = if (isDark) 0.16f else 0.82f),
                            cs.outlineVariant.copy(alpha = if (isDark) 0.22f else 0.26f),
                        )
                    }
                )
            )
        }
        Box(
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .shadow(
                        elevation = 8.dp,
                        shape = dockShape,
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.28f else 0.10f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.34f else 0.16f)
                    )
                    .clip(dockShape)
                    .then(if (useBlur) Modifier.vlBackdropBlur() else Modifier)
                    .background(m3eDockBg, dockShape)
                    .border(m3eDockBorder, dockShape)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                navTabs.forEach { tab ->
                    val isSelected = tab.tabId == selectedTab
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    // Фирменный M3 Expressive shape-morph при нажатии (капсула -> сквиркл 14dp) + упругое сжатие
                    val cornerRadius by androidx.compose.animation.core.animateDpAsState(
                        targetValue = if (isPressed) 14.dp else 26.dp,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
                        label = "m3e_tab_radius_${tab.tabId}"
                    )
                    val tabPressScale by animateFloatAsState(
                        targetValue = if (isPressed) 0.91f else 1f,
                        animationSpec = if (tokens.reduceMotion) androidx.compose.animation.core.snap() else spring(dampingRatio = 0.58f, stiffness = 460f),
                        label = "m3e_tab_press_${tab.tabId}"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.12f else 1f,
                        animationSpec = spring(dampingRatio = 0.58f, stiffness = 460f),
                        label = "m3e_tab_icon_scale_${tab.tabId}"
                    )
                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) cs.secondaryContainer.copy(alpha = if (isDark) 0.92f else 0.96f) else Color.Transparent,
                        animationSpec = tween(200),
                        label = "m3e_tab_bg_${tab.tabId}"
                    )
                    val itemTint by animateColorAsState(
                        targetValue = if (isSelected) cs.onSecondaryContainer else cs.onSurfaceVariant,
                        animationSpec = tween(200),
                        label = "m3e_tab_fg_${tab.tabId}"
                    )
                    val itemShape = RoundedCornerShape(cornerRadius)

                    Row(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = tabPressScale
                                scaleY = tabPressScale
                            }
                            .clip(itemShape)
                            .background(pillBg, itemShape)
                            .animateContentSize(spring(dampingRatio = 0.72f, stiffness = 440f))
                            .semantics { selected = isSelected }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    if (!isSelected) haptic.perform(HapticType.TAB_SWITCH)
                                    tab.onClick()
                                }
                            )
                            .padding(horizontal = if (isSelected) 18.dp else 13.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.icon,
                            contentDescription = tab.label,
                            tint = itemTint,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
                        )
                        AnimatedVisibility(
                            visible = isSelected,
                            enter = if (tokens.reduceMotion) EnterTransition.None else (expandHorizontally(spring(dampingRatio = 0.74f, stiffness = 440f)) + fadeIn(tween(160))),
                            exit = if (tokens.reduceMotion) ExitTransition.None else (shrinkHorizontally(tween(140)) + fadeOut(tween(100))),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = tab.label,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = itemTint,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    val dockBg = if (useBlur) {
        (if (isDark) cs.surfaceContainerHigh else cs.surfaceContainerLowest).copy(
            alpha = if (isDark) 0.78f else 0.86f
        )
    } else {
        if (isDark) cs.surfaceContainerHigh else cs.surfaceContainerLowest
    }
    val dockBorder = remember(isDark, cs, tokens.isForge, accentColor) {
        BorderStroke(
            1.dp,
            Brush.verticalGradient(
                listOf(
                    if (tokens.isForge) accentColor.copy(alpha = 0.34f)
                    else Color.White.copy(alpha = if (isDark) 0.22f else 0.90f),
                    cs.outlineVariant.copy(alpha = if (isDark) 0.16f else 0.24f),
                    accentColor.copy(alpha = 0.16f)
                )
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .shadow(
                    elevation = 14.dp,
                    shape = dockShape,
                    ambientColor = accentColor.copy(alpha = 0.24f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.22f)
                )
                .clip(dockShape)
                .then(if (useBlur) Modifier.vlBackdropBlur() else Modifier)
                .background(dockBg, dockShape)
                .then(
                    if (useBlur) {
                        Modifier.background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isDark) 0.08f else 0.38f),
                                    Color.Transparent
                                )
                            ),
                            dockShape
                        )
                    } else Modifier
                )
                .border(dockBorder, dockShape)
                .padding(horizontal = 7.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            navTabs.forEach { tab ->
                val isSelected = tab.tabId == selectedTab
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                val pressScale by animateFloatAsState(
                    targetValue = if (isPressed) 0.92f else 1f,
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 560f),
                    label = "eg_tab_scale_${tab.tabId}"
                )
                val pillBg by animateColorAsState(
                    targetValue = if (isSelected) accentColor else Color.Transparent,
                    animationSpec = tween(180),
                    label = "eg_tab_bg_${tab.tabId}"
                )
                val itemTint by animateColorAsState(
                    targetValue = if (isSelected) cs.onPrimary else cs.onSurfaceVariant,
                    animationSpec = tween(180),
                    label = "eg_tab_fg_${tab.tabId}"
                )

                Row(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                        }
                        .then(
                            if (isSelected) Modifier.shadow(
                                elevation = 5.dp,
                                shape = CircleShape,
                                ambientColor = accentColor.copy(alpha = 0.38f),
                                spotColor = accentColor.copy(alpha = 0.30f)
                            ) else Modifier
                        )
                        .clip(CircleShape)
                        .background(pillBg, CircleShape)
                        .animateContentSize(spring(dampingRatio = 0.86f, stiffness = 500f))
                        .semantics { selected = isSelected }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                if (!isSelected) haptic.perform(HapticType.TAB_SWITCH)
                                tab.onClick()
                            }
                        )
                        .padding(horizontal = if (isSelected) 16.dp else 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isSelected) tab.selectedIcon else tab.icon,
                        contentDescription = tab.label,
                        tint = itemTint,
                        modifier = Modifier.size(21.dp)
                    )
                    if (isSelected) {
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = tab.label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = itemTint,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (tokens.isForge) {
                            Spacer(Modifier.width(5.dp))
                            VlLedDot(size = 3.5.dp, color = itemTint)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Описание вкладки для жидкостного бара
 */
private data class VlNavTabDef(
    val tabId: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val label: String,
    val onClick: () -> Unit
)

private data class TabSlotMetrics(
    val leftDp: Float,
    val widthDp: Float
)

private fun getActiveTabWidthDp(label: String): Float {
    val textWidthDp = label.length * 8.0f
    return (24f + 6f + textWidthDp + 28f).coerceAtLeast(84f)
}

private fun calculateTabSlots(
    tabs: List<VlNavTabDef>,
    activeIdx: Int,
    totalWidthDp: Float
): List<TabSlotMetrics> {
    val count = tabs.size
    if (count == 0) return emptyList()

    var widths = tabs.mapIndexed { idx, tab ->
        if (idx == activeIdx) getActiveTabWidthDp(tab.label) else 48f
    }
    // Пять вкладок на узком экране (360dp) не помещаются: сначала ужимаем неактивные до 40dp,
    // потом подпись активной (она обрезается многоточием)
    if (count > 1 && widths.sum() > totalWidthDp) {
        val activeWanted = widths[activeIdx]
        val inactive = ((totalWidthDp - activeWanted) / (count - 1)).coerceIn(40f, 48f)
        val active = activeWanted.coerceAtMost((totalWidthDp - inactive * (count - 1)).coerceAtLeast(48f))
        widths = List(count) { if (it == activeIdx) active else inactive }
    }
    val contentSum = widths.sum()
    val availableSpace = (totalWidthDp - contentSum).coerceAtLeast(0f)

    // При 4 вкладках распределяем свободное пространство между всеми вкладками (N - 1)
    // При 2-3 вкладках центрируем блок вкладок с одинаковыми боковыми полями (N + 1)
    val useEdgeMargins = count < 4
    val gapCount = if (useEdgeMargins) count + 1 else (count - 1).coerceAtLeast(1)
    val gapSize = availableSpace / gapCount

    val slots = ArrayList<TabSlotMetrics>(count)
    var currentLeft = if (useEdgeMargins) gapSize else 0f

    for (w in widths) {
        slots.add(TabSlotMetrics(leftDp = currentLeft, widthDp = w))
        currentLeft += w + gapSize
    }
    return slots
}

/**
 * Неоморфный жидкостный навбар (Liquid Navigation Bar) с физикой бегунка Squash & Stretch.
 * Выполнен в строгом стиле Biolume: 100% сплошной непрозрачный материал, мягкие неоморфные тени.
 */
@Composable
private fun NeumorphicLiquidNavBarContent(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    diaryEnabled: Boolean,
    discoverEnabled: Boolean,
    musicEnabled: Boolean,
    onOpenDiary: () -> Unit,
    onOpenMusic: () -> Unit,
    profileEnabled: Boolean,
    signalEnabled: Boolean,
    solidBackground: Boolean,
    barShape: Shape
) {
    val cs = MaterialTheme.colorScheme
    val tokens = VlTheme.tokens
    val density = LocalDensity.current
    val haptic = rememberHaptic()
    val invertedPill = false

    val chatsLabel = stringResource(R.string.nav_tab_chats)
    val feedLabel = stringResource(R.string.feed_title)
    val musicLabel = stringResource(R.string.nav_tab_music)
    val diaryLabel = stringResource(R.string.diary_title)
    val profileLabel = stringResource(R.string.nav_tab_profile)
    val signalLabel = stringResource(R.string.signal_title)

    val navTabs = remember(chatsLabel, feedLabel, musicLabel, diaryLabel, profileLabel, signalLabel, diaryEnabled, discoverEnabled, musicEnabled, profileEnabled, signalEnabled, onOpenDiary, onOpenMusic) {
        buildList {
            add(
                VlNavTabDef(
                    tabId = 0,
                    icon = Icons.Outlined.ChatBubbleOutline,
                    selectedIcon = Icons.Filled.ChatBubble,
                    label = chatsLabel,
                    onClick = { onTabSelected(0) }
                )
            )
            if (discoverEnabled) {
                add(
                    VlNavTabDef(
                        tabId = 1,
                        icon = Icons.Outlined.Explore,
                        selectedIcon = Icons.Filled.Explore,
                        label = feedLabel,
                        onClick = { onTabSelected(1) }
                    )
                )
            }
            if (musicEnabled) {
                add(
                    VlNavTabDef(
                        tabId = 3,
                        icon = Icons.Default.Audiotrack,
                        selectedIcon = Icons.Default.Audiotrack,
                        label = musicLabel,
                        onClick = onOpenMusic
                    )
                )
            }
            if (diaryEnabled) {
                add(
                    VlNavTabDef(
                        tabId = 2,
                        icon = Icons.Default.Edit,
                        selectedIcon = Icons.Default.Edit,
                        label = diaryLabel,
                        onClick = onOpenDiary
                    )
                )
            }
            if (profileEnabled) {
                add(
                    VlNavTabDef(
                        tabId = NAV_TAB_PROFILE,
                        icon = Icons.Outlined.Badge,
                        selectedIcon = Icons.Filled.Badge,
                        label = profileLabel,
                        onClick = { onTabSelected(NAV_TAB_PROFILE) }
                    )
                )
            }
            if (signalEnabled) {
                add(
                    VlNavTabDef(
                        tabId = NAV_TAB_SIGNAL,
                        icon = IcSignal,
                        selectedIcon = IcSignal,
                        label = signalLabel,
                        onClick = { onTabSelected(NAV_TAB_SIGNAL) }
                    )
                )
            }
        }
    }

    val activeIndex = navTabs.indexOfFirst { it.tabId == selectedTab }.coerceAtLeast(0)
    val pillShape: Shape = tokens.shapes.pill

    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp.toFloat()
    val initialEstimatedWidthDp = remember(screenWidthDp) {
        val horizontalMargin = 48f
        val innerPadding = 16f
        (screenWidthDp - horizontalMargin - innerPadding).coerceAtLeast(100f)
    }
    val initialEstimatedWidthPx = with(density) { initialEstimatedWidthDp.dp.toPx() }

    var totalWidthPx by remember { mutableFloatStateOf(initialEstimatedWidthPx) }

    val initialSlot = remember(navTabs, activeIndex, initialEstimatedWidthDp) {
        calculateTabSlots(navTabs, activeIndex, initialEstimatedWidthDp).getOrNull(activeIndex)
    }
    val initialLeftPx = with(density) { (initialSlot?.leftDp ?: 0f).dp.toPx() }
    val initialWidthPx = with(density) { (initialSlot?.widthDp ?: 48f).dp.toPx() }

    // Forge v2: бегунок едет ровно, без пружины и растяжения
    val glitch = VlTheme.tokens.glitchMotion
    val runnerLeft = remember { Animatable(initialLeftPx) }
    val runnerWidth = remember { Animatable(initialWidthPx) }
    val stretchAnim = remember { Animatable(0f) }
    var prevActiveIndex by remember { mutableIntStateOf(activeIndex) }

    val totalWidthDp = with(density) { totalWidthPx.toDp().value }
    val tabSlots = remember(navTabs, activeIndex, totalWidthDp) {
        calculateTabSlots(navTabs, activeIndex, totalWidthDp)
    }

    val activeSlot = tabSlots.getOrNull(activeIndex)

    LaunchedEffect(activeSlot) {
        if (activeSlot != null) {
            val targetLeft = with(density) { activeSlot.leftDp.dp.toPx() }
            val targetWidth = with(density) { activeSlot.widthDp.dp.toPx() }
            launch {
                runnerLeft.animateTo(
                    targetLeft,
                    navSpring(glitch)
                )
            }
            launch {
                runnerWidth.animateTo(
                    targetWidth,
                    navSpring(glitch)
                )
            }
        }
    }

    LaunchedEffect(activeIndex) {
        if (prevActiveIndex != activeIndex) {
            val diff = activeIndex - prevActiveIndex
            prevActiveIndex = activeIndex
            val dir = if (diff > 0) 1f else -1f
            if (!glitch) launch {
                stretchAnim.animateTo(dir * 0.16f, tween(80, easing = FastOutSlowInEasing))
                stretchAnim.animateTo(0f, spring(dampingRatio = 0.60f, stiffness = 320f))
            }
        }
    }

    // Матовый навбар: backdrop-блюр контента под панелью + полупрозрачный тон; без блюра — сплошной фон
    val useBlur = isVlMatte() && !solidBackground
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .vlInset(tokens.structure, barShape)
            .clip(barShape)
            .then(if (useBlur) Modifier.vlBackdropBlur() else Modifier)
            .background(
                if (useBlur) cs.surfaceContainerLow.copy(alpha = if (tokens.isDark) 0.75f else 0.85f)
                else cs.surfaceContainerLow
            )
            .vlHairline(cs.outlineVariant.copy(alpha = 0.5f), barShape)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .onGloballyPositioned { coords ->
                // Модификатор стоит после padding — размер уже внутренний. Раньше
                // отсюда ещё раз вычитались 16dp, ширина занижалась, и вкладки
                // вместе с бегунком съезжали влево (справа пустело ~16dp)
                totalWidthPx = coords.size.width.toFloat()
            }
    ) {
        // Динамический жидкостный неоморфный бегунок с адаптивным размером
        if (totalWidthPx > 10f) {
            val runnerLeftDp = with(density) { runnerLeft.value.toDp() }
            val runnerWidthDp = with(density) { runnerWidth.value.toDp().coerceAtLeast(40.dp) }

            Box(
                modifier = Modifier
                    .offset(x = runnerLeftDp)
                    .width(runnerWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        // Читаем в фазе рисования: растяжение не вызывает рекомпозицию каждый кадр
                        val stretch = abs(stretchAnim.value)
                        this.scaleX = 1f + stretch * 0.18f
                        this.scaleY = 1f - stretch * 0.12f
                        this.clip = false
                        // Расширяем offscreen-буфер слоя, чтобы рельефные тени vlRaised не резались при растяжении
                        this.outsets = LayerOutsets(12.dp, 12.dp, 12.dp, 12.dp)
                    }
                    .then(if (invertedPill) Modifier else Modifier.vlRaised(tokens.structure, pillShape))
                    .clip(pillShape)
                    // Жёсткий блок: выбранная вкладка — сплошной инвертированный блок
                    .background(if (invertedPill) cs.primary else cs.surfaceContainerHighest)
                    .then(if (invertedPill) Modifier else Modifier.vlHairline(cs.outlineVariant, pillShape))
            )
        }

        // Вкладки с контентно-адаптивными слотами
        navTabs.forEachIndexed { index, tab ->
            val slot = tabSlots.getOrNull(index) ?: TabSlotMetrics(0f, 48f)
            val isSelected = index == activeIndex

            val animLeftDp by animateFloatAsState(
                targetValue = slot.leftDp,
                animationSpec = navSpring(glitch),
                label = "liquid_tab_left_$index"
            )
            val animWidthDp by animateFloatAsState(
                targetValue = slot.widthDp,
                animationSpec = navSpring(glitch),
                label = "liquid_tab_width_$index"
            )

            val contentColor by animateColorAsState(
                targetValue = if (isSelected) (if (invertedPill) cs.onPrimary else cs.primary) else cs.onSurfaceVariant,
                animationSpec = navBouncy(glitch),
                label = "liquid_tab_content_color_$index"
            )

            Box(
                modifier = Modifier
                    .offset(x = animLeftDp.dp)
                    .width(animWidthDp.dp)
                    .fillMaxHeight()
                    .clip(pillShape)
                    .semantics { selected = isSelected }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Tab,
                        onClick = {
                            if (!isSelected) haptic.perform(HapticType.TAB_SWITCH)
                            tab.onClick()
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 1.12f else 1.0f,
                        animationSpec = navBouncy(glitch),
                        label = "liquid_icon_scale_$index"
                    )

                    Icon(
                        imageVector = if (isSelected) tab.selectedIcon else tab.icon,
                        contentDescription = tab.label,
                        tint = contentColor,
                        modifier = Modifier
                            .size(24.dp)
                            .scale(scale)
                    )

                    AnimatedVisibility(
                        visible = isSelected,
                        enter = fadeIn(tween(140, delayMillis = 30)) + expandHorizontally(
                            navBouncy(glitch, Spring.StiffnessMediumLow)
                        ),
                        exit = fadeOut(tween(80)) + shrinkHorizontally(tween(90))
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = contentColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (tokens.isForge) {
                                Spacer(modifier = Modifier.width(4.dp))
                                org.visorlink.app.ui.components.led.VlLedDot(size = 4.dp, color = contentColor)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Пункт навигации: горизонтальная расширяющаяся pill-капсула со скейлом иконки и анимацией текста.
 */
@Composable
fun VlTabItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    selectedIcon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val tokens = VlTheme.tokens
    val isDark = cs.surface.luminance() < 0.5f

    val interactionSource = remember { MutableInteractionSource() }
    val haptic = rememberHaptic()

    // Selection pill color
    val pillColor by animateColorAsState(
        targetValue = if (selected) {
            if (isDark) cs.primary.copy(alpha = 0.20f)
            else cs.primary.copy(alpha = 0.14f)
        } else {
            Color.Transparent
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "tab_pill_color"
    )

    val contentColor by animateColorAsState(
        targetValue = if (selected) cs.primary else cs.onSurfaceVariant,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "tab_content_color"
    )

    val pillShape: Shape = tokens.shapes.pill

    val selectionProgress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "tab_selection_progress"
    )

    val pillModifier = if (tokens.isBiolume) {
        val maxAlpha1 = if (isDark) 0.16f else 0.12f
        val maxAlpha2 = if (isDark) 0.08f else 0.05f
        val borderAlpha = if (isDark) 0.18f else 0.15f

        val pillGradient = Brush.horizontalGradient(
            listOf(
                cs.primary.copy(alpha = maxAlpha1 * selectionProgress),
                cs.primary.copy(alpha = maxAlpha2 * selectionProgress)
            )
        )
        val pillBorder = if (selectionProgress > 0.02f) {
            BorderStroke(
                1.dp,
                cs.primary.copy(alpha = borderAlpha * selectionProgress)
            )
        } else null

        Modifier
            .clip(pillShape)
            .background(pillGradient)
            .then(
                if (pillBorder != null) Modifier.border(pillBorder, pillShape)
                else Modifier
            )
    } else {
        Modifier
            .clip(pillShape)
            .background(pillColor)
    }

    Box(
        modifier = modifier
            .then(pillModifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (!selected) haptic.perform(HapticType.TAB_SWITCH)
                    onClick()
                }
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            val scale by animateFloatAsState(
                targetValue = if (selected) 1.15f else 1.0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "icon_scale"
            )

            Icon(
                imageVector = if (selected) selectedIcon else icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier
                    .size(24.dp)
                    .scale(scale)
            )

            AnimatedVisibility(
                visible = selected,
                enter = fadeIn(tween(150)) + expandHorizontally(
                    spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
                exit = fadeOut(tween(100)) + shrinkHorizontally(tween(120))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = contentColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** Пружина бегунка; в Forge v2 — ровный переход терминала. */
private fun <T> navSpring(glitch: Boolean): androidx.compose.animation.core.FiniteAnimationSpec<T> =
    if (glitch) TerminalMotion.tween(260) else spring(dampingRatio = 0.72f, stiffness = 320f)

/** Упругий акцент выбранной вкладки; в Forge v2 — без отскока. */
private fun <T> navBouncy(glitch: Boolean, stiffness: Float = Spring.StiffnessLow): androidx.compose.animation.core.FiniteAnimationSpec<T> =
    if (glitch) TerminalMotion.tween(200)
    else spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = stiffness)

/**
 * Нижняя панель Forge: стеклянный док с приборными клавишами.
 * Неактивные — приподнятые клавиши, активная утоплена, над её иконкой горит светодиод режима.
 */
@Composable
private fun ForgeKeyDock(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    diaryEnabled: Boolean,
    discoverEnabled: Boolean,
    musicEnabled: Boolean,
    onOpenDiary: () -> Unit,
    onOpenMusic: () -> Unit,
    profileEnabled: Boolean,
    signalEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val tokens = VlTheme.tokens
    val shape = tokens.shapes.bar
    val haptic = rememberHaptic()

    val chatsLabel = stringResource(R.string.nav_tab_chats)
    val feedLabel = stringResource(R.string.feed_title)
    val musicLabel = stringResource(R.string.nav_tab_music)
    val diaryLabel = stringResource(R.string.diary_title)
    val profileLabel = stringResource(R.string.nav_tab_profile)
    val signalLabel = stringResource(R.string.signal_title)

    val navTabs = remember(chatsLabel, feedLabel, musicLabel, diaryLabel, profileLabel, signalLabel, diaryEnabled, discoverEnabled, musicEnabled, profileEnabled, signalEnabled, onOpenDiary, onOpenMusic) {
        buildList {
            add(VlNavTabDef(0, Icons.Outlined.ChatBubbleOutline, Icons.Filled.ChatBubble, chatsLabel) { onTabSelected(0) })
            if (discoverEnabled) {
                add(VlNavTabDef(1, Icons.Outlined.Explore, Icons.Filled.Explore, feedLabel) { onTabSelected(1) })
            }
            if (musicEnabled) {
                add(VlNavTabDef(3, Icons.Default.Audiotrack, Icons.Default.Audiotrack, musicLabel, onOpenMusic))
            }
            if (diaryEnabled) {
                add(VlNavTabDef(2, Icons.Default.Edit, Icons.Default.Edit, diaryLabel, onOpenDiary))
            }
            if (profileEnabled) {
                add(VlNavTabDef(NAV_TAB_PROFILE, Icons.Outlined.Badge, Icons.Filled.Badge, profileLabel) { onTabSelected(NAV_TAB_PROFILE) })
            }
            if (signalEnabled) {
                add(VlNavTabDef(NAV_TAB_SIGNAL, IcSignal, IcSignal, signalLabel) { onTabSelected(NAV_TAB_SIGNAL) })
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .vlRaised(tokens.structure, shape)
                .clip(shape)
                // Матовое стекло: блюр контента под доком + полупрозрачный keycap
                .vlBackdropBlur()
                .vlKeycapBackground(
                    tokens.structure,
                    cs.surfaceContainerLow.copy(alpha = if (isVlMatte()) 0.72f else 1f),
                    shape,
                    VlDepth.Raised,
                )
                .vlHairline(cs.outlineVariant, shape)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                navTabs.forEach { tab ->
                    val isSelected = tab.tabId == selectedTab
                    ForgeNavKey(
                        tab = tab,
                        selected = isSelected,
                        onClick = {
                            if (!isSelected) {
                                haptic.perform(HapticType.SELECTION)
                            }
                            tab.onClick()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ForgeNavKey(
    tab: VlNavTabDef,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = VlTheme.tokens
    val cs = MaterialTheme.colorScheme
    val led = tokens.led
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isDown = selected || isPressed

    val fill = if (selected) {
        if (tokens.isDark) (led?.screen ?: cs.surfaceContainerLowest) else cs.surfaceContainerHigh
    } else {
        cs.surfaceContainerHigh
    }
    val targetIconColor = if (selected) {
        if (tokens.isDark) (led?.color ?: cs.primary) else cs.onSurface
    } else {
        cs.onSurfaceVariant
    }
    val iconColor by animateColorAsState(
        targetValue = targetIconColor,
        animationSpec = tween(durationMillis = 220),
        label = "forgenavkey_icon_color"
    )

    val keyShape = tokens.shapes.button
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
        label = "forgenavkey_scale"
    )
    val ledScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 400f),
        label = "forgenavkey_led_scale"
    )

    Box(
        modifier = Modifier
            .scale(scale)
            .size(width = 56.dp, height = 52.dp)
            .then(
                if (isDown) Modifier.vlInset(tokens.structure, keyShape)
                else Modifier.vlRaised(tokens.structure, keyShape)
            )
            .clip(keyShape)
            .vlKeycapBackground(tokens.structure, fill, keyShape, depth = if (isDown) VlDepth.Inset else VlDepth.Raised)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        // Иконка клавиши центрирована; при выборе смещается на 5dp вниз
        Icon(
            imageVector = if (selected) tab.selectedIcon else tab.icon,
            contentDescription = tab.label,
            tint = iconColor,
            modifier = Modifier
                .padding(top = if (selected) 5.dp else 0.dp)
                .size(22.dp)
        )

        // Светодиод сверху по центру (top = 7dp, size = 4dp)
        if (ledScale > 0.01f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 7.dp)
                    .scale(ledScale)
            ) {
                VlLedDot(color = led?.color ?: cs.primary, size = 4.dp)
            }
        }
    }
}
