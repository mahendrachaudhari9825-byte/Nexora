package com.example.data.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

private const val TAG = "LampSoundEngine"
private const val SAMPLE_RATE = 44100

/**
 * Synthesizes tactile pull-chain mechanical switch clicks, warm harmonic lamp chimes,
 * and focus-timer completion bells in memory using PCM AudioTrack.
 */
@Singleton
class LampSoundEngine @Inject constructor() {
    private val audioScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val lightOnBuffer: ShortArray by lazy { synthesizeLampToggle(turningLightOn = true) }
    private val lightOffBuffer: ShortArray by lazy { synthesizeLampToggle(turningLightOn = false) }
    private val focusCompleteBuffer: ShortArray by lazy { synthesizeFocusCompleteBell() }
    private val gongStrikeBuffer: ShortArray by lazy { synthesizeGongStrike() }
    private val mechanicalClickBuffer: ShortArray by lazy { synthesizeMechanicalClick() }

    fun playLampToggle(turningDarkModeOn: Boolean) {
        val pcm = if (turningDarkModeOn) lightOffBuffer else lightOnBuffer
        audioScope.launch { playPcm(pcm) }
    }

    fun playFocusComplete() {
        audioScope.launch { playPcm(focusCompleteBuffer) }
    }

    fun playGongStrike() {
        audioScope.launch { playPcm(gongStrikeBuffer) }
    }

    fun playOrbChime(semitoneOffset: Int = 0) {
        audioScope.launch {
            val pcm = synthesizeOrbChime(semitoneOffset)
            playPcm(pcm)
        }
    }

    fun playMechanicalClick() {
        audioScope.launch { playPcm(mechanicalClickBuffer) }
    }

    private fun playPcm(samples: ShortArray) {
        var track: AudioTrack? = null
        try {
            val byteSize = samples.size * 2
            val minBuffer = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(byteSize)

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
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuffer)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()

            val durationMs = (samples.size * 1000L / SAMPLE_RATE) + 45L
            Thread.sleep(durationMs)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to play sound effect: ${e.message}")
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun synthesizeLampToggle(turningLightOn: Boolean): ShortArray {
        val durationSec = 0.36
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(totalSamples)
        val rng = Random(if (turningLightOn) 77 else 33)

        val click1Start = 0.0
        val click2Start = 0.042
        val chimeStart = 0.056

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var sample = 0.0

            if (t >= click1Start && t < click1Start + 0.022) {
                val dt = t - click1Start
                val env = exp(-dt * 290.0)
                val body = sin(2.0 * PI * (if (turningLightOn) 2150.0 else 1720.0) * dt)
                val snap = (rng.nextDouble() * 2.0 - 1.0) * 0.42
                sample += (body * 0.52 + snap) * env * 0.72
            }

            if (t >= click2Start && t < click2Start + 0.026) {
                val dt = t - click2Start
                val env = exp(-dt * 240.0)
                val latch = sin(2.0 * PI * (if (turningLightOn) 3100.0 else 1340.0) * dt)
                val clickNoise = (rng.nextDouble() * 2.0 - 1.0) * 0.35
                sample += (latch * 0.65 + clickNoise) * env * 0.85
            }

            if (t >= chimeStart) {
                val dt = t - chimeStart
                val attack = (1.0 - exp(-dt * 95.0))
                val decay = exp(-dt * (if (turningLightOn) 11.5 else 13.0))
                val env = attack * decay

                val chime = if (turningLightOn) {
                    0.48 * sin(2.0 * PI * 659.25 * dt) +
                        0.32 * sin(2.0 * PI * 987.77 * dt) +
                        0.18 * sin(2.0 * PI * 1318.51 * dt)
                } else {
                    0.54 * sin(2.0 * PI * 329.63 * dt) +
                        0.30 * sin(2.0 * PI * 246.94 * dt) +
                        0.14 * sin(2.0 * PI * 493.88 * dt)
                }
                sample += chime * env * 0.42
            }

            out[i] = (sample.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeFocusCompleteBell(): ShortArray {
        val durationSec = 0.75
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(totalSamples)
        val notes = listOf(0.0 to 523.25, 0.14 to 659.25, 0.28 to 783.99) // C5 -> E5 -> G5

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var sample = 0.0
            for ((start, freq) in notes) {
                if (t >= start) {
                    val dt = t - start
                    val env = (1.0 - exp(-dt * 120.0)) * exp(-dt * 6.5)
                    sample += (0.65 * sin(2.0 * PI * freq * dt) + 0.25 * sin(2.0 * PI * freq * 2.0 * dt)) * env * 0.35
                }
            }
            out[i] = (sample.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeGongStrike(): ShortArray {
        val durationSec = 1.35
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(totalSamples)
        val rng = Random(42)

        // Resonant brass gong: fundamental around 216Hz, sub-tone 108Hz, inharmonic brass partials
        val fundamental = 216.0
        val partials = listOf(
            fundamental * 0.5 to 0.45,   // Deep resonant sub
            fundamental to 0.60,         // Main strike
            fundamental * 1.58 to 0.35,  // Brass inharmonic 1
            fundamental * 2.32 to 0.25,  // Brass inharmonic 2
            fundamental * 3.76 to 0.18,  // Shimmer overtone
            fundamental * 5.12 to 0.10   // Metallic edge
        )

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var sample = 0.0

            // Initial strike transient (mallet impact)
            if (t < 0.035) {
                val impactEnv = exp(-t * 220.0)
                val noise = (rng.nextDouble() * 2.0 - 1.0) * 0.4
                val thud = sin(2.0 * PI * 92.0 * t) * 0.7
                sample += (thud + noise) * impactEnv * 0.5
            }

            // Resonant ringing body
            val attack = (1.0 - exp(-t * 90.0))
            for ((freq, weight) in partials) {
                // Higher partials decay faster than fundamental
                val decayRate = 2.4 + (freq / fundamental) * 1.8
                val env = attack * exp(-t * decayRate)
                // Slight phase beating / shimmer
                val beat = 1.0 + 0.12 * sin(2.0 * PI * 3.5 * t)
                sample += weight * sin(2.0 * PI * freq * t) * env * beat
            }

            out[i] = (sample.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeOrbChime(semitoneOffset: Int): ShortArray {
        val durationSec = 0.55
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(totalSamples)

        // Pentatonic base: A5 (880 Hz) shifted by semitone
        val baseFreq = 880.0 * Math.pow(2.0, semitoneOffset / 12.0)
        val harmonics = listOf(baseFreq to 0.65, baseFreq * 2.0 to 0.25, baseFreq * 3.0 to 0.12)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var sample = 0.0
            val env = (1.0 - exp(-t * 180.0)) * exp(-t * 7.5)

            for ((freq, weight) in harmonics) {
                sample += weight * sin(2.0 * PI * freq * t) * env
            }
            out[i] = (sample.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeMechanicalClick(): ShortArray {
        val durationSec = 0.18
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(totalSamples)
        val rng = Random(99)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var sample = 0.0

            if (t < 0.024) {
                val env1 = exp(-t * 350.0)
                val noise = (rng.nextDouble() * 2.0 - 1.0) * 0.6
                sample += (sin(2.0 * PI * 2400.0 * t) * 0.6 + noise) * env1
            } else if (t in 0.032..0.065) {
                val dt = t - 0.032
                val env2 = exp(-dt * 280.0)
                sample += (sin(2.0 * PI * 1450.0 * dt) * 0.8) * env2
            }

            out[i] = (sample.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
