package org.visorlink.app.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.visorlink.app.R
import org.visorlink.app.data.repository.SessionInfo
import org.visorlink.app.ui.components.VlAlertDialog
import org.visorlink.app.ui.components.VlCard
import org.visorlink.app.ui.components.VlDialogButton
import org.visorlink.app.ui.components.VlIconTray
import org.visorlink.app.ui.components.VlTopAppBar
import org.visorlink.app.ui.components.VlTopAppBarButton
import org.visorlink.app.ui.theme.LocalUiExperiment2612
import org.visorlink.app.ui.theme.LocalUiExperiment2613
import org.visorlink.app.utils.SessionDescriber
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SessionsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    val uiExperiment = LocalUiExperiment2612.current
    val isM3E = LocalUiExperiment2613.current

    var toTerminate by remember { mutableStateOf<SessionInfo?>(null) }
    var confirmAll by remember { mutableStateOf(false) }

    val currentSession = remember(state.sessions) { state.sessions.firstOrNull { it.isCurrent } }
    val otherSessions = remember(state.sessions) { state.sessions.filter { !it.isCurrent } }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            VlTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.sessions_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = if (uiExperiment && isM3E) FontWeight.Black else FontWeight.Bold
                    )
                },
                navigationIcon = {
                    VlTopAppBarButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            state.error?.let {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = cs.errorContainer
                ) {
                    Text(
                        text = it,
                        color = cs.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            if (uiExperiment) {
                val isDark = cs.surface.luminance() < 0.5f
                val cardBg = if (isM3E) cs.surfaceContainerLow else cs.surfaceContainer.copy(alpha = if (isDark) 0.78f else 0.90f)
                val pillShape = RoundedCornerShape(50)

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Краткая сводка по активным сессиям
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(if (isM3E) 24.dp else 20.dp),
                            color = cs.primaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.2f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(cs.primary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Devices,
                                        contentDescription = null,
                                        tint = cs.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Активных устройств: ${state.sessions.size}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurface
                                    )
                                    Text(
                                        text = if (state.tfaEnabled) "Двухфакторная защита включена" else "Завершите незнакомые сеансы",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (currentSession != null) {
                        item {
                            Text(
                                text = "ТЕКУЩИЙ СЕАНС",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = cs.primary,
                                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                            )
                        }
                        item(key = currentSession.id) {
                            ModernSessionCard(
                                s = currentSession,
                                tfaEnabled = state.tfaEnabled,
                                cardBg = cardBg,
                                isM3E = isM3E,
                                enabled = !state.isBusy,
                                onTerminate = {}
                            )
                        }
                    }

                    if (otherSessions.isNotEmpty()) {
                        item {
                            Text(
                                text = "ДРУГИЕ УСТРОЙСТВА",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                            )
                        }
                        items(otherSessions, key = { it.id }) { s ->
                            ModernSessionCard(
                                s = s,
                                tfaEnabled = state.tfaEnabled,
                                cardBg = cardBg,
                                isM3E = isM3E,
                                enabled = !state.isBusy,
                                onTerminate = { toTerminate = s }
                            )
                        }
                    }
                }

                if (otherSessions.isNotEmpty()) {
                    Button(
                        onClick = { confirmAll = true },
                        enabled = !state.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .navigationBarsPadding()
                            .height(50.dp),
                        shape = pillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.errorContainer,
                            contentColor = cs.onErrorContainer
                        )
                    ) {
                        if (state.isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = cs.onErrorContainer
                            )
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Default.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = stringResource(R.string.sessions_terminate_all),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.sessions, key = { it.id }) { s ->
                        SessionCard(s, tfaEnabled = state.tfaEnabled, enabled = !state.isBusy) { toTerminate = s }
                    }
                }
                if (state.sessions.any { !it.isCurrent }) {
                    VlDialogButton(
                        onClick = { confirmAll = true },
                        isDestructive = true,
                        isLoading = state.isBusy,
                        modifier = Modifier.fillMaxWidth().padding(16.dp).navigationBarsPadding(),
                    ) { Text(stringResource(R.string.sessions_terminate_all)) }
                }
            }
        }
    }

    toTerminate?.let { s ->
        VlAlertDialog(
            onDismissRequest = { toTerminate = null },
            title = { Text(stringResource(R.string.sessions_confirm_one_title)) },
            text = { Text(deviceName(s)) },
            confirmButton = {
                VlDialogButton(onClick = { viewModel.terminate(s.id); toTerminate = null }, isDestructive = true) {
                    Text(stringResource(R.string.sessions_terminate))
                }
            },
            dismissButton = { VlDialogButton(onClick = { toTerminate = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    if (confirmAll) {
        VlAlertDialog(
            onDismissRequest = { confirmAll = false },
            title = { Text(stringResource(R.string.sessions_confirm_all_title)) },
            text = { Text(stringResource(R.string.sessions_confirm_all_text)) },
            confirmButton = {
                VlDialogButton(onClick = { viewModel.terminateOthers(); confirmAll = false }, isDestructive = true) {
                    Text(stringResource(R.string.sessions_terminate))
                }
            },
            dismissButton = { VlDialogButton(onClick = { confirmAll = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun ModernSessionCard(
    s: SessionInfo,
    tfaEnabled: Boolean,
    cardBg: Color,
    isM3E: Boolean,
    enabled: Boolean,
    onTerminate: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.surface.luminance() < 0.5f
    val mobile = remember(s) { SessionDescriber.describe(s).isMobile }
    val showTfaPending = tfaEnabled && !s.tfaVerified
    val pillShape = RoundedCornerShape(50)
    val okColor = Color(0xFF10B981)
    val warnColor = Color(0xFFF59E0B)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (isM3E) 24.dp else 20.dp),
        color = cardBg,
        border = BorderStroke(
            width = 1.dp,
            color = if (s.isCurrent) cs.primary.copy(alpha = 0.35f) else cs.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.45f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (s.isCurrent) cs.primaryContainer else cs.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (mobile) Icons.Default.PhoneAndroid else Icons.Default.Computer,
                        contentDescription = null,
                        tint = if (s.isCurrent) cs.onPrimaryContainer else cs.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = deviceName(s),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(
                            R.string.sessions_last_active,
                            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(s.lastSeenAt)),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            if (s.isCurrent || showTfaPending || !s.isCurrent) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (s.isCurrent) {
                            Surface(
                                shape = pillShape,
                                color = okColor.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = okColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.sessions_this_device),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = okColor
                                    )
                                }
                            }
                        }
                        if (showTfaPending) {
                            Surface(
                                shape = pillShape,
                                color = warnColor.copy(alpha = 0.15f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WarningAmber,
                                        contentDescription = null,
                                        tint = warnColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.sessions_tfa_pending),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = warnColor
                                    )
                                }
                            }
                        }
                    }

                    if (!s.isCurrent) {
                        FilledTonalButton(
                            onClick = onTerminate,
                            enabled = enabled,
                            shape = pillShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier.height(34.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = cs.errorContainer,
                                contentColor = cs.onErrorContainer
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.sessions_terminate),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionCard(s: SessionInfo, tfaEnabled: Boolean, enabled: Boolean, onTerminate: () -> Unit) {
    val mobile = remember(s) { SessionDescriber.describe(s).isMobile }
    VlCard(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            VlIconTray(icon = if (mobile) Icons.Default.PhoneAndroid else Icons.Default.Computer)
            Column(Modifier.weight(1f)) {
                Text(deviceName(s), style = MaterialTheme.typography.titleMedium)
                val tags = buildList {
                    if (s.isCurrent) add(stringResource(R.string.sessions_this_device))
                    if (tfaEnabled && !s.tfaVerified) add(stringResource(R.string.sessions_tfa_pending))
                }
                if (tags.isNotEmpty()) {
                    Text(tags.joinToString(" · "), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Text(
                    stringResource(
                        R.string.sessions_last_active,
                        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(s.lastSeenAt)),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!s.isCurrent) {
                VlDialogButton(onClick = onTerminate, isDestructive = true, enabled = enabled) { Text(stringResource(R.string.sessions_terminate)) }
            }
        }
    }
}

/**
 * Android-приложение: «VisorLink 4.3.00 · Google Pixel 8 · Android 14» (раньше вход с Android
 * писался с User-Agent okhttp и был «Неизвестным устройством»), остальное — «браузер · ОС».
 */
@Composable
private fun deviceName(s: SessionInfo): String =
    SessionDescriber.describe(s).label ?: stringResource(R.string.sessions_unknown_device)
