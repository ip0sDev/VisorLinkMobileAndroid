package org.visorlink.app

import android.app.Application
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import org.visorlink.app.di.appModule
import org.visorlink.app.utils.ActiveChatTracker
import org.visorlink.app.utils.NotificationHelper
import org.visorlink.app.utils.OutboxManager
import org.visorlink.app.utils.PresenceManager
import org.visorlink.app.data.repository.FlagsRepository
import org.visorlink.app.data.repository.UserRepository
import org.visorlink.app.utils.DiaryReminderManager
import org.visorlink.app.utils.CacheManager
import org.visorlink.app.utils.AppImageLoader
import io.sentry.android.core.SentryAndroid
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.functions.functions
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.component.KoinComponent
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

class VisorLinkApp : Application(), ImageLoaderFactory {

    private var presenceManager: PresenceManager? = null
    private var profileSyncJob: kotlinx.coroutines.Job? = null

    override fun newImageLoader(): ImageLoader {
        return AppImageLoader.get(this)
    }

    override fun onCreate() {
        super.onCreate()
        
        SentryAndroid.init(this) { options ->
            // Performance monitoring (10% samples in production to prevent overhead)
            options.tracesSampleRate = 0.1
            // User feedback
            options.isEnableUserInteractionTracing = false
            // Profile sessions - disabled to eliminate thread profiling lag in release builds
            options.profilesSampleRate = 0.0
        }

        NotificationHelper.createChannels(this)
        org.visorlink.app.utils.DiagnosticLogBuffer.install(this)

        // Разовая зачистка удалённой фичи Яндекс-релея (TODO §14.2): в этих префах у старых
        // версий лежал OAuth-токен Диска в открытом виде
        try {
            getSharedPreferences("visorlink_yandex_relay", MODE_PRIVATE).edit().clear().apply()
        } catch (_: Exception) {}

                startKoin {
            androidContext(this@VisorLinkApp)
            modules(appModule)
        }

        // ─── Разовая полная зачистка устаревшего/разросшегося кэша при переходе на v1.5.0 ───
        try {
            val updatePrefs = getSharedPreferences("visorlink_settings", MODE_PRIVATE)
            if (!updatePrefs.getBoolean("cache_purged_v150", false)) {
                val cacheManager: CacheManager = GlobalContext.get().get()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        cacheManager.clearAll()
                        updatePrefs.edit().putBoolean("cache_purged_v150", true).apply()
                        Log.i("VisorLinkApp", "All legacy app caches purged successfully for v1.5.0")
                    } catch (e: Exception) {
                        Log.w("VisorLinkApp", "Failed to clear legacy cache", e)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("VisorLinkApp", "Cache purge check error", e)
        }

        // ─── Firebase App Check — ОБЯЗАТЕЛЬНО до любых Firestore-запросов ───
        try {
            if (BuildConfig.DEBUG) {
                try {
                    org.visorlink.app.utils.AppCheckManager.getOrCreateDebugSecret(this)
                    val factoryClass = Class.forName("com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory")
                    val getInstance = factoryClass.getMethod("getInstance")
                    val factory = getInstance.invoke(null)
                    Firebase.appCheck.installAppCheckProviderFactory(
                        factory as com.google.firebase.appcheck.AppCheckProviderFactory
                    )
                    Log.i("VisorLinkApp", "AppCheck initialized with DebugAppCheckProviderFactory")
                } catch (e: Exception) {
                    Log.w("VisorLinkApp", "DebugAppCheckProviderFactory failed, fallback to PlayIntegrity", e)
                    Firebase.appCheck.installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
                }
            } else {
                Firebase.appCheck.installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
            }
        } catch (e: Exception) {
            Log.e("VisorLinkApp", "Failed to init AppCheck", e)
        }

        // Initialize ImageLoader immediately on Main thread with default/fast config
        val cacheManager: CacheManager = GlobalContext.get().get()
        AppImageLoader.init(this, cacheManager.loadConfig())

        // OutboxManager — инициализируем сразу, чтобы был готов к отправке сообщений
        try {
            GlobalContext.get().get<OutboxManager>()
        } catch (_: Exception) {}

        // ─── Некритичные инициализации в фоне ────────────────
        val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        appScope.launch {
            // 1. In-App Updates (активен только в standalone-сборках)
            try {
                org.visorlink.app.utils.UpdateManager.init(this@VisorLinkApp)
            } catch (e: Exception) {
                Log.e("VisorLinkApp", "Failed to init UpdateManager", e)
            }

            // 2. Очистка кэша
            try {
                cacheManager.evictIfNeeded()
            } catch (_: Exception) {}

            // 3. Feature Flags
            try {
                GlobalContext.get().get<FlagsRepository>().fetchFlags()
            } catch (e: Exception) {
                Log.e("VisorLinkApp", "Failed to fetch flags", e)
            }

            // 3.1 Шагомер: воркер переживает перезагрузку сам; KEEP — идемпотентно.
            // Согласие локальное (StepPrefs.enabled), флаг сервера проверяет сэмплер.
            try {
                val stepPrefs: org.visorlink.app.data.activity.StepPrefs = GlobalContext.get().get()
                if (stepPrefs.enabled) {
                    org.visorlink.app.data.activity.StepReportWorker.ensureScheduled(this@VisorLinkApp)
                }
            } catch (_: Exception) {}
        }

        // ─── Diary Reminders Observer ───
        MainScope().launch {
            try {
                val userRepository: UserRepository = GlobalContext.get().get()
                val reminderManager: DiaryReminderManager = GlobalContext.get().get()
                userRepository.currentUserFlow().collect { profile ->
                    if (profile?.diaryEnabled == true && profile.diaryRemindersEnabled) {
                        reminderManager.scheduleReminder(profile.diaryReminderTime)
                    } else {
                        reminderManager.cancelReminder()
                    }
                }
            } catch (e: Exception) {
                Log.e("VisorLinkApp", "Diary reminder observer failed", e)
            }
        }

        // Регистрируем наблюдатель за жизненным циклом (свернуто/развернуто)
        // через анонимный объект, чтобы не было конфликтов с методами Application
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                ActiveChatTracker.isAppInForeground = true
                // Конфиг флагов — раз в 10 минут, пока приложение на экране
                runCatching { GlobalContext.get().get<FlagsRepository>().startAutoRefresh(owner.lifecycleScope) }
                // Точечный сэмпл шагов при возврате в приложение (троттлинг 5 мин внутри StepSampler)
                if (FirebaseAuth.getInstance().currentUser != null) {
                    owner.lifecycleScope.launch {
                        runCatching { GlobalContext.get().get<org.visorlink.app.data.activity.StepSampler>().sampleIfStale() }
                    }
                }
            }

            override fun onStop(owner: LifecycleOwner) {
                ActiveChatTracker.isAppInForeground = false
                runCatching { GlobalContext.get().get<FlagsRepository>().stopAutoRefresh() }
            }
        })

        // Сессию завершили с другого устройства: чистим локальные признаки, показываем причину и выходим
        MainScope().launch {
            val sessions = GlobalContext.get().get<org.visorlink.app.data.repository.SessionRepository>()
            sessions.revoked.collect { revoked ->
                if (!revoked) return@collect
                sessions.consumeRevoked()
                if (FirebaseAuth.getInstance().currentUser == null) return@collect
                try { GlobalContext.get().get<org.visorlink.app.utils.TfaManager>().clearCache() } catch (_: Exception) {}
                android.widget.Toast.makeText(this@VisorLinkApp, "Сеанс завершён на другом устройстве", android.widget.Toast.LENGTH_LONG).show()
                sessions.stopWatching()
                FirebaseAuth.getInstance().signOut()
            }
        }

        // Автоматически управляем presence и FCM-токеном при смене auth state
        FirebaseAuth.getInstance().addAuthStateListener { auth ->
            val uid = auth.currentUser?.uid
            if (uid != null) {
                if (presenceManager?.uid != uid) {
                    presenceManager?.detach()
                    presenceManager = PresenceManager(uid).also {
                        it.attach(ProcessLifecycleOwner.get().lifecycle)
                    }
                }
                if (auth.currentUser?.isEmailVerified == true) {
                    runCatching { GlobalContext.get().get<org.visorlink.app.data.repository.BlockRepository>().start(uid) }
                    val sessions = GlobalContext.get().get<org.visorlink.app.data.repository.SessionRepository>()
                    sessions.watchRevocation(uid)
                    MainScope().launch {
                        try {
                            sessions.ensureRegistered()
                            val sessionId = sessions.currentSessionId()
                            val functions = GlobalContext.getOrNull()?.get<com.google.firebase.functions.FirebaseFunctions>()
                            if (sessionId != null && functions != null) {
                                // При новом входе (новая сессия) прогоняем жёсткую 3-слойную проверку;
                                // при повторных запусках с той же сессией вызов сразу пропускается.
                                org.visorlink.app.utils.AppCheckManager.runLoginStrictCheckIfNeeded(
                                    context = this@VisorLinkApp,
                                    functions = functions,
                                    uid = uid,
                                    sessionId = sessionId,
                                )
                            }
                        } catch (e: Exception) {
                            Log.w("VisorLinkApp", "ensureRegistered failed: ${e.message}")
                        }
                    }
                }
                MainScope().launch {
                    try {
                        GlobalContext.get().get<org.visorlink.app.utils.FcmManager>().syncTokenAfter2FA()
                    } catch (e: Exception) {
                        Log.e("VisorLinkApp", "FCM token sync failed on auth state change", e)
                    }
                }
                profileSyncJob?.cancel()
                profileSyncJob = MainScope().launch {
                    val userRepo = GlobalContext.getOrNull()?.get<UserRepository>() ?: return@launch
                    userRepo.userProfileFlow(uid).collect { profile ->
                        if (profile != null) {
                            presenceManager?.setHidden(profile.hidesOnline)
                            userRepo.syncTimeZone(uid, profile.timeZone)
                        }
                    }
                }
            } else {
                profileSyncJob?.cancel()
                profileSyncJob = null
                GlobalContext.getOrNull()?.get<org.visorlink.app.data.repository.SessionRepository>()?.stopWatching()
                GlobalContext.getOrNull()?.get<org.visorlink.app.data.repository.BlockRepository>()?.stop()
                runCatching { org.visorlink.app.data.activity.StepReportWorker.cancel(this@VisorLinkApp) }
                runCatching { GlobalContext.getOrNull()?.get<org.visorlink.app.data.activity.StepPrefs>()?.clearAll() }
                presenceManager?.detach()
                presenceManager = null
                try { org.visorlink.app.utils.AppCheckManager.onLogout(this@VisorLinkApp) } catch (_: Exception) {}
            }
        }
    }
}