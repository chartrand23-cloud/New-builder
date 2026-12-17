package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

enum class SfxType {
    CHOP, MINE, PICK, DROP, BUILD, DONE, GOAL, CLICK, ERROR, POP
}

enum class WaveType {
    SINE, TRIANGLE, SQUARE, SAWTOOTH
}

class SoundEngine {
    @Volatile
    var soundOn: Boolean = true

    private val executor: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor()

    fun play(type: SfxType) {
        if (!soundOn) return
        when (type) {
            SfxType.CHOP -> tone(160f, 0.07f, WaveType.SQUARE, 0.16f, 90f)
            SfxType.MINE -> tone(620f, 0.06f, WaveType.TRIANGLE, 0.18f, 420f)
            SfxType.PICK -> tone(520f, 0.09f, WaveType.SINE, 0.18f, 780f)
            SfxType.DROP -> {
                tone(392f, 0.10f, WaveType.SINE, 0.22f)
                schedule(70L) { tone(587f, 0.14f, WaveType.SINE, 0.22f) }
            }
            SfxType.BUILD -> tone(110f, 0.22f, WaveType.TRIANGLE, 0.30f, 60f)
            SfxType.DONE -> {
                tone(523f, 0.14f, WaveType.SINE, 0.24f)
                schedule(110L) { tone(659f, 0.14f, WaveType.SINE, 0.24f) }
                schedule(220L) { tone(784f, 0.22f, WaveType.SINE, 0.24f) }
            }
            SfxType.GOAL -> {
                tone(659f, 0.15f, WaveType.SINE, 0.26f)
                schedule(130L) { tone(880f, 0.25f, WaveType.SINE, 0.26f) }
            }
            SfxType.CLICK -> tone(700f, 0.05f, WaveType.SINE, 0.14f)
            SfxType.ERROR -> tone(180f, 0.16f, WaveType.SAWTOOTH, 0.16f, 140f)
            SfxType.POP -> tone(440f, 0.10f, WaveType.SINE, 0.22f, 880f)
        }
    }

    private fun schedule(delayMs: Long, block: () -> Unit) {
        try {
            executor.schedule({
                if (soundOn) block()
            }, delayMs, TimeUnit.MILLISECONDS)
        } catch (_: Throwable) {
        }
    }

    private fun tone(
        freqStart: Float,
        durationSec: Float,
        wave: WaveType,
        volume: Float,
        freqEnd: Float? = null
    ) {
        try {
            executor.execute {
                if (!soundOn) return@execute
                playPcm(freqStart, durationSec, wave, volume, freqEnd)
            }
        } catch (_: Throwable) {
        }
    }

    private fun playPcm(
        freqStart: Float,
        durationSec: Float,
        wave: WaveType,
        volume: Float,
        freqEnd: Float?
    ) {
        val sampleRate = 22050
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val buffer = ShortArray(count)
        var phase = 0.0
        val ratio = if (freqEnd != null && freqEnd > 0f && freqStart > 0f) {
            (freqEnd / freqStart).toDouble()
        } else {
            1.0
        }

        for (i in 0 until count) {
            val u = i.toDouble() / count
            val f = freqStart * ratio.pow(u)
            phase += 2.0 * PI * f / sampleRate
            if (phase > 2.0 * PI) phase -= 2.0 * PI
            val raw = when (wave) {
                WaveType.SINE -> sin(phase)
                WaveType.SQUARE -> if (sin(phase) >= 0.0) 1.0 else -1.0
                WaveType.SAWTOOTH -> (phase / PI) - 1.0
                WaveType.TRIANGLE -> {
                    val p = phase / (2.0 * PI)
                    if (p < 0.25) p * 4.0 else if (p < 0.75) 2.0 - p * 4.0 else p * 4.0 - 4.0
                }
            }
            // Fast attack, exponential decay
            val attack = (i / (sampleRate * 0.005)).coerceAtMost(1.0)
            val env = exp(-4.5 * u) * attack
            val sample = (raw * env * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buffer[i] = sample.toShort()
        }

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(count * 2)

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
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(minBuf.coerceAtLeast(count * 2))
            .build()

        try {
            track.write(buffer, 0, count)
            track.play()
            Thread.sleep((durationSec * 1000).toLong() + 25L)
        } catch (_: Throwable) {
        } finally {
            try {
                track.stop()
            } catch (_: Throwable) {
            }
            track.release()
        }
    }

    fun release() {
        executor.shutdownNow()
    }
}
