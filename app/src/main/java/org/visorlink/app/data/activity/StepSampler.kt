package org.visorlink.app.data.activity

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.visorlink.app.data.repository.FlagsRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.coroutines.resume

/**
 * Сэмплирование шагомера: разово снимает показание кумулятивного TYPE_STEP_COUNTER
 * и отправляет дневной отчёт. Никаких фоновых служб — только точечные сэмплы
 * (экран открыт, воркер) и ноль wakelock'ов; счётчик считается сам, sensor hub'ом.
 */
class StepSampler(
    private val context: Context,
    private val prefs: StepPrefs,
    private val flagsRepository: FlagsRepository,
    private val repository: ActivityRepository
) {

    private val sampleMutex = Mutex()

    /** Есть ли на устройстве аппаратный кумулятивный шагомер. */
    fun hasStepSensor(): Boolean {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        return sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null
    }

    /** Троттлированный сэмпл (для foreground-возврата и переходов между экранами). */
    suspend fun sampleIfStale(minIntervalMs: Long = DEFAULT_STALE_MS): StepReportResult? = withContext(Dispatchers.IO) {
        val last = prefs.state().lastSampleAt
        if (last > 0L && System.currentTimeMillis() - last < minIntervalMs) return@withContext null
        sampleAndReport()
    }

    /**
     * Снять сэмпл и отправить отчёт. `null` — сэмплировать нечего: нет согласия,
     * нет разрешения, флаг выключен, сенсора нет или он ещё не отдал первое значение.
     * Все тяжёлые операции (Keystore/SecurePrefs, IPC к ContentResolver/SensorManager, подпись)
     * выполняются на Dispatchers.IO, не блокируя UI-поток.
     * @throws org.visorlink.app.data.remote.EconomyException при отказе сервера (воркер ретраит)
     */
    suspend fun sampleAndReport(): StepReportResult? = withContext(Dispatchers.IO) {
        sampleMutex.withLock {
            if (!prefs.enabled) return@withLock null
            if (!flagsRepository.flags.value.stepActivities) return@withLock null
            val permGranted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
            if (!permGranted) return@withLock null

            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: run {
                Log.i(TAG, "No TYPE_STEP_COUNTER sensor")
                return@withLock null
            }

            val reading = readCumulativeOnce(sensorManager, sensor) ?: run {
                Log.d(TAG, "TYPE_STEP_COUNTER sample timed out (0 steps since boot or sensor asleep)")
                return@withLock null
            }

            // Проверка валидности аппаратной метки времени события сенсора (антиспуфинг)
            val elapsedNanos = SystemClock.elapsedRealtimeNanos()
            if (reading.timestampNanos <= 0L || reading.timestampNanos > elapsedNanos + MAX_CLOCK_SKEW_NANOS) {
                Log.w(TAG, "Suspicious sensor event timestamp: ${reading.timestampNanos} vs $elapsedNanos")
                return@withLock null
            }

            val now = System.currentTimeMillis()
            val elapsedMs = SystemClock.elapsedRealtime()
            val bootCount = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
            val bootDay = Instant.ofEpochMilli(now - elapsedMs)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .toString()
            val day = LocalDate.now().toString()

            val sample = StepCounterModel.onSample(prefs.state(), bootCount, bootDay, reading.cumulative, now, day)
            val telemetry = StepTelemetry(
                cumulative = reading.cumulative.coerceAtLeast(0),
                bootCount = bootCount,
                uptimeSec = (elapsedMs / 1000L).coerceAtLeast(0L),
                sensorMeta = "${sensor.vendor}:${sensor.name}".take(128)
            )
            val result = repository.report(sample.todaySteps, day, telemetry)
            // Сохраняем состояние после успешного отчёта, чтобы офлайн-сбой не «съел» дельту при смене дня
            prefs.save(sample.state)
            result
        }
    }

    private data class SensorReading(val cumulative: Int, val timestampNanos: Long)

    /**
     * Одно показание счётчика: регистрируем слушателя, снимаем первое значение, отписываемся.
     * TYPE_STEP_COUNTER отдаёт накопленное значение сразу после регистрации.
     */
    private suspend fun readCumulativeOnce(sensorManager: SensorManager, sensor: Sensor): SensorReading? {
        return withTimeoutOrNull(SAMPLE_TIMEOUT_MS) {
            suspendCancellableCoroutine { cont ->
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent) {
                        sensorManager.unregisterListener(this)
                        val v = event.values.firstOrNull()?.toInt()
                        if (cont.isActive) cont.resume(v?.let { SensorReading(it, event.timestamp) })
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
                }
                sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_FASTEST)
                cont.invokeOnCancellation { sensorManager.unregisterListener(listener) }
            }
        }
    }

    private companion object {
        const val TAG = "StepSampler"
        const val SAMPLE_TIMEOUT_MS = 3_000L
        const val DEFAULT_STALE_MS = 5 * 60_000L
        const val MAX_CLOCK_SKEW_NANOS = 5_000_000_000L
    }
}
