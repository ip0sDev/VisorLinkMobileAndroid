package org.visorlink.app.ui.screens.settings

import android.app.TimePickerDialog
import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.visorlink.app.BuildConfig
import org.visorlink.app.R
import org.visorlink.app.data.model.*
import org.visorlink.app.data.model.flags.AppFlags
import org.visorlink.app.data.repository.FlagsRepository
import org.visorlink.app.data.repository.UserRepository
import org.visorlink.app.ui.components.*
import org.visorlink.app.ui.theme.*
import org.visorlink.app.utils.AppLanguage
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.StealthManager
import org.visorlink.app.utils.UpdateManager
import org.visorlink.app.utils.rememberHaptic
import java.util.Locale

/**
 * Хаб Профиля и Настроек под флагом `vl_ui_expirement_2612` (V2 — «спокойная выразительность»):
 * - выразительная Hero-карточка профиля с баннером и фоном;
 * - компактный Bento-ряд (PRO / ID-карта / Сигнал) в одну линию;
 * - 3-сегментный переключатель светлой/тёмной темы в один тап;
 * - 6 логичных секций без визуального мусора и с выходом в самом низу.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExperimentSettingsContent(
    padding: PaddingValues,
    asTab: Boolean,
    signalInNavbar: Boolean,
    profile: UserProfile?,
    flags: AppFlags,
    currentTheme: AppTheme,
    currentMode: ThemeMode,
    currentPreset: ColorPreset,
    hapticEnabled: Boolean,
    notifEnabled: Boolean,
    currentLang: AppLanguage,
    showDebugIds: Boolean,
    winterThemeEnabled: Boolean,
    isStealthEnabled: Boolean,
    hasStealthPin: Boolean,
    isStealthBiometricEnabled: Boolean,
    telegramLinked: Boolean,
    devSettingsVisible: Boolean,
    versionString: String,
    themeViewModel: ThemeViewModel,
    userRepository: UserRepository,
    flagsRepository: FlagsRepository,
    security: AccountSecurityViewModel,
    stealthManager: StealthManager,
    scope: CoroutineScope,
    onOpenProfile: () -> Unit,
    onOpenPro: () -> Unit,
    onOpenSignal: () -> Unit,
    wrappedAvailable: Boolean = false,
    wrappedYear: Int = org.visorlink.app.data.model.WRAPPED_YEAR,
    onOpenWrapped: () -> Unit = {},
    onOpenCustomization: () -> Unit,
    onOpenIdCard: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenCacheSettings: () -> Unit,
    onOpenStorageManager: () -> Unit,
    onOpenSessions: () -> Unit,
    onOpenBots: () -> Unit,
    onOpenStatus: () -> Unit,
    onOpenAegisDebug: () -> Unit,
    onOpenFlagFlipper: () -> Unit,
    onOpenAnimationTest: () -> Unit,
    onNavigateToAppCheckDiagnostic: () -> Unit,
    onStealthEnabledChange: (Boolean) -> Unit,
    onStealthBiometricChange: (Boolean) -> Unit,
    onRequestStealthSetup: () -> Unit,
    onRequestStealthDisable: () -> Unit,
    onRequestStealthChangePin: () -> Unit,
    onRequestChangePassword: () -> Unit,
    onRequestTelegramLink: () -> Unit,
    onRequestChannelDialog: () -> Unit,
    onRequestBugReport: () -> Unit,
    onRequestLegalDialog: () -> Unit,
    onVersionTap: () -> Unit,
    onHideDevSettings: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val cs = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current
    val isM3E = LocalUiExperiment2613.current

    val discoverEnabled by themeViewModel.discoverEnabled.collectAsStateWithLifecycle()
    val musicEnabled by themeViewModel.musicEnabled.collectAsStateWithLifecycle()
    val compactChatList by themeViewModel.compactChatList.collectAsStateWithLifecycle()
    val idModeState = org.visorlink.app.ui.idcard.LocalIdModeState.current

    var showThemeSheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }

    val themeLabel = when (currentTheme) {
        AppTheme.BIOLUME -> "Biolume"
        AppTheme.MATERIAL3_EXPRESSIVE -> "Material 3"
        AppTheme.FORGE_PROTOGEN -> "Forge (Protogen)"
        AppTheme.FORGE_BEAST -> "Forge (Beast)"
        else -> currentTheme.name
    }
    val langLabel = when (currentLang) {
        AppLanguage.SYSTEM -> stringResource(R.string.settings_language_system)
        AppLanguage.EN -> stringResource(R.string.settings_language_en)
        AppLanguage.RU -> stringResource(R.string.settings_language_ru)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(padding.calculateTopPadding() + 8.dp))

        // ── 0. Hero-карточка Профиля + Bento-ряд (PRO / ID-карта / Сигнал) ───
        profile?.let { p ->
            UserProfileTheme(profile = p, currentUser = p, applyAccentHex = true) {
                val appearance = ProfileAppearance.resolve(owner = p, viewer = p)
                val pcs = MaterialTheme.colorScheme
                val isDarkHero = pcs.surface.luminance() < 0.5f
                val heroInteraction = remember { MutableInteractionSource() }
                val heroPressed by heroInteraction.collectIsPressedAsState()
                val m3eHeroCorner by animateDpAsState(
                    targetValue = if (heroPressed) 18.dp else 32.dp,
                    animationSpec = spring(dampingRatio = 0.70f, stiffness = 460f),
                    label = "profile_hero_m3e_corner"
                )
                val heroShape = if (isM3E && !heroPressed && m3eHeroCorner == 32.dp) {
                    RoundedCornerShape(32.dp)
                } else {
                    RoundedCornerShape(if (isM3E) m3eHeroCorner else 26.dp)
                }
                val heroScale by animateFloatAsState(
                    targetValue = if (heroPressed) (if (isM3E) 0.975f else 0.985f) else 1f,
                    animationSpec = spring(dampingRatio = if (isM3E) 0.72f else 0.85f, stiffness = 520f),
                    label = "profile_hero_scale"
                )
                val heroBg = if (isM3E) {
                    pcs.primaryContainer.copy(alpha = if (isDarkHero) 0.42f else 0.55f)
                } else {
                    (if (isDarkHero) pcs.surfaceContainer else pcs.surfaceContainerLowest).copy(
                        alpha = if (isDarkHero) 0.78f else 0.88f
                    )
                }

                // Hero-блок профиля: Editorial Glass с мягкой глубиной (2612) или тональный M3E с фирменным бликом (2613)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .then(
                            if (heroScale != 1f) Modifier.graphicsLayer {
                                scaleX = heroScale
                                scaleY = heroScale
                            } else Modifier
                        )
                        .shadow(
                            elevation = if (isM3E) 6.dp else 10.dp,
                            shape = heroShape,
                            ambientColor = pcs.primary.copy(alpha = if (isM3E) 0.24f else 0.22f),
                            spotColor = Color.Black.copy(alpha = if (isDarkHero) 0.36f else 0.18f)
                        )
                        .clip(heroShape)
                        .then(
                            if (isM3E) {
                                Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                pcs.primaryContainer.copy(alpha = if (isDarkHero) 0.48f else 0.62f),
                                                pcs.surfaceContainerHigh.copy(alpha = if (isDarkHero) 0.82f else 0.90f)
                                            )
                                        ),
                                        heroShape
                                    )
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = if (isDarkHero) 0.06f else 0.36f),
                                                Color.Transparent
                                            )
                                        ),
                                        heroShape
                                    )
                                    .border(
                                        1.dp,
                                        Brush.verticalGradient(
                                            listOf(
                                                pcs.primary.copy(alpha = if (isDarkHero) 0.34f else 0.26f),
                                                pcs.outlineVariant.copy(alpha = 0.14f)
                                            )
                                        ),
                                        heroShape
                                    )
                            } else {
                                Modifier
                                    .background(heroBg, heroShape)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = if (isDarkHero) 0.06f else 0.40f),
                                                Color.Transparent
                                            )
                                        ),
                                        heroShape
                                    )
                                    .border(
                                        1.dp,
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = if (isDarkHero) 0.18f else 0.90f),
                                                pcs.outlineVariant.copy(alpha = 0.16f)
                                            )
                                        ),
                                        heroShape
                                    )
                            }
                        )
                        .clickable(
                            interactionSource = heroInteraction,
                            indication = null
                        ) {
                            haptic.perform(HapticType.CLICK, hapticEnabled)
                            onOpenProfile()
                        }
                ) {
                    appearance.backgroundUrl?.let { url ->
                        AsyncImage(
                            model = url,
                            contentDescription = null,
                            modifier = Modifier.matchParentSize(),
                            contentScale = ContentScale.Crop,
                            alpha = 0.26f,
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val avatarOuterSize = if (isM3E) 92.dp else 88.dp
                        val avatarInnerSize = if (isM3E) 84.dp else 81.dp
                        // Круглое градиентное кольцо строго повторяет форму круглого AvatarWithPresence
                        Box(
                            modifier = Modifier
                                .size(avatarOuterSize)
                                .shadow(
                                    elevation = if (isM3E) 10.dp else 8.dp,
                                    shape = CircleShape,
                                    ambientColor = pcs.primary.copy(alpha = 0.36f),
                                    spotColor = pcs.primary.copy(alpha = 0.24f)
                                )
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(pcs.primary, pcs.tertiary)),
                                    CircleShape
                                )
                                .padding(if (isM3E) 3.dp else 2.5.dp)
                                .background(pcs.surface, CircleShape)
                                .padding(if (isM3E) 1.5.dp else 1.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AvatarWithPresence(
                                avatarUrl = p.avatarUrl,
                                displayName = p.displayName.ifEmpty { p.username },
                                isOnline = false,
                                size = avatarInnerSize
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = p.displayName.ifEmpty { p.username } + (appearance.emojis?.let { " $it" } ?: ""),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = if (isM3E) FontWeight.Black else FontWeight.ExtraBold,
                                fontSize = if (isM3E) 24.sp else 22.sp
                            ),
                            color = pcs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = CircleShape,
                            color = if (isM3E) pcs.tertiaryContainer else pcs.primary.copy(alpha = 0.13f)
                        ) {
                            Text(
                                text = "@${p.username}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isM3E) pcs.onTertiaryContainer else pcs.primary,
                                fontWeight = if (isM3E) FontWeight.Bold else FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        if (p.bio?.isNotBlank() == true) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = p.bio,
                                style = MaterialTheme.typography.bodySmall,
                                color = pcs.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (isM3E) pcs.surfaceContainerLowest.copy(alpha = 0.85f)
                                else pcs.surfaceContainerHigh.copy(alpha = 0.80f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.action_edit),
                            tint = if (isM3E) pcs.onSurface else pcs.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Bento-ряд быстрых карточек: PRO + ID-карта + Сигнал в одну компактную линию
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val isProActive = p.isProActive()
                BentoQuickTile(
                    icon = Icons.Rounded.WorkspacePremium,
                    accent = Color(0xFFC5A059),
                    title = "PRO",
                    subtitle = if (isProActive) "Активен" else "Открыть",
                    highlighted = isProActive,
                    m3eContainerColor = cs.tertiaryContainer,
                    m3eContentColor = cs.onTertiaryContainer,
                    onClick = {
                        haptic.perform(HapticType.CLICK, hapticEnabled)
                        onOpenPro()
                    },
                    modifier = Modifier.weight(1f)
                )

                if (idModeState.enabled) {
                    BentoQuickTile(
                        icon = Icons.Rounded.Badge,
                        accent = VlCategoryTint.Emerald,
                        title = stringResource(R.string.idcard_title),
                        subtitle = "Режим",
                        m3eContainerColor = cs.secondaryContainer,
                        m3eContentColor = cs.onSecondaryContainer,
                        onClick = {
                            haptic.perform(HapticType.CLICK, hapticEnabled)
                            onOpenIdCard()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!signalInNavbar) {
                    BentoQuickTile(
                        icon = IcSignal,
                        accent = if (p.streak > 0) VlTheme.tokens.status.warning else cs.primary,
                        title = stringResource(R.string.signal_title),
                        subtitle = if (p.streak > 0) "${p.streak} дн." else "Вехи",
                        m3eContainerColor = cs.primaryContainer,
                        m3eContentColor = cs.onPrimaryContainer,
                        onClick = {
                            haptic.perform(HapticType.CLICK, hapticEnabled)
                            onOpenSignal()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // ── 1. Оформление ─────────────────────────────────────────────────────
        VlSettingsSection(title = stringResource(R.string.settings_appearance_section)) {
            // Быстрый 3-сегментный переключатель тёмной/светлой темы в один тап
            ThemeModeSegmentedRow(
                currentMode = currentMode,
                onSelect = { mode ->
                    haptic.perform(HapticType.SELECTION, hapticEnabled)
                    themeViewModel.setThemeMode(mode)
                }
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(0.5.dp)
                    .background(cs.outlineVariant.copy(alpha = 0.12f))
            )

            if (!idModeState.enabled) {
                VlSettingsItem(
                    icon = Icons.Rounded.Layers,
                    iconColor = cs.primary,
                    title = stringResource(R.string.settings_style_row_title),
                    index = 0,
                    total = 4,
                    trailing = { ValueChevron(themeLabel) },
                    onClick = { showThemeSheet = true }
                )
            }

            // Компактная строка выбора акцента (только в Biolume / M3E)
            if (!currentTheme.isForgeV2 && idModeState.theme.style != org.visorlink.app.data.idcard.ModeStyle.FORGE) {
                val profileAccent = profile?.proAccent()
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ColorPreset.entries.forEach { preset ->
                            CompactAccentDot(
                                preset = preset,
                                isSelected = currentPreset == preset,
                                defaultColor = profileAccent,
                                onClick = {
                                    haptic.perform(HapticType.CLICK, hapticEnabled)
                                    themeViewModel.setColorPreset(preset)
                                }
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(0.5.dp)
                            .background(cs.outlineVariant.copy(alpha = 0.12f))
                    )
                }
            }

            VlSettingsItem(
                icon = Icons.Rounded.Brush,
                iconColor = Color(0xFFC5A059),
                title = stringResource(R.string.settings_custom_design_title),
                subtitle = stringResource(R.string.settings_custom_design_sub),
                index = 1,
                total = if (flags.winterTheme) 4 else 3,
                onClick = {
                    if (profile?.isProActive() == true) onOpenCustomization()
                    else Toast.makeText(context, context.getString(R.string.settings_custom_pro_only), Toast.LENGTH_SHORT).show()
                }
            )

            VlSettingsItem(
                icon = Icons.Rounded.HideImage,
                iconColor = cs.onSurfaceVariant,
                title = stringResource(R.string.settings_custom_hide_title),
                subtitle = stringResource(R.string.settings_custom_hide_sub),
                index = 2,
                total = if (flags.winterTheme) 4 else 3,
                trailing = {
                    VlSwitch(
                        checked = profile?.ignoreCustomizations ?: false,
                        onCheckedChange = { v -> scope.launch { userRepository.updateIgnoreCustomizations(v) } }
                    )
                }
            )

            if (flags.winterTheme) {
                val isRuWinter = !LocalConfiguration.current.locales[0].language.equals("en", ignoreCase = true)
                VlSettingsItem(
                    icon = Icons.Rounded.AcUnit,
                    iconColor = Color(0xFF4FD8F7),
                    title = if (isRuWinter) "Зимнее оформление" else "Winter Edition",
                    subtitle = if (isRuWinter) "Морозная палитра, снег и гирлянда" else "Frosted palette, snow and garland",
                    index = 3,
                    total = 4,
                    trailing = {
                        VlSwitch(
                            checked = winterThemeEnabled,
                            onCheckedChange = { enabled ->
                                haptic.perform(HapticType.CLICK, hapticEnabled)
                                themeViewModel.setWinterThemeEnabled(enabled)
                                if (enabled) {
                                    WinterSoundSynth.playFestiveChord()
                                    WinterFxBus.triggerFireworks(count = 28)
                                }
                            }
                        )
                    }
                )
            }
        }

        // ── 2. Чаты и интерфейс ───────────────────────────────────────────────
        val hasDiaryReminder = profile?.diaryEnabled == true
        val chatsTotal = if (hasDiaryReminder) 9 else 8
        VlSettingsSection(title = stringResource(R.string.settings_chats_interface_section)) {
            VlSettingsItem(
                icon = Icons.Rounded.Folder,
                iconColor = VlCategoryTint.Blue,
                title = stringResource(R.string.settings_chat_folders_title),
                subtitle = stringResource(R.string.settings_chat_folders_desc),
                index = 0,
                total = chatsTotal,
                onClick = onOpenFolders
            )
            VlSettingsItem(
                icon = Icons.Rounded.ViewAgenda,
                iconColor = VlCategoryTint.Indigo,
                title = stringResource(R.string.settings_compact_chats_title),
                subtitle = stringResource(R.string.settings_compact_chats_sub),
                index = 1,
                total = chatsTotal,
                trailing = {
                    VlSwitch(
                        checked = compactChatList,
                        onCheckedChange = {
                            haptic.perform(HapticType.SELECTION, hapticEnabled)
                            themeViewModel.setCompactChatList(it)
                        }
                    )
                }
            )
            VlSettingsItem(
                icon = Icons.Rounded.NotificationsActive,
                iconColor = VlCategoryTint.Amber,
                title = stringResource(R.string.settings_push_title),
                index = 2,
                total = chatsTotal,
                trailing = { VlSwitch(checked = notifEnabled, onCheckedChange = { themeViewModel.setNotifications(it) }) }
            )
            VlSettingsItem(
                icon = Icons.Rounded.Vibration,
                iconColor = VlCategoryTint.Pink,
                title = stringResource(R.string.settings_haptic_title),
                index = 3,
                total = chatsTotal,
                trailing = { VlSwitch(checked = hapticEnabled, onCheckedChange = { themeViewModel.setHaptic(it) }) }
            )
            VlSettingsItem(
                icon = Icons.Rounded.Language,
                iconColor = VlCategoryTint.Teal,
                title = stringResource(R.string.settings_section_language),
                index = 4,
                total = chatsTotal,
                trailing = { ValueChevron(langLabel) },
                onClick = { showLanguageSheet = true }
            )
            VlSettingsItem(
                icon = Icons.Rounded.Explore,
                iconColor = VlCategoryTint.Emerald,
                title = "Discover (Лента)",
                subtitle = "Вкладка глобальной ленты в навбаре",
                index = 5,
                total = chatsTotal,
                trailing = { VlSwitch(checked = discoverEnabled, onCheckedChange = { themeViewModel.setDiscoverEnabled(it) }) }
            )
            VlSettingsItem(
                icon = Icons.Rounded.Audiotrack,
                iconColor = VlCategoryTint.Pink,
                title = stringResource(R.string.music_settings_title),
                subtitle = stringResource(R.string.music_settings_desc),
                index = 6,
                total = chatsTotal,
                trailing = { VlSwitch(checked = musicEnabled, onCheckedChange = { themeViewModel.setMusicEnabled(it) }) }
            )
            VlSettingsItem(
                icon = Icons.Rounded.MenuBook,
                iconColor = cs.primary,
                title = stringResource(R.string.diary_enable_title),
                subtitle = stringResource(R.string.diary_enable_sub),
                index = 7,
                total = chatsTotal,
                trailing = {
                    VlSwitch(
                        checked = profile?.diaryEnabled ?: false,
                        onCheckedChange = { v ->
                            haptic.perform(HapticType.SELECTION, hapticEnabled)
                            val uid = profile?.uid ?: return@VlSwitch
                            userRepository.updateDiaryEnabled(uid, v)
                        }
                    )
                }
            )
            if (hasDiaryReminder) {
                VlSettingsItem(
                    icon = Icons.Rounded.Schedule,
                    iconColor = VlCategoryTint.Amber,
                    title = stringResource(R.string.diary_reminders_title),
                    subtitle = stringResource(R.string.diary_reminders_sub, profile?.diaryReminderTime ?: "21:00"),
                    index = 8,
                    total = chatsTotal,
                    onClick = {
                        val parts = (profile?.diaryReminderTime ?: "21:00").split(":")
                        TimePickerDialog(
                            context,
                            { _, h, m ->
                                val time = String.format(Locale.US, "%02d:%02d", h, m)
                                scope.launch {
                                    val currentReminders = profile?.diaryRemindersEnabled ?: false
                                    userRepository.updateDiaryReminders(currentReminders, time)
                                }
                            },
                            parts[0].toInt(),
                            parts[1].toInt(),
                            true
                        ).show()
                    },
                    trailing = {
                        VlSwitch(
                            checked = profile?.diaryRemindersEnabled ?: false,
                            onCheckedChange = { v ->
                                haptic.perform(HapticType.SELECTION, hapticEnabled)
                                scope.launch {
                                    val currentTime = profile?.diaryReminderTime ?: "21:00"
                                    userRepository.updateDiaryReminders(v, currentTime)
                                }
                            }
                        )
                    }
                )
            }
        }

        // ── 3. Конфиденциальность и вход ──────────────────────────────────────
        VlSettingsSection(title = stringResource(R.string.settings_privacy_security_section)) {
            TwoFactorItems(profile, security)
            VlSettingsItem(
                icon = Icons.Rounded.Devices,
                iconColor = VlCategoryTint.Emerald,
                title = stringResource(R.string.settings_sessions_title),
                subtitle = stringResource(R.string.settings_sessions_sub),
                onClick = onOpenSessions
            )
            SignInMethodsItems(security, onChangePassword = onRequestChangePassword)
            VlSettingsItem(
                icon = IcTelegram,
                iconColor = VlCategoryTint.Telegram,
                title = if (telegramLinked) stringResource(
                    R.string.settings_tg_linked,
                    profile?.telegramAccount ?: profile?.tg_username?.let { "@$it" }.orEmpty()
                ) else stringResource(R.string.settings_tg_link),
                subtitle = if (telegramLinked) stringResource(R.string.settings_tg_linked_sub)
                else stringResource(R.string.settings_tg_binding_subtitle),
                onClick = {
                    if (telegramLinked) security.unbindTelegram() else onRequestTelegramLink()
                }
            )
            VlSettingsItem(
                icon = Icons.Rounded.VisibilityOff,
                iconColor = VlCategoryTint.Violet,
                title = stringResource(R.string.settings_stealth_title),
                subtitle = if (isStealthEnabled) stringResource(R.string.settings_stealth_sub_on)
                else stringResource(R.string.settings_stealth_sub_off),
                trailing = {
                    VlSwitch(
                        checked = isStealthEnabled,
                        onCheckedChange = { enable ->
                            if (enable) {
                                if (hasStealthPin) {
                                    stealthManager.setEnabled(true)
                                    onStealthEnabledChange(true)
                                } else {
                                    onRequestStealthSetup()
                                }
                            } else {
                                onRequestStealthDisable()
                            }
                        }
                    )
                }
            )
            if (hasStealthPin) {
                VlSettingsItem(
                    icon = Icons.Rounded.Password,
                    iconColor = VlCategoryTint.Indigo,
                    title = stringResource(R.string.settings_stealth_change_pin),
                    subtitle = stringResource(R.string.settings_stealth_change_pin_sub),
                    onClick = onRequestStealthChangePin
                )
            }
            if (hasStealthPin && isStealthEnabled) {
                VlSettingsItem(
                    icon = Icons.Rounded.Fingerprint,
                    iconColor = VlCategoryTint.Teal,
                    title = stringResource(R.string.settings_stealth_biometric),
                    subtitle = stringResource(R.string.settings_stealth_biometric_sub),
                    trailing = {
                        VlSwitch(
                            checked = isStealthBiometricEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    val canAuth = BiometricManager.from(context)
                                        .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                                    if (canAuth == BiometricManager.BIOMETRIC_SUCCESS) {
                                        stealthManager.setBiometricUnlockEnabled(true)
                                        onStealthBiometricChange(true)
                                        haptic.perform(HapticType.SUCCESS, hapticEnabled)
                                    } else {
                                        Toast.makeText(context, context.getString(R.string.stealth_biometric_unavailable), Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    stealthManager.setBiometricUnlockEnabled(false)
                                    onStealthBiometricChange(false)
                                }
                            }
                        )
                    }
                )
            }
        }

        // ── 4. Данные и сервисы ───────────────────────────────────────────────
        val baseDataTotal = if (UpdateManager.isSupported) 6 else 3
        val dataTotal = if (wrappedAvailable) baseDataTotal + 1 else baseDataTotal
        val dataOffset = if (wrappedAvailable) 1 else 0
        VlSettingsSection(title = stringResource(R.string.settings_data_services_section)) {
            if (wrappedAvailable) {
                VlSettingsItem(
                    icon = Icons.Rounded.AutoAwesome,
                    iconColor = VlCategoryTint.Amber,
                    title = stringResource(R.string.settings_wrapped_title, wrappedYear),
                    subtitle = stringResource(R.string.settings_wrapped_sub),
                    index = 0,
                    total = dataTotal,
                    onClick = onOpenWrapped
                )
            }
            VlSettingsItem(
                icon = Icons.Rounded.CleaningServices,
                iconColor = VlCategoryTint.Blue,
                title = stringResource(R.string.settings_cache_title),
                index = 0 + dataOffset,
                total = dataTotal,
                onClick = onOpenCacheSettings
            )
            VlSettingsItem(
                icon = Icons.Rounded.CloudQueue,
                iconColor = VlCategoryTint.Blue,
                title = stringResource(R.string.storage_title),
                index = 1 + dataOffset,
                total = dataTotal,
                onClick = onOpenStorageManager
            )
            VlSettingsItem(
                icon = Icons.Rounded.SmartToy,
                iconColor = VlCategoryTint.Violet,
                title = stringResource(R.string.bots_title),
                subtitle = stringResource(R.string.bots_subtitle),
                index = 2 + dataOffset,
                total = dataTotal,
                onClick = onOpenBots
            )
            if (UpdateManager.isSupported) {
                VlSettingsItem(
                    icon = Icons.Rounded.Storefront,
                    iconColor = VlCategoryTint.Indigo,
                    title = "Ipos Store",
                    subtitle = if (UpdateManager.isStoreInstalled()) "Клиент установлен (фоновые обновления)" else "Не установлен (нажмите для скачивания)",
                    index = 3 + dataOffset,
                    total = dataTotal,
                    onClick = {
                        if (!UpdateManager.isStoreInstalled()) {
                            UpdateManager.openStoreDownload()
                        }
                    }
                )
                val channelSubtitle = when (UpdateManager.getSavedChannel(context)) {
                    "release" -> stringResource(R.string.settings_update_channel_release)
                    "beta" -> stringResource(R.string.settings_update_channel_beta)
                    "nightly" -> stringResource(R.string.settings_update_channel_nightly)
                    else -> UpdateManager.getSavedChannel(context)
                }
                VlSettingsItem(
                    icon = Icons.Rounded.Science,
                    iconColor = VlCategoryTint.Indigo,
                    title = stringResource(R.string.settings_update_channel),
                    subtitle = channelSubtitle,
                    index = 4 + dataOffset,
                    total = dataTotal,
                    onClick = onRequestChannelDialog
                )
                VlSettingsItem(
                    icon = Icons.Rounded.Sync,
                    iconColor = VlCategoryTint.Emerald,
                    title = stringResource(R.string.settings_check_updates),
                    subtitle = stringResource(R.string.settings_check_updates_sub),
                    index = 5 + dataOffset,
                    total = dataTotal,
                    onClick = {
                        haptic.perform(HapticType.SUCCESS, hapticEnabled)
                        Toast.makeText(context, context.getString(R.string.settings_checking_updates), Toast.LENGTH_SHORT).show()
                        scope.launch {
                            UpdateManager.checkUpdate(context) { isAvailable, msg ->
                                if (!isAvailable && UpdateManager.isStoreInstalled()) {
                                    Toast.makeText(context, context.getString(R.string.settings_up_to_date), Toast.LENGTH_SHORT).show()
                                } else if (msg != null) {
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                )
            }
        }

        // ── 5. Настройки разработчика (по 5 тапам на версию) ─────────────────
        if (devSettingsVisible) {
            DevSettingsSection(
                onNavigateToAppCheckDiagnostic = onNavigateToAppCheckDiagnostic,
                onOpenAnimationTest = onOpenAnimationTest,
                onOpenAegisDebug = onOpenAegisDebug,
                onOpenFlagFlipper = onOpenFlagFlipper,
                showFlagFlipper = flags.testFlag || BuildConfig.DEBUG,
                showDebugIds = showDebugIds,
                onToggleDebugIds = { themeViewModel.setShowDebugIds(it) },
                versionString = versionString,
                clientFlagsId = remember(flags) { flagsRepository.getClientFlagsId() },
                hapticEnabled = hapticEnabled,
                onHide = onHideDevSettings,
            )
        }

        // ── 6. О приложении ───────────────────────────────────────────────────
        VlSettingsSection(title = "О приложении") {
            VlSettingsItem(
                icon = Icons.Rounded.BugReport,
                iconColor = cs.error,
                title = stringResource(R.string.settings_bug_report_title),
                subtitle = stringResource(R.string.settings_bug_report_subtitle),
                index = 0,
                total = 5,
                onClick = onRequestBugReport
            )
            VlSettingsItem(
                icon = Icons.Rounded.HealthAndSafety,
                iconColor = cs.primary,
                title = "Статус системы",
                subtitle = "Доступность сервисов VisorLink",
                index = 1,
                total = 5,
                onClick = onOpenStatus
            )
            VlSettingsItem(
                icon = Icons.Rounded.Gavel,
                iconColor = cs.primary,
                title = "Правовая информация",
                subtitle = "Условия использования и конфиденциальность",
                index = 2,
                total = 5,
                onClick = onRequestLegalDialog
            )
            VlSettingsItem(
                icon = Icons.Rounded.OpenInBrowser,
                iconColor = cs.primary,
                title = "Политика конфиденциальности онлайн",
                subtitle = "https://visorlink.org",
                index = 3,
                total = 5,
                onClick = { uriHandler.openUri("https://visorlink.org") }
            )
            VlSettingsItem(
                icon = Icons.Rounded.Info,
                title = "VisorLink",
                subtitle = "Версия $versionString",
                index = 4,
                total = 5,
                onClick = onVersionTap
            )
        }

        // ── Нижний блок аккаунта (Выйти / Удалить аккаунт) ────────────────────
        VlSettingsSection(title = stringResource(R.string.settings_section_account)) {
            VlSettingsItem(
                icon = Icons.AutoMirrored.Rounded.Logout,
                iconColor = cs.error,
                title = stringResource(R.string.settings_logout),
                isDestructive = true,
                index = 0,
                total = 2,
                onClick = onRequestLogout
            )
            VlSettingsItem(
                icon = Icons.Rounded.DeleteForever,
                iconColor = cs.error,
                title = stringResource(R.string.settings_delete_account_title),
                subtitle = stringResource(R.string.settings_delete_account_subtitle),
                isDestructive = true,
                index = 1,
                total = 2,
                onClick = onRequestDeleteAccount
            )
        }

        Spacer(Modifier.height(padding.calculateBottomPadding() + if (asTab) 108.dp else 32.dp))
    }

    // ── Шторка выбора стиля интерфейса ────────────────────────────────────────
    if (showThemeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showThemeSheet = false },
            containerColor = cs.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_style_row_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                VlOptionRow(
                    icon = Icons.Rounded.Layers,
                    label = "Biolume",
                    desc = stringResource(R.string.theme_biolume_desc),
                    selected = currentTheme == AppTheme.BIOLUME,
                    index = 0,
                    total = 4,
                    onClick = { themeViewModel.setTheme(AppTheme.BIOLUME); showThemeSheet = false }
                )
                VlOptionRow(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "Material 3 Expressive",
                    desc = stringResource(R.string.theme_m3e_desc),
                    selected = currentTheme == AppTheme.MATERIAL3_EXPRESSIVE,
                    index = 1,
                    total = 4,
                    onClick = { themeViewModel.setTheme(AppTheme.MATERIAL3_EXPRESSIVE); showThemeSheet = false }
                )
                VlOptionRow(
                    icon = Icons.Rounded.Memory,
                    label = "Forge (Protogen)",
                    desc = "Холодный неон, Clean Room днём",
                    selected = currentTheme == AppTheme.FORGE_PROTOGEN,
                    index = 2,
                    total = 4,
                    onClick = { themeViewModel.setTheme(AppTheme.FORGE_PROTOGEN); showThemeSheet = false }
                )
                VlOptionRow(
                    icon = Icons.Rounded.Memory,
                    label = "Forge (Beast)",
                    desc = "Тёплый янтарный неон",
                    selected = currentTheme == AppTheme.FORGE_BEAST,
                    index = 3,
                    total = 4,
                    onClick = { themeViewModel.setTheme(AppTheme.FORGE_BEAST); showThemeSheet = false }
                )
            }
        }
    }

    // ── Шторка выбора языка ───────────────────────────────────────────────────
    if (showLanguageSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLanguageSheet = false },
            containerColor = cs.surfaceContainerLowest,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 6.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(cs.onSurfaceVariant.copy(alpha = 0.32f))
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_section_language),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                )

                val langOptions = listOf(
                    Triple(AppLanguage.SYSTEM, stringResource(R.string.settings_language_system), null to Icons.Rounded.PhoneAndroid),
                    Triple(AppLanguage.EN, stringResource(R.string.settings_language_en), "EN" to Icons.Rounded.Translate),
                    Triple(AppLanguage.RU, stringResource(R.string.settings_language_ru), "RU" to Icons.Rounded.Translate),
                )

                langOptions.forEach { (lang, label, badgeAndIcon) ->
                    val isSelected = currentLang == lang
                    val (codeBadge, icon) = badgeAndIcon
                    val itemShape = RoundedCornerShape(20.dp)

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(itemShape)
                            .clickable {
                                themeViewModel.setLanguage(lang)
                                showLanguageSheet = false
                            },
                        shape = itemShape,
                        color = if (isSelected) cs.primaryContainer.copy(alpha = 0.72f) else cs.surfaceContainerLow,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) cs.primary.copy(alpha = 0.45f) else cs.outlineVariant.copy(alpha = 0.35f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) cs.primary else cs.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                if (codeBadge != null) {
                                    Text(
                                        text = codeBadge,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Black,
                                        color = if (isSelected) cs.onPrimary else cs.onSurfaceVariant
                                    )
                                } else {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSelected) cs.onPrimary else cs.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/**
 * Компактная Bento-плитка быстрого доступа под профилем (PRO / ID-карта / Сигнал).
 */
@Composable
private fun BentoQuickTile(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    m3eContainerColor: Color? = null,
    m3eContentColor: Color? = null,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.surface.luminance() < 0.5f
    val isM3E = LocalUiExperiment2613.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = if (isM3E) 0.72f else 0.85f, stiffness = 540f),
        label = "bento_tile_scale"
    )
    // В M3E плитка меняет радиус скруглений при нажатии (24dp -> 14dp)
    val m3eCorner by animateDpAsState(
        targetValue = if (isPressed) 14.dp else 24.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "bento_tile_m3e_corner"
    )
    val shape = RoundedCornerShape(if (isM3E) m3eCorner else 20.dp)
    val bg = when {
        isM3E -> m3eContainerColor ?: cs.secondaryContainer
        highlighted -> accent.copy(alpha = if (isDark) 0.20f else 0.14f)
        else -> (if (isDark) cs.surfaceContainer else cs.surfaceContainerLowest).copy(alpha = if (isDark) 0.78f else 0.88f)
    }
    val m3eFg = m3eContentColor ?: cs.onSecondaryContainer
    val border = remember(highlighted, accent, isDark, cs.outlineVariant) {
        Brush.verticalGradient(
            listOf(
                if (highlighted) accent.copy(alpha = 0.42f) else Color.White.copy(alpha = if (isDark) 0.16f else 0.88f),
                if (highlighted) accent.copy(alpha = 0.16f) else cs.outlineVariant.copy(alpha = 0.14f)
            )
        )
    }

    Box(
        modifier = modifier
            .then(
                if (scale != 1f) Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                } else Modifier
            )
            .shadow(
                elevation = if (isPressed) 1.dp else if (isM3E) 4.dp else 6.dp,
                shape = shape,
                ambientColor = (if (isM3E) m3eFg else accent).copy(alpha = if (highlighted || isM3E) 0.22f else 0.12f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.32f else 0.14f)
            )
            .clip(shape)
            .background(bg, shape)
            .then(
                if (isM3E) {
                    Modifier
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isDark) 0.06f else 0.32f),
                                    Color.Transparent
                                )
                            ),
                            shape
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isDark) 0.14f else 0.65f),
                                    m3eFg.copy(alpha = 0.14f)
                                )
                            ),
                            shape
                        )
                } else Modifier.border(1.dp, border, shape)
            )
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(if (isM3E) CircleShape else RoundedCornerShape(11.dp))
                    .background(if (isM3E) m3eFg.copy(alpha = 0.14f) else accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (isM3E) m3eFg else accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    fontWeight = if (isM3E) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isM3E) m3eFg else cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = when {
                        isM3E -> m3eFg.copy(alpha = 0.78f)
                        highlighted -> accent
                        else -> cs.onSurfaceVariant
                    },
                    fontWeight = if (highlighted || isM3E) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * 3-сегментный переключатель тёмной/светлой темы в один тап.
 */
@Composable
private fun ThemeModeSegmentedRow(
    currentMode: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isM3E = LocalUiExperiment2613.current
    val modes = listOf(
        Triple(ThemeMode.SYSTEM, Icons.Rounded.BrightnessAuto, stringResource(R.string.settings_dark_system)),
        Triple(ThemeMode.LIGHT, Icons.Rounded.LightMode, stringResource(R.string.settings_dark_light)),
        Triple(ThemeMode.DARK, Icons.Rounded.DarkMode, stringResource(R.string.settings_dark_dark)),
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .clip(if (isM3E) CircleShape else RoundedCornerShape(14.dp))
            .background(if (isM3E) cs.surfaceContainerHighest else cs.surfaceContainerHigh.copy(alpha = 0.7f))
            .padding(if (isM3E) 4.dp else 3.dp),
        horizontalArrangement = Arrangement.spacedBy(if (isM3E) 4.dp else 3.dp)
    ) {
        modes.forEach { (mode, icon, label) ->
            val selected = currentMode == mode
            val bg by animateColorAsState(
                targetValue = when {
                    selected && isM3E -> cs.primary
                    selected -> cs.primary.copy(alpha = 0.16f)
                    else -> Color.Transparent
                },
                animationSpec = tween(160),
                label = "theme_seg_bg_${mode.name}"
            )
            val fg by animateColorAsState(
                targetValue = when {
                    selected && isM3E -> cs.onPrimary
                    selected -> cs.primary
                    else -> cs.onSurfaceVariant
                },
                animationSpec = tween(160),
                label = "theme_seg_fg_${mode.name}"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(if (isM3E) CircleShape else RoundedCornerShape(11.dp))
                    .background(bg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelect(mode) }
                    )
                    .padding(vertical = 9.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = fg,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = when {
                            selected && isM3E -> FontWeight.Bold
                            selected -> FontWeight.SemiBold
                            else -> FontWeight.Medium
                        },
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ValueChevron(value: String) {
    val cs = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = cs.onSurfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun CompactAccentDot(
    preset: ColorPreset,
    isSelected: Boolean,
    defaultColor: Color?,
    onClick: () -> Unit,
) {
    val isDefaultRainbow = preset == ColorPreset.DEFAULT && defaultColor == null
    val fill = (if (preset == ColorPreset.DEFAULT) defaultColor else preset.seedColor) ?: Color.Transparent
    val cs = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .then(
                if (isDefaultRainbow) {
                    Modifier.background(
                        Brush.sweepGradient(listOf(Color.Blue, Color.Magenta, Color.Red, Color(0xFFFFA500), Color.Blue)),
                        CircleShape
                    )
                } else {
                    Modifier.background(fill, CircleShape)
                }
            )
            .border(
                width = if (isSelected) 2.5.dp else 1.dp,
                color = if (isSelected) cs.onSurface else cs.outlineVariant.copy(alpha = 0.30f),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        } else if (isDefaultRainbow) {
            Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
