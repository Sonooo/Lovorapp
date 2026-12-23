package com.example.data.p2p

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SoundAndHaptics {

    fun triggerSoftPulse(context: Context) {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(
                        VibrationEffect.createWaveform(
                            longArrayOf(0, 70, 50, 120),
                            intArrayOf(0, 120, 0, 190),
                            -1
                        )
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 70, 50, 120), -1)
                }
            }
        }
    }

    suspend fun playWarmChime() = withContext(Dispatchers.Default) {
        runCatching {
            val sampleRate = 22050
            val durationSec = 0.85
            val numSamples = (sampleRate * durationSec).toInt()
            val samples = ShortArray(numSamples)
            // Soft warm major chord (C5 + E5 + G5 + B5)
            val freqs = doubleArrayOf(523.25, 659.25, 783.99, 987.77)

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val attack = (t / 0.04).coerceAtMost(1.0)
                val decay = exp(-3.4 * t)
                val env = attack * decay
                var value = 0.0
                for ((idx, f) in freqs.withIndex()) {
                    val weight = if (idx == 0) 0.42 else 0.2
                    value += weight * sin(2.0 * PI * f * t)
                }
                samples[i] = (value * env * Short.MAX_VALUE * 0.6).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }

            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(numSamples * 2)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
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
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((durationSec * 1000).toLong() + 80L)
            track.stop()
            track.release()
        }
    }
}
