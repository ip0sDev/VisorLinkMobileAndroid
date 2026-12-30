package org.visorlink.app.ui.components.mediapicker

import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.visorlink.app.data.model.MediaType
import org.visorlink.app.data.model.SelectedMediaItem
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.ui.theme.vlHairline
import org.visorlink.app.ui.theme.vlRaised
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import org.visorlink.app.R
import org.visorlink.app.ui.components.VlButton
import org.visorlink.app.ui.components.VlCard

/**
 * Вкладки медиа-пикера.
 */
enum class MediaPickerTab(
    val title: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    ALL("Все", Icons.Outlined.Collections, Icons.Filled.Collections),
    CAMERA("Камера", Icons.Outlined.PhotoCamera, Icons.Filled.PhotoCamera),
    PHOTOS("Фото", Icons.Outlined.Image, Icons.Filled.Image),
    VIDEOS("Видео", Icons.Outlined.Videocam, Icons.Filled.Videocam)
}

/**
 * Компактный медиа-пикер в стиле Telegram и Biolume.
 * По умолчанию открывается на высоту клавиатуры (~половина экрана) со всеми видимыми кнопками и табами,
 * и поддерживает свайп наверх / кнопку развертывания для полноэкранного режима.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VlMediaPickerSheet(
    maxSelection: Int = 10,
    onDismiss: () -> Unit,
    onOpenAudioPicker: () -> Unit,
    onOpenEditor: (Uri) -> Unit,
    onMediaSelected: (List<SelectedMediaItem>) -> Unit,
    onPhotoTaken: (Uri) -> Unit,
    onVideoRecorded: (Uri) -> Unit,
    /** «ID-карта на обмен» — только в ЛС и группах, не с ботом. */
    onOpenIdTrade: (() -> Unit)? = null,
    /** «Подарок» — только в прямом диалоге, не с ботом. */
    onOpenGiftPicker: (() -> Unit)? = null,
    viewModel: MediaPickerViewModel = koinViewModel()
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    var currentTab by remember { mutableStateOf(MediaPickerTab.ALL) }
    var isExpanded by remember { mutableStateOf(false) }

    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val compactHeight = remember(screenHeight) { minOf(480.dp, screenHeight * 0.65f) }
    val expandedHeight = (screenHeight - statusBarTop - navBarBottom - 20.dp).coerceAtLeast(compactHeight)

    val targetHeight = if (isExpanded) expandedHeight else compactHeight
    val animatedHeight by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "mediaPickerSheetHeight"
    )

    val mediaItems by viewModel.mediaItems.collectAsStateWithLifecycle()
    val selectedItems by viewModel.selectedItems.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

    val gridState = rememberLazyGridState()
    val tokens = VlTheme.tokens
    val cs = MaterialTheme.colorScheme

    // Автоматическое разворачивание при переходе на камеру
    LaunchedEffect(currentTab) {
        if (currentTab == MediaPickerTab.CAMERA) {
            isExpanded = true
        }
    }

    // Жест свайпа вверх/вниз для ручки перетаскивания и заголовка
    val dragModifier = Modifier.pointerInput(isExpanded) {
        detectVerticalDragGestures { _, dragAmount ->
            if (dragAmount < -15f && !isExpanded) {
                isExpanded = true
            } else if (dragAmount > 15f && isExpanded) {
                isExpanded = false
            } else if (dragAmount > 30f && !isExpanded) {
                coroutineScope.launch {
                    sheetState.hide()
                    onDismiss()
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        // Отключаем перехват вертикальных жестов всей шторкой, чтобы не мешать
        // скроллу встроенного Embedded Photo Picker (ручка сверху продолжает свайпаться через dragModifier).
        sheetGesturesEnabled = false,
        shape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)),
        containerColor = cs.surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(dragModifier)
                    .padding(top = 10.dp, bottom = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(VlTheme.tokens.shapes.adapt(CircleShape))
                        .background(cs.outlineVariant.copy(alpha = 0.5f))
                )
            }
        },
        contentWindowInsets = { WindowInsets(0) },
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        VlMediaPickerViewContent(
            viewModel = viewModel,
            maxSelection = maxSelection,
            isExpanded = isExpanded,
            onToggleExpand = { isExpanded = !isExpanded },
            onClose = onDismiss,
            onOpenAudioPicker = onOpenAudioPicker,
            onOpenEditor = onOpenEditor,
            onMediaSelected = onMediaSelected,
            onPhotoTaken = onPhotoTaken,
            onVideoRecorded = onVideoRecorded,
            onOpenIdTrade = onOpenIdTrade,
            onOpenGiftPicker = onOpenGiftPicker,
            modifier = Modifier
                .fillMaxWidth()
                .height(animatedHeight)
                .navigationBarsPadding()
        )
    }
}

/**
 * Внутреннее содержимое медиа-пикера (галерея, вкладки, камера, кнопки отправки).
 * Переиспользуется как в модальной шторке, так и в жидкостной панели чата.
 */
@Composable
fun VlMediaPickerViewContent(
    viewModel: MediaPickerViewModel = koinViewModel(),
    maxSelection: Int = 10,
    isExpanded: Boolean = false,
    onToggleExpand: (() -> Unit)? = null,
    onClose: () -> Unit,
    onOpenAudioPicker: () -> Unit,
    onOpenEditor: (Uri) -> Unit,
    onMediaSelected: (List<SelectedMediaItem>) -> Unit,
    onPhotoTaken: (Uri) -> Unit,
    onVideoRecorded: (Uri) -> Unit,
    onOpenIdTrade: (() -> Unit)? = null,
    onOpenGiftPicker: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // Встроенный M3E-пикер со встроенным Embedded Photo Picker
    var localExpanded by remember { mutableStateOf(isExpanded) }
    val effectiveExpanded = if (onToggleExpand != null) isExpanded else localExpanded
    val handleToggleExpand = {
        if (onToggleExpand != null) onToggleExpand() else localExpanded = !localExpanded
    }
    M3eMediaPickerContent(
        maxSelection = maxSelection,
        isExpanded = effectiveExpanded,
        onToggleExpand = handleToggleExpand,
        onClose = onClose,
        onOpenAudioPicker = onOpenAudioPicker,
        onOpenEditor = onOpenEditor,
        onMediaSelected = onMediaSelected,
        onOpenIdTrade = onOpenIdTrade,
        onOpenGiftPicker = onOpenGiftPicker,
        modifier = modifier,
    )
}

/**
 * Верхняя компактная панель заголовка и быстрых действий.
 */
@Composable
private fun MediaPickerTopBar(
    currentTab: MediaPickerTab,
    selectedCount: Int,
    maxSelection: Int,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onClose: () -> Unit,
    onOpenAudio: () -> Unit,
    onClearSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Кнопка закрытия (стрелка вниз в стиле Telegram)
        IconButton(
            onClick = onClose,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "Закрыть",
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }

        // Центральный заголовок или счетчик выбора
        if (selectedCount > 0 && currentTab != MediaPickerTab.CAMERA) {
            val tokens = VlTheme.tokens
            val pillShape = VlTheme.tokens.shapes.adapt(CircleShape)
            Box(
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .then(
                        if (tokens.structure.enabled) Modifier.vlRaised(tokens.structure, pillShape)
                        else Modifier
                    )
                    .clip(pillShape)
                    .background(
                        if (tokens.isBiolume) cs.primary.copy(alpha = 0.18f) else cs.primaryContainer,
                        pillShape
                    )
                    .then(
                        if (tokens.structure.enabled) Modifier.vlHairline(cs.primary.copy(alpha = 0.40f), pillShape)
                        else Modifier
                    )
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "Выбрано: $selectedCount/$maxSelection",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.primary
                )
            }
        } else {
            Text(
                text = currentTab.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface
            )
        }

        // Правые действия: кнопка Сбросить или быстрый выбор Аудио, плюс кнопка развертывания
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selectedCount > 0 && currentTab != MediaPickerTab.CAMERA) {
                TextButton(onClick = onClearSelection) {
                    Text(
                        text = "Сбросить",
                        color = cs.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                IconButton(
                    onClick = onOpenAudio,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Audiotrack,
                        contentDescription = "Выбрать аудио",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Кнопка переключения полного экрана / компактного режима
            IconButton(
                onClick = onToggleExpand,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Default.CloseFullscreen else Icons.Default.OpenInFull,
                    contentDescription = if (isExpanded) "Свернуть" else "Развернуть",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Плавающая нижняя панель переключения вкладок в неоморфном стиле Biolume.
 */
@Composable
private fun MediaPickerBottomNavBar(
    currentTab: MediaPickerTab,
    onTabSelected: (MediaPickerTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val tokens = VlTheme.tokens
    val uiExperiment = true
    val isM3E = true
    val barShape: Shape = if (uiExperiment) CircleShape else VlTheme.tokens.shapes.adapt(RoundedCornerShape(32.dp))
    val tabs = MediaPickerTab.values()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (uiExperiment) 52.dp else 54.dp)
                .then(
                    if (!uiExperiment && tokens.structure.enabled) Modifier.vlRaised(tokens.structure, barShape)
                    else Modifier
                )
                .clip(barShape)
                .background(
                    when {
                        uiExperiment && isM3E -> cs.surfaceContainerHigh
                        uiExperiment -> cs.surfaceContainerLow
                        tokens.structure.enabled -> cs.surfaceContainer
                        else -> cs.surfaceContainerLow
                    },
                    barShape
                )
                .then(
                    when {
                        uiExperiment -> Modifier.border(0.75.dp, cs.outlineVariant.copy(alpha = 0.22f), barShape)
                        tokens.structure.enabled -> Modifier.vlHairline(cs.outlineVariant.copy(alpha = 0.5f), barShape)
                        else -> Modifier
                    }
                )
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val isSelected = tab == currentTab
                BiolumeTabItem(
                    tab = tab,
                    selected = isSelected,
                    onClick = { onTabSelected(tab) }
                )
            }
        }
    }
}

/**
 * Пункт навигации с мягкой овальной пилюлей и пружинной анимацией.
 */
@Composable
private fun BiolumeTabItem(
    tab: MediaPickerTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val tokens = VlTheme.tokens
    val isDark = cs.surface.luminance() < 0.5f
    val uiExperiment = true
    val isM3E = true
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pillColor by animateColorAsState(
        targetValue = when {
            selected && isM3E -> cs.secondaryContainer
            selected && isDark -> cs.primary.copy(alpha = 0.20f)
            selected -> cs.primary.copy(alpha = 0.14f)
            else -> Color.Transparent
        },
        animationSpec = spring(
            dampingRatio = if (uiExperiment) 0.72f else Spring.DampingRatioMediumBouncy,
            stiffness = if (uiExperiment) 480f else Spring.StiffnessLow
        ),
        label = "tab_pill_color"
    )

    val contentColor by animateColorAsState(
        targetValue = when {
            selected && isM3E -> cs.onSecondaryContainer
            selected -> cs.primary
            else -> cs.onSurfaceVariant.copy(alpha = 0.75f)
        },
        animationSpec = spring(
            dampingRatio = if (uiExperiment) 0.72f else Spring.DampingRatioMediumBouncy,
            stiffness = if (uiExperiment) 480f else Spring.StiffnessLow
        ),
        label = "tab_content_color"
    )

    val scale by animateFloatAsState(
        targetValue = if (selected) (if (uiExperiment) 1.06f else 1.12f) else 1.0f,
        animationSpec = spring(
            dampingRatio = if (uiExperiment) 0.72f else Spring.DampingRatioMediumBouncy,
            stiffness = if (uiExperiment) 480f else Spring.StiffnessLow
        ),
        label = "tab_scale"
    )

    val m3eCorner by animateDpAsState(
        targetValue = if (isPressed) 12.dp else 22.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "media_picker_tab_corner",
    )
    val pillShape = if (uiExperiment) RoundedCornerShape(m3eCorner) else VlTheme.tokens.shapes.adapt(CircleShape)
    Box(
        modifier = modifier
            .then(
                if (!uiExperiment && selected && tokens.structure.enabled) Modifier.vlRaised(tokens.structure, pillShape)
                else Modifier
            )
            .clip(pillShape)
            .background(pillColor, pillShape)
            .then(
                if (!uiExperiment && selected && tokens.structure.enabled) Modifier.vlHairline(cs.primary.copy(alpha = 0.40f), pillShape)
                else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (selected) tab.selectedIcon else tab.icon,
                contentDescription = tab.title,
                tint = contentColor,
                modifier = Modifier
                    .size(20.dp)
                    .scale(scale)
            )

            AnimatedVisibility(
                visible = selected,
                enter = fadeIn() + expandHorizontally(),
                exit = fadeOut() + shrinkHorizontally()
            ) {
                Text(
                    text = tab.title,
                    color = contentColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

/** Пункт вложений «ID-карта на обмен»: открывает выбор скина, который выставляется в чат. */
@Composable
private fun IdTradeAttachRow(onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val uiExperiment = true
    val isM3E = true
    if (uiExperiment) {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val corner by animateDpAsState(
            targetValue = if (isPressed) 12.dp else if (isM3E) 22.dp else 18.dp,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
            label = "id_trade_row_corner",
        )
        val shape = RoundedCornerShape(corner)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(if (isM3E) cs.surfaceContainerLow else cs.surfaceContainerLow, shape)
                .border(0.75.dp, cs.outlineVariant.copy(alpha = 0.18f), shape)
                .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(if (isM3E) CircleShape else RoundedCornerShape(12.dp))
                    .background(if (isM3E) cs.secondaryContainer else cs.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.SwapHoriz,
                    contentDescription = null,
                    tint = if (isM3E) cs.onSecondaryContainer else cs.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = stringResource(R.string.idskin_attach),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface,
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = cs.onSurfaceVariant.copy(alpha = 0.6f))
        }
        return
    }
    VlCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            org.visorlink.app.ui.components.VlIconTray(icon = Icons.Default.SwapHoriz, iconColor = cs.primary)
            Text(
                text = stringResource(R.string.idskin_attach),
                style = MaterialTheme.typography.titleSmall,
                color = cs.onSurface,
                modifier = Modifier.weight(1f)
            )
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = cs.onSurfaceVariant)
        }
    }
}

/** Пункт вложений «Подарок»: открывает шторку выбора подарка (PRO, открытка, ID-карта). */
@Composable
private fun GiftAttachRow(onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val uiExperiment = true
    val isM3E = true
    if (uiExperiment) {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val corner by animateDpAsState(
            targetValue = if (isPressed) 12.dp else if (isM3E) 22.dp else 18.dp,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
            label = "gift_row_corner",
        )
        val shape = RoundedCornerShape(corner)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(cs.surfaceContainerLow, shape)
                .border(0.75.dp, cs.outlineVariant.copy(alpha = 0.18f), shape)
                .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(if (isM3E) CircleShape else RoundedCornerShape(12.dp))
                    .background(if (isM3E) cs.tertiaryContainer else cs.tertiary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.CardGiftcard,
                    contentDescription = null,
                    tint = if (isM3E) cs.onTertiaryContainer else cs.tertiary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = stringResource(R.string.gift_attach),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface,
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = cs.onSurfaceVariant.copy(alpha = 0.6f))
        }
        return
    }
    VlCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("🎁", fontSize = 24.sp)
            Text(
                text = stringResource(R.string.gift_attach),
                style = MaterialTheme.typography.titleSmall,
                color = cs.onSurface,
                modifier = Modifier.weight(1f)
            )
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = cs.onSurfaceVariant)
        }
    }
}
