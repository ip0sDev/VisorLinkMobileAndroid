package org.visorlink.app.ui.screens.settings

import android.app.ActivityManager
import android.content.ClipData
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel
import org.visorlink.app.BuildConfig
import org.visorlink.app.R
import org.visorlink.app.ui.appcheck.AppCheckViewModel
import org.visorlink.app.ui.components.VlTopAppBar
import org.visorlink.app.ui.components.VlTopAppBarButton
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.utils.AppCheckManager
import org.visorlink.app.utils.DeviceInfoProvider
import org.visorlink.app.utils.DiagnosticLogBuffer
import java.io.File
import java.util.Date
import java.util.Locale

private enum class DiagnosticTab(val label: String, val icon: ImageVector) {
    OVERVIEW("Обзор", Icons.Default.VerifiedUser),
    PERFORMANCE("Память и FPS", Icons.Default.Speed),
    LOGS("Журнал", Icons.Default.Terminal)
}

private data class PerfSnapshot(
    val heapUsedMb: Long = 0L,
    val heapTotalMb: Long = 0L,
    val heapMaxMb: Long = 1L,
    val ramAvailMb: Long = 0L,
    val ramTotalMb: Long = 1L,
    val lowMemory: Boolean = false,
    val activeThreads: Int = 0,
    val cpuCores: Int = 1,
    val cacheSizeMb: Double = 0.0,
    val filesSizeMb: Double = 0.0
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppCheckDiagnosticScreen(
    onNavigateBack: () -> Unit,
    viewModel: AppCheckViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val serverIntegrity by viewModel.serverIntegrity.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val debugSecret = remember { AppCheckManager.getOrCreateDebugSecret(context) }

    var selectedTab by remember { mutableStateOf(DiagnosticTab.OVERVIEW) }
    var logRefreshTick by remember { mutableIntStateOf(0) }
    var fps by remember { mutableIntStateOf(0) }
    var avgFrameMs by remember { mutableDoubleStateOf(0.0) }
    var perf by remember { mutableStateOf(PerfSnapshot()) }

    // Живой счётчик FPS (активен только на вкладке производительности)
    LaunchedEffect(selectedTab) {
        if (selectedTab != DiagnosticTab.PERFORMANCE) return@LaunchedEffect
        var frames = 0
        var windowStartNanos = 0L
        var totalFrameNanos = 0L
        var lastFrameNanos = 0L
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (windowStartNanos == 0L) {
                    windowStartNanos = frameNanos
                    lastFrameNanos = frameNanos
                } else {
                    totalFrameNanos += (frameNanos - lastFrameNanos)
                    lastFrameNanos = frameNanos
                    frames++
                    val elapsed = frameNanos - windowStartNanos
                    if (elapsed >= 1_000_000_000L) {
                        fps = ((frames * 1_000_000_000.0) / elapsed).toInt().coerceAtLeast(1)
                        avgFrameMs = if (frames > 0) (totalFrameNanos / frames.toDouble()) / 1_000_000.0 else 0.0
                        frames = 0
                        totalFrameNanos = 0L
                        windowStartNanos = frameNanos
                    }
                }
            }
        }
    }

    // Периодический сбор снимка памяти/кэша (раз в секунду на вкладке производительности)
    LaunchedEffect(selectedTab) {
        if (selectedTab != DiagnosticTab.PERFORMANCE) return@LaunchedEffect
        while (isActive) {
            perf = withContext(Dispatchers.IO) { collectPerfSnapshot(context) }
            delay(1200L)
        }
    }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            VlTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.appcheck_diagnostic_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    VlTopAppBarButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    VlTopAppBarButton(
                        onClick = {
                            if (selectedTab == DiagnosticTab.LOGS) {
                                logRefreshTick++
                                Toast.makeText(context, "Журнал обновлён", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.refresh()
                                Toast.makeText(context, "Проверка запущена", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.action_refresh))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Вкладки-пилюли
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DiagnosticTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    val pillShape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(50))
                    Row(
                        modifier = Modifier
                            .clip(pillShape)
                            .background(if (isSelected) cs.primary else cs.surfaceContainerHigh)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) cs.primary else cs.outlineVariant.copy(alpha = 0.5f),
                                shape = pillShape
                            )
                            .clickable { selectedTab = tab }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = if (isSelected) cs.onPrimary else cs.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) cs.onPrimary else cs.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            when (selectedTab) {
                DiagnosticTab.OVERVIEW -> OverviewTab(
                    state = state,
                    serverIntegrity = serverIntegrity,
                    debugSecret = debugSecret,
                    context = context,
                    onRetryCheck = { viewModel.refresh() }
                )
                DiagnosticTab.PERFORMANCE -> PerformanceTab(
                    perf = perf,
                    fps = fps,
                    avgFrameMs = avgFrameMs,
                    context = context
                )
                DiagnosticTab.LOGS -> LogsTab(
                    refreshTick = logRefreshTick,
                    onRefresh = { logRefreshTick++ },
                    context = context
                )
            }
        }
    }
}

@Composable
private fun OverviewTab(
    state: AppCheckManager.State,
    serverIntegrity: AppCheckManager.ServerIntegrityResult?,
    debugSecret: String,
    context: Context,
    onRetryCheck: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val cardShape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(22.dp))
    val pillShape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(50))
    val deviceInfo = remember { DeviceInfoProvider.getDeviceInfo(context) }
    val networkLabel = remember { getNetworkTypeLabel(context) }
    val uid = remember { FirebaseAuth.getInstance().currentUser?.uid ?: "—" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Вердикт App Check
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.appcheck_verdict),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = cs.primary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (state) {
                        is AppCheckManager.State.Valid -> {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981).copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.appcheck_secure),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.appcheck_secure_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                        is AppCheckManager.State.Invalid -> {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(cs.errorContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Error,
                                    contentDescription = null,
                                    tint = cs.onErrorContainer,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.appcheck_insecure),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.appcheck_insecure_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                        is AppCheckManager.State.Idle, is AppCheckManager.State.Checking -> {
                            CircularProgressIndicator(modifier = Modifier.size(34.dp), strokeWidth = 3.dp)
                            Text(
                                text = stringResource(R.string.appcheck_checking),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (state is AppCheckManager.State.Invalid) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cs.errorContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = null,
                                tint = cs.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = state.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onErrorContainer
                            )
                        }
                    }
                }

                Button(
                    onClick = onRetryCheck,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = pillShape
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.appcheck_retry),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // 3-слойная серверная проверка целостности (Play Integrity + Key Attestation + Эвристики)
        if (serverIntegrity != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = cardShape,
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Проверка целостности (сервер)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (serverIntegrity.verified) cs.primary else cs.error
                    )
                    DiagInfoRow(
                        "Режим",
                        if (serverIntegrity.mode == "light") "Облегчённый (Key Attestation)"
                        else "Полный (PI + Key Attestation)"
                    )
                    DiagInfoRow(
                        "Итог",
                        if (serverIntegrity.verified) "Подтверждено" else "Не подтверждено"
                    )
                    DiagInfoRow(
                        "Play Integrity",
                        when {
                            serverIntegrity.piSkipped -> "Пропущено (облегчённый режим)"
                            !serverIntegrity.piAvailable -> "Недоступно"
                            serverIntegrity.piDevice.isEmpty() -> "NO_INTEGRITY"
                            else -> serverIntegrity.piDevice.joinToString(", ")
                        }
                    )
                    if (serverIntegrity.piApp != null) {
                        DiagInfoRow("Приложение PI", serverIntegrity.piApp)
                    }
                    DiagInfoRow(
                        "Key Attestation",
                        if (!serverIntegrity.kaPresent) "Нет цепочки"
                        else buildString {
                            append(serverIntegrity.kaLevel ?: "UNKNOWN")
                            serverIntegrity.kaLocked?.let { append(if (it) " • Locked" else " • UNLOCKED") }
                            serverIntegrity.kaBoot?.let { append(" • $it") }
                        }
                    )
                    if (serverIntegrity.anomalies.isNotEmpty()) {
                        DiagInfoRow("Аномалии", serverIntegrity.anomalies.joinToString(", "))
                    }
                    if (serverIntegrity.reasons.isNotEmpty()) {
                        DiagInfoRow("Причины отказа", serverIntegrity.reasons.joinToString(", "))
                    }
                }
            }
        }

        // Сводка окружения
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Система и сборка",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.primary
                )
                DiagInfoRow("Версия", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                DiagInfoRow("Тип сборки", "${BuildConfig.BUILD_TYPE} • ${BuildConfig.FLAVOR}")
                DiagInfoRow("Устройство", "${deviceInfo.manufacturer} ${deviceInfo.model}")
                DiagInfoRow("ОС", "${deviceInfo.osVersion} (API ${deviceInfo.sdkInt})")
                DiagInfoRow("Экран", "${deviceInfo.screenResolution} • ${deviceInfo.densityDpi} dpi")
                DiagInfoRow("Сеть", networkLabel)
                DiagInfoRow("Локаль / TZ", "${deviceInfo.language} • ${deviceInfo.timeZone}")
                DiagInfoRow("UID", uid)
            }
        }

        // Debug App Check Token (только в debug-сборке)
        if (BuildConfig.DEBUG) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = cardShape,
                color = cs.secondaryContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Debug App Check Token",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSecondaryContainer
                    )
                    Text(
                        text = "Firebase Console → App Check → Apps → ⋮ → Manage debug tokens",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSecondaryContainer.copy(alpha = 0.85f)
                    )
                    SelectionContainer {
                        Text(
                            text = debugSecret,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            fontFamily = FontFamily.Monospace,
                            color = cs.primary
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            copyToClipboard(context, "VisorLink Debug Token", debugSecret)
                            Toast.makeText(context, "Debug токен скопирован", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = pillShape
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Скопировать Debug токен", maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PerformanceTab(
    perf: PerfSnapshot,
    fps: Int,
    avgFrameMs: Double,
    context: Context
) {
    val cs = MaterialTheme.colorScheme
    val cardShape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(22.dp))
    val pillShape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(50))

    val heapProgress = (perf.heapUsedMb.toFloat() / perf.heapMaxMb.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    val ramUsedMb = (perf.ramTotalMb - perf.ramAvailMb).coerceAtLeast(0L)
    val ramProgress = (ramUsedMb.toFloat() / perf.ramTotalMb.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    val fpsColor = when {
        fps == 0 -> cs.onSurfaceVariant
        fps >= 55 -> Color(0xFF10B981)
        fps >= 35 -> Color(0xFFF59E0B)
        else -> cs.error
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // FPS и время кадра
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Рендеринг UI",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = cs.primary
                    )
                    Text(
                        text = if (fps > 0) "Средний кадр: ${String.format(Locale.US, "%.1f", avgFrameMs)} мс" else "Измерение кадров…",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = fpsColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = if (fps > 0) "$fps FPS" else "— FPS",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = fpsColor
                    )
                }
            }
        }

        // JVM Heap
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Memory, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "JVM Heap",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = cs.primary
                        )
                    }
                    Text(
                        text = "${perf.heapUsedMb} / ${perf.heapMaxMb} МБ",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                LinearProgressIndicator(
                    progress = { heapProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(pillShape),
                    color = if (heapProgress > 0.85f) cs.error else cs.primary,
                    trackColor = cs.surfaceContainerHighest
                )
                Text(
                    text = "Выделено сейчас: ${perf.heapTotalMb} МБ • Потоков: ${perf.activeThreads} • Ядер CPU: ${perf.cpuCores}",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        }

        // Системная RAM
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Оперативная память (RAM)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = cs.primary
                    )
                    Text(
                        text = "$ramUsedMb / ${perf.ramTotalMb} МБ",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                LinearProgressIndicator(
                    progress = { ramProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(pillShape),
                    color = if (perf.lowMemory || ramProgress > 0.9f) cs.error else cs.primary,
                    trackColor = cs.surfaceContainerHighest
                )
                Text(
                    text = "Свободно: ${perf.ramAvailMb} МБ${if (perf.lowMemory) " • Низкая память!" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (perf.lowMemory) cs.error else cs.onSurfaceVariant
                )
            }
        }

        // Хранилище и кэш
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Storage, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Локальное хранилище",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = cs.primary
                    )
                }
                DiagInfoRow("Кэш (cacheDir)", String.format(Locale.US, "%.2f МБ", perf.cacheSizeMb))
                DiagInfoRow("Данные (filesDir)", String.format(Locale.US, "%.2f МБ", perf.filesSizeMb))
            }
        }

        Button(
            onClick = {
                val report = buildString {
                    appendLine("VisorLink Performance Snapshot (${BuildConfig.VERSION_NAME} - ${BuildConfig.VERSION_CODE})")
                    appendLine("Time: ${Date()}")
                    appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} / Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                    appendLine("FPS: $fps (avg frame ${String.format(Locale.US, "%.1f", avgFrameMs)} ms)")
                    appendLine("JVM Heap: ${perf.heapUsedMb}/${perf.heapMaxMb} MB (total ${perf.heapTotalMb} MB)")
                    appendLine("RAM: avail ${perf.ramAvailMb}/${perf.ramTotalMb} MB (lowMemory=${perf.lowMemory})")
                    appendLine("Threads: ${perf.activeThreads}, CPU cores: ${perf.cpuCores}")
                    appendLine("Cache: ${String.format(Locale.US, "%.2f", perf.cacheSizeMb)} MB, Files: ${String.format(Locale.US, "%.2f", perf.filesSizeMb)} MB")
                }
                copyToClipboard(context, "VisorLink Perf Snapshot", report)
                Toast.makeText(context, "Срез производительности скопирован", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = pillShape
        ) {
            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Скопировать срез", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun LogsTab(
    refreshTick: Int,
    onRefresh: () -> Unit,
    context: Context
) {
    val cs = MaterialTheme.colorScheme
    val pillShape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(50))
    val cardShape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(20.dp))

    var searchQuery by remember { mutableStateOf("") }
    var selectedLevel by remember { mutableStateOf("ALL") }
    var hasCrash by remember(refreshTick) { mutableStateOf(DiagnosticLogBuffer.hasCrashLog()) }

    val entries = remember(refreshTick) { DiagnosticLogBuffer.getEntries().reversed() }
    val filteredEntries = remember(entries, searchQuery, selectedLevel) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        entries.filter { entry ->
            val levelOk = when (selectedLevel) {
                "ALL" -> true
                "ERR" -> entry.level == "E" || entry.level == "FATAL"
                else -> entry.level == selectedLevel
            }
            val queryOk = q.isEmpty() ||
                entry.tag.lowercase(Locale.ROOT).contains(q) ||
                entry.message.lowercase(Locale.ROOT).contains(q)
            levelOk && queryOk
        }
    }

    val errorCount = remember(entries) { entries.count { it.level == "E" || it.level == "FATAL" } }
    val warnCount = remember(entries) { entries.count { it.level == "W" } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (hasCrash) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.errorContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = cs.onErrorContainer, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Найден лог предыдущего критического сбоя. Он попадёт в копирование.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onErrorContainer,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Поиск по логам
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Поиск по тегу или тексту…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Очистить поиск", modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            shape = pillShape,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = cs.surfaceContainerLow,
                unfocusedContainerColor = cs.surfaceContainerLow,
                focusedBorderColor = cs.primary,
                unfocusedBorderColor = cs.outlineVariant.copy(alpha = 0.5f)
            )
        )

        // Фильтры уровней
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val filters = listOf(
                "ALL" to "Все (${entries.size})",
                "I" to "Info",
                "W" to "Warn ($warnCount)",
                "ERR" to "Error ($errorCount)"
            )
            filters.forEach { (key, label) ->
                val isSelected = selectedLevel == key
                val accent = when (key) {
                    "ERR" -> cs.error
                    "W" -> Color(0xFFF59E0B)
                    else -> cs.primary
                }
                Row(
                    modifier = Modifier
                        .clip(pillShape)
                        .background(if (isSelected) accent.copy(alpha = 0.18f) else cs.surfaceContainerHigh)
                        .border(
                            1.dp,
                            if (isSelected) accent.copy(alpha = 0.6f) else cs.outlineVariant.copy(alpha = 0.4f),
                            pillShape
                        )
                        .clickable { selectedLevel = key }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) accent else cs.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Кнопки действий (никогда не переносятся по буквам)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    onRefresh()
                    val fullLogs = "VisorLink Diag Log (${BuildConfig.VERSION_NAME} - ${BuildConfig.VERSION_CODE}):\n" +
                        "UID: ${FirebaseAuth.getInstance().currentUser?.uid}\n" +
                        "Time: ${Date()}\n\n" +
                        DiagnosticLogBuffer.getFormattedLogs()
                    copyToClipboard(context, "VisorLink Diag Log", fullLogs)
                    Toast.makeText(context, "Логи скопированы в буфер", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp),
                shape = pillShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Копировать", maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold)
            }

            FilledTonalIconButton(
                onClick = {
                    onRefresh()
                    Toast.makeText(context, "Обновлено", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.size(42.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Обновить")
            }

            OutlinedIconButton(
                onClick = {
                    DiagnosticLogBuffer.clear()
                    hasCrash = false
                    onRefresh()
                    Toast.makeText(context, "Журнал очищен", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.size(42.dp),
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Очистить", tint = cs.error)
            }
        }

        // Список логов
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(bottom = 12.dp),
            shape = cardShape,
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f))
        ) {
            if (filteredEntries.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (entries.isEmpty()) "Логов пока нет" else "Ничего не найдено по фильтру",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                }
            } else {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredEntries) { entry ->
                        val levelColor = when (entry.level) {
                            "FATAL", "E" -> cs.error
                            "W" -> Color(0xFFF59E0B)
                            "D" -> cs.tertiary
                            else -> cs.primary
                        }
                        SelectionContainer {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(cs.surfaceContainer.copy(alpha = 0.7f))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = entry.level,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Black,
                                            color = levelColor
                                        )
                                    )
                                    Text(
                                        text = entry.tag,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            color = cs.onSurface
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = entry.time,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            color = cs.onSurfaceVariant,
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                                Text(
                                    text = entry.message,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        color = cs.onSurface.copy(alpha = 0.9f)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagInfoRow(label: String, value: String) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun collectPerfSnapshot(context: Context): PerfSnapshot {
    val rt = Runtime.getRuntime()
    val heapTotalMb = rt.totalMemory() / (1024L * 1024L)
    val heapFreeMb = rt.freeMemory() / (1024L * 1024L)
    val heapUsedMb = (heapTotalMb - heapFreeMb).coerceAtLeast(0L)
    val heapMaxMb = (rt.maxMemory() / (1024L * 1024L)).coerceAtLeast(1L)

    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    am?.getMemoryInfo(memInfo)

    return PerfSnapshot(
        heapUsedMb = heapUsedMb,
        heapTotalMb = heapTotalMb,
        heapMaxMb = heapMaxMb,
        ramAvailMb = memInfo.availMem / (1024L * 1024L),
        ramTotalMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(1L),
        lowMemory = memInfo.lowMemory,
        activeThreads = Thread.activeCount(),
        cpuCores = rt.availableProcessors(),
        cacheSizeMb = folderSizeBytes(context.cacheDir) / (1024.0 * 1024.0),
        filesSizeMb = folderSizeBytes(context.filesDir) / (1024.0 * 1024.0)
    )
}

private fun folderSizeBytes(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    var total = 0L
    val stack = ArrayDeque<File>()
    stack.add(dir)
    while (stack.isNotEmpty()) {
        val current = stack.removeLast()
        val children = current.listFiles() ?: continue
        for (child in children) {
            if (child.isDirectory) {
                stack.add(child)
            } else {
                total += child.length()
            }
        }
    }
    return total
}

private fun getNetworkTypeLabel(context: Context): String {
    return try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return "—"
        val network = cm.activeNetwork ?: return "Нет сети"
        val caps = cm.getNetworkCapabilities(network) ?: return "Нет сети"
        when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Мобильная сеть"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Подключено"
        }
    } catch (_: Exception) {
        "—"
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
