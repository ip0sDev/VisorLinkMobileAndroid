package org.visorlink.app.ui.screens.main

import org.visorlink.app.ui.screens.signal.AchievementToastHost

import android.app.Activity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import org.visorlink.app.R
import org.visorlink.app.ui.components.NAV_TAB_PROFILE
import org.visorlink.app.ui.components.NAV_TAB_SETTINGS
import org.visorlink.app.ui.components.NAV_TAB_SIGNAL
import org.visorlink.app.ui.components.led.VlLedFace
import org.visorlink.app.ui.components.led.VlLedExpression
import org.visorlink.app.ui.components.TerminalMotion
import org.visorlink.app.ui.components.VlNavigationBar
import org.visorlink.app.ui.components.VlSurface
import org.visorlink.app.ui.theme.VlCurves
import org.visorlink.app.ui.theme.VlDurations
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.ui.screens.chatlist.ChatListScreen
import org.visorlink.app.ui.screens.diary.DiaryScreen
import org.visorlink.app.ui.screens.feed.FeedScreen
import org.visorlink.app.ui.screens.music.MusicLibraryScreen
import org.visorlink.app.ui.screens.music.MusicViewModel
import org.visorlink.app.ui.screens.profile.ProfileScreen
import org.visorlink.app.data.repository.FlagsRepository
import org.visorlink.app.ui.components.music.FullscreenPlayerDialog
import org.visorlink.app.ui.components.chat.AudioPlaybackDockBar
import org.visorlink.app.ui.components.chat.DockAnchor
import org.visorlink.app.ui.theme.ThemeViewModel
import org.visorlink.app.utils.MusicPlayerManager
import org.visorlink.app.data.repository.MusicRepository
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MainScreen(
    onOpenChat: (String, String) -> Unit,
    onOpenTopicList: (String) -> Unit = {},
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onCreateChat: () -> Unit,
    onFindChannel: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenComments: (String, String) -> Unit,
    onOpenImageViewer: (String, String) -> Unit,
    onAddDiaryEntry: () -> Unit,
    onEditDiaryEntry: (String) -> Unit,
    onLoggedOut: () -> Unit = {},
    onOpenStickers: () -> Unit = {},
    onOpenSignal: () -> Unit = {},
    onOpenSignalSteps: () -> Unit = {},
    onOpenFolders: () -> Unit = {},
    onOpenCacheSettings: () -> Unit = {},
    onOpenStorageManager: () -> Unit = {},
    onOpenSessions: () -> Unit = {},
    onOpenBots: () -> Unit = {},
    onOpenStatus: () -> Unit = {},
    onOpenCustomization: () -> Unit = {},
    onOpenIdCard: () -> Unit = {},
    onOpenAegisDebug: () -> Unit = {},
    onOpenFlagFlipper: () -> Unit = {},
    onOpenAnimationTest: () -> Unit = {},
    onNavigateToAppCheckDiagnostic: () -> Unit = {},
    onOpenPro: () -> Unit = {},
    mainViewModel: MainViewModel = koinViewModel(),
    themeViewModel: ThemeViewModel = koinViewModel()
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    val onSelectTab = remember { { tab: Int -> selectedTab = tab } }
    val onOpenDiaryTab = remember { { selectedTab = 2 } }
    val onOpenMusicTab = remember { { selectedTab = 3 } }
    
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val activity = context as? Activity
        if (activity?.intent?.getBooleanExtra("openDiary", false) == true) {
            selectedTab = 2
            activity.intent.removeExtra("openDiary")
        }
    }
    
    val userProfile by mainViewModel.userProfile.collectAsStateWithLifecycle()
    val diaryEnabled = userProfile?.diaryEnabled ?: false
    val discoverEnabled by themeViewModel.discoverEnabled.collectAsStateWithLifecycle()
    val musicEnabled by themeViewModel.musicEnabled.collectAsStateWithLifecycle()

    val musicPlayerManager: MusicPlayerManager = koinInject()
    val musicRepository: MusicRepository = koinInject()
    val showFullscreenPlayer by musicPlayerManager.showFullscreenPlayer.collectAsStateWithLifecycle()

    // Профиль — вкладкой навбара вместо кнопки-аватара в шапке чатов (флаг enable_profile_navbar).
    // Вкладка «Сигнал» (enable_signal_tab) забирает слот у профиля: профиль возвращается к аватару в шапке.
    // Под флагом vl_ui_expirement_2612 постоянной последней вкладкой становится «Настройки» (с профилем внутри).
    val flagsRepository: FlagsRepository = koinInject()
    val flags by flagsRepository.flags.collectAsStateWithLifecycle()
    val uiExperiment = flags.uiExperimentAny
    val optionalTabsCount = listOf(discoverEnabled, musicEnabled, diaryEnabled).count { it }
    val settingsTabEnabled = uiExperiment
    val signalTabEnabled = if (uiExperiment) {
        flags.signalNavbar && optionalTabsCount < 3
    } else {
        flags.signalNavbar
    }
    val profileTabEnabled = !uiExperiment && flags.profileNavbar && !flags.signalNavbar

    val showNavbar = uiExperiment || diaryEnabled || discoverEnabled || musicEnabled || profileTabEnabled || signalTabEnabled
    val isOnline by mainViewModel.isOnline.collectAsStateWithLifecycle()

    if (showFullscreenPlayer) {
        FullscreenPlayerDialog(
            playerManager = musicPlayerManager,
            musicRepository = musicRepository,
            onDismiss = { musicPlayerManager.closeFullscreenPlayer() }
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = !isOnline,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .windowInsetsPadding(WindowInsets.statusBars),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (VlTheme.tokens.led != null) {
                            VlLedFace(
                                expression = VlLedExpression.SLEEPY,
                                dot = 1.5.dp,
                                gap = 0.5.dp,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.WifiOff,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Offline Mode",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                val vlTokens = VlTheme.tokens
                val reduceMotion = vlTokens.reduceMotion
                val glitchMotion = vlTokens.glitchMotion

                // Вкладка чатов (Главная) сохраняется в дереве композиции, чтобы исключить
                // пересоздание верстки, сброс скролла и мигание полупрозрачного стекла навбара при возврате на главную.
                val chatTabActive = selectedTab == 0
                val chatAlpha by animateFloatAsState(
                    targetValue = if (chatTabActive) 1f else 0f,
                    animationSpec = when {
                        reduceMotion -> snap()
                        uiExperiment -> tween(140)
                        else -> tween(VlDurations.D2, easing = VlCurves.Standard)
                    },
                    label = "main_chats_alpha",
                )
                val chatScale by animateFloatAsState(
                    targetValue = if (chatTabActive || reduceMotion || uiExperiment) 1f else 0.96f,
                    animationSpec = if (reduceMotion || uiExperiment) snap() else tween(VlDurations.D3, easing = VlCurves.Key),
                    label = "main_chats_scale",
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = chatAlpha
                            scaleX = chatScale
                            scaleY = chatScale
                        }
                        .zIndex(if (chatTabActive) 0f else -1f)
                ) {
                    ChatListScreen(
                        onOpenChat = onOpenChat,
                        onOpenTopicList = onOpenTopicList,
                        onOpenSearch = onOpenSearch,
                        onOpenProfile = onOpenProfile,
                        showProfileButton = !profileTabEnabled && !uiExperiment,
                        onOpenSettings = onOpenSettings,
                        onCreateChat = onCreateChat,
                        onFindChannel = onFindChannel,
                        onOpenNotifications = onOpenNotifications,
                        onOpenFeed = { if (discoverEnabled) selectedTab = 1 },
                        onOpenFolders = onOpenFolders,
                        isActive = chatTabActive
                    )
                }

                // Направленная анимация переключения остальных вкладок в унисон с жидким бегунком VlNavigationBar
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        when {
                            reduceMotion -> EnterTransition.None togetherWith ExitTransition.None
                            uiExperiment -> {
                                // Собранный направленный микро-сдвиг (12dp) + мягкий кроссфейд без размашистых перелётов
                                val dir = if (targetState > initialState) 1 else -1
                                (fadeIn(tween(180)) + slideInHorizontally(tween(200, easing = FastOutSlowInEasing)) { dir * (it / 24) }) togetherWith
                                    (fadeOut(tween(130)) + slideOutHorizontally(tween(150, easing = FastOutSlowInEasing)) { -dir * (it / 28) })
                            }
                            glitchMotion -> {
                                val dir = if (targetState > initialState) 1 else -1
                                (fadeIn(TerminalMotion.tween(200)) + slideInHorizontally(TerminalMotion.tween(220)) { dir * it / 12 }) togetherWith
                                    (fadeOut(TerminalMotion.tween(140)) + slideOutHorizontally(TerminalMotion.tween(160)) { -dir * it / 12 })
                            }
                            targetState == 0 -> {
                                // Возврат на вкладку чатов: текущая вкладка уезжает вправо, открывая ChatListScreen
                                EnterTransition.None togetherWith
                                    (slideOutHorizontally(tween(VlDurations.D3, easing = VlCurves.Exit)) { it / 3 } +
                                        fadeOut(tween(VlDurations.D2, easing = VlCurves.Exit)))
                            }
                            else -> {
                                val dir = if (targetState > initialState) 1 else -1
                                val enter = slideInHorizontally(tween(VlDurations.D3, easing = VlCurves.Key)) { dir * it / 3 } +
                                    scaleIn(tween(VlDurations.D3, easing = VlCurves.Standard), initialScale = 0.97f) +
                                    fadeIn(tween(VlDurations.D2, easing = VlCurves.Standard))
                                val exit = if (initialState == 0) {
                                    ExitTransition.None
                                } else {
                                    slideOutHorizontally(tween(VlDurations.D3, easing = VlCurves.Exit)) { -dir * it / 4 } +
                                        fadeOut(tween(VlDurations.D2, easing = VlCurves.Exit))
                                }
                                enter togetherWith exit
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    label = "main_tab_content",
                ) { tab ->
                    if (tab == 0) {
                        Spacer(Modifier)
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            when (tab) {
                                1 -> if (discoverEnabled) {
                                    FeedScreen(
                                        onNavigateBack = { selectedTab = 0 },
                                        onOpenChannel = onOpenChannel,
                                        onOpenComments = onOpenComments,
                                        onOpenImageViewer = onOpenImageViewer
                                    )
                                } else {
                                    LaunchedEffect(Unit) { selectedTab = 0 }
                                }
                                2 -> if (diaryEnabled) {
                                    val chatListEntry = LocalViewModelStoreOwner.current
                                    val diaryVm: org.visorlink.app.ui.screens.diary.DiaryViewModel = if (chatListEntry != null) {
                                        koinViewModel(viewModelStoreOwner = chatListEntry)
                                    } else {
                                        koinViewModel()
                                    }
                                    DiaryScreen(
                                        onNavigateBack = { selectedTab = 0 },
                                        onAddEntry = onAddDiaryEntry,
                                        onEditEntry = onEditDiaryEntry,
                                        viewModel = diaryVm
                                    )
                                } else {
                                    LaunchedEffect(Unit) { selectedTab = 0 }
                                }
                                3 -> if (musicEnabled) {
                                    val musicVm: MusicViewModel = koinViewModel()
                                    MusicLibraryScreen(
                                        viewModel = musicVm,
                                        onNavigateBack = { selectedTab = 0 }
                                    )
                                } else {
                                    LaunchedEffect(Unit) { selectedTab = 0 }
                                }
                                NAV_TAB_PROFILE -> if (profileTabEnabled) {
                                    ProfileScreen(
                                        onNavigateBack = { selectedTab = 0 },
                                        onLoggedOut = onLoggedOut,
                                        onOpenStickers = onOpenStickers,
                                        asTab = true,
                                    )
                                } else {
                                    LaunchedEffect(Unit) { selectedTab = 0 }
                                }
                                NAV_TAB_SIGNAL -> if (signalTabEnabled) {
                                    org.visorlink.app.ui.screens.signal.SignalScreen(
                                        onNavigateBack = { selectedTab = 0 },
                                        onOpenSteps = onOpenSignalSteps,
                                        asTab = true
                                    )
                                } else {
                                    LaunchedEffect(Unit) { selectedTab = 0 }
                                }
                                NAV_TAB_SETTINGS -> if (settingsTabEnabled) {
                                    org.visorlink.app.ui.screens.settings.SettingsScreen(
                                        onNavigateBack = { selectedTab = 0 },
                                        onOpenProfile = onOpenProfile,
                                        onOpenCacheSettings = onOpenCacheSettings,
                                        onOpenStorageManager = onOpenStorageManager,
                                        onOpenStatus = onOpenStatus,
                                        onOpenSessions = onOpenSessions,
                                        onOpenBots = onOpenBots,
                                        onOpenCustomization = onOpenCustomization,
                                        onOpenIdCard = onOpenIdCard,
                                        onOpenAegisDebug = onOpenAegisDebug,
                                        onOpenFlagFlipper = onOpenFlagFlipper,
                                        onOpenAnimationTest = onOpenAnimationTest,
                                        onNavigateToAppCheckDiagnostic = onNavigateToAppCheckDiagnostic,
                                        onOpenPro = onOpenPro,
                                        onOpenSignal = {
                                            if (signalTabEnabled) selectedTab = NAV_TAB_SIGNAL else onOpenSignal()
                                        },
                                        onOpenFolders = onOpenFolders,
                                        asTab = true,
                                        signalInNavbar = signalTabEnabled,
                                        themeViewModel = themeViewModel
                                    )
                                } else {
                                    LaunchedEffect(Unit) { selectedTab = 0 }
                                }
                            }
                        }
                    }
                }

                if (showNavbar) {
                    val musicPlayback by musicPlayerManager.state.collectAsStateWithLifecycle()
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = innerPadding.calculateBottomPadding())
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Мини-плеер сам наливается из-за навбара и выливается обратно,
                        // поэтому внешний AnimatedVisibility ему не нужен.
                        // Как во Flutter: док виден на любой вкладке (main_screen.dart:214-215),
                        // компонент сам скрывается, когда трека нет
                        AudioPlaybackDockBar(
                            musicPlayback = musicPlayback,
                            onTogglePlayPause = { musicPlayerManager.togglePlayPause() },
                            onClose = { musicPlayerManager.dismiss() },
                            onOpenFullscreen = { musicPlayerManager.openFullscreenPlayer() },
                            anchor = DockAnchor.Bottom,
                            onSeek = { musicPlayerManager.seekTo(it) },
                            onNext = { musicPlayerManager.playNext() }
                        )

                        // На вкладках без backdrop-блюра контента (лента Discover, профиль) делаем фон навбара сплошным
                        val solidNavBar = selectedTab == 1 || selectedTab == NAV_TAB_PROFILE
                        VlNavigationBar(
                            selectedTab = selectedTab,
                            onTabSelected = onSelectTab,
                            diaryEnabled = diaryEnabled,
                            discoverEnabled = discoverEnabled,
                            musicEnabled = musicEnabled,
                            onOpenDiary = onOpenDiaryTab,
                            onOpenMusic = onOpenMusicTab,
                            profileEnabled = profileTabEnabled,
                            signalEnabled = signalTabEnabled,
                            settingsEnabled = settingsTabEnabled,
                            solidBackground = solidNavBar
                        )
                    }
                }

                // Тост достижения открывает «Сигнал»: вкладкой, если она включена, иначе маршрутом настроек
                val openSignal: () -> Unit = remember(signalTabEnabled) {
                    {
                        if (signalTabEnabled) selectedTab = NAV_TAB_SIGNAL else onOpenSignal()
                    }
                }
                AchievementToastHost(onOpenSignal = openSignal)
            }
        }
    }
}
