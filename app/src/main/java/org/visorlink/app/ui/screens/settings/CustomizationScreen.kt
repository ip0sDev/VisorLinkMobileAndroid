package org.visorlink.app.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import org.koin.compose.viewmodel.koinViewModel
import org.visorlink.app.R
import org.visorlink.app.data.model.AppTheme
import org.visorlink.app.data.model.ColorPreset
import org.visorlink.app.data.model.ProfileAppearance
import org.visorlink.app.data.model.ProfileFont
import org.visorlink.app.data.model.ProfileLayout
import org.visorlink.app.data.model.UserProfile
import org.visorlink.app.ui.components.*
import org.visorlink.app.ui.components.settings.displayName
import org.visorlink.app.ui.theme.LocalUiExperiment2612
import org.visorlink.app.ui.theme.LocalUiExperiment2613
import org.visorlink.app.ui.theme.ProfileAppearanceTheme

/**
 * Редактор оформления профиля (PRO; вход закрыт проверкой в SettingsScreen).
 *
 * Превью рисуется внутри [ProfileAppearanceTheme] — той же обёртки, через которую
 * оформление видят другие, поэтому превью не может разойтись с результатом.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizationScreen(
    onNavigateBack: () -> Unit,
    viewModel: CustomizationViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val errorPrefix = stringResource(R.string.custom_save_error)
    val uiExperiment = LocalUiExperiment2612.current
    val isM3E = LocalUiExperiment2613.current

    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbar.showSnackbar("$errorPrefix: $it")
            viewModel.clearError()
        }
    }

    val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { viewModel.upload(it, AppearanceUpload.BACKGROUND) }
    }
    val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { viewModel.upload(it, AppearanceUpload.BANNER) }
    }

    Scaffold(
        topBar = {
            VlTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.settings_custom_title),
                        fontWeight = if (uiExperiment && isM3E) FontWeight.Black else FontWeight.Bold
                    )
                },
                navigationIcon = {
                    org.visorlink.app.ui.components.VlTopAppBarButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.custom_back))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val profile = uiState.profile
        if (profile == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        if (uiExperiment) {
            ModernCustomizationContent(
                profile = profile,
                appearance = uiState.appearance,
                uploading = uiState.uploading,
                isM3E = isM3E,
                onChange = viewModel::update,
                onPickBackground = { bgPicker.launch("image/*") },
                onPickBanner = { bannerPicker.launch("image/gif") },
                modifier = Modifier.padding(padding),
            )
        } else {
            CustomizationContent(
                profile = profile,
                appearance = uiState.appearance,
                uploading = uiState.uploading,
                onChange = viewModel::update,
                onPickBackground = { bgPicker.launch("image/*") },
                onPickBanner = { bannerPicker.launch("image/gif") },
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun ModernCustomizationContent(
    profile: UserProfile,
    appearance: ProfileAppearance,
    uploading: AppearanceUpload?,
    isM3E: Boolean,
    onChange: ((ProfileAppearance) -> ProfileAppearance) -> Unit,
    onPickBackground: () -> Unit,
    onPickBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.surface.luminance() < 0.5f
    val cardBg = if (isM3E) cs.surfaceContainerLow else cs.surfaceContainer.copy(alpha = if (isDark) 0.78f else 0.90f)
    val cardShape = RoundedCornerShape(if (isM3E) 24.dp else 20.dp)
    val cardBorder = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.45f))

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // ── Превью ────────────────────────────────────────────────────────────
        Text(
            text = stringResource(R.string.custom_section_preview).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = cs.primary,
            modifier = Modifier.padding(start = 4.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = cardBg,
            border = cardBorder,
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ProfileAppearanceTheme(appearance = appearance) {
                    ProfilePreview(
                        profile = profile,
                        appearance = appearance,
                    )
                }
                Text(
                    text = stringResource(R.string.custom_preview_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }

        // ── Акцентный цвет ────────────────────────────────────────────────────
        val isCustomColor = appearance.accentHex != null &&
            !appearance.accentHex.equals(ProfileAppearance.hexOf(appearance.accent), ignoreCase = true)
        var showPicker by remember { mutableStateOf(false) }

        val accentStatus = when {
            isCustomColor -> "Свой цвет (${appearance.accentHex?.uppercase()})"
            appearance.accent == null -> "Как у зрителя"
            else -> "Выбран готовый акцент"
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = cardBg,
            border = cardBorder,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.custom_section_accent),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                    )
                    Text(
                        text = accentStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ColorPreset.entries.forEach { preset ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            ColorPresetCircle(
                                preset = preset,
                                isSelected = !isCustomColor && (appearance.accent ?: ColorPreset.DEFAULT) == preset,
                                isDark = isDark,
                                onClick = {
                                    onChange {
                                        val chosen = preset.takeIf { p -> p != ColorPreset.DEFAULT }
                                        it.copy(accent = chosen, accentHex = ProfileAppearance.hexOf(chosen))
                                    }
                                },
                            )
                            if (preset == ColorPreset.DEFAULT) {
                                Text("Авто", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, fontSize = 10.sp)
                            } else {
                                Spacer(Modifier.height(12.dp))
                            }
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        CustomColorCircle(
                            color = if (isCustomColor) appearance.accentHexColor else null,
                            isSelected = isCustomColor,
                            onClick = { showPicker = true },
                        )
                        Text("Свой", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, fontSize = 10.sp)
                    }
                }
            }
        }
        if (showPicker) {
            VlColorPickerDialog(
                initial = appearance.accentHexColor
                    ?: appearance.accent?.seedColor
                    ?: MaterialTheme.colorScheme.primary,
                onDismiss = { showPicker = false },
                onConfirm = { hex ->
                    showPicker = false
                    onChange { it.copy(accentHex = hex) }
                },
            )
        }

        // ── Шрифт (с живым предпросмотром каждого варианта) ───────────────────
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = cardBg,
            border = cardBorder,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.custom_section_font),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                )
                val fonts: List<ProfileFont?> = listOf(null) + ProfileFont.entries
                fonts.forEach { font ->
                    val isSelected = appearance.font == font
                    val previewFamily = when (font) {
                        ProfileFont.MONO -> FontFamily.Monospace
                        ProfileFont.SERIF -> FontFamily.Serif
                        else -> FontFamily.Default
                    }
                    val fontDesc = when (font) {
                        null -> "Подстроится под тему того, кто смотрит профиль"
                        ProfileFont.MONO -> "Технический моноширинный стиль"
                        ProfileFont.SERIF -> "Классический шрифт с засечками"
                        ProfileFont.ROUNDED -> "Мягкий округлый стиль"
                    }
                    val rowShape = RoundedCornerShape(16.dp)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .clickable { onChange { it.copy(font = font) } },
                        shape = rowShape,
                        color = if (isSelected) cs.primaryContainer.copy(alpha = 0.72f) else if (isM3E) cs.surfaceContainerLowest else cs.surfaceContainerHigh.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) cs.primary.copy(alpha = 0.45f) else cs.outlineVariant.copy(alpha = 0.3f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) cs.primary else cs.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Aa",
                                    fontFamily = previewFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = if (isSelected) cs.onPrimary else cs.onSurfaceVariant,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = fontName(font),
                                    fontFamily = previewFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
                                )
                                Text(
                                    text = fontDesc,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── Вид профиля (Обычный / Компактный) ────────────────────────────────
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = cardBg,
            border = cardBorder,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.custom_section_layout),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val layouts = listOf(
                        Triple(ProfileLayout.DEFAULT, stringResource(R.string.custom_layout_default), Icons.Default.ViewAgenda),
                        Triple(ProfileLayout.COMPACT, stringResource(R.string.custom_layout_compact), Icons.Default.ViewCompact),
                    )
                    layouts.forEach { (layout, label, icon) ->
                        val isSelected = appearance.layout == layout
                        val pillShape = RoundedCornerShape(50)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(pillShape)
                                .background(if (isSelected) cs.primary else if (isM3E) cs.surfaceContainerLowest else cs.surfaceContainerHigh)
                                .border(
                                    1.dp,
                                    if (isSelected) cs.primary else cs.outlineVariant.copy(alpha = 0.4f),
                                    pillShape,
                                )
                                .clickable { onChange { it.copy(layout = layout) } }
                                .padding(vertical = 12.dp, horizontal = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) cs.onPrimary else cs.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) cs.onPrimary else cs.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }

        // ── Фон и баннер ──────────────────────────────────────────────────────
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = cardBg,
            border = cardBorder,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.custom_section_media),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                )
                ModernMediaRow(
                    icon = Icons.Default.Image,
                    title = stringResource(R.string.custom_media_background),
                    hint = "JPG или PNG • полупрозрачный фон карточки",
                    isSet = appearance.backgroundUrl != null,
                    isUploading = uploading == AppearanceUpload.BACKGROUND,
                    enabled = uploading == null,
                    onPick = onPickBackground,
                    onRemove = { onChange { it.copy(backgroundUrl = null) } },
                )
                ModernMediaRow(
                    icon = Icons.Default.Gif,
                    title = stringResource(R.string.custom_media_banner),
                    hint = "Анимированный GIF • шапка профиля",
                    isSet = appearance.bannerUrl != null,
                    isUploading = uploading == AppearanceUpload.BANNER,
                    enabled = uploading == null,
                    onPick = onPickBanner,
                    onRemove = { onChange { it.copy(bannerUrl = null) } },
                )
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ModernMediaRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    hint: String,
    isSet: Boolean,
    isUploading: Boolean,
    enabled: Boolean,
    onPick: () -> Unit,
    onRemove: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val rowShape = RoundedCornerShape(16.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .clickable(enabled = enabled, onClick = onPick),
        shape = rowShape,
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (isSet) cs.primaryContainer else cs.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSet) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                )
                Text(
                    text = when {
                        isUploading -> stringResource(R.string.custom_media_uploading)
                        isSet -> "Загружено • нажмите, чтобы заменить"
                        else -> hint
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSet) cs.primary else cs.onSurfaceVariant,
                )
            }
            when {
                isUploading -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                isSet -> IconButton(onClick = onRemove, enabled = enabled) {
                    Icon(Icons.Default.Close, stringResource(R.string.custom_media_remove), tint = cs.error)
                }
                else -> Icon(Icons.Default.AddPhotoAlternate, null, tint = cs.primary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun CustomizationContent(
    profile: UserProfile,
    appearance: ProfileAppearance,
    uploading: AppearanceUpload?,
    onChange: ((ProfileAppearance) -> ProfileAppearance) -> Unit,
    onPickBackground: () -> Unit,
    onPickBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp),
    ) {
        VlSettingsSection(title = stringResource(R.string.custom_section_preview)) {
            ProfileAppearanceTheme(appearance = appearance) {
                ProfilePreview(
                    profile = profile,
                    appearance = appearance,
                    modifier = Modifier.padding(16.dp),
                )
            }
            Text(
                stringResource(R.string.custom_preview_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            )
        }

        // Тема: null — «как у зрителя», поэтому отдельная первая строка.
        // При ID-картах тему решает режим, а не профиль (спека §7) — секцию не показываем
        if (!org.visorlink.app.ui.idcard.LocalIdModeState.current.enabled) VlSettingsSection(title = stringResource(R.string.custom_section_theme)) {
            val options: List<AppTheme?> = listOf(null) + AppTheme.selectableEntries
            options.forEachIndexed { i, theme ->
                VlOptionRow(
                    icon = if (theme == null) Icons.Default.PersonOutline else Icons.Default.Palette,
                    label = theme?.displayName() ?: stringResource(R.string.custom_option_viewer),
                    desc = if (theme == null) stringResource(R.string.custom_theme_viewer_desc) else null,
                    selected = appearance.theme == theme,
                    onClick = { onChange { it.copy(theme = theme) } },
                    index = i,
                    total = options.size,
                )
            }
        }

        VlSettingsSection(title = stringResource(R.string.custom_section_accent)) {
            val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
            var showPicker by remember { mutableStateOf(false) }
            // Свой цвет: HEX задан и не совпадает с цветом выбранного пресета
            val isCustom = appearance.accentHex != null &&
                !appearance.accentHex.equals(ProfileAppearance.hexOf(appearance.accent), ignoreCase = true)
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ColorPreset.entries.forEach { preset ->
                    ColorPresetCircle(
                        preset = preset,
                        // DEFAULT в модели хранится как null — «акцент зрителя»
                        isSelected = !isCustom && (appearance.accent ?: ColorPreset.DEFAULT) == preset,
                        isDark = isDark,
                        onClick = {
                            onChange {
                                val chosen = preset.takeIf { p -> p != ColorPreset.DEFAULT }
                                // accentHex пишем вместе с пресетом, иначе веб покажет старый цвет; «по умолчанию» — удаляем
                                it.copy(accent = chosen, accentHex = ProfileAppearance.hexOf(chosen))
                            }
                        },
                    )
                }
                CustomColorCircle(
                    color = if (isCustom) appearance.accentHexColor else null,
                    isSelected = isCustom,
                    onClick = { showPicker = true },
                )
            }
            if (showPicker) {
                VlColorPickerDialog(
                    initial = appearance.accentHexColor
                        ?: appearance.accent?.seedColor
                        ?: MaterialTheme.colorScheme.primary,
                    onDismiss = { showPicker = false },
                    onConfirm = { hex ->
                        showPicker = false
                        onChange { it.copy(accentHex = hex) }
                    },
                )
            }
        }

        VlSettingsSection(title = stringResource(R.string.custom_section_font)) {
            val fonts: List<ProfileFont?> = listOf(null) + ProfileFont.entries
            fonts.forEachIndexed { i, font ->
                VlOptionRow(
                    icon = Icons.Default.TextFields,
                    label = fontName(font),
                    selected = appearance.font == font,
                    onClick = { onChange { it.copy(font = font) } },
                    index = i,
                    total = fonts.size,
                )
            }
        }

        VlSettingsSection(title = stringResource(R.string.custom_section_layout)) {
            VlSegmentedControl(
                labels = listOf(
                    stringResource(R.string.custom_layout_default),
                    stringResource(R.string.custom_layout_compact),
                ),
                selectedIndex = ProfileLayout.entries.indexOf(appearance.layout),
                onSelected = { i -> onChange { it.copy(layout = ProfileLayout.entries[i]) } },
                modifier = Modifier.padding(16.dp),
            )
        }

        VlSettingsSection(title = stringResource(R.string.custom_section_media)) {
            MediaItem(
                icon = Icons.Default.Image,
                title = stringResource(R.string.custom_media_background),
                isSet = appearance.backgroundUrl != null,
                isUploading = uploading == AppearanceUpload.BACKGROUND,
                enabled = uploading == null,
                onPick = onPickBackground,
                onRemove = { onChange { it.copy(backgroundUrl = null) } },
                index = 0,
            )
            MediaItem(
                icon = Icons.Default.Gif,
                title = stringResource(R.string.custom_media_banner),
                isSet = appearance.bannerUrl != null,
                isUploading = uploading == AppearanceUpload.BANNER,
                enabled = uploading == null,
                onPick = onPickBanner,
                onRemove = { onChange { it.copy(bannerUrl = null) } },
                index = 1,
            )
        }
    }
}

@Composable
private fun MediaItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    isSet: Boolean,
    isUploading: Boolean,
    enabled: Boolean,
    onPick: () -> Unit,
    onRemove: () -> Unit,
    index: Int,
) {
    VlSettingsItem(
        icon = icon,
        title = title,
        subtitle = stringResource(
            when {
                isUploading -> R.string.custom_media_uploading
                isSet -> R.string.custom_media_set
                else -> R.string.custom_media_none
            }
        ),
        onClick = if (enabled) onPick else null,
        index = index,
        trailing = {
            when {
                isUploading -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                isSet -> IconButton(onClick = onRemove, enabled = enabled) {
                    Icon(Icons.Default.Close, stringResource(R.string.custom_media_remove))
                }
            }
        },
    )
}

@Composable
private fun fontName(font: ProfileFont?): String = stringResource(
    when (font) {
        null -> R.string.custom_option_viewer
        ProfileFont.MONO -> R.string.custom_font_mono
        ProfileFont.SERIF -> R.string.custom_font_serif
        ProfileFont.ROUNDED -> R.string.custom_font_rounded
    }
)

/**
 * Мини-карточка профиля. Рисуется внутри [ProfileAppearanceTheme], поэтому
 * тема, акцент и шрифт берутся из MaterialTheme, а фон и баннер — из [appearance].
 */
@Composable
fun ProfilePreview(
    profile: UserProfile,
    appearance: ProfileAppearance,
    modifier: Modifier = Modifier,
) {
    val compact = appearance.layout == ProfileLayout.COMPACT
    VlSurface(modifier = modifier.fillMaxWidth()) {
        Box {
            appearance.backgroundUrl?.let { url ->
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                    alpha = 0.35f,
                )
            }
            Column(Modifier.fillMaxWidth()) {
                appearance.bannerUrl?.let { url ->
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentScale = ContentScale.Crop,
                    )
                }
                val avatar = @Composable {
                    AvatarWithPresence(
                        avatarUrl = profile.avatarUrl,
                        displayName = profile.displayName,
                        isOnline = true,
                        size = if (compact) 44.dp else 56.dp,
                    )
                }
                val names = @Composable { align: Alignment.Horizontal ->
                    Column(horizontalAlignment = align) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                profile.displayName.ifBlank { profile.username },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            appearance.emojis?.let { Text(" $it", style = MaterialTheme.typography.titleMedium) }
                        }
                        Text(
                            "@${profile.username}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (compact) {
                    Row(
                        Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        avatar()
                        names(Alignment.Start)
                    }
                } else {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        avatar()
                        names(Alignment.CenterHorizontally)
                    }
                }
                // Кнопка показывает акцент — главное, что меняет пресет
                VlButton(
                    onClick = {},
                    hapticEnabled = false,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp).fillMaxWidth(),
                ) { Text(stringResource(R.string.custom_preview_button)) }
            }
        }
    }
}
