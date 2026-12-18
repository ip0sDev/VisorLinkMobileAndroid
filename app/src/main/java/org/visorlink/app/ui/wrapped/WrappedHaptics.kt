package org.visorlink.app.ui.wrapped

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import org.koin.compose.getKoin
import org.visorlink.app.data.repository.SettingsRepository
import org.visorlink.app.utils.HapticEngine
import org.visorlink.app.utils.HapticHelper
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic

/**
 * Тактильная хореография для VisorLink Wrapped на базе VibrationEffect.Composition (API 30+)
 * с адаптивным фоллбэком на waveform и соблюдением настройки вибрации VisorLink.
 */
class WrappedHaptics(
    context: Context,
    private val settings: SettingsRepository?,
    private val fallback: HapticHelper,
) {
    private val vibrator: Vibrator? by lazy { HapticEngine.vibrator(context) }
    private var lastMicroAt = 0L

    private fun isEnabled(): Boolean = settings?.hapticEnabled?.value != false

    private fun throttleMicro(minGapMs: Long): Boolean {
        val now = SystemClock.uptimeMillis()
        if (now - lastMicroAt < minGapMs) return false
        lastMicroAt = now
        return true
    }

    /** Нарастающий Riser-пульс перед кульминацией (4 мягких тика по восходящей). */
    fun performRiserBuildUp() {
        if (!isEnabled()) return
        val v = vibrator ?: return
        val tickId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibrationEffect.Composition.PRIMITIVE_LOW_TICK
        } else {
            VibrationEffect.Composition.PRIMITIVE_TICK
        }
        val effect = HapticEngine.composition(
            v,
            Triple(tickId, 0.16f, 0),
            Triple(tickId, 0.28f, 220),
            Triple(tickId, 0.44f, 190),
            Triple(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.58f, 160),
        ) ?: VibrationEffect.createWaveform(
            longArrayOf(0, 12, 220, 14, 190, 18, 160, 26),
            intArrayOf(0, 35, 0, 60, 0, 95, 0, 140),
            -1,
        )
        HapticEngine.vibrate(v, effect)
    }

    /** Мощный удар кульминации (вспышка + раскрытие числа/года). */
    fun performRevealImpact() {
        if (!isEnabled()) return
        val v = vibrator ?: run { fallback.perform(HapticType.THUD); return }
        val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            HapticEngine.composition(
                v,
                Triple(VibrationEffect.Composition.PRIMITIVE_THUD, 0.92f, 0),
                Triple(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.55f, 38),
            )
        } else {
            HapticEngine.composition(
                v,
                Triple(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.85f, 0),
                Triple(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.95f, 45),
            )
        } ?: VibrationEffect.createWaveform(
            longArrayOf(0, 34, 30, 16),
            intArrayOf(0, 230, 0, 120),
            -1,
        )
        HapticEngine.vibrate(v, effect)
    }

    /** Двойное сердцебиение при появлении топ-1 собеседника. */
    fun performHeartbeat() {
        if (!isEnabled()) return
        val v = vibrator ?: run { fallback.perform(HapticType.HEARTBEAT); return }
        val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            HapticEngine.composition(
                v,
                Triple(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.58f, 0),
                Triple(VibrationEffect.Composition.PRIMITIVE_THUD, 0.90f, 115),
            )
        } else {
            HapticEngine.composition(
                v,
                Triple(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.55f, 0),
                Triple(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.92f, 120),
            )
        } ?: VibrationEffect.createWaveform(
            longArrayOf(0, 22, 110, 38),
            intArrayOf(0, 145, 0, 225),
            -1,
        )
        HapticEngine.vibrate(v, effect)
    }

    /** Деликатный микро-тик во время накрутки CountUp (нарастает к концу). */
    fun performCountTick(progress: Float) {
        if (!isEnabled()) return
        val v = vibrator ?: return
        val p = progress.coerceIn(0f, 1f)
        val scale = 0.14f + p * 0.22f
        val tickId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibrationEffect.Composition.PRIMITIVE_LOW_TICK
        } else {
            VibrationEffect.Composition.PRIMITIVE_TICK
        }
        val effect = HapticEngine.composition(v, Triple(tickId, scale, 0))
            ?: VibrationEffect.createOneShot(7L, (45 + (p * 55).toInt()).coerceIn(25, 110))
        HapticEngine.vibrate(v, effect)
    }

    /** Чёткая фиксация числа в конце CountUp. */
    fun performCountLock() {
        if (!isEnabled()) return
        val v = vibrator ?: run { fallback.perform(HapticType.POP); return }
        val effect = HapticEngine.composition(
            v,
            Triple(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.65f, 0),
        ) ?: VibrationEffect.createOneShot(14L, 140)
        HapticEngine.vibrate(v, effect)
    }

    /** Праздничная фейерверк-фанфара на финальном раскрытии архетипа. */
    fun performFinaleFanfare() {
        if (!isEnabled()) return
        val v = vibrator ?: run { fallback.perform(HapticType.SUCCESS); return }
        val finalPrim = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibrationEffect.Composition.PRIMITIVE_THUD
        } else {
            VibrationEffect.Composition.PRIMITIVE_CLICK
        }
        val effect = HapticEngine.composition(
            v,
            Triple(VibrationEffect.Composition.PRIMITIVE_TICK, 0.35f, 0),
            Triple(VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f, 85),
            Triple(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.78f, 90),
            Triple(finalPrim, 1.0f, 95),
            Triple(VibrationEffect.Composition.PRIMITIVE_TICK, 0.45f, 140),
        ) ?: VibrationEffect.createWaveform(
            longArrayOf(0, 14, 75, 18, 75, 24, 80, 44, 110, 16),
            intArrayOf(0, 90, 0, 130, 0, 180, 0, 245, 0, 110),
            -1,
        )
        HapticEngine.vibrate(v, effect)
    }

    /** Мягкий тактильный отклик на появление карточки/акта. */
    fun performActPop() = fallback.perform(HapticType.POP)

    /** Тактильный свайп/перелистывание слайда. */
    fun performSlideStep(forward: Boolean) =
        fallback.perform(if (forward) HapticType.TAB_SWITCH else HapticType.SELECTION)

    /** Порог свайпа вниз (закрытие) / пауза / буп Линка. */
    fun performThreshold() = fallback.perform(HapticType.THRESHOLD)
    fun performHoldPause() = fallback.perform(HapticType.LONG_PRESS)
    fun performBoop() = fallback.perform(HapticType.BOOP)
    fun performClick() = fallback.perform(HapticType.CLICK)
    fun performSuccess() = fallback.perform(HapticType.SUCCESS)
    fun performError() = fallback.perform(HapticType.ERROR)

    /** Тактильный щелчок деления при скраббинге волны 12 месяцев. */
    fun performScrubDetent(intensity: Float) {
        if (!isEnabled() || !throttleMicro(35L)) return
        val v = vibrator ?: return
        val scale = (0.20f + 0.45f * intensity.coerceIn(0f, 1f)).coerceIn(0.18f, 0.70f)
        val tickId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibrationEffect.Composition.PRIMITIVE_LOW_TICK
        } else {
            VibrationEffect.Composition.PRIMITIVE_TICK
        }
        val effect = HapticEngine.composition(v, Triple(tickId, scale, 0))
            ?: VibrationEffect.createOneShot(8L, (50 + (intensity * 75).toInt()).coerceIn(35, 130))
        HapticEngine.vibrate(v, effect)
    }

    /** Гранулярная текстура трения инея при стирании замёрзшего стекла. */
    fun performFrostScratch() {
        if (!isEnabled() || !throttleMicro(42L)) return
        val v = vibrator ?: return
        val effect = HapticEngine.composition(
            v,
            Triple(VibrationEffect.Composition.PRIMITIVE_TICK, 0.28f, 0),
        ) ?: VibrationEffect.createOneShot(6L, 55)
        HapticEngine.vibrate(v, effect)
    }

    /** Взрывной раскол ледяного стекла на раскрытии #1. */
    fun performFrostShatter() {
        if (!isEnabled()) return
        val v = vibrator ?: run { fallback.perform(HapticType.THUD); return }
        val thudId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibrationEffect.Composition.PRIMITIVE_THUD
        } else {
            VibrationEffect.Composition.PRIMITIVE_CLICK
        }
        val effect = HapticEngine.composition(
            v,
            Triple(thudId, 0.90f, 0),
            Triple(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.65f, 30),
            Triple(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.80f, 45),
        ) ?: VibrationEffect.createWaveform(
            longArrayOf(0, 28, 28, 18, 35, 22),
            intArrayOf(0, 220, 0, 145, 0, 195),
            -1,
        )
        HapticEngine.vibrate(v, effect)
    }

    /** Пластиковая «трещотка» каждые 15° при 3D-вращении финальной коллекционной карточки. */
    fun performCardDetent(speed: Float) {
        if (!isEnabled() || !throttleMicro(30L)) return
        val v = vibrator ?: return
        val scale = (0.22f + 0.45f * speed.coerceIn(0f, 1f)).coerceIn(0.20f, 0.70f)
        val tickId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibrationEffect.Composition.PRIMITIVE_LOW_TICK
        } else {
            VibrationEffect.Composition.PRIMITIVE_TICK
        }
        val effect = HapticEngine.composition(v, Triple(tickId, scale, 0))
            ?: VibrationEffect.createOneShot(7L, (45 + (speed * 70).toInt()).coerceIn(30, 120))
        HapticEngine.vibrate(v, effect)
    }
}

@Composable
fun rememberWrappedHaptics(): WrappedHaptics {
    val context = LocalContext.current
    val koin = getKoin()
    val settings = remember(koin) { runCatching { koin.get<SettingsRepository>() }.getOrNull() }
    val fallback = rememberHaptic()
    return remember(context, settings, fallback) {
        WrappedHaptics(context, settings, fallback)
    }
}
