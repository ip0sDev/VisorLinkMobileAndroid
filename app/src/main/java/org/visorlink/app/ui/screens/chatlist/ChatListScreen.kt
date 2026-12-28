package org.visorlink.app.ui.screens.chatlist

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.graphics.luminance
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
import org.visorlink.app.ui.components.vlBackdropBlur
import org.visorlink.app.ui.components.isVlMatte
import org.visorlink.app.ui.components.VlBarBrandText
import org.visorlink.app.ui.components.VlBrandLogoMark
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
    val compactChatList by themeViewModel.compactChatList.collectAsStateWithLifecycle()

    val haptic = rememberHaptic()
    val context = LocalContext.current

    var showFabMenu by remember { mutableStateOf(false) }
    BackHandler(enabled = showFabMenu) { showFabMenu = false }
    var showIonReveal by remember { mutableStateOf(false) }
    var showFrostReveal by remember { mutableStateOf(false) }
    var showNyBitsReveal by remember { mutableStateOf(false) }
    var showVisualRefreshFinal by remember { mutableStateOf(false) }

    // Автозапуск новогоднего показа 31 декабря при входе в приложение (один раз за сессию)
    val nyBitsRepo: org.visorlink.app.data.repository.NewYearBitsRepository = org.koin.compose.koinInject()
    LaunchedEffect(viewModel.currentUid) {
        val uid = viewModel.currentUid
        if (uid.isNotBlank() && !org.visorlink.app.ui.gift.NewYearBitsAutoLaunch.wasShown(uid)) {
            if (nyBitsRepo.status().available) {
                org.visorlink.app.ui.gift.NewYearBitsAutoLaunch.markShown(uid)
                showNyBitsReveal = true
            }
        }
    }
    val listState = rememberLazyListState()

    val isScrolled by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }

    val triggerKey = remember(isActive, chats.isEmpty()) { "${isActive}_${chats.isNotEmpty()}" }

    val isLed = VlTheme.tokens.led != null
    val uiExperiment = LocalUiExperiment2612.current
    val isM3E = LocalUiExperiment2613.current
    val totalUnread = remember(chats, viewModel.currentUid) {
        chats.sumOf { it.unreadCountFor(viewModel.currentUid) }
    }
    val isOnline = syncState != SyncState.WAITING_FOR_NETWORK

    val idCardRepo: org.visorlink.app.data.repository.IdCardRepository = org.koin.compose.koinInject()
    val flagsRepo: org.visorlink.app.data.repository.FlagsRepository = org.koin.compose.koinInject()
    val wrappedRepo: org.visorlink.app.data.repository.WrappedRepository = org.koin.compose.koinInject()
    val appFlags by flagsRepo.flags.collectAsStateWithLifecycle()

    // После выставленного числа в Hermes `2026_visual_refresh_final` попап улучшения интерфейса
    // выскакивает сам вне подарочного показа, пока пользователь не нажмёт «Поехали!».
    LaunchedEffect(appFlags.visualRefreshFinalDay, appFlags.visualRefreshFinalAccepted) {
        if (
            appFlags.isVisualRefreshFinalAfterDay() &&
            !appFlags.visualRefreshFinalAccepted &&
            !org.visorlink.app.ui.gift.VisualRefreshFinalAutoLaunch.wasShown()
        ) {
            org.visorlink.app.ui.gift.VisualRefreshFinalAutoLaunch.markShown()
            showVisualRefreshFinal = true
        }
    }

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

            val pillRefresh = LocalChatListPillRefresh.current
            if (pillRefresh) {
                val cs = MaterialTheme.colorScheme
                val isDarkBar = cs.surface.luminance() < 0.5f
                val reduceMotion = VlTheme.tokens.reduceMotion
                val pillBg = (if (isDarkBar) cs.surfaceContainerHigh else cs.surfaceContainerLowest).copy(
                    alpha = if (matte) (if (isDarkBar) 0.80f else 0.90f) else 0.96f
                )
                val pillBorder = BorderStroke(
                    0.75.dp,
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isDarkBar) 0.16f else 0.82f),
                            cs.outlineVariant.copy(alpha = if (isDarkBar) 0.22f else 0.26f),
                        )
                    )
                )
                val pillShape = androidx.compose.foundation.shape.CircleShape
                val brandScale by animateFloatAsState(
                    targetValue = if (isScrolled) 0.95f else 1f,
                    animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 420f),
                    label = "topbar_brand_scale",
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Парящая пилюля с логотипом VisorLink и счётчиком непрочитанных
                    Surface(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = brandScale
                                scaleY = brandScale
                            }
                            .clip(pillShape)
                            .vlBackdropBlur(),
                        shape = pillShape,
                        color = pillBg,
                        shadowElevation = if (isScrolled) 8.dp else 5.dp,
                        border = pillBorder,
                    ) {
                        Column(
                            modifier = Modifier
                                .animateContentSize(
                                    animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.78f, stiffness = 420f)
                                )
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                VlBrandLogoMark(size = 30.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.app_name),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-0.5).sp,
                                    color = cs.onSurface,
                                )
                                AnimatedVisibility(
                                    visible = totalUnread > 0,
                                    enter = if (reduceMotion) EnterTransition.None else (expandHorizontally(spring(dampingRatio = 0.70f, stiffness = 420f)) + scaleIn(spring(dampingRatio = 0.62f, stiffness = 460f), initialScale = 0.5f) + fadeIn(tween(150))),
                                    exit = if (reduceMotion) ExitTransition.None else (shrinkHorizontally(tween(140)) + scaleOut(tween(120), targetScale = 0.5f) + fadeOut(tween(100))),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            shape = pillShape,
                                            color = cs.primary,
                                        ) {
                                            AnimatedContent(
                                                targetState = if (totalUnread > 99) "99+" else totalUnread.toString(),
                                                transitionSpec = {
                                                    if (reduceMotion) EnterTransition.None togetherWith ExitTransition.None
                                                    else (slideInVertically(spring(dampingRatio = 0.72f, stiffness = 500f)) { -it / 2 } + fadeIn(tween(140))) togetherWith
                                                        (slideOutVertically(tween(110)) { it / 2 } + fadeOut(tween(90)))
                                                },
                                                label = "topbar_unread_count",
                                            ) { countText ->
                                                Text(
                                                    text = countText,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = cs.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            AnimatedVisibility(
                                visible = syncState != SyncState.SYNCED,
                                enter = expandVertically(tween(150)) + fadeIn(tween(150)),
                                exit = shrinkVertically(tween(120)) + fadeOut(tween(100)),
                            ) {
                                val (statusText, statusColor) = when (syncState) {
                                    SyncState.WAITING_FOR_NETWORK -> stringResource(R.string.status_waiting_for_network) to cs.error
                                    SyncState.CONNECTING -> stringResource(R.string.status_connecting) to cs.primary
                                    SyncState.UPDATING -> stringResource(R.string.status_updating) to cs.primary
                                    SyncState.SYNCED -> "" to cs.onSurfaceVariant
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                )
                            }
                        }
                    }

                    // Парящие пилюли-кнопки справа (все действия отделены от краёв)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        org.visorlink.app.ui.idcard.MaskToolbarButton()
                        if (!uiExperiment) {
                            Surface(
                                onClick = { haptic.perform(HapticType.CLICK, hapticEnabled); onOpenSearch() },
                                shape = pillShape,
                                color = pillBg,
                                shadowElevation = 6.dp,
                                border = pillBorder,
                                modifier = Modifier.size(44.dp).clip(pillShape).vlBackdropBlur(),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Search, stringResource(R.string.action_search), modifier = Modifier.size(20.dp))
                                }
                            }
                            Surface(
                                onClick = { haptic.perform(HapticType.CLICK, hapticEnabled); onOpenSettings() },
                                shape = pillShape,
                                color = pillBg,
                                shadowElevation = 6.dp,
                                border = pillBorder,
                                modifier = Modifier.size(44.dp).clip(pillShape).vlBackdropBlur(),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Settings, stringResource(R.string.settings_title), modifier = Modifier.size(20.dp))
                                }
                            }
                            if (showProfileButton) {
                                Surface(
                                    shape = pillShape,
                                    color = pillBg,
                                    shadowElevation = 6.dp,
                                    border = pillBorder,
                                    modifier = Modifier.clip(pillShape).vlBackdropBlur().padding(2.dp),
                                ) {
                                    AvatarChip(
                                        avatarUrl = currentUser?.avatarUrl,
                                        displayName = currentUser?.displayName ?: "",
                                        hapticEnabled = hapticEnabled,
                                        onClick = { onOpenProfile() },
                                    )
                                }
                            }
                        }
                    }
                }
            } else VlTopAppBar(
                modifier = Modifier.liquidJelly(topBarJelly),
                title = {
                    Column {
                        if (uiExperiment) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                VlBrandLogoMark(size = if (isM3E) 36.dp else 34.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.app_name),
                                    fontSize = if (isM3E) 25.sp else 23.sp,
                                    fontWeight = if (isM3E) FontWeight.Black else FontWeight.ExtraBold,
                                    letterSpacing = if (isM3E) (-0.6).sp else (-0.4).sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (totalUnread > 0) {
                                    Spacer(Modifier.width(8.dp))
                                    if (isM3E) {
                                        Surface(
                                            shape = androidx.compose.foundation.shape.CircleShape,
                                            color = MaterialTheme.colorScheme.tertiaryContainer
                                        ) {
                                            Text(
                                                text = if (totalUnread > 99) "99+" else totalUnread.toString(),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                            )
                                        }
                                    } else {
                                        ChatUnreadBadge(count = totalUnread)
                                    }
                                }
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                VlBrandLogoMark(size = 34.dp)
                                Spacer(Modifier.width(9.dp))
                                VlBarBrandText(stringResource(R.string.app_name))
                            }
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
                        if (isLed) {
                            ChatBoard(
                                unread = 0,
                                online = isOnline,
                                sync = syncState,
                                compact = true,
                                pill = uiExperiment,
                                gift = ionGiftAvailable,
                                onGift = { showIonReveal = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = 12.dp,
                                        end = 12.dp,
                                        top = if (uiExperiment) 2.dp else 6.dp,
                                        bottom = 4.dp
                                    )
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
                        org.visorlink.app.ui.gift.NewYearBitsBanner(
                            uid = viewModel.currentUid,
                            onOpenReveal = { showNyBitsReveal = true }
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
                        // Встроенная пилюля-поиск прямо в начале ленты чатов (Editorial Glass / M3 Expressive)
                        if (uiExperiment) {
                            item(key = "clean_search_pill") {
                                val cs = MaterialTheme.colorScheme
                                val isDarkSearch = cs.surface.luminance() < 0.5f
                                val searchShape = if (isM3E) androidx.compose.foundation.shape.CircleShape else RoundedCornerShape(22.dp)
                                val searchInteraction = remember { MutableInteractionSource() }
                                val searchPressed by searchInteraction.collectIsPressedAsState()
                                val searchScale by animateFloatAsState(
                                    targetValue = if (searchPressed) 0.97f else 1f,
                                    animationSpec = if (listTokens.reduceMotion) snap() else spring(dampingRatio = 0.65f, stiffness = 460f),
                                    label = "search_pill_scale",
                                )
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .graphicsLayer {
                                            scaleX = searchScale
                                            scaleY = searchScale
                                        }
                                        .clip(searchShape)
                                        .then(if (isM3E) Modifier.vlBackdropBlur() else Modifier)
                                        .clickable(
                                            interactionSource = searchInteraction,
                                            indication = null,
                                        ) {
                                            haptic.perform(HapticType.CLICK, hapticEnabled)
                                            onOpenSearch()
                                        },
                                    shape = searchShape,
                                    color = (if (isDarkSearch) cs.surfaceContainer else cs.surfaceContainerLowest).copy(
                                        alpha = if (isM3E) (if (isDarkSearch) 0.82f else 0.94f) else 0.92f
                                    ),
                                    tonalElevation = 0.dp,
                                    shadowElevation = 2.dp,
                                    border = BorderStroke(
                                        0.75.dp,
                                        androidx.compose.ui.graphics.Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = if (isDarkSearch) 0.14f else 0.82f),
                                                cs.outlineVariant.copy(alpha = if (isDarkSearch) 0.20f else 0.24f)
                                            )
                                        )
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = if (isM3E) 13.dp else 11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = stringResource(R.string.action_search),
                                            tint = if (isM3E) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.78f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = stringResource(R.string.chatlist_search_placeholder),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isM3E) FontWeight.Medium else FontWeight.Normal,
                                            color = cs.onSurfaceVariant.copy(alpha = 0.78f),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        if (isLed) {
                            item(key = "forge_chat_board") {
                                ChatBoard(
                                    unread = totalUnread,
                                    online = isOnline,
                                    sync = syncState,
                                    compact = true,
                                    pill = uiExperiment,
                                    gift = ionGiftAvailable,
                                    onGift = { showIonReveal = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = 12.dp,
                                            end = 12.dp,
                                            top = if (uiExperiment) 0.dp else 6.dp,
                                            bottom = if (uiExperiment) 6.dp else 4.dp
                                        )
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
                        item(key = "ny_bits_gift_banner") {
                            org.visorlink.app.ui.gift.NewYearBitsBanner(
                                uid = viewModel.currentUid,
                                onOpenReveal = { showNyBitsReveal = true }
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
                                        compact = uiExperiment && compactChatList,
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
                                            fadeInSpec = if (listTokens.reduceMotion) null else tween(220, easing = FastOutSlowInEasing),
                                            placementSpec = if (listTokens.reduceMotion) null else spring(dampingRatio = 0.78f, stiffness = 380f),
                                            fadeOutSpec = if (listTokens.reduceMotion) null else tween(160),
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
                                        compact = uiExperiment && compactChatList,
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

            org.visorlink.app.ui.components.WinterFrostEdge(
                enabled = org.visorlink.app.ui.theme.LocalWinterThemeActive.current,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = padding.calculateTopPadding())
            )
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
    if (showNyBitsReveal) {
        org.visorlink.app.ui.gift.NewYearBitsReveal(
            onDismiss = { showNyBitsReveal = false }
        )
    }
    if (showVisualRefreshFinal) {
        org.visorlink.app.ui.gift.VisualRefreshFinalDialog(
            onDismiss = { showVisualRefreshFinal = false }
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
