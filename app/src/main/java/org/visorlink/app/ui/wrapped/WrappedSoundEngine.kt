package org.visorlink.app.ui.wrapped

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Collections
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Стерео-движок процедурного саунд-дизайна для VisorLink Wrapped (44.1 кГц, USAGE_MEDIA, без mp3):
 * - Непрерывный потоковый синт-саундтрек (MODE_STREAM): аналоговый детюн-пэд, дыхание low-pass фильтра
 *   и деликатный кристальный арпеджио-пульс на протяжении всего слайда с плавным fade-out при смене слайда;
 * - Слой эффектов (SFX): восходящий riser, глубокий sub-bass impact + гармоника, микро-тики счётчика,
 *   воздушный звон раскрытия актов, стерео-свуш свайпа, панорамное финальное арпеджио и чирп Линка.
 */
object WrappedSoundEngine {
    private const val SAMPLE_RATE = 44100
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val musicJob = AtomicReference<Job?>(null)
    private val musicDucking = AtomicBoolean(false)

    private val activeSfxTracks = Collections.synchronizedSet(mutableSetOf<AudioTrack>())
    private val activeSfxJobs = Collections.synchronizedSet(mutableSetOf<Job>())

    // Расширенные 5-нотные джаз/синт-аккорды (Cmaj9 -> Am9 -> торжественный финал)
    private val slideChords = arrayOf(
        doubleArrayOf(130.81, 196.0, 261.63, 329.63, 392.0),   // 0 Intro: Cmaj9
        doubleArrayOf(146.83, 220.0, 293.66, 349.23, 440.0),   // 1 Rhythm: Dm9
        doubleArrayOf(164.81, 246.94, 329.63, 392.0, 493.88),  // 2 Circle: Em9
        doubleArrayOf(174.61, 261.63, 349.23, 440.0, 523.25),  // 3 Emotions: Fmaj9
        doubleArrayOf(196.0, 293.66, 392.0, 493.88, 587.33),   // 4 Signal: Gmaj9
        doubleArrayOf(220.0, 329.63, 440.0, 523.25, 659.25),   // 5 Style: Am9
        doubleArrayOf(130.81, 261.63, 329.63, 392.0, 523.25),  // 6 Finale: широкий Cmaj
    )

    // Лёгкие ноты верхнего хрустального пульса (в октаву выше) для каждого слайда
    private val shimmerNotes = arrayOf(
        doubleArrayOf(523.25, 659.25, 783.99, 987.77),
        doubleArrayOf(587.33, 698.46, 880.00, 1046.50),
        doubleArrayOf(659.25, 783.99, 987.77, 1174.66),
        doubleArrayOf(698.46, 880.00, 1046.50, 1318.51),
        doubleArrayOf(783.99, 987.77, 1174.66, 1479.98),
        doubleArrayOf(880.00, 1046.50, 1318.51, 1567.98),
        doubleArrayOf(523.25, 659.25, 783.99, 1046.50, 1318.51),
    )

    /** Приглушает фоновую музыку на время паузы или удержания пальца. */
    fun setMusicDucked(ducked: Boolean) {
        musicDucking.set(ducked)
    }

    /** Мгновенно глушит и освобождает музыку и все звуковые эффекты. */
    fun stopAll() {
        stopMusicBed()
        stopAllSfx()
    }

    /** Останавливает только текущую фоновую музыкальную дорожку (без обрыва свушей). */
    fun stopMusicBed() {
        musicJob.getAndSet(null)?.cancel()
    }

    private fun stopAllSfx() {
        val jobs = synchronized(activeSfxJobs) { activeSfxJobs.toList().also { activeSfxJobs.clear() } }
        jobs.forEach { it.cancel() }
        val tracks = synchronized(activeSfxTracks) { activeSfxTracks.toList().also { activeSfxTracks.clear() } }
        tracks.forEach { track ->
            try {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Запускает непрерывный стерео-саундтрек слайда на базе MODE_STREAM:
     * мгновенный старт (~10 мс), тёплый аналоговый пэд + пульсирующий хрустальный перелив,
     * плавное раскрытие фильтра к кульминации и мягкий fade-out при смене слайда.
     */
    fun playSlidePad(step: Int, muted: Boolean) {
        stopMusicBed()
        if (muted) return

        val chord = slideChords[abs(step) % slideChords.size]
        val shimmer = shimmerNotes[abs(step) % shimmerNotes.size]
        val isFinale = step == slideChords.lastIndex

        val job = scope.launch {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(4096)
            val chunkFrames = 1024
            val pcm = ShortArray(chunkFrames * 2)
            var track: AudioTrack? = null

            try {
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes((minBuf * 2).coerceAtLeast(chunkFrames * 8))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()

                val detuneL = 0.9966 // ~ -5.8 центов
                val detuneR = 1.0034 // ~ +5.8 центов
                val norm = 1.0 / chord.size
                val phasesL = DoubleArray(chord.size)
                val phasesR = DoubleArray(chord.size)
                var lpL = 0.0
                var lpR = 0.0
                var duckGain = 1.0
                var sampleIndex = 0L

                val maxSeconds = if (isFinale) 24.0 else 12.5
                val maxSamples = (maxSeconds * SAMPLE_RATE).toLong()
                val stepPeriodSec = 0.34 // ~88 BPM восьмые — уютный зимний синт-пульс

                while (isActive && sampleIndex < maxSamples) {
                    val targetDuck = if (musicDucking.get()) 0.28 else 1.0
                    for (i in 0 until chunkFrames) {
                        val t = sampleIndex.toDouble() / SAMPLE_RATE
                        // Плавный fade-in и мягкое затухание в самом конце
                        val attack = (t / 0.42).coerceAtMost(1.0)
                        val tailFade = if (t > maxSeconds - 1.6) ((maxSeconds - t) / 1.6).coerceIn(0.0, 1.0) else 1.0
                        duckGain += (targetDuck - duckGain) * 0.0018

                        // Медленное «дыхание» громкости пэда
                        val breathe = 0.84 + 0.16 * sin(2.0 * PI * 0.32 * t)

                        var rawL = 0.0
                        var rawR = 0.0
                        for (idx in chord.indices) {
                            val f = chord[idx]
                            phasesL[idx] += 2.0 * PI * f * detuneL / SAMPLE_RATE
                            phasesR[idx] += 2.0 * PI * f * detuneR / SAMPLE_RATE
                            if (idx == 0) {
                                // Глубокая тёплая басовая опора
                                rawL += sin(phasesL[idx]) * 1.18
                                rawR += sin(phasesR[idx]) * 1.18
                            } else {
                                rawL += sin(phasesL[idx]) * 0.72 + triangle(phasesL[idx]) * 0.28
                                rawR += sin(phasesR[idx]) * 0.72 + triangle(phasesR[idx]) * 0.28
                            }
                        }

                        // Плавное раскрытие фильтра к моменту кульминации (1.8с) и мягкое сияние дальше
                        val cutoff = when {
                            t < 1.8 -> 420.0 + 1880.0 * (t / 1.8)
                            else -> 1350.0 + 520.0 * sin(2.0 * PI * 0.22 * (t - 1.8))
                        }
                        val dt = 1.0 / SAMPLE_RATE
                        val rc = 1.0 / (2.0 * PI * cutoff)
                        val alpha = (dt / (rc + dt)).coerceIn(0.01, 0.98)

                        lpL += alpha * (rawL * norm - lpL)
                        lpR += alpha * (rawR * norm - lpR)

                        // Нежный стерео-шиммер (арпеджированные кристальные капли после 1.5с)
                        var shimL = 0.0
                        var shimR = 0.0
                        if (t > 1.45) {
                            val st = t - 1.45
                            val pulseIdx = (st / stepPeriodSec).toInt()
                            val localT = st - pulseIdx * stepPeriodSec
                            val noteFreq = shimmer[pulseIdx % shimmer.size]
                            val noteEnv = (localT / 0.014).coerceAtMost(1.0) * exp(-localT * 6.8)
                            val shimmerIntro = ((t - 1.45) / 1.2).coerceIn(0.0, 1.0)
                            val bell = (sin(2.0 * PI * noteFreq * localT) * 0.8 + sin(2.0 * PI * noteFreq * 2.0 * localT) * 0.2) *
                                noteEnv * shimmerIntro * 0.048
                            val pan = if (pulseIdx % 2 == 0) 0.28 else 0.72
                            shimL = bell * (1.0 - pan * 0.5)
                            shimR = bell * (0.5 + pan * 0.5)
                        }

                        val master = attack * tailFade * duckGain
                        val padVol = 0.185 * breathe * master
                        pcm[i * 2] = toShortSample(lpL * padVol + shimL * master)
                        pcm[i * 2 + 1] = toShortSample(lpR * padVol + shimR * master)
                        sampleIndex++
                    }
                    track.write(pcm, 0, pcm.size)
                }

                // Мягкий fade-out буфера (80 мс) чтобы не было щелчка при остановке
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    val fadeFrames = (SAMPLE_RATE * 0.06).toInt()
                    val fadePcm = ShortArray(fadeFrames * 2)
                    val lastL = pcm[(chunkFrames - 1) * 2].toDouble()
                    val lastR = pcm[(chunkFrames - 1) * 2 + 1].toDouble()
                    for (i in 0 until fadeFrames) {
                        val k = 1.0 - (i.toDouble() / fadeFrames)
                        fadePcm[i * 2] = (lastL * k * k).toInt().toShort()
                        fadePcm[i * 2 + 1] = (lastR * k * k).toInt().toShort()
                    }
                    track.write(fadePcm, 0, fadePcm.size)
                }
            } catch (_: Exception) {
                // Игнорируем отмену или ошибки аудио-тракта
            } finally {
                track?.let { t ->
                    try {
                        t.pause()
                        t.flush()
                        t.stop()
                        t.release()
                    } catch (_: Exception) {
                    }
                }
            }
        }
        musicJob.set(job)
    }

    /** Кинематографичный восходящий Riser за ~1.1 сек до кульминации. */
    fun playRiser(muted: Boolean) {
        if (muted) return
        launchSfx {
            val durSec = 1.12
            val frames = (SAMPLE_RATE * durSec).toInt()
            val pcm = ShortArray(frames * 2)
            var lpL = 0.0
            var lpR = 0.0
            var phase = 0.0
            val rng = Random(42)

            for (i in 0 until frames) {
                val p = i.toDouble() / frames
                val env = p * p * (1.0 - (if (p > 0.92) (p - 0.92) / 0.08 else 0.0))
                val freq = 140.0 + 430.0 * p * p
                phase += 2.0 * PI * freq / SAMPLE_RATE
                val noiseL = (rng.nextDouble() * 2.0 - 1.0) * 0.34
                val noiseR = (rng.nextDouble() * 2.0 - 1.0) * 0.34
                val tone = sin(phase) * 0.54

                val cutoff = 260.0 + 3400.0 * p * p
                val alpha = ((1.0 / SAMPLE_RATE) / (1.0 / (2.0 * PI * cutoff) + 1.0 / SAMPLE_RATE)).coerceIn(0.01, 0.95)
                lpL += alpha * ((tone + noiseL) - lpL)
                lpR += alpha * ((tone + noiseR) - lpR)

                val vol = 0.13 * env
                pcm[i * 2] = toShortSample(lpL * vol)
                pcm[i * 2 + 1] = toShortSample(lpR * vol)
            }
            playStaticSfx(pcm, (durSec * 1000).toLong())
        }
    }

    /** Сочный саб-бас удар + кристальная верхняя стерео-вспышка на кульминации. */
    fun playImpact(muted: Boolean) {
        if (muted) return
        launchSfx {
            val durSec = 0.85
            val frames = (SAMPLE_RATE * durSec).toInt()
            val pcm = ShortArray(frames * 2)
            var subPhase = 0.0
            var chimePhaseL = 0.0
            var chimePhaseR = 0.0

            for (i in 0 until frames) {
                val t = i.toDouble() / SAMPLE_RATE
                val subFreq = 38.0 + 98.0 * exp(-t * 9.2)
                subPhase += 2.0 * PI * subFreq / SAMPLE_RATE
                val subEnv = (t / 0.012).coerceAtMost(1.0) * exp(-t * 4.3)
                val sub = sin(subPhase) * subEnv * 0.34

                // Кристальный верхний перелив (стерео-квинта)
                chimePhaseL += 2.0 * PI * 1046.5 / SAMPLE_RATE
                chimePhaseR += 2.0 * PI * 1567.98 / SAMPLE_RATE
                val chimeEnv = (t / 0.008).coerceAtMost(1.0) * exp(-t * 6.2)
                val sL = sub + sin(chimePhaseL) * chimeEnv * 0.072
                val sR = sub + sin(chimePhaseR) * chimeEnv * 0.072

                pcm[i * 2] = toShortSample(sL)
                pcm[i * 2 + 1] = toShortSample(sR)
            }
            playStaticSfx(pcm, (durSec * 1000).toLong())
        }
    }

    /** Деликатный воздушный звон при раскрытии нового акта/блока деталей. */
    fun playActChime(high: Boolean, muted: Boolean) {
        if (muted) return
        launchSfx {
            val durSec = 0.24
            val frames = (SAMPLE_RATE * durSec).toInt()
            val pcm = ShortArray(frames * 2)
            val fL = if (high) 880.0 else 659.25
            val fR = if (high) 1318.51 else 987.77
            for (i in 0 until frames) {
                val t = i.toDouble() / SAMPLE_RATE
                val env = (t / 0.008).coerceAtMost(1.0) * exp(-t * 16.0)
                pcm[i * 2] = toShortSample(sin(2.0 * PI * fL * t) * env * 0.055)
                pcm[i * 2 + 1] = toShortSample(sin(2.0 * PI * fR * t) * env * 0.055)
            }
            playStaticSfx(pcm, 250L)
        }
    }

    /** Деликатный хрустальный микро-тик во время разгона счётчика CountUp. */
    fun playCountTick(progress: Float, muted: Boolean) {
        if (muted) return
        launchSfx {
            val durSec = 0.045
            val frames = (SAMPLE_RATE * durSec).toInt()
            val pcm = ShortArray(frames * 2)
            val freq = 660.0 + 520.0 * progress.coerceIn(0f, 1f)
            for (i in 0 until frames) {
                val t = i.toDouble() / SAMPLE_RATE
                val env = (t / 0.003).coerceAtMost(1.0) * exp(-t * 85.0)
                val s = sin(2.0 * PI * freq * t) * env * 0.052
                val sample = toShortSample(s)
                pcm[i * 2] = sample
                pcm[i * 2 + 1] = sample
            }
            playStaticSfx(pcm, 55L)
        }
    }

    /** Мягкий направленный стерео-свуш при ручном перелистывании слайда. */
    fun playSwipeTick(forward: Boolean, muted: Boolean) {
        if (muted) return
        launchSfx {
            val durSec = 0.095
            val frames = (SAMPLE_RATE * durSec).toInt()
            val pcm = ShortArray(frames * 2)
            var phase = 0.0
            for (i in 0 until frames) {
                val p = i.toDouble() / frames
                val freq = if (forward) 360.0 + 380.0 * p else 660.0 - 300.0 * p
                phase += 2.0 * PI * freq / SAMPLE_RATE
                val env = sin(PI * p) * 0.072
                val s = sin(phase) * env
                val panL = if (forward) 0.7 + 0.3 * (1.0 - p) else 0.7 + 0.3 * p
                val panR = if (forward) 0.7 + 0.3 * p else 0.7 + 0.3 * (1.0 - p)
                pcm[i * 2] = toShortSample(s * panL)
                pcm[i * 2 + 1] = toShortSample(s * panR)
            }
            playStaticSfx(pcm, 105L)
        }
    }

    /** Панорамное кристальное арпеджио на финальном раскрытии архетипа. */
    fun playFinaleArpeggio(muted: Boolean) {
        if (muted) return
        launchSfx {
            val notes = doubleArrayOf(523.25, 659.25, 783.99, 987.77, 1174.66, 1318.51, 1567.98)
            val stepSec = 0.088
            val totalSec = notes.size * stepSec + 1.4
            val frames = (SAMPLE_RATE * totalSec).toInt()
            val pcm = ShortArray(frames * 2)

            for (nIdx in notes.indices) {
                val startFrame = (nIdx * stepSec * SAMPLE_RATE).toInt()
                val noteFrames = (1.3 * SAMPLE_RATE).toInt()
                val f = notes[nIdx]
                val pan = 0.22 + 0.56 * ((nIdx % 2).toDouble())
                val gL = 1.0 - pan * 0.55
                val gR = 0.45 + pan * 0.55

                for (j in 0 until noteFrames) {
                    val dst = startFrame + j
                    if (dst >= frames) break
                    val t = j.toDouble() / SAMPLE_RATE
                    val env = (t / 0.014).coerceAtMost(1.0) * exp(-t * 2.5)
                    val tone = (sin(2.0 * PI * f * t) * 0.76 + sin(2.0 * PI * f * 2.0 * t) * 0.24) * env * 0.098
                    val curL = pcm[dst * 2].toInt() + (tone * gL * Short.MAX_VALUE).toInt()
                    val curR = pcm[dst * 2 + 1].toInt() + (tone * gR * Short.MAX_VALUE).toInt()
                    pcm[dst * 2] = curL.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    pcm[dst * 2 + 1] = curR.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }
            playStaticSfx(pcm, (totalSec * 1000).toLong())
        }
    }

    /** Игривый двухтональный чирп Линка при бупе. */
    fun playLinkBoop(muted: Boolean) {
        if (muted) return
        launchSfx {
            val durSec = 0.22
            val frames = (SAMPLE_RATE * durSec).toInt()
            val pcm = ShortArray(frames * 2)
            var phase = 0.0
            for (i in 0 until frames) {
                val t = i.toDouble() / SAMPLE_RATE
                val freq = when {
                    t < 0.075 -> 540.0 + (t / 0.075) * 460.0
                    else -> 1000.0 - ((t - 0.075) / 0.145) * 240.0
                }
                phase += 2.0 * PI * freq / SAMPLE_RATE
                val env = (t / 0.012).coerceAtMost(1.0) * exp(-t * 11.5)
                val s = (triangle(phase) * 0.7 + sin(phase) * 0.3) * env * 0.17
                val sample = toShortSample(s)
                pcm[i * 2] = sample
                pcm[i * 2 + 1] = sample
            }
            playStaticSfx(pcm, 240L)
        }
    }

    /** Тёплая хрустальная нота при скраббинге волны 12 месяцев (пентатоника + стерео-панорама). */
    fun playScrubNote(monthIndex: Int, intensity: Float, muted: Boolean) {
        if (muted) return
        val scale = doubleArrayOf(
            261.63, 293.66, 329.63, 392.00, 440.00, 523.25,
            587.33, 659.25, 783.99, 880.00, 987.77, 1046.50,
        )
        val idx = monthIndex.coerceIn(0, scale.lastIndex)
        val freq = scale[idx]
        val pan = idx / 11.0
        val amp = 0.075 + 0.065 * intensity.coerceIn(0f, 1f)
        launchSfx {
            val durSec = 0.11
            val frames = (SAMPLE_RATE * durSec).toInt()
            val pcm = ShortArray(frames * 2)
            val gL = 1.0 - pan * 0.55
            val gR = 0.45 + pan * 0.55
            for (i in 0 until frames) {
                val t = i.toDouble() / SAMPLE_RATE
                val env = (t / 0.006).coerceAtMost(1.0) * exp(-t * 32.0)
                val tone = (sin(2.0 * PI * freq * t) * 0.75 + sin(2.0 * PI * freq * 2.0 * t) * 0.25) * env * amp
                pcm[i * 2] = toShortSample(tone * gL)
                pcm[i * 2 + 1] = toShortSample(tone * gR)
            }
            playStaticSfx(pcm, 120L)
        }
    }

    /** Короткий хрустальный шорох/треск льда при стирании инея со стекла #1. */
    fun playIceCrack(progress: Float, muted: Boolean) {
        if (muted) return
        val p = progress.coerceIn(0f, 1f)
        launchSfx {
            val durSec = 0.06
            val frames = (SAMPLE_RATE * durSec).toInt()
            val pcm = ShortArray(frames * 2)
            val rng = Random((p * 10_000).toInt() + 17)
            val pingFreq = 1850.0 + p * 950.0
            var prevL = 0.0
            var prevR = 0.0
            for (i in 0 until frames) {
                val t = i.toDouble() / SAMPLE_RATE
                val env = (t / 0.003).coerceAtMost(1.0) * exp(-t * 62.0)
                // High-pass шум для хрустального ощущения льда
                val nL = rng.nextDouble() * 2.0 - 1.0
                val nR = rng.nextDouble() * 2.0 - 1.0
                val hpL = (nL - prevL) * 0.45
                val hpR = (nR - prevR) * 0.45
                prevL = nL
                prevR = nR
                val ping = sin(2.0 * PI * pingFreq * t) * 0.42
                pcm[i * 2] = toShortSample((hpL + ping) * env * 0.11)
                pcm[i * 2 + 1] = toShortSample((hpR + ping) * env * 0.11)
            }
            playStaticSfx(pcm, 68L)
        }
    }

    /** Искрящийся звон расколовшегося ледяного стекла при открытии #1 собеседника. */
    fun playIceShatter(muted: Boolean) {
        if (muted) return
        launchSfx {
            val durSec = 0.56
            val frames = (SAMPLE_RATE * durSec).toInt()
            val pcm = ShortArray(frames * 2)
            val rng = Random(2026)
            var prevL = 0.0
            var prevR = 0.0
            for (i in 0 until frames) {
                val t = i.toDouble() / SAMPLE_RATE
                val env = (t / 0.006).coerceAtMost(1.0) * exp(-t * 6.8)
                val nL = rng.nextDouble() * 2.0 - 1.0
                val nR = rng.nextDouble() * 2.0 - 1.0
                val hpL = (nL - prevL) * exp(-t * 14.0) * 0.18
                val hpR = (nR - prevR) * exp(-t * 14.0) * 0.18
                prevL = nL
                prevR = nR
                val c1 = sin(2.0 * PI * 1318.51 * t) * 0.38
                val c2 = sin(2.0 * PI * 1760.00 * t) * 0.34
                val c3 = sin(2.0 * PI * 2093.00 * t) * 0.28
                pcm[i * 2] = toShortSample((hpL + (c1 + c3) * env * 0.18))
                pcm[i * 2 + 1] = toShortSample((hpR + (c2 + c3) * env * 0.18))
            }
            playStaticSfx(pcm, 580L)
        }
    }

    /** Игривый пузырьковый колокольчик-диад при нажатии на реакции, стикеры или пламя. */
    fun playPopChord(seed: Int, muted: Boolean) {
        if (muted) return
        val roots = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.00, 987.77)
        val f1 = roots[abs(seed) % roots.size]
        val f2 = f1 * 1.5
        launchSfx {
            val durSec = 0.15
            val frames = (SAMPLE_RATE * durSec).toInt()
            val pcm = ShortArray(frames * 2)
            var p1 = 0.0
            var p2 = 0.0
            for (i in 0 until frames) {
                val t = i.toDouble() / SAMPLE_RATE
                val env = (t / 0.008).coerceAtMost(1.0) * exp(-t * 24.0)
                val pitchUp = 1.0 + 0.06 * exp(-t * 40.0)
                p1 += 2.0 * PI * f1 * pitchUp / SAMPLE_RATE
                p2 += 2.0 * PI * f2 * pitchUp / SAMPLE_RATE
                pcm[i * 2] = toShortSample((sin(p1) * 0.65 + sin(p2) * 0.35) * env * 0.12)
                pcm[i * 2 + 1] = toShortSample((sin(p1) * 0.35 + sin(p2) * 0.65) * env * 0.12)
            }
            playStaticSfx(pcm, 165L)
        }
    }

    private fun triangle(phase: Double): Double {
        val norm = (phase / (2.0 * PI)) % 1.0
        val p = if (norm < 0.0) norm + 1.0 else norm
        return 4.0 * abs(p - 0.5) - 1.0
    }

    private fun toShortSample(v: Double): Short =
        (v.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()

    private fun launchSfx(block: suspend () -> Unit) {
        val job = scope.launch(start = CoroutineStart.LAZY) {
            block()
        }
        activeSfxJobs.add(job)
        job.invokeOnCompletion {
            activeSfxJobs.remove(job)
        }
        job.start()
    }

    private suspend fun playStaticSfx(pcm: ShortArray, durationMs: Long) {
        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            activeSfxTracks.add(track)
            track.write(pcm, 0, pcm.size)
            track.play()
            delay(durationMs + 40L)
        } catch (_: Exception) {
            // Игнорируем отмену или ошибки аудио-тракта
        } finally {
            track?.let { t ->
                activeSfxTracks.remove(t)
                try {
                    if (t.playState == AudioTrack.PLAYSTATE_PLAYING) t.stop()
                    t.release()
                } catch (_: Exception) {
                }
            }
        }
    }
}
