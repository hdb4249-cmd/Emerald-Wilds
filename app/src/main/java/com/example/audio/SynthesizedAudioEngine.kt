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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin procedural synthesizer generating distinct looping music and
 * themed sound effects for every expedition site with zero missing asset dependencies.
 */
class SynthesizedAudioEngine(context: Context) {

    private val appContext = context.applicationContext
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile private var musicEnabled = true
    @Volatile private var sfxEnabled = true
    @Volatile private var hapticsEnabled = true
    @Volatile private var currentSiteId = "menu"
    @Volatile private var isIntenseMode = false

    private var bgmJob: Job? = null
    private var bgmTrack: AudioTrack? = null
    private val sfxCache = mutableMapOf<String, ShortArray>()

    init {
        // Pre-warm core SFX waveforms off the main thread
        scope.launch {
            prebuildCommonSfx()
        }
    }

    fun updatePreferences(music: Boolean, sfx: Boolean, haptics: Boolean) {
        val wasMusic = musicEnabled
        musicEnabled = music
        sfxEnabled = sfx
        hapticsEnabled = haptics
        if (!music) {
            stopBgm()
        } else if (!wasMusic) {
            startBgmLoop()
        }
    }

    fun setScene(siteId: String, intense: Boolean = false) {
        val changed = siteId != currentSiteId || intense != isIntenseMode
        currentSiteId = siteId
        isIntenseMode = intense
        if (musicEnabled && (changed || bgmJob?.isActive != true)) {
            startBgmLoop()
        }
    }

    fun pause() {
        stopBgm()
    }

    fun resume() {
        if (musicEnabled) startBgmLoop()
    }

    fun release() {
        stopBgm()
    }

    private fun stopBgm() {
        bgmJob?.cancel()
        bgmJob = null
        runCatching {
            bgmTrack?.pause()
            bgmTrack?.flush()
            bgmTrack?.release()
        }
        bgmTrack = null
    }

    private fun startBgmLoop() {
        stopBgm()
        if (!musicEnabled) return

        bgmJob = scope.launch {
            val siteSnapshot = currentSiteId
            val intenseSnapshot = isIntenseMode
            val bufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = runCatching {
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
                    .setBufferSizeInBytes(bufferSize * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            bgmTrack = track
            val loopPcm = synthesizeSiteLoop(siteSnapshot, intenseSnapshot)
            runCatching { track.play() }

            var offset = 0
            val chunk = 2048
            while (isActive && musicEnabled) {
                val end = (offset + chunk).coerceAtMost(loopPcm.size)
                val count = end - offset
                runCatching {
                    track.write(loopPcm, offset, count)
                }
                offset = if (end >= loopPcm.size) 0 else end
            }

            runCatching {
                track.stop()
                track.release()
            }
        }
    }

    /**
     * Generates a seamless 4-bar rhythmic soundtrack unique to each expedition site.
     */
    private fun synthesizeSiteLoop(siteId: String, intense: Boolean): ShortArray {
        val bpm = when (siteId) {
            "emerald_canopy" -> if (intense) 128.0 else 102.0
            "sunken_ruins" -> if (intense) 114.0 else 86.0
            "volcanic_cavern" -> if (intense) 136.0 else 112.0
            "mystic_swamp" -> if (intense) 118.0 else 90.0
            else -> 94.0 // menu
        }
        val beatsPerLoop = 16
        val secPerBeat = 60.0 / bpm
        val totalSamples = (secPerBeat * beatsPerLoop * sampleRate).toInt()
        val mix = FloatArray(totalSamples)

        // Distinct musical scales (Hz) for every biome
        val scale = when (siteId) {
            "emerald_canopy" -> doubleArrayOf(261.63, 293.66, 329.63, 392.00, 440.00, 523.25) // Warm C major pentatonic marimba
            "sunken_ruins" -> doubleArrayOf(220.00, 261.63, 293.66, 329.63, 392.00, 440.00) // Cavernous A minor pentatonic
            "volcanic_cavern" -> doubleArrayOf(146.83, 155.56, 196.00, 220.00, 233.08, 293.66) // Tense D Phrygian
            "mystic_swamp" -> doubleArrayOf(196.00, 220.00, 233.08, 293.66, 329.63, 392.00) // Mysterious G Dorian
            else -> doubleArrayOf(246.94, 293.66, 329.63, 369.99, 440.00) // Menu mystery
        }

        val melodyPattern = when (siteId) {
            "emerald_canopy" -> intArrayOf(0, 2, 3, 2, 4, 3, 2, 1, 0, 2, 5, 4, 3, 2, 1, 2)
            "sunken_ruins" -> intArrayOf(0, -1, 3, 2, 4, -1, 2, 0, 1, -1, 5, 3, 4, -1, 2, 1)
            "volcanic_cavern" -> intArrayOf(0, 1, 0, 3, 2, 1, 0, -1, 0, 4, 3, 1, 2, 0, 1, 0)
            "mystic_swamp" -> intArrayOf(0, -1, 2, 4, -1, 3, 1, -1, 5, -1, 2, 3, 0, -1, 1, -1)
            else -> intArrayOf(0, 2, 3, -1, 4, 2, 1, -1, 0, 3, 4, -1, 2, 1, 0, -1)
        }

        for (step in 0 until beatsPerLoop) {
            val start = (step * secPerBeat * sampleRate).toInt()
            // 1. Percussion layer
            val isKick = when (siteId) {
                "volcanic_cavern" -> step % 2 == 0 || (intense && step % 4 == 3)
                "sunken_ruins" -> step % 4 == 0 || step % 8 == 6
                "mystic_swamp" -> step % 4 == 0
                else -> step % 4 == 0 || step % 4 == 2 && intense
            }
            if (isKick) {
                val baseFreq = if (siteId == "volcanic_cavern") 72.0 else 95.0
                addDrumHit(mix, start, baseFreq, if (intense) 0.24f else 0.17f, 0.24)
            }
            // Off-beat tribal woodblock / droplet / ember tick
            val isRim = when (siteId) {
                "emerald_canopy" -> step % 2 == 1
                "sunken_ruins" -> step % 3 == 1
                "volcanic_cavern" -> step % 4 == 1 || step % 4 == 3
                else -> step % 4 == 2
            }
            if (isRim) {
                val tickFreq = when (siteId) {
                    "sunken_ruins" -> 880.0 + (step % 3) * 140.0
                    "volcanic_cavern" -> 210.0
                    "mystic_swamp" -> 620.0
                    else -> 460.0
                }
                addPercussionTick(mix, start + (secPerBeat * 0.5 * sampleRate).toInt(), tickFreq, 0.06f)
            }

            // 2. Melodic voice tailored to site
            val noteIdx = melodyPattern[step]
            if (noteIdx >= 0) {
                val freq = scale[noteIdx % scale.size]
                val amp = when (siteId) {
                    "emerald_canopy" -> 0.14f
                    "sunken_ruins" -> 0.13f
                    "volcanic_cavern" -> 0.11f
                    "mystic_swamp" -> 0.12f
                    else -> 0.10f
                }
                val decay = when (siteId) {
                    "sunken_ruins" -> 1.8
                    "mystic_swamp" -> 1.4
                    "volcanic_cavern" -> 3.6
                    else -> 2.8
                }
                val harmonic = when (siteId) {
                    "emerald_canopy" -> 0.35 // marimba warmth
                    "sunken_ruins" -> 0.15 // glass flute
                    "volcanic_cavern" -> 0.55 // brassy grit
                    "mystic_swamp" -> 0.42 // eerie bell
                    else -> 0.25
                }
                addTone(mix, start, freq, amp, decay, harmonic, 0.55)
            }

            // 3. Soft bass drone pulse on downbeats
            if (step % 4 == 0) {
                val root = scale[0] * 0.5
                addTone(mix, start, root, if (intense) 0.13f else 0.09f, 1.4, 0.12, 0.95)
            }
        }

        // Convert float mix to safe 16-bit PCM with gentle limiting
        return ShortArray(totalSamples) { i ->
            val clamped = mix[i].coerceIn(-0.92f, 0.92f)
            (clamped * Short.MAX_VALUE * 0.62f).toInt().toShort()
        }
    }

    private fun prebuildCommonSfx() {
        sfxCache["ui_tap"] = makeSweep(520.0, 260.0, 0.055, 0.35f)
        sfxCache["dice_shake"] = makeNoiseBurst(0.18, 0.28f, rattle = true)
        sfxCache["dice_land"] = makeDoubleClick(320.0, 210.0)
        sfxCache["card_flip"] = makeSweep(280.0, 720.0, 0.12, 0.24f)
        sfxCache["gold_collect"] = makeArpeggio(doubleArrayOf(880.0, 1174.66, 1567.98), 0.28, 0.28f)
        sfxCache["tile_green"] = makeArpeggio(doubleArrayOf(523.25, 659.25, 783.99, 1046.5), 0.36, 0.26f)
        sfxCache["tile_red"] = makeSweep(190.0, 72.0, 0.38, 0.42f, gritty = true)
        sfxCache["tile_blue"] = makeArpeggio(doubleArrayOf(440.0, 587.33, 880.0, 1174.66), 0.35, 0.24f)
        sfxCache["combo_trigger"] = makeArpeggio(doubleArrayOf(523.25, 659.25, 783.99, 987.77, 1318.51), 0.55, 0.34f)
        sfxCache["heart_lose"] = makeSweep(150.0, 55.0, 0.28, 0.48f, gritty = true)
        sfxCache["heart_heal"] = makeArpeggio(doubleArrayOf(392.0, 523.25, 659.25), 0.32, 0.26f)
        sfxCache["shield_block"] = makeSweep(780.0, 420.0, 0.22, 0.35f)
        sfxCache["help_chime"] = makeArpeggio(doubleArrayOf(493.88, 659.25, 783.99), 0.32, 0.28f)
        sfxCache["backstab_slash"] = makeNoiseBurst(0.16, 0.42f, rattle = false)
        sfxCache["trap_snap"] = makeDoubleClick(180.0, 920.0)
        sfxCache["obstruct_thud"] = makeSweep(130.0, 48.0, 0.24, 0.46f, gritty = true)
        sfxCache["ability_cast"] = makeArpeggio(doubleArrayOf(349.23, 523.25, 698.46, 1046.5), 0.42, 0.30f)
        sfxCache["unlock_chime"] = makeArpeggio(doubleArrayOf(523.25, 659.25, 783.99, 1046.5, 1318.51), 0.65, 0.36f)
        sfxCache["victory_fanfare"] = makeArpeggio(doubleArrayOf(392.0, 523.25, 659.25, 783.99, 1046.5), 0.95, 0.38f)
        sfxCache["beast_roar"] = makeSweep(220.0, 80.0, 0.36, 0.38f, gritty = true)
        sfxCache["weather_thunder"] = makeNoiseBurst(0.45, 0.35f, rattle = false)
        sfxCache["portal_warp"] = makeSweep(240.0, 1280.0, 0.30, 0.25f)
    }

    fun playSfx(key: String, hopStep: Int = 0) {
        if (!sfxEnabled) return
        scope.launch {
            val pcm = if (key == "pawn_hop") {
                val base = when (currentSiteId) {
                    "sunken_ruins" -> 420.0
                    "volcanic_cavern" -> 260.0
                    "mystic_swamp" -> 360.0
                    else -> 340.0
                }
                makeSweep(base + hopStep * 28.0, base * 0.62 + hopStep * 20.0, 0.065, 0.28f)
            } else {
                sfxCache[key] ?: sfxCache["ui_tap"] ?: return@launch
            }
            playOneShot(pcm)
        }
    }

    fun haptic(strong: Boolean = false) {
        if (!hapticsEnabled) return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(
                        if (strong) 55L else 22L,
                        if (strong) 180 else 90
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(if (strong) 55L else 22L)
            }
        }
    }

    private fun playOneShot(pcm: ShortArray) {
        val track = runCatching {
            AudioTrack.Builder()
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
                .setBufferSizeInBytes((pcm.size * 2).coerceAtLeast(1024))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        }.getOrNull() ?: return

        runCatching {
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((pcm.size * 1000L / sampleRate) + 45L)
            track.stop()
            track.release()
        }
    }

    private fun addDrumHit(out: FloatArray, start: Int, baseFreq: Double, amp: Float, durationSec: Double) {
        val len = (durationSec * sampleRate).toInt()
        for (i in 0 until len) {
            val idx = start + i
            if (idx >= out.size) break
            val t = i.toDouble() / sampleRate
            val freq = baseFreq * exp(-t * 14.0) + 38.0
            val env = exp(-t * 13.0)
            out[idx] += (sin(2.0 * PI * freq * t) * env * amp).toFloat()
        }
    }

    private fun addPercussionTick(out: FloatArray, start: Int, freq: Double, amp: Float) {
        val len = (0.06 * sampleRate).toInt()
        for (i in 0 until len) {
            val idx = start + i
            if (idx >= out.size) break
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 58.0)
            out[idx] += (sin(2.0 * PI * freq * t) * env * amp).toFloat()
        }
    }

    private fun addTone(
        out: FloatArray,
        start: Int,
        freq: Double,
        amp: Float,
        decayRate: Double,
        harmonicMix: Double,
        durationSec: Double
    ) {
        val len = (durationSec * sampleRate).toInt()
        for (i in 0 until len) {
            val idx = start + i
            if (idx >= out.size) break
            val t = i.toDouble() / sampleRate
            val attack = (t / 0.008).coerceAtMost(1.0)
            val env = attack * exp(-t * decayRate)
            val wave = sin(2.0 * PI * freq * t) + harmonicMix * sin(2.0 * PI * freq * 2.0 * t)
            out[idx] += (wave * env * amp * 0.72).toFloat()
        }
    }

    private fun makeSweep(startFreq: Double, endFreq: Double, durationSec: Double, amp: Float, gritty: Boolean = false): ShortArray {
        val len = (durationSec * sampleRate).toInt()
        var phase = 0.0
        return ShortArray(len) { i ->
            val p = i.toDouble() / len
            val freq = startFreq + (endFreq - startFreq) * p
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-p * 3.8) * (1.0 - p * 0.15)
            var s = sin(phase)
            if (gritty) s += 0.45 * sin(phase * 2.1)
            (s * env * amp * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun makeArpeggio(freqs: DoubleArray, durationSec: Double, amp: Float): ShortArray {
        val len = (durationSec * sampleRate).toInt()
        val buf = FloatArray(len)
        val gap = len / (freqs.size + 1)
        freqs.forEachIndexed { idx, f ->
            addTone(buf, idx * gap, f, amp, 6.5, 0.25, durationSec * 0.65)
        }
        return ShortArray(len) { i ->
            (buf[i].coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun makeDoubleClick(freq1: Double, freq2: Double): ShortArray {
        val len = (0.18 * sampleRate).toInt()
        val buf = FloatArray(len)
        addPercussionTick(buf, 0, freq1, 0.55f)
        addPercussionTick(buf, (0.075 * sampleRate).toInt(), freq2, 0.48f)
        return ShortArray(len) { i ->
            (buf[i].coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun makeNoiseBurst(durationSec: Double, amp: Float, rattle: Boolean): ShortArray {
        val len = (durationSec * sampleRate).toInt()
        val rng = Random(42)
        return ShortArray(len) { i ->
            val p = i.toDouble() / len
            val pulse = if (rattle) ((sin(p * PI * 14.0) + 1.0) * 0.5) else 1.0
            val env = exp(-p * 3.0) * pulse
            ((rng.nextDouble() * 2.0 - 1.0) * env * amp * Short.MAX_VALUE).toInt().toShort()
        }
    }
}
