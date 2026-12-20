package org.visorlink.app.data.repository

import android.content.Context
import android.util.Log
import org.visorlink.app.data.model.ChangelogEntry
import org.visorlink.app.data.model.LegalContacts
import org.visorlink.app.data.model.LegalContainer
import org.visorlink.app.data.model.LegalDocument
import org.visorlink.app.data.model.LegalMeta
import org.visorlink.app.data.model.LegalSection
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import org.visorlink.app.utils.SecurePrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.visorlink.app.data.repository.FlagsRepository
import org.json.JSONArray
import org.json.JSONObject

class LegalRepository(
    private val firestore: FirebaseFirestore,
    private val context: Context,
    private val flagsRepository: FlagsRepository? = null
) {
    companion object {
        private const val TAG = "LegalRepository"
        const val DEFAULT_FALLBACK_VERSION = "1.5.0"
        private const val TOS_ASSET = "legal_tos.json"
        private const val PRIVACY_ASSET = "legal_privacy_policy.json"
        private const val PERSONAL_DATA_ASSET = "legal_personal_data_policy.json"
        private const val CHILD_SAFETY_ASSET = "legal_child_safety.json"
    }

    private fun isEnglish(): Boolean = runCatching {
        context.resources.configuration.locales.get(0)?.language == "en"
    }.getOrDefault(false)

    /**
     * Текст оператора для маркера `{{OPERATOR}}`: `internal/legal_operator` читается при каждой
     * загрузке документа (не живёт дольше самих документов). Нет документа или ошибка — фолбэк без имени.
     */
    private suspend fun operatorText(): String {
        val data = try {
            val snap = firestore.collection("internal").document("legal_operator").get().await()
            if (snap.exists()) snap.data else null
        } catch (e: Exception) {
            Log.w(TAG, "legal_operator unavailable, using fallback: ${e.message}")
            null
        }
        return LegalOperator.format(data, isEnglish())
    }

    /**
     * Получение актуальной версии ToS (асинхронно).
     * Пытается прочитать из Firestore, при ошибке/оффлайне берет из встроенного asset-файла.
     */
    suspend fun getLatestVersion(): String = withContext(Dispatchers.IO) {
        try {
            // Путь /internal/legal_tos/tos (подколлекция tos -> документ tos)
            val subSnap = firestore.collection("internal")
                .document("legal_tos")
                .collection("tos")
                .document("tos")
                .get()
                .await()

            if (subSnap.exists()) {
                val v = subSnap.getString("version")
                if (!v.isNullOrBlank()) return@withContext v
            }

            // Фоллбэк: проверка документа /internal/legal_tos
            val parentSnap = firestore.collection("internal")
                .document("legal_tos")
                .get()
                .await()

            if (parentSnap.exists()) {
                val v = parentSnap.getString("version")
                if (!v.isNullOrBlank()) return@withContext v
            }

            loadBundledVersion()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to get latest version from Firestore, using bundled fallback: ${e.message}")
            loadBundledVersion()
        }
    }

    /**
     * Реактивный поток отслеживания актуальной версии ToS на лету через snapshot-слушатель.
     */
    fun observeLatestVersion(): Flow<String> = callbackFlow {
        val bundled = loadBundledVersion()
        trySend(bundled)

        val docRef = firestore.collection("internal")
            .document("legal_tos")
            .collection("tos")
            .document("tos")

        val listenerRegistration = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "Error in legal version snapshot listener: ${error.message}")
                trySend(bundled)
                return@addSnapshotListener
            }

            val version = snapshot?.getString("version")
            if (!version.isNullOrBlank()) {
                trySend(version)
            } else {
                trySend(bundled)
            }
        }

        awaitClose { listenerRegistration.remove() }
    }.flowOn(Dispatchers.IO)

    /**
     * Загрузка полного документа Условий использования (ToS).
     */
    suspend fun getTosDocument(): LegalDocument = withContext(Dispatchers.IO) {

        try {
            val subSnap = firestore.collection("internal")
                .document("legal_tos")
                .collection("tos")
                .document("tos")
                .get()
                .await()

            if (subSnap.exists() && subSnap.data != null) {
                val json = LegalOperator.apply(JSONObject(subSnap.data!!), operatorText())
                val container = parseLegalContainer(json)
                if (container.tos != null) return@withContext container.tos
            }

            val parentSnap = firestore.collection("internal")
                .document("legal_tos")
                .get()
                .await()

            if (parentSnap.exists() && parentSnap.data != null) {
                val json = LegalOperator.apply(JSONObject(parentSnap.data!!), operatorText())
                val container = parseLegalContainer(json)
                if (container.tos != null) return@withContext container.tos
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch remote ToS document from server", e)
            throw IllegalStateException("Не удалось загрузить актуальные условия сервиса (ToS) с сервера: ${e.message}", e)
        }

        throw IllegalStateException("Документ ToS не найден на сервере")
    }

    /**
     * Загрузка полного документа Политики конфиденциальности строго с сервера.
     */
    suspend fun getPrivacyPolicyDocument(): LegalDocument = withContext(Dispatchers.IO) {
        try {
            val ppSnap = firestore.collection("internal")
                .document("legal_privacy_policy")
                .get()
                .await()

            if (ppSnap.exists() && ppSnap.data != null) {
                val json = LegalOperator.apply(JSONObject(ppSnap.data!!), operatorText())
                val container = parseLegalContainer(json)
                if (container.privacyPolicy != null) return@withContext container.privacyPolicy!!
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch remote Privacy Policy from server", e)
            throw IllegalStateException("Не удалось загрузить актуальную политику конфиденциальности с сервера: ${e.message}", e)
        }

        throw IllegalStateException("Документ Privacy Policy не найден на сервере")
    }

    /**
     * Загрузка Политики обработки персональных данных (с безопасным фолбэком на встроенный JSON).
     */
    suspend fun getPersonalDataPolicyDocument(): LegalDocument = withContext(Dispatchers.IO) {
        try {
            val pdSnap = firestore.collection("internal")
                .document("legal_personal_data_policy")
                .get()
                .await()

            if (pdSnap.exists() && pdSnap.data != null) {
                val json = LegalOperator.apply(JSONObject(pdSnap.data!!), operatorText())
                val container = parseLegalContainer(json)
                if (container.personalDataPolicy != null) return@withContext container.personalDataPolicy!!
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch remote Personal Data Policy, using bundled fallback: ${e.message}")
        }

        loadBundledPersonalDataDocument()
    }

    /**
     * Загрузка Стандартов безопасности детей (CSAE) (с безопасным фолбэком на встроенный JSON).
     */
    suspend fun getChildSafetyDocument(): LegalDocument = withContext(Dispatchers.IO) {
        try {
            val csSnap = firestore.collection("internal")
                .document("legal_child_safety")
                .get()
                .await()

            if (csSnap.exists() && csSnap.data != null) {
                val json = LegalOperator.apply(JSONObject(csSnap.data!!), operatorText())
                val container = parseLegalContainer(json)
                if (container.childSafety != null) return@withContext container.childSafety!!
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch remote Child Safety Policy, using bundled fallback: ${e.message}")
        }

        loadBundledChildSafetyDocument()
    }

    /**
     * Запись подтверждения согласия в профиль пользователя /users/{userId} и аудит через Cloud Function.
     */
    suspend fun recordConsent(userId: String, version: String): Unit = withContext(Dispatchers.IO) {
        val timestamp = System.currentTimeMillis()

        // 1. Вызов Callable Cloud Function recordUserLegalConsent для серверного аудита (IP, UA, timestamp)
        try {
            val params = hashMapOf(
                "version" to version,
                "agreeTos" to true,
                "agreePrivacy" to true,
                "agreePersonalData" to true,
                "agreeCrossBorder" to true,
                "agreeAge16" to true,
                "userAgent" to "VisorLink Android/${org.visorlink.app.BuildConfig.VERSION_NAME} (SDK ${android.os.Build.VERSION.SDK_INT}; ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL})",
                "clientTimestamp" to timestamp
            )
            com.google.firebase.functions.FirebaseFunctions.getInstance("europe-west1")
                .getHttpsCallable("recordUserLegalConsent")
                .call(params)
                .await()
            Log.i(TAG, "Cloud Function recordUserLegalConsent succeeded for version $version")
        } catch (e: Exception) {
            Log.w(TAG, "Cloud Function recordUserLegalConsent not available or failed: ${e.message}")
        }

        // 2. Локальная фиксация в SecurePrefs (TODO §14.5 — замена deprecated EncryptedSharedPreferences)
        try {
            val securePrefs = SecurePrefs(context, "legal").apply {
                migrateKeysFrom(
                    listOf(SecurePrefs.LegacyFile("legal_secure_prefs", encrypted = true)),
                    keys = listOf(
                        "accepted_version", "accepted_at", "agree_tos", "agree_privacy",
                        "agree_personal_data", "agree_cross_border", "agree_age16"
                    )
                )
            }
            securePrefs.putString("accepted_version", version)
            securePrefs.putLong("accepted_at", timestamp)
            securePrefs.putBoolean("agree_tos", true)
            securePrefs.putBoolean("agree_privacy", true)
            securePrefs.putBoolean("agree_personal_data", true)
            securePrefs.putBoolean("agree_cross_border", true)
            securePrefs.putBoolean("agree_age16", true)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to save consent into SecurePrefs: ${e.message}")
        }

        // 3. Обновление профиля пользователя в Firestore
        firestore.collection("users").document(userId).update(
            mapOf(
                "acceptedAt" to FieldValue.serverTimestamp(),
                "acceptedVersion" to version
            )
        ).await()
        Log.i(TAG, "Consent recorded for user $userId (version: $version)")
    }

    fun loadBundledVersion(): String {
        return try {
            val jsonStr = context.assets.open(TOS_ASSET).bufferedReader().use { it.readText() }
            val json = JSONObject(jsonStr)
            json.optString("version", DEFAULT_FALLBACK_VERSION)
        } catch (e: Exception) {
            DEFAULT_FALLBACK_VERSION
        }
    }

    fun loadBundledTosDocument(): LegalDocument {
        return try {
            val jsonStr = context.assets.open(TOS_ASSET).bufferedReader().use { it.readText() }
            val json = LegalOperator.apply(JSONObject(jsonStr), LegalOperator.format(null, isEnglish()))
            val container = parseLegalContainer(json)
            container.tos ?: LegalDocument(id = "terms_of_service", title = "Правила сервиса", version = DEFAULT_FALLBACK_VERSION)
        } catch (e: Exception) {
            LegalDocument(id = "terms_of_service", title = "Правила сервиса", version = DEFAULT_FALLBACK_VERSION)
        }
    }

    fun loadBundledPrivacyDocument(): LegalDocument {
        return try {
            val jsonStr = context.assets.open(PRIVACY_ASSET).bufferedReader().use { it.readText() }
            val json = LegalOperator.apply(JSONObject(jsonStr), LegalOperator.format(null, isEnglish()))
            val container = parseLegalContainer(json)
            container.privacyPolicy ?: LegalDocument(id = "privacy_policy", title = "Политика конфиденциальности", version = DEFAULT_FALLBACK_VERSION)
        } catch (e: Exception) {
            LegalDocument(id = "privacy_policy", title = "Политика конфиденциальности", version = DEFAULT_FALLBACK_VERSION)
        }
    }

    fun loadBundledPersonalDataDocument(): LegalDocument {
        return try {
            val jsonStr = context.assets.open(PERSONAL_DATA_ASSET).bufferedReader().use { it.readText() }
            val json = LegalOperator.apply(JSONObject(jsonStr), LegalOperator.format(null, isEnglish()))
            val container = parseLegalContainer(json)
            container.personalDataPolicy ?: LegalDocument(id = "personal_data_policy", title = "Защита данных", version = DEFAULT_FALLBACK_VERSION)
        } catch (e: Exception) {
            LegalDocument(id = "personal_data_policy", title = "Защита данных", version = DEFAULT_FALLBACK_VERSION)
        }
    }

    fun loadBundledChildSafetyDocument(): LegalDocument {
        return try {
            val jsonStr = context.assets.open(CHILD_SAFETY_ASSET).bufferedReader().use { it.readText() }
            val json = LegalOperator.apply(JSONObject(jsonStr), LegalOperator.format(null, isEnglish()))
            val container = parseLegalContainer(json)
            container.childSafety ?: LegalDocument(id = "child_safety", title = "Безопасность детей (CSAE)", version = DEFAULT_FALLBACK_VERSION)
        } catch (e: Exception) {
            LegalDocument(id = "child_safety", title = "Безопасность детей (CSAE)", version = DEFAULT_FALLBACK_VERSION)
        }
    }

    private fun parseLegalContainer(json: JSONObject): LegalContainer {
        val version = json.optString("version", DEFAULT_FALLBACK_VERSION)
        val versionCode = json.optInt("versionCode", 1)
        val lastUpdated = json.optNullableString("lastUpdated")
        val updatedAt = json.optNullableString("updatedAt")

        val changelog = mutableListOf<ChangelogEntry>()
        val clArray = json.optJSONArray("changelog")
        if (clArray != null) {
            for (i in 0 until clArray.length()) {
                val entryObj = clArray.optJSONObject(i) ?: continue
                val chList = mutableListOf<String>()
                val chArr = entryObj.optJSONArray("changes")
                if (chArr != null) {
                    for (j in 0 until chArr.length()) {
                        chList.add(chArr.optString(j))
                    }
                }
                changelog.add(
                    ChangelogEntry(
                        version = entryObj.optString("version"),
                        versionCode = entryObj.optInt("versionCode"),
                        date = entryObj.optString("date"),
                        changes = chList
                    )
                )
            }
        }

        var meta: LegalMeta? = null
        val metaObj = json.optJSONObject("meta")
        if (metaObj != null) {
            var contacts: LegalContacts? = null
            val cObj = metaObj.optJSONObject("contacts")
            if (cObj != null) {
                contacts = LegalContacts(
                    supportEmail = cObj.optString("supportEmail", "support@visorlink.org"),
                    privacyEmail = cObj.optNullableString("privacyEmail"),
                    legalEmail = cObj.optString("legalEmail", "legal@visorlink.org"),
                    abuseEmail = cObj.optNullableString("abuseEmail")
                )
            }
            meta = LegalMeta(
                version = metaObj.optString("version", version),
                versionCode = metaObj.optInt("versionCode", versionCode),
                effectiveDate = metaObj.optNullableString("effectiveDate"),
                updatedAt = metaObj.optNullableString("updatedAt"),
                serviceName = metaObj.optString("serviceName", "VisorLink"),
                serviceUrl = metaObj.optString("serviceUrl", "visorlink.org"),
                operator = metaObj.optNullableString("operator"),
                contacts = contacts
            )
        }

        val tosObj = json.optJSONObject("tos")
        val tosDoc = if (tosObj != null) parseLegalDocument(tosObj) else null

        val ppObj = json.optJSONObject("privacy_policy") ?: json.optJSONObject("privacyPolicy")
        val ppDoc = if (ppObj != null) parseLegalDocument(ppObj) else null

        val pdObj = json.optJSONObject("personal_data_policy") ?: json.optJSONObject("personalDataPolicy")
        val pdDoc = if (pdObj != null) parseLegalDocument(pdObj) else null

        val csObj = json.optJSONObject("child_safety") ?: json.optJSONObject("childSafety")
        val csDoc = if (csObj != null) parseLegalDocument(csObj) else null

        return LegalContainer(
            version = version,
            versionCode = versionCode,
            lastUpdated = lastUpdated,
            updatedAt = updatedAt,
            changelog = changelog,
            meta = meta,
            tos = tosDoc,
            privacyPolicy = ppDoc,
            personalDataPolicy = pdDoc,
            childSafety = csDoc
        )
    }

    private fun parseLegalDocument(json: JSONObject): LegalDocument {
        val sections = mutableListOf<LegalSection>()
        val secArray = json.optJSONArray("sections")
        if (secArray != null) {
            for (i in 0 until secArray.length()) {
                val secObj = secArray.optJSONObject(i) ?: continue
                val keyPoints = mutableListOf<String>()
                val kpArray = secObj.optJSONArray("keyPoints")
                if (kpArray != null) {
                    for (k in 0 until kpArray.length()) {
                        keyPoints.add(kpArray.optString(k))
                    }
                }
                sections.add(
                    LegalSection(
                        id = secObj.optString("id"),
                        number = secObj.optString("number").ifBlank { secObj.optString("num") },
                        title = secObj.optString("title"),
                        badge = secObj.optNullableString("badge"),
                        keyPoints = keyPoints,
                        content = secObj.optString("content")
                    )
                )
            }
        }

        return LegalDocument(
            id = json.optString("id"),
            title = json.optString("title"),
            subtitle = json.optNullableString("subtitle"),
            version = json.optNullableString("version"),
            versionCode = if (json.has("versionCode")) json.optInt("versionCode") else null,
            lastUpdated = json.optNullableString("lastUpdated"),
            introHtml = json.optNullableString("introHtml"),
            sections = sections
        )
    }

    private fun JSONObject.optNullableString(key: String): String? {
        return if (has(key) && !isNull(key)) optString(key).takeIf { it.isNotBlank() } else null
    }

    fun compareSemVer(v1: String, v2: String): Int {
        val s1 = v1.trim().removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        val s2 = v2.trim().removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(s1.size, s2.size)
        for (i in 0 until maxLen) {
            val part1 = s1.getOrElse(i) { 0 }
            val part2 = s2.getOrElse(i) { 0 }
            if (part1 != part2) {
                return part1.compareTo(part2)
            }
        }
        return 0
    }

    fun isConsentRequired(remoteVersion: String, acceptedVersion: String?): Boolean {
        if (acceptedVersion.isNullOrBlank()) return true
        return compareSemVer(remoteVersion, acceptedVersion) > 0
    }
}

