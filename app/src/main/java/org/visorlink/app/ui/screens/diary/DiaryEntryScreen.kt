package org.visorlink.app.ui.screens.diary

import org.visorlink.app.ui.components.VlTopAppBar
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.visorlink.app.R
import org.visorlink.app.ui.components.VlAmbientGlow
import org.visorlink.app.ui.components.diary.*
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.ui.theme.ThemeViewModel
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel

import org.visorlink.app.ui.components.liquidJelly
import org.visorlink.app.ui.components.liquidRevealEnter
import org.visorlink.app.ui.components.liquidRevealExit
import org.visorlink.app.ui.components.rememberLiquidJellyState
import org.visorlink.app.ui.theme.LocalUiExperiment2612
import org.visorlink.app.ui.theme.LocalUiExperiment2613
import org.visorlink.app.ui.theme.vlHairline
import org.visorlink.app.ui.theme.vlRaised
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryEntryScreen(
    entryId: String? = null,
    onNavigateBack: () -> Unit,
    viewModel: DiaryViewModel = koinViewModel(),
    themeViewModel: ThemeViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = VlTheme.tokens
    val cs = MaterialTheme.colorScheme
    val isDark = cs.surface.luminance() < 0.5f
    val primaryColor = cs.primary
    val uiExperiment = LocalUiExperiment2612.current
    val isM3E = LocalUiExperiment2613.current

    val saveJelly = rememberLiquidJellyState(softness = 0.12f, damping = 0.65f)

    val initialText = remember(entryId, uiState.entries) {
        if (entryId != null) {
            uiState.entries.find { it.id == entryId }?.text ?: ""
        } else ""
    }

    var textFieldValue by remember(initialText) { mutableStateOf(TextFieldValue(initialText)) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showDrawingDialog by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.uploadDiaryImage(uri) { mediaId ->
                textFieldValue = applyMarkdownInsert(textFieldValue, "\n[img:$mediaId]\n")
            }
        }
    }

    val visualTransformation = remember(primaryColor) { MarkdownWysiwygTransformation(primaryColor) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            VlTopAppBar(
                title = { Text(if (entryId == null) stringResource(R.string.diary_new_entry) else stringResource(R.string.diary_edit_entry), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    org.visorlink.app.ui.components.VlTopAppBarButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                },
                actions = {
                    org.visorlink.app.ui.components.VlTopAppBarButton(
                        onClick = {
                            saveJelly.pulse(0.14f)
                            viewModel.saveEntry(textFieldValue.text) { success, _ ->
                                if (success) onNavigateBack()
                            }
                        },
                        modifier = Modifier.liquidJelly(saveJelly)
                    ) {
                        Icon(Icons.Default.Check, stringResource(R.string.action_save))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                )
            )
        },
        bottomBar = {
            val dockShape = if (uiExperiment) RoundedCornerShape(50) else VlTheme.tokens.shapes.adapt(RoundedCornerShape(32.dp))

            val dockBrush = remember(isDark, cs, uiExperiment) {
                if (uiExperiment) {
                    val c = if (isM3E) cs.surfaceContainerHigh else cs.surfaceContainer.copy(alpha = 0.94f)
                    Brush.verticalGradient(listOf(c, c))
                } else {
                    val top = if (isDark) cs.surfaceContainerHigh.copy(alpha = 0.96f) else cs.surfaceContainerLow.copy(alpha = 0.98f)
                    val bottom = if (isDark) cs.surfaceContainer.copy(alpha = 0.92f) else cs.surfaceContainerHigh.copy(alpha = 0.94f)
                    Brush.verticalGradient(listOf(top, bottom))
                }
            }

            val dockBorder = remember(isDark, cs, uiExperiment) {
                if (uiExperiment) {
                    BorderStroke(1.dp, cs.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.45f))
                } else {
                    val topHighlight = if (isDark) cs.outlineVariant.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.60f)
                    val bottomShadow = if (isDark) cs.outlineVariant.copy(alpha = 0.04f) else cs.outlineVariant.copy(alpha = 0.12f)
                    BorderStroke(1.dp, Brush.verticalGradient(listOf(topHighlight, bottomShadow)))
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .then(
                        Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                    .then(
                        if (!uiExperiment && tokens.structure.enabled) Modifier.vlRaised(tokens.structure, dockShape)
                        else Modifier
                    )
                    .clip(dockShape)
                    .background(dockBrush, dockShape)
                    .border(dockBorder, dockShape)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AnimatedVisibility(
                        visible = showColorPicker,
                        enter = liquidRevealEnter(fromBottom = true, glitch = org.visorlink.app.ui.theme.VlTheme.tokens.glitchMotion),
                        exit = liquidRevealExit(toBottom = true, glitch = org.visorlink.app.ui.theme.VlTheme.tokens.glitchMotion)
                    ) {
                        val colors = listOf("#FF5252", "#FF4081", "#E040FB", "#7C4DFF", "#536DFE", "#448AFF", "#40C4FF", "#18FFFF", "#64FFDA", "#69F0AE", "#B2FF59", "#EEFF41", "#FFFF00", "#FFD740", "#FFAB40", "#FF6E40")
                        LazyRow(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(colors) { hex ->
                                val c = try { Color(android.graphics.Color.parseColor(hex)) } catch(_:Exception) { Color.Unspecified }
                                val dotJelly = rememberLiquidJellyState(softness = 0.16f)
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .liquidJelly(dotJelly)
                                        .clip(tokens.shapes.indicator)
                                        .background(c)
                                        .then(
                                            Modifier.border(1.dp, Color.White.copy(alpha = 0.4f), tokens.shapes.indicator)
                                        )
                                        .clickable {
                                            dotJelly.pulse(0.20f)
                                            textFieldValue = toggleMarkdownTag(textFieldValue, "{color:$hex}", "{/color}")
                                            showColorPicker = false
                                        }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MarkdownToolButton(Icons.Default.FormatBold, "Bold") {
                            textFieldValue = toggleMarkdownTag(textFieldValue, "**")
                        }
                        MarkdownToolButton(Icons.Default.FormatItalic, "Italic") {
                            textFieldValue = toggleMarkdownTag(textFieldValue, "_")
                        }
                        MarkdownToolButton(Icons.AutoMirrored.Filled.FormatListBulleted, "List") {
                            textFieldValue = toggleCheckbox(textFieldValue, false)
                        }
                        MarkdownToolButton(Icons.Default.Checklist, "Checklist") {
                            textFieldValue = toggleCheckbox(textFieldValue, true)
                        }
                        MarkdownToolButton(Icons.Default.Image, "Image") {
                            imagePicker.launch("image/*")
                        }
                        MarkdownToolButton(Icons.Default.Brush, "Draw") {
                            showDrawingDialog = true
                        }
                        MarkdownToolButton(Icons.Default.Palette, "Color") {
                            showColorPicker = !showColorPicker
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background)) {
            VlAmbientGlow()

            if (uiExperiment) {
                val todayLabel = remember {
                    java.text.SimpleDateFormat("d MMMM yyyy, EEEE", java.util.Locale.getDefault()).format(java.util.Date())
                }
                val wordCount = remember(textFieldValue.text) {
                    val trimmed = textFieldValue.text.trim()
                    if (trimmed.isEmpty()) 0 else trimmed.split(Regex("\\s+")).size
                }
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(if (isM3E) 26.dp else 22.dp),
                    color = if (isM3E) cs.surfaceContainerLow else cs.surfaceContainer.copy(alpha = if (isDark) 0.78f else 0.90f),
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = todayLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.primary
                            )
                            Text(
                                text = "$wordCount сл.",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }

                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            if (textFieldValue.text.isEmpty()) {
                                Text(
                                    text = "О чём вы думаете сегодня?",
                                    style = TextStyle(
                                        fontSize = 18.sp,
                                        color = cs.onSurfaceVariant.copy(alpha = 0.55f),
                                        lineHeight = 26.sp
                                    )
                                )
                            }
                            BasicTextField(
                                value = textFieldValue,
                                onValueChange = { textFieldValue = it },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .focusRequester(focusRequester),
                                textStyle = TextStyle(
                                    fontSize = 18.sp,
                                    color = cs.onSurface,
                                    lineHeight = 26.sp
                                ),
                                cursorBrush = SolidColor(cs.primary),
                                visualTransformation = visualTransformation
                            )
                        }
                    }
                }
            } else {
                BasicTextField(
                    value = textFieldValue,
                    onValueChange = { textFieldValue = it },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                        .focusRequester(focusRequester),
                    textStyle = TextStyle(
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 26.sp
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    visualTransformation = visualTransformation
                )
            }

            LaunchedEffect(Unit) {
                delay(300)
                focusRequester.requestFocus()
            }
        }
    }

    if (showDrawingDialog) {
        VlDrawingDialog(
            onDismiss = { showDrawingDialog = false },
            onSave = { uri ->
                viewModel.uploadDiaryImage(uri) { mediaId ->
                    textFieldValue = applyMarkdownInsert(textFieldValue, "\n[img:$mediaId]\n")
                }
                showDrawingDialog = false
            }
        )
    }
}

fun toggleMarkdownTag(value: TextFieldValue, prefix: String, suffix: String = prefix): TextFieldValue {
    val text = value.text
    val selection = value.selection
    val selectedText = text.substring(selection.start, selection.end)

    if (selection.start >= prefix.length && selection.end <= text.length - suffix.length) {
        val before = text.substring(selection.start - prefix.length, selection.start)
        val after = text.substring(selection.end, selection.end + suffix.length)
        if (before == prefix && after == suffix) {
            val newText = text.substring(0, selection.start - prefix.length) + selectedText + text.substring(selection.end + suffix.length)
            val newSelection = TextRange(selection.start - prefix.length, selection.end - prefix.length)
            return value.copy(text = newText, selection = newSelection)
        }
    }

    val newText = text.substring(0, selection.start) + prefix + selectedText + suffix + text.substring(selection.end)
    val newSelection = if (selectedText.isEmpty()) {
        TextRange(selection.start + prefix.length)
    } else {
        TextRange(selection.start, selection.end + prefix.length + suffix.length)
    }
    return value.copy(text = newText, selection = newSelection)
}

fun applyMarkdownInsert(value: TextFieldValue, insert: String): TextFieldValue {
    val text = value.text
    val selection = value.selection
    val newText = text.substring(0, selection.start) + insert + text.substring(selection.end)
    return value.copy(text = newText, selection = TextRange(selection.start + insert.length))
}

fun toggleCheckbox(value: TextFieldValue, isChecklist: Boolean): TextFieldValue {
    val text = value.text
    val cursor = value.selection.start

    var lineStart = text.lastIndexOf('\n', cursor - 1) + 1
    if (lineStart < 0) lineStart = 0

    val line = text.substring(lineStart)
    val checkStr = if (isChecklist) "- [ ] " else "- "
    val doneCheckStr = "- [x] "
    val doneCheckStr2 = "- [X] "

    if (isChecklist) {
        if (line.startsWith(checkStr)) {
            val newText = text.substring(0, lineStart) + doneCheckStr + text.substring(lineStart + 6)
            return value.copy(text = newText)
        } else if (line.startsWith(doneCheckStr) || line.startsWith(doneCheckStr2)) {
            val newText = text.substring(0, lineStart) + text.substring(lineStart + 6)
            return value.copy(text = newText, selection = TextRange(maxOf(0, value.selection.start - 6)))
        } else if (line.startsWith("- ")) {
            val newText = text.substring(0, lineStart) + checkStr + text.substring(lineStart + 2)
            return value.copy(text = newText, selection = TextRange(value.selection.start + 4))
        } else {
            val newText = text.substring(0, lineStart) + checkStr + text.substring(lineStart)
            return value.copy(text = newText, selection = TextRange(value.selection.start + 6))
        }
    } else {
        if (line.startsWith("- ")) {
            val newText = text.substring(0, lineStart) + text.substring(lineStart + 2)
            return value.copy(text = newText, selection = TextRange(maxOf(0, value.selection.start - 2)))
        } else {
            val newText = text.substring(0, lineStart) + "- " + text.substring(lineStart)
            return value.copy(text = newText, selection = TextRange(value.selection.start + 2))
        }
    }
}

class MarkdownWysiwygTransformation(val primaryColor: Color) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val content = text.text
        val builder = AnnotatedString.Builder()
        val origToTrans = IntArray(content.length + 1)
        val transToOrig = ArrayList<Int>()
        var transOffset = 0

        val imgRegex = Regex("\\[img:.*?\\]")
        val checkEmptyRegex = Regex("- \\[[ ]\\]")
        val checkCheckedRegex = Regex("- \\[x\\]|- \\[X\\]")
        val listRegex = Regex("^- ", RegexOption.MULTILINE)

        val replacements = mutableMapOf<Int, Pair<Int, String>>()
        imgRegex.findAll(content).forEach { replacements[it.range.first] = it.range.last + 1 to "🖼 Image" }
        checkEmptyRegex.findAll(content).forEach { replacements[it.range.first] = it.range.last + 1 to "☐ " }
        checkCheckedRegex.findAll(content).forEach { replacements[it.range.first] = it.range.last + 1 to "☑ " }
        listRegex.findAll(content).forEach { replacements[it.range.first] = it.range.last + 1 to "• " }

        val boldRegex = Regex("\\*\\*(.*?)\\*\\*")
        val italicRegex = Regex("_(.*?)_")
        val colorRegex = Regex("\\{color:(#[0-9a-fA-F]{6})\\}(.*?)\\{/color\\}")

        val hiddens = mutableSetOf<Int>()
        boldRegex.findAll(content).forEach {
            for(i in it.range.first until it.groups[1]!!.range.first) hiddens.add(i)
            for(i in it.groups[1]!!.range.last + 1 .. it.range.last) hiddens.add(i)
        }
        italicRegex.findAll(content).forEach {
            for(i in it.range.first until it.groups[1]!!.range.first) hiddens.add(i)
            for(i in it.groups[1]!!.range.last + 1 .. it.range.last) hiddens.add(i)
        }
        colorRegex.findAll(content).forEach {
            for(i in it.range.first until it.groups[2]!!.range.first) hiddens.add(i)
            for(i in it.groups[2]!!.range.last + 1 .. it.range.last) hiddens.add(i)
        }

        var origOffset = 0
        while (origOffset < content.length) {
            origToTrans[origOffset] = transOffset

            if (replacements.containsKey(origOffset)) {
                val (endOrig, replText) = replacements[origOffset]!!
                builder.append(replText)
                for (c in replText) {
                    transToOrig.add(origOffset)
                    transOffset++
                }
                while (origOffset < endOrig) {
                    origToTrans[origOffset] = transOffset
                    origOffset++
                }
                continue
            }

            if (hiddens.contains(origOffset)) {
                origOffset++
                continue
            }

            builder.append(content[origOffset])
            transToOrig.add(origOffset)
            transOffset++
            origOffset++
        }
        origToTrans[content.length] = transOffset
        transToOrig.add(content.length)

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset < 0) return 0
                if (offset > content.length) return transOffset
                return origToTrans[offset]
            }
            override fun transformedToOriginal(offset: Int): Int {
                if (offset < 0) return 0
                if (offset >= transToOrig.size) return content.length
                return transToOrig[offset]
            }
        }

        boldRegex.findAll(content).forEach { match ->
            val startTrans = origToTrans[match.groups[1]!!.range.first]
            val endTrans = origToTrans[match.groups[1]!!.range.last + 1]
            if (startTrans < endTrans) builder.addStyle(SpanStyle(fontWeight = FontWeight.Bold), startTrans, endTrans)
        }
        italicRegex.findAll(content).forEach { match ->
            val startTrans = origToTrans[match.groups[1]!!.range.first]
            val endTrans = origToTrans[match.groups[1]!!.range.last + 1]
            if (startTrans < endTrans) builder.addStyle(SpanStyle(fontStyle = FontStyle.Italic), startTrans, endTrans)
        }
        colorRegex.findAll(content).forEach { match ->
            val color = try { Color(android.graphics.Color.parseColor(match.groups[1]!!.value)) } catch(_:Exception) { Color.Unspecified }
            val startTrans = origToTrans[match.groups[2]!!.range.first]
            val endTrans = origToTrans[match.groups[2]!!.range.last + 1]
            if (startTrans < endTrans) builder.addStyle(SpanStyle(color = color), startTrans, endTrans)
        }
        imgRegex.findAll(content).forEach { match ->
            val startTrans = origToTrans[match.range.first]
            val endTrans = origToTrans[match.range.last + 1]
            if (startTrans < endTrans) builder.addStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.Bold), startTrans, endTrans)
        }
        checkEmptyRegex.findAll(content).forEach { match ->
            val startTrans = origToTrans[match.range.first]
            val endTrans = origToTrans[match.range.last + 1]
            if (startTrans < endTrans) builder.addStyle(SpanStyle(color = Color.Gray, fontSize = 20.sp), startTrans, endTrans)
        }
        checkCheckedRegex.findAll(content).forEach { match ->
            val startTrans = origToTrans[match.range.first]
            val endTrans = origToTrans[match.range.last + 1]
            if (startTrans < endTrans) builder.addStyle(SpanStyle(color = Color(0xFF10B981), fontSize = 20.sp), startTrans, endTrans)
        }
        listRegex.findAll(content).forEach { match ->
            val startTrans = origToTrans[match.range.first]
            val endTrans = origToTrans[match.range.last + 1]
            if (startTrans < endTrans) builder.addStyle(SpanStyle(fontWeight = FontWeight.Bold), startTrans, endTrans)
        }

        return TransformedText(builder.toAnnotatedString(), mapping)
    }
}
