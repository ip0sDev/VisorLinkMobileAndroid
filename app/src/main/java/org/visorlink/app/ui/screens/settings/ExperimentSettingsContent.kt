package org.visorlink.app.ui.screens.settings

import android.app.TimePickerDialog
import android.widget.Toast
import androidx.biometric.BiometricManager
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
 * Структурированный экран настроек под флагом `vl_ui_expirement_2612`:
 * 6 логичных секций вместо 20 разрозненных карточек, выбор темы/режима/языка через шторки,
 * без мёртвого тумблера `dynamicChatInput` и с блоком выхода в самом низу.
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

    val discoverEnabled by themeViewModel.discoverEnabled.collectAsStateWithLifecycle()
    val musicEnabled by themeViewModel.musicEnabled.collectAsStateWithLifecycle()
    val idModeState = org.visorlink.app.ui.idcard.LocalIdModeState.current

    var showThemeSheet by remember { mutableStateOf(false) }
    var showModeSheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }

    val themeLabel = when (currentTheme) {
        AppTheme.BIOLUME -> "Biolume"
        AppTheme.MATERIAL3_EXPRESSIVE -> "Material 3"
        AppTheme.FORGE_PROTOGEN -> "Forge (Protogen)"
        AppTheme.FORGE_BEAST -> "Forge (Beast)"
        else -> currentTheme.name
    }
    val modeLabel = when (currentMode) {
        ThemeMode.SYSTEM -> stringResource(R.string.settings_dark_system)
        ThemeMode.LIGHT -> stringResource(R.string.settings_dark_light)
        ThemeMode.DARK -> stringResource(R.string.settings_dark_dark)
    }
    val langLabel = when (currentLang) {
        AppLanguage.SYSTEM -> stringResource(R.string.settings_language_system)
        AppLanguage.EN -> stringResource(R.string.settings_language_en)
        AppLanguage.RU -> stringResource(R.string.settings_language_ru)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .vlHazeSource()
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(padding.calculateTopPadding() + 8.dp))

        // ── 0. Компактная шапка Профиля + PRO / Сигнал ────────────────────────
        profile?.let { p ->
            val appearance = ProfileAppearance.resolve(owner = p, viewer = p)
            val cardShape = RoundedCornerShape(18.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(cardShape)
                    .background(cs.surfaceContainerLow, cardShape)
                    .border(1.dp, cs.outlineVariant.copy(alpha = 0.20f), cardShape)
                    .clickable {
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
                        alpha = 0.22f,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvatarWithPresence(
                        avatarUrl = p.avatarUrl,
                        displayName = p.displayName.ifEmpty { p.username },
                        isOnline = true,
                        size = 56.dp
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = p.displayName.ifEmpty { p.username },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            appearance.emojis?.let { Text(" $it", style = MaterialTheme.typography.titleMedium) }
                        }
                        Text(
                            text = "@${p.username}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.primary,
                            fontWeight = FontWeight.Medium
                        )
                        if (p.bio?.isNotBlank() == true) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = p.bio,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = cs.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            CompactProTile(profile = p, onClick = onOpenPro)

            // Если «Сигнал» не вынесен отдельной вкладкой в нижний бар, держим компактный вход сразу сверху
            if (!signalInNavbar) {
                val signalShape = RoundedCornerShape(16.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(signalShape)
                        .background(cs.surfaceContainerLow, signalShape)
                        .border(1.dp, cs.outlineVariant.copy(alpha = 0.18f), signalShape)
                ) {
                    VlSettingsItem(
                        icon = IcSignal,
                        iconColor = cs.primary,
                        title = stringResource(R.string.signal_title),
                        subtitle = if (p.streak > 0) "Серия ${p.streak} дн. • вехи и достижения" else "Серия сообщений, вехи и достижения",
                        trailing = if (p.streak > 0) {
                            {
                                Text(
                                    text = "${p.streak} дн.",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = VlTheme.tokens.status.warning
                                )
                            }
                        } else null,
                        onClick = onOpenSignal
                    )
                }
            }
        }

        // ── 1. Оформление ─────────────────────────────────────────────────────
        VlSettingsSection(title = stringResource(R.string.settings_appearance_section)) {
            if (idModeState.enabled) {
                VlSettingsItem(
                    icon = Icons.Rounded.Badge,
                    iconColor = VlCategoryTint.Emerald,
                    title = stringResource(R.string.idcard_title),
                    subtitle = stringResource(R.string.idcard_settings_sub),
                    index = 0,
                    total = 5,
                    onClick = onOpenIdCard
                )
            } else {
                VlSettingsItem(
                    icon = Icons.Rounded.Layers,
                    iconColor = cs.primary,
                    title = stringResource(R.string.settings_style_row_title),
                    index = 0,
                    total = 5,
                    trailing = { ValueChevron(themeLabel) },
                    onClick = { showThemeSheet = true }
                )
            }

            VlSettingsItem(
                icon = Icons.Rounded.DarkMode,
                iconColor = VlCategoryTint.Indigo,
                title = stringResource(R.string.settings_dark_title),
                index = 1,
                total = 5,
                trailing = { ValueChevron(modeLabel) },
                onClick = { showModeSheet = true }
            )

            // Компактная строка выбора акцента (только в Biolume / M3E)
            if (!currentTheme.isForgeV2 && idModeState.theme.style != org.visorlink.app.data.idcard.ModeStyle.FORGE) {
                val profileAccent = profile?.proAccent()
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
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
                            .padding(start = 14.dp, end = 14.dp)
                            .height(0.5.dp)
                            .background(cs.outlineVariant.copy(alpha = 0.16f))
                    )
                }
            }

            VlSettingsItem(
                icon = Icons.Rounded.Brush,
                iconColor = Color(0xFFC5A059),
                title = stringResource(R.string.settings_custom_design_title),
                subtitle = stringResource(R.string.settings_custom_design_sub),
                index = 2,
                total = if (flags.winterTheme) 5 else 4,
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
                index = 3,
                total = if (flags.winterTheme) 5 else 4,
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
                    index = 4,
                    total = 5,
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
        val chatsTotal = if (hasDiaryReminder) 8 else 7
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
                icon = Icons.Rounded.NotificationsActive,
                iconColor = VlCategoryTint.Amber,
                title = stringResource(R.string.settings_push_title),
                index = 1,
                total = chatsTotal,
                trailing = { VlSwitch(checked = notifEnabled, onCheckedChange = { themeViewModel.setNotifications(it) }) }
            )
            VlSettingsItem(
                icon = Icons.Rounded.Vibration,
                iconColor = VlCategoryTint.Pink,
                title = stringResource(R.string.settings_haptic_title),
                index = 2,
                total = chatsTotal,
                trailing = { VlSwitch(checked = hapticEnabled, onCheckedChange = { themeViewModel.setHaptic(it) }) }
            )
            VlSettingsItem(
                icon = Icons.Rounded.Language,
                iconColor = VlCategoryTint.Teal,
                title = stringResource(R.string.settings_section_language),
                index = 3,
                total = chatsTotal,
                trailing = { ValueChevron(langLabel) },
                onClick = { showLanguageSheet = true }
            )
            VlSettingsItem(
                icon = Icons.Rounded.Explore,
                iconColor = VlCategoryTint.Emerald,
                title = "Discover (Лента)",
                subtitle = "Вкладка глобальной ленты в навбаре",
                index = 4,
                total = chatsTotal,
                trailing = { VlSwitch(checked = discoverEnabled, onCheckedChange = { themeViewModel.setDiscoverEnabled(it) }) }
            )
            VlSettingsItem(
                icon = Icons.Rounded.Audiotrack,
                iconColor = VlCategoryTint.Pink,
                title = stringResource(R.string.music_settings_title),
                subtitle = stringResource(R.string.music_settings_desc),
                index = 5,
                total = chatsTotal,
                trailing = { VlSwitch(checked = musicEnabled, onCheckedChange = { themeViewModel.setMusicEnabled(it) }) }
            )
            VlSettingsItem(
                icon = Icons.Rounded.MenuBook,
                iconColor = cs.primary,
                title = stringResource(R.string.diary_enable_title),
                subtitle = stringResource(R.string.diary_enable_sub),
                index = 6,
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
                    index = 7,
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
        val dataTotal = if (UpdateManager.isSupported) 6 else 3
        VlSettingsSection(title = stringResource(R.string.settings_data_services_section)) {
            VlSettingsItem(
                icon = Icons.Rounded.CleaningServices,
                iconColor = VlCategoryTint.Blue,
                title = stringResource(R.string.settings_cache_title),
                index = 0,
                total = dataTotal,
                onClick = onOpenCacheSettings
            )
            VlSettingsItem(
                icon = Icons.Rounded.CloudQueue,
                iconColor = VlCategoryTint.Blue,
                title = stringResource(R.string.storage_title),
                index = 1,
                total = dataTotal,
                onClick = onOpenStorageManager
            )
            VlSettingsItem(
                icon = Icons.Rounded.SmartToy,
                iconColor = VlCategoryTint.Violet,
                title = stringResource(R.string.bots_title),
                subtitle = stringResource(R.string.bots_subtitle),
                index = 2,
                total = dataTotal,
                onClick = onOpenBots
            )
            if (UpdateManager.isSupported) {
                VlSettingsItem(
                    icon = Icons.Rounded.Storefront,
                    iconColor = VlCategoryTint.Indigo,
                    title = "Ipos Store",
                    subtitle = if (UpdateManager.isStoreInstalled()) "Клиент установлен (фоновые обновления)" else "Не установлен (нажмите для скачивания)",
                    index = 3,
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
                    index = 4,
                    total = dataTotal,
                    onClick = onRequestChannelDialog
                )
                VlSettingsItem(
                    icon = Icons.Rounded.Sync,
                    iconColor = VlCategoryTint.Emerald,
                    title = stringResource(R.string.settings_check_updates),
                    subtitle = stringResource(R.string.settings_check_updates_sub),
                    index = 5,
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

        Spacer(Modifier.height(padding.calculateBottomPadding() + if (asTab) 96.dp else 32.dp))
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

    // ── Шторка выбора тёмного/светлого режима ─────────────────────────────────
    if (showModeSheet) {
        val isForge = currentTheme.isForgeV2
        ModalBottomSheet(
            onDismissRequest = { showModeSheet = false },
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
                    text = stringResource(R.string.settings_dark_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                VlOptionRow(
                    icon = Icons.Rounded.BrightnessAuto,
                    label = stringResource(R.string.settings_dark_system),
                    desc = stringResource(R.string.settings_dark_system_desc),
                    selected = currentMode == ThemeMode.SYSTEM,
                    index = 0,
                    total = 3,
                    onClick = { themeViewModel.setThemeMode(ThemeMode.SYSTEM); showModeSheet = false }
                )
                VlOptionRow(
                    icon = Icons.Rounded.LightMode,
                    label = if (isForge) "Светлая (Clean Room)" else stringResource(R.string.settings_dark_light),
                    desc = stringResource(R.string.settings_dark_light_desc),
                    selected = currentMode == ThemeMode.LIGHT,
                    index = 1,
                    total = 3,
                    onClick = { themeViewModel.setThemeMode(ThemeMode.LIGHT); showModeSheet = false }
                )
                VlOptionRow(
                    icon = Icons.Rounded.DarkMode,
                    label = if (isForge) "Тёмная (Blackout LED)" else stringResource(R.string.settings_dark_dark),
                    desc = stringResource(R.string.settings_dark_dark_desc),
                    selected = currentMode == ThemeMode.DARK,
                    index = 2,
                    total = 3,
                    onClick = { themeViewModel.setThemeMode(ThemeMode.DARK); showModeSheet = false }
                )
            }
        }
    }

    // ── Шторка выбора языка ───────────────────────────────────────────────────
    if (showLanguageSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLanguageSheet = false },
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
                    text = stringResource(R.string.settings_section_language),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                VlOptionRow(
                    icon = Icons.Rounded.Language,
                    label = stringResource(R.string.settings_language_system),
                    selected = currentLang == AppLanguage.SYSTEM,
                    index = 0,
                    total = 3,
                    onClick = { themeViewModel.setLanguage(AppLanguage.SYSTEM); showLanguageSheet = false }
                )
                VlOptionRow(
                    icon = Icons.Rounded.Translate,
                    label = stringResource(R.string.settings_language_en),
                    selected = currentLang == AppLanguage.EN,
                    index = 1,
                    total = 3,
                    onClick = { themeViewModel.setLanguage(AppLanguage.EN); showLanguageSheet = false }
                )
                VlOptionRow(
                    icon = Icons.Rounded.GTranslate,
                    label = stringResource(R.string.settings_language_ru),
                    selected = currentLang == AppLanguage.RU,
                    index = 2,
                    total = 3,
                    onClick = { themeViewModel.setLanguage(AppLanguage.RU); showLanguageSheet = false }
                )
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
