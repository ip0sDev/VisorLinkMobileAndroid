package org.visorlink.app.ui.appcheck

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.auth.FirebaseAuth
import org.koin.compose.viewmodel.koinViewModel
import org.visorlink.app.BuildConfig
import org.visorlink.app.R
import org.visorlink.app.ui.components.VlButton
import org.visorlink.app.ui.theme.*
import org.visorlink.app.utils.AppCheckManager
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic

private const val GOOGLE_PLAY_URL = "https://play.google.com/store/apps/details?id=org.visorlink.app"

/**
 * Обёртка контента приложения с политикой App Check по flavor:
 *
 * - `play` (Google Play, вне DEBUG): полная строгая проверка App Check. При отказе
 *   приложение полностью блокируется без возможности продолжить — доступны только повторная
 *   проверка и переход в Google Play.
 * - `standalone` (GitHub / Ipos Store APK): проверка идёт в фоне и НЕ блокирует запуск или вход.
 *   При непройденном App Check блокируется только регистрация новых аккаунтов (просит
 *   зарегистрироваться на visorlink.org), а вход идёт через Cloudflare Turnstile с пометкой сессии.
 */
@Composable
fun AppCheckGuard(
    viewModel: AppCheckViewModel = koinViewModel(),
    themeViewModel: ThemeViewModel = koinViewModel(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val hapticEnabled by themeViewModel.hapticEnabled.collectAsStateWithLifecycle()
    val haptic = rememberHaptic()

    val isPlayBuild = BuildConfig.FLAVOR == "play"
    val isDebug = BuildConfig.DEBUG
    val isLoggedIn = remember { FirebaseAuth.getInstance().currentUser != null }

    var initialDone by remember {
        mutableStateOf(!isPlayBuild || isLoggedIn || AppCheckManager.isInitialAttestationDone(context))
    }

    LaunchedEffect(Unit) {
        if (state is AppCheckManager.State.Idle) {
            viewModel.check(forceRefresh = false)
        }
    }

    LaunchedEffect(state) {
        if (state is AppCheckManager.State.Valid) {
            AppCheckManager.setInitialAttestationDone(context, true)
            initialDone = true
        }
    }

    // Play-сборка: при непройденном App Check (первичном или фоновом) полностью блокируем приложение
    if (isPlayBuild && !isDebug) {
        val blockedByError = state is AppCheckManager.State.Invalid
        if (!initialDone || blockedByError) {
            PlayAttestationBlockedScreen(
                state = state,
                onRetry = {
                    haptic.perform(HapticType.CLICK, hapticEnabled)
                    viewModel.retry()
                },
                onOpenPlayStore = {
                    haptic.perform(HapticType.CLICK, hapticEnabled)
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GOOGLE_PLAY_URL)))
                    }
                }
            )
            return
        }
    }

    // Standalone (или Play с пройденным App Check / DEBUG): контент доступен сразу
    content()
}

@Composable
private fun PlayAttestationBlockedScreen(
    state: AppCheckManager.State,
    onRetry: () -> Unit,
    onOpenPlayStore: () -> Unit,
) {
    val isInvalid = state is AppCheckManager.State.Invalid

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isInvalid) Icons.Default.Warning else Icons.Default.Security,
                contentDescription = null,
                tint = if (isInvalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp)
            )

            Spacer(Modifier.height(24.dp))

            Text(
                text = stringResource(
                    if (isInvalid) R.string.appcheck_play_blocked_title
                    else R.string.appcheck_precheck_title
                ),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = stringResource(
                    if (isInvalid) R.string.appcheck_play_blocked_desc
                    else R.string.appcheck_precheck_desc
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(32.dp))

            if (!isInvalid) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            } else {
                VlButton(
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.appcheck_retry))
                }

                Spacer(Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onOpenPlayStore,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.appcheck_open_play_store))
                }
            }
        }
    }
}
