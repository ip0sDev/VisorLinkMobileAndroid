package org.visorlink.app.ui.components.mediapicker

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.visorlink.app.R
import org.visorlink.app.data.model.MediaType
import org.visorlink.app.data.model.SelectedMediaItem
import org.visorlink.app.ui.theme.VlTheme

/**
 * Вкладки нового M3E-пикера (`design_m3e_refresh`).
 */
enum class M3eMediaPickerTab {
    ALL,
    VIDEOS,
    VISORLINK,
}

/**
 * Новый медиа-пикер в стиле Google Material 3 Expressive (`design_m3e_refresh`).
 * - «Все»: встроенный Embedded Photo Picker (фото и видео) с fallback на системный диалог.
 * - «Видео»: встроенный Embedded Photo Picker (только видео).
 * - «VisorLink» (ч/б логотип): Музыка, ID-карта на обмен, Подарок.
 */
@Composable
fun M3eMediaPickerContent(
    maxSelection: Int,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onClose: () -> Unit,
    onOpenAudioPicker: () -> Unit,
    onOpenEditor: (Uri) -> Unit,
    onMediaSelected: (List<SelectedMediaItem>) -> Unit,
    onOpenIdTrade: (() -> Unit)? = null,
    onOpenGiftPicker: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val tokens = VlTheme.tokens
    val context = LocalContext.current
    val isDark = cs.surface.luminance() < 0.5f

    var currentTab by remember { mutableStateOf(M3eMediaPickerTab.ALL) }
    var embeddedUnavailable by remember { mutableStateOf(!isEmbeddedPhotoPickerSupported()) }
    val selectedItems = remember { mutableStateListOf<SelectedMediaItem>() }
    var pendingRevoke by remember { mutableStateOf<((List<Uri>) -> Unit)?>(null) }

    val multiplePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = maxSelection)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val items = validatePickedUris(context, uris, maxSelection) ?: return@rememberLauncherForActivityResult
        onMediaSelected(items)
    }

    val singleVideoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onMediaSelected(listOf(SelectedMediaItem(uri = uri, type = MediaType.VIDEO)))
        }
    }

    val launchFallbackPicker: (M3eMediaPickerTab) -> Unit = { tab ->
        when (tab) {
            M3eMediaPickerTab.VIDEOS -> {
                singleVideoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                )
            }
            else -> {
                multiplePickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                )
            }
        }
    }

    val clearAllSelection: () -> Unit = {
        val urisToRevoke = selectedItems.map { it.uri }
        selectedItems.clear()
        if (urisToRevoke.isNotEmpty()) {
            pendingRevoke?.invoke(urisToRevoke)
        }
    }

    Column(modifier = modifier) {
        // Компактная выразительная шапка
        M3eMediaPickerTopBar(
            currentTab = currentTab,
            selectedCount = selectedItems.size,
            maxSelection = maxSelection,
            isExpanded = isExpanded,
            onToggleExpand = onToggleExpand,
            onClose = onClose,
            onClearSelection = clearAllSelection,
        )

        HorizontalDivider(
            thickness = 0.5.dp,
            color = cs.outlineVariant.copy(alpha = 0.28f),
        )

        // Основная область контента
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                },
                label = "m3e_media_picker_tab_content",
            ) { tab ->
                when (tab) {
                    M3eMediaPickerTab.VISORLINK -> {
                        M3eVisorLinkTabContent(
                            onOpenAudioPicker = onOpenAudioPicker,
                            onOpenIdTrade = onOpenIdTrade,
                            onOpenGiftPicker = onOpenGiftPicker,
                        )
                    }

                    M3eMediaPickerTab.ALL, M3eMediaPickerTab.VIDEOS -> {
                        if (!embeddedUnavailable) {
                            val mimeTypes = remember(tab) {
                                if (tab == M3eMediaPickerTab.VIDEOS) listOf("video/*")
                                else listOf("image/*", "video/*")
                            }
                            val tabMax = if (tab == M3eMediaPickerTab.VIDEOS) 1 else maxSelection
                            val isOrdered = tab == M3eMediaPickerTab.ALL

                            key(tab) {
                                val galleryShape = tokens.shapes.adapt(RoundedCornerShape(22.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .clip(galleryShape)
                                        .background(cs.surfaceContainerLow, galleryShape)
                                ) {
                                    EmbeddedPhotoPickerHost(
                                        mimeTypes = mimeTypes,
                                        maxSelection = tabMax,
                                        orderedSelection = isOrdered,
                                        isDarkTheme = isDark,
                                        isExpanded = isExpanded,
                                        onRequestExpand = {
                                            if (!isExpanded) onToggleExpand()
                                        },
                                        onUrisGranted = { uris, revoke ->
                                            pendingRevoke = revoke
                                            val rejected = mutableListOf<Uri>()
                                            for (uri in uris) {
                                                if (selectedItems.any { it.uri == uri }) continue
                                                val type = detectMediaType(context, uri)
                                                val hasVideo = selectedItems.any { it.type == MediaType.VIDEO }
                                                val hasImage = selectedItems.any { it.type == MediaType.IMAGE }

                                                when {
                                                    (type == MediaType.VIDEO && hasImage) ||
                                                        (type == MediaType.IMAGE && hasVideo) -> {
                                                        rejected.add(uri)
                                                        Toast.makeText(
                                                            context,
                                                            context.getString(R.string.error_cannot_mix_photo_video),
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                    type == MediaType.VIDEO && hasVideo -> {
                                                        rejected.add(uri)
                                                        Toast.makeText(
                                                            context,
                                                            context.getString(R.string.error_max_video_exceeded),
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                    type == MediaType.IMAGE && selectedItems.size >= maxSelection -> {
                                                        rejected.add(uri)
                                                        Toast.makeText(
                                                            context,
                                                            context.getString(R.string.error_max_photos_exceeded, maxSelection),
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                    else -> {
                                                        selectedItems.add(SelectedMediaItem(uri = uri, type = type))
                                                    }
                                                }
                                            }
                                            if (rejected.isNotEmpty()) {
                                                revoke(rejected)
                                            }
                                        },
                                        onUrisRevoked = { uris ->
                                            selectedItems.removeAll { it.uri in uris }
                                        },
                                        onSelectionComplete = {
                                            if (selectedItems.isNotEmpty()) {
                                                val toSend = selectedItems.toList()
                                                selectedItems.clear()
                                                onMediaSelected(toSend)
                                            }
                                        },
                                        onFallbackNeeded = {
                                            embeddedUnavailable = true
                                        },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        } else {
                            M3eFallbackPickerContent(
                                tab = tab,
                                onOpenSystemPicker = { launchFallbackPicker(tab) },
                            )
                        }
                    }
                }
            }
        }

        // Плавающая панель действий при выборе файлов в Embedded Photo Picker
        AnimatedVisibility(
            visible = selectedItems.isNotEmpty() && currentTab != M3eMediaPickerTab.VISORLINK,
            enter = expandVertically(spring(dampingRatio = 0.78f, stiffness = 420f)) + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selectedItems.size == 1 && selectedItems.first().type == MediaType.IMAGE) {
                    val editShape = tokens.shapes.adapt(CircleShape)
                    Surface(
                        onClick = {
                            val first = selectedItems.first()
                            selectedItems.clear()
                            onOpenEditor(first.uri)
                        },
                        shape = editShape,
                        color = cs.secondaryContainer,
                        contentColor = cs.onSecondaryContainer,
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .size(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.action_edit),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                val sendShape = tokens.shapes.adapt(RoundedCornerShape(24.dp))
                val sendInteraction = remember { MutableInteractionSource() }
                val sendPressed by sendInteraction.collectIsPressedAsState()
                val sendScale by animateFloatAsState(
                    targetValue = if (sendPressed) 0.95f else 1f,
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
                    label = "m3e_send_scale",
                )
                Surface(
                    onClick = {
                        val toSend = selectedItems.toList()
                        selectedItems.clear()
                        onMediaSelected(toSend)
                    },
                    shape = sendShape,
                    color = cs.primary,
                    contentColor = cs.onPrimary,
                    interactionSource = sendInteraction,
                    modifier = Modifier
                        .height(46.dp)
                        .scale(sendScale),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (selectedItems.size == 1) {
                                stringResource(R.string.media_picker_send)
                            } else {
                                stringResource(R.string.media_picker_send_count, selectedItems.size)
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                        )
                    }
                }
            }
        }

        // Плавающая нижняя M3E-панель вкладок
        M3eMediaPickerBottomBar(
            currentTab = currentTab,
            onTabSelected = { newTab ->
                if (newTab != currentTab) {
                    if (newTab == M3eMediaPickerTab.ALL || newTab == M3eMediaPickerTab.VIDEOS) {
                        selectedItems.clear()
                    }
                    currentTab = newTab
                }
            },
        )
    }
}

@Composable
private fun M3eMediaPickerTopBar(
    currentTab: M3eMediaPickerTab,
    selectedCount: Int,
    maxSelection: Int,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onClose: () -> Unit,
    onClearSelection: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val tokens = VlTheme.tokens
    val iconBtnShape = tokens.shapes.adapt(CircleShape)

    val title = when (currentTab) {
        M3eMediaPickerTab.ALL -> stringResource(R.string.media_picker_tab_all)
        M3eMediaPickerTab.VIDEOS -> stringResource(R.string.media_picker_tab_videos)
        M3eMediaPickerTab.VISORLINK -> stringResource(R.string.media_picker_tab_visorlink)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onClose,
            shape = iconBtnShape,
            color = cs.surfaceContainerHigh,
            contentColor = cs.onSurfaceVariant,
            modifier = Modifier.size(38.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.action_close),
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        if (selectedCount > 0 && currentTab != M3eMediaPickerTab.VISORLINK) {
            val pillShape = tokens.shapes.adapt(CircleShape)
            Surface(
                shape = pillShape,
                color = cs.primaryContainer,
                contentColor = cs.onPrimaryContainer,
            ) {
                Text(
                    text = stringResource(R.string.media_picker_selected_count, selectedCount, maxSelection),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        } else {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onSurface,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (selectedCount > 0 && currentTab != M3eMediaPickerTab.VISORLINK) {
                Surface(
                    onClick = onClearSelection,
                    shape = tokens.shapes.adapt(CircleShape),
                    color = cs.secondaryContainer.copy(alpha = 0.7f),
                    contentColor = cs.onSecondaryContainer,
                ) {
                    Text(
                        text = stringResource(R.string.media_picker_reset),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            Surface(
                onClick = onToggleExpand,
                shape = iconBtnShape,
                color = if (isExpanded) cs.secondaryContainer else cs.surfaceContainerHigh,
                contentColor = if (isExpanded) cs.onSecondaryContainer else cs.onSurfaceVariant,
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                        contentDescription = stringResource(
                            if (isExpanded) R.string.media_picker_collapse else R.string.media_picker_expand
                        ),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun M3eMediaPickerBottomBar(
    currentTab: M3eMediaPickerTab,
    onTabSelected: (M3eMediaPickerTab) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val tokens = VlTheme.tokens
    val barShape = tokens.shapes.adapt(CircleShape)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(barShape)
                .background(cs.surfaceContainerHigh, barShape)
                .border(0.75.dp, cs.outlineVariant.copy(alpha = 0.25f), barShape)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            M3eTabItem(
                label = stringResource(R.string.media_picker_tab_all),
                selected = currentTab == M3eMediaPickerTab.ALL,
                onClick = { onTabSelected(M3eMediaPickerTab.ALL) },
                iconContent = { tint, scale ->
                    Icon(
                        imageVector = if (currentTab == M3eMediaPickerTab.ALL) Icons.Filled.Collections else Icons.Outlined.Collections,
                        contentDescription = stringResource(R.string.media_picker_tab_all),
                        tint = tint,
                        modifier = Modifier
                            .size(21.dp)
                            .scale(scale),
                    )
                },
            )

            M3eTabItem(
                label = stringResource(R.string.media_picker_tab_videos),
                selected = currentTab == M3eMediaPickerTab.VIDEOS,
                onClick = { onTabSelected(M3eMediaPickerTab.VIDEOS) },
                iconContent = { tint, scale ->
                    Icon(
                        imageVector = if (currentTab == M3eMediaPickerTab.VIDEOS) Icons.Filled.Videocam else Icons.Outlined.Videocam,
                        contentDescription = stringResource(R.string.media_picker_tab_videos),
                        tint = tint,
                        modifier = Modifier
                            .size(21.dp)
                            .scale(scale),
                    )
                },
            )

            M3eTabItem(
                label = stringResource(R.string.media_picker_tab_visorlink),
                selected = currentTab == M3eMediaPickerTab.VISORLINK,
                onClick = { onTabSelected(M3eMediaPickerTab.VISORLINK) },
                iconContent = { tint, scale ->
                    Icon(
                        painter = painterResource(id = R.drawable.ic_visorlink_mono),
                        contentDescription = stringResource(R.string.media_picker_tab_visorlink),
                        tint = tint,
                        modifier = Modifier
                            .size(23.dp)
                            .scale(scale),
                    )
                },
            )
        }
    }
}

@Composable
private fun M3eTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    iconContent: @Composable (tint: Color, scale: Float) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val tokens = VlTheme.tokens
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val pillColor by animateColorAsState(
        targetValue = if (selected) cs.secondaryContainer else Color.Transparent,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "m3e_tab_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) cs.onSecondaryContainer else cs.onSurfaceVariant.copy(alpha = 0.8f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "m3e_tab_fg",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "m3e_tab_scale",
    )
    val corner by animateDpAsState(
        targetValue = if (pressed) 12.dp else 22.dp,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 500f),
        label = "m3e_tab_corner",
    )
    val pillShape = tokens.shapes.adapt(RoundedCornerShape(corner))

    Box(
        modifier = Modifier
            .clip(pillShape)
            .background(pillColor, pillShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            iconContent(contentColor, iconScale)
            AnimatedVisibility(
                visible = selected,
                enter = fadeIn() + expandHorizontally(),
                exit = fadeOut() + shrinkHorizontally(),
            ) {
                Text(
                    text = label,
                    color = contentColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun M3eVisorLinkTabContent(
    onOpenAudioPicker: () -> Unit,
    onOpenIdTrade: (() -> Unit)?,
    onOpenGiftPicker: (() -> Unit)?,
) {
    val cs = MaterialTheme.colorScheme
    val tokens = VlTheme.tokens

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Компактная брендовая шапка вкладки
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(tokens.shapes.adapt(RoundedCornerShape(16.dp)))
                    .background(cs.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_visorlink_mono),
                    contentDescription = null,
                    tint = cs.onSurface,
                    modifier = Modifier.size(28.dp),
                )
            }
            Column {
                Text(
                    text = stringResource(R.string.media_picker_tab_visorlink),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onSurface,
                )
                Text(
                    text = stringResource(R.string.media_picker_visorlink_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(2.dp))

        // Музыка
        M3eActionCard(
            title = stringResource(R.string.music_title),
            subtitle = stringResource(R.string.media_picker_music_desc),
            icon = Icons.Rounded.MusicNote,
            iconContainerColor = cs.primaryContainer,
            iconContentColor = cs.onPrimaryContainer,
            onClick = onOpenAudioPicker,
        )

        // ID-карта на обмен
        if (onOpenIdTrade != null) {
            M3eActionCard(
                title = stringResource(R.string.idskin_attach),
                subtitle = stringResource(R.string.media_picker_id_trade_desc),
                icon = Icons.Rounded.SwapHoriz,
                iconContainerColor = cs.secondaryContainer,
                iconContentColor = cs.onSecondaryContainer,
                onClick = onOpenIdTrade,
            )
        }

        // Подарок
        if (onOpenGiftPicker != null) {
            M3eActionCard(
                title = stringResource(R.string.gift_attach),
                subtitle = stringResource(R.string.media_picker_gift_desc),
                icon = Icons.Rounded.CardGiftcard,
                iconContainerColor = cs.tertiaryContainer,
                iconContentColor = cs.onTertiaryContainer,
                onClick = onOpenGiftPicker,
            )
        }
    }
}

@Composable
private fun M3eActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconContainerColor: Color,
    iconContentColor: Color,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val tokens = VlTheme.tokens
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) 14.dp else 24.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "m3e_action_card_corner",
    )
    val shape = tokens.shapes.adapt(RoundedCornerShape(corner))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cs.surfaceContainerLow, shape)
            .border(0.75.dp, cs.outlineVariant.copy(alpha = 0.22f), shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(tokens.shapes.adapt(CircleShape))
                .background(iconContainerColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconContentColor,
                modifier = Modifier.size(24.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 2,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = cs.onSurfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun M3eFallbackPickerContent(
    tab: M3eMediaPickerTab,
    onOpenSystemPicker: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val tokens = VlTheme.tokens
    val cardShape = tokens.shapes.adapt(RoundedCornerShape(28.dp))
    val btnInteraction = remember { MutableInteractionSource() }
    val btnPressed by btnInteraction.collectIsPressedAsState()
    val btnCorner by animateDpAsState(
        targetValue = if (btnPressed) 12.dp else 22.dp,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 480f),
        label = "m3e_fallback_btn_corner",
    )
    val btnShape = tokens.shapes.adapt(RoundedCornerShape(btnCorner))

    val icon = if (tab == M3eMediaPickerTab.VIDEOS) Icons.Outlined.Videocam else Icons.Outlined.Collections
    val title = if (tab == M3eMediaPickerTab.VIDEOS) {
        stringResource(R.string.media_picker_tab_videos)
    } else {
        stringResource(R.string.media)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(cs.surfaceContainerLow, cardShape)
                .border(0.75.dp, cs.outlineVariant.copy(alpha = 0.22f), cardShape)
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(tokens.shapes.adapt(CircleShape))
                    .background(cs.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = cs.onPrimaryContainer,
                    modifier = Modifier.size(30.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onSurface,
            )
            Text(
                text = stringResource(R.string.media_picker_embedded_fallback_hint),
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp,
            )
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(btnShape)
                    .background(cs.primary, btnShape)
                    .clickable(
                        interactionSource = btnInteraction,
                        indication = null,
                        onClick = onOpenSystemPicker,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        tint = cs.onPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.media_picker_open_system_picker),
                        color = cs.onPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                }
            }
        }
    }
}

private fun detectMediaType(context: Context, uri: Uri): MediaType {
    val mime = try {
        context.contentResolver.getType(uri).orEmpty()
    } catch (_: Throwable) {
        ""
    }
    val isVideo = mime.startsWith("video/") || uri.toString().contains("video", ignoreCase = true)
    return if (isVideo) MediaType.VIDEO else MediaType.IMAGE
}

private fun validatePickedUris(
    context: Context,
    uris: List<Uri>,
    maxSelection: Int,
): List<SelectedMediaItem>? {
    val categorized = uris.map { uri -> uri to detectMediaType(context, uri) }
    val videos = categorized.filter { it.second == MediaType.VIDEO }
    val images = categorized.filter { it.second == MediaType.IMAGE }

    if (videos.isNotEmpty() && images.isNotEmpty()) {
        Toast.makeText(context, context.getString(R.string.error_cannot_mix_photo_video), Toast.LENGTH_SHORT).show()
        return null
    }
    if (videos.size > 1) {
        Toast.makeText(context, context.getString(R.string.error_max_video_exceeded), Toast.LENGTH_SHORT).show()
        return null
    }
    if (images.size > maxSelection) {
        Toast.makeText(context, context.getString(R.string.error_max_photos_exceeded, maxSelection), Toast.LENGTH_SHORT).show()
        return null
    }

    return (videos + images).map { (uri, type) ->
        SelectedMediaItem(uri = uri, type = type)
    }
}
