package org.visorlink.app.ui.screens.saved

import org.visorlink.app.ui.theme.VlTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.visorlink.app.ui.components.*
import org.visorlink.app.ui.theme.LocalUiExperiment2612
import org.visorlink.app.ui.theme.LocalUiExperiment2613
import org.visorlink.app.ui.theme.ThemeViewModel
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedMessagesSettingsScreen(
    onNavigateBack: () -> Unit,
    themeViewModel: ThemeViewModel = koinViewModel()
) {
    val viewModel: SavedMessagesViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val hapticEnabled by themeViewModel.hapticEnabled.collectAsStateWithLifecycle()
    val haptic = rememberHaptic()
    val uiExperiment = LocalUiExperiment2612.current
    val isM3E = LocalUiExperiment2613.current

    val topBarJelly = rememberLiquidJellyState(softness = 0.08f, damping = 0.70f)

    LaunchedEffect(Unit) {
        if (!uiExperiment) topBarJelly.pulse(0.06f)
    }

    val pinEnabled = uiState.settings?.pinEnabled == true
    val lockTimeout = uiState.settings?.lockTimeout ?: 5
    // Сброс ключа восстановления (ротация CK, TODO §14.4): только при v2, включённом PIN
    // и локально сохранённом ключе (Keystore-обёртка)
    val canRotate = uiState.settings?.cryptoV2 == true && pinEnabled && viewModel.canResetRecoveryKey()

    var showSetPinDialog by remember { mutableStateOf(false) }
    var showDisablePinDialog by remember { mutableStateOf(false) }
    var showResetKeyDialog by remember { mutableStateOf(false) }

    // Полноэкранный флоу ротации CK / миграции (TODO §14.4)
    if (uiState.migrationActive) {
        org.visorlink.app.ui.screens.saved.CryptoMigrationScreen(
            rollback = uiState.migrationRollback,
            rotate = uiState.migrationRotate,
            stage = uiState.migrationStage,
            textsDone = uiState.migrationTexts,
            textsTotal = uiState.migrationTextsTotal,
            mediaDone = uiState.migrationMedia,
            mediaTotal = uiState.migrationMediaTotal,
            finished = uiState.migrationFinished,
            failed = uiState.migrationFailed,
            recoveryCode = uiState.recoveryCode,
            onDone = { viewModel.finishMigration() }
        )
        return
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
                    modifier = if (uiExperiment) Modifier else Modifier.liquidJelly(topBarJelly),
                    title = {
                        Text(
                            "Настройки Избранного",
                            fontWeight = if (uiExperiment && isM3E) FontWeight.Black else FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        org.visorlink.app.ui.components.VlTopAppBarButton(onClick = {
                            haptic.perform(HapticType.CLICK, hapticEnabled)
                            if (!uiExperiment) topBarJelly.press(0.06f)
                            onNavigateBack()
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад")
                        }
                    }
                )
            }
        ) { padding ->
            if (uiExperiment) {
                val cs = MaterialTheme.colorScheme
                val isDark = cs.surface.luminance() < 0.5f
                val cardBg = if (isM3E) cs.surfaceContainerLow else cs.surfaceContainer.copy(alpha = if (isDark) 0.78f else 0.90f)
                val cardShape = RoundedCornerShape(if (isM3E) 24.dp else 20.dp)
                val cardBorder = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.45f))

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Spacer(modifier = Modifier.height(padding.calculateTopPadding() + 4.dp))

                    Text(
                        text = "PIN-ЗАЩИТА И ШИФРОВАНИЕ",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.primary,
                        modifier = Modifier.padding(start = 4.dp)
                    )

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = cardShape,
                        color = cardBg,
                        border = cardBorder
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // PIN-блокировка
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptic.perform(HapticType.SELECTION, hapticEnabled)
                                        if (!pinEnabled) showSetPinDialog = true
                                        else showDisablePinDialog = true
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(if (pinEnabled) cs.primaryContainer else cs.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (pinEnabled) Icons.Default.Lock else Icons.Default.LockOpen,
                                        contentDescription = null,
                                        tint = if (pinEnabled) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "PIN-блокировка",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurface
                                    )
                                    Text(
                                        text = if (pinEnabled) "Включена · шифрование текстов активно" else "Отключена · данные не шифруются",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = pinEnabled,
                                    onCheckedChange = {
                                        haptic.perform(HapticType.SELECTION, hapticEnabled)
                                        if (it) showSetPinDialog = true
                                        else showDisablePinDialog = true
                                    }
                                )
                            }

                            if (pinEnabled) {
                                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                                // Автоблокировка
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(cs.primaryContainer.copy(alpha = 0.7f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Timer,
                                                contentDescription = null,
                                                tint = cs.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = "Автоблокировка",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = cs.onSurface
                                            )
                                            Text(
                                                text = when (lockTimeout) {
                                                    0 -> "Немедленно при выходе"
                                                    1 -> "Через 1 минуту"
                                                    else -> "Через $lockTimeout минут"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val options = listOf(0 to "Сразу", 5 to "5 мин", 15 to "15 мин", 60 to "1 ч")
                                        options.forEach { (value, label) ->
                                            val selected = lockTimeout == value
                                            val pillShape = RoundedCornerShape(50)
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(pillShape)
                                                    .background(if (selected) cs.primary else cs.surfaceContainerHigh)
                                                    .border(
                                                        1.dp,
                                                        if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.35f),
                                                        pillShape
                                                    )
                                                    .clickable {
                                                        haptic.perform(HapticType.SELECTION, hapticEnabled)
                                                        viewModel.updateLockTimeout(value)
                                                    }
                                                    .padding(vertical = 9.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }

                                if (canRotate) {
                                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                                    // Сбросить ключ восстановления (без обрезки заголовка)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                haptic.perform(HapticType.SELECTION, hapticEnabled)
                                                showResetKeyDialog = true
                                            }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(cs.secondaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Key,
                                                contentDescription = null,
                                                tint = cs.onSecondaryContainer,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Сбросить ключ восстановления",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = cs.onSurface,
                                                maxLines = 2
                                            )
                                            Text(
                                                text = "Новый recovery-код взамен старого · нужен текущий PIN",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onSurfaceVariant
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = null,
                                            tint = cs.onSurfaceVariant.copy(alpha = 0.6f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = pinEnabled,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Surface(
                            shape = cardShape,
                            color = cs.primaryContainer.copy(alpha = 0.42f),
                            border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(cs.primary.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = cs.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = "Шифрование включено",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.primary
                                    )
                                }
                                Text(
                                    text = "Текстовые сообщения зашифрованы на устройстве (AES-GCM-256). Сервер не может их прочитать — только вы, зная PIN.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurface
                                )
                                HorizontalDivider(color = cs.primary.copy(alpha = 0.15f))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = cs.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Фото и голосовые НЕ шифруются.",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.error
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(padding.calculateBottomPadding() + 24.dp))
                }
            } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(padding.calculateTopPadding() + 8.dp))

                VlSettingsSection(
                    title = "PIN-защита и шифрование",
                    modifier = Modifier.liquidPillCardSlideOut(index = 0)
                ) {
                    VlSettingsItem(
                        icon = if (pinEnabled) Icons.Default.Lock else Icons.Default.LockOpen,
                        iconColor = if (pinEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        title = "PIN-блокировка",
                        subtitle = if (pinEnabled) "Включена · шифрование текстов активно" else "Отключена · данные не шифруются",
                        onClick = {
                            haptic.perform(HapticType.SELECTION, hapticEnabled)
                            if (!pinEnabled) showSetPinDialog = true
                            else showDisablePinDialog = true
                        },
                        trailing = {
                            VlSwitch(
                                checked = pinEnabled,
                                onCheckedChange = {
                                    haptic.perform(HapticType.SELECTION, hapticEnabled)
                                    if (it) showSetPinDialog = true
                                    else showDisablePinDialog = true
                                }
                            )
                        }
                    )

                    if (pinEnabled) {
                        VlSettingsItem(
                            icon = Icons.Default.Timer,
                            iconColor = MaterialTheme.colorScheme.primary,
                            title = "Автоблокировка",
                            subtitle = when (lockTimeout) {
                                0    -> "Немедленно при выходе"
                                1    -> "Через 1 минуту"
                                else -> "Через $lockTimeout минут"
                            }
                        )

                        // Селектор интервала времени в современном стиле
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val options = listOf(0 to "Сразу", 5 to "5 мин", 15 to "15 мин", 60 to "1 ч")
                            val cs = MaterialTheme.colorScheme
                            options.forEach { (value, label) ->
                                val selected = lockTimeout == value
                                val chipShape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(16.dp))
                                val bg = if (selected) cs.primaryContainer else cs.surfaceContainerHigh.copy(alpha = 0.5f)
                                val contentColor = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant
                                val border = if (selected) BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f)) else null

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(chipShape)
                                        .then(if (border != null) Modifier.border(border, chipShape) else Modifier)
                                        .background(bg, chipShape)
                                        .clickable {
                                            haptic.perform(HapticType.SELECTION, hapticEnabled)
                                            viewModel.updateLockTimeout(value)
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = contentColor
                                    )
                                }
                            }
                        }

                        // Сброс ключа восстановления (ротация CK, TODO §14.4): контент
                        // пере-шифруется под новый ключ, старый recovery-код станет бесполезным
                        if (canRotate) {
                            VlSettingsItem(
                                icon = Icons.Default.Key,
                                iconColor = MaterialTheme.colorScheme.primary,
                                title = "Сбросить ключ восстановления",
                                subtitle = "Новый recovery-код взамен старого · нужен текущий PIN",
                                onClick = {
                                    haptic.perform(HapticType.SELECTION, hapticEnabled)
                                    showResetKeyDialog = true
                                }
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = pinEnabled,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    WarningBanner(
                        modifier = Modifier.liquidPillCardSlideOut(index = 1)
                    )
                }

                Spacer(modifier = Modifier.height(padding.calculateBottomPadding() + 32.dp))
            }
            }
        }
    }

    if (showSetPinDialog) {
        SetPinDialog(
            onConfirm = { pin -> viewModel.setPin(pin); showSetPinDialog = false },
            onDismiss = { showSetPinDialog = false }
        )
    }

    // Диалог ввода текущего PIN для сброса ключа восстановления: при старте ротации
    // закрывается, вместо него показывается CryptoMigrationScreen (uiState.migrationActive)
    if (showResetKeyDialog && !uiState.migrationActive) {
        org.visorlink.app.ui.components.saved.RecoveryResetPinDialog(
            error = uiState.recoveryResetError,
            onConfirm = { pin -> viewModel.startRecoveryResetFlow(pin) },
            onDismiss = {
                showResetKeyDialog = false
                viewModel.clearRecoveryResetError()
            },
            clearError = { viewModel.clearRecoveryResetError() }
        )
    }

    if (showDisablePinDialog) {
        AlertDialog(
            onDismissRequest = { showDisablePinDialog = false },
            shape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(28.dp)),
            icon = {
                Icon(
                    Icons.Default.LockOpen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = { Text("Отключить PIN-код?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (uiState.settings?.cryptoV2 == true) {
                        "Блокировка по PIN-коду будет снята, но все ваши сообщения в Избранном сохранятся."
                    } else {
                        "Шифрование будет отключено. Все зашифрованные сообщения из Избранного будут безвозвратно удалены, чтобы не оставалось поврежденных данных."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptic.perform(HapticType.CLICK, hapticEnabled)
                        viewModel.disablePin()
                        showDisablePinDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(16.dp))
                ) {
                    Text(
                        if (uiState.settings?.cryptoV2 == true) "Отключить PIN" else "Удалить и отключить",
                        color = MaterialTheme.colorScheme.onError,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDisablePinDialog = false },
                    shape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(16.dp))
                ) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
private fun WarningBanner(
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val shape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(28.dp))

    Surface(
        shape = shape,
        color = cs.primaryContainer.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(cs.primary.copy(alpha = 0.15f), VlTheme.tokens.shapes.adapt(CircleShape)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Шифрование включено",
                    fontWeight = FontWeight.Bold,
                    color = cs.primary,
                    fontSize = 15.sp
                )
            }
            Text(
                text = "Текстовые сообщения зашифрованы на устройстве (AES-GCM-256). Сервер не может их прочитать — только вы, зная PIN.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurface
            )
            HorizontalDivider(color = cs.primary.copy(alpha = 0.15f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = cs.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Фото и голосовые НЕ шифруются.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = cs.error
                )
            }
        }
    }
}

@Composable
private fun SetPinDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    val mismatch = confirmPin.isNotEmpty() && pin != confirmPin

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(28.dp)),
        icon = {
            Icon(
                Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = { Text("Установить PIN-код", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "PIN используется для блокировки Избранного. Текстовые сообщения будут зашифрованы на устройстве.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                VlTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin = it },
                    label = "PIN (4–8 цифр)",
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                VlTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) confirmPin = it },
                    label = "Повторите PIN",
                    isError = mismatch,
                    supportingText = if (mismatch) "PIN не совпадает" else null,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(pin) },
                enabled = pin.length >= 4 && !mismatch && confirmPin == pin,
                shape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(16.dp))
            ) {
                Text("Установить", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(16.dp))
            ) {
                Text("Отмена")
            }
        }
    )
}