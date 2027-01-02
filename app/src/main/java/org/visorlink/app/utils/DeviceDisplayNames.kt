package org.visorlink.app.utils

import android.content.Context
import android.os.Build
import android.provider.Settings
import org.visorlink.app.BuildConfig

/**
 * Человекочитаемые названия моделей устройств, очистка версии и определение источника установки
 * (Google Play / Ipos Store / APK) для менеджера сессий.
 * Таблица кодов синхронизирована с веб-клиентом (src/utils/sessions.js).
 */
object DeviceDisplayNames {

    private val MODEL_CODE_PATTERNS: List<Pair<Regex, String>> = listOf(
        Regex("""\bSM-S938[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy S25 Ultra",
        Regex("""\bSM-S936[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy S25+",
        Regex("""\bSM-S931[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy S25",
        Regex("""\bSM-S928[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy S24 Ultra",
        Regex("""\bSM-S926[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy S24+",
        Regex("""\bSM-S921[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy S24",
        Regex("""\bSM-S721[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy S24 FE",
        Regex("""\bSM-S918[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy S23 Ultra",
        Regex("""\bSM-S916[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy S23+",
        Regex("""\bSM-S911[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy S23",
        Regex("""\bSM-S711[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy S23 FE",
        Regex("""\bSM-S908[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy S22 Ultra",
        Regex("""\bSM-S906[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy S22+",
        Regex("""\bSM-S901[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy S22",
        Regex("""\bSM-F956[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy Z Fold6",
        Regex("""\bSM-F946[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy Z Fold5",
        Regex("""\bSM-F741[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy Z Flip6",
        Regex("""\bSM-F731[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy Z Flip5",
        Regex("""\bSM-A566[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy A56",
        Regex("""\bSM-A556[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy A55",
        Regex("""\bSM-A546[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy A54",
        Regex("""\bSM-A356[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy A35",
        Regex("""\bSM-A346[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy A34",
        Regex("""\bSM-G998[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy S21 Ultra",
        Regex("""\bSM-G996[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy S21+",
        Regex("""\bSM-G991[A-Z0-9]*""", RegexOption.IGNORE_CASE) to "Galaxy S21",
    )

    private val GOOGLE_PIXEL_PREFIX = Regex("""^Google\s+(Pixel\b.*)""", RegexOption.IGNORE_CASE)
    private val RAW_CODE_RE = Regex("""^(SM-|CPH|M2\d|2[1-5]\d{2}|RMX|V2\d|XT\d)""", RegexOption.IGNORE_CASE)
    private val CLEAN_VERSION_RE = Regex("""^(\d+\.\d+(?:\.\d+)?)""")

    /** Преобразует сырую модель («Samsung SM-S938B») в человекочитаемую («Galaxy S25 Ultra»). */
    fun prettifyModel(raw: String?): String? {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty()) return null
        for ((re, pretty) in MODEL_CODE_PATTERNS) {
            if (re.containsMatchIn(s)) return pretty
        }
        GOOGLE_PIXEL_PREFIX.matchEntire(s)?.let { return it.groupValues[1].trim() }
        return s
    }

    /** Очищает суффиксы сборки: «5.2.05-canary+a5e6e2» → «5.2.05». */
    fun cleanAppVersion(raw: String?): String? {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty()) return null
        return CLEAN_VERSION_RE.find(s)?.groupValues?.getOrNull(1) ?: s
    }

    /** Человекочитаемое название текущего устройства для передачи в `registerSession`. */
    fun currentDeviceDisplayName(context: Context?): String {
        val modelRaw = Build.MODEL.orEmpty().trim()
        val prettyByCode = prettifyModel(modelRaw)
        if (prettyByCode != null && prettyByCode != modelRaw) {
            return prettyByCode.take(60)
        }
        // На многих Android (Samsung, Xiaomi, OnePlus) маркетинговое или пользовательское имя хранится в DEVICE_NAME
        if (context != null && (modelRaw.isEmpty() || RAW_CODE_RE.containsMatchIn(modelRaw))) {
            val globalName = runCatching {
                Settings.Global.getString(context.contentResolver, Settings.Global.DEVICE_NAME)
            }.getOrNull()?.trim()
            if (!globalName.isNullOrEmpty() && !RAW_CODE_RE.containsMatchIn(globalName)) {
                return globalName.take(60)
            }
        }
        val maker = Build.MANUFACTURER.orEmpty().trim().replaceFirstChar { it.titlecase() }
        val combined = when {
            maker.isEmpty() -> modelRaw
            modelRaw.isEmpty() -> maker
            modelRaw.startsWith(maker, ignoreCase = true) -> modelRaw
            else -> "$maker $modelRaw"
        }
        return (prettifyModel(combined) ?: combined).take(60)
    }

    /**
     * Источник установки приложения:
     * - `"play"` — Google Play (`com.android.vending`)
     * - `"ipos_store"` — Ipos Store
     * - `"apk"` — прямая установка APK (GitHub / sideload)
     */
    fun detectInstallSource(context: Context?): String {
        if (context == null) return if (BuildConfig.FLAVOR == "play") "play" else "apk"
        val installer = runCatching {
            context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
        }.getOrNull().orEmpty().lowercase()
        return when {
            installer == "com.android.vending" -> "play"
            installer.contains("ipos") -> "ipos_store"
            else -> "apk"
        }
    }
}
