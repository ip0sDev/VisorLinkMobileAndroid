package org.visorlink.app.ui.screens.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.visorlink.app.R
import org.visorlink.app.ui.components.CachedImage
import org.visorlink.app.ui.components.VlSwitch
import org.visorlink.app.ui.components.VlTextField
import org.visorlink.app.ui.components.chat.InteractiveLinkSticker
import org.visorlink.app.ui.components.chat.LinkStickerPose
import org.visorlink.app.ui.theme.LocalUiExperiment2612
import org.visorlink.app.ui.theme.LocalUiExperiment2613
import org.visorlink.app.ui.theme.VlTheme
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BugReportSheet(
    onDismiss: () -> Unit,
    viewModel: BugReportViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val tokens = VlTheme.tokens
    val cs = MaterialTheme.colorScheme
    val uiExperiment = LocalUiExperiment2612.current
    val isM3E = LocalUiExperiment2613.current

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.uploadScreenshot(context, uri)
        }
    }

    val closeSheet = {
        viewModel.reset()
        onDismiss()
    }

    if (uiExperiment) {
        val isDark = cs.surface.luminance() < 0.5f
        val sheetBg = if (isM3E) cs.surfaceContainerLowest else cs.surface
        val cardBg = if (isM3E) cs.surfaceContainerLow else cs.surfaceContainer.copy(alpha = if (isDark) 0.78f else 0.90f)
        val fieldBg = if (isM3E) cs.surfaceContainerLowest else cs.surfaceContainerHigh.copy(alpha = 0.65f)
        val cardShape = RoundedCornerShape(if (isM3E) 24.dp else 20.dp)
        val pillShape = RoundedCornerShape(50)
        val cardBorder = BorderStroke(
            width = 1.dp,
            color = cs.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.45f)
        )

        ModalBottomSheet(
            onDismissRequest = closeSheet,
            containerColor = sheetBg,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 6.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(pillShape)
                        .background(cs.onSurfaceVariant.copy(alpha = 0.32f))
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Шапка в стиле design_m3e_refresh
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(cs.errorContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.BugReport,
                                contentDescription = null,
                                tint = cs.onErrorContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.bug_report_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = if (isM3E) FontWeight.Black else FontWeight.Bold,
                            color = cs.onSurface
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(cs.surfaceContainerHigh)
                            .clickable(onClick = closeSheet),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_cancel),
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (uiState.successReport != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = cardShape,
                        color = cardBg,
                        border = cardBorder
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            InteractiveLinkSticker(
                                pose = LinkStickerPose.PARTY,
                                size = 112.dp,
                                animate = true,
                                interactive = true
                            )
                            Text(
                                text = stringResource(R.string.bug_report_success_title, uiState.successReport?.number ?: 0L),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                color = cs.onSurface
                            )
                            Text(
                                text = stringResource(R.string.link_bug_sent),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.primary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.bug_report_success_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = closeSheet,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = pillShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = cs.primary,
                                    contentColor = cs.onPrimary
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.action_ok),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    // Карточка с компаньоном Линк
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = cardShape,
                        color = cardBg,
                        border = cardBorder
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            InteractiveLinkSticker(
                                pose = LinkStickerPose.CONFUSED,
                                size = 60.dp,
                                animate = true,
                                interactive = true
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.link_bug_intro),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurface,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                    }

                    // Секция 1: Тема, категория, критичность
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = cardShape,
                        color = cardBg,
                        border = cardBorder
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.bug_report_field_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = cs.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedTextField(
                                    value = uiState.title,
                                    onValueChange = { viewModel.onTitleChange(it) },
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.bug_report_field_title_hint),
                                            color = cs.onSurfaceVariant.copy(alpha = 0.7f)
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = fieldBg,
                                        unfocusedContainerColor = fieldBg,
                                        focusedBorderColor = cs.primary,
                                        unfocusedBorderColor = cs.outlineVariant.copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.bug_report_category_label),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = cs.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val categories = listOf(
                                        "ui" to stringResource(R.string.bug_cat_ui),
                                        "chat" to stringResource(R.string.bug_cat_chat),
                                        "calls" to stringResource(R.string.bug_cat_calls),
                                        "media" to stringResource(R.string.bug_cat_media),
                                        "auth" to stringResource(R.string.bug_cat_auth),
                                        "suggestion" to stringResource(R.string.bug_cat_suggestion),
                                        "other" to stringResource(R.string.bug_cat_other)
                                    )
                                    categories.forEach { (catKey, catLabel) ->
                                        val isSelected = uiState.category == catKey
                                        Row(
                                            modifier = Modifier
                                                .clip(pillShape)
                                                .background(if (isSelected) cs.primaryContainer else fieldBg)
                                                .border(
                                                    width = 1.dp,
                                                    color = if (isSelected) cs.primary.copy(alpha = 0.45f) else cs.outlineVariant.copy(alpha = 0.5f),
                                                    shape = pillShape
                                                )
                                                .clickable { viewModel.onCategoryChange(catKey) }
                                                .padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = cs.onPrimaryContainer,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            Text(
                                                text = catLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.bug_report_severity_label),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = cs.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val severities = listOf(
                                        "low" to stringResource(R.string.bug_sev_low),
                                        "medium" to stringResource(R.string.bug_sev_medium),
                                        "high" to stringResource(R.string.bug_sev_high),
                                        "critical" to stringResource(R.string.bug_sev_critical)
                                    )
                                    severities.forEach { (sevKey, sevLabel) ->
                                        val isSelected = uiState.severity == sevKey
                                        val isCritical = sevKey == "critical"
                                        val selectedBg = if (isCritical) cs.errorContainer else cs.primaryContainer
                                        val selectedFg = if (isCritical) cs.onErrorContainer else cs.onPrimaryContainer
                                        val selectedBorder = if (isCritical) cs.error.copy(alpha = 0.5f) else cs.primary.copy(alpha = 0.45f)

                                        Row(
                                            modifier = Modifier
                                                .clip(pillShape)
                                                .background(if (isSelected) selectedBg else fieldBg)
                                                .border(
                                                    width = 1.dp,
                                                    color = if (isSelected) selectedBorder else cs.outlineVariant.copy(alpha = 0.5f),
                                                    shape = pillShape
                                                )
                                                .clickable { viewModel.onSeverityChange(sevKey) }
                                                .padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = if (isCritical) Icons.Default.Warning else Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = selectedFg,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            Text(
                                                text = sevLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) selectedFg else cs.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Секция 2: Подробное описание и шаги воспроизведения
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = cardShape,
                        color = cardBg,
                        border = cardBorder
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.bug_report_field_desc),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = cs.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedTextField(
                                    value = uiState.description,
                                    onValueChange = { viewModel.onDescriptionChange(it) },
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.bug_report_field_desc_hint),
                                            color = cs.onSurfaceVariant.copy(alpha = 0.7f)
                                        )
                                    },
                                    singleLine = false,
                                    minLines = 3,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = fieldBg,
                                        unfocusedContainerColor = fieldBg,
                                        focusedBorderColor = cs.primary,
                                        unfocusedBorderColor = cs.outlineVariant.copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.bug_report_field_steps),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = cs.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                                OutlinedTextField(
                                    value = uiState.stepsToReproduce,
                                    onValueChange = { viewModel.onStepsChange(it) },
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.bug_report_field_steps_hint),
                                            color = cs.onSurfaceVariant.copy(alpha = 0.7f)
                                        )
                                    },
                                    singleLine = false,
                                    minLines = 2,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = fieldBg,
                                        unfocusedContainerColor = fieldBg,
                                        focusedBorderColor = cs.primary,
                                        unfocusedBorderColor = cs.outlineVariant.copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // Секция 3: Скриншоты и логи
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = cardShape,
                        color = cardBg,
                        border = cardBorder
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.bug_report_screenshots_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = cs.primary,
                                fontWeight = FontWeight.Bold
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                uiState.screenshots.forEach { attachment ->
                                    Box(
                                        modifier = Modifier
                                            .size(76.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .border(1.dp, cs.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                                    ) {
                                        CachedImage(
                                            model = attachment.url,
                                            contentDescription = attachment.fileName,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                        Box(
                                            modifier = Modifier
                                                .padding(4.dp)
                                                .size(22.dp)
                                                .align(Alignment.TopEnd)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.65f))
                                                .clickable { viewModel.removeScreenshot(attachment) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = stringResource(R.string.action_delete),
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }

                                if (uiState.isUploadingScreenshot) {
                                    Box(
                                        modifier = Modifier
                                            .size(76.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(fieldBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                                    }
                                } else if (uiState.screenshots.size < 5) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = fieldBg,
                                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .size(76.dp)
                                            .clickable {
                                                photoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AddPhotoAlternate,
                                                contentDescription = stringResource(R.string.bug_report_add_screenshot),
                                                tint = cs.primary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = "+ Фото",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onSurfaceVariant,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.bug_report_attach_logs),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.bug_report_attach_logs_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = uiState.attachLogs,
                                    onCheckedChange = { viewModel.onAttachLogsChange(it) }
                                )
                            }
                        }
                    }

                    if (uiState.error != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = cs.errorContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = cs.onErrorContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = uiState.error!!,
                                    color = cs.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // Кнопка отправки (пилюля)
                    Button(
                        onClick = { viewModel.submit(context) },
                        enabled = !uiState.isSubmitting && !uiState.isUploadingScreenshot,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 8.dp)
                            .height(52.dp),
                        shape = pillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary
                        )
                    ) {
                        if (uiState.isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = cs.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.bug_report_submit),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        return
    }

    ModalBottomSheet(
        onDismissRequest = {
            viewModel.reset()
            onDismiss()
        },
        containerColor = cs.surface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BugReport,
                        contentDescription = null,
                        tint = cs.error,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = stringResource(R.string.bug_report_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = {
                    viewModel.reset()
                    onDismiss()
                }) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_cancel))
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            if (uiState.successReport != null) {
                // Success screen
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    InteractiveLinkSticker(
                        pose = LinkStickerPose.PARTY,
                        size = 120.dp,
                        animate = true,
                        interactive = true
                    )

                    Text(
                        text = stringResource(R.string.bug_report_success_title, uiState.successReport?.number ?: 0L),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = stringResource(R.string.link_bug_sent),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.primary
                    )

                    Text(
                        text = stringResource(R.string.bug_report_success_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Spacer(Modifier.height(8.dp))

                    Button(
                        onClick = {
                            viewModel.reset()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(12.dp))
                    ) {
                        Text(stringResource(R.string.action_ok))
                    }
                }
            } else {
                // Компаньон Линк на форме баг-репорта
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InteractiveLinkSticker(
                        pose = LinkStickerPose.CONFUSED,
                        size = 72.dp,
                        animate = true,
                        interactive = true
                    )
                    Text(
                        text = stringResource(R.string.link_bug_intro),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Form
                Text(
                    text = stringResource(R.string.bug_report_field_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                VlTextField(
                    value = uiState.title,
                    onValueChange = { viewModel.onTitleChange(it) },
                    placeholder = stringResource(R.string.bug_report_field_title_hint),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(14.dp))

                // Category selection
                Text(
                    text = stringResource(R.string.bug_report_category_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val categories = listOf(
                        "ui" to stringResource(R.string.bug_cat_ui),
                        "chat" to stringResource(R.string.bug_cat_chat),
                        "calls" to stringResource(R.string.bug_cat_calls),
                        "media" to stringResource(R.string.bug_cat_media),
                        "auth" to stringResource(R.string.bug_cat_auth),
                        "suggestion" to stringResource(R.string.bug_cat_suggestion),
                        "other" to stringResource(R.string.bug_cat_other)
                    )
                    categories.forEach { (catKey, catLabel) ->
                        val isSelected = uiState.category == catKey
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.onCategoryChange(catKey) },
                            label = { Text(catLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cs.primaryContainer,
                                selectedLabelColor = cs.onPrimaryContainer
                            )
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Severity selection
                Text(
                    text = stringResource(R.string.bug_report_severity_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val severities = listOf(
                        "low" to stringResource(R.string.bug_sev_low),
                        "medium" to stringResource(R.string.bug_sev_medium),
                        "high" to stringResource(R.string.bug_sev_high),
                        "critical" to stringResource(R.string.bug_sev_critical)
                    )
                    severities.forEach { (sevKey, sevLabel) ->
                        val isSelected = uiState.severity == sevKey
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.onSeverityChange(sevKey) },
                            label = { Text(sevLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (sevKey == "critical") cs.errorContainer else cs.primaryContainer,
                                selectedLabelColor = if (sevKey == "critical") cs.onErrorContainer else cs.onPrimaryContainer
                            )
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Description
                Text(
                    text = stringResource(R.string.bug_report_field_desc),
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                VlTextField(
                    value = uiState.description,
                    onValueChange = { viewModel.onDescriptionChange(it) },
                    placeholder = stringResource(R.string.bug_report_field_desc_hint),
                    singleLine = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 90.dp)
                )

                Spacer(Modifier.height(14.dp))

                // Steps to reproduce
                Text(
                    text = stringResource(R.string.bug_report_field_steps),
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                VlTextField(
                    value = uiState.stepsToReproduce,
                    onValueChange = { viewModel.onStepsChange(it) },
                    placeholder = stringResource(R.string.bug_report_field_steps_hint),
                    singleLine = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 70.dp)
                )

                Spacer(Modifier.height(14.dp))

                // Screenshots section
                Text(
                    text = stringResource(R.string.bug_report_screenshots_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    uiState.screenshots.forEach { attachment ->
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(VlTheme.tokens.shapes.adapt(RoundedCornerShape(8.dp)))
                                .border(1.dp, cs.outlineVariant, VlTheme.tokens.shapes.adapt(RoundedCornerShape(8.dp)))
                        ) {
                            CachedImage(
                                model = attachment.url,
                                contentDescription = attachment.fileName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            IconButton(
                                onClick = { viewModel.removeScreenshot(attachment) },
                                modifier = Modifier
                                    .size(24.dp)
                                    .align(Alignment.TopEnd)
                                    .background(Color.Black.copy(alpha = 0.6f), VlTheme.tokens.shapes.adapt(CircleShape))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Удалить",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    if (uiState.isUploadingScreenshot) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(VlTheme.tokens.shapes.adapt(RoundedCornerShape(8.dp)))
                                .background(cs.surfaceVariant.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        }
                    } else if (uiState.screenshots.size < 5) {
                        Surface(
                            shape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(8.dp)),
                            color = cs.surfaceVariant.copy(alpha = 0.35f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, cs.outlineVariant),
                            modifier = Modifier
                                .size(72.dp)
                                .clickable {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = stringResource(R.string.bug_report_add_screenshot),
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "+ Фото",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Attach logs toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.bug_report_attach_logs),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = stringResource(R.string.bug_report_attach_logs_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    VlSwitch(
                        checked = uiState.attachLogs,
                        onCheckedChange = { viewModel.onAttachLogsChange(it) }
                    )
                }

                if (uiState.error != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = uiState.error!!,
                        color = cs.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(Modifier.height(20.dp))

                // Submit button
                Button(
                    onClick = { viewModel.submit(context) },
                    enabled = !uiState.isSubmitting && !uiState.isUploadingScreenshot,
                    modifier = Modifier.fillMaxWidth(),
                    shape = VlTheme.tokens.shapes.adapt(RoundedCornerShape(12.dp)),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary)
                ) {
                    if (uiState.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = cs.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.bug_report_submit))
                    }
                }
            }
        }
    }
}
