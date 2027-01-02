package org.visorlink.app.utils

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import org.visorlink.app.BuildConfig

/**
 * Singleton that checks whether the current client can obtain a valid
 * Firebase App Check token. A missing / rejected token means the build
 * is unofficial, modified, or running on an untrusted device.
 *
 * Policy:
 * 1. Pre-setup: attestation is performed before initial setup/onboarding.
 * 2. Normal launches: silent background check with forceRefresh = false
 *    (Firebase SDK reuses cached token, refreshes only if expired).
 * 3. Token refresh (forceRefresh = true): ONLY on app update (versionCode changed),
 *    explicit retry by user, or after logout.
 * 4. Warning dialog shown at most once per app version in normal flow.
 */
object AppCheckManager {

    private const val TAG = "AppCheck"
    private const val PREFS_NAME = "visorlink_appcheck"
    private const val KEY_INITIAL_ATTESTATION_DONE = "initial_attestation_done"
    private const val KEY_LAST_ATTESTED_VERSION = "last_attested_version"
    private const val KEY_WARNING_SHOWN_VERSION = "warning_shown_version"
    private const val KEY_VERIFIED_CLIENT_UID = "verified_client_uid"
    private const val KEY_VERIFIED_CLIENT_VERSION = "verified_client_version"
    private const val KEY_STRICT_CHECKED_VERSION = "strict_checked_version"
    private const val KEY_STRICT_CHECKED_SESSION = "strict_checked_session"

    private val integrityMutex = Mutex()
    @Volatile private var lastIntegrityCheckAtMs: Long = 0L
    @Volatile private var lastIntegrityCheckUid: String? = null
    private const val STARTUP_COALESCE_MS = 15_000L

    /**
     * Режим серверной проверки целостности:
     * - [STRICT] — все 3 слоя (Play Integrity API + Key Attestation + эвристики).
     *   Запускается только на первом запуске версии, при новом входе в аккаунт, обновлении или ручном ретрае.
     * - [LIGHT] — только дешёвый Hardware Key Attestation + эвристики + обычный кэшированный App Check
     *   (без запросов к Play Integrity API). Используется при обычных повторных запусках.
     */
    enum class IntegrityMode(val wireValue: String) {
        STRICT("strict"),
        LIGHT("light"),
    }

    sealed class State {
        /** Token obtained — client is legitimate. */
        object Valid : State()

        /** Token request failed — client is unofficial / modified. */
        data class Invalid(val reason: String) : State()

        /** In progress / checking. */
        object Checking : State()

        /** Not yet checked. */
        object Idle : State()
    }

    data class ServerIntegrityResult(
        val verified: Boolean,
        val mode: String = "strict",
        val sessionId: String? = null,
        val reasons: List<String> = emptyList(),
        val piAvailable: Boolean = false,
        val piSkipped: Boolean = false,
        val piDevice: List<String> = emptyList(),
        val piApp: String? = null,
        val kaPresent: Boolean = false,
        val kaLocked: Boolean? = null,
        val kaBoot: String? = null,
        val kaLevel: String? = null,
        val anomalies: List<String> = emptyList(),
    )

    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state.asStateFlow()

    private val _serverIntegrity = MutableStateFlow<ServerIntegrityResult?>(null)
    val serverIntegrity: StateFlow<ServerIntegrityResult?> = _serverIntegrity.asStateFlow()

    fun isInitialAttestationDone(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_INITIAL_ATTESTATION_DONE, false)
    }

    fun setInitialAttestationDone(context: Context, done: Boolean = true) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_INITIAL_ATTESTATION_DONE, done)
            .putInt(KEY_LAST_ATTESTED_VERSION, BuildConfig.VERSION_CODE)
            .apply()
    }

    fun isAppUpdated(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastVersion = prefs.getInt(KEY_LAST_ATTESTED_VERSION, -1)
        return lastVersion != -1 && lastVersion != BuildConfig.VERSION_CODE
    }

    fun shouldShowWarningForCurrentVersion(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val shownVersion = prefs.getInt(KEY_WARNING_SHOWN_VERSION, -1)
        return shownVersion != BuildConfig.VERSION_CODE
    }

    fun markWarningShownForCurrentVersion(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_WARNING_SHOWN_VERSION, BuildConfig.VERSION_CODE)
            .apply()
    }

    fun needsFirstLaunchStrictCheck(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return !isInitialAttestationDone(context)
            || isAppUpdated(context)
            || prefs.getInt(KEY_STRICT_CHECKED_VERSION, -1) != BuildConfig.VERSION_CODE
    }

    fun needsLoginStrictCheck(context: Context, uid: String, sessionId: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_STRICT_CHECKED_SESSION, null) != "$uid:$sessionId"
    }

    fun onLogout(context: Context) {
        _serverIntegrity.value = null
        lastIntegrityCheckAtMs = 0L
        lastIntegrityCheckUid = null
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_VERIFIED_CLIENT_UID)
            .remove(KEY_VERIFIED_CLIENT_VERSION)
            .remove(KEY_STRICT_CHECKED_SESSION)
            .apply()
    }

    /**
     * Request App Check token.
     * [forceRefresh] should only be true on app update, explicit retry, or after logout.
     * Normal launches use forceRefresh = false so Firebase App Check uses the cached token
     * and only talks to network if the token has expired.
     */
    suspend fun validate(context: Context? = null, forceRefresh: Boolean = false) {
        _state.value = State.Checking
        try {
            val result = Firebase.appCheck
                .getAppCheckToken(forceRefresh)
                .await()
            Log.d(TAG, "App Check token obtained (len=${result.token.length})")
            _state.value = State.Valid

            if (context != null) {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                prefs.edit()
                    .putInt(KEY_LAST_ATTESTED_VERSION, BuildConfig.VERSION_CODE)
                    .putInt(KEY_WARNING_SHOWN_VERSION, -1) // Сброс предупреждения при успехе
                    .apply()
            }
        } catch (e: Exception) {
            val msg = e.message ?: "Unknown App Check error"
            Log.e(TAG, "App Check failed: $msg", e)
            _state.value = State.Invalid(msg)
        }
    }

    /**
     * Серверная проверка целостности устройства:
     * - [IntegrityMode.STRICT]: все 3 слоя (Play Integrity API + Key Attestation + эвристики).
     *   Работает и до входа (первый запуск), и после входа (привязывая вердикт к сессии).
     * - [IntegrityMode.LIGHT]: дешёвый Hardware Key Attestation + эвристики без Play Integrity API.
     *
     * При провале (вне DEBUG) переводит локальный статус в Invalid, чтобы диагностика и play-блокировка
     * отражали реальный вердикт, даже если Firebase App Check пропустил кастом с PIF.
     */
    suspend fun runIntegrityCheck(
        context: Context,
        functions: FirebaseFunctions,
        mode: IntegrityMode,
        force: Boolean = false,
        onlyIfLoginStrictNeeded: Pair<String, String>? = null,
    ): ServerIntegrityResult? = integrityMutex.withLock {
        val currentUidNow = FirebaseAuth.getInstance().currentUser?.uid
        if (onlyIfLoginStrictNeeded != null) {
            val (uid, sid) = onlyIfLoginStrictNeeded
            if (!needsLoginStrictCheck(context, uid, sid)) {
                return@withLock _serverIntegrity.value
            }
        }
        // Схлопываем гонку старта (AppCheckViewModel + AuthStateListener), чтобы не слать 2 проверки подряд
        val cached = _serverIntegrity.value
        val nowMs = System.currentTimeMillis()
        if (!force && onlyIfLoginStrictNeeded == null && cached != null
            && lastIntegrityCheckUid == currentUidNow
            && (nowMs - lastIntegrityCheckAtMs) < STARTUP_COALESCE_MS
        ) {
            return@withLock cached
        }
        val effectiveMode = if (mode == IntegrityMode.STRICT && !force && onlyIfLoginStrictNeeded == null
            && !needsFirstLaunchStrictCheck(context)
        ) {
            IntegrityMode.LIGHT
        } else {
            mode
        }
        try {
            val chRes = functions.getHttpsCallable("issueIntegrityChallenge").call().await()
            val chData = chRes.data as? Map<*, *> ?: return@withLock null
            val challengeId = chData["challengeId"]?.toString().orEmpty()
            val nonce = chData["nonce"]?.toString().orEmpty()
            if (challengeId.isBlank() || nonce.isBlank()) return@withLock null

            val (piToken, attChain, signals) = coroutineScope {
                val piDef = if (effectiveMode == IntegrityMode.STRICT) {
                    async { DeviceIntegrityCollector.requestPlayIntegrityToken(context, nonce) }
                } else {
                    null
                }
                val kaDef = async { DeviceIntegrityCollector.collectKeyAttestationChain(nonce) }
                val sig = DeviceIntegrityCollector.collectDeviceSignals()
                Triple(piDef?.await(), kaDef.await(), sig)
            }

            val payload = hashMapOf<String, Any?>(
                "challengeId" to challengeId,
                "mode" to effectiveMode.wireValue,
                "playIntegrityToken" to piToken,
                "attestationChain" to attChain,
                "signals" to signals,
                "flavor" to BuildConfig.FLAVOR,
            )
            val res = functions.getHttpsCallable("verifyDeviceIntegrity").call(payload).await()
            val map = res.data as? Map<*, *> ?: return@withLock null
            val returnedSessionId = map["sessionId"]?.toString()?.takeIf { it.isNotBlank() }
            val result = ServerIntegrityResult(
                verified = map["verified"] == true,
                mode = map["mode"]?.toString() ?: effectiveMode.wireValue,
                sessionId = returnedSessionId,
                reasons = (map["reasons"] as? List<*>)?.mapNotNull { it?.toString() }.orEmpty(),
                piAvailable = map["piAvailable"] == true,
                piSkipped = map["piSkipped"] == true,
                piDevice = (map["piDevice"] as? List<*>)?.mapNotNull { it?.toString() }.orEmpty(),
                piApp = map["piApp"]?.toString(),
                kaPresent = map["kaPresent"] == true,
                kaLocked = map["kaLocked"] as? Boolean,
                kaBoot = map["kaBoot"]?.toString(),
                kaLevel = map["kaLevel"]?.toString(),
                anomalies = (map["anomalies"] as? List<*>)?.mapNotNull { it?.toString() }.orEmpty(),
            )
            _serverIntegrity.value = result
            lastIntegrityCheckAtMs = System.currentTimeMillis()
            lastIntegrityCheckUid = FirebaseAuth.getInstance().currentUser?.uid

            if (effectiveMode == IntegrityMode.STRICT) {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                    .putInt(KEY_STRICT_CHECKED_VERSION, BuildConfig.VERSION_CODE)
                val currentUid = FirebaseAuth.getInstance().currentUser?.uid
                if (!currentUid.isNullOrBlank() && !returnedSessionId.isNullOrBlank()) {
                    prefs.putString(KEY_STRICT_CHECKED_SESSION, "$currentUid:$returnedSessionId")
                }
                prefs.apply()
            }

            if (!result.verified && !BuildConfig.DEBUG) {
                _state.value = State.Invalid("integrity:${result.reasons.joinToString(",")}")
            }
            Log.i(TAG, "Server integrity [${result.mode}]: verified=${result.verified}, reasons=${result.reasons}")
            result
        } catch (e: Exception) {
            Log.w(TAG, "runIntegrityCheck(${effectiveMode.wireValue}) failed: ${e.message}")
            null
        }
    }

    /**
     * Жёсткая 3-слойная проверка один раз на новую сессию (при входе в аккаунт).
     * Если текущая пара `uid:sessionId` уже проходила strict-проверку, вызов сразу завершается.
     */
    suspend fun runLoginStrictCheckIfNeeded(
        context: Context,
        functions: FirebaseFunctions,
        uid: String,
        sessionId: String,
    ): ServerIntegrityResult? {
        if (!needsLoginStrictCheck(context, uid, sessionId)) return _serverIntegrity.value
        return runIntegrityCheck(
            context = context,
            functions = functions,
            mode = IntegrityMode.STRICT,
            onlyIfLoginStrictNeeded = uid to sessionId,
        )
    }

    /**
     * Проверка клиента через Cloud Functions `verifyOfficialClient` (только для авторизованных пользователей).
     * Вызывается последовательно после успешного подтверждения App Check.
     */
    suspend fun verifyOfficialClientIfNeeded(context: Context, functions: FirebaseFunctions) {
        val user = FirebaseAuth.getInstance().currentUser ?: return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val verifiedUid = prefs.getString(KEY_VERIFIED_CLIENT_UID, null)
        val verifiedVersion = prefs.getInt(KEY_VERIFIED_CLIENT_VERSION, -1)

        if (verifiedUid == user.uid && verifiedVersion == BuildConfig.VERSION_CODE) {
            // Уже верифицирован для текущего пользователя и текущей версии
            return
        }

        try {
            Log.d(TAG, "Calling verifyOfficialClient Cloud Function...")
            functions.getHttpsCallable("verifyOfficialClient")
                .call()
                .await()
            Log.d(TAG, "verifyOfficialClient succeeded")
            prefs.edit()
                .putString(KEY_VERIFIED_CLIENT_UID, user.uid)
                .putInt(KEY_VERIFIED_CLIENT_VERSION, BuildConfig.VERSION_CODE)
                .apply()
        } catch (e: Exception) {
            Log.w(TAG, "verifyOfficialClient failed: ${e.message}")
        }
    }

    /**
     * Получить или сгенерировать фиксированный Debug Secret для Firebase App Check.
     * Сохраняется в стандартном файле SharedPreferences Firebase Debug Provider.
     * Только debug-сборки: секрет не должен попадать в release-процесс/бинарник.
     */
    fun getOrCreateDebugSecret(context: Context): String {
        if (!BuildConfig.DEBUG) {
            Log.w(TAG, "getOrCreateDebugSecret called outside DEBUG build — ignored")
            return ""
        }
        val fixedSecret = "5fe72dba-b295-4e3d-b164-4883567fd9f4"
        try {
            val app = com.google.firebase.FirebaseApp.getInstance()
            val persistenceKey = app.persistenceKey
            context.getSharedPreferences(
                "com.google.firebase.appcheck.debug.store.$persistenceKey",
                Context.MODE_PRIVATE
            ).edit()
                .putString("com.google.firebase.appcheck.debug.DEBUG_SECRET", fixedSecret)
                .apply()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to write debug secret using persistenceKey: ${e.message}")
        }

        try {
            val prefsDir = java.io.File(context.applicationInfo.dataDir, "shared_prefs")
            if (prefsDir.exists() && prefsDir.isDirectory) {
                prefsDir.listFiles()?.forEach { file ->
                    if (file.name.startsWith("com.google.firebase.appcheck.debug")) {
                        val nameWithoutXml = file.name.removeSuffix(".xml")
                        context.getSharedPreferences(nameWithoutXml, Context.MODE_PRIVATE)
                            .edit()
                            .putString("com.google.firebase.appcheck.debug.DEBUG_SECRET", fixedSecret)
                            .apply()
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to scan debug preferences: ${e.message}")
        }

        val prefNames = listOf(
            "com.google.firebase.appcheck.debug.DebugAppCheckProvider",
            "com.google.firebase.appcheck.debug.DebugAppCheckProvider_[DEFAULT]",
            "com.google.firebase.appcheck.debug.DebugAppCheckProvider_org.visorlink.app",
            "com.google.firebase.appcheck.debug.DebugAppCheckProvider_18511020064"
        )
        for (name in prefNames) {
            context.getSharedPreferences(name, Context.MODE_PRIVATE)
                .edit()
                .putString("com.google.firebase.appcheck.debug.DEBUG_SECRET", fixedSecret)
                .apply()
        }
        return fixedSecret
    }
}
