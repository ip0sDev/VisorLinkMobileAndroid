package org.visorlink.app.ui.screens.settings

import org.visorlink.app.ui.theme.VlCategoryTint
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.app.TimePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import org.visorlink.app.ui.theme.vlHairline
import org.visorlink.app.ui.theme.vlRaised
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.visorlink.app.BuildConfig
import org.visorlink.app.R
import org.visorlink.app.data.model.*
import org.visorlink.app.data.repository.AuthRepository
import org.visorlink.app.data.repository.UserRepository
import org.visorlink.app.data.repository.FlagsRepository
import org.visorlink.app.ui.components.*
import org.visorlink.app.ui.components.settings.*
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.ui.theme.ThemeViewModel
import org.visorlink.app.ui.theme.UserProfileTheme
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import org.visorlink.app.utils.AppLanguage
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.StealthManager
import org.visorlink.app.utils.UpdateManager
import org.visorlink.app.utils.rememberHaptic
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import com.google.firebase.functions.functions
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.koin.compose.koinInject
import org.visorlink.app.ui.theme.proAccent
import org.koin.compose.viewmodel.koinViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onOpenProfile: () -> Unit = {},
    onOpenCacheSettings: () -> Unit = {},
    onOpenStorageManager: () -> Unit = {},
    onOpenStatus: () -> Unit = {},
    onOpenSessions: () -> Unit = {},
    onOpenBots: () -> Unit = {},
    onOpenCustomization: () -> Unit = {},
    onOpenIdCard: () -> Unit = {},
    onOpenAegisDebug: () -> Unit = {},
    onOpenFlagFlipper: () -> Unit = {},
    onOpenAnimationTest: () -> Unit = {},
    onNavigateToAppCheckDiagnostic: () -> Unit = {},
    onOpenPro: () -> Unit = {},
    onOpenSignal: () -> Unit = {},
    onOpenFolders: () -> Unit = {},
    /** Отображение в качестве вкладки нижнего бара (скрывает стрелку «Назад»). */
    asTab: Boolean = false,
    /** «Сигнал» уже показан отдельной вкладкой навбара — не дублируем его в настройках. */
    signalInNavbar: Boolean = false,
    themeViewModel: ThemeViewModel = koinViewModel(),
    userRepository: UserRepository = koinInject(),
    authRepository: AuthRepository = koinInject(),
    flagsRepository: FlagsRepository = koinInject(),
    proViewModel: ProViewModel = koinViewModel(),
    authViewModel: org.visorlink.app.ui.screens.auth.AuthViewModel = koinViewModel()
) {
    val currentTheme by themeViewModel.appTheme.collectAsStateWithLifecycle()
    val currentMode by themeViewModel.themeMode.collectAsStateWithLifecycle()
    val currentPreset by themeViewModel.colorPreset.collectAsStateWithLifecycle()
    val hapticEnabled by themeViewModel.hapticEnabled.collectAsStateWithLifecycle()
    val notifEnabled by themeViewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val currentLang by themeViewModel.language.collectAsStateWithLifecycle()
    val dynamicInput by themeViewModel.dynamicChatInput.collectAsStateWithLifecycle()
    val showDebugIds by themeViewModel.showDebugIds.collectAsStateWithLifecycle()
    val winterThemeEnabled by themeViewModel.winterThemeEnabled.collectAsStateWithLifecycle()

    val profileFlow = remember(userRepository) { userRepository.currentUserFlow() }
    val profile by profileFlow.collectAsStateWithLifecycle(initialValue = null)
    val proState by proViewModel.uiState.collectAsStateWithLifecycle()
    val flags by flagsRepository.flags.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val haptic = rememberHaptic()
    val scope = rememberCoroutineScope()

    val stealthManager = remember { StealthManager(context) }
    var isStealthEnabled by remember { mutableStateOf(stealthManager.isEnabled()) }
    var hasStealthPin by remember { mutableStateOf(stealthManager.hasPin()) }
    var isStealthBiometricEnabled by remember { mutableStateOf(stealthManager.isBiometricUnlockEnabled()) }

    var showStealthSetup by remember { mutableStateOf(false) }
    var showStealthDisable by remember { mutableStateOf(false) }
    var showStealthChangePin by remember { mutableStateOf(false) }

    var showTgBindingDialog by remember { mutableStateOf(false) }
    var tgCode by remember { mutableStateOf<String?>(null) }
    var isGeneratingTgCode by remember { mutableStateOf(false) }
    var tgError by remember { mutableStateOf<String?>(null) }

    // Настройки разработчика: открываются пятью нажатиями на версию и живут секцией в настройках,
    // пока их не спрячут обратно. Состояние хранится в visorlink_settings
    val devPrefs = remember { context.getSharedPreferences("visorlink_settings", Context.MODE_PRIVATE) }
    var devSettingsVisible by remember { mutableStateOf(devPrefs.getBoolean(KEY_DEV_SETTINGS, false)) }
    fun setDevSettingsVisible(visible: Boolean) {
        devSettingsVisible = visible
        devPrefs.edit().putBoolean(KEY_DEV_SETTINGS, visible).apply()
    }
    var devTapCount by remember { mutableIntStateOf(0) }
    var lastDevTapTime by remember { mutableLongStateOf(0L) }

    var showPasswordDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showLegalDialog by remember { mutableStateOf(false) }
    var showBugReportSheet by remember { mutableStateOf(false) }
    var showChannelDialog by remember { mutableStateOf(false) }

    // Способы входа, 2FA и коды в Telegram — AccountSecurity.kt
    val security: AccountSecurityViewModel = koinViewModel()
    val securityBusy by security.busy.collectAsStateWithLifecycle()
    val securityNotice by security.notice.collectAsStateWithLifecycle()
    val securityError by security.signInError.collectAsStateWithLifecycle()
    LaunchedEffect(securityNotice) {
        securityNotice?.let { Toast.makeText(context, it.asString(context), Toast.LENGTH_LONG).show(); security.consumeNotice() }
    }

    val buildDate = remember { SimpleDateFormat("yyyyMMdd.HHmm", Locale.getDefault()).format(Date(BuildConfig.BUILD_TIMESTAMP)) }
    val commitHash = BuildConfig.CommitID.takeIf { it.isNotBlank() } ?: "unknown"
    val versionString = "${BuildConfig.VERSION_NAME}.${BuildConfig.VERSION_CODE}.$buildDate [$commitHash]"

    val colorNotif = VlCategoryTint.Amber
    val colorVibro = VlCategoryTint.Pink
    val colorDynInput = VlCategoryTint.Emerald
    val colorStealth = VlCategoryTint.Violet
    val colorStealthPin = VlCategoryTint.Indigo
    val colorStealthBiometric = VlCategoryTint.Teal
    val colorStorage = VlCategoryTint.Blue
    val colorBots = VlCategoryTint.Teal
    val colorSecurity = VlCategoryTint.Emerald
    val colorUpdateChan = VlCategoryTint.Indigo
    val colorUpdateCheck = VlCategoryTint.Emerald

    val topBarJelly = rememberLiquidJellyState(softness = 0.08f, damping = 0.70f)

    LaunchedEffect(Unit) {
        topBarJelly.pulse(0.06f)
    }

    LaunchedEffect(proState.successMessage) { proState.successMessage?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show(); proViewModel.clearMessages() } }
    LaunchedEffect(proState.error) { proState.error?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show(); proViewModel.clearMessages() } }

    val telegramLinked = profile?.hasTelegram == true || profile?.tg_username != null
    LaunchedEffect(telegramLinked) {
        if (showTgBindingDialog && telegramLinked) {
            showTgBindingDialog = false
            isGeneratingTgCode = false
            tgCode = null
            Toast.makeText(context, "Telegram успешно привязан!", Toast.LENGTH_SHORT).show()
        }
    }


    // VisorLink Wrapped: загружаем данные, чтобы пользователь мог снова открыть итоги года
    // из настроек, даже если закрыл баннер крестиком на главном экране
    val wrappedRepo: org.visorlink.app.data.repository.WrappedRepository = koinInject()
    var wrappedData by remember { mutableStateOf<org.visorlink.app.data.model.WrappedData?>(null) }
    var showWrappedOverlay by remember { mutableStateOf(false) }
    LaunchedEffect(flags.wrapped, profile?.uid) {
        val uid = profile?.uid
        wrappedData = if (flags.wrapped && !uid.isNullOrBlank()) {
            wrappedRepo.fetchWrapped(uid)
        } else {
            null
        }
    }
    val wrappedYear = wrappedData?.year ?: org.visorlink.app.data.model.WRAPPED_YEAR
    val wrappedAvailable = flags.wrapped && wrappedData != null

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Источник backdrop-блюра шапки: только фоновое свечение (не весь огромный скролл-список, иначе лагает)
        VlAmbientGlow(modifier = Modifier.fillMaxSize().vlHazeSource())
        val winterActive = org.visorlink.app.ui.theme.LocalWinterThemeActive.current
        if (winterActive) {
            org.visorlink.app.ui.components.WinterHolographicBackdrop(
                enabled = true,
                modifier = Modifier.fillMaxSize()
            )
        }
        val settingsScrollState = rememberScrollState()
        val isSettingsScrolled by remember { derivedStateOf { settingsScrollState.value > 0 } }
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                org.visorlink.app.ui.components.VlPillTopBar(
                    title = stringResource(R.string.settings_title),
                    leadingIcon = Icons.Rounded.Settings,
                    onNavigateBack = if (asTab) null else {
                        {
                            haptic.perform(HapticType.CLICK, hapticEnabled)
                            onNavigateBack()
                        }
                    },
                    isScrolled = isSettingsScrolled,
                )
            }
        ) { padding ->
                ExperimentSettingsContent(
                    padding = padding,
                    scrollState = settingsScrollState,
                    asTab = asTab,
                    signalInNavbar = signalInNavbar,
                    profile = profile,
                    flags = flags,
                    currentTheme = currentTheme,
                    currentMode = currentMode,
                    currentPreset = currentPreset,
                    hapticEnabled = hapticEnabled,
                    notifEnabled = notifEnabled,
                    currentLang = currentLang,
                    showDebugIds = showDebugIds,
                    winterThemeEnabled = winterThemeEnabled,
                    isStealthEnabled = isStealthEnabled,
                    hasStealthPin = hasStealthPin,
                    isStealthBiometricEnabled = isStealthBiometricEnabled,
                    telegramLinked = telegramLinked,
                    devSettingsVisible = devSettingsVisible,
                    versionString = versionString,
                    themeViewModel = themeViewModel,
                    userRepository = userRepository,
                    flagsRepository = flagsRepository,
                    security = security,
                    stealthManager = stealthManager,
                    scope = scope,
                    onOpenProfile = onOpenProfile,
                    onOpenPro = onOpenPro,
                    onOpenSignal = onOpenSignal,
                    wrappedAvailable = wrappedAvailable,
                    wrappedYear = wrappedYear,
                    onOpenWrapped = { showWrappedOverlay = true },
                    onOpenCustomization = onOpenCustomization,
                    onOpenIdCard = onOpenIdCard,
                    onOpenFolders = onOpenFolders,
                    onOpenCacheSettings = onOpenCacheSettings,
                    onOpenStorageManager = onOpenStorageManager,
                    onOpenSessions = onOpenSessions,
                    onOpenBots = onOpenBots,
                    onOpenStatus = onOpenStatus,
                    onOpenAegisDebug = onOpenAegisDebug,
                    onOpenFlagFlipper = onOpenFlagFlipper,
                    onOpenAnimationTest = onOpenAnimationTest,
                    onNavigateToAppCheckDiagnostic = onNavigateToAppCheckDiagnostic,
                    onStealthEnabledChange = { isStealthEnabled = it },
                    onStealthBiometricChange = { isStealthBiometricEnabled = it },
                    onRequestStealthSetup = { showStealthSetup = true },
                    onRequestStealthDisable = { showStealthDisable = true },
                    onRequestStealthChangePin = { showStealthChangePin = true },
                    onRequestChangePassword = { showPasswordDialog = true },
                    onRequestTelegramLink = {
                        showTgBindingDialog = true; isGeneratingTgCode = true; tgCode = null; tgError = null
                        scope.launch {
                            try {
                                val result = Firebase.functions("europe-west1").getHttpsCallable("generateTgCode").call().await()
                                val data = result.data as Map<*, *>
                                if (data["success"] == true) tgCode = data["code"] as String
                                else tgError = "Ошибка: ${data["error"]}"
                            } catch (e: Exception) {
                                tgError = e.message ?: "Ошибка сети"
                            } finally {
                                isGeneratingTgCode = false
                            }
                        }
                    },
                    onRequestChannelDialog = { showChannelDialog = true },
                    onRequestBugReport = { showBugReportSheet = true },
                    onRequestLegalDialog = { showLegalDialog = true },
                    onVersionTap = {
                        val now = System.currentTimeMillis()
                        if (now - lastDevTapTime > 1500L) devTapCount = 1 else devTapCount++
                        lastDevTapTime = now
                        if (devTapCount >= 5) {
                            devTapCount = 0
                            haptic.perform(HapticType.SUCCESS, hapticEnabled)
                            if (!devSettingsVisible) {
                                setDevSettingsVisible(true)
                                Toast.makeText(context, "Настройки разработчика включены", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onHideDevSettings = { setDevSettingsVisible(false) },
                    onRequestLogout = { showLogoutDialog = true },
                    onRequestDeleteAccount = { showDeleteAccountDialog = true },
                )
        }
    }

    if (showBugReportSheet) BugReportSheet(onDismiss = { showBugReportSheet = false })
    if (showLogoutDialog) VlAlertDialog(onDismissRequest = { showLogoutDialog = false }, title = { Text("Выйти?") }, confirmButton = { VlDialogButton(onClick = { showLogoutDialog = false; authViewModel.logout() }, isDestructive = true) { Text("Выйти") } }, dismissButton = { VlDialogButton(onClick = { showLogoutDialog = false }) { Text("Отмена") } })

    if (showDeleteAccountDialog) {
        var password by remember { mutableStateOf("") }
        var isDeleting by remember { mutableStateOf(false) }
        var deleteError by remember { mutableStateOf<String?>(null) }
        val uriHandler = LocalUriHandler.current

        VlAlertDialog(
            onDismissRequest = { if (!isDeleting) showDeleteAccountDialog = false },
            icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(stringResource(R.string.delete_account_dialog_title), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.delete_account_dialog_warning), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "https://visorlink.org/delete-account",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.Underline),
                        modifier = Modifier.clickable { uriHandler.openUri("https://visorlink.org/delete-account") }
                    )
                    VlTextField(
                        value = password,
                        onValueChange = { password = it; deleteError = null },
                        label = stringResource(R.string.delete_account_password_label),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = deleteError != null,
                        supportingText = deleteError,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                VlDialogButton(isPrimary = true, 
                    onClick = {
                        if (password.isNotBlank() && !isDeleting) {
                            isDeleting = true
                            deleteError = null
                            authViewModel.deleteAccount(
                                password = password,
                                onSuccess = {
                                    isDeleting = false
                                    showDeleteAccountDialog = false
                                    org.visorlink.app.utils.ChatDataCache.clearAll(context)
                                    Toast.makeText(context, "Аккаунт успешно удален", Toast.LENGTH_LONG).show()
                                },
                                onError = { err ->
                                    isDeleting = false
                                    deleteError = err
                                }
                            )
                        }
                    },
                    enabled = password.isNotBlank() && !isDeleting,
                    isDestructive = true
                ) {
                    if (isDeleting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onError, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.delete_account_in_progress))
                    } else {
                        Text(stringResource(R.string.delete_account_confirm_button))
                    }
                }
            },
            dismissButton = {
                VlDialogButton(
                    onClick = { showDeleteAccountDialog = false },
                    enabled = !isDeleting
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }



    if (showStealthSetup) {
        StealthSetupDialog(
            onDismiss = { showStealthSetup = false },
            onConfirm = { pin ->
                stealthManager.setPin(pin)
                stealthManager.setEnabled(true)
                isStealthEnabled = true
                hasStealthPin = true
                showStealthSetup = false
                Toast.makeText(context, "Режим скрытия включён", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showStealthDisable) {
        StealthDisableDialog(
            stealthManager = stealthManager,
            onDismiss = { showStealthDisable = false },
            onSuccess = {
                stealthManager.setEnabled(false)
                stealthManager.setBiometricUnlockEnabled(false)
                isStealthEnabled = false
                isStealthBiometricEnabled = false
                showStealthDisable = false
                Toast.makeText(context, "Режим скрытия отключён", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showStealthChangePin) {
        StealthChangePinDialog(
            stealthManager = stealthManager,
            onDismiss = { showStealthChangePin = false },
            onSuccess = { newPin ->
                stealthManager.setPin(newPin)
                showStealthChangePin = false
                Toast.makeText(context, "PIN-код обновлён", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showTgBindingDialog) {
        val code = tgCode
        val tgBotUrl = code?.let { "https://t.me/VisorLinkBot?start=$it" }
        val commandText = code?.let { "/start $it" }
        val clipboardManager = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager

        VlAlertDialog(
            onDismissRequest = { showTgBindingDialog = false },
            title = { Text("Привязка Telegram") },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isGeneratingTgCode) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(vertical = 16.dp)
                                .size(36.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else if (tgError != null) {
                        Text(
                            text = tgError!!,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    } else if (code != null && commandText != null && tgBotUrl != null) {
                        // Код привязки
                        Surface(
                            color = VlCategoryTint.Telegram.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = code,
                                textAlign = TextAlign.Center,
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 7.sp
                                ),
                                color = VlCategoryTint.Telegram,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp)
                            )
                        }

                        // Понятная инструкция
                        Text(
                            text = "Нажмите кнопку ниже — откроется бот @VisorLinkBot с готовой командой. В Telegram просто нажмите «Старт».",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )

                        // Кнопка прямого перехода в @VisorLinkBot с командой /start <code>
                        Button(
                            onClick = {
                                val opened = runCatching {
                                    val intent = android.content.Intent(
                                        android.content.Intent.ACTION_VIEW,
                                        android.net.Uri.parse(tgBotUrl)
                                    )
                                    context.startActivity(intent)
                                    true
                                }.getOrDefault(false)
                                if (!opened) {
                                    clipboardManager?.setPrimaryClip(
                                        android.content.ClipData.newPlainText("Telegram command", commandText)
                                    )
                                    Toast.makeText(
                                        context,
                                        "Не удалось открыть Telegram. Команда скопирована",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VlCategoryTint.Telegram,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Send,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Открыть @VisorLinkBot",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        // Копирование команды вручную (если нужно)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    clipboardManager?.setPrimaryClip(
                                        android.content.ClipData.newPlainText("Telegram command", commandText)
                                    )
                                    Toast.makeText(context, "Команда скопирована", Toast.LENGTH_SHORT).show()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = commandText,
                                    style = TextStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Скопировать команду",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Text(
                            text = "Срок действия кода — 5 минут.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            },
            actions = { VlDialogButton(onClick = { showTgBindingDialog = false }) { Text(stringResource(R.string.action_close)) } }
        )
    }

    if (showPasswordDialog) {
        // Повторный вход и смена пароля выдают новый токен — 2FA переносится (keepSession)
        ChangePasswordDialog(
            onDismiss = { showPasswordDialog = false },
            onConfirm = { current, newPass -> security.changePassword(current, newPass) { showPasswordDialog = false } },
            isLoading = securityBusy == SignInBusy.CHANGE_PASSWORD,
            serverError = securityError?.asString(),
        )
    }

    if (showLegalDialog) {
        val legalRepo: org.visorlink.app.data.repository.LegalRepository = koinInject()
        val latestVer by legalRepo.observeLatestVersion().collectAsStateWithLifecycle(initialValue = legalRepo.loadBundledVersion())
        org.visorlink.app.ui.screens.legal.LegalConsentDialog(
            currentVersion = latestVer,
            legalRepository = legalRepo,
            isReadOnly = true,
            onDismissReadOnly = { showLegalDialog = false }
        )
    }

    if (showWrappedOverlay && wrappedData != null && profile != null) {
        org.visorlink.app.ui.wrapped.WrappedOverlay(
            data = wrappedData!!,
            uid = profile!!.uid,
            onDismiss = { showWrappedOverlay = false },
        )
    }

    if (showChannelDialog && UpdateManager.isSupported) {
        val channels = UpdateManager.getAvailableChannels(context)
        VlAlertDialog(
            onDismissRequest = { showChannelDialog = false },
            title = { Text(stringResource(R.string.settings_update_channel_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    channels.forEach { (chKey, label) ->
                        val isSelected = UpdateManager.getSavedChannel(context) == chKey
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    UpdateManager.setChannel(context, chKey)
                                    showChannelDialog = false
                                    Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
                                },
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            actions = {
                VlDialogButton(onClick = { showChannelDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}

@Composable
private fun StealthSetupDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    VlAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_stealth_setup_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.dialog_stealth_setup_text), fontSize = 13.sp)
                VlTextField(value = pin, onValueChange = { pin = it; error = null }, label = stringResource(R.string.dialog_stealth_setup_pin), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                VlTextField(value = confirm, onValueChange = { confirm = it; error = null }, label = stringResource(R.string.dialog_stealth_setup_confirm), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
        },
        actions = {
            VlDialogButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
            VlDialogButton(isPrimary = true, onClick = {
                if (pin.length < 4) error = "Минимум 4 цифры"
                else if (pin != confirm) error = "PIN-коды не совпадают"
                else onConfirm(pin)
            }) { Text(stringResource(R.string.action_accept)) }
        }
    )
}

@Composable
private fun StealthDisableDialog(stealthManager: StealthManager, onDismiss: () -> Unit, onSuccess: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    VlAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Отключить режим скрытия?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Введите текущий PIN-код для подтверждения.", fontSize = 13.sp)
                VlTextField(value = pin, onValueChange = { pin = it; error = null }, label = "Текущий PIN-код", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
        },
        actions = {
            VlDialogButton(onClick = onDismiss) { Text("Отмена") }
            VlDialogButton(isDestructive = true, onClick = {
                if (stealthManager.verifyPin(pin)) onSuccess()
                else error = "Неверный PIN-код"
            }) { Text("Отключить") }
        }
    )
}

@Composable
private fun StealthChangePinDialog(stealthManager: StealthManager, onDismiss: () -> Unit, onSuccess: (String) -> Unit) {
    var current by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    VlAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Смена PIN-кода") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VlTextField(value = current, onValueChange = { current = it; error = null }, label = "Текущий PIN-код", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                VlTextField(value = newPin, onValueChange = { newPin = it; error = null }, label = "Новый PIN-код", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                VlTextField(value = confirm, onValueChange = { confirm = it; error = null }, label = "Повторите новый PIN-код", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
        },
        actions = {
            VlDialogButton(onClick = onDismiss) { Text("Отмена") }
            VlDialogButton(isPrimary = true, onClick = {
                if (!stealthManager.verifyPin(current)) error = "Неверный текущий PIN-код"
                else if (newPin.length < 4) error = "Минимум 4 цифры"
                else if (newPin != confirm) error = "Новые PIN-коды не совпадают"
                else onSuccess(newPin)
            }) { Text("Сохранить") }
        }
    )
}

@Composable
fun ChangePasswordDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
    isLoading: Boolean = false,
    serverError: String? = null,
) {
    var current by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    VlAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_password_change_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VlTextField(value = current, onValueChange = { current = it; error = null }, label = stringResource(R.string.dialog_password_current), visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                VlTextField(value = newPass, onValueChange = { newPass = it; error = null }, label = stringResource(R.string.dialog_password_new), visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                VlTextField(value = confirm, onValueChange = { confirm = it; error = null }, label = stringResource(R.string.dialog_password_confirm), visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                (error ?: serverError)?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
            }
        },
        actions = {
            VlDialogButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
            VlDialogButton(isPrimary = true, isLoading = isLoading, onClick = {
                if (newPass.length < 6) error = "Min 6 characters"
                else if (newPass != confirm) error = "Passwords don't match"
                else onConfirm(current, newPass)
            }) { Text(stringResource(R.string.action_save)) }
        }
    )
}



private const val KEY_DEV_SETTINGS = "dev_settings_visible"

@Composable
internal fun DevSettingsSection(
    onNavigateToAppCheckDiagnostic: () -> Unit,
    onOpenAnimationTest: () -> Unit,
    onOpenAegisDebug: () -> Unit,
    onOpenFlagFlipper: () -> Unit,
    /** Flag Flipper: `test_flag` с сервера или debug-сборка. */
    showFlagFlipper: Boolean,
    showDebugIds: Boolean,
    onToggleDebugIds: (Boolean) -> Unit,
    versionString: String,
    clientFlagsId: String,
    hapticEnabled: Boolean,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    var showNyBitsDemo by remember { mutableStateOf(false) }

    if (showNyBitsDemo) {
        org.visorlink.app.ui.gift.NewYearBitsReveal(
            demoPreview = true,
            onDismiss = { showNyBitsDemo = false },
        )
    }

    VlSettingsSection(title = "Настройки разработчика", modifier = modifier) {

            VlSettingsItem(
                icon = Icons.Rounded.VerifiedUser,
                iconColor = VlCategoryTint.Emerald,
                title = "App Check Диагностика",
                subtitle = "Проверка целостности и токенов Play Integrity / Debug",
                onClick = {
                    onNavigateToAppCheckDiagnostic()
                }
            )

            VlSettingsItem(
                icon = Icons.Rounded.AutoAwesome,
                iconColor = MaterialTheme.colorScheme.primary,
                title = stringResource(R.string.settings_animation_test_title),
                subtitle = stringResource(R.string.settings_animation_test_subtitle),
                onClick = {
                    onOpenAnimationTest()
                }
            )

            VlSettingsItem(
                icon = Icons.Rounded.CardGiftcard,
                iconColor = VlCategoryTint.Amber,
                title = stringResource(R.string.settings_dev_ny_bits_title),
                subtitle = stringResource(R.string.settings_dev_ny_bits_subtitle),
                onClick = {
                    haptic.perform(HapticType.CLICK, hapticEnabled)
                    showNyBitsDemo = true
                }
            )

            VlSettingsItem(
                icon = Icons.Rounded.Code,
                iconColor = MaterialTheme.colorScheme.tertiary,
                title = stringResource(R.string.settings_debug_show_ids_title),
                subtitle = stringResource(R.string.settings_debug_show_ids_desc),
                trailing = {
                    VlSwitch(
                        checked = showDebugIds,
                        onCheckedChange = { onToggleDebugIds(it) }
                    )
                }
            )

            VlSettingsItem(
                icon = Icons.Rounded.Terminal,
                iconColor = VlCategoryTint.Indigo,
                title = "Aegis Project Debug",
                subtitle = "Отладка локальной базы данных и логов Aegis",
                onClick = {
                    onOpenAegisDebug()
                }
            )

            if (showFlagFlipper) {
                VlSettingsItem(
                    icon = Icons.Rounded.ToggleOn,
                    iconColor = VlCategoryTint.Pink,
                    title = stringResource(R.string.flag_flipper_title),
                    subtitle = "Управление Feature Flags в реальном времени",
                    onClick = {
                            onOpenFlagFlipper()
                    }
                )
            }

            // Демо сюрприза — только debug-сборка и админы: в нём сам подарок, получатель не должен наткнуться
            val surpriseRepository: org.visorlink.app.data.repository.SurpriseRepository = org.koin.compose.koinInject()
            val userRepository: org.visorlink.app.data.repository.UserRepository = org.koin.compose.koinInject()
            val myUid = remember { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid }
            val me by remember(myUid) {
                if (myUid == null) kotlinx.coroutines.flow.flowOf(null) else userRepository.userProfileFlow(myUid)
            }.collectAsStateWithLifecycle(initialValue = null)
            if (BuildConfig.DEBUG || me?.isAdmin == true) {
                VlSettingsItem(
                    icon = Icons.Rounded.CardGiftcard,
                    iconColor = VlCategoryTint.Pink,
                    title = stringResource(R.string.settings_surprise_demo_title),
                    subtitle = stringResource(R.string.settings_surprise_demo_subtitle),
                    onClick = { surpriseRepository.startDemo() },
                )
            }

            VlSettingsItem(
                icon = Icons.Rounded.Fingerprint,
                iconColor = MaterialTheme.colorScheme.secondary,
                title = "ID клиента",
                subtitle = clientFlagsId,
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Client Flags ID", clientFlagsId))
                    haptic.perform(HapticType.CLICK, hapticEnabled)
                    Toast.makeText(context, "ID клиента скопирован в буфер обмена", Toast.LENGTH_SHORT).show()
                }
            )

            VlSettingsItem(
                icon = Icons.Rounded.Info,
                title = "Копировать данные сборки",
                subtitle = versionString,
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Version", versionString))
                    haptic.perform(HapticType.CLICK, hapticEnabled)
                    Toast.makeText(context, "Версия скопирована", Toast.LENGTH_SHORT).show()
                }
            )

            VlSettingsItem(
                icon = Icons.Rounded.VisibilityOff,
                iconColor = MaterialTheme.colorScheme.error,
                title = "Скрыть настройки разработчика",
                subtitle = "Вернуть можно пятью нажатиями на версию",
                onClick = {
                    haptic.perform(HapticType.CLICK, hapticEnabled)
                    onHide()
                }
            )
    }
}
