package com.example.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.SoundProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates synthetic tactile key clicks via AudioTrack without external audio files
 * and dispatches short VibrationEffect haptics safely without leaking native audio tracks.
 */
class FeedbackEngine(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050
    private val cache = mutableMapOf<SoundProfile, ShortArray>()
    private val activeTracks = AtomicInteger(0)

    @Suppress("DEPRECATION")
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    fun performKeyFeedback(
        soundProfile: SoundProfile,
        volume: Float,
        vibrationEnabled: Boolean,
        vibrationMs: Int,
        isSpecialKey: Boolean = false
    ) {
        if (vibrationEnabled && vibrationMs > 0) {
            triggerHaptic(vibrationMs.coerceIn(5, 40), isSpecialKey)
        }
        if (soundProfile != SoundProfile.SILENT && volume > 0.01f) {
            playSound(soundProfile, volume.coerceIn(0f, 1f), isSpecialKey)
        }
    }

    fun previewSound(soundProfile: SoundProfile, volume: Float) {
        if (soundProfile != SoundProfile.SILENT && volume > 0.01f) {
            playSound(soundProfile, volume.coerceIn(0f, 1f), false)
        }
    }

    private fun triggerHaptic(durationMs: Int, isSpecialKey: Boolean) {
        try {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = if (isSpecialKey) 190 else 135
                v.vibrate(VibrationEffect.createOneShot(durationMs.toLong(), amp))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs.toLong())
            }
        } catch (_: Throwable) {
            // Safe no-op on devices without haptic hardware or permissions
        }
    }

    private fun playSound(profile: SoundProfile, volume: Float, isSpecialKey: Boolean) {
        if (activeTracks.get() >= MAX_CONCURRENT_TRACKS) return
        scope.launch {
            if (activeTracks.incrementAndGet() > MAX_CONCURRENT_TRACKS) {
                activeTracks.decrementAndGet()
                return@launch
            }
            var track: AudioTrack? = null
            try {
                val basePcm = synchronized(cache) {
                    cache.getOrPut(profile) { synthesize(profile) }
                }
                val gain = if (isSpecialKey) volume * 0.9f else volume * 0.72f
                val scaled = ShortArray(basePcm.size) { i ->
                    (basePcm[i] * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                val byteSize = scaled.size * 2
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBuf <= 0) return@launch
                val bufferSize = minBuf.coerceAtLeast(byteSize)
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(scaled, 0, scaled.size)
                track.play()
                val sleepMs = (scaled.size * 1000L / sampleRate) + 35L
                delay(sleepMs)
            } catch (_: Throwable) {
                // Ignore audio output errors gracefully
            } finally {
                runCatching { track?.stop() }
                runCatching { track?.release() }
                activeTracks.decrementAndGet()
            }
        }
    }

    private fun synthesize(profile: SoundProfile): ShortArray {
        val rng = Random(42)
        val durationSec = when (profile) {
            SoundProfile.SILENT -> 0.01
            SoundProfile.SOFT_CLICK -> 0.022
            SoundProfile.MECHANICAL -> 0.036
            SoundProfile.MEMBRANE -> 0.030
            SoundProfile.TYPEWRITER -> 0.052
        }
        val count = (sampleRate * durationSec).toInt()
        val data = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val sample = when (profile) {
                SoundProfile.SILENT -> 0.0
                SoundProfile.SOFT_CLICK -> {
                    val env = exp(-t * 210.0)
                    (sin(2 * PI * 1450.0 * t) * 0.55 + (rng.nextDouble() * 2 - 1) * 0.18) * env
                }
                SoundProfile.MECHANICAL -> {
                    val click = if (t < 0.008) exp(-t * 500.0) * (sin(2 * PI * 3200.0 * t) * 0.65 + (rng.nextDouble() * 2 - 1) * 0.45) else 0.0
                    val thock = exp(-t * 140.0) * sin(2 * PI * 420.0 * t) * 0.55
                    (click + thock).coerceIn(-1.0, 1.0)
                }
                SoundProfile.MEMBRANE -> {
                    val env = exp(-t * 155.0)
                    (sin(2 * PI * 260.0 * t) * 0.65 + sin(2 * PI * 520.0 * t) * 0.22 + (rng.nextDouble() * 2 - 1) * 0.08) * env
                }
                SoundProfile.TYPEWRITER -> {
                    val strike = exp(-t * 280.0) * (rng.nextDouble() * 2 - 1) * 0.72
                    val ping = exp(-t * 95.0) * sin(2 * PI * 2150.0 * t) * 0.28
                    val body = exp(-t * 130.0) * sin(2 * PI * 680.0 * t) * 0.38
                    (strike + ping + body).coerceIn(-1.0, 1.0)
                }
            }
            data[i] = (sample * Short.MAX_VALUE * 0.85).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return data
    }

    companion object {
        private const val MAX_CONCURRENT_TRACKS = 3
    }
}
