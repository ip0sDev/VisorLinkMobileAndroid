package org.visorlink.app.data.model.flags

import com.google.gson.annotations.SerializedName
import org.visorlink.app.BuildConfig

data class PairRequest(
    @SerializedName("public_key_pem") val publicKey: String,
    @SerializedName("install_id") val installId: String? = null
)

data class PairResponse(
    @SerializedName("device_id") val deviceId: String
)

data class ConfigRequest(
    @SerializedName("device_id") val deviceId: String,
    @SerializedName("timestamp") val timestamp: Long,
    @SerializedName("nonce") val nonce: String
)

data class ConfigResponse(
    @SerializedName("config_jwt") val token: String
)


/**
 * Флаги Aegis: [serverClaims] — claims последнего JWT (кэшируются для офлайна),
 * [localOverrides] — переключатели Flag Flipper на этом устройстве.
 *
 * В релизе локально флаг можно только выключить: если сервер его не включил,
 * переопределение не действует. В Debug-сборке доступны все флаги приложения,
 * и локальные переопределения могут как включать, так и выключать их.
 */
data class AppFlags(
    val serverClaims: Map<String, Any?> = emptyMap(),
    val localOverrides: Map<String, Boolean> = emptyMap(),
    val isDebug: Boolean = BuildConfig.DEBUG,
    /** Принято ли финальное обновление интерфейса (`2026_visual_refresh_final`). Сбрасывается только в меню разработчика. */
    val visualRefreshFinalAccepted: Boolean = false,
) {
    /** `test_flag` с сервера: открывает Flag Flipper. Переопределение не учитывается в релизе — иначе им можно запереть себя снаружи. */
    val testFlag: Boolean get() = if (isDebug) (overrideOf(TEST_FLAG) ?: serverValue(TEST_FLAG)) else serverValue(TEST_FLAG)

    /** Режим обслуживания: в релизе только сервер, локально не переопределяется. В debug можно переопределить для проверки экрана. */
    val serviceMode: Boolean get() = if (isDebug) isEnabled(SERVICE_MODE) else serverClaims[SERVICE_MODE] == true

    val heuristicDictUrl: String? get() = serverClaims["heuristic_dict_url"] as? String

    /**
     * Минимальный `versionCode`, с которым можно работать (`force_update_min_version`, число).
     * Сборки старше обязаны обновиться: Play — немедленным обновлением из Google Play,
     * standalone — полноэкранным обновлением Ipos Store. Не переопределяется локально.
     */
    val forceUpdateMinVersion: Int?
        get() = when (val v = serverClaims[FORCE_UPDATE_MIN_VERSION]) {
            is Number -> v.toInt()
            is String -> v.trim().toIntOrNull()
            else -> null
        }

    /** Текущая сборка ниже минимальной — обновление обязательно. */
    fun forceUpdateRequired(versionCode: Int = BuildConfig.VERSION_CODE): Boolean =
        (forceUpdateMinVersion ?: 0) > versionCode

    /** Профиль — вкладка нижней навигации с ID-картой вместо кнопки-аватара в шапке списка чатов. */
    val profileNavbar: Boolean get() = isEnabled(PROFILE_NAVBAR)

    /** «Сигнал» — вкладка нижней навигации вместо раздела в настройках; слот забирает у профиля (MainScreen). */
    val signalNavbar: Boolean get() = isEnabled(SIGNAL_TAB)

    /** Заработок Bits за шаги: карточка во «Сигнале» и сэмплирование счётчика. */
    val stepActivities: Boolean get() = isEnabled(STEP_ACTIVITIES)

    /** Новогодняя тема оформления (снег, северное сияние, зимний Линк и Shake-to-Snowglobe). */
    val winterTheme: Boolean get() = isEnabled(WINTER_THEME)

    /** Итоги года VisorLink Wrapped (баннер на главном экране и полноэкранная презентация). */
    val wrapped: Boolean get() = isEnabled(WRAPPED)

    /** Объединённый редизайн мобильного UI (`2612` + `2613` — M3 Expressive × VisorLink). */
    val designM3eRefresh: Boolean
        get() {
            if (visualRefreshFinalAccepted) return true
            val override = overrideOf(DESIGN_M3E_REFRESH)
            val serverOn = when (val v = serverClaims[DESIGN_M3E_REFRESH]) {
                is Boolean -> v
                is Number -> v.toInt() > 0
                is String -> v.trim().toIntOrNull()?.let { it > 0 } ?: v.equals("true", ignoreCase = true)
                else -> false
            }
            if (isDebug) return override ?: serverOn
            if (!serverOn) return false
            return override ?: true
        }

    /** Парящие пилюли в шапке главного экрана (лого/заголовок и все кнопки действий). */
    val chatListPillRefresh: Boolean
        get() = if (visualRefreshFinalAccepted) true else isEnabled(CHAT_LIST_PILL_REFRESH)

    /**
     * Число декабря 2026 года, заданное флагом Hermes `2026_visual_refresh_final` (например, 31 — или раньше для тестов).
     * В этот день экран включения нового дизайна добавляется после новогоднего подарка;
     * после этого числа — всплывает отдельным попапом.
     */
    val visualRefreshFinalDay: Int?
        get() = when (val v = serverClaims[VISUAL_REFRESH_FINAL]) {
            is Number -> v.toInt().takeIf { it in 1..31 }
            is String -> v.trim().toIntOrNull()?.takeIf { it in 1..31 }
            else -> null
        }

    /** Сегодня ровно число декабря 2026 из `2026_visual_refresh_final`. */
    fun isVisualRefreshFinalToday(cal: java.util.Calendar = java.util.Calendar.getInstance()): Boolean {
        val day = visualRefreshFinalDay ?: return false
        return cal.get(java.util.Calendar.YEAR) == 2026 &&
            cal.get(java.util.Calendar.MONTH) == java.util.Calendar.DECEMBER &&
            cal.get(java.util.Calendar.DAY_OF_MONTH) == day
    }

    /** Текущая дата строго позже числа декабря 2026 из `2026_visual_refresh_final`. */
    fun isVisualRefreshFinalAfterDay(cal: java.util.Calendar = java.util.Calendar.getInstance()): Boolean {
        val day = visualRefreshFinalDay ?: return false
        val year = cal.get(java.util.Calendar.YEAR)
        val month = cal.get(java.util.Calendar.MONTH)
        val dom = cal.get(java.util.Calendar.DAY_OF_MONTH)
        return year > 2026 || (year == 2026 && month == java.util.Calendar.DECEMBER && dom > day)
    }

    /** Алиас для существующих экранов — теперь управляется единым флагом `design_m3e_refresh`. */
    val uiExperimentAny: Boolean get() = designM3eRefresh

    /** Значение с сервера без учёта переопределений. */
    fun serverValue(key: String): Boolean =
        if (canonical(key) == AEGIS_DEBUG) AEGIS_DEBUG_ALIASES.any { serverClaims[it] == true }
        else serverClaims[key] == true

    /** Локальное переопределение ключа или `null`, если флаг идёт как на сервере. */
    fun overrideOf(key: String): Boolean? =
        if (canonical(key) == AEGIS_DEBUG) AEGIS_DEBUG_ALIASES.firstNotNullOfOrNull { localOverrides[it] }
        else localOverrides[key]

    fun isEnabled(key: String, debug: Boolean = isDebug): Boolean {
        val override = overrideOf(key)
        if (debug) {
            if (override != null) return override
            return serverValue(key)
        }
        if (!serverValue(key)) return false
        if (key in NOT_OVERRIDABLE) return true
        return override ?: true
    }

    /** Ключи для Flag Flipper: в debug — все флаги приложения + серверные, в релизе — только то, что сервер включил (кроме непереключаемых). */
    val flippableKeys: List<String>
        get() = flippableKeys(isDebug)

    /** Числовые и текстовые claims с сервера (для отображения в Flag Flipper). */
    val valueClaims: List<Pair<String, Any>>
        get() = serverClaims.entries
            .mapNotNull { (key, value) ->
                if (value is Number || value is String) key to value else null
            }
            .sortedBy { it.first }

    fun flippableKeys(debug: Boolean = isDebug): List<String> {
        return if (debug) {
            (KNOWN_FLAGS + serverClaims.filterValues { it is Boolean }.keys)
                .map(::canonical)
                .distinct()
                .sorted()
        } else {
            serverClaims.filterValues { it == true }.keys
                .map(::canonical)
                .filter { it !in NOT_OVERRIDABLE }
                .distinct()
                .sorted()
        }
    }

    companion object {
        const val TEST_FLAG = "test_flag"
        const val FORCE_UPDATE_MIN_VERSION = "force_update_min_version"
        const val SERVICE_MODE = "service_mode_enabled"
        const val PROFILE_NAVBAR = "enable_profile_navbar"
        const val SIGNAL_TAB = "enable_signal_tab"
        const val STEP_ACTIVITIES = "enable_step_activities"
        const val WINTER_THEME = "winter_theme_enabled"
        const val WRAPPED = "wrapped_enabled"
        const val DESIGN_M3E_REFRESH = "design_m3e_refresh"
        const val CHAT_LIST_PILL_REFRESH = "chat_list_pill_refresh"
        const val VISUAL_REFRESH_FINAL = "2026_visual_refresh_final"

        /** У флага отладки Aegis два имени — в Flipper показывается одно. */
        const val AEGIS_DEBUG = "aegis_debug_mode_enabled"
        private val AEGIS_DEBUG_ALIASES = listOf(AEGIS_DEBUG, "is_aegis_debug_mode")

        private val NOT_OVERRIDABLE = setOf(SERVICE_MODE)

        /** Все известные приложению флаги, отображаемые во Flipper в Debug-режиме независимо от ответа сервера. */
        val KNOWN_FLAGS = listOf(
            TEST_FLAG,
            SERVICE_MODE,
            PROFILE_NAVBAR,
            SIGNAL_TAB,
            STEP_ACTIVITIES,
            WINTER_THEME,
            WRAPPED,
            DESIGN_M3E_REFRESH,
            CHAT_LIST_PILL_REFRESH,
            AEGIS_DEBUG,
        )

        /** Удалённые флаги: их переопределения вычищаются из настроек при загрузке. */
        val REMOVED_KEYS = setOf(
            "animation_test",
            "test_backend_enabled",
            "id_cards_enabled",
            "vl_ui_expirement_2612",
            "vl_ui_expirement_2613",
        )

        fun canonical(key: String): String = if (key in AEGIS_DEBUG_ALIASES) AEGIS_DEBUG else key
    }
}
