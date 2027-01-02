package org.visorlink.app.utils

import org.visorlink.app.data.repository.SessionInfo

/** Подпись устройства (обратная совместимость): «браузер · ОС» или «VisorLink 4.3 · модель · Android 14». */
data class SessionDescription(val browser: String?, val os: String?, val isMobile: Boolean) {
    /** `null` — ничего не распознано: экран пишет «Неизвестное устройство». */
    val label: String? get() = listOfNotNull(browser, os).joinToString(" · ").ifEmpty { null }
}

/** Структурированная карточка сессии для нового менеджера устройств (SessionsScreen.kt). */
data class SessionPresentation(
    val title: String?,
    val appLine: String,
    val installSource: String, // "play" | "ipos_store" | "apk" | "web"
    val isMobile: Boolean,
    val isVerified: Boolean,
)

/** Порт `describeSession` / `describeSessionCard` / `describeUserAgent` из src/utils/sessions.js. */
object SessionDescriber {

    const val STALE_UNVERIFIED_REMINDER_MS = 5L * 24L * 60L * 60L * 1000L

    private val BROWSERS = listOf(
        Regex("""Edg(?:e|A|iOS)?/""") to "Edge",
        Regex("""OPR/|Opera""") to "Opera",
        Regex("""YaBrowser/""") to "Яндекс Браузер",
        Regex("""SamsungBrowser/""") to "Samsung Internet",
        Regex("""Firefox/|FxiOS/""") to "Firefox",
        Regex("""Chrome/|CriOS/""") to "Chrome",
        Regex("""Safari/""") to "Safari",
    )

    private val SYSTEMS = listOf(
        Regex("iPhone") to "iPhone",
        Regex("iPad") to "iPad",
        Regex("Android") to "Android",
        Regex("Mac OS X|Macintosh") to "macOS",
        Regex("Windows") to "Windows",
        Regex("CrOS") to "ChromeOS",
        Regex("Linux") to "Linux",
    )

    private val ANDROID_APP_UA = Regex("""^(okhttp|Dalvik)/""", RegexOption.IGNORE_CASE)
    private val FLUTTER_UA = Regex("""^VisorLink-Flutter/([\w.+-]{1,20}) \((Windows|Linux)\)""")

    fun isAndroidApp(session: SessionInfo): Boolean =
        session.client == "android" || ANDROID_APP_UA.containsMatchIn(session.userAgent)

    /** Структурированное описание карточки (модель сверху, VisorLink Mobile v.X.Y.Z + источник, Verified/Unverified). */
    fun present(session: SessionInfo): SessionPresentation {
        if (isAndroidApp(session)) {
            val prettyModel = DeviceDisplayNames.prettifyModel(session.deviceModel)
            val os = session.osVersion?.takeIf { it.isNotBlank() }?.let { "Android $it" } ?: "Android"
            val cleanVer = DeviceDisplayNames.cleanAppVersion(session.appVersion)
            val appLine = if (cleanVer != null) "VisorLink Mobile v.$cleanVer" else "VisorLink Mobile"
            val isVerified = session.appVerifiedExplicit ?: true
            val rawSrc = session.installSource?.lowercase()
            val installSource = when (rawSrc) {
                "play", "ipos_store", "apk" -> rawSrc
                else -> if (isVerified) "play" else "apk"
            }
            return SessionPresentation(
                title = prettyModel ?: os,
                appLine = appLine,
                installSource = installSource,
                isMobile = true,
                isVerified = isVerified,
            )
        }

        val uaDesc = describeUserAgent(session.userAgent)
        val flutter = FLUTTER_UA.find(session.userAgent)
        val title = listOfNotNull(uaDesc.browser, uaDesc.os).joinToString(" · ").ifEmpty { null }
        return SessionPresentation(
            title = title,
            appLine = if (flutter != null) "VisorLink Desktop v.${DeviceDisplayNames.cleanAppVersion(flutter.groupValues[1]) ?: flutter.groupValues[1]}" else "VisorLink Web",
            installSource = "web",
            isMobile = uaDesc.isMobile,
            isVerified = session.appVerifiedExplicit ?: true,
        )
    }

    /** Находит чужую неподтверждённую сессию без активности >= 5 дней — для напоминалки. */
    fun findStaleUnverified(sessions: List<SessionInfo>, nowMs: Long = System.currentTimeMillis()): SessionInfo? =
        sessions.firstOrNull { s ->
            !s.isCurrent && s.appVerifiedExplicit == false && run {
                val last = if (s.lastSeenAt > 0L) s.lastSeenAt else s.createdAt
                last > 0L && (nowMs - last) >= STALE_UNVERIFIED_REMINDER_MS
            }
        }

    fun describe(session: SessionInfo): SessionDescription {
        if (!isAndroidApp(session)) return describeUserAgent(session.userAgent)
        val os = session.osVersion?.takeIf { it.isNotBlank() }?.let { "Android $it" } ?: "Android"
        val app = session.appVersion?.takeIf { it.isNotBlank() }?.let { "VisorLink $it" } ?: "VisorLink"
        val model = session.deviceModel?.takeIf { it.isNotBlank() }
        return SessionDescription(browser = app, os = if (model != null) "$model · $os" else os, isMobile = true)
    }

    fun describeUserAgent(ua: String?): SessionDescription {
        val s = ua.orEmpty()
        FLUTTER_UA.find(s)?.let {
            return SessionDescription(browser = "VisorLink ${it.groupValues[1]}", os = it.groupValues[2], isMobile = false)
        }
        val browser = BROWSERS.firstOrNull { it.first.containsMatchIn(s) }?.second
        val os = SYSTEMS.firstOrNull { it.first.containsMatchIn(s) }?.second
        val isMobile = Regex("""Mobi|iPhone|Android(?!.*Tablet)""").containsMatchIn(s) && !s.contains("iPad")
        return SessionDescription(browser, os, isMobile)
    }
}
