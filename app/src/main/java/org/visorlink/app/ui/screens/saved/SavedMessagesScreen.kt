package org.visorlink.app.ui.screens.saved

import org.visorlink.app.ui.components.VlTopAppBar
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import org.visorlink.app.R
import org.visorlink.app.data.model.*
import org.visorlink.app.ui.components.VlAmbientGlow
import org.visorlink.app.ui.components.saved.*
import org.visorlink.app.ui.screens.chat.*
import org.visorlink.app.ui.components.chat.*
import org.visorlink.app.ui.theme.ThemeViewModel
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberPermissionState
import org.koin.compose.viewmodel.koinViewModel
import java.io.File

private fun SavedMessage.toMessage(currentUid: String, decryptedFile: File? = null): Message {
    val resolvedUrl = when {
        encrypted == true && decryptedFile != null -> Uri.fromFile(decryptedFile).toString()
        encrypted == true -> null
        else -> url
    }

    return Message(
        id         = id,
        senderId   = currentUid,
        senderUsername = "",
        type       = type,
        text       = text,
        url        = resolvedUrl,
        cdnMediaId = if (encrypted == true && decryptedFile == null) null else cdnMediaId,
        localFile  = decryptedFile,
        localBytes = localBytes,
        fileName   = fileName,
        duration   = duration,
        caption    = caption,
        images     = emptyList(),
        spoiler    = spoiler,
        stickerId  = stickerId,
        packId     = packId,
        packName   = packName,
        packEmoji  = packEmoji,
        deleted    = deleted,
        deletedAt  = deletedAt,
        createdAt  = createdAt,
        forwardFrom = forwardFrom,
        tg_forwarded = tg_forwarded,
        tg_forwarded_from = tg_forwarded_from,
        tg_forwarded_from_fallback = tg_forwarded_from_fallback,
        isUnofficialClient = isUnofficialClient,
        readBy     = emptyList(),
        reactions  = emptyList()
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun SavedMessagesScreen(
    onNavigateBack: () -> Unit,
    onOpenSettings: () -> Unit = {},
    hapticEnabled: Boolean = true
) {
    val viewModel: SavedMessagesViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context  = LocalContext.current
    val haptic   = rememberHaptic()

    val themeVm: ThemeViewModel = koinViewModel()
    val listState   = rememberLazyListState()
    val snackbar    = remember { SnackbarHostState() }

    var inputText by remember { mutableStateOf("") }
    var editorUri by remember { mutableStateOf<Uri?>(null) }
    var actionMsg by remember { mutableStateOf<Message?>(null) }

    val audioPermission = rememberPermissionState(Manifest.permission.RECORD_AUDIO)

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) editorUri = uri
    }

    LaunchedEffect(uiState.initialDraft) {
        if (uiState.initialDraft.isNotEmpty() && inputText.isEmpty()) {
            inputText = uiState.initialDraft
        }
    }

    var autoBioTriggered by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.showPinInput) {
        if (uiState.showPinInput && !autoBioTriggered && viewModel.hasBiometricPinSaved()) {
            autoBioTriggered = true
            (context as? FragmentActivity)?.let { activity ->
                viewModel.launchBiometricUnlock(activity) {}
            }
        } else if (!uiState.showPinInput) {
            autoBioTriggered = false
        }
    }

    DisposableEffect(Unit) { onDispose { viewModel.lockIfConfigured() } }

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) listState.animateScrollToItem(0)
    }

    LaunchedEffect(uiState.error) {
        uiState.error?.let { err ->
            snackbar.showSnackbar(err, duration = SnackbarDuration.Short)
            viewModel.clearError()
        }
    }

    LaunchedEffect(uiState.infoMessage) {
        uiState.infoMessage?.let { msg ->
            snackbar.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearInfoMessage()
        }
    }

    // Полноэкранный флоу миграции шифрования (TODO §14.4)
    if (uiState.migrationActive) {
        CryptoMigrationScreen(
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

    // Стирание «Избранного» при забытом recovery-коде (TODO §14.4): точка входа одна —
    // только здесь; дневник ссылку «Забыли код?» не показывает
    var showWipeConfirm by remember { mutableStateOf(false) }

    if (uiState.showPinInput) {
        PinInputDialog(
            pinError                 = uiState.pinError,
            hasBiometric             = viewModel.hasBiometricPinSaved(),
            keystoreSecurityLevel    = viewModel.getKeystoreSecurityLevel(),
            onPinEntered             = { pin, useBio -> viewModel.onPinEntered(pin, useBio, context as? FragmentActivity) },
            onDismiss                = onNavigateBack,
            onBiometric              = {
                (context as? FragmentActivity)?.let { activity ->
                    viewModel.launchBiometricUnlock(activity) {}
                }
            },
            clearError               = { viewModel.clearPinError() },
            onForgotCode             = { showWipeConfirm = true },
            needRecovery             = uiState.needRecovery,
            recoveryError            = uiState.recoveryError,
            recoveryLoading          = uiState.recoveryLoading,
            handshakeCode            = uiState.handshakeCode,
            handshakeStatus          = uiState.handshakeStatus,
            handshakeBusy            = uiState.handshakeBusy,
            onRecoveryCodeSubmitted  = { code, pin, useBio ->
                viewModel.unlockWithRecoveryCode(code, pin, useBio, context as? FragmentActivity)
            },
            onRequestFromOtherDevice = { pin, useBio ->
                viewModel.requestKeyFromOtherDevice(pin, useBio, context as? FragmentActivity)
            },
            onCancelHandshake        = { viewModel.cancelHandshakeRequest() },
            onExitRecovery           = { viewModel.exitRecoveryMode() },
            onClearRecoveryError     = { viewModel.clearRecoveryError() },
        )
        if (showWipeConfirm) {
            WipeAllConfirmDialog(
                inProgress = uiState.isLoading,
                onConfirm = {
                    showWipeConfirm = false
                    viewModel.wipeForgotCode()
                },
                onDismiss = { if (!uiState.isLoading) showWipeConfirm = false }
            )
        }
        return
    }


    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost    = { SnackbarHost(snackbar) },
        containerColor  = MaterialTheme.colorScheme.background,
        topBar = {
                val uiExperiment = org.visorlink.app.ui.theme.LocalUiExperiment2612.current
                VlTopAppBar(
                    navigationIcon = {
                        org.visorlink.app.ui.components.VlTopAppBarButton(onClick = { haptic.perform(HapticType.CLICK, hapticEnabled); onNavigateBack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                        }
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (uiExperiment) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bookmark,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                            } else {
                                Text("⭐", fontSize = 20.sp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Column {
                                Text(stringResource(R.string.saved_messages_title), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                if (uiState.isEncryptionEnabled) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            stringResource(R.string.saved_enc_active_short),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    },
                    actions = {
                        if (uiState.settings?.pinEnabled == true) {
                            org.visorlink.app.ui.components.VlTopAppBarButton(onClick = { haptic.perform(HapticType.CLICK, hapticEnabled); viewModel.lock() }) {
                                Icon(Icons.Default.Lock, stringResource(R.string.saved_pin_disable), tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        org.visorlink.app.ui.components.VlTopAppBarButton(onClick = { haptic.perform(HapticType.CLICK, hapticEnabled); onOpenSettings() }) {
                            Icon(Icons.Default.Settings, stringResource(R.string.chat_action_settings))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    )
                )
        },
        bottomBar = {
            if (uiState.isUnlocked) {
                val adaptedChatUiState = ChatUiState(
                    isRecording = uiState.isRecording,
                    chatType = ChatType.DIRECT
                ).copy(editingMessage = uiState.editingMessage?.toMessage(viewModel.currentUid))
                val focusRequester = remember { FocusRequester() }
                val uiExperiment = org.visorlink.app.ui.theme.LocalUiExperiment2612.current

                if (uiExperiment) {
                    CleanChatBottomBar(
                        uiState = adaptedChatUiState,
                        inputText = inputText,
                        canSendMessage = true,
                        canSendMedia = true,
                        canSendStickers = false,
                        hapticEnabled = hapticEnabled,
                        showStickerSheet = false,
                        audioPermission = audioPermission,
                        focusRequester = focusRequester,
                        onInputChange = { inputText = it },
                        onAttach = { imagePicker.launch("image/*") },
                        onStickerClick = { },
                        onCloseStickers = { },
                        onSend = {
                            val t = inputText.trim()
                            if (t.isNotBlank()) {
                                if (uiState.editingMessage != null) viewModel.saveEdit(t)
                                else viewModel.saveText(t)
                                inputText = ""
                            }
                        },
                        onStartRecord = { viewModel.startRecording() },
                        onRequestAudioPerm = { audioPermission.launchPermissionRequest() },
                        onCancelRecord = { viewModel.cancelRecording() },
                        onSendRecord = { viewModel.stopRecordingAndSend() },
                        onClearReply = { },
                        onCancelEdit = { viewModel.cancelEditing(); inputText = "" },
                        onJoinChannel = { },
                        onStickerSelected = { _, _ -> },
                        onOpenScheduled = { }
                    )
                } else {
                    ChatBottomBar(
                        uiState = adaptedChatUiState,
                        inputText = inputText,
                        canSendMessage = true,
                        canSendMedia = true,
                        hapticEnabled = hapticEnabled,
                        showStickerSheet = false,
                        audioPermission = audioPermission,
                        focusRequester = focusRequester,
                        onInputChange = { inputText = it },
                        onAttach = { imagePicker.launch("image/*") },
                        onStickerClick = { },
                        onSend = {
                            val t = inputText.trim()
                            if (t.isNotBlank()) {
                                if (uiState.editingMessage != null) viewModel.saveEdit(t)
                                else viewModel.saveText(t)
                                inputText = ""
                            }
                        },
                        onStartRecord = { viewModel.startRecording() },
                        onRequestAudioPerm = { audioPermission.launchPermissionRequest() },
                        onCancelRecord = { viewModel.cancelRecording() },
                        onSendRecord = { viewModel.stopRecordingAndSend() },
                        onClearReply = { },
                        onCancelEdit = { viewModel.cancelEditing(); inputText = "" }
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            VlAmbientGlow()

            when {
                uiState.isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                uiState.messages.isEmpty() -> {
                    SavedEmptyPlaceholder(
                        modifier    = Modifier.fillMaxSize(),
                        isEncrypted = uiState.isEncryptionEnabled
                    )
                }
                else -> {
                    LazyColumn(
                        state         = listState,
                        reverseLayout = true,
                        modifier      = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(items = uiState.messages, key = { it.id }) { saved ->
                            var decryptedFile by remember(saved.id) { mutableStateOf<File?>(null) }

                            LaunchedEffect(saved) {
                                if (saved.encrypted == true && saved.cdnMediaId != null && decryptedFile == null) {
                                    val file = viewModel.getDecryptedFile(saved)
                                    if (file != null) {
                                        decryptedFile = file
                                    }
                                }
                            }

                            val msg = saved.toMessage(viewModel.currentUid, decryptedFile)

                            SwipeableMessage(
                                message       = msg,
                                isMine        = true,
                                hapticEnabled = hapticEnabled,
                                onReply       = { }
                            ) {
                                MessageBubble(
                                    message        = msg,
                                    isMine         = true,
                                    otherUid       = viewModel.currentUid,
                                    currentUid     = viewModel.currentUid,
                                    chatType       = ChatType.DIRECT,
                                    hapticEnabled  = hapticEnabled,
                                    showSenderName = false,
                                    voicePlayback  = uiState.voicePlayback,
                                    onPlayVoice    = { url, dur -> viewModel.playVoice(msg.id, url, dur) },
                                    onSeekVoice    = { viewModel.seekVoice(it) },
                                    onLongPressStart = { offset ->
                                        haptic.perform(HapticType.LONG_PRESS, hapticEnabled)
                                        actionMsg = msg
                                    },
                                    onLongPressDrag  = { },
                                    onLongPressEnd   = { },
                                    onMediaTap     = { _, _ -> },
                                    onAlbumTap     = { _, _ -> },
                                    onReact        = { },
                                    onReplyClick   = { },
                                    onMentionClick = { },
                                    chat           = null
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    actionMsg?.let { msg ->
        val savedMsg = uiState.messages.find { it.id == msg.id }
        SavedMessageActionSheet(
            onDismiss = { actionMsg = null },
            onEdit = { 
                savedMsg?.let { viewModel.startEditing(it) }
                actionMsg = null 
            },
            onDelete  = {
                viewModel.deleteMessage(msg.id)
                actionMsg = null
            }
        )
    }

    editorUri?.let { uri ->
        ImageEditorScreen(
            uri            = uri,
            onNavigateBack = { editorUri = null },
            onSend         = { editedUri, isSpoiler, _ ->
                editorUri = null
                viewModel.saveImage(editedUri, isSpoiler = isSpoiler)
            }
        )
    }
}
