package org.visorlink.app.ui.screens.diary

import android.content.Intent
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import org.visorlink.app.R
import org.visorlink.app.ui.components.VlAmbientGlow
import org.visorlink.app.ui.components.VlFab
import org.visorlink.app.ui.components.VlTopAppBar
import org.visorlink.app.ui.components.vlHazeSource
import org.visorlink.app.ui.components.diary.*
import org.visorlink.app.ui.components.liquidJelly
import org.visorlink.app.ui.components.liquidPillCardSlideOut
import org.visorlink.app.ui.components.rememberLiquidJellyState
import org.visorlink.app.ui.theme.LocalUiExperiment2612
import org.visorlink.app.ui.theme.LocalUiExperiment2613
import org.visorlink.app.ui.theme.ThemeViewModel
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.ui.theme.itemFadeSpec
import org.visorlink.app.ui.theme.itemPlacementSpec
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic
import org.koin.compose.viewmodel.koinViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryScreen(
    onNavigateBack: () -> Unit,
    onAddEntry: () -> Unit,
    onEditEntry: (String) -> Unit,
    viewModel: DiaryViewModel = koinViewModel(),
    themeViewModel: ThemeViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = rememberHaptic()
    val hapticEnabled by themeViewModel.hapticEnabled.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val uiExperiment = LocalUiExperiment2612.current
    val isM3E = LocalUiExperiment2613.current

    val topBarJelly = rememberLiquidJellyState(softness = 0.08f, damping = 0.70f)
    val fabJelly = rememberLiquidJellyState(softness = 0.12f, damping = 0.65f, stiffness = 320f)
    val emptyJelly = rememberLiquidJellyState(softness = 0.08f)

    val snackbarHostState = remember { SnackbarHostState() }
    var autoBioTriggered by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.showPinInput) {
        if (uiState.showPinInput && !autoBioTriggered && viewModel.hasBiometricPinSaved()) {
            autoBioTriggered = true
            (context as? FragmentActivity)?.let { activity ->
                viewModel.launchBiometricUnlock(activity) { success ->
                    if (!success) autoBioTriggered = false
                }
            }
        } else if (!uiState.showPinInput) { autoBioTriggered = false }
    }

    LaunchedEffect(uiState.error) { 
        uiState.error?.let { 
            snackbarHostState.showSnackbar(it) 
        } 
    }

    LaunchedEffect(uiState.infoMessage) {
        uiState.infoMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearInfoMessage()
        }
    }

    // Полноэкранный флоу миграции шифрования (TODO §14.4)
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

    if (uiState.showPinInput) {
        DiaryPinDialog(
            pinError              = uiState.pinError,
            hasBiometric          = viewModel.hasBiometricPinSaved(),
            keystoreSecurityLevel = viewModel.getKeystoreSecurityLevel(),
            onPinEntered          = { pin, saveBio -> viewModel.onPinEntered(pin, saveBio, context as? FragmentActivity) },
            onBiometric           = { (context as? FragmentActivity)?.let { viewModel.launchBiometricUnlock(it) } },
            onDismiss             = onNavigateBack,
            clearError            = { viewModel.clearPinError() }
        )
        return
    }


    val exportChooserTitle = stringResource(R.string.diary_export_chooser)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            VlTopAppBar(
                modifier = if (uiExperiment) Modifier else Modifier.liquidJelly(topBarJelly),
                title = {
                    Text(
                        stringResource(R.string.diary_title),
                        fontWeight = if (uiExperiment && isM3E) FontWeight.Black else FontWeight.Bold
                    )
                },
                navigationIcon = {
                    org.visorlink.app.ui.components.VlTopAppBarButton(onClick = {
                        haptic.perform(HapticType.CLICK, hapticEnabled)
                        if (!uiExperiment) topBarJelly.press(0.06f)
                        onNavigateBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                },
                actions = {
                    val exportJelly = rememberLiquidJellyState()
                    org.visorlink.app.ui.components.VlTopAppBarButton(
                        onClick = {
                            haptic.perform(HapticType.CLICK, hapticEnabled)
                            if (!uiExperiment) exportJelly.pulse(0.12f)
                            val xml = viewModel.exportToXml()
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, xml)
                                type = "text/xml"
                            }
                            val shareIntent = Intent.createChooser(sendIntent, exportChooserTitle)
                            context.startActivity(shareIntent)
                        },
                        modifier = if (uiExperiment) Modifier else Modifier.liquidJelly(exportJelly)
                    ) {
                        Icon(Icons.Default.Share, stringResource(R.string.diary_action_export))
                    }
                }
            )
        },
        floatingActionButton = {
            Box(
                modifier = Modifier
                    .padding(bottom = 80.dp)
                    .liquidJelly(fabJelly)
            ) {
                VlFab(
                    onClick = {
                        fabJelly.pulse(0.14f)
                        onAddEntry()
                    },
                    icon = Icons.Default.Add,
                    contentDescription = stringResource(R.string.diary_action_add),
                    hapticEnabled = hapticEnabled
                )
            }
        }
    ) { padding ->
        // Источник backdrop-блюра нижней панели навигации
        Box(Modifier.fillMaxSize().padding(padding).vlHazeSource()) {
            VlAmbientGlow()
            org.visorlink.app.ui.components.WinterHolographicBackdrop(
                enabled = org.visorlink.app.ui.theme.LocalWinterThemeActive.current
            )
            org.visorlink.app.ui.components.WinterFrostEdge(
                enabled = org.visorlink.app.ui.theme.LocalWinterThemeActive.current,
                modifier = Modifier.align(Alignment.TopCenter)
            )

            val filteredEntries = remember(uiState.entries, uiState.selectedDate) {
                uiState.entries.filter { 
                    val entryCal = Calendar.getInstance().apply { time = it.createdAt?.toDate() ?: Date() }
                    entryCal.get(Calendar.DAY_OF_YEAR) == uiState.selectedDate.get(Calendar.DAY_OF_YEAR) &&
                    entryCal.get(Calendar.YEAR) == uiState.selectedDate.get(Calendar.YEAR)
                }
            }

            val triggerKey = remember(uiState.selectedDate.timeInMillis, filteredEntries.size) {
                "${uiState.selectedDate.timeInMillis}_${filteredEntries.size}"
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "stats") {
                    if (uiExperiment) {
                        val cs = MaterialTheme.colorScheme
                        val isDark = cs.surface.luminance() < 0.5f
                        val cardBg = if (isM3E) cs.surfaceContainerLow else cs.surfaceContainer.copy(alpha = if (isDark) 0.78f else 0.90f)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(if (isM3E) 26.dp else 22.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DiaryModernStatCell(
                                    icon = Icons.Default.Bookmark,
                                    tint = cs.primary,
                                    value = uiState.stats.totalEntries.toString(),
                                    label = "Всего",
                                    modifier = Modifier.weight(1f)
                                )
                                DiaryModernStatCell(
                                    icon = Icons.Default.CalendarMonth,
                                    tint = cs.secondary,
                                    value = uiState.stats.monthlyEntries.toString(),
                                    label = "За месяц",
                                    modifier = Modifier.weight(1f)
                                )
                                DiaryModernStatCell(
                                    icon = Icons.Default.LocalFireDepartment,
                                    tint = Color(0xFFF97316),
                                    value = "${uiState.stats.currentStreak} дн",
                                    label = "Стрик",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidPillCardSlideOut(
                                    index = 0,
                                    triggerKey = triggerKey
                                )
                        ) {
                            DiaryStatsCard(uiState.stats)
                        }
                    }
                }
                item(key = "date_selector") {
                    if (uiExperiment) {
                        val cs = MaterialTheme.colorScheme
                        val isDark = cs.surface.luminance() < 0.5f
                        val cardBg = if (isM3E) cs.surfaceContainerLow else cs.surfaceContainer.copy(alpha = if (isDark) 0.78f else 0.90f)
                        val fmt = remember { SimpleDateFormat("EEE, d MMM", Locale.getDefault()) }
                        val todayCal = remember { Calendar.getInstance() }
                        val isToday = uiState.selectedDate.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                            uiState.selectedDate.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(50),
                            color = cardBg,
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                FilledTonalIconButton(
                                    onClick = {
                                        val prev = (uiState.selectedDate.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
                                        viewModel.onDateSelected(prev)
                                    },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Предыдущий день")
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = fmt.format(uiState.selectedDate.time),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurface
                                    )
                                    if (isToday) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = cs.primaryContainer
                                        ) {
                                            Text(
                                                text = "Сегодня",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = cs.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                FilledTonalIconButton(
                                    onClick = {
                                        val next = (uiState.selectedDate.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
                                        viewModel.onDateSelected(next)
                                    },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Следующий день")
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidPillCardSlideOut(
                                    index = 1,
                                    triggerKey = triggerKey
                                )
                        ) {
                            DateSelector(
                                selectedDate = uiState.selectedDate,
                                onDateSelected = { viewModel.onDateSelected(it) }
                            )
                        }
                    }
                }

                if (filteredEntries.isEmpty()) {
                    item(key = "empty_state") {
                        if (uiExperiment) {
                            val cs = MaterialTheme.colorScheme
                            val isDark = cs.surface.luminance() < 0.5f
                            val cardBg = if (isM3E) cs.surfaceContainerLow else cs.surfaceContainer.copy(alpha = if (isDark) 0.78f else 0.90f)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(if (isM3E) 26.dp else 22.dp),
                                color = cardBg,
                                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.45f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(cs.primaryContainer.copy(alpha = 0.7f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Outlined.EditNote,
                                            contentDescription = null,
                                            modifier = Modifier.size(30.dp),
                                            tint = cs.primary
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.diary_empty_date),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Запишите мысли, идеи или важные моменты дня.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Button(
                                        onClick = onAddEntry,
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = cs.primary,
                                            contentColor = cs.onPrimary
                                        )
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Написать запись", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else {
                            LaunchedEffect(uiState.selectedDate) {
                                emptyJelly.pulse(0.12f)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp)
                                    .liquidJelly(emptyJelly),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Outlined.EditNote,
                                        null,
                                        modifier = Modifier.size(64.dp),
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        stringResource(R.string.diary_empty_date),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    itemsIndexed(
                        items = filteredEntries,
                        key = { _, entry -> entry.id }
                    ) { index, entry ->
                        val diaryTokens = VlTheme.tokens
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem(
                                    fadeInSpec = diaryTokens.itemFadeSpec(),
                                    placementSpec = diaryTokens.itemPlacementSpec(),
                                    fadeOutSpec = diaryTokens.itemFadeSpec(),
                                )
                                .liquidPillCardSlideOut(
                                    index = index + 2,
                                    triggerKey = triggerKey
                                )
                        ) {
                            DiaryEntryCard(
                                entry = entry,
                                onClick = { onEditEntry(entry.id) },
                                onDelete = { viewModel.deleteEntry(entry.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiaryModernStatCell(
    icon: ImageVector,
    tint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = cs.onSurface,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
