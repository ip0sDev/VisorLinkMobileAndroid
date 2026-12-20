package org.visorlink.app.ui

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import org.visorlink.app.ui.theme.VlCurves
import org.visorlink.app.ui.theme.VlDurations
import org.visorlink.app.ui.theme.VlTheme
import androidx.navigation.*
import androidx.navigation.compose.*
import org.visorlink.app.ui.components.TerminalMotion
import org.visorlink.app.data.model.ChatType
import org.visorlink.app.data.repository.AuthState
import org.visorlink.app.utils.ChatDataCache
import org.visorlink.app.ui.screens.diary.DiaryScreen
import org.visorlink.app.ui.screens.diary.DiaryEntryScreen
import org.visorlink.app.ui.screens.diary.DiaryViewModel
import org.visorlink.app.ui.aegis.AegisDebugScreen
import org.visorlink.app.ui.screens.settings.SettingsScreen
import org.visorlink.app.ui.screens.settings.CacheSettingsScreen
import org.visorlink.app.ui.screens.settings.StorageManagerScreen
import org.visorlink.app.ui.screens.status.StatusScreen
import org.visorlink.app.ui.screens.settings.CustomizationScreen
import org.visorlink.app.ui.screens.settings.FlagFlipperScreen
import org.visorlink.app.ui.navigation.authNavGraph
import org.visorlink.app.ui.navigation.settingsNavGraph
import org.visorlink.app.ui.screens.auth.AuthViewModel
import org.visorlink.app.ui.screens.auth.LoginScreen
import org.visorlink.app.ui.screens.auth.RegisterScreen
import org.visorlink.app.ui.screens.auth.VerifyEmailScreen
import org.visorlink.app.ui.screens.auth.TfaScreen
import org.visorlink.app.ui.screens.chat.ChatScreen
import org.visorlink.app.ui.screens.chat.ImageViewerScreen
import org.visorlink.app.ui.screens.chatlist.ChatListViewModel
import org.visorlink.app.ui.screens.main.MainScreen
import org.visorlink.app.ui.screens.feed.FeedScreen
import org.visorlink.app.ui.screens.onboarding.OnboardingScreen
import org.visorlink.app.ui.screens.comments.CommentsScreen
import org.visorlink.app.ui.screens.decoy.DecoyHomeScreen
import org.visorlink.app.ui.screens.profile.OtherProfileScreen
import org.visorlink.app.ui.screens.profile.ProfileScreen
import org.visorlink.app.ui.screens.search.SearchScreen
import org.visorlink.app.ui.theme.ThemeViewModel
import org.visorlink.app.utils.StealthManager
import org.visorlink.app.ui.screens.topics.TopicListScreen
import org.visorlink.app.ui.screens.topics.TaskTrackerScreen
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun VisorLinkNavGraph(
    authViewModel: AuthViewModel,
    themeViewModel: ThemeViewModel,
    pendingChatId: String? = null,
    pendingSenderUid: String? = null,
    onPendingChatOpened: () -> Unit = {}
) {
    val navController = rememberNavController()
    val hapticEnabled by themeViewModel.hapticEnabled.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val stealthManager: StealthManager = org.koin.compose.koinInject()

    // Состояние разблокировки режима скрытия для текущей сессии
    var isStealthUnlocked by remember { mutableStateOf(false) }

    // ── Блокировка при уходе в фон ─────────────────────────────────────────────
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                // Если приложение свернуто, и стелс включен — снова блокируем
                if (stealthManager.isEnabled() && isStealthUnlocked) {
                    stealthManager.isUnlocked = false
                    isStealthUnlocked = false
                    // Безопасный переход на экран маскировки при уходе в фон
                    navController.navigate(Screen.Decoy.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Тема чата — по верхнему экрану чата в стеке: меняется в момент навигации, до анимации
    // перехода (а не когда экран чата появился или, при выходе, уже исчез)
    val chatThemeController: org.visorlink.app.ui.idcard.ChatThemeController = org.koin.compose.koinInject()
    val backStack by navController.currentBackStack.collectAsStateWithLifecycle()
    val topChat = backStack.lastOrNull { it.destination.route == Screen.Chat.route }
    val topChatId = topChat?.arguments?.getString("chatId")
    androidx.compose.runtime.SideEffect { chatThemeController.setActive(topChat?.id, topChatId) }

    val authState by authViewModel.authState.collectAsStateWithLifecycle()
    val showOnboarding by themeViewModel.showOnboarding.collectAsStateWithLifecycle()
    val isTfaRequired by authViewModel.isTfaRequired.collectAsStateWithLifecycle()
    val isSessionReady by authViewModel.isSessionReady.collectAsStateWithLifecycle()
    val needsGoogleSignup by authViewModel.needsGoogleSignup.collectAsStateWithLifecycle()

    // ── Three-state auth guard + Onboarding + Google-регистрация + 2FA ─────────
    // Переход только если экран действительно другой: иначе любой пересчёт ворот (например,
    // 2FA включили в настройках) сбрасывал бы стек и выкидывал из открытого экрана.
    fun go(route: String) {
        if (navController.currentDestination?.route == route) return
        navController.navigate(route) { popUpTo(0) { inclusive = true } }
    }
    LaunchedEffect(authState, isStealthUnlocked, showOnboarding, isTfaRequired, isSessionReady, needsGoogleSignup) {
        if (stealthManager.isEnabled() && !isStealthUnlocked) {
            return@LaunchedEffect
        }

        if (showOnboarding) {
            go(Screen.Onboarding.route)
            return@LaunchedEffect
        }

        when (authState) {
            is AuthState.NoSession  -> go(Screen.Login.route)
            is AuthState.Unverified -> go(Screen.VerifyEmail.route)
            is AuthState.Verified   -> {
                val current = navController.currentDestination?.route
                val inApp = current != null && current !in GATE_ROUTES
                when {
                    // Профиля нет — незавершённая регистрация через Google: только этот шаг
                    needsGoogleSignup -> go(Screen.GoogleSignup.route)
                    isTfaRequired -> go(Screen.Tfa.route)
                    isSessionReady -> {
                        authViewModel.onSessionReadyAfter2FA()
                        if (!inApp) go(Screen.ChatList.route)
                    }
                    // Ждём ответа сервера; внутри приложения экран не трогаем
                    !inApp -> go(Screen.SessionCheck.route)
                }
            }
        }
    }

    // Обработка перехода в чат из Push-уведомления
    LaunchedEffect(isSessionReady, pendingChatId, pendingSenderUid) {
        if (isSessionReady && !pendingChatId.isNullOrBlank()) {
            val myUid = (authState as? AuthState.Verified)?.user?.uid ?: ""
            val otherUid = if (!pendingSenderUid.isNullOrBlank() && pendingSenderUid != pendingChatId) {
                pendingSenderUid
            } else {
                val cached = ChatDataCache.loadChat(context, pendingChatId)
                if (cached != null && cached.chatType() == ChatType.DIRECT) {
                    cached.otherParticipantId(myUid).takeIf { it.isNotBlank() } ?: pendingChatId
                } else {
                    pendingChatId
                }
            }
            navController.navigate(Screen.Chat.createRoute(pendingChatId, otherUid))
            onPendingChatOpened()
        }
    }

    // Start destination resolution
    val start = when {
        stealthManager.isEnabled() && !isStealthUnlocked -> Screen.Decoy.route
        showOnboarding                    -> Screen.Onboarding.route
        needsGoogleSignup                 -> Screen.GoogleSignup.route
        isTfaRequired                     -> Screen.Tfa.route
        // Вошедший сразу видит чаты; ворота 2FA переведут на экран кода, если он нужен
        authState is AuthState.Verified   -> Screen.ChatList.route
        authState is AuthState.Unverified -> Screen.VerifyEmail.route
        else                              -> Screen.Login.route
    }

    val vlTokens = VlTheme.tokens
    val glitchNav = vlTokens.glitchMotion
    val reduceMotion = vlTokens.reduceMotion
    val uiExperiment = org.visorlink.app.ui.theme.LocalUiExperiment2612.current
    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = start,
        contentAlignment = Alignment.TopStart,
        // Переходы учитывают reduceMotion, эксперимент (лёгкий переход без scaleOut — убирает лаги Haze),
        // терминальный стиль Forge и кривые Biolume/M3E
        enterTransition = {
            when {
                reduceMotion -> EnterTransition.None
                uiExperiment -> slideInHorizontally(
                    initialOffsetX = { fullWidth -> fullWidth / 10 },
                    animationSpec = tween(durationMillis = 200, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                ) + fadeIn(tween(durationMillis = 160))
                glitchNav -> fadeIn(TerminalMotion.tween(280)) + slideInHorizontally(TerminalMotion.tween(280)) { it / 10 }
                else -> slideInHorizontally(
                    initialOffsetX = { fullWidth -> fullWidth },
                    animationSpec = tween(durationMillis = VlDurations.D4, easing = VlCurves.Key)
                ) + fadeIn(tween(durationMillis = VlDurations.D2, easing = VlCurves.Standard))
            }
        },
        exitTransition = {
            when {
                reduceMotion -> ExitTransition.None
                uiExperiment -> fadeOut(tween(durationMillis = 140))
                glitchNav -> fadeOut(TerminalMotion.tween(180))
                else -> slideOutHorizontally(
                    targetOffsetX = { fullWidth -> -fullWidth / 4 },
                    animationSpec = tween(durationMillis = VlDurations.D4, easing = VlCurves.Key)
                ) + scaleOut(
                    targetScale = 0.95f,
                    animationSpec = tween(durationMillis = VlDurations.D4, easing = VlCurves.Standard)
                ) + fadeOut(tween(durationMillis = VlDurations.D3, easing = VlCurves.Exit))
            }
        },
        popEnterTransition = {
            when {
                reduceMotion -> EnterTransition.None
                uiExperiment -> fadeIn(tween(durationMillis = 160))
                glitchNav -> fadeIn(TerminalMotion.tween(280)) + slideInHorizontally(TerminalMotion.tween(280)) { -it / 10 }
                else -> slideInHorizontally(
                    initialOffsetX = { fullWidth -> -fullWidth / 4 },
                    animationSpec = tween(durationMillis = VlDurations.D4, easing = VlCurves.Key)
                ) + scaleIn(
                    initialScale = 0.95f,
                    animationSpec = tween(durationMillis = VlDurations.D4, easing = VlCurves.Standard)
                ) + fadeIn(tween(durationMillis = VlDurations.D2, easing = VlCurves.Standard))
            }
        },
        popExitTransition = {
            when {
                reduceMotion -> ExitTransition.None
                uiExperiment -> slideOutHorizontally(
                    targetOffsetX = { fullWidth -> fullWidth / 8 },
                    animationSpec = tween(durationMillis = 180, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                ) + fadeOut(tween(durationMillis = 140))
                glitchNav -> fadeOut(TerminalMotion.tween(180)) + slideOutHorizontally(TerminalMotion.tween(180)) { it / 10 }
                else -> slideOutHorizontally(
                    targetOffsetX = { fullWidth -> fullWidth },
                    animationSpec = tween(durationMillis = VlDurations.D4, easing = VlCurves.Key)
                ) + fadeOut(tween(durationMillis = VlDurations.D2, easing = VlCurves.Exit))
            }
        },
        predictivePopEnterTransition = {
            when {
                reduceMotion -> EnterTransition.None
                uiExperiment -> fadeIn(tween(durationMillis = 160))
                else -> slideInHorizontally(
                    initialOffsetX = { fullWidth -> -fullWidth / 4 },
                    animationSpec = tween(durationMillis = VlDurations.D4, easing = VlCurves.Key)
                ) + scaleIn(
                    initialScale = 0.95f,
                    animationSpec = tween(durationMillis = VlDurations.D4, easing = VlCurves.Standard)
                )
            }
        },
        predictivePopExitTransition = {
            when {
                reduceMotion -> ExitTransition.None
                uiExperiment -> slideOutHorizontally(
                    targetOffsetX = { fullWidth -> fullWidth / 6 },
                    animationSpec = tween(durationMillis = 180, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                ) + fadeOut(tween(durationMillis = 140))
                else -> slideOutHorizontally(
                    targetOffsetX = { fullWidth -> fullWidth },
                    animationSpec = tween(durationMillis = VlDurations.D4, easing = VlCurves.Key)
                )
            }
        }
    ) {

        // ── Decoy (Stealth Mode) ──────────────────────────────────────────────
        composable(Screen.Decoy.route) {
            DecoyHomeScreen(
                onUnlockSuccess = {
                    stealthManager.isUnlocked = true
                    isStealthUnlocked = true
                    // При изменении isStealthUnlocked на true сработает LaunchedEffect
                    // и перенаправит юзера на нужный экран в зависимости от authState
                }
            )
        }

        // ── Onboarding ───────────────────────────────────────────────────────
        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onFinish = {
                    // Reactive guard will handle navigation to ChatList/Login
                },
                authViewModel = authViewModel
            )
        }

        // ── Auth Subgraph ────────────────────────────────────────────────────
        authNavGraph(
            navController = navController,
            authViewModel = authViewModel
        )

        // ── Main app ──────────────────────────────────────────────────────────
        composable(Screen.ChatList.route) {
            MainScreen(
                onOpenChat = { chatId, otherUid ->
                    if (chatId.startsWith("saved_")) {
                        navController.navigate(Screen.SavedMessages.route)
                    } else {
                        navController.navigate(Screen.Chat.createRoute(chatId, otherUid))
                    }
                },
                onOpenTopicList = { chatId ->
                    navController.navigate(Screen.TopicList.createRoute(chatId))
                },
                onOpenSearch        = { navController.navigate(Screen.Search.createRoute(null)) },
                onOpenProfile       = { navController.navigate(Screen.Profile.route) },
                onOpenSettings      = { navController.navigate(Screen.Settings.route) },
                onCreateChat        = { navController.navigate(Screen.CreateChat.route) },
                onFindChannel       = { navController.navigate(Screen.Search.createRoute(null)) },
                onOpenNotifications = { navController.navigate(Screen.Notifications.route) },
                onOpenChannel       = { chatId ->
                    navController.navigate(Screen.Chat.createRoute(chatId, chatId))
                },
                onOpenComments      = { chatId, messageId ->
                    navController.navigate(Screen.Comments.createRoute(chatId, messageId))
                },
                onOpenImageViewer = { url, type ->
                    navController.navigate(Screen.ImageViewer.createRoute(url, type))
                },
                onAddDiaryEntry = {
                    navController.navigate(Screen.DiaryEntry.createRoute(null))
                },
                onEditDiaryEntry = { id ->
                    navController.navigate(Screen.DiaryEntry.createRoute(id))
                },
                // Профиль во вкладке навбара (enable_profile_navbar) — как у экрана Screen.Profile
                onLoggedOut = { authViewModel.logout() },
                onOpenStickers = { navController.navigate(Screen.Stickers.route) },
                onOpenSignal = { navController.navigate(Screen.Signal.route) },
                onOpenSignalSteps = { navController.navigate(Screen.SignalSteps.route) },
                onOpenFolders = { navController.navigate(Screen.ChatFolders.route) },
                onOpenCacheSettings = { navController.navigate(Screen.CacheSettings.route) },
                onOpenStorageManager = { navController.navigate(Screen.StorageManager.route) },
                onOpenSessions = { navController.navigate(Screen.Sessions.route) },
                onOpenBots = { navController.navigate(Screen.Bots.route) },
                onOpenStatus = { navController.navigate(Screen.Status.route) },
                onOpenCustomization = { navController.navigate(Screen.Customization.route) },
                onOpenIdCard = { navController.navigate(Screen.IdCardSettings.route) },
                onOpenAegisDebug = { navController.navigate(Screen.AegisDebug.route) },
                onOpenFlagFlipper = { navController.navigate(Screen.FlagFlipper.route) },
                onOpenAnimationTest = { navController.navigate(Screen.AnimationTest.route) },
                onNavigateToAppCheckDiagnostic = { navController.navigate(Screen.AppCheckDiagnostic.route) },
                onOpenPro = { navController.navigate(Screen.Pro.route) }
            )
        }

        composable(
            route = Screen.TopicList.route,
            arguments = listOf(
                navArgument("chatId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val chatId = backStackEntry.arguments?.getString("chatId") ?: return@composable
            TopicListScreen(
                chatId = chatId,
                onNavigateBack = { navController.popBackStack() },
                onOpenTopicChat = { cId, tId ->
                    navController.navigate(Screen.Chat.createRoute(cId, cId, tId))
                },
                onOpenTaskTracker = { cId, tId ->
                    navController.navigate(Screen.TaskTracker.createRoute(cId, tId))
                },
                onOpenSettings = { cId ->
                    navController.navigate(Screen.ChatSettings.createRoute(cId))
                }
            )
        }

        composable(
            route = Screen.TaskTracker.route,
            arguments = listOf(
                navArgument("chatId")  { type = NavType.StringType },
                navArgument("topicId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val chatId  = backStackEntry.arguments?.getString("chatId")  ?: return@composable
            val topicId = backStackEntry.arguments?.getString("topicId") ?: return@composable
            TaskTrackerScreen(
                chatId = chatId,
                topicId = topicId,
                onNavigateBack = { navController.popBackStack() },
                onOpenOtherProfile = { uid ->
                    navController.navigate(Screen.OtherProfile.createRoute(uid))
                },
                onOpenImageViewer = { url, type ->
                    navController.navigate(Screen.ImageViewer.createRoute(url, type))
                },
                onOpenChatSettings = { cId ->
                    navController.navigate(Screen.ChatSettings.createRoute(cId))
                }
            )
        }

        composable(
            route = Screen.Chat.route,
            arguments = listOf(
                navArgument("chatId")   { type = NavType.StringType },
                navArgument("otherUid") { type = NavType.StringType },
                navArgument("topicId")  {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val chatId   = backStackEntry.arguments?.getString("chatId")   ?: return@composable
            val otherUid = backStackEntry.arguments?.getString("otherUid") ?: return@composable
            val topicId  = backStackEntry.arguments?.getString("topicId")

            ChatScreen(
                chatId             = chatId,
                otherUid           = otherUid,
                topicId            = topicId,
                onNavigateBack     = { navController.popBackStack() },
                onOpenOtherProfile = { uid ->
                    navController.navigate(Screen.OtherProfile.createRoute(uid))
                },
                onOpenStickers     = { },
                onOpenChatSettings = { cId ->
                    navController.navigate(Screen.ChatSettings.createRoute(cId))
                },
                onOpenImageViewer  = { url, type ->
                    navController.navigate(Screen.ImageViewer.createRoute(url, type))
                },
                onMentionClick     = { usernameOrTag ->
                    navController.navigate(Screen.Search.createRoute(usernameOrTag))
                },
                onOpenComments     = { msgId ->
                    navController.navigate(Screen.Comments.createRoute(chatId, msgId))
                },
                onOpenTopicList = { cId ->
                    navController.navigate(Screen.TopicList.createRoute(cId)) {
                        popUpTo(Screen.Chat.route) { inclusive = true }
                    }
                },
                hapticEnabled = hapticEnabled
            )
        }

        composable(
            route = Screen.ImageViewer.route,
            arguments = listOf(
                navArgument("url") {
                    type = NavType.StringType
                    nullable = false
                },
                navArgument("type") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = "image"
                }
            ),
            enterTransition = {
                if (reduceMotion) EnterTransition.None
                else scaleIn(
                    initialScale = 0.90f,
                    animationSpec = tween(durationMillis = VlDurations.D3, easing = VlCurves.Key)
                ) + fadeIn(animationSpec = tween(durationMillis = VlDurations.D2, easing = VlCurves.Standard))
            },
            exitTransition = {
                if (reduceMotion) ExitTransition.None
                else scaleOut(
                    targetScale = 0.92f,
                    animationSpec = tween(durationMillis = VlDurations.D2, easing = VlCurves.Exit)
                ) + fadeOut(animationSpec = tween(durationMillis = VlDurations.D2))
            },
            popEnterTransition = {
                if (reduceMotion) EnterTransition.None
                else scaleIn(
                    initialScale = 0.92f,
                    animationSpec = tween(durationMillis = VlDurations.D3, easing = VlCurves.Key)
                ) + fadeIn(animationSpec = tween(durationMillis = VlDurations.D2))
            },
            popExitTransition = {
                if (reduceMotion) ExitTransition.None
                else scaleOut(
                    targetScale = 0.90f,
                    animationSpec = tween(durationMillis = VlDurations.D2, easing = VlCurves.Exit)
                ) + fadeOut(animationSpec = tween(durationMillis = VlDurations.D2))
            }
        ) { backStackEntry ->
            val url = backStackEntry.arguments?.getString("url") ?: return@composable
            val type = backStackEntry.arguments?.getString("type") ?: "image"
            ImageViewerScreen(
                url            = url,
                type           = type,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.Search.route,
            arguments = listOf(
                navArgument("query") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val initialQuery = backStackEntry.arguments?.getString("query")
            SearchScreen(
                initialQuery   = initialQuery,
                onNavigateBack = { navController.popBackStack() },
                onOpenChat     = { chatId, otherUid ->
                    navController.navigate(Screen.Chat.createRoute(chatId, otherUid)) {
                        popUpTo(Screen.Search.route) { inclusive = true }
                    }
                },
                onJoinedGroup  = { chatId ->
                    navController.navigate(Screen.Chat.createRoute(chatId, chatId)) {
                        popUpTo(Screen.Search.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Profile.route) {
            ProfileScreen(
                onNavigateBack = { navController.popBackStack() },
                // logout() → authState becomes NoSession → guard routes to Login
                onLoggedOut    = { authViewModel.logout() },
                onOpenStickers = { navController.navigate(Screen.Stickers.route) }
            )
        }

        composable(
            route = Screen.OtherProfile.route,
            arguments = listOf(navArgument("uid") { type = NavType.StringType })
        ) { backStack ->
            val uid = backStack.arguments?.getString("uid") ?: ""
            OtherProfileScreen(
                uid            = uid,
                onNavigateBack = { navController.popBackStack() },
                onOpenChat     = { chatId, otherUid ->
                    navController.navigate(Screen.Chat.createRoute(chatId, otherUid))
                }
            )
        }

        // ── Settings Subgraph ────────────────────────────────────────────────
        settingsNavGraph(
            navController = navController,
            themeViewModel = themeViewModel
        )

        // Diary route removed to prevent duplicate PIN entry since it's displayed in MainScreen

        composable(
            route = Screen.DiaryEntry.route,
            arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getString("id")
            val chatListEntry = remember(navController) {
                try { navController.getBackStackEntry(Screen.ChatList.route) } catch (_: Exception) { null }
            }
            val diaryVm: DiaryViewModel = if (chatListEntry != null) {
                koinViewModel(viewModelStoreOwner = chatListEntry)
            } else {
                koinViewModel()
            }
            
            DiaryEntryScreen(
                entryId = id,
                onNavigateBack = { navController.popBackStack() },
                viewModel = diaryVm
            )
        }

        composable(Screen.CreateChat.route) {
            org.visorlink.app.ui.screens.group.CreateChatScreen(
                onNavigateBack = { navController.popBackStack() },
                onCreated      = { chatId ->
                    navController.navigate(Screen.Chat.createRoute(chatId, chatId)) {
                        popUpTo(Screen.CreateChat.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Notifications.route) {
            org.visorlink.app.ui.screens.group.NotificationsScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenChat     = { chatId ->
                    navController.navigate(Screen.Chat.createRoute(chatId, chatId))
                }
            )
        }

        composable(
            route = Screen.ChatSettings.route,
            arguments = listOf(navArgument("chatId") { type = NavType.StringType })
        ) { backStackEntry ->
            val chatId = backStackEntry.arguments?.getString("chatId") ?: return@composable
            org.visorlink.app.ui.screens.group.ChatSettingsScreen(
                chatId         = chatId,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.Comments.route,
            arguments = listOf(
                navArgument("chatId")    { type = NavType.StringType },
                navArgument("messageId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val chatId    = backStackEntry.arguments?.getString("chatId")    ?: return@composable
            val messageId = backStackEntry.arguments?.getString("messageId") ?: return@composable

            val chatListEntry = remember(navController) {
                try { navController.getBackStackEntry(Screen.ChatList.route) } catch (_: Exception) { null }
            }
            val chatListVm: ChatListViewModel? = chatListEntry?.let { koinViewModel(viewModelStoreOwner = it) }
            val channel = chatListVm?.chats?.collectAsStateWithLifecycle()?.value?.firstOrNull { it.id == chatId }

            CommentsScreen(
                chatId            = chatId,
                messageId         = messageId,
                channel           = channel,
                onNavigateBack    = { navController.popBackStack() },
                onOpenImageViewer = { url, type ->
                    navController.navigate(Screen.ImageViewer.createRoute(url, type))
                },
                hapticEnabled = hapticEnabled
            )
        }

        composable(Screen.SavedMessages.route) {
            org.visorlink.app.ui.screens.saved.SavedMessagesScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(Screen.SavedMessagesSettings.route) }
            )
        }

        composable(Screen.SavedMessagesSettings.route) {
            org.visorlink.app.ui.screens.saved.SavedMessagesSettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }

    if (isSessionReady) {
        org.visorlink.app.ui.screens.signal.AchievementToastHost(
            onOpenSignal = {
                navController.navigate(Screen.Signal.route)
            }
        )
    }
}
}

/** Экраны до входа в приложение: на них ворота авторизации переводят дальше сами. */
private val GATE_ROUTES = setOf(
    Screen.Decoy.route, Screen.Onboarding.route, Screen.Login.route, Screen.Register.route,
    Screen.VerifyEmail.route, Screen.Tfa.route, Screen.SessionCheck.route, Screen.GoogleSignup.route,
)
