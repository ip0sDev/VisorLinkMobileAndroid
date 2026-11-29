package org.visorlink.app.ui.aegis

import androidx.compose.animation.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.visorlink.app.R
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.data.model.aegis.LinkEmotion
import org.visorlink.app.data.model.aegis.LinkResponse
import org.visorlink.app.data.model.aegis.SimulatedContext
import org.visorlink.app.data.model.aegis.VisorIcon
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AegisDebugScreen(
    viewModel: LinkDebugViewModel = koinViewModel(),
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isAegisDebugMode by viewModel.isAegisDebugMode.collectAsStateWithLifecycle()

    if (!isAegisDebugMode) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Access Denied: Aegis Debug Mode is disabled")
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Aegis Project Debug") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.BugReport, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Block 0: Full Link Animation & Texture Simulator
            item {
                LinkAnimationSimulator()
            }

            // Block 1: Context Simulator
            item {
                ContextSimulator(
                    context = uiState.simulatedContext,
                    onContextChange = viewModel::updateContext
                )
            }

            // Block 2: Input Simulator
            item {
                val currentEngineName by viewModel.currentEngineName.collectAsStateWithLifecycle()
                var useLlm by remember { mutableStateOf(false) }

                InputSimulator(
                    onAnalyze = viewModel::analyzeText,
                    onIdle = viewModel::simulateIdle,
                    onReset = viewModel::resetState,
                    onSafeModeToggle = viewModel::toggleSafeMode,
                    onEngineToggle = {
                        useLlm = it
                        viewModel.setEngine(it)
                    },
                    useLlm = useLlm,
                    currentEngineName = currentEngineName,
                    isSafeMode = uiState.isSafeMode
                )
            }

            // Block 3: Link UI Mockup
            item {
                LinkUiMockup(
                    lastResponse = uiState.lastResponse,
                    isProcessing = uiState.isProcessing
                )
            }

            // Block 4: JSON Inspector
            item {
                JsonInspector(uiState.lastResponse)
            }
        }
    }
}

@Composable
fun ContextSimulator(
    context: SimulatedContext,
    onContextChange: (SimulatedContext) -> Unit
) {
    Card {
        Column(Modifier.padding(16.dp)) {
            Text("1. Context Simulator", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            
            OutlinedTextField(
                value = context.sysTime,
                onValueChange = { onContextChange(context.copy(sysTime = it)) },
                label = { Text("System Time (HH:mm)") },
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(Modifier.height(8.dp))
            
            Text("Battery Level: ${context.batteryLevel}%")
            Slider(
                value = context.batteryLevel.toFloat(),
                onValueChange = { onContextChange(context.copy(batteryLevel = it.toInt())) },
                valueRange = 0f..100f
            )
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Dark Mode")
                Spacer(Modifier.weight(1f))
                Switch(
                    checked = context.isDarkMode,
                    onCheckedChange = { onContextChange(context.copy(isDarkMode = it)) }
                )
            }
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Charging")
                Spacer(Modifier.weight(1f))
                Switch(
                    checked = context.isCharging,
                    onCheckedChange = { onContextChange(context.copy(isCharging = it)) }
                )
            }
            
            Spacer(Modifier.height(8.dp))
            
            Text("Day of Week: ${getDayName(context.dayOfWeek)}")
            Slider(
                value = context.dayOfWeek.toFloat(),
                onValueChange = { onContextChange(context.copy(dayOfWeek = it.toInt())) },
                valueRange = 1f..7f,
                steps = 5
            )
        }
    }
}

private fun getDayName(day: Int): String = when(day) {
    1 -> "Mon"; 2 -> "Tue"; 3 -> "Wed"; 4 -> "Thu"; 5 -> "Fri"; 6 -> "Sat"; 7 -> "Sun"
    else -> "???"
}

@Composable
fun InputSimulator(
    onAnalyze: (String) -> Unit,
    onIdle: () -> Unit,
    onReset: () -> Unit,
    onSafeModeToggle: (Boolean) -> Unit,
    onEngineToggle: (Boolean) -> Unit,
    useLlm: Boolean,
    currentEngineName: String,
    isSafeMode: Boolean
) {
    var inputText by remember { mutableStateOf("") }

    Card {
        Column(Modifier.padding(16.dp)) {
            Text("2. Input Simulator ($currentEngineName)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Use LLM Engine")
                Spacer(Modifier.weight(1f))
                Switch(
                    checked = useLlm,
                    onCheckedChange = onEngineToggle
                )
            }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                label = { Text("Diary Entry Text") },
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(Modifier.height(8.dp))
            
            Button(
                onClick = { onAnalyze(inputText) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Analyze Text")
            }
            
            Spacer(Modifier.height(8.dp))
            
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AssistChip(
                    onClick = onIdle,
                    label = { Text("Idle 40s") },
                    leadingIcon = { Icon(Icons.Default.Timer, null, Modifier.size(18.dp)) }
                )
                AssistChip(
                    onClick = onReset,
                    label = { Text("Reset Cache") },
                    leadingIcon = { Icon(Icons.Default.RestartAlt, null, Modifier.size(18.dp)) }
                )
                FilterChip(
                    selected = isSafeMode,
                    onClick = { onSafeModeToggle(!isSafeMode) },
                    label = { Text("Safe Mode") }
                )
            }
        }
    }
}

@Composable
fun LinkUiMockup(
    lastResponse: LinkResponse?,
    isProcessing: Boolean
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            Modifier.padding(16.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("3. Link UI Mockup (Grey Box)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(24.dp))
            
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Реальный AnimatedProtogen вместо серой заглушки
                Box(
                    modifier = Modifier.size(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator()
                    } else {
                        AnimatedProtogen(
                            emotion = lastResponse?.emotion ?: LinkEmotion.IDLE,
                            visorIcon = lastResponse?.visorIcon,
                            isPressed = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                
                Spacer(Modifier.width(16.dp))
                
                // Message Bubble
                AnimatedVisibility(
                    visible = (lastResponse != null && !isProcessing),
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally()
                ) {
                    Box(
                        modifier = Modifier
                            .clip(VlTheme.tokens.shapes.button)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = lastResponse?.message ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun JsonInspector(response: LinkResponse?) {
    Card {
        Column(Modifier.padding(16.dp).fillMaxWidth()) {
            Text("4. JSON Inspector", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = VlTheme.tokens.shapes.indicator,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = response?.let { 
                        """
                        {
                          "emotion": "${it.emotion}",
                          "action": "${it.action}",
                          "visor": "${it.visorIcon}",
                          "reply": ${it.requiresUserReply},
                          "msg": "${it.message}",
                          "exec": ${it.executionTimeMs}ms
                        }
                        """.trimIndent()
                    } ?: "No data analyzed yet",
                    modifier = Modifier.padding(12.dp),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinkAnimationSimulator() {
    val haptic = rememberHaptic()
    var emotion by remember { mutableStateOf(LinkEmotion.IDLE) }
    var visorIcon by remember { mutableStateOf<VisorIcon?>(null) }
    var forcePressed by remember { mutableStateOf(false) }
    var forcePetting by remember { mutableStateOf(false) }
    var autoCycle by remember { mutableStateOf(false) }
    var previewSizeDp by remember { mutableIntStateOf(196) }
    var spriteOverrideIndex by remember { mutableIntStateOf(0) } // 0 = Auto (по эмоции/иконке)

    var tapPressed by remember { mutableStateOf(false) }
    var dragPetting by remember { mutableStateOf(false) }
    var petAccum by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(autoCycle) {
        if (!autoCycle) return@LaunchedEffect
        val emotions = LinkEmotion.entries
        var idx = emotions.indexOf(emotion).coerceAtLeast(0)
        while (true) {
            delay(1800)
            idx = (idx + 1) % emotions.size
            emotion = emotions[idx]
        }
    }

    val rawSprites = remember {
        listOf<Pair<String, Int?>>(
            "Auto" to null,
            "WAVE" to R.drawable.link_face_wave,
            "PEEK" to R.drawable.link_face_peek,
            "SIT" to R.drawable.link_face_sit,
            "Heitrel" to R.drawable.link_face_heitrel,
            "BOOP_1" to R.drawable.link_face_boop_1,
            "BOOP_2" to R.drawable.link_face_boop_2,
            "TOUCH_GLASS" to R.drawable.link_face_touch_glass
        )
    }
    val activeOverride = rawSprites[spriteOverrideIndex].second
    val effectivePressed = forcePressed || tapPressed
    val effectivePetting = forcePetting || dragPetting

    Card {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("0. Link Animation Simulator", style = MaterialTheme.typography.titleMedium)

            // Интерактивная сцена (тап = boop, свайп = глажка)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(VlTheme.tokens.shapes.card)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(previewSizeDp.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    tapPressed = true
                                    tryAwaitRelease()
                                    tapPressed = false
                                },
                                onTap = { haptic.perform(HapticType.REACTION, true) }
                            )
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    petAccum = 0f
                                    dragPetting = true
                                },
                                onDragEnd = { dragPetting = false },
                                onDragCancel = { dragPetting = false },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    petAccum += abs(dragAmount)
                                    if (petAccum > 50f) {
                                        petAccum = 0f
                                        haptic.perform(HapticType.SELECTION, true)
                                    }
                                }
                            )
                        }
                ) {
                    AnimatedProtogen(
                        emotion = emotion,
                        visorIcon = visorIcon,
                        isPressed = effectivePressed,
                        isPetting = effectivePetting,
                        faceOverrideRes = activeOverride,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Text(
                text = "Tap = boop (>3<), swipe = pet. Size: ${previewSizeDp}dp",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Размер превью (как в оверлее / на шагах / крупно)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(120, 196, 260).forEach { sz ->
                    FilterChip(
                        selected = previewSizeDp == sz,
                        onClick = { previewSizeDp = sz },
                        label = { Text("${sz}dp") }
                    )
                }
            }

            // Переключатели состояний
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = autoCycle,
                    onClick = { autoCycle = !autoCycle },
                    label = { Text("Auto-Cycle") }
                )
                FilterChip(
                    selected = forcePressed,
                    onClick = { forcePressed = !forcePressed },
                    label = { Text("Hold Press") }
                )
                FilterChip(
                    selected = forcePetting,
                    onClick = { forcePetting = !forcePetting },
                    label = { Text("Hold Pet") }
                )
            }

            // Эмоции
            Text("Emotion", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LinkEmotion.entries.forEach { e ->
                    FilterChip(
                        selected = emotion == e,
                        onClick = {
                            autoCycle = false
                            spriteOverrideIndex = 0
                            emotion = e
                        },
                        label = { Text(e.name, fontSize = 11.sp) }
                    )
                }
            }

            // Иконки визора
            Text("VisorIcon", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = visorIcon == null,
                    onClick = {
                        spriteOverrideIndex = 0
                        visorIcon = null
                    },
                    label = { Text("NONE", fontSize = 11.sp) }
                )
                VisorIcon.entries.forEach { v ->
                    FilterChip(
                        selected = visorIcon == v,
                        onClick = {
                            spriteOverrideIndex = 0
                            visorIcon = v
                        },
                        label = { Text(v.name, fontSize = 11.sp) }
                    )
                }
            }

            // Доп. спрайты напрямую из PSD
            Text("Direct PSD Sprite Override", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rawSprites.forEachIndexed { idx, (label, _) ->
                    FilterChip(
                        selected = spriteOverrideIndex == idx,
                        onClick = { spriteOverrideIndex = idx },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
            }
        }
    }
}

private fun VisorIcon.toVisual(): String = when(this) {
    VisorIcon.HEART -> "<3"
    VisorIcon.EXCLAMATION -> "!!"
    VisorIcon.DOTS -> "..."
    VisorIcon.CROSS -> "XX"
    VisorIcon.CHECKMARK -> "OK"
    VisorIcon.ZZZ -> "ZZZ"
    VisorIcon.QUESTION -> "??"
    VisorIcon.SMILE -> "^_^"
    VisorIcon.ANGRY -> ">:<"
}
