package org.visorlink.app.ui.screens.settings

import org.visorlink.app.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.visorlink.app.ui.components.VlSettingsItem
import org.visorlink.app.ui.components.VlSettingsSection
import org.visorlink.app.ui.components.VlSwitch
import org.visorlink.app.ui.components.VlTopAppBar
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ToggleOff
import androidx.compose.material.icons.filled.ToggleOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.visorlink.app.data.repository.UserRepository
import org.visorlink.app.data.repository.WrappedRepository
import org.visorlink.app.ui.wrapped.WrappedOverlay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlagFlipperScreen(
    onBack: () -> Unit,
    viewModel: FlagFlipperViewModel = koinViewModel()
) {
    val flagsState by viewModel.flags.collectAsStateWithLifecycle()
    val wrappedRepo: WrappedRepository = koinInject()
    val userRepo: UserRepository = koinInject()
    val currentUser by remember { userRepo.currentUserFlow() }.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    var testWrappedData by remember { mutableStateOf<org.visorlink.app.data.model.WrappedData?>(null) }
    var testWrappedPreview by remember { mutableStateOf(false) }
    var testWrappedForceFrost by remember { mutableStateOf(false) }

    // Flipper открывает только test_flag с сервера: сняли флаг — экран закрывается
    if (!flagsState.testFlag && !org.visorlink.app.BuildConfig.DEBUG) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val keys = flagsState.flippableKeys

    Scaffold(
        topBar = {
            VlTopAppBar(
                title = { Text(stringResource(R.string.flag_flipper_title)) },
                navigationIcon = {
                    org.visorlink.app.ui.components.VlTopAppBarButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (keys.isEmpty()) {
                item {
                    Box(Modifier.fillParentMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.flag_flipper_empty),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                item {
                    val sectionTitle = if (org.visorlink.app.BuildConfig.DEBUG) {
                        stringResource(R.string.flag_flipper_section_debug)
                    } else {
                        stringResource(R.string.flag_flipper_section)
                    }

                    // Быстрый выбор варианта UI-эксперимента (0..5)
                    val currentVariant = flagsState.uiExperimentVariant
                    VlSettingsSection(title = "UI Experiment (${org.visorlink.app.data.model.flags.AppFlags.UI_EXPERIMENT_2612})") {
                        val variantRows = listOf(
                            listOf(0 to "0 · Старый", 1 to "1 · Glass", 2 to "2 · Editorial"),
                            listOf(3 to "3 · Precision", 4 to "4 · Depth", 5 to "5 · Spatial")
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            variantRows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowItems.forEach { (code, label) ->
                                        val selected = currentVariant == code
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                viewModel.setIntFlag(
                                                    org.visorlink.app.data.model.flags.AppFlags.UI_EXPERIMENT_2612,
                                                    code
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = label,
                                                    maxLines = 1,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    VlSettingsSection(title = sectionTitle) {
                        keys.forEachIndexed { index, key ->
                            val enabled = flagsState.isEnabled(key)
                            val serverOn = flagsState.serverValue(key)
                            val override = flagsState.overrideOf(key)
                            val subtitleRes = when {
                                serverOn && override == false -> R.string.flag_flipper_off_locally
                                serverOn -> R.string.flag_flipper_on_server
                                override == true -> R.string.flag_flipper_on_locally
                                else -> R.string.flag_flipper_off_server
                            }
                            VlSettingsItem(
                                icon = if (enabled) Icons.Default.ToggleOn else Icons.Default.ToggleOff,
                                title = key,
                                subtitle = stringResource(subtitleRes),
                                index = index,
                                total = keys.size,
                                onClick = { viewModel.toggleFlag(key, !enabled) },
                                trailing = {
                                    VlSwitch(
                                        checked = enabled,
                                        onCheckedChange = { viewModel.toggleFlag(key, it) }
                                    )
                                }
                            )
                        }
                    }
                    val footerText = if (org.visorlink.app.BuildConfig.DEBUG) {
                        stringResource(R.string.flag_flipper_footer_debug)
                    } else {
                        stringResource(R.string.flag_flipper_footer)
                    }
                    Text(
                        text = footerText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 12.dp)
                    )

                    VlSettingsSection(title = "VisorLink Wrapped 2026") {
                        VlSettingsItem(
                            icon = Icons.Default.AutoAwesome,
                            title = stringResource(R.string.wrapped_dev_test_title),
                            subtitle = stringResource(R.string.wrapped_dev_test_sub),
                            index = 0,
                            total = 3,
                            onClick = {
                                scope.launch {
                                    val uid = currentUser?.uid.orEmpty()
                                    val remote = if (uid.isNotBlank()) {
                                        try { wrappedRepo.fetchWrapped(uid) } catch (_: Exception) { null }
                                    } else null
                                    testWrappedForceFrost = false
                                    testWrappedPreview = remote == null
                                    testWrappedData = remote ?: WrappedRepository.mockData(
                                        displayName = currentUser?.displayName ?: "Alexey",
                                        username = currentUser?.username ?: "alexey",
                                    )
                                }
                            },
                        )
                        VlSettingsItem(
                            icon = Icons.Default.AutoAwesome,
                            title = stringResource(R.string.wrapped_dev_test_frost_title),
                            subtitle = stringResource(R.string.wrapped_dev_test_frost_sub),
                            index = 1,
                            total = 3,
                            onClick = {
                                scope.launch {
                                    val uid = currentUser?.uid.orEmpty()
                                    val remote = if (uid.isNotBlank()) {
                                        try { wrappedRepo.fetchWrapped(uid) } catch (_: Exception) { null }
                                    } else null
                                    testWrappedForceFrost = true
                                    testWrappedPreview = remote == null
                                    testWrappedData = remote ?: WrappedRepository.mockData(
                                        displayName = currentUser?.displayName ?: "Alexey",
                                        username = currentUser?.username ?: "alexey",
                                    )
                                }
                            },
                        )
                        VlSettingsItem(
                            icon = Icons.Default.RestartAlt,
                            title = stringResource(R.string.wrapped_dev_reset_banner),
                            subtitle = stringResource(R.string.wrapped_dev_reset_banner_sub),
                            index = 2,
                            total = 3,
                            onClick = {
                                val uid = currentUser?.uid.orEmpty()
                                if (uid.isNotBlank()) wrappedRepo.resetBannerDismiss(uid)
                            },
                        )
                    }
                }
            }
        }
    }

    if (testWrappedData != null) {
        WrappedOverlay(
            data = testWrappedData!!,
            uid = currentUser?.uid.orEmpty(),
            isPreview = testWrappedPreview,
            forceFrost = testWrappedForceFrost,
            onDismiss = { testWrappedData = null },
        )
    }
}
