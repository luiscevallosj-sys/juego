package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class SoundEffects {
    private val executor = Executors.newSingleThreadExecutor()
    @Volatile
    var enabled: Boolean = true

    fun playJump() = playTone(startFreq = 260f, endFreq = 580f, durationMs = 110, volume = 0.22f, wave = Wave.TRIANGLE)
    fun playFlap() = playTone(startFreq = 320f, endFreq = 690f, durationMs = 120, volume = 0.20f, wave = Wave.SINE)
    fun playFireball() = playTone(startFreq = 520f, endFreq = 160f, durationMs = 130, volume = 0.25f, wave = Wave.NOISE_MIX)
    fun playCrushSlam() = playTone(startFreq = 150f, endFreq = 45f, durationMs = 210, volume = 0.35f, wave = Wave.NOISE_MIX)
    fun playHit() = playTone(startFreq = 210f, endFreq = 90f, durationMs = 85, volume = 0.24f, wave = Wave.SQUARE)
    fun playPickup() = playTone(startFreq = 520f, endFreq = 880f, durationMs = 140, volume = 0.22f, wave = Wave.SINE)
    fun playBossRoar() = playTone(startFreq = 130f, endFreq = 60f, durationMs = 340, volume = 0.36f, wave = Wave.NOISE_MIX)
    fun playVictory() = playTone(startFreq = 440f, endFreq = 880f, durationMs = 320, volume = 0.28f, wave = Wave.TRIANGLE)

    private enum class Wave { SINE, SQUARE, TRIANGLE, NOISE_MIX }

    private fun playTone(
        startFreq: Float,
        endFreq: Float,
        durationMs: Int,
        volume: Float,
        wave: Wave
    ) {
        if (!enabled) return
        executor.execute {
            try {
                val sampleRate = 22050
                val sampleCount = (sampleRate * durationMs) / 1000
                val buffer = ShortArray(sampleCount)
                var phase = 0.0
                for (i in 0 until sampleCount) {
                    val t = i.toFloat() / sampleCount
                    val freq = startFreq + (endFreq - startFreq) * t
                    phase += 2.0 * PI * freq / sampleRate
                    val env = (1f - t)
                    val raw = when (wave) {
                        Wave.SINE -> sin(phase).toFloat()
                        Wave.SQUARE -> if (sin(phase) >= 0) 0.7f else -0.7f
                        Wave.TRIANGLE -> (2.0 / PI * kotlin.math.asin(sin(phase))).toFloat()
                        Wave.NOISE_MIX -> (sin(phase).toFloat() * 0.55f) + ((Random.nextFloat() * 2f - 1f) * 0.45f)
                    }
                    val sample = (raw * env * volume * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    buffer[i] = sample.toShort()
                }
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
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
                    .setBufferSizeInBytes(maxOf(minBuf, buffer.size * 2))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(buffer, 0, buffer.size)
                track.play()
                Thread.sleep(durationMs.toLong() + 30L)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Audio safely ignored on restricted devices
            }
        }
    }

    fun release() {
        executor.shutdownNow()
    }
}
