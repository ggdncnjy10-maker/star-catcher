package com.starhunter.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural sound effects generator using AudioTrack.
 * Requires no external audio assets and fails silently on restricted devices.
 */
class SoundEffects {
    private val sampleRate = 22050
    private val starPcm = generateToneSequence(
        frequencies = listOf(880.0, 1318.5),
        durationsSec = listOf(0.055, 0.09),
        volume = 0.28f
    )
    private val brightStarPcm = generateToneSequence(
        frequencies = listOf(1046.5, 1318.5, 1760.0),
        durationsSec = listOf(0.05, 0.05, 0.14),
        volume = 0.30f
    )
    private val bombPcm = generateExplosion(durationSec = 0.36, volume = 0.45f)

    @Volatile
    var enabled: Boolean = true

    fun playStar() {
        if (enabled) playPcm(starPcm)
    }

    fun playBrightStar() {
        if (enabled) playPcm(brightStarPcm)
    }

    fun playBomb() {
        if (enabled) playPcm(bombPcm)
    }

    private fun playPcm(pcm: ShortArray) {
        Thread {
            try {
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                val sleepMs = (pcm.size * 1000L / sampleRate) + 40L
                Thread.sleep(sleepMs)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Ignore audio errors on devices/emulators without audio output
            }
        }.start()
    }

    private fun generateToneSequence(
        frequencies: List<Double>,
        durationsSec: List<Double>,
        volume: Float
    ): ShortArray {
        val totalSamples = durationsSec.sumOf { (it * sampleRate).toInt() }
        val output = ShortArray(totalSamples)
        var offset = 0
        for (i in frequencies.indices) {
            val freq = frequencies[i]
            val count = (durationsSec[i] * sampleRate).toInt()
            for (s in 0 until count) {
                val t = s.toDouble() / sampleRate
                val progress = s.toDouble() / count
                val envelope = (1.0 - progress) * if (s < 60) s / 60.0 else 1.0
                val wave = sin(2.0 * PI * freq * t) + 0.25 * sin(4.0 * PI * freq * t)
                val sample = (wave * envelope * volume * Short.MAX_VALUE * 0.7)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                output[offset + s] = sample.toShort()
            }
            offset += count
        }
        return output
    }

    private fun generateExplosion(durationSec: Double, volume: Float): ShortArray {
        val count = (durationSec * sampleRate).toInt()
        val output = ShortArray(count)
        var lowFreqPhase = 0.0
        for (s in 0 until count) {
            val t = s.toDouble() / sampleRate
            val env = exp(-t * 8.5)
            val freq = 140.0 * exp(-t * 3.5) + 38.0
            lowFreqPhase += 2.0 * PI * freq / sampleRate
            val rumble = sin(lowFreqPhase)
            val noise = Random.nextDouble(-1.0, 1.0)
            val mixed = (rumble * 0.6 + noise * 0.4) * env * volume
            output[s] = (mixed * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return output
    }
}
