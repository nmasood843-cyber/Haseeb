package com.example.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class HorrorAudioEngine(context: Context) {

    private val appContext = context.applicationContext
    private val sampleRate = 22050

    private val soundPool: SoundPool
    private var sfxWoodStep = 0
    private var sfxStoneStep = 0
    private var sfxFlashlight = 0
    private var sfxDoorCreak = 0
    private var sfxDoorLocked = 0
    private var sfxPickup = 0
    private var sfxPaper = 0
    private var sfxWhisper = 0
    private var sfxJumpscare = 0
    private var sfxMechanism = 0

    @Volatile var masterVolume = 0.85f
    @Volatile var musicVolume = 0.75f
    @Volatile var sfxVolume = 0.90f
    @Volatile var threatLevel = 0f // 0f..1f drives heartbeat & drone tension
    @Volatile private var ambientActive = false
    @Volatile private var released = false

    private var ambientThread: Thread? = null

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(8)
            .setAudioAttributes(attrs)
            .build()

        loadProceduralSfx()
    }

    fun startAmbientMusic() {
        if (ambientActive || released) return
        ambientActive = true
        ambientThread = thread(isDaemon = true, name = "DarkSecretAmbientAudio") {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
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
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                null
            } ?: return@thread

            try {
                track.play()
                val chunk = ShortArray(1024)
                var phase1 = 0.0
                var phase2 = 0.0
                var phase3 = 0.0
                var lfoPhase = 0.0
                var beatTimer = 0.0
                var windState = 0.0

                while (ambientActive && !released) {
                    val threat = threatLevel.coerceIn(0f, 1f)
                    val vol = (masterVolume * musicVolume).coerceIn(0f, 1f)
                    val beatPeriod = 1.05 - threat * 0.58 // 57 BPM calm -> 128 BPM panic

                    for (i in chunk.indices) {
                        val dt = 1.0 / sampleRate
                        phase1 += 2.0 * PI * 46.25 * dt // F#1 dark bass drone
                        phase2 += 2.0 * PI * (49.0 + threat * 2.5) * dt // Dissonant minor 2nd rub
                        phase3 += 2.0 * PI * 69.30 * dt // Tritone tension
                        lfoPhase += 2.0 * PI * 0.14 * dt

                        val lfo = 0.55 + 0.45 * sin(lfoPhase)
                        val white = (Random.nextDouble() * 2.0 - 1.0)
                        windState = windState * 0.96 + white * 0.04

                        var sample = (sin(phase1) * 0.38 + sin(phase2) * 0.24 + sin(phase3) * 0.14) * lfo
                        sample += windState * (0.28 + threat * 0.22)

                        // Heartbeat lub-dub pulse when threat > 0.18
                        beatTimer += dt
                        if (beatTimer >= beatPeriod) beatTimer -= beatPeriod
                        if (threat > 0.12f) {
                            val lub = if (beatTimer < 0.12) {
                                sin(2.0 * PI * 52.0 * beatTimer) * exp(-beatTimer * 24.0)
                            } else 0.0
                            val dubOffset = beatTimer - 0.18
                            val dub = if (dubOffset in 0.0..0.12) {
                                sin(2.0 * PI * 44.0 * dubOffset) * exp(-dubOffset * 26.0) * 0.72
                            } else 0.0
                            sample += (lub + dub) * (0.35 + threat * 0.65)
                        }

                        val scaled = (sample * vol * 11000.0).toInt().coerceIn(-32767, 32767)
                        chunk[i] = scaled.toShort()
                    }
                    track.write(chunk, 0, chunk.size)
                }
            } catch (_: Exception) {
                // AudioTrack interrupted cleanly on lifecycle pause
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {}
            }
        }
    }

    fun stopAmbientMusic() {
        ambientActive = false
        ambientThread?.interrupt()
        ambientThread = null
    }

    fun playFootstep(stone: Boolean, sprinting: Boolean) {
        val gain = (if (sprinting) 0.9f else 0.55f) * masterVolume * sfxVolume
        val rate = if (sprinting) 1.15f else 0.95f + Random.nextFloat() * 0.1f
        val id = if (stone) sfxStoneStep else sfxWoodStep
        if (id != 0) soundPool.play(id, gain, gain, 1, 0, rate)
    }

    fun playFlashlightClick() = playOneShot(sfxFlashlight, 0.8f)
    fun playDoorCreak() = playOneShot(sfxDoorCreak, 0.9f)
    fun playDoorLocked() = playOneShot(sfxDoorLocked, 0.85f)
    fun playPickup() = playOneShot(sfxPickup, 0.85f)
    fun playPaperRustle() = playOneShot(sfxPaper, 0.85f)
    fun playWhisper() = playOneShot(sfxWhisper, 0.95f)
    fun playJumpscare() = playOneShot(sfxJumpscare, 1.0f)
    fun playMechanism() = playOneShot(sfxMechanism, 0.9f)

    private fun playOneShot(soundId: Int, relativeGain: Float) {
        if (soundId == 0 || released) return
        val g = (relativeGain * masterVolume * sfxVolume).coerceIn(0f, 1f)
        soundPool.play(soundId, g, g, 1, 0, 1.0f)
    }

    fun release() {
        released = true
        stopAmbientMusic()
        soundPool.release()
    }

    private fun loadProceduralSfx() {
        sfxWoodStep = synthesizeToPool("sfx_wood_step.wav", 0.14) { t ->
            val env = exp(-t * 28.0)
            val thud = sin(2.0 * PI * 92.0 * t) * 0.7 + sin(2.0 * PI * 145.0 * t) * 0.3
            val creak = sin(2.0 * PI * 320.0 * t) * exp(-t * 45.0) * 0.25
            (thud + creak) * env
        }
        sfxStoneStep = synthesizeToPool("sfx_stone_step.wav", 0.12) { t ->
            val env = exp(-t * 36.0)
            val click = (Random.nextDouble() * 2.0 - 1.0) * 0.45 * exp(-t * 60.0)
            val tap = sin(2.0 * PI * 210.0 * t) * 0.55
            (click + tap) * env
        }
        sfxFlashlight = synthesizeToPool("sfx_flash_click.wav", 0.06) { t ->
            val env = exp(-t * 95.0)
            val snap = sin(2.0 * PI * 1450.0 * t) * 0.6 + (Random.nextDouble() * 2.0 - 1.0) * 0.4
            snap * env
        }
        sfxDoorCreak = synthesizeToPool("sfx_door_creak.wav", 0.85) { t ->
            val env = sin(PI * (t / 0.85)).coerceAtLeast(0.0)
            val freq = 185.0 + 75.0 * sin(2.0 * PI * 5.2 * t)
            val saw = ((t * freq) % 1.0) * 2.0 - 1.0
            saw * env * 0.55
        }
        sfxDoorLocked = synthesizeToPool("sfx_door_locked.wav", 0.28) { t ->
            val pulse1 = exp(-t * 38.0)
            val pulse2 = if (t > 0.11) exp(-(t - 0.11) * 38.0) else 0.0
            val metal = sin(2.0 * PI * 310.0 * t) * 0.5 + sin(2.0 * PI * 540.0 * t) * 0.35
            metal * (pulse1 + pulse2)
        }
        sfxPickup = synthesizeToPool("sfx_pickup.wav", 0.45) { t ->
            val env = exp(-t * 7.5)
            (sin(2.0 * PI * 523.25 * t) * 0.5 + sin(2.0 * PI * 622.25 * t) * 0.35) * env
        }
        sfxPaper = synthesizeToPool("sfx_paper.wav", 0.30) { t ->
            val env = sin(PI * (t / 0.30)) * exp(-t * 4.0)
            (Random.nextDouble() * 2.0 - 1.0) * env * 0.55
        }
        sfxWhisper = synthesizeToPool("sfx_whisper.wav", 1.1) { t ->
            val env = sin(PI * (t / 1.1))
            val breath = (Random.nextDouble() * 2.0 - 1.0) * 0.45
            val formant = sin(2.0 * PI * (480.0 + 180.0 * sin(2.0 * PI * 2.3 * t)) * t) * 0.25
            (breath + formant) * env
        }
        sfxJumpscare = synthesizeToPool("sfx_jumpscare.wav", 0.95) { t ->
            val env = exp(-t * 3.2)
            val boom = sin(2.0 * PI * (65.0 - t * 25.0) * t) * 0.65
            val shriek = sin(2.0 * PI * (740.0 + 210.0 * sin(45.0 * t)) * t) * 0.55
            val hiss = (Random.nextDouble() * 2.0 - 1.0) * 0.35
            ((boom + shriek + hiss) * env).coerceIn(-1.0, 1.0)
        }
        sfxMechanism = synthesizeToPool("sfx_mechanism.wav", 0.42) { t ->
            val env = exp(-t * 8.0)
            (sin(2.0 * PI * 140.0 * t) * 0.6 + sin(2.0 * PI * 280.0 * t) * 0.3) * env
        }
    }

    private fun synthesizeToPool(fileName: String, durationSec: Double, generator: (Double) -> Double): Int {
        return try {
            val numSamples = (sampleRate * durationSec).toInt()
            val pcm = ShortArray(numSamples)
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                pcm[i] = (generator(t).coerceIn(-1.0, 1.0) * 28000.0).toInt().toShort()
            }
            val file = File(appContext.cacheDir, fileName)
            writeWavFile(file, pcm, sampleRate)
            soundPool.load(file.absolutePath, 1)
        } catch (_: Exception) {
            0
        }
    }

    private fun writeWavFile(file: File, pcm: ShortArray, sampleRate: Int) {
        val dataSize = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray())
            putInt(dataSize)
        }
        FileOutputStream(file).use { out ->
            out.write(header.array())
            val buf = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
            for (s in pcm) buf.putShort(s)
            out.write(buf.array())
        }
    }
}
