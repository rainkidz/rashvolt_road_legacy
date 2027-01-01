package com.example.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.CombinedVibration
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.model.TrackTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.sin

enum class ThemeMusic(val bpm: Int) {
    ALPINE(128),
    PACIFIC(136),
    DESERT(144),
    TOKYO(152)
}

const val MUSIC_STEPS = 32

private val THEME_MUSIC_PATTERNS: Map<ThemeMusic, List<Double>> = mapOf(
    ThemeMusic.ALPINE to listOf(
        110.0, 110.0, 164.81, 110.0, 220.0, 164.81, 130.81, 164.81,
        110.0, 110.0, 164.81, 110.0, 196.0, 164.81, 130.81, 146.83,
        220.0, 261.63, 329.63, 440.0, 329.63, 261.63, 220.0, 196.0,
        164.81, 220.0, 261.63, 329.63, 261.63, 220.0, 196.0, 164.81
    ),
    ThemeMusic.PACIFIC to listOf(
        98.0, 146.83, 196.0, 146.83, 246.94, 196.0, 146.83, 196.0,
        110.0, 164.81, 220.0, 164.81, 261.63, 220.0, 164.81, 220.0,
        196.0, 246.94, 293.66, 392.0, 293.66, 246.94, 196.0, 164.81,
        146.83, 196.0, 246.94, 293.66, 246.94, 196.0, 164.81, 146.83
    ),
    ThemeMusic.DESERT to listOf(
        123.47, 123.47, 185.0, 123.47, 246.94, 185.0, 146.83, 185.0,
        123.47, 123.47, 185.0, 123.47, 220.0, 185.0, 146.83, 164.81,
        246.94, 293.66, 369.99, 493.88, 369.99, 293.66, 246.94, 220.0,
        185.0, 246.94, 293.66, 369.99, 293.66, 246.94, 220.0, 185.0
    ),
    ThemeMusic.TOKYO to listOf(
        130.81, 130.81, 196.0, 130.81, 261.63, 196.0, 155.56, 196.0,
        130.81, 130.81, 196.0, 130.81, 233.08, 196.0, 155.56, 174.61,
        261.63, 311.13, 392.0, 523.25, 392.0, 311.13, 261.63, 233.08,
        196.0, 261.63, 311.13, 392.0, 311.13, 261.63, 233.08, 196.0
    )
)

fun musicStepFreq(music: ThemeMusic, step: Int): Double {
    val pattern = THEME_MUSIC_PATTERNS.getValue(music)
    return pattern[((step % MUSIC_STEPS) + MUSIC_STEPS) % MUSIC_STEPS]
}

val TrackTheme.music: ThemeMusic
    get() = ThemeMusic.entries[ordinal.coerceIn(0, ThemeMusic.entries.lastIndex)]

class RetroSoundEngine(private val context: Context) {
    private val sampleRate = 22050
    @Volatile
    private var audioTrack: AudioTrack? = null

    private val _isMutedFlow = MutableStateFlow(false)
    /** Reactive mute state for UI (e.g. MainMenuScreen / PauseMenu icons). */
    val isMutedFlow: StateFlow<Boolean> = _isMutedFlow.asStateFlow()

    @Volatile
    private var mutedFlag: Boolean = false
    var isMuted: Boolean
        get() = mutedFlag
        set(value) {
            mutedFlag = value
            _isMutedFlow.value = value
        }
    @Volatile
    var isPaused = false

    @Volatile
    internal var isAudioFocusPaused: Boolean = false
        private set

    @Volatile
    internal var audioDuckGain: Float = 1f
        private set

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val audioFocusAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                isAudioFocusPaused = false
                audioDuckGain = 1f
            }
            AudioManager.AUDIOFOCUS_LOSS -> {
                isAudioFocusPaused = true
                audioDuckGain = 1f
                abandonAudioFocus(keepPaused = true)
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                isAudioFocusPaused = true
                audioDuckGain = 1f
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> audioDuckGain = 0.3f
        }
    }
    private var audioFocusRequest: AudioFocusRequest? = null
    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    @Volatile
    private var soundJob: Job? = null
    private val soundScope = CoroutineScope(Dispatchers.Default)

    // Dynamic engine params
    @Volatile
    var currentSpeedRatio: Float = 0f
    @Volatile
    var isThrottlePressed: Boolean = false
    @Volatile
    var isNitroOn: Boolean = false
    @Volatile
    var isPoliceNear: Boolean = false
    @Volatile
    var engineCc: Int = 250
    @Volatile
    var policeProximity: Float = 0f
    @Volatile
    var policeDopplerRatio: Float = 1f

    private val eventQueue = ConcurrentLinkedQueue<SoundEvent>()
    @Volatile
    private var pendingHornSamples: Int = 0
    @Volatile
    private var lastHornTriggerNanos: Long = 0L
    @Volatile
    private var pendingScreechSamples: Int = 0
    @Volatile
    private var pendingCountdownSamples: Int = 0
    @Volatile
    private var pendingCountdownFreq: Double = 540.0
    @Volatile
    private var currentMusic: ThemeMusic? = null

    enum class SoundEvent {
        PUNCH,
        KICK,
        BUMP,
        CHAIN_CLANG,
        CRASH,
        NITRO_IGNITE,
        TAUNT
    }

    fun start() {
        if (audioTrack != null) return

        val bufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ) * 2

        audioTrack = AudioTrack.Builder()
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
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        try {
            audioTrack?.play()
        } catch (e: Exception) {
            e.printStackTrace()
            return
        }
        requestAudioFocus()

        soundJob = soundScope.launch {
            val chunkSize = 512
            val buffer = ShortArray(chunkSize)
            var phase = 0.0
            var sirenPhase = 0.0
            var noiseSeed = 1234567L

            var eventSamplesRemaining = 0
            var currentPlayingEvent: SoundEvent? = null
            var eventPhase = 0.0
            var hornSamplesRemaining = 0
            var hornTotalSamples = 1
            var hornPhase = 0.0
            var screechSamplesRemaining = 0
            var screechTotalSamples = 1
            var screechPhase = 0.0
            var countdownSamplesRemaining = 0
            var countdownTotalSamples = 1
            var countdownFreq = 540.0
            var countdownPhase = 0.0
            var musicPhase = 0.0
            var musicSampleCounter = 0L

            var trackSuspended = false

            while (isActive && audioTrack != null) {
                if (isMuted || isPaused || isAudioFocusPaused) {
                    // Don't spin writing silence: pause the track once, then idle lightly
                    if (!trackSuspended) {
                        try {
                            audioTrack?.pause()
                            audioTrack?.flush()
                        } catch (e: Exception) {
                            // Ignore
                        }
                        trackSuspended = true
                    }
                    delay(40)
                    continue
                }
                if (trackSuspended) {
                    try {
                        audioTrack?.play()
                    } catch (e: Exception) {
                        // Ignore
                    }
                    trackSuspended = false
                }

                // Check for new queued events
                if (eventSamplesRemaining <= 0 && !eventQueue.isEmpty()) {
                    currentPlayingEvent = eventQueue.poll()
                    eventSamplesRemaining = when (currentPlayingEvent) {
                        SoundEvent.PUNCH -> (sampleRate * 0.18f).toInt()
                        SoundEvent.KICK -> (sampleRate * 0.28f).toInt()
                        SoundEvent.BUMP -> (sampleRate * 0.11f).toInt()
                        SoundEvent.CHAIN_CLANG -> (sampleRate * 0.35f).toInt()
                        SoundEvent.CRASH -> (sampleRate * 0.65f).toInt()
                        SoundEvent.NITRO_IGNITE -> (sampleRate * 0.40f).toInt()
                        SoundEvent.TAUNT -> (sampleRate * 0.25f).toInt()
                        null -> 0
                    }
                    eventPhase = 0.0
                }

                if (pendingHornSamples > 0) {
                    hornSamplesRemaining = pendingHornSamples
                    hornTotalSamples = pendingHornSamples.coerceAtLeast(1)
                    hornPhase = 0.0
                    pendingHornSamples = 0
                }
                if (pendingScreechSamples > 0) {
                    screechSamplesRemaining = pendingScreechSamples
                    screechTotalSamples = pendingScreechSamples.coerceAtLeast(1)
                    screechPhase = 0.0
                    pendingScreechSamples = 0
                }
                if (pendingCountdownSamples > 0) {
                    countdownSamplesRemaining = pendingCountdownSamples
                    countdownTotalSamples = pendingCountdownSamples.coerceAtLeast(1)
                    countdownFreq = pendingCountdownFreq
                    countdownPhase = 0.0
                    pendingCountdownSamples = 0
                }

                // Per-CC engine character (250cc thumper, 500cc 2-stroke, 750cc V-twin muscle, 1000cc inline-4 howl)
                val speed = currentSpeedRatio.coerceIn(0f, 1.25f)
                val cc = engineCc
                val gearCount: Float
                val freqScale: Double
                val subWeight: Double
                val harmWeight: Double
                val twinPulse: Boolean
                when {
                    cc >= 950 -> { // Corsair Superbike 1000 (inline-4 high-rev scream)
                        gearCount = 6f; freqScale = 1.36; subWeight = 0.16; harmWeight = 0.38; twinPulse = false
                    }
                    cc >= 700 -> { // Diablo Muscle 750 (deep V-twin growl)
                        gearCount = 5f; freqScale = 0.78; subWeight = 0.50; harmWeight = 0.18; twinPulse = true
                    }
                    cc >= 450 -> { // Kamikaze 500 (crisp 2-stroke cafe racer zing)
                        gearCount = 5f; freqScale = 1.18; subWeight = 0.18; harmWeight = 0.32; twinPulse = false
                    }
                    else -> { // Rat Scrambler 250 (street single thumper)
                        gearCount = 4f; freqScale = 0.94; subWeight = 0.38; harmWeight = 0.12; twinPulse = false
                    }
                }
                val gearFactor = (speed * gearCount) % 1f
                val baseFreq = if (isThrottlePressed) {
                    (74.0 + gearFactor * 128.0 + (if (isNitroOn) 58.0 else 0.0)) * freqScale
                } else {
                    (54.0 + gearFactor * 38.0) * freqScale
                }

                val effPoliceProx = when {
                    policeProximity > 0.01f -> policeProximity.coerceIn(0f, 1f)
                    isPoliceNear -> 0.65f
                    else -> 0f
                }
                val doppler = policeDopplerRatio.coerceIn(0.84f, 1.18f).toDouble()

                for (i in 0 until chunkSize) {
                    var sample = 0.0

                    // 1. Per-CC Engine sound (sawtooth + sub + harmonic shimmer / V-twin lope)
                    phase += (baseFreq / sampleRate) * 2.0 * PI
                    if (phase > 2.0 * PI) phase -= 2.0 * PI
                    val engineSaw = (phase / PI) - 1.0
                    val engineSub = sin(phase * 0.5)
                    val engineHarm = sin(phase * 2.0)
                    val vTwinLope = if (twinPulse) (0.82 + 0.18 * sin(phase * 0.25)) else 1.0
                    val sawWeight = (1.0 - subWeight - harmWeight).coerceAtLeast(0.25)
                    val engineAmp = (if (isThrottlePressed) 0.22 else 0.10) * vTwinLope
                    sample += (engineSaw * sawWeight + engineSub * subWeight + engineHarm * harmWeight) * engineAmp

                    // 2. Proximity + Doppler Police Wail Siren (phase-continuous sweep)
                    if (effPoliceProx > 0.01f) {
                        sirenPhase += 1.0 / sampleRate
                        val wailCycle = 0.5 - 0.5 * kotlin.math.cos((sirenPhase % 0.85) / 0.85 * 2.0 * PI)
                        val sirenFreq = (650.0 + wailCycle * 340.0) * doppler
                        val sirenGain = (0.04 + effPoliceProx * 0.20)
                        val sirenTone = sin(sirenPhase * sirenFreq * 2.0 * PI) * 0.78 +
                            sin(sirenPhase * sirenFreq * 4.0 * PI) * 0.22
                        sample += sirenTone * sirenGain
                    }

                    // 3. Sound events synthesis
                    if (eventSamplesRemaining > 0 && currentPlayingEvent != null) {
                        val progress = 1.0 - (eventSamplesRemaining.toDouble() / (sampleRate * 0.4))
                        val env = (1.0 - progress).coerceIn(0.0, 1.0)

                        when (currentPlayingEvent) {
                            SoundEvent.PUNCH -> {
                                eventPhase += 1.0 / sampleRate
                                val punchFreq = 180.0 * (1.0 - progress * 0.7)
                                val punchTone = sin(eventPhase * punchFreq * 2.0 * PI)
                                noiseSeed = (noiseSeed * 1103515245L + 12345L) and 0x7fffffffL
                                val noise = ((noiseSeed ushr 16) / 32768.0) - 1.0
                                sample += (punchTone * 0.6 + noise * 0.4) * env * 0.65
                            }
                            SoundEvent.KICK -> {
                                eventPhase += 1.0 / sampleRate
                                val kickFreq = 110.0 * (1.0 - progress * 0.8)
                                val kickTone = sin(eventPhase * kickFreq * 2.0 * PI)
                                noiseSeed = (noiseSeed * 1103515245L + 12345L) and 0x7fffffffL
                                val noise = ((noiseSeed ushr 16) / 32768.0) - 1.0
                                sample += (kickTone * 0.75 + noise * 0.25) * env * 0.75
                            }
                            SoundEvent.BUMP -> {
                                eventPhase += 1.0 / sampleRate
                                val bumpFreq = 86.0 * (1.0 - progress * 0.65)
                                val bumpTone = sin(eventPhase * bumpFreq * 2.0 * PI)
                                sample += bumpTone * env * env * 0.34
                            }
                            SoundEvent.CHAIN_CLANG -> {
                                eventPhase += 1.0 / sampleRate
                                val tone1 = sin(eventPhase * 1250.0 * 2.0 * PI)
                                val tone2 = sin(eventPhase * 1840.0 * 2.0 * PI)
                                sample += (tone1 * 0.5 + tone2 * 0.5) * env * 0.5
                            }
                            SoundEvent.CRASH -> {
                                noiseSeed = (noiseSeed * 1103515245L + 12345L) and 0x7fffffffL
                                val noise = ((noiseSeed ushr 16) / 32768.0) - 1.0
                                val rumble = sin(eventSamplesRemaining * 0.02)
                                sample += (noise * 0.7 + rumble * 0.3) * env * 0.8
                            }
                            SoundEvent.NITRO_IGNITE -> {
                                noiseSeed = (noiseSeed * 1103515245L + 12345L) and 0x7fffffffL
                                val noise = ((noiseSeed ushr 16) / 32768.0) - 1.0
                                val whoosh = sin(eventSamplesRemaining * 0.05)
                                sample += (noise * 0.6 + whoosh * 0.4) * env * 0.4
                            }
                            else -> {}
                        }
                        eventSamplesRemaining--
                    }

                    // 4. Simultaneous emergency brake tire screech layer
                    if (screechSamplesRemaining > 0) {
                        screechPhase += 1.0 / sampleRate
                        val u = 1.0 - (screechSamplesRemaining.toDouble() / screechTotalSamples)
                        val attack = (u / 0.08).coerceIn(0.0, 1.0)
                        val release = ((1.0 - u) / 0.25).coerceIn(0.0, 1.0)
                        val screechEnv = attack * release
                        val wobble = sin(screechPhase * 28.0 * 2.0 * PI) * 65.0
                        val s1 = sin(screechPhase * (1580.0 + wobble) * 2.0 * PI)
                        val s2 = sin(screechPhase * (2190.0 - wobble * 0.6) * 2.0 * PI)
                        noiseSeed = (noiseSeed * 1103515245L + 12345L) and 0x7fffffffL
                        val skidNoise = ((noiseSeed ushr 16) / 32768.0) - 1.0
                        sample += (s1 * 0.45 + s2 * 0.35 + skidNoise * 0.20) * screechEnv * 0.34
                        screechSamplesRemaining--
                    }

                    // 5. Simultaneous loud dual-tone automotive horn layer
                    if (hornSamplesRemaining > 0) {
                        hornPhase += 1.0 / sampleRate
                        val u = 1.0 - (hornSamplesRemaining.toDouble() / hornTotalSamples)
                        val attack = (u / 0.04).coerceIn(0.0, 1.0)
                        val release = ((1.0 - u) / 0.14).coerceIn(0.0, 1.0)
                        val hornEnv = attack * release
                        val toneA = sin(hornPhase * 392.0 * 2.0 * PI)
                        val toneB = sin(hornPhase * 494.0 * 2.0 * PI)
                        val harmonicA = sin(hornPhase * 784.0 * 2.0 * PI) * 0.35
                        val harmonicB = sin(hornPhase * 988.0 * 2.0 * PI) * 0.30
                        val rawHorn = (toneA + toneB + harmonicA + harmonicB) * 0.45
                        val clippedHorn = rawHorn.coerceIn(-0.85, 0.85)
                        sample += clippedHorn * hornEnv * 0.56
                        hornSamplesRemaining--
                    }

                    // 6. Crisp retro 3-2-1-GO countdown semaphore tone
                    if (countdownSamplesRemaining > 0) {
                        countdownPhase += 1.0 / sampleRate
                        val u = 1.0 - (countdownSamplesRemaining.toDouble() / countdownTotalSamples)
                        val attack = (u / 0.06).coerceIn(0.0, 1.0)
                        val release = ((1.0 - u) / 0.22).coerceIn(0.0, 1.0)
                        val env = attack * release
                        val fund = sin(countdownPhase * countdownFreq * 2.0 * PI)
                        val over = sin(countdownPhase * countdownFreq * 2.0 * 2.0 * PI) * 0.24
                        sample += (fund * 0.8 + over) * env * 0.36
                        countdownSamplesRemaining--
                    }

                    // 7. Looping per-theme racing music (low gain)
                    val music = currentMusic
                    if (music != null) {
                        val samplesPerStep = (sampleRate * 60.0 / music.bpm / 4.0).toInt().coerceAtLeast(1)
                        val step = ((musicSampleCounter / samplesPerStep) % MUSIC_STEPS).toInt()
                        val freq = musicStepFreq(music, step)
                        musicPhase += (freq / sampleRate) * 2.0 * PI
                        if (musicPhase > 2.0 * PI) musicPhase -= 2.0 * PI
                        val noteT = (musicSampleCounter % samplesPerStep).toDouble() / samplesPerStep
                        val musicEnv = (1.0 - noteT).coerceIn(0.0, 1.0)
                        sample += sin(musicPhase) * musicEnv * 0.12
                        musicSampleCounter++
                    }

                    // Clamp to 16-bit PCM
                    val clamped = (sample * audioDuckGain).coerceIn(-1.0, 1.0)
                    buffer[i] = (clamped * 32767.0).toInt().toShort()
                }

                audioTrack?.write(buffer, 0, chunkSize)
            }
        }
    }

    fun playPunch() {
        eventQueue.offer(SoundEvent.PUNCH)
        vibrate(35)
    }

    fun playKick() {
        eventQueue.offer(SoundEvent.KICK)
        vibrate(55)
    }

    fun playBump() {
        eventQueue.offer(SoundEvent.BUMP)
        vibrate(18)
    }

    fun playChainClang() {
        eventQueue.offer(SoundEvent.CHAIN_CLANG)
        vibrate(45)
    }

    fun playCrash() {
        eventQueue.offer(SoundEvent.CRASH)
        vibrate(120)
    }

    fun playTireScreech() {
        pendingScreechSamples = (sampleRate * 0.52f).toInt()
    }

    fun playCarHorn(durationSec: Float = 1.45f, cooldownMs: Long = 1350L) {
        if (isMuted || isPaused) return
        val nowNanos = System.nanoTime()
        val prevNanos = lastHornTriggerNanos
        if (prevNanos != 0L && (nowNanos - prevNanos) < cooldownMs * 1_000_000L) return
        lastHornTriggerNanos = nowNanos
        pendingHornSamples = (sampleRate * durationSec.coerceIn(0.25f, 2.2f)).toInt()
    }

    fun playNitro() {
        eventQueue.offer(SoundEvent.NITRO_IGNITE)
        vibrate(25)
    }

    fun playTaunt() {
        eventQueue.offer(SoundEvent.TAUNT)
    }

    fun playCountdownBeep(isGo: Boolean) {
        if (isGo) {
            pendingCountdownFreq = 1080.0
            pendingCountdownSamples = (sampleRate * 0.42f).toInt()
            vibrate(45)
        } else {
            pendingCountdownFreq = 540.0
            pendingCountdownSamples = (sampleRate * 0.16f).toInt()
            vibrate(18)
        }
    }

    fun toggleMute(): Boolean {
        isMuted = !isMuted
        return isMuted
    }

    private fun vibrate(millis: Long) {
        try {
            vibrator?.let { v ->
                if (v.hasVibrator()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        v.vibrate(VibrationEffect.createOneShot(millis, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        v.vibrate(millis)
                    }
                }
            }
        } catch (e: Exception) {
            // Ignore vibration errors
        }
    }

    fun startMusic(music: ThemeMusic) {
        currentMusic = music
    }

    fun stopMusic() {
        currentMusic = null
    }

    fun startEngineSound() {
        start()
    }

    fun stopEngineSound() {
        release()
    }

    private fun requestAudioFocus() {
        val manager = audioManager ?: return
        audioDuckGain = 1f
        try {
            val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val request = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(audioFocusAttributes)
                    .setOnAudioFocusChangeListener(audioFocusListener)
                    .build()
                    .also { audioFocusRequest = it }
                manager.requestAudioFocus(request)
            } else {
                @Suppress("DEPRECATION")
                manager.requestAudioFocus(
                    audioFocusListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
            }
            isAudioFocusPaused = result != AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } catch (e: Exception) {
            // Focus is best-effort; never crash audio setup over it
        }
    }

    private fun abandonAudioFocus(keepPaused: Boolean = false) {
        val manager = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { manager.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                manager.abandonAudioFocus(audioFocusListener)
            }
        } catch (e: Exception) {
            // Ignore
        }
        audioFocusRequest = null
        if (!keepPaused) isAudioFocusPaused = false
    }

    fun release() {
        // Detach the track first so the mixer loop exits its while-condition, then tear it down
        val track = audioTrack
        audioTrack = null
        soundJob?.cancel()
        soundJob = null
        abandonAudioFocus()
        try {
            track?.stop()
            track?.release()
        } catch (e: Exception) {
            // Ignore
        }
    }
}
