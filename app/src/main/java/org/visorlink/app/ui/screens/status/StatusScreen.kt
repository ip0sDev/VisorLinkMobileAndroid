package org.visorlink.app.ui.screens.status

import androidx.compose.foundation.background
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import org.visorlink.app.ui.components.vlHazeSource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.visorlink.app.R
import org.visorlink.app.data.model.Incident
import org.visorlink.app.ui.components.VlCard
import org.visorlink.app.ui.components.VlAmbientGlow
import org.visorlink.app.ui.components.VlLiveDot
import org.visorlink.app.ui.components.VlTopAppBar
import org.visorlink.app.ui.components.chat.InteractiveLinkSticker
import org.visorlink.app.ui.components.chat.LinkStickerPose
import org.visorlink.app.ui.components.liquidJelly
import org.visorlink.app.ui.components.liquidPillCardSlideOut
import org.visorlink.app.ui.components.rememberLiquidJellyState
import org.visorlink.app.ui.theme.VlTheme
import org.koin.compose.viewmodel.koinViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusScreen(
    onNavigateBack: () -> Unit,
    viewModel: StatusViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = VlTheme.tokens
    val cs = MaterialTheme.colorScheme
    val uiExperiment = org.visorlink.app.ui.theme.LocalUiExperiment2612.current
    val isM3E = org.visorlink.app.ui.theme.LocalUiExperiment2613.current
    val isDark = cs.surface.luminance() < 0.5f

    val topBarJelly = rememberLiquidJellyState(softness = 0.08f, damping = 0.70f)

    LaunchedEffect(Unit) {
        if (!uiExperiment) topBarJelly.pulse(0.06f)
    }

    val isAllSystemsUp = uiState.incidents.none { it.isActive }

    Box(
        Modifier
            .fillMaxSize()
            .background(cs.background)
    ) {
        VlAmbientGlow()

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                VlTopAppBar(
                    modifier = if (uiExperiment) Modifier else Modifier.liquidJelly(topBarJelly),
                    title = { Text("Статус системы", style = MaterialTheme.typography.titleLarge, fontWeight = if (isM3E) FontWeight.Black else FontWeight.Bold, color = cs.onSurface) },
                    navigationIcon = {
                        org.visorlink.app.ui.components.VlTopAppBarButton(onClick = {
                            if (!uiExperiment) topBarJelly.press(0.06f)
                            onNavigateBack()
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = cs.onSurface)
                        }
                    },
                    actions = {
                        org.visorlink.app.ui.components.VlTopAppBarButton(onClick = {
                            if (!uiExperiment) topBarJelly.press(0.06f)
                            viewModel.refreshStatus()
                        }, enabled = !uiState.isRefreshing) {
                            if (uiState.isRefreshing) {
                                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = cs.primary)
                            } else {
                                Icon(Icons.Default.Refresh, null, tint = cs.onSurface)
                            }
                        }
                    }
                )
            }
        ) { padding ->
            if (uiExperiment) {
                val cardShape = RoundedCornerShape(if (isM3E) 28.dp else 22.dp)
                val tonalBg = if (isM3E) {
                    cs.surfaceContainerLow
                } else {
                    (if (isDark) cs.surfaceContainer else cs.surfaceContainerLowest).copy(alpha = if (isDark) 0.78f else 0.88f)
                }
                val okColor = Color(0xFF10B981)
                val errColor = Color(0xFFEF4444)
                val cardBorder = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDark) 0.14f else 0.75f),
                        cs.outlineVariant.copy(alpha = 0.14f),
                    )
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .vlHazeSource(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = padding.calculateTopPadding() + 12.dp,
                        bottom = padding.calculateBottomPadding() + 32.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Hero-карточка состояния с Линком
                    item {
                        val heroTint = if (isAllSystemsUp) okColor else errColor
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(cardShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            heroTint.copy(alpha = if (isDark) 0.16f else 0.10f),
                                            tonalBg,
                                        )
                                    ),
                                    cardShape,
                                )
                                .border(0.75.dp, heroTint.copy(alpha = 0.24f), cardShape)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                InteractiveLinkSticker(
                                    pose = if (isAllSystemsUp) LinkStickerPose.SIT else LinkStickerPose.CONCERNED,
                                    size = 76.dp,
                                    animate = true,
                                    interactive = true,
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.link_step_name),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = heroTint,
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = heroTint.copy(alpha = 0.14f),
                                        ) {
                                            Text(
                                                text = if (isAllSystemsUp) "В норме" else "Сбой",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = heroTint,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = stringResource(if (isAllSystemsUp) R.string.link_status_ok else R.string.link_status_issue),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cs.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    // Сервисы в единой тональной карточке
                    item {
                        Text(
                            text = "Сервисы",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isM3E) FontWeight.ExtraBold else FontWeight.Bold,
                            color = if (isM3E) cs.primary else cs.onSurfaceVariant,
                            modifier = Modifier.padding(start = 6.dp, top = 4.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(cardShape)
                                .background(tonalBg, cardShape)
                                .border(0.75.dp, cardBorder, cardShape),
                        ) {
                            uiState.services.forEachIndexed { idx, service ->
                                val statusColor = if (service.isUp) okColor else errColor
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(if (isM3E) CircleShape else RoundedCornerShape(13.dp))
                                            .background(statusColor.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (service.isUp) Icons.Default.CheckCircle else Icons.Default.Error,
                                            contentDescription = null,
                                            tint = statusColor,
                                            modifier = Modifier.size(21.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = service.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.onSurface,
                                        )
                                        Text(
                                            text = if (service.isUp) "Работает" else (service.error ?: "Ошибка подключения"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusColor,
                                        )
                                    }
                                    if (!service.isUp) {
                                        VlLiveDot(color = errColor)
                                    }
                                }
                                if (idx < uiState.services.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 70.dp, end = 16.dp),
                                        thickness = 0.5.dp,
                                        color = cs.outlineVariant.copy(alpha = 0.16f),
                                    )
                                }
                            }
                        }
                    }

                    // Аптайм (24ч)
                    item {
                        Text(
                            text = "Аптайм (24ч)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isM3E) FontWeight.ExtraBold else FontWeight.Bold,
                            color = if (isM3E) cs.primary else cs.onSurfaceVariant,
                            modifier = Modifier.padding(start = 6.dp, top = 4.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(cardShape)
                                .background(tonalBg, cardShape)
                                .border(0.75.dp, cardBorder, cardShape)
                                .padding(16.dp),
                        ) {
                            UptimeTimeline(uiState.timeline)
                        }
                    }

                    // Журнал событий
                    item {
                        Text(
                            text = "Журнал событий",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isM3E) FontWeight.ExtraBold else FontWeight.Bold,
                            color = if (isM3E) cs.primary else cs.onSurfaceVariant,
                            modifier = Modifier.padding(start = 6.dp, top = 4.dp),
                        )
                    }

                    if (uiState.incidents.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(cardShape)
                                    .background(tonalBg, cardShape)
                                    .border(0.75.dp, cardBorder, cardShape)
                                    .padding(28.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = okColor.copy(alpha = 0.7f),
                                        modifier = Modifier.size(40.dp),
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "Все системы работают штатно. Инцидентов не обнаружено.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cs.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(uiState.incidents, key = { _, it -> it.id }) { _, incident ->
                            val badgeColor = if (incident.resolved) okColor else errColor
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(if (isM3E) 24.dp else 20.dp))
                                    .background(tonalBg, RoundedCornerShape(if (isM3E) 24.dp else 20.dp))
                                    .border(0.75.dp, cardBorder, RoundedCornerShape(if (isM3E) 24.dp else 20.dp))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = badgeColor.copy(alpha = 0.14f),
                                        shape = CircleShape,
                                    ) {
                                        Text(
                                            text = if (incident.resolved) "Решено" else "Активно",
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeColor,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = incident.service.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(Modifier.weight(1f))
                                    val dateStr = remember(incident.timestamp) {
                                        SimpleDateFormat("dd MMM, HH:mm", Locale("ru")).format(Date(incident.timestamp))
                                    }
                                    Text(
                                        text = dateStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant.copy(alpha = 0.65f),
                                    )
                                }
                                if (incident.resolved) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = okColor,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "Работа сервиса полностью восстановлена.",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.onSurface,
                                        )
                                    }
                                    if (incident.resolvedAt != null) {
                                        val resolvedStr = remember(incident.resolvedAt) {
                                            SimpleDateFormat("HH:mm", Locale("ru")).format(Date(incident.resolvedAt))
                                        }
                                        Text(
                                            text = "Восстановлено в $resolvedStr",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant,
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "Наблюдается повышенный процент ошибок в сервисе ${incident.service}, некоторые функции могут не работать",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = cs.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
                return@Scaffold
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    VlCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            InteractiveLinkSticker(
                                pose = if (isAllSystemsUp) LinkStickerPose.SIT else LinkStickerPose.CONCERNED,
                                size = 80.dp,
                                animate = true,
                                interactive = true
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.link_step_name),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.primary
                                )
                                Text(
                                    text = stringResource(if (isAllSystemsUp) R.string.link_status_ok else R.string.link_status_issue),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurface
                                )
                            }
                        }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "СЕРВИСЫ",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black,
                            color = cs.primary,
                            letterSpacing = 1.sp,
                        )
                        Spacer(Modifier.weight(1f))
                        if (isAllSystemsUp) {
                            Surface(
                                color = Color(0xFF10B981).copy(alpha = 0.1f),
                                shape = VlTheme.tokens.shapes.adapt(CircleShape)
                            ) {
                                Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF10B981), modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ВСЕ СИСТЕМЫ ОК", style = MaterialTheme.typography.labelSmall, color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                itemsIndexed(uiState.services) { idx, service ->
                    ServiceStatusCard(
                        service = service,
                        modifier = Modifier.liquidPillCardSlideOut(index = idx)
                    )
                }

                item {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "АПТАЙМ (24Ч)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black,
                        color = cs.primary,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    UptimeTimeline(uiState.timeline)
                }

                item {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "ЖУРНАЛ СОБЫТИЙ",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black,
                        color = cs.primary,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                if (uiState.incidents.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(32.dp)),
                            color = cs.surfaceContainerLow.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.1f))
                        ) {
                            Column(
                                modifier = Modifier.padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle, 
                                    null, 
                                    tint = Color(0xFF10B981).copy(alpha = 0.5f),
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    "Все системы работают штатно. Инцидентов не обнаружено.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                itemsIndexed(uiState.incidents, key = { _, it -> it.id }) { idx, incident ->
                    IncidentCard(
                        incident = incident,
                        modifier = Modifier.liquidPillCardSlideOut(index = uiState.services.size + idx)
                    )
                }
                
                item { Spacer(Modifier.height(40.dp)) }
            }
        }
    }
}

@Composable
fun UptimeTimeline(timeline: List<TimelineBar>) {
    val cs = MaterialTheme.colorScheme
    val green = Color(0xFF27AE60)
    val red = Color(0xFFE74C3C)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(32.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            timeline.forEach { bar ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(VlTheme.tokens.shapes.adapt(RoundedCornerShape(6.dp)))
                        .background(if (bar.isUp) green.copy(alpha = 0.8f) else red)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("24 часа назад", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            Text("Сейчас", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        }
    }
}

@Composable
fun ServiceStatusCard(
    service: ServiceStatus,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    
    val statusColor = if (service.isUp) Color(0xFF10B981) else Color(0xFFEF4444)
    val statusIcon = if (service.isUp) Icons.Default.CheckCircle else Icons.Default.Error
    val cardShape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(32.dp))

    VlCard(modifier = modifier.fillMaxWidth(), shape = cardShape) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(statusColor.copy(alpha = 0.1f), VlTheme.tokens.shapes.adapt(CircleShape)),
                contentAlignment = Alignment.Center
            ) {
                Icon(statusIcon, null, tint = statusColor, modifier = Modifier.size(24.dp))
            }
            
            Spacer(Modifier.width(16.dp))
            
            Column(Modifier.weight(1f)) {
                Text(service.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = cs.onSurface)
                if (service.isUp) {
                    Text("Работает", style = MaterialTheme.typography.labelSmall, color = Color(0xFF10B981))
                } else {
                    Text(service.error ?: "Ошибка подключения", style = MaterialTheme.typography.labelSmall, color = Color(0xFFEF4444))
                }
            }
            
            if (!service.isUp) {
                VlLiveDot(color = Color.Red)
            }
        }
    }
}

@Composable
fun IncidentCard(
    incident: Incident,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val green = Color(0xFF27AE60)
    val red = Color(0xFFE74C3C)
    val cardShape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(32.dp))

    VlCard(modifier = modifier.fillMaxWidth(), shape = cardShape) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = (if (incident.resolved) green else red).copy(alpha = 0.1f),
                    shape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(4.dp))
                ) {
                    Text(
                        text = if (incident.resolved) "РЕШЕНО" else "АКТИВНО",
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (incident.resolved) green else red,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Spacer(Modifier.width(8.dp))
                
                Text(
                    incident.service.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    fontWeight = FontWeight.Black
                )
                
                Spacer(Modifier.weight(1f))
                
                val dateStr = remember(incident.timestamp) {
                    val df = SimpleDateFormat("dd MMM, HH:mm", Locale("ru"))
                    df.format(Date(incident.timestamp))
                }
                
                Text(
                    dateStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
            
            Spacer(Modifier.height(12.dp))
            
            if (incident.resolved) {
                Text("✅ Работа сервиса полностью восстановлена.", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = cs.onSurface)
                if (incident.resolvedAt != null) {
                    val resolvedStr = remember(incident.resolvedAt) {
                        val df = SimpleDateFormat("HH:mm", Locale("ru"))
                        df.format(Date(incident.resolvedAt))
                    }
                    Text(
                        "Восстановлено в $resolvedStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            } else {
                Text(
                    "Наблюдается повышенный процент ошибок в сервисе ${incident.service}, некоторые функции могут не работать",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurface
                )
            }
            
            // Техническая информация (errorTelemetry) скрыта от пользователя согласно требованиям.
            // if (incident.errorTelemetry.isNotEmpty()) { ... }

            if (incident.isLocal) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = cs.errorContainer.copy(alpha = 0.2f),
                    shape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(8.dp)),
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, red.copy(alpha = 0.3f))
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, null, tint = red, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "⚠️ Системный сбой связи: Ваш телефон обнаружил проблему, но не смог связаться с сервером отчётов. Сделайте скриншот и отправьте в поддержку.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurface
                        )
                    }
                }
            }
        }
    }
}
