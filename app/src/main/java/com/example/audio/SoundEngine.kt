package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural sound effects, soft ambient music, and haptic engine using AudioTrack.
 * Generates tactile wooden dice clacks, pawn hops, brass capture chimes, gentle harp music,
 * and victory fanfares offline without requiring external audio asset files.
 */
class SoundEngine(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050

    var soundEnabled: Boolean = true
    var musicEnabled: Boolean = true
        set(value) {
            field = value
            if (value) startMusic() else stopMusic()
        }
    var hapticsEnabled: Boolean = true

    @Volatile
    private var musicJob: Job? = null
    @Volatile
    private var musicTrack: AudioTrack? = null

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    fun playDiceRoll() {
        haptic(28, 120)
        if (!soundEnabled) return
        scope.launch {
            val samples = ShortArray((sampleRate * 0.28f).toInt())
            val clacks = listOf(0.01f, 0.06f, 0.11f, 0.17f, 0.22f)
            for (tSec in clacks) {
                val start = (tSec * sampleRate).toInt()
                val baseFreq = 260f + Random.nextFloat() * 190f
                val dur = (0.04f * sampleRate).toInt()
                for (i in 0 until dur) {
                    val idx = start + i
                    if (idx >= samples.size) break
                    val t = i.toFloat() / sampleRate
                    val env = exp(-t * 95f)
                    val tone = sin(2.0 * PI * baseFreq * t) * 0.55 +
                        sin(2.0 * PI * baseFreq * 2.4 * t) * 0.25 +
                        (Random.nextDouble() - 0.5) * 0.45
                    val v = (samples[idx] + tone * env * 14000).toInt().coerceIn(-32000, 32000)
                    samples[idx] = v.toShort()
                }
            }
            playPcm(samples)
        }
    }

    fun playPawnStep() {
        haptic(14, 70)
        if (!soundEnabled) return
        scope.launch {
            val dur = (sampleRate * 0.055f).toInt()
            val samples = ShortArray(dur)
            for (i in 0 until dur) {
                val t = i.toFloat() / sampleRate
                val env = exp(-t * 78f)
                val freq = 390f - t * 900f
                val tone = sin(2.0 * PI * freq * t) * env * 0.65
                samples[i] = (tone * 18000).toInt().coerceIn(-32000, 32000).toShort()
            }
            playPcm(samples)
        }
    }

    fun playCapture() {
        haptic(75, 220)
        if (!soundEnabled) return
        scope.launch {
            playChordSequence(listOf(523.25 to 0.0, 659.25 to 0.05, 392.0 to 0.11, 261.63 to 0.17), 0.34f, 0.7f)
        }
    }

    fun playHomeUnlock() {
        haptic(55, 190)
        if (!soundEnabled) return
        scope.launch {
            playChordSequence(listOf(523.25 to 0.0, 659.25 to 0.08, 783.99 to 0.16, 1046.5 to 0.24), 0.48f, 0.65f)
        }
    }

    fun playReachedHome() {
        haptic(45, 180)
        if (!soundEnabled) return
        scope.launch {
            playChordSequence(listOf(587.33 to 0.0, 739.99 to 0.07, 880.0 to 0.14), 0.38f, 0.6f)
        }
    }

    fun playVictoryFanfare() {
        haptic(120, 255)
        if (!soundEnabled) return
        scope.launch {
            playChordSequence(
                listOf(
                    523.25 to 0.0,
                    659.25 to 0.1,
                    783.99 to 0.2,
                    1046.5 to 0.32,
                    783.99 to 0.46,
                    1046.5 to 0.56
                ),
                0.85f,
                0.75f
            )
        }
    }

    fun playRocket() {
        haptic(60, 210)
        if (!soundEnabled) return
        scope.launch {
            val dur = (sampleRate * 0.42f).toInt()
            val samples = ShortArray(dur)
            for (i in 0 until dur) {
                val t = i.toFloat() / sampleRate
                val freq = 220f + t * 1450f
                val env = (t / 0.03f).coerceAtMost(1f) * exp(-t * 3.8f)
                val whoosh = sin(2.0 * PI * freq * t) * 0.55 +
                    (Random.nextDouble() - 0.5) * 0.38 * exp(-t * 2.8f)
                samples[i] = (whoosh * env * 20000).toInt().coerceIn(-32000, 32000).toShort()
            }
            playPcm(samples)
        }
    }

    fun playShield() {
        haptic(38, 150)
        if (!soundEnabled) return
        scope.launch {
            playChordSequence(listOf(659.25 to 0.0, 987.77 to 0.04, 1318.5 to 0.09), 0.38f, 0.65f)
        }
    }

    fun playBomb() {
        haptic(110, 255)
        if (!soundEnabled) return
        scope.launch {
            val dur = (sampleRate * 0.38f).toInt()
            val samples = ShortArray(dur)
            for (i in 0 until dur) {
                val t = i.toFloat() / sampleRate
                val env = exp(-t * 8.5f)
                val boomFreq = 130f * exp(-t * 5.2f) + 38f
                val boom = sin(2.0 * PI * boomFreq * t) * 0.72 +
                    (Random.nextDouble() - 0.5) * 0.58 * exp(-t * 14f)
                samples[i] = (boom * env * 26000).toInt().coerceIn(-32000, 32000).toShort()
            }
            playPcm(samples)
        }
    }

    fun playFreeze() {
        haptic(45, 160)
        if (!soundEnabled) return
        scope.launch {
            playChordSequence(listOf(1567.98 to 0.0, 1318.5 to 0.06, 1046.5 to 0.12, 880.0 to 0.18), 0.42f, 0.55f)
        }
    }

    fun playSwap() {
        haptic(48, 180)
        if (!soundEnabled) return
        scope.launch {
            val dur = (sampleRate * 0.30f).toInt()
            val samples = ShortArray(dur)
            for (i in 0 until dur) {
                val t = i.toFloat() / sampleRate
                val phase = (t / 0.30f)
                val freq = if (phase < 0.5f) 320f + phase * 900f else 1120f - (phase - 0.5f) * 1100f
                val env = sin(PI * phase).toFloat().coerceAtLeast(0f)
                val wave = sin(2.0 * PI * freq * t) * 0.7 + sin(2.0 * PI * freq * 1.5 * t) * 0.2
                samples[i] = (wave * env * 19000).toInt().coerceIn(-32000, 32000).toShort()
            }
            playPcm(samples)
        }
    }

    fun playLuckyDice() {
        haptic(52, 195)
        if (!soundEnabled) return
        scope.launch {
            playChordSequence(
                listOf(523.25 to 0.0, 659.25 to 0.05, 783.99 to 0.10, 1046.5 to 0.15, 1318.5 to 0.20),
                0.48f,
                0.68f
            )
        }
    }

    fun playChessMove() {
        haptic(16, 85)
        if (!soundEnabled) return
        scope.launch {
            val dur = (sampleRate * 0.065f).toInt()
            val samples = ShortArray(dur)
            for (i in 0 until dur) {
                val t = i.toFloat() / sampleRate
                val env = exp(-t * 90f)
                val body = sin(2.0 * PI * 210.0 * t) * 0.6 +
                    sin(2.0 * PI * 480.0 * t) * 0.25 +
                    (Random.nextDouble() - 0.5) * 0.22
                samples[i] = (body * env * 19000).toInt().coerceIn(-32000, 32000).toShort()
            }
            playPcm(samples)
        }
    }

    fun playChessCapture() {
        haptic(42, 165)
        if (!soundEnabled) return
        scope.launch {
            val dur = (sampleRate * 0.11f).toInt()
            val samples = ShortArray(dur)
            for (i in 0 until dur) {
                val t = i.toFloat() / sampleRate
                val env = exp(-t * 58f)
                val thud = sin(2.0 * PI * (185.0 - t * 320.0) * t) * 0.65 +
                    sin(2.0 * PI * 640.0 * t) * exp(-t * 140f) * 0.35 +
                    (Random.nextDouble() - 0.5) * 0.35 * exp(-t * 120f)
                samples[i] = (thud * env * 23000).toInt().coerceIn(-32000, 32000).toShort()
            }
            playPcm(samples)
        }
    }

    fun playChessCastle() {
        haptic(32, 120)
        if (!soundEnabled) return
        scope.launch {
            val samples = ShortArray((sampleRate * 0.22f).toInt())
            val clacks = listOf(0.0f, 0.095f)
            for (offset in clacks) {
                val start = (offset * sampleRate).toInt()
                val dur = (0.06f * sampleRate).toInt()
                for (i in 0 until dur) {
                    val idx = start + i
                    if (idx >= samples.size) break
                    val t = i.toFloat() / sampleRate
                    val env = exp(-t * 88f)
                    val tone = sin(2.0 * PI * 240.0 * t) * 0.6 + sin(2.0 * PI * 520.0 * t) * 0.25
                    samples[idx] = (samples[idx] + tone * env * 18000).toInt().coerceIn(-32000, 32000).toShort()
                }
            }
            playPcm(samples)
        }
    }

    fun playChessCheck() {
        haptic(55, 195)
        if (!soundEnabled) return
        scope.launch {
            playChordSequence(listOf(659.25 to 0.0, 987.77 to 0.06), 0.28f, 0.65f)
        }
    }

    fun playChessSuccess() {
        haptic(35, 150)
        if (!soundEnabled) return
        scope.launch {
            playChordSequence(listOf(523.25 to 0.0, 659.25 to 0.06, 783.99 to 0.12), 0.34f, 0.6f)
        }
    }

    private fun playChordSequence(notes: List<Pair<Double, Double>>, totalSec: Float, volume: Float) {
        val samples = ShortArray((sampleRate * totalSec).toInt())
        for ((freq, offsetSec) in notes) {
            val start = (offsetSec * sampleRate).toInt()
            val noteLen = (0.28f * sampleRate).toInt()
            for (i in 0 until noteLen) {
                val idx = start + i
                if (idx >= samples.size) break
                val t = i.toFloat() / sampleRate
                val attack = (t / 0.008f).coerceAtMost(1f)
                val decay = exp(-t * 9.5f)
                val env = attack * decay
                val wave = sin(2.0 * PI * freq * t) * 0.72 + sin(2.0 * PI * freq * 2.0 * t) * 0.22
                val added = (samples[idx] + wave * env * 13000 * volume).toInt().coerceIn(-32000, 32000)
                samples[idx] = added.toShort()
            }
        }
        playPcm(samples)
    }

    private fun playPcm(samples: ShortArray) {
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            val track = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * 2)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L / sampleRate) + 40L)
            track.stop()
            track.release()
        } catch (_: Exception) {
            // Audio device unavailable in headless environments
        }
    }

    fun startMusic() {
        if (!musicEnabled || musicJob?.isActive == true) return
        musicJob = scope.launch {
            try {
                // Soft, relaxing C-major pentatonic plucked royal motif (8 bars, very gentle volume)
                val notes = doubleArrayOf(
                    261.63, 329.63, 392.00, 523.25,
                    293.66, 392.00, 440.00, 587.33,
                    261.63, 329.63, 440.00, 392.00,
                    220.00, 261.63, 329.63, 392.00
                )
                val beatSec = 0.58f
                val totalSamples = (sampleRate * beatSec * notes.size).toInt()
                val pcm = ShortArray(totalSamples)
                for (n in notes.indices) {
                    val start = (n * beatSec * sampleRate).toInt()
                    val freq = notes[n]
                    val noteLen = (beatSec * 1.45f * sampleRate).toInt()
                    for (i in 0 until noteLen) {
                        val idx = (start + i) % totalSamples
                        val t = i.toFloat() / sampleRate
                        val attack = (t / 0.025f).coerceAtMost(1f)
                        val decay = exp(-t * 3.2f)
                        val env = attack * decay
                        val wave = sin(2.0 * PI * freq * t) * 0.65 +
                            sin(2.0 * PI * freq * 0.5 * t) * 0.25 +
                            sin(2.0 * PI * freq * 2.0 * t) * 0.10
                        val mixed = (pcm[idx] + wave * env * 2100).toInt().coerceIn(-30000, 30000)
                        pcm[idx] = mixed.toShort()
                    }
                }
                while (isActive && musicEnabled) {
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                    val format = AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                    val track = AudioTrack.Builder()
                        .setAudioAttributes(attrs)
                        .setAudioFormat(format)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .setBufferSizeInBytes(pcm.size * 2)
                        .build()
                    musicTrack = track
                    track.write(pcm, 0, pcm.size)
                    track.setLoopPoints(0, pcm.size, -1)
                    track.play()
                    while (isActive && musicEnabled) {
                        delay(400L)
                    }
                    track.stop()
                    track.release()
                    musicTrack = null
                }
            } catch (_: Exception) {
                // Safe no-op in headless/audio-less environments
            }
        }
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
        val track = musicTrack
        musicTrack = null
        try {
            track?.stop()
            track?.release()
        } catch (_: Exception) {
            // Safe no-op
        }
    }

    private fun haptic(durationMs: Long, amplitude: Int) {
        if (!hapticsEnabled) return
        try {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        } catch (_: Exception) {
            // Safe no-op if haptics unsupported
        }
    }
}
