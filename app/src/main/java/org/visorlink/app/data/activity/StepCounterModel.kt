package org.visorlink.app.data.activity

/**
 * Кумулятивный счётчик шагов (TYPE_STEP_COUNTER) — чистая логика сэмплирования
 * (зеркало серверного activityLogic.js по порогам; начисляет Bits только сервер).
 *
 * Счётчик считает шаги с момента загрузки устройства и обнуляется при перезагрузке,
 * поэтому слушаем его точечно (экран открыт / периодический воркер), а не непрерывно:
 * один сэмпл возвращает все шаги, накопившиеся с прошлого сэмпла.
 */
data class StepSampleState(
    /** Значение TYPE_STEP_COUNTER на последнем сэмпле. */
    val baseline: Int = 0,
    /** Settings.Global.BOOT_COUNT на последнем сэмпле; -1 — состояния ещё нет. */
    val bootCount: Int = -1,
    /** Локальный день последнего сэмпла, 'YYYY-MM-DD'. */
    val lastDay: String? = null,
    /** Дневной тотал на последний сэмпл. */
    val lastSteps: Int = 0,
    /** Момент последнего сэмпла, мс. */
    val lastSampleAt: Long = 0L
)

data class StepSample(
    val todaySteps: Int,
    val state: StepSampleState
)

object StepCounterModel {

    /** Пороги дня и цена порога — зеркало activityLogic.js (сервер отдаёт актуальные в ответе). */
    val THRESHOLDS = listOf(1000, 3000, 6000, 10000)
    const val AWARD_BASE = 5
    const val AWARD_BOOST = 10
    private const val STALE_DAY_GAP_MS = 36 * 60 * 60 * 1000L

    /**
     * Новый сэмпл.
     *
     * @param bootCount  Settings.Global.BOOT_COUNT сейчас (-1, если не поддерживается прошивкой)
     * @param bootDayKey локальный день загрузки устройства
     * @param cumulative текущее значение TYPE_STEP_COUNTER
     * @param dayKey     локальный день сейчас, 'YYYY-MM-DD'
     */
    fun onSample(
        saved: StepSampleState,
        bootCount: Int,
        bootDayKey: String?,
        cumulative: Int,
        nowMs: Long,
        dayKey: String
    ): StepSample {
        val safeCum = cumulative.coerceAtLeast(0)
        // Первый запуск (используем lastDay == null, чтобы не застрять при bootCount == -1 на кастомных прошивках)
        if (saved.lastDay == null && saved.bootCount < 0) {
            return StepSample(
                todaySteps = 0,
                state = StepSampleState(safeCum, bootCount, dayKey, 0, nowMs)
            )
        }

        val rebooted = bootCount >= 0 && saved.bootCount >= 0 && bootCount != saved.bootCount
        if (rebooted) {
            // При ребуте в тот же день сохраняем уже накопленные сегодня шаги и прибавляем пост-бутовые
            val today = when {
                saved.lastDay == dayKey -> saved.lastSteps + safeCum
                bootDayKey == dayKey -> safeCum
                else -> 0
            }
            return StepSample(today, StepSampleState(safeCum, bootCount, dayKey, today, nowMs))
        }

        if (saved.lastDay == dayKey) {
            // Защита от разового отката счётчика драйвером без ребута: не опускаем baseline
            if (safeCum < saved.baseline) {
                return StepSample(
                    saved.lastSteps,
                    saved.copy(bootCount = bootCount, lastSampleAt = nowMs)
                )
            }
            val today = saved.lastSteps + (safeCum - saved.baseline)
            return StepSample(today, StepSampleState(safeCum, bootCount, dayKey, today, nowMs))
        }

        // Новый день: если с прошлого сэмпла прошло больше 36 ч, не сваливаем многодневный хвост в один день
        val staleGap = saved.lastSampleAt > 0L && (nowMs - saved.lastSampleAt) > STALE_DAY_GAP_MS
        val today = if (staleGap) 0 else (safeCum - saved.baseline).coerceAtLeast(0)
        return StepSample(today, StepSampleState(safeCum, bootCount, dayKey, today, nowMs))
    }

    /** Следующий непройденный порог, null — все пройдены. */
    fun nextThreshold(steps: Int, thresholds: List<Int> = THRESHOLDS): Int? =
        thresholds.firstOrNull { it > steps }

    /** Сколько порогов пройдено (для локальной оценки Bits до ответа сервера). */
    fun crossedCount(steps: Int, thresholds: List<Int> = THRESHOLDS): Int =
        thresholds.count { steps >= it }
}
