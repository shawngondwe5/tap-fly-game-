package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.model.GameSettings
import com.example.game.model.WorldTheme
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight zero-dependency procedural audio synthesizer using a single streaming AudioTrack.
 * Produces atmospheric fantasy harp/pad music, subtle velocity-mapped propeller engine hum,
 * and crisp low-latency sound effects with independent toggles.
 */
class SoundEngine {
    private val sampleRate = 22050
    private val bufferSamples = 512

    @Volatile
    private var running = false
    @Volatile
    private var settings = GameSettings()
    @Volatile
    private var isFlying = false
    @Volatile
    private var isPaused = false
    @Volatile
    private var climbIntensity = 0f
    @Volatile
    private var currentWorld = WorldTheme.FLOATING_PARADISE

    private var audioThread: Thread? = null
    private val activeVoices = ConcurrentLinkedQueue<Voice>()

    private data class Voice(
        val startFreq: Double,
        val endFreq: Double,
        val durationSec: Double,
        val volume: Double,
        val type: WaveType,
        var elapsedSec: Double = 0.0,
        var phase: Double = 0.0,
        val delaySec: Double = 0.0
    )

    private enum class WaveType { SINE, TRIANGLE, CHIME, NOISE_WHOOSH, IMPACT }

    fun updateSettings(newSettings: GameSettings) {
        settings = newSettings
    }

    fun updateFlightState(flying: Boolean, paused: Boolean, climb: Float, world: WorldTheme) {
        isFlying = flying
        isPaused = paused
        climbIntensity = climb.coerceIn(0f, 1f)
        currentWorld = world
    }

    @Synchronized
    fun start() {
        if (running) return
        running = true
        val thread = Thread({ runAudioLoop() }, "WindspireAudio")
        thread.priority = Thread.MIN_PRIORITY
        audioThread = thread
        thread.start()
    }

    @Synchronized
    fun stop() {
        running = false
        try {
            audioThread?.join(250)
        } catch (_: InterruptedException) {
            // Ignored on shutdown
        }
        audioThread = null
        activeVoices.clear()
    }

    fun playButtonClick() {
        if (!settings.sfxEnabled) return
        activeVoices.add(Voice(540.0, 760.0, 0.075, 0.16, WaveType.TRIANGLE))
    }

    fun playStartFlight() {
        if (!settings.sfxEnabled) return
        activeVoices.add(Voice(330.0, 440.0, 0.16, 0.18, WaveType.CHIME, delaySec = 0.0))
        activeVoices.add(Voice(495.0, 660.0, 0.22, 0.18, WaveType.CHIME, delaySec = 0.07))
        activeVoices.add(Voice(660.0, 880.0, 0.30, 0.16, WaveType.CHIME, delaySec = 0.14))
    }

    fun playStarCollect(combo: Int) {
        if (!settings.sfxEnabled) return
        val semitones = combo.coerceAtMost(8)
        val mult = Math.pow(2.0, semitones / 12.0)
        val base = 660.0 * mult
        activeVoices.add(Voice(base, base * 1.01, 0.18, 0.20, WaveType.CHIME))
        activeVoices.add(Voice(base * 1.5, base * 1.52, 0.24, 0.14, WaveType.SINE, delaySec = 0.045))
    }

    fun playNearMiss() {
        if (!settings.sfxEnabled) return
        activeVoices.add(Voice(420.0, 180.0, 0.22, 0.14, WaveType.NOISE_WHOOSH))
        activeVoices.add(Voice(587.0, 880.0, 0.14, 0.10, WaveType.SINE, delaySec = 0.03))
    }

    fun playWorldTransition() {
        if (!settings.sfxEnabled) return
        activeVoices.add(Voice(293.66, 293.66, 0.70, 0.12, WaveType.CHIME, delaySec = 0.0))
        activeVoices.add(Voice(440.0, 440.0, 0.75, 0.12, WaveType.CHIME, delaySec = 0.11))
        activeVoices.add(Voice(587.33, 587.33, 0.85, 0.11, WaveType.CHIME, delaySec = 0.22))
        activeVoices.add(Voice(739.99, 739.99, 0.90, 0.09, WaveType.CHIME, delaySec = 0.33))
    }

    fun playCrash() {
        if (!settings.sfxEnabled) return
        activeVoices.add(Voice(140.0, 42.0, 0.38, 0.36, WaveType.IMPACT))
        activeVoices.add(Voice(280.0, 90.0, 0.32, 0.26, WaveType.NOISE_WHOOSH))
    }

    fun playGameOver() {
        if (!settings.sfxEnabled) return
        activeVoices.add(Voice(392.0, 392.0, 0.28, 0.15, WaveType.TRIANGLE, delaySec = 0.18))
        activeVoices.add(Voice(329.6, 329.6, 0.28, 0.15, WaveType.TRIANGLE, delaySec = 0.38))
        activeVoices.add(Voice(261.6, 246.9, 0.55, 0.17, WaveType.TRIANGLE, delaySec = 0.58))
    }

    private fun runAudioLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(bufferSamples * 4)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(minBuf)
                .build()
        } catch (_: Throwable) {
            running = false
            return
        }

        try {
            track.play()
        } catch (_: Throwable) {
            track.release()
            running = false
            return
        }

        val pcm = ShortArray(bufferSamples)
        val dt = 1.0 / sampleRate
        val twoPi = 2.0 * PI

        var engPhase = 0.0
        var engLfo = 0.0
        var engVol = 0.0
        var engFreq = 68.0

        var musicTime = 0.0
        var noteTimer = 0.25
        var chordStep = 0
        var padPhase1 = 0.0
        var padPhase2 = 0.0
        var padPhase3 = 0.0
        var noiseState = 0.0
        val rand = Random(1337)

        // Bright Lydian/Major pentatonic progressions per biome
        val chords = arrayOf(
            doubleArrayOf(261.63, 329.63, 392.00, 493.88, 587.33), // Cmaj9 airy paradise
            doubleArrayOf(220.00, 261.63, 329.63, 392.00, 493.88), // Am9 misty highlands
            doubleArrayOf(174.61, 220.00, 261.63, 329.63, 392.00), // Fmaj9 forest
            doubleArrayOf(196.00, 246.94, 293.66, 392.00, 493.88)  // G6 sky kingdom
        )

        val musicVoices = mutableListOf<Voice>()

        while (running) {
            val s = settings
            val playMusic = s.musicEnabled && !isPaused
            val playEngine = s.engineEnabled && isFlying && !isPaused

            val targetEngVol = if (playEngine) (0.042 + climbIntensity * 0.032) else 0.0
            val targetEngFreq = 66.0 + climbIntensity * 34.0

            val chordIndex = (currentWorld.ordinal + chordStep / 2) % chords.size
            val chord = chords[chordIndex]

            for (i in 0 until bufferSamples) {
                var sample = 0.0

                // 1. Soft propeller engine purr
                engVol += (targetEngVol - engVol) * 0.0012
                engFreq += (targetEngFreq - engFreq) * 0.0025
                if (engVol > 0.0005) {
                    engLfo += twoPi * 16.5 * dt
                    if (engLfo > twoPi) engLfo -= twoPi
                    engPhase += twoPi * engFreq * dt
                    if (engPhase > twoPi) engPhase -= twoPi
                    val flutter = 0.85 + 0.15 * sin(engLfo)
                    val hum = 0.65 * sin(engPhase) + 0.25 * sin(engPhase * 2.0) + 0.10 * sin(engPhase * 3.0)
                    val breeze = ((rand.nextDouble() * 2.0 - 1.0) - noiseState) * 0.06
                    noiseState += breeze
                    sample += (hum * flutter + noiseState * 0.6) * engVol
                }

                // 2. Atmospheric fantasy ambient music (warm pad + gentle harp arpeggio)
                if (playMusic) {
                    musicTime += dt
                    noteTimer -= dt
                    if (noteTimer <= 0.0) {
                        val arpNote = chord[rand.nextInt(chord.size)] * (if (rand.nextFloat() < 0.35f) 2.0 else 1.0)
                        if (musicVoices.size < 6) {
                            musicVoices.add(
                                Voice(
                                    startFreq = arpNote,
                                    endFreq = arpNote,
                                    durationSec = 1.65,
                                    volume = 0.038,
                                    type = WaveType.CHIME
                                )
                            )
                        }
                        noteTimer = 0.55 + rand.nextDouble() * 0.55
                        if ((musicTime / 4.2).toInt() != chordStep) {
                            chordStep = (musicTime / 4.2).toInt()
                        }
                    }

                    val swell = 0.55 + 0.45 * sin(musicTime * 0.42)
                    padPhase1 += twoPi * (chord[0] * 0.5) * dt
                    padPhase2 += twoPi * (chord[2] * 0.5) * dt
                    padPhase3 += twoPi * (chord[1]) * dt
                    if (padPhase1 > twoPi) padPhase1 -= twoPi
                    if (padPhase2 > twoPi) padPhase2 -= twoPi
                    if (padPhase3 > twoPi) padPhase3 -= twoPi
                    val pad = (sin(padPhase1) * 0.5 + sin(padPhase2) * 0.3 + sin(padPhase3) * 0.2)
                    sample += pad * 0.032 * swell
                }

                // Mix music harp notes
                if (musicVoices.isNotEmpty()) {
                    var idx = musicVoices.size - 1
                    while (idx >= 0) {
                        val v = musicVoices[idx]
                        v.elapsedSec += dt
                        if (v.elapsedSec >= v.durationSec) {
                            musicVoices.removeAt(idx)
                        } else {
                            val env = (1.0 - exp(-v.elapsedSec * 45.0)) * exp(-v.elapsedSec * 2.6)
                            v.phase += twoPi * v.startFreq * dt
                            if (v.phase > twoPi) v.phase -= twoPi
                            val tone = sin(v.phase) * 0.72 + sin(v.phase * 2.0) * 0.22 + sin(v.phase * 3.0) * 0.06
                            sample += tone * v.volume * env
                        }
                        idx--
                    }
                }

                // 3. One-shot SFX voices
                val iter = activeVoices.iterator()
                while (iter.hasNext()) {
                    val v = iter.next()
                    v.elapsedSec += dt
                    val t = v.elapsedSec - v.delaySec
                    if (t < 0.0) continue
                    if (t >= v.durationSec) {
                        iter.remove()
                        continue
                    }
                    val progress = t / v.durationSec
                    val freq = v.startFreq + (v.endFreq - v.startFreq) * progress
                    v.phase += twoPi * freq * dt
                    if (v.phase > twoPi) v.phase -= twoPi

                    val out = when (v.type) {
                        WaveType.SINE -> {
                            val env = sin(progress * PI)
                            sin(v.phase) * env
                        }
                        WaveType.TRIANGLE -> {
                            val env = (1.0 - progress) * (1.0 - exp(-t * 140.0))
                            val tri = 2.0 * kotlin.math.abs(2.0 * (v.phase / twoPi) - 1.0) - 1.0
                            tri * env
                        }
                        WaveType.CHIME -> {
                            val env = (1.0 - exp(-t * 180.0)) * exp(-progress * 4.2)
                            (sin(v.phase) * 0.7 + sin(v.phase * 2.0) * 0.22 + sin(v.phase * 3.0) * 0.08) * env
                        }
                        WaveType.NOISE_WHOOSH -> {
                            val env = sin(progress * PI)
                            val n = rand.nextDouble() * 2.0 - 1.0
                            noiseState += (n - noiseState) * 0.14
                            noiseState * env * 1.6
                        }
                        WaveType.IMPACT -> {
                            val env = exp(-progress * 6.5)
                            val n = (rand.nextDouble() * 2.0 - 1.0) * exp(-progress * 10.0) * 0.45
                            (sin(v.phase) * 0.9 + n) * env
                        }
                    }
                    sample += out * v.volume
                }

                // Soft clip limiter so audio never distorts
                val clamped = (sample.coerceIn(-0.92, 0.92) * 32767.0).toInt().toShort()
                pcm[i] = clamped
            }

            try {
                track.write(pcm, 0, pcm.size)
            } catch (_: Throwable) {
                break
            }
        }

        try {
            track.stop()
        } catch (_: Throwable) {
            // Ignored
        }
        track.release()
    }
}
