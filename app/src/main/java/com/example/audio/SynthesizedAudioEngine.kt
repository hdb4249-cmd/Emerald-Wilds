package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Hybrid Audio Engine:
 * 1) Automatically uses Media3 ExoPlayer for raw looping `.ogg`/`.mp3` music tracks
 *    (`res/raw/bgm_<site>.ogg` & `bgm_<site>_intense.ogg`) and SoundPool for raw `.wav` Foley
 *    (`res/raw/sfx_<key>.wav`) whenever present.
 * 2) Falls back seamlessly to a rich multi-layer procedural jungle percussion & Foley engine
 *    (djembe/conga drums, shaker grooves, warm marimba, rainforest wind bed, Tile #75+ war-drum layer,
 *    wood-cup bone dice rattle, stone footsteps, and coin cascades).
 */
class SynthesizedAudioEngine(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val activeSfxTracks = AtomicInteger(0)
    private val maxConcurrentSfxTracks = 4

    @Volatile private var musicEnabled = true
    @Volatile private var sfxEnabled = true
    @Volatile private var hapticsEnabled = true
    @Volatile private var currentSiteId = "menu"
    @Volatile private var isIntenseMode = false

    private var bgmJob: Job? = null
    @Volatile private var bgmTrack: AudioTrack? = null
    private var exoPlayer: ExoPlayer? = null
    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()
    private val rawSfxMap = mutableMapOf<String, Int>()
    private val sfxCache = mutableMapOf<String, ShortArray>()

    init {
        scope.launch {
            preloadRawSfxHooks()
            prebuildCommonSfx()
        }
    }

    private fun preloadRawSfxHooks() {
        RAW_SFX_MAP.forEach { (key, resId) ->
            runCatching { rawSfxMap[key] = soundPool.load(appContext, resId, 1) }
        }
    }

    companion object {
        val RAW_SFX_MAP: Map<String, Int> = mapOf(
            "ui_tap" to R.raw.sfx_ui_tap,
            "dice_shake" to R.raw.sfx_dice_shake,
            "dice_land" to R.raw.sfx_dice_land,
            "pawn_hop" to R.raw.sfx_pawn_hop,
            "card_flip" to R.raw.sfx_card_flip,
            "gold_collect" to R.raw.sfx_gold_collect,
            "tile_green" to R.raw.sfx_tile_green,
            "tile_red" to R.raw.sfx_tile_red,
            "tile_blue" to R.raw.sfx_tile_blue,
            "combo_trigger" to R.raw.sfx_combo_trigger,
            "heart_lose" to R.raw.sfx_heart_lose,
            "heart_heal" to R.raw.sfx_heart_heal,
            "shield_block" to R.raw.sfx_shield_block,
            "help_chime" to R.raw.sfx_help_chime,
            "backstab_slash" to R.raw.sfx_backstab_slash,
            "trap_snap" to R.raw.sfx_trap_snap,
            "obstruct_thud" to R.raw.sfx_obstruct_thud,
            "ability_cast" to R.raw.sfx_ability_cast,
            "unlock_chime" to R.raw.sfx_unlock_chime,
            "victory_fanfare" to R.raw.sfx_victory_fanfare,
            "beast_roar" to R.raw.sfx_beast_roar,
            "weather_thunder" to R.raw.sfx_weather_thunder,
            "portal_warp" to R.raw.sfx_portal_warp
        )

        fun resolveBgmResId(siteId: String, intense: Boolean): Int? = when (siteId) {
            "emerald_canopy" -> if (intense) R.raw.bgm_emerald_canopy_intense else R.raw.bgm_emerald_canopy
            "sunken_ruins" -> if (intense) R.raw.bgm_sunken_ruins_intense else R.raw.bgm_sunken_ruins
            "volcanic_cavern" -> if (intense) R.raw.bgm_volcanic_cavern_intense else R.raw.bgm_volcanic_cavern
            "mystic_swamp" -> if (intense) R.raw.bgm_mystic_swamp_intense else R.raw.bgm_mystic_swamp
            "menu" -> R.raw.bgm_menu
            else -> R.raw.bgm_menu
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
        if (musicEnabled && (changed || (bgmJob?.isActive != true && exoPlayer == null))) {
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
        runCatching { soundPool.release() }
        runCatching { scope.cancel() }
    }

    @Synchronized
    private fun stopBgm() {
        bgmJob?.cancel()
        bgmJob = null
        val oldTrack = bgmTrack
        bgmTrack = null
        runCatching {
            oldTrack?.pause()
            oldTrack?.flush()
            oldTrack?.release()
        }
        mainHandler.post {
            runCatching {
                exoPlayer?.stop()
                exoPlayer?.release()
            }
            exoPlayer = null
        }
    }

    private fun startBgmLoop() {
        stopBgm()
        if (!musicEnabled) return

        val siteSnapshot = currentSiteId
        val intenseSnapshot = isIntenseMode
        // Try real raw audio via Media3 ExoPlayer first using compile-time R.raw references
        val rawResId = resolveBgmResId(siteSnapshot, intenseSnapshot) ?: 0

        if (rawResId != 0) {
            mainHandler.post {
                runCatching {
                    val uri = Uri.parse("android.resource://${appContext.packageName}/$rawResId")
                    val player = ExoPlayer.Builder(appContext).build().apply {
                        setMediaItem(MediaItem.fromUri(uri))
                        repeatMode = Player.REPEAT_MODE_ALL
                        volume = 0.55f
                        prepare()
                        play()
                    }
                    exoPlayer = player
                }
            }
            return
        }

        // Rich multi-layer procedural jungle percussion & rainforest ambience fallback
        bgmJob = scope.launch {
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
            val loopPcm = synthesizeMultiLayerJungleLoop(siteSnapshot, intenseSnapshot)
            runCatching { track.play() }

            var offset = 0
            val chunk = 2048
            while (isActive && musicEnabled) {
                val end = (offset + chunk).coerceAtMost(loopPcm.size)
                runCatching { track.write(loopPcm, offset, end - offset) }
                offset = if (end >= loopPcm.size) 0 else end
            }

            if (bgmTrack === track) {
                bgmTrack = null
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }
    }

    /**
     * Synthesizes a warm 4-bar tribal jungle groove with 5 distinct acoustic layers:
     * 1. Filtered rainforest breeze / mist ambience bed
     * 2. Deep djembe / conga drum pattern (+ pounding war drums past Tile #75!)
     * 3. Off-beat shaker / gourd rattle & woodblock clave
     * 4. Woody marimba / kalimba / glass flute melody tailored per expedition site
     * 5. Warm harmonic drone bass pulse
     */
    private fun synthesizeMultiLayerJungleLoop(siteId: String, intense: Boolean): ShortArray {
        val bpm = when (siteId) {
            "emerald_canopy" -> if (intense) 128.0 else 100.0
            "sunken_ruins" -> if (intense) 114.0 else 86.0
            "volcanic_cavern" -> if (intense) 136.0 else 112.0
            "mystic_swamp" -> if (intense) 118.0 else 90.0
            else -> 94.0
        }
        val steps = 32 // 16th/8th feel over 4 bars
        val secPerStep = (60.0 / bpm) * 0.5
        val totalSamples = (secPerStep * steps * sampleRate).toInt()
        val mix = FloatArray(totalSamples)

        // Layer 1: Gentle low-passed rainforest wind / water bed
        val rng = Random(siteId.hashCode())
        var lpState = 0.0
        val bedAmp = if (siteId == "sunken_ruins") 0.032f else 0.022f
        val lpAlpha = if (siteId == "volcanic_cavern") 0.04 else 0.08
        for (i in 0 until totalSamples) {
            val white = rng.nextDouble() * 2.0 - 1.0
            lpState += lpAlpha * (white - lpState)
            val swell = 0.72 + 0.28 * sin(2.0 * PI * i.toDouble() / totalSamples)
            mix[i] += (lpState * swell * bedAmp).toFloat()
        }

        val scale = when (siteId) {
            "emerald_canopy" -> doubleArrayOf(261.63, 293.66, 329.63, 392.00, 440.00, 523.25)
            "sunken_ruins" -> doubleArrayOf(220.00, 261.63, 293.66, 329.63, 392.00, 440.00)
            "volcanic_cavern" -> doubleArrayOf(146.83, 155.56, 196.00, 220.00, 233.08, 293.66)
            "mystic_swamp" -> doubleArrayOf(196.00, 220.00, 233.08, 293.66, 329.63, 392.00)
            else -> doubleArrayOf(246.94, 293.66, 329.63, 369.99, 440.00)
        }
        val melody = when (siteId) {
            "emerald_canopy" -> intArrayOf(0, -1, 2, 3, -1, 4, 2, -1, 5, -1, 4, 3, 2, -1, 1, -1, 0, -1, 2, 4, -1, 3, 2, -1, 1, -1, 3, 2, 0, -1, -1, -1)
            "sunken_ruins" -> intArrayOf(0, -1, -1, 3, 2, -1, 4, -1, 2, -1, 0, -1, 1, -1, 5, -1, 3, -1, 4, -1, 2, -1, 1, -1, 0, -1, 2, -1, 1, -1, -1, -1)
            "volcanic_cavern" -> intArrayOf(0, 1, -1, 0, 3, -1, 2, 1, 0, -1, 4, -1, 3, 1, 2, -1, 0, 1, -1, 3, 2, 0, 1, -1, 4, -1, 3, 2, 1, -1, 0, -1)
            else -> intArrayOf(0, -1, 2, -1, 4, -1, 3, 1, -1, 5, -1, 2, 3, -1, 0, -1, 1, -1, 2, 4, -1, 3, -1, 5, -1, 4, 2, -1, 1, -1, 0, -1)
        }

        for (step in 0 until steps) {
            val start = (step * secPerStep * sampleRate).toInt()
            val posInBar = step % 8

            // Layer 2: Djembe Bass / Slap + Intense Tile #75+ War Drum Roll
            when (posInBar) {
                0 -> addDjembe(mix, start, 96.0, if (intense) 0.28f else 0.20f, isBass = true)
                3 -> addDjembe(mix, start, 185.0, if (intense) 0.16f else 0.11f, isBass = false)
                4 -> if (intense || siteId == "volcanic_cavern") {
                    addDjembe(mix, start, 82.0, if (intense) 0.25f else 0.16f, isBass = true)
                }
                6 -> addDjembe(mix, start, 155.0, 0.14f, isBass = false)
                7 -> if (intense) addDjembe(mix, start, 118.0, 0.19f, isBass = true)
            }

            // Layer 3: Gourd Shaker & Tribal Woodblock Clave
            if (step % 2 == 1 || intense) {
                addShaker(mix, start, if (posInBar % 2 == 1) 0.048f else 0.028f, rng)
            }
            if (posInBar == 2 || posInBar == 5) {
                val woodFreq = if (siteId == "sunken_ruins") 920.0 else 560.0
                addWoodblock(mix, start, woodFreq, 0.055f)
            }

            // Layer 4: Woody Marimba / Kalimba Melody with warm overtone resonance
            val noteIdx = melody[step % melody.size]
            if (noteIdx >= 0) {
                val freq = scale[noteIdx % scale.size]
                val decay = when (siteId) {
                    "sunken_ruins" -> 2.1
                    "mystic_swamp" -> 1.8
                    else -> 3.4
                }
                addMarimbaNote(mix, start, freq, 0.125f, decay, siteId == "volcanic_cavern")
            }

            // Layer 5: Warm low bass drone pulse every bar
            if (posInBar == 0) {
                addMarimbaNote(mix, start, scale[0] * 0.5, if (intense) 0.15f else 0.10f, 1.3, false)
            }
        }

        // Soft master limiting to avoid clipping on speakers
        return ShortArray(totalSamples) { i ->
            val v = mix[i].coerceIn(-0.94f, 0.94f)
            (v * Short.MAX_VALUE * 0.68f).toInt().toShort()
        }
    }

    private fun prebuildCommonSfx() {
        sfxCache["ui_tap"] = makeWoodClick(540.0, 0.048, 0.34f)
        sfxCache["dice_shake"] = makeDiceCupRattle()
        sfxCache["dice_land"] = makeDoubleWoodBounce(310.0, 215.0)
        sfxCache["card_flip"] = makeCardWhoosh()
        sfxCache["gold_collect"] = makeChimeCascade(doubleArrayOf(987.77, 1318.51, 1567.98, 1975.53), 0.38, 0.28f)
        sfxCache["tile_green"] = makeChimeCascade(doubleArrayOf(523.25, 659.25, 783.99, 1046.5), 0.42, 0.28f)
        sfxCache["tile_red"] = makeLowHazardHit()
        sfxCache["tile_blue"] = makeChimeCascade(doubleArrayOf(440.0, 587.33, 880.0, 1174.66), 0.40, 0.26f)
        sfxCache["combo_trigger"] = makeChimeCascade(doubleArrayOf(523.25, 659.25, 783.99, 987.77, 1318.51, 1567.98), 0.62, 0.34f)
        sfxCache["heart_lose"] = makeLowHazardHit()
        sfxCache["heart_heal"] = makeChimeCascade(doubleArrayOf(392.0, 523.25, 659.25, 783.99), 0.36, 0.28f)
        sfxCache["shield_block"] = makeWoodClick(780.0, 0.20, 0.36f)
        sfxCache["help_chime"] = makeChimeCascade(doubleArrayOf(493.88, 659.25, 783.99), 0.35, 0.28f)
        sfxCache["backstab_slash"] = makeSlashWhoosh()
        sfxCache["trap_snap"] = makeDoubleWoodBounce(165.0, 880.0)
        sfxCache["obstruct_thud"] = makeLowHazardHit()
        sfxCache["ability_cast"] = makeChimeCascade(doubleArrayOf(349.23, 523.25, 698.46, 1046.5), 0.46, 0.30f)
        sfxCache["unlock_chime"] = makeChimeCascade(doubleArrayOf(523.25, 659.25, 783.99, 1046.5, 1318.51), 0.65, 0.36f)
        sfxCache["victory_fanfare"] = makeChimeCascade(doubleArrayOf(392.0, 523.25, 659.25, 783.99, 1046.5, 1318.51), 0.95, 0.38f)
        sfxCache["beast_roar"] = makeJaguarRumble()
        sfxCache["weather_thunder"] = makeThunderRoll()
        sfxCache["portal_warp"] = makeCardWhoosh()
        sfxCache["turn_change"] = makeChimeCascade(doubleArrayOf(392.0, 523.25), 0.22, 0.24f)
    }

    fun playSfx(key: String, hopStep: Int = 0) {
        if (!sfxEnabled) return
        // Use SoundPool real raw Foley file if bundled
        rawSfxMap[key]?.let { soundId ->
            runCatching { soundPool.play(soundId, 0.9f, 0.9f, 1, 0, if (key == "pawn_hop") 0.92f + hopStep * 0.04f else 1f) }
            return
        }
        scope.launch {
            val pcm = if (key == "pawn_hop") {
                val base = when (currentSiteId) {
                    "sunken_ruins" -> 360.0
                    "volcanic_cavern" -> 215.0
                    "mystic_swamp" -> 285.0
                    else -> 255.0
                }
                makeWoodClick(base + hopStep * 22.0, 0.075, 0.32f)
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
                        if (strong) 185 else 95
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(if (strong) 55L else 22L)
            }
        }
    }

    private fun playOneShot(pcm: ShortArray) {
        if (activeSfxTracks.incrementAndGet() > maxConcurrentSfxTracks) {
            activeSfxTracks.decrementAndGet()
            return
        }
        var track: AudioTrack? = null
        try {
            track = runCatching {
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
            }
        } finally {
            runCatching {
                track?.stop()
                track?.release()
            }
            activeSfxTracks.decrementAndGet()
        }
    }

    private fun addDjembe(out: FloatArray, start: Int, baseFreq: Double, amp: Float, isBass: Boolean) {
        val dur = if (isBass) 0.28 else 0.14
        val len = (dur * sampleRate).toInt()
        val rng = Random(start + 7)
        for (i in 0 until len) {
            val idx = start + i
            if (idx >= out.size) break
            val t = i.toDouble() / sampleRate
            val pitchDrop = if (isBass) baseFreq * exp(-t * 11.0) + 44.0 else baseFreq * exp(-t * 22.0) + 110.0
            val body = sin(2.0 * PI * pitchDrop * t) * exp(-t * if (isBass) 10.5 else 24.0)
            val slap = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 68.0) * if (isBass) 0.25 else 0.65
            out[idx] += ((body * 0.85 + slap * 0.35) * amp).toFloat()
        }
    }

    private fun addShaker(out: FloatArray, start: Int, amp: Float, rng: Random) {
        val len = (0.07 * sampleRate).toInt()
        var prev = 0.0
        for (i in 0 until len) {
            val idx = start + i
            if (idx >= out.size) break
            val p = i.toDouble() / len
            val env = sin(p * PI) * exp(-p * 2.2)
            val n = rng.nextDouble() * 2.0 - 1.0
            val hp = n - prev
            prev = n * 0.72
            out[idx] += (hp * env * amp).toFloat()
        }
    }

    private fun addWoodblock(out: FloatArray, start: Int, freq: Double, amp: Float) {
        val len = (0.065 * sampleRate).toInt()
        for (i in 0 until len) {
            val idx = start + i
            if (idx >= out.size) break
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 62.0)
            val s = sin(2.0 * PI * freq * t) + 0.45 * sin(2.0 * PI * freq * 2.75 * t)
            out[idx] += (s * env * amp).toFloat()
        }
    }

    private fun addMarimbaNote(out: FloatArray, start: Int, freq: Double, amp: Float, decay: Double, gritty: Boolean) {
        val len = (0.58 * sampleRate).toInt()
        for (i in 0 until len) {
            val idx = start + i
            if (idx >= out.size) break
            val t = i.toDouble() / sampleRate
            val attack = (t / 0.006).coerceAtMost(1.0)
            val env = attack * exp(-t * decay)
            val overtoneEnv = exp(-t * decay * 2.9)
            val base = sin(2.0 * PI * freq * t)
            val over = sin(2.0 * PI * freq * (if (gritty) 2.5 else 4.0) * t) * overtoneEnv * 0.32
            out[idx] += ((base + over) * env * amp * 0.78).toFloat()
        }
    }

    private fun makeWoodClick(freq: Double, durationSec: Double, amp: Float): ShortArray {
        val len = (durationSec * sampleRate).toInt()
        val buf = FloatArray(len)
        addWoodblock(buf, 0, freq, amp)
        return ShortArray(len) { i -> (buf[i].coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt().toShort() }
    }

    private fun makeDiceCupRattle(): ShortArray {
        val len = (0.28 * sampleRate).toInt()
        val buf = FloatArray(len)
        val rng = Random(99)
        listOf(0.0, 0.048, 0.095, 0.145, 0.195, 0.235).forEachIndexed { idx, sec ->
            addWoodblock(buf, (sec * sampleRate).toInt(), 360.0 + idx * 55.0 + rng.nextInt(80), 0.32f - idx * 0.03f)
        }
        return ShortArray(len) { i -> (buf[i].coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt().toShort() }
    }

    private fun makeDoubleWoodBounce(f1: Double, f2: Double): ShortArray {
        val len = (0.20 * sampleRate).toInt()
        val buf = FloatArray(len)
        addWoodblock(buf, 0, f1, 0.56f)
        addWoodblock(buf, (0.08 * sampleRate).toInt(), f2, 0.44f)
        return ShortArray(len) { i -> (buf[i].coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt().toShort() }
    }

    private fun makeCardWhoosh(): ShortArray {
        val len = (0.20 * sampleRate).toInt()
        val rng = Random(21)
        var lp = 0.0
        return ShortArray(len) { i ->
            val p = i.toDouble() / len
            val env = sin(p * PI)
            val n = rng.nextDouble() * 2.0 - 1.0
            lp += (0.05 + p * 0.25) * (n - lp)
            (lp * env * 0.36 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun makeSlashWhoosh(): ShortArray {
        val len = (0.18 * sampleRate).toInt()
        val rng = Random(33)
        var prev = 0.0
        return ShortArray(len) { i ->
            val p = i.toDouble() / len
            val env = exp(-p * 3.5) * sin(p * PI)
            val n = rng.nextDouble() * 2.0 - 1.0
            val hp = n - prev
            prev = n * 0.65
            (hp * env * 0.46 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun makeLowHazardHit(): ShortArray {
        val len = (0.36 * sampleRate).toInt()
        val buf = FloatArray(len)
        addDjembe(buf, 0, 125.0, 0.72f, isBass = true)
        return ShortArray(len) { i -> (buf[i].coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt().toShort() }
    }

    private fun makeJaguarRumble(): ShortArray {
        val len = (0.42 * sampleRate).toInt()
        val rng = Random(12)
        var lp = 0.0
        return ShortArray(len) { i ->
            val p = i.toDouble() / len
            val env = sin(p * PI) * exp(-p * 1.4)
            val roar = sin(2.0 * PI * (120.0 - 55.0 * p) * i / sampleRate) * 0.5 + (rng.nextDouble() * 2.0 - 1.0) * 0.6
            lp += 0.14 * (roar - lp)
            (lp * env * 0.52 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun makeThunderRoll(): ShortArray {
        val len = (0.58 * sampleRate).toInt()
        val rng = Random(55)
        var lp = 0.0
        return ShortArray(len) { i ->
            val p = i.toDouble() / len
            val env = exp(-p * 2.6)
            val n = rng.nextDouble() * 2.0 - 1.0
            lp += 0.045 * (n - lp)
            (lp * env * 0.85 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun makeChimeCascade(freqs: DoubleArray, durationSec: Double, amp: Float): ShortArray {
        val len = (durationSec * sampleRate).toInt()
        val buf = FloatArray(len)
        val gap = len / (freqs.size + 1)
        freqs.forEachIndexed { idx, f ->
            addMarimbaNote(buf, idx * gap, f, amp, 5.2, false)
        }
        return ShortArray(len) { i -> (buf[i].coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt().toShort() }
    }
}
