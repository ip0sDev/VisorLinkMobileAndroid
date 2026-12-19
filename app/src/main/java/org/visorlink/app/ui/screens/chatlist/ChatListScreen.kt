package org.visorlink.app.ui.screens.chatlist

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.visorlink.app.R
import org.visorlink.app.data.model.AppNotification
import org.visorlink.app.data.model.ChatType
import org.visorlink.app.data.model.SyncState
import org.visorlink.app.ui.components.VlAmbientGlow
import org.visorlink.app.ui.components.vlHazeSource
import org.visorlink.app.ui.components.isVlMatte
import org.visorlink.app.ui.components.VlBarBrandText
import org.visorlink.app.ui.components.VlTopAppBar
import org.visorlink.app.ui.components.VlTopAppBarButton
import org.visorlink.app.ui.components.progressiveEdgeBlur
import org.visorlink.app.ui.components.chatlist.*
import org.visorlink.app.ui.theme.*
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.NotificationHelper
import org.visorlink.app.utils.rememberHaptic
import kotlinx.coroutines.launch
import org.visorlink.app.ui.components.LaunchedEffectAfterFirst
import org.koin.compose.viewmodel.koinViewModel
import org.visorlink.app.ui.components.calculateJellyScale
import org.visorlink.app.ui.components.liquidJelly
import org.visorlink.app.ui.components.rememberLiquidJellyState
import org.visorlink.app.ui.components.LiquidPullRefreshLayout
import androidx.compose.ui.graphics.graphicsLayer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    onOpenChat: (chatId: String, otherUid: String) -> Unit,
    onOpenTopicList: (chatId: String) -> Unit = {},
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    /** `false` — профиль живёт во вкладке навбара (флаг enable_profile_navbar), аватар в шапке не нужен. */
    showProfileButton: Boolean = true,
    onCreateChat: () -> Unit,
    onFindChannel: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenFeed: () -> Unit,
    onOpenFolders: () -> Unit = {},
    isActive: Boolean = true,
    viewModel: ChatListViewModel = koinViewModel(),
    themeViewModel: ThemeViewModel = koinViewModel()
) {
    val chats by viewModel.chats.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val profileCache by viewModel.profileCache.collectAsStateWithLifecycle()
    // Приглашения живут строкой в списке чатов (InvitesEntry.kt), а не кнопкой в топбаре
    val invites by viewModel.invites.collectAsStateWithLifecycle()
    val entries by viewModel.listEntries.collectAsStateWithLifecycle()
    val invitesPreview = invitesPreview(invites)
    val drafts by viewModel.drafts.collectAsStateWithLifecycle()
    val typingMap by viewModel.typingMap.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val activeFolderId by viewModel.activeFolderId.collectAsStateWithLifecycle()
    val unreadByFolder by viewModel.unreadByFolder.collectAsStateWithLifecycle()
    val totalFolderUnread by viewModel.totalUnread.collectAsStateWithLifecycle()

    val hapticEnabled by themeViewModel.hapticEnabled.collectAsStateWithLifecycle()

    val haptic = rememberHaptic()
    val context = LocalContext.current

    var showFabMenu by remember { mutableStateOf(false) }
    BackHandler(enabled = showFabMenu) { showFabMenu = false }
    var showIonReveal by remember { mutableStateOf(false) }
    var showFrostReveal by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val isScrolled by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }

    val triggerKey = remember(isActive, chats.isEmpty()) { "${isActive}_${chats.isNotEmpty()}" }

    val isLed = VlTheme.tokens.led != null
    val uiExperiment = LocalUiExperiment2612.current
    val uiVariant = LocalUiExperimentVariant.current
    val totalUnread = remember(chats, viewModel.currentUid) {
        chats.sumOf { it.unreadCountFor(viewModel.currentUid) }
    }
    val isOnline = syncState != SyncState.WAITING_FOR_NETWORK

    val idCardRepo: org.visorlink.app.data.repository.IdCardRepository = org.koin.compose.koinInject()
    val flagsRepo: org.visorlink.app.data.repository.FlagsRepository = org.koin.compose.koinInject()
    val wrappedRepo: org.visorlink.app.data.repository.WrappedRepository = org.koin.compose.koinInject()
    val appFlags by flagsRepo.flags.collectAsStateWithLifecycle()

    var wrappedData by remember { mutableStateOf<org.visorlink.app.data.model.WrappedData?>(null) }
    var wrappedDismissed by remember(viewModel.currentUid) {
        mutableStateOf(wrappedRepo.isBannerDismissed(viewModel.currentUid))
    }
    var showWrappedOverlay by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel.currentUid, appFlags.wrapped) {
        if (!appFlags.wrapped || viewModel.currentUid.isBlank()) {
            wrappedData = null
            return@LaunchedEffect
        }
        wrappedData = try {
            wrappedRepo.fetchWrapped(viewModel.currentUid)
        } catch (_: Exception) {
            null
        }
    }

    var ionGiftAvailable by remember { mutableStateOf(false) }
    LaunchedEffect(viewModel.currentUid) {
        try {
            ionGiftAvailable = idCardRepo.ionGiftAvailable()
        } catch (_: Exception) {
            ionGiftAvailable = false
        }
    }

    LaunchedEffect(chats) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            chats.forEach { chat ->
                if (chat.unreadCountFor(viewModel.currentUid) == 0) {
                    NotificationHelper.clearNotification(context, chat.id)
                }
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            val topBarJelly = rememberLiquidJellyState(softness = 0.08f, damping = 0.70f)
            // Жидкие пульсы деформируют бар — с активным backdrop-блюром размытый фон
            // под ним «плывёт» и шапка выглядит прыгающей, поэтому при матовом режиме
            // бар стабилен; пульсы остаются в темах без блюра
            val matte = isVlMatte()
            LaunchedEffect(triggerKey) {
                if (isActive && !matte) {
                    topBarJelly.pulse(0.08f)
                }
            }
            LaunchedEffectAfterFirst(syncState) {
                if (!matte) {
                    topBarJelly.pulse(0.06f)
                }
            }
            LaunchedEffectAfterFirst(isScrolled) {
                if (!matte) {
                    topBarJelly.pulse(0.07f)
                }
            }

            VlTopAppBar(
                modifier = Modifier.liquidJelly(topBarJelly),
                title = {
                    Column {
                        if (uiExperiment) {
                            when (uiVariant) {
                                2 -> Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = stringResource(R.string.nav_tab_chats),
                                        fontSize = 27.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.6).sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (totalUnread > 0) {
                                        Spacer(Modifier.width(8.dp))
                                        ChatUnreadBadge(count = totalUnread)
                                    }
                                }
                                3 -> Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = stringResource(R.string.nav_tab_chats).uppercase(),
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "[${chats.size.toString().padStart(2, '0')}]",
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                else -> Text(
                                    text = stringResource(R.string.nav_tab_chats),
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.4).sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        } else {
                            VlBarBrandText(stringResource(R.string.chatlist_title))
                        }
                        if (uiExperiment) {
                            // В редизайне подзаголовок показываем только при проблемах или синхронизации сети
                            AnimatedVisibility(
                                visible = syncState != SyncState.SYNCED,
                                enter = expandVertically(tween(150)) + fadeIn(tween(150)),
                                exit = shrinkVertically(tween(120)) + fadeOut(tween(100))
                            ) {
                                val (statusText, statusColor) = when (syncState) {
                                    SyncState.WAITING_FOR_NETWORK -> stringResource(R.string.status_waiting_for_network) to MaterialTheme.colorScheme.error
                                    SyncState.CONNECTING -> stringResource(R.string.status_connecting) to MaterialTheme.colorScheme.primary
                                    SyncState.UPDATING -> stringResource(R.string.status_updating) to MaterialTheme.colorScheme.primary
                                    SyncState.SYNCED -> "" to MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = statusColor
                                )
                            }
                        } else {
                            AnimatedVisibility(
                                visible = !isScrolled,
                                enter = expandVertically(
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                                ) + fadeIn(tween(200)),
                                exit = shrinkVertically(tween(150)) + fadeOut(tween(100))
                            ) {
                                AnimatedContent(
                                    targetState = syncState,
                                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(150)) },
                                    label = "chatlist_sync_status"
                                ) { state ->
                                    val (statusText, statusColor) = when (state) {
                                        SyncState.WAITING_FOR_NETWORK -> stringResource(R.string.status_waiting_for_network) to MaterialTheme.colorScheme.error
                                        SyncState.CONNECTING -> stringResource(R.string.status_connecting) to MaterialTheme.colorScheme.primary
                                        SyncState.UPDATING -> stringResource(R.string.status_updating) to MaterialTheme.colorScheme.primary
                                        SyncState.SYNCED -> {
                                            val text = if (chats.isEmpty()) "" else {
                                                val count = chats.size
                                                pluralStringResource(
                                                    R.plurals.chatlist_chats_count,
                                                    count,
                                                    count
                                                )
                                            }
                                            text to MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    }

                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = statusColor
                                    )
                                }
                            }
                        }
                    }
                },
                actions = {
                    // Mask Mode: маска до выключения / индикатор «Маска до 18:30» (спека §8)
                    org.visorlink.app.ui.idcard.MaskToolbarButton()

                    // В редизайне V2 поиск перенесён во встроенную пилюлю под шапкой, а настройки/профиль — в док
                    if (!uiExperiment) {
                        VlTopAppBarButton(onClick = { haptic.perform(HapticType.CLICK, hapticEnabled); onOpenSearch() }) {
                            Icon(Icons.Default.Search, stringResource(R.string.action_search), modifier = Modifier.size(20.dp))
                        }

                        VlTopAppBarButton(onClick = { haptic.perform(HapticType.CLICK, hapticEnabled); onOpenSettings() }) {
                            Icon(Icons.Outlined.Settings, stringResource(R.string.settings_title), modifier = Modifier.size(20.dp))
                        }

                        if (showProfileButton) {
                            AvatarChip(
                                avatarUrl = currentUser?.avatarUrl,
                                displayName = currentUser?.displayName ?: "",
                                hapticEnabled = hapticEnabled,
                                onClick = { onOpenProfile() }
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            Box(modifier = Modifier.padding(bottom = if (uiExperiment) 82.dp else 80.dp)) {
                ChatListFab(
                    showMenu = showFabMenu,
                    hapticEnabled = hapticEnabled,
                    onToggle = { showFabMenu = !showFabMenu },
                    onNewChat = { showFabMenu = false; onOpenSearch() },
                    onNewGroup = { showFabMenu = false; onCreateChat() },
                    onFindChannel = { showFabMenu = false; onFindChannel() }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                // Источник backdrop-блюра шапки: фон + свечение + список, заезжающий под бар
                .vlHazeSource()
        ) {
            VlAmbientGlow()
            org.visorlink.app.ui.components.WinterHolographicBackdrop(
                enabled = org.visorlink.app.ui.theme.LocalWinterThemeActive.current
            )

            LiquidPullRefreshLayout(
                isRefreshing = isRefreshing,
                onRefresh = { viewModel.refresh() },
                hapticEnabled = hapticEnabled,
                topPadding = padding.calculateTopPadding(),
                modifier = Modifier.fillMaxSize()
            ) {
                if (chats.isEmpty() && invites.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding())
                    ) {
                        if (isLed && !uiExperiment) {
                            ChatBoard(
                                unread = 0,
                                online = isOnline,
                                sync = syncState,
                                compact = true,
                                gift = ionGiftAvailable,
                                onGift = { showIonReveal = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 4.dp)
                            )
                        } else {
                            org.visorlink.app.ui.idcard.IonGiftBanner(
                                uid = viewModel.currentUid,
                                onOpenReveal = { showIonReveal = true }
                            )
                        }
                        org.visorlink.app.ui.idcard.FrostGiftBanner(
                            uid = viewModel.currentUid,
                            onOpenReveal = { showFrostReveal = true }
                        )
                        if (appFlags.wrapped && wrappedData != null && !wrappedDismissed) {
                            org.visorlink.app.ui.wrapped.WrappedEntryBanner(
                                year = wrappedData?.year ?: org.visorlink.app.data.model.WRAPPED_YEAR,
                                onOpen = { showWrappedOverlay = true },
                                onDismiss = {
                                    wrappedRepo.dismissBanner(viewModel.currentUid)
                                    wrappedDismissed = true
                                },
                            )
                        }
                        if (currentUser?.isPro == true && (folders.isNotEmpty() || activeFolderId != null)) {
                            org.visorlink.app.ui.components.chatlist.FolderTabs(
                                folders = folders,
                                activeFolderId = activeFolderId,
                                unreadByFolder = unreadByFolder,
                                totalUnread = totalFolderUnread,
                                onSelect = { viewModel.selectFolder(it) },
                                onManage = onOpenFolders,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            ChatListEmptyState(
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Диагностическую карточку Firestore в редизайне скрываем от обычного пользователя
                        if (!uiExperiment || LocalShowDebugIds.current) {
                            val diagInfo by viewModel.diagInfo.collectAsStateWithLifecycle()
                            val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
                            val ctx = LocalContext.current
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 12.dp)
                                    .clickable {
                                        val full = "VisorLink Diag (Chats Empty):\n" +
                                                "UID: ${diagInfo.uid}\n" +
                                                "Direct: ${diagInfo.directCount} (err: ${diagInfo.lastDirectError})\n" +
                                                "Group: ${diagInfo.groupCount} (err: ${diagInfo.lastGroupError})\n" +
                                                "Emer: ${diagInfo.emerCount}\n" +
                                                "SyncTs: ${diagInfo.lastSyncTs}\n\n" +
                                                "Recent Logs:\n" +
                                                org.visorlink.app.utils.DiagnosticLogBuffer.getFormattedLogs()
                                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(full))
                                        android.widget.Toast.makeText(ctx, "Диагностические логи скопированы!", android.widget.Toast.LENGTH_SHORT).show()
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                                ),
                                shape = VlTheme.tokens.shapes.card
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Диагностика Firestore",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Нажмите, чтобы скопировать",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "UID: ${diagInfo.uid.ifBlank { "нет (auth listener пустой)" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                    )
                                    Text(
                                        text = "Прямые: ${diagInfo.directCount}${if (diagInfo.lastDirectError != null) " [ERR: ${diagInfo.lastDirectError}]" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (diagInfo.lastDirectError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Групповые: ${diagInfo.groupCount}${if (diagInfo.lastGroupError != null) " [ERR: ${diagInfo.lastGroupError}]" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (diagInfo.lastGroupError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val listTokens = VlTheme.tokens
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .progressiveEdgeBlur(
                                topBlur = 10.dp,
                                bottomBlur = 10.dp,
                                enabled = !VlTheme.tokens.reduceMotion
                            ),
                        contentPadding = PaddingValues(
                            top = padding.calculateTopPadding(),
                            bottom = padding.calculateBottomPadding() + if (uiExperiment) 98.dp else 88.dp
                        )
                    ) {
                        // Встроенная пилюля-поиск прямо в начале ленты чатов (удобно тянуться большим пальцем)
                        if (uiExperiment) {
                            item(key = "clean_search_pill") {
                                val cs = MaterialTheme.colorScheme
                                val searchShape = when (uiVariant) {
                                    2 -> RoundedCornerShape(18.dp)
                                    3 -> RoundedCornerShape(10.dp)
                                    4, 5 -> RoundedCornerShape(24.dp)
                                    else -> RoundedCornerShape(22.dp)
                                }
                                val searchBg = when (uiVariant) {
                                    2 -> cs.surfaceContainerLow
                                    3 -> cs.surface
                                    4 -> cs.surfaceContainerLowest
                                    5 -> cs.surface.copy(alpha = 0.48f)
                                    else -> cs.surfaceContainerHigh.copy(alpha = 0.72f)
                                }
                                val searchBorder = when (uiVariant) {
                                    2 -> BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.22f))
                                    3 -> BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f))
                                    4 -> BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.26f))
                                    5 -> BorderStroke(
                                        1.1.dp,
                                        androidx.compose.ui.graphics.Brush.linearGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.35f),
                                                cs.primary.copy(alpha = 0.22f),
                                                Color.White.copy(alpha = 0.14f)
                                            )
                                        )
                                    )
                                    else -> BorderStroke(0.75.dp, cs.outlineVariant.copy(alpha = 0.14f))
                                }
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = if (uiVariant == 2) 12.dp else 14.dp, vertical = 8.dp)
                                        .clip(searchShape)
                                        .clickable {
                                            haptic.perform(HapticType.CLICK, hapticEnabled)
                                            onOpenSearch()
                                        },
                                    shape = searchShape,
                                    color = searchBg,
                                    border = searchBorder
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = stringResource(R.string.action_search),
                                            tint = cs.onSurfaceVariant.copy(alpha = 0.75f),
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = if (uiVariant == 3) stringResource(R.string.chatlist_search_placeholder).uppercase()
                                            else stringResource(R.string.chatlist_search_placeholder),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = if (uiVariant == 3) androidx.compose.ui.text.font.FontFamily.Monospace else null,
                                                fontSize = if (uiVariant == 3) 12.sp else 14.sp,
                                                letterSpacing = if (uiVariant == 3) 0.5.sp else 0.sp
                                            ),
                                            color = cs.onSurfaceVariant.copy(alpha = 0.72f),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        if (isLed && !uiExperiment) {
                            item(key = "forge_chat_board") {
                                ChatBoard(
                                    unread = totalUnread,
                                    online = isOnline,
                                    sync = syncState,
                                    compact = true,
                                    gift = ionGiftAvailable,
                                    onGift = { showIonReveal = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 4.dp)
                                )
                            }
                        } else {
                            item(key = "ion_gift_banner") {
                                org.visorlink.app.ui.idcard.IonGiftBanner(
                                    uid = viewModel.currentUid,
                                    onOpenReveal = { showIonReveal = true }
                                )
                            }
                        }
                        item(key = "frost_gift_banner") {
                            org.visorlink.app.ui.idcard.FrostGiftBanner(
                                uid = viewModel.currentUid,
                                onOpenReveal = { showFrostReveal = true }
                            )
                        }
                        if (appFlags.wrapped && wrappedData != null && !wrappedDismissed) {
                            item(key = "wrapped_entry_banner") {
                                org.visorlink.app.ui.wrapped.WrappedEntryBanner(
                                    year = wrappedData?.year ?: org.visorlink.app.data.model.WRAPPED_YEAR,
                                    onOpen = { showWrappedOverlay = true },
                                    onDismiss = {
                                        wrappedRepo.dismissBanner(viewModel.currentUid)
                                        wrappedDismissed = true
                                    },
                                )
                            }
                        }
                        if (currentUser?.isPro == true && (folders.isNotEmpty() || activeFolderId != null)) {
                            item(key = "chat_folder_tabs") {
                                org.visorlink.app.ui.components.chatlist.FolderTabs(
                                    folders = folders,
                                    activeFolderId = activeFolderId,
                                    unreadByFolder = unreadByFolder,
                                    totalUnread = totalFolderUnread,
                                    onSelect = { viewModel.selectFolder(it) },
                                    onManage = onOpenFolders,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                )
                            }
                        }
                            // В редизайне компактный баннер приглашений показывается только при наличии входящих инвайтов
                            if (uiExperiment && invites.isNotEmpty()) {
                                item(key = "clean_invites_banner") {
                                    val cs = MaterialTheme.colorScheme
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                haptic.perform(HapticType.CLICK, hapticEnabled)
                                                onOpenNotifications()
                                            },
                                        color = cs.primaryContainer.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.20f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.GroupAdd,
                                                contentDescription = null,
                                                tint = cs.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(R.string.notifications_title),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = cs.onSurface
                                                )
                                                Text(
                                                    text = invitesPreview,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = cs.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            ChatUnreadBadge(count = invites.size)
                                        }
                                    }
                                }
                            }
                            // 📌 SAVED MESSAGES
                            item(key = "saved_messages") {
                                val savedChat = viewModel.savedMessagesEntry
                                val savedMod = if (uiExperiment) {
                                    Modifier.fillMaxWidth()
                                } else {
                                    Modifier
                                        .animateItem(
                                            fadeInSpec = listTokens.itemFadeSpec(),
                                            placementSpec = listTokens.itemPlacementSpec(),
                                            fadeOutSpec = listTokens.itemFadeSpec(),
                                        )
                                        .fillMaxWidth()
                                }
                                Box(modifier = savedMod) {
                                    ChatListItem(
                                        chat = savedChat,
                                        chatType = ChatType.DIRECT,
                                        currentUid = viewModel.currentUid,
                                        otherProfile = null,
                                        draftText = drafts[savedChat.id],
                                        unreadCount = 0,
                                        isSavedMessages = true,
                                        isTyping = false,
                                        onClick = { onOpenChat(savedChat.id, viewModel.currentUid) }
                                    )
                                }
                            }
                            val visibleEntries = if (uiExperiment) {
                                entries.filterNot { viewModel.isInvitesEntry(it) }
                            } else {
                                entries
                            }
                            itemsIndexed(
                                items = visibleEntries,
                                key = { _, chat -> chat.id },
                                contentType = { _, _ -> "chat_item" }
                            ) { index, chat ->
                                if (viewModel.isInvitesEntry(chat)) {
                                    Box(
                                        modifier = Modifier
                                            .animateItem(
                                                fadeInSpec = listTokens.itemFadeSpec(),
                                                placementSpec = listTokens.itemPlacementSpec(),
                                                fadeOutSpec = listTokens.itemFadeSpec(),
                                            )
                                            .fillMaxWidth()
                                    ) {
                                        ChatListItem(
                                            chat = chat,
                                            chatType = ChatType.DIRECT,
                                            currentUid = viewModel.currentUid,
                                            otherProfile = null,
                                            draftText = null,
                                            unreadCount = invites.size,
                                            isInvites = true,
                                            previewOverride = invitesPreview,
                                            onClick = onOpenNotifications
                                        )
                                    }
                                    return@itemsIndexed
                                }
                                val chatType = chat.chatType()
                                val otherUid = when (chatType) {
                                    ChatType.DIRECT, ChatType.EMERGENCY -> chat.otherParticipantId(viewModel.currentUid)
                                    else -> chat.id
                                }

                                val rowMod = if (uiExperiment) {
                                    Modifier
                                        .animateItem(
                                            fadeInSpec = null,
                                            placementSpec = tween(180),
                                            fadeOutSpec = null,
                                        )
                                        .fillMaxWidth()
                                } else {
                                    Modifier
                                        .animateItem(
                                            fadeInSpec = listTokens.itemFadeSpec(),
                                            placementSpec = listTokens.itemPlacementSpec(),
                                            fadeOutSpec = listTokens.itemFadeSpec(),
                                        )
                                        .fillMaxWidth()
                                }
                                Box(modifier = rowMod) {
                                    ChatListItem(
                                        chat = chat,
                                        chatType = chatType,
                                        currentUid = viewModel.currentUid,
                                        otherProfile = if (chatType == ChatType.DIRECT || chatType == ChatType.EMERGENCY) profileCache[otherUid] else null,
                                        draftText = drafts[chat.id],
                                        unreadCount = maxOf(chat.unreadCountFor(viewModel.currentUid), NotificationHelper.getUnreadCount(context, chat.id)),
                                        isTyping = typingMap[chat.id] == true,
                                        onClick = {
                                            if (chat.isForumActive) onOpenTopicList(chat.id)
                                            else onOpenChat(chat.id, otherUid)
                                        }
                                    )
                                }
                            }
                    }
                }
            }

            org.visorlink.app.ui.components.WinterGarland(
                enabled = org.visorlink.app.ui.theme.LocalWinterThemeActive.current,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = padding.calculateTopPadding())
            )

            // FAB Menu Overlay
            AnimatedVisibility(
                visible = showFabMenu,
                enter = fadeIn(tween(VlDurations.D1)),
                exit = fadeOut(tween(VlDurations.D1)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.3f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            haptic.perform(HapticType.CLICK, hapticEnabled)
                            showFabMenu = false
                        }
                )
            }
        }
    }

    if (showIonReveal) {
        org.visorlink.app.ui.idcard.IonGiftReveal(
            uid = viewModel.currentUid,
            onDismiss = { showIonReveal = false }
        )
    }
    if (showFrostReveal) {
        org.visorlink.app.ui.idcard.FrostGiftReveal(
            uid = viewModel.currentUid,
            onDismiss = { showFrostReveal = false }
        )
    }
    if (showWrappedOverlay && wrappedData != null) {
        org.visorlink.app.ui.wrapped.WrappedOverlay(
            data = wrappedData!!,
            uid = viewModel.currentUid,
            onDismiss = { showWrappedOverlay = false },
        )
    }
}

/**
 * Подпись строки «Приглашения»: одно — от кого, несколько — сколько, ни одного — что их нет.
 * `invitedBy` — ник пригласившего, как на экране приглашений.
 */
@Composable
private fun invitesPreview(invites: List<AppNotification>): String = when {
    invites.isEmpty() -> stringResource(R.string.invites_preview_none)
    invites.size > 1 -> pluralStringResource(R.plurals.invites_preview_count, invites.size, invites.size)
    invites.first().invitedBy.isNotBlank() -> stringResource(R.string.invites_preview_from, invites.first().invitedBy)
    else -> stringResource(R.string.notification_group_invite_title)
}
