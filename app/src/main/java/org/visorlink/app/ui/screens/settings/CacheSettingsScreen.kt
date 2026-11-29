package org.visorlink.app.ui.screens.settings

import androidx.compose.animation.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.visorlink.app.R
import org.visorlink.app.ui.components.VlAmbientGlow
import org.visorlink.app.ui.components.VlSurface
import org.visorlink.app.ui.components.VlSwitch
import org.visorlink.app.ui.components.VlTopAppBar
import org.visorlink.app.ui.components.chat.InteractiveLinkSticker
import org.visorlink.app.ui.components.chat.LinkStickerPose
import org.visorlink.app.ui.components.liquidJelly
import org.visorlink.app.ui.components.liquidPillCardSlideOut
import org.visorlink.app.ui.components.rememberLiquidJellyState
import org.visorlink.app.ui.theme.*
import org.visorlink.app.utils.CacheSizeInfo
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CacheSettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: CacheViewModel = koinViewModel(),
    themeViewModel: ThemeViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptic = rememberHaptic()
    val hapticEnabled by themeViewModel.hapticEnabled.collectAsStateWithLifecycle()

    val topBarJelly = rememberLiquidJellyState(softness = 0.08f, damping = 0.70f)

    LaunchedEffect(Unit) {
        topBarJelly.pulse(0.06f)
    }

    // Авто-сброс сообщения об успехе
    LaunchedEffect(state.successMessageRes) {
        if (state.successMessageRes != null) {
            delay(2500)
            viewModel.clearSuccessMessage()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        VlAmbientGlow()

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                VlTopAppBar(
                    modifier = Modifier.liquidJelly(topBarJelly),
                    title = { Text(stringResource(R.string.cache_title), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        org.visorlink.app.ui.components.VlTopAppBarButton(onClick = {
                            haptic.perform(HapticType.CLICK, hapticEnabled)
                            topBarJelly.press(0.06f)
                            onNavigateBack()
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                        }
                    },
                    actions = {
                        org.visorlink.app.ui.components.VlTopAppBarButton(onClick = {
                            haptic.perform(HapticType.CLICK, hapticEnabled)
                            topBarJelly.press(0.06f)
                            viewModel.refreshSizes()
                        }) {
                            Icon(Icons.Default.Refresh, stringResource(R.string.action_refresh))
                        }
                    }
                )
            },
            snackbarHost = {
                AnimatedVisibility(
                    visible = state.successMessageRes != null,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit  = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.BottomCenter) {
                        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.inverseSurface, tonalElevation = 4.dp) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.inverseOnSurface, modifier = Modifier.size(18.dp))
                                Text(state.successMessageRes?.let { stringResource(it) } ?: "", color = MaterialTheme.colorScheme.inverseOnSurface, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(padding.calculateTopPadding() + 8.dp))

                // ── Компаньон Линк («покормить кэшем») ───────────────────────────
                LinkCacheBanner(
                    sizes = state.sizes,
                    isClearing = state.isClearing,
                    justCleared = state.successMessageRes != null,
                    modifier = Modifier.liquidPillCardSlideOut(index = 0)
                )

                // ── Использование кэша ────────────────────────────────────────────
                SectionHeader(stringResource(R.string.cache_section_usage))

                CacheUsageCard(
                    sizes           = state.sizes,
                    isLoading       = state.isLoading,
                    modifier        = Modifier.liquidPillCardSlideOut(index = 1)
                )

                // ── Очистка ───────────────────────────────────────────────────────
                SectionHeader(stringResource(R.string.cache_section_clear))

                ClearActionsCard(
                    isClearing      = state.isClearing,
                    onClearImages   = { haptic.perform(HapticType.CLICK, hapticEnabled); viewModel.clearImages() },
                    onClearVoice    = { haptic.perform(HapticType.CLICK, hapticEnabled); viewModel.clearVoice() },
                    onClearAll      = { haptic.perform(HapticType.CLICK, hapticEnabled); viewModel.clearAll() },
                    modifier        = Modifier.liquidPillCardSlideOut(index = 1)
                )

                // ── Лимиты ────────────────────────────────────────────────────────
                SectionHeader(stringResource(R.string.cache_section_limits))

                LimitsCard(
                    isUnlimited     = state.config.isUnlimited,
                    imageLimitMb    = state.config.maxImageMb,
                    voiceLimitMb    = state.config.maxVoiceMb,
                    cacheDays       = state.config.chatCacheDays,
                    onUnlimited     = { viewModel.setUnlimited(it) },
                    onImageLimit    = { viewModel.setMaxImageMb(it) },
                    onVoiceLimit    = { viewModel.setMaxVoiceMb(it) },
                    onCacheDays     = { viewModel.setChatCacheDays(it) },
                    modifier        = Modifier.liquidPillCardSlideOut(index = 2)
                )

                Spacer(modifier = Modifier.height(padding.calculateBottomPadding() + 32.dp))
            }
        }
    }
}

@Composable
private fun LinkCacheBanner(
    sizes: CacheSizeInfo?,
    isClearing: Boolean,
    justCleared: Boolean,
    modifier: Modifier = Modifier,
) {
    val totalMb = sizes?.totalMb ?: 0f
    val pose = when {
        isClearing -> LinkStickerPose.EAT_CACHE
        justCleared -> LinkStickerPose.PARTY
        totalMb >= 40f -> LinkStickerPose.CURIOUS
        else -> LinkStickerPose.SIT
    }
    val line = when {
        isClearing -> stringResource(R.string.link_cache_eating)
        justCleared -> stringResource(R.string.link_cache_fed)
        totalMb >= 40f -> stringResource(R.string.link_cache_hungry, formatMb(totalMb))
        else -> stringResource(R.string.link_cache_clean)
    }

    VlSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        customRadius = 28.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InteractiveLinkSticker(
                pose = pose,
                size = 86.dp,
                animate = true,
                interactive = true
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.link_step_name),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun CacheUsageCard(sizes: CacheSizeInfo?, isLoading: Boolean, modifier: Modifier = Modifier) {
    VlSurface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        customRadius = 32.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column {
            if (isLoading || sizes == null) {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        modifier   = Modifier.size(32.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp, start = 8.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(stringResource(R.string.cache_total_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            formatMb(sizes.totalMb),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Icon(Icons.Default.Storage, null,
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                }

                Spacer(Modifier.height(16.dp))

                val totalFraction = (sizes.totalMb / 500f).coerceIn(0f, 1f)

                LinearProgressIndicator(
                    progress = { totalFraction },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color    = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primaryContainer
                )

                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(0.2f))
                Spacer(Modifier.height(8.dp))

                UsageRow(Icons.Default.Image, stringResource(R.string.cache_row_images), sizes.imagesMb)
                UsageRow(Icons.Default.Mic, stringResource(R.string.cache_row_voice), sizes.voiceMb)
                UsageRow(Icons.Default.GraphicEq, stringResource(R.string.cache_row_waveforms), sizes.waveformMb)
                UsageRow(Icons.Default.ChatBubble, stringResource(R.string.cache_row_chat), sizes.chatMb)

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun UsageRow(icon: ImageVector, label: String, mb: Float) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(icon, null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant)

        Text(label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f))

        Text(
            formatMb(mb),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = if (mb > 50f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ClearActionsCard(
    isClearing: Boolean,
    onClearImages: () -> Unit,
    onClearVoice: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showConfirmAll by remember { mutableStateOf(false) }

    VlSurface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        customRadius = 32.dp
    ) {
        Column {
            ClearButton(
                icon       = Icons.Default.Image,
                label      = stringResource(R.string.cache_clear_images),
                sublabel   = stringResource(R.string.cache_clear_images_sub),
                isLoading  = isClearing,
                onClick    = onClearImages
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline.copy(0.15f))

            ClearButton(
                icon       = Icons.Default.Mic,
                label      = stringResource(R.string.cache_clear_voice),
                sublabel   = stringResource(R.string.cache_clear_voice_sub),
                isLoading  = isClearing,
                onClick    = onClearVoice
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline.copy(0.15f))

            if (showConfirmAll) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick  = { showConfirmAll = false },
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.action_cancel)) }

                    Button(
                        onClick  = { showConfirmAll = false; onClearAll() },
                        modifier = Modifier.weight(1f),
                        colors   = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) { Text(stringResource(R.string.cache_clear_all_confirm)) }
                }
            } else {
                ClearButton(
                    icon       = Icons.Default.DeleteSweep,
                    label      = stringResource(R.string.cache_clear_all),
                    sublabel   = stringResource(R.string.cache_clear_all_sub),
                    isLoading  = isClearing,
                    destructive = true,
                    onClick    = { showConfirmAll = true }
                )
            }
        }
    }
}

@Composable
private fun ClearButton(
    icon: ImageVector,
    label: String,
    sublabel: String,
    isLoading: Boolean,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    val color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface

    ListItem(
        modifier = Modifier.clickable(enabled = !isLoading, onClick = onClick),
        headlineContent = {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = color, fontWeight = FontWeight.Medium)
        },
        supportingContent = {
            Text(sublabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        },
        leadingContent = {
            Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
        },
        trailingContent = {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier   = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            } else {
                Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f))
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}

@Composable
private fun LimitsCard(
    isUnlimited: Boolean,
    imageLimitMb: Int,
    voiceLimitMb: Int,
    cacheDays: Int,
    onUnlimited: (Boolean) -> Unit,
    onImageLimit: (Int) -> Unit,
    onVoiceLimit: (Int) -> Unit,
    onCacheDays:  (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    VlSurface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        customRadius = 32.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column {
            SwitchRow(
                icon     = Icons.Default.AllInclusive,
                label    = stringResource(R.string.cache_limit_unlimited),
                sublabel = stringResource(R.string.cache_limit_unlimited_sub),
                checked  = isUnlimited,
                onCheckedChange = onUnlimited
            )

            AnimatedVisibility(!isUnlimited) {
                Column {
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(0.2f))
                    Spacer(Modifier.height(8.dp))

                    SliderRow(
                        icon     = Icons.Default.Image,
                        label    = stringResource(R.string.cache_limit_images),
                        value    = imageLimitMb.toFloat(),
                        min      = 50f, max = 2048f, steps = 31,
                        format   = { "${it.toInt()} MB" },
                        onChange = { onImageLimit(it.toInt()) }
                    )

                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(0.2f))
                    Spacer(Modifier.height(8.dp))

                    SliderRow(
                        icon     = Icons.Default.Mic,
                        label    = stringResource(R.string.cache_limit_voice),
                        value    = voiceLimitMb.toFloat(),
                        min      = 50f, max = 1024f, steps = 19,
                        format   = { "${it.toInt()} MB" },
                        onChange = { onVoiceLimit(it.toInt()) }
                    )

                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(0.2f))
                    Spacer(Modifier.height(8.dp))

                    SliderRow(
                        icon     = Icons.Default.History,
                        label    = stringResource(R.string.cache_limit_history),
                        value    = cacheDays.toFloat(),
                        min      = 1f, max = 365f, steps = 364,
                        format   = { if (it >= 365f) "Forever" else "${it.toInt()} days" },
                        onChange = { onCacheDays(it.toInt()) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(
    icon: ImageVector,
    label: String,
    sublabel: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(icon, null, modifier = Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)

        Column(modifier = Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                sublabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        VlSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SliderRow(
    icon: ImageVector,
    label: String,
    value: Float,
    min: Float,
    max: Float,
    steps: Int,
    format: (Float) -> String,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(icon, null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary)

            Text(label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f))

            Text(
                format(value),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 13.sp
            )
        }
        Spacer(Modifier.height(8.dp))
        Slider(
            value         = value,
            onValueChange = onChange,
            valueRange    = min..max,
            steps         = steps,
            modifier      = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text     = title.uppercase(),
        style    = MaterialTheme.typography.labelSmall,
        color    = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 32.dp, top = 20.dp, bottom = 4.dp)
    )
}

private fun formatMb(mb: Float): String = when {
    mb < 0.1f  -> "< 0.1 MB"
    mb >= 1000 -> "${"%.1f".format(mb / 1024)} GB"
    mb >= 1f   -> "${"%.1f".format(mb)} MB"
    else       -> "${"%.0f".format(mb * 1024)} KB"
}