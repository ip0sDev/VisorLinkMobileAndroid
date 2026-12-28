package org.visorlink.app.ui.components.chat

import android.net.Uri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionState
import org.koin.compose.viewmodel.koinViewModel
import org.visorlink.app.R
import org.visorlink.app.data.model.SelectedMediaItem
import org.visorlink.app.data.model.StickerItem
import org.visorlink.app.ui.components.liquidJelly
import org.visorlink.app.ui.components.isVlMatte
import org.visorlink.app.ui.components.vlBackdropBlur
import org.visorlink.app.ui.components.mediapicker.VlMediaPickerViewContent
import org.visorlink.app.ui.components.rememberLiquidJellyState
import org.visorlink.app.ui.screens.chat.ChatUiState
import org.visorlink.app.ui.screens.stickers.StickerPackViewModel
import org.visorlink.app.ui.components.stickers.StickerPickerContent
import org.visorlink.app.ui.theme.VlDepth
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.ui.theme.vlHairline
import org.visorlink.app.ui.theme.vlKeycapBackground
import org.visorlink.app.ui.theme.vlRaised
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic

/**
 * Режим жидкостной нижней панели в чате:
 * - INPUT: компактная строка ввода текста, аудио и вложений
 * - STICKERS: органично выросшая панель выбора стикеров
 * - MEDIA: выросшая медиа-галерея для прикрепления фото и видео
 */
enum class LiquidBottomBarMode {
    INPUT,
    STICKERS,
    MEDIA
}

/**
 * Неоморфная нижняя панель чата с жидкостным морфингом (Liquid Morphing) в стиле Biolume.
 * Превращает компактную строку ввода в полноценное поле стикеров или медиа-галерею
 * с эффектом желейного вытягивания и возврата.
 */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun LiquidMorphingChatBottomBar(
    uiState: ChatUiState,
    inputText: String,
    canSendMessage: Boolean,
    canSendMedia: Boolean,
    hapticEnabled: Boolean,
    showStickerSheet: Boolean,
    showMediaPicker: Boolean,
    audioPermission: PermissionState,
    focusRequester: FocusRequester,
    onInputChange: (String) -> Unit,
    onAttach: () -> Unit,
    onStickerClick: () -> Unit,
    onCloseStickers: () -> Unit,
    onCloseMediaPicker: () -> Unit,
    onSend: () -> Unit,
    onStartRecord: () -> Unit,
    onRequestAudioPerm: () -> Unit,
    onCancelRecord: () -> Unit,
    onSendRecord: () -> Unit,
    onClearReply: () -> Unit,
    onCancelEdit: () -> Unit,
    onJoinChannel: () -> Unit,
    onStickerSelected: (packId: String, sticker: StickerItem) -> Unit,
    onOpenAudioPicker: () -> Unit,
    onOpenEditor: (Uri) -> Unit,
    onMediaSelected: (List<SelectedMediaItem>) -> Unit,
    onPhotoTaken: (Uri) -> Unit,
    onVideoRecorded: (Uri) -> Unit,
    onOpenIdTrade: (() -> Unit)? = null,
    onOpenGiftPicker: (() -> Unit)? = null,
    onSchedule: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = VlTheme.tokens
    val cs = MaterialTheme.colorScheme
    val haptic = rememberHaptic()

    val currentMode = when {
        showStickerSheet -> LiquidBottomBarMode.STICKERS
        showMediaPicker -> LiquidBottomBarMode.MEDIA
        else -> LiquidBottomBarMode.INPUT
    }
    val isExpanded = currentMode != LiquidBottomBarMode.INPUT

    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val compactMediaHeight = remember(screenHeight) { minOf(480.dp, screenHeight * 0.65f) }
    var isMediaExpanded by remember { mutableStateOf(false) }

    // При закрытии медиа-панели сбрасываем полноэкранное состояние
    LaunchedEffect(showMediaPicker) {
        if (!showMediaPicker) isMediaExpanded = false
    }

    val mediaTargetHeight by animateDpAsState(
        targetValue = if (isMediaExpanded) {
            (screenHeight - statusBarTop - navBarBottom - 8.dp).coerceAtLeast(compactMediaHeight)
        } else {
            compactMediaHeight
        },
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "liquid_media_height"
    )

    val cornerRadius by animateDpAsState(
        targetValue = if (isExpanded) 28.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = 0.75f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "liquid_panel_corners"
    )

    val panelJelly = rememberLiquidJellyState(softness = 0.08f, damping = 0.70f, stiffness = 300f)

    // Импульс только на смене режима: на входе в чат строка ввода не должна «вздрагивать»
    var previousMode by remember { mutableStateOf(currentMode) }
    LaunchedEffect(currentMode) {
        if (previousMode == currentMode) return@LaunchedEffect
        previousMode = currentMode
        if (currentMode != LiquidBottomBarMode.INPUT) {
            panelJelly.pulse(0.10f)
        } else {
            panelJelly.pulse(-0.06f)
        }
    }

    // Перехват системной кнопки "Назад" для плавного схлопывания панели
    BackHandler(enabled = isExpanded) {
        if (showStickerSheet) onCloseStickers()
        if (showMediaPicker) onCloseMediaPicker()
    }

    val panelShape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius))
    // Чистая поверхность по дизайн-системе: cs.surface во всех темах является целевым цветом
    // поверхностей (белый фарфор в светлой теме, глубокий графит в тёмной) без грязного серого тона Monet
    val panelColor = cs.surface

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { clip = false }
            .liquidJelly(panelJelly, transformOrigin = TransformOrigin(0.5f, 1f))
            .then(
                if (isExpanded) {
                    Modifier
                        .then(
                            if (tokens.structure.enabled) Modifier.vlRaised(tokens.structure, panelShape)
                            else Modifier
                        )
                        .clip(panelShape)
                        .vlKeycapBackground(tokens.structure, panelColor, panelShape, VlDepth.Raised)
                        .vlHairline(cs.outlineVariant.copy(alpha = if (tokens.isDark) 0.25f else 0.35f), panelShape)
                } else Modifier
            )
    ) {
        AnimatedContent(
            targetState = currentMode,
            modifier = Modifier.graphicsLayer { clip = false },
            transitionSpec = {
                val springSpec = spring<IntSize>(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow
                )
                if (targetState != LiquidBottomBarMode.INPUT) {
                    // Плавное вырастание панели вверх с органичным появлением
                    (slideInVertically(
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 300f),
                        initialOffsetY = { it / 4 }
                    ) + fadeIn(tween(160, delayMillis = 40)))
                        .togetherWith(fadeOut(tween(80)))
                        .using(SizeTransform(clip = false) { _, _ -> springSpec })
                } else {
                    // Плавное схлопывание обратно в строку ввода
                    (fadeIn(tween(140, delayMillis = 40)))
                        .togetherWith(slideOutVertically(
                            animationSpec = spring(dampingRatio = 0.75f, stiffness = 320f),
                            targetOffsetY = { it / 4 }
                        ) + fadeOut(tween(90)))
                        .using(SizeTransform(clip = false) { _, _ -> springSpec })
                }
            },
            label = "liquid_bottom_bar_morph"
        ) { mode ->
            when (mode) {
                LiquidBottomBarMode.INPUT -> {
                    ChatBottomBar(
                        uiState = uiState,
                        inputText = inputText,
                        canSendMessage = canSendMessage,
                        canSendMedia = canSendMedia,
                        hapticEnabled = hapticEnabled,
                        showStickerSheet = false,
                        audioPermission = audioPermission,
                        focusRequester = focusRequester,
                        onInputChange = onInputChange,
                        onAttach = onAttach,
                        onStickerClick = onStickerClick,
                        onSend = onSend,
                        onStartRecord = onStartRecord,
                        onRequestAudioPerm = onRequestAudioPerm,
                        onCancelRecord = onCancelRecord,
                        onSendRecord = onSendRecord,
                        onClearReply = onClearReply,
                        onCancelEdit = onCancelEdit,
                        onJoinChannel = onJoinChannel,
                        onSchedule = onSchedule
                    )
                }

                LiquidBottomBarMode.STICKERS -> {
                    val stickerVm: StickerPackViewModel = koinViewModel()
                    val stickerUiState by stickerVm.uiState.collectAsStateWithLifecycle()
                    val stickerTargetHeight = remember(screenHeight) { minOf(520.dp, screenHeight * 0.65f) }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(stickerTargetHeight)
                            .navigationBarsPadding()
                    ) {
                        StickerPickerContent(
                            userPacks = stickerUiState.userPacks,
                            storePacks = stickerUiState.storePacks,
                            isLoading = stickerUiState.isLoading,
                            currentUid = stickerVm.currentUid,
                            onStickerSelected = { packId, sticker ->
                                stickerVm.recordPackUsage(packId)
                                onStickerSelected(packId, sticker)
                                onCloseStickers()
                            },
                            onDeletePack = { packId, isOwner ->
                                stickerVm.deletePack(packId, isOwner)
                            },
                            onInstallPack = { packId -> stickerVm.addForeignPack(packId) {} },
                            onClose = {
                                haptic.perform(HapticType.CLICK, hapticEnabled)
                                onCloseStickers()
                            }
                        )
                    }
                }

                LiquidBottomBarMode.MEDIA -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(mediaTargetHeight)
                            .navigationBarsPadding()
                    ) {
                        VlMediaPickerViewContent(
                            maxSelection = 10,
                            isExpanded = isMediaExpanded,
                            onToggleExpand = { isMediaExpanded = !isMediaExpanded },
                            onClose = {
                                isMediaExpanded = false
                                onCloseMediaPicker()
                            },
                            onOpenAudioPicker = {
                                isMediaExpanded = false
                                onOpenAudioPicker()
                            },
                            onOpenEditor = { uri ->
                                isMediaExpanded = false
                                onOpenEditor(uri)
                            },
                            onMediaSelected = { items ->
                                isMediaExpanded = false
                                onMediaSelected(items)
                                onCloseMediaPicker()
                            },
                            onPhotoTaken = { uri ->
                                isMediaExpanded = false
                                onPhotoTaken(uri)
                                onCloseMediaPicker()
                            },
                            onVideoRecorded = { uri ->
                                isMediaExpanded = false
                                onVideoRecorded(uri)
                                onCloseMediaPicker()
                            },
                            onOpenIdTrade = onOpenIdTrade?.let { callback ->
                                {
                                    isMediaExpanded = false
                                    callback()
                                }
                            },
                            onOpenGiftPicker = onOpenGiftPicker?.let { callback ->
                                {
                                    isMediaExpanded = false
                                    callback()
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}
