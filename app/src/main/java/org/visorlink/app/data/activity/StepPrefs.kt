package org.visorlink.app.data.activity

import android.content.Context
import org.visorlink.app.utils.SecurePrefs

/**
 * Локальное состояние шагомера: согласие пользователя и база кумулятивного счётчика.
 * Хранится в SecurePrefs (AES-256-GCM на SecureVault) с однократной миграцией из старых prefs.
 */
class StepPrefs(context: Context) {

    private val prefs by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        SecurePrefs(context, PREFS_NAME).apply {
            migrateAllFrom(listOf(SecurePrefs.LegacyFile(PREFS_NAME, encrypted = false)))
        }
    }

    @Volatile
    private var cachedEnabled: Boolean? = null

    @Volatile
    private var cachedState: StepSampleState? = null

    /** Явное согласие на подсчёт шагов (после экрана-объяснения и разрешения ACTIVITY_RECOGNITION). */
    var enabled: Boolean
        get() = cachedEnabled ?: prefs.getBoolean(KEY_ENABLED, false).also { cachedEnabled = it }
        set(value) {
            cachedEnabled = value
            prefs.putBoolean(KEY_ENABLED, value)
            if (!value) reset()
        }

    fun state(): StepSampleState = cachedState ?: StepSampleState(
        baseline = prefs.getInt(KEY_BASELINE, 0),
        bootCount = prefs.getInt(KEY_BOOT_COUNT, -1),
        lastDay = prefs.getString(KEY_LAST_DAY, null),
        lastSteps = prefs.getInt(KEY_LAST_STEPS, 0),
        lastSampleAt = prefs.getLong(KEY_LAST_SAMPLE_AT, 0L)
    ).also { cachedState = it }

    fun save(state: StepSampleState) {
        cachedState = state
        prefs.putInt(KEY_BASELINE, state.baseline)
        prefs.putInt(KEY_BOOT_COUNT, state.bootCount)
        prefs.putString(KEY_LAST_DAY, state.lastDay)
        prefs.putInt(KEY_LAST_STEPS, state.lastSteps)
        prefs.putLong(KEY_LAST_SAMPLE_AT, state.lastSampleAt)
    }

    /** Сброс базы сэмплирования (счётчик, не согласие). */
    fun reset() {
        cachedState = StepSampleState()
        prefs.remove(KEY_BASELINE)
        prefs.remove(KEY_BOOT_COUNT)
        prefs.remove(KEY_LAST_DAY)
        prefs.remove(KEY_LAST_STEPS)
        prefs.remove(KEY_LAST_SAMPLE_AT)
    }

    /** Полная очистка (при выходе из аккаунта). */
    fun clearAll() {
        cachedEnabled = false
        cachedState = StepSampleState()
        prefs.clear()
    }

    private companion object {
        const val PREFS_NAME = "visorlink_steps_prefs"
        const val KEY_ENABLED = "enabled"
        const val KEY_BASELINE = "baseline"
        const val KEY_BOOT_COUNT = "boot_count"
        const val KEY_LAST_DAY = "last_day"
        const val KEY_LAST_STEPS = "last_steps"
        const val KEY_LAST_SAMPLE_AT = "last_sample_at"
    }
}
