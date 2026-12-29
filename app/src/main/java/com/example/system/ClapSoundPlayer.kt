package com.example.system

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
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates and plays a warm, multi-hand clapping applause effect on a background thread
 * with zero bundled large audio binaries or network dependency.
 */
object ClapSoundPlayer {
    private const val SAMPLE_RATE = 44100
    private const val DURATION_SECONDS = 1.65

    @Volatile
    private var cachedPcm: ShortArray? = null

    fun playApplause(context: Context, withHaptic: Boolean = true) {
        if (withHaptic) triggerCelebrationHaptic(context)

        CoroutineScope(Dispatchers.Default).launch {
            try {
                val pcm = cachedPcm ?: synthesizeApplausePcm().also { cachedPcm = it }
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val bufferSizeBytes = maxOf(minBuf, pcm.size * 2)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(SAMPLE_RATE)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSizeBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                val sleepMs = (DURATION_SECONDS * 1000).toLong() + 150L
                Thread.sleep(sleepMs)
                track.stop()
                track.release()
            } catch (_: Exception) {
                // Gracefully ignore if audio output is unavailable in headless/emulator environment
            }
        }
    }

    private fun synthesizeApplausePcm(): ShortArray {
        val totalSamples = (SAMPLE_RATE * DURATION_SECONDS).toInt()
        val mix = DoubleArray(totalSamples)
        val rng = Random(2026)

        // Simulate 4 enthusiastic pairs of hands clapping at slightly varied timings & pitches
        val handSchedules = listOf(
            listOf(0.02, 0.21, 0.40, 0.59, 0.78, 0.99, 1.22) to 1.0,
            listOf(0.09, 0.29, 0.50, 0.70, 0.91, 1.13, 1.37) to 0.85,
            listOf(0.14, 0.34, 0.54, 0.75, 0.96, 1.19) to 0.75,
            listOf(0.06, 0.25, 0.46, 0.65, 0.86, 1.08, 1.31) to 0.70
        )

        handSchedules.forEachIndexed { handIdx, (times, baseGain) ->
            val centerFreq = 1050.0 + handIdx * 240.0
            times.forEachIndexed { hitIdx, startSec ->
                val startIdx = (startSec * SAMPLE_RATE).toInt()
                val clapLen = (0.095 * SAMPLE_RATE).toInt()
                // Taper applause energy slightly near the end
                val envFade = 1.0 - (hitIdx.toDouble() / (times.size + 1.5)) * 0.42
                val jitter = 0.88 + rng.nextDouble() * 0.24
                val gain = baseGain * envFade * jitter

                var lp = 0.0
                var hpPrev = 0.0
                var lastNoise = 0.0
                for (i in 0 until clapLen) {
                    val idx = startIdx + i
                    if (idx >= totalSamples) break
                    val t = i.toDouble() / SAMPLE_RATE

                    // Classic hand-clap double-bounce envelope for authentic snap
                    val mainBurst = exp(-t * 48.0)
                    val slapBounce = if (t in 0.008..0.035) {
                        0.45 * exp(-(t - 0.008) * 110.0)
                    } else 0.0
                    val envelope = (mainBurst + slapBounce) * (if (i < 45) i / 45.0 else 1.0)

                    val noise = rng.nextDouble() * 2.0 - 1.0
                    // Simple bandpass shaping around palm resonance (~1-1.8 kHz)
                    val hp = 0.82 * (hpPrev + noise - lastNoise)
                    hpPrev = hp
                    lastNoise = noise
                    lp = lp * 0.62 + hp * 0.38

                    // Subtle hollow palm pop
                    val bodyPop = sin(2.0 * PI * centerFreq * 0.52 * t) * exp(-t * 95.0) * 0.16

                    mix[idx] += (lp * 0.84 + bodyPop) * envelope * gain
                }
            }
        }

        // Normalize gently to prevent clipping
        val peak = mix.maxOfOrNull { kotlin.math.abs(it) }?.coerceAtLeast(0.01) ?: 1.0
        val scale = (Short.MAX_VALUE * 0.72) / peak
        return ShortArray(totalSamples) { i ->
            val v = (mix[i] * scale).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            v.toShort()
        }
    }

    private fun triggerCelebrationHaptic(context: Context) {
        try {
            val pattern = longArrayOf(0, 45, 55, 65)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(VibratorManager::class.java)
                vm?.defaultVibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createWaveform(pattern, -1))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(pattern, -1)
                }
            }
        } catch (_: Exception) {
            // Ignore if vibrator unavailable
        }
    }
}
