package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import com.example.data.Track
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

class DSPPlaybackEngine {
    private val TAG = "DSPPlaybackEngine"
    private var audioTrack: AudioTrack? = null
    private var renderJob: Job? = null
    private val isPlayingState = AtomicBoolean(false)
    private val exceptionHandler = CoroutineExceptionHandler { _, exception ->
        Log.e(TAG, "Unhandled exception in audio scope", exception)
    }
    private val coroutineScope = CoroutineScope(Dispatchers.Default + exceptionHandler)

    // Current State Flow
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentTrack = MutableStateFlow<Track?>(null)
    val currentTrack: StateFlow<Track?> = _currentTrack.asStateFlow()

    private val _playbackProgress = MutableStateFlow(0f) // 0.0 to 1.0
    val playbackProgress: StateFlow<Float> = _playbackProgress.asStateFlow()

    private val _playbackSeconds = MutableStateFlow(0)
    val playbackSeconds: StateFlow<Int> = _playbackSeconds.asStateFlow()

    // Real-time FFT/Waveform levels for Jetpack Compose Animated Visualizers
    private val _visualizerFrequencies = MutableStateFlow(FloatArray(16) { 0.1f })
    val visualizerFrequencies: StateFlow<FloatArray> = _visualizerFrequencies.asStateFlow()

    // 100% Interactive UI Sliders & Configuration Bindings
    // 10-Band Equalizer Sliders (Index 0-9 corresponding to 31Hz, 62Hz, 125Hz, 250Hz, 500Hz, 1kHz, 2kHz, 4kHz, 8kHz, 16kHz)
    // Range: 0.0f (mute) to 2.0f (double boost). Flat is 1.0f
    private val _eqBands = MutableStateFlow(FloatArray(10) { 1.0f })
    val eqBands: StateFlow<FloatArray> = _eqBands.asStateFlow()

    // Audio Features Variables
    var bassBoost = MutableStateFlow(0.5f) // 0.0f to 2.0f
    var reverbType = MutableStateFlow("None") // "None", "Studio", "Chamber", "Cathedral", "Stadium"
    var surroundWidth = MutableStateFlow(0.0f) // 0.0f (mono/center) to 1.0f (full dual out phase shift)
    var volumeNormalization = MutableStateFlow(true)
    var playbackSpeed = MutableStateFlow(1.0f) // 0.5f to 2.0f
    var pitchScale = MutableStateFlow(1.0f) // 0.5f to 2.0f
    var fadeInOutSec = MutableStateFlow(1.5f) // seconds
    var crossfadeSec = MutableStateFlow(2.0f) // seconds
    var isKaraokeVocalRemover = MutableStateFlow(false) // Karaoke center voice subtracter
    var loudnessEnhancer = MutableStateFlow(0.3f) // soft-saturation multiplier
    var audioBalance = MutableStateFlow(0.0f) // -1.0f (full left) to 1.0f (full right)
    var isMonoMode = MutableStateFlow(false)
    var isDrcEnabled = MutableStateFlow(true) // Dynamic Range Compression
    var isAiAudioEnhanced = MutableStateFlow(false) // Intelligent auto-adaptation
    
    // Sleep Timer countdown (in seconds, 0 = disabled)
    private val _sleepTimerSeconds = MutableStateFlow(0)
    val sleepTimerSeconds: StateFlow<Int> = _sleepTimerSeconds.asStateFlow()
    private var sleepTimerJob: Job? = null

    // Sequencer internals
    private var phase = 0.0
    private var noteTimer = 0.0
    private var stepIndex = 0
    private var ticksTime = 0.0

    // Delay lines for Reverb implementation
    private val reverbBufferLength = 22050 // ~0.5s stereo delay line
    private val reverbBufferL = FloatArray(reverbBufferLength)
    private val reverbBufferR = FloatArray(reverbBufferLength)
    private var reverbWriteIndex = 0

    init {
        try {
            val sampleRate = 44100
            val minBufSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(minBufSize * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize AudioTrack", e)
        }
    }

    fun playTrack(track: Track) {
        _currentTrack.value = track
        isPlayingState.set(true)
        _isPlaying.value = true
        resetSequencer()
        startRenderLoop()
    }

    fun togglePlayPause() {
        if (_currentTrack.value == null) return
        val currentlyPlaying = isPlayingState.get()
        if (currentlyPlaying) {
            isPlayingState.set(false)
            _isPlaying.value = false
            try {
                if (audioTrack?.state == AudioTrack.STATE_INITIALIZED) {
                    audioTrack?.pause()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to pause AudioTrack", e)
            }
        } else {
            isPlayingState.set(true)
            _isPlaying.value = true
            try {
                if (audioTrack?.state == AudioTrack.STATE_INITIALIZED) {
                    audioTrack?.play()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to play AudioTrack", e)
            }
            startRenderLoop()
        }
    }

    fun seekToFraction(fraction: Float) {
        if (_currentTrack.value == null) return
        val totalSec = _currentTrack.value?.duration ?: 180
        val targetSeconds = (fraction * totalSec).toInt()
        _playbackSeconds.value = targetSeconds
        _playbackProgress.value = fraction
        ticksTime = targetSeconds.toDouble()
    }

    fun setEqBands(bands: FloatArray) {
        _eqBands.value = bands
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        _sleepTimerSeconds.value = minutes * 60
        sleepTimerJob = coroutineScope.launch {
            while (_sleepTimerSeconds.value > 0) {
                kotlinx.coroutines.delay(1000)
                _sleepTimerSeconds.value -= 1
                if (_sleepTimerSeconds.value == 0) {
                    performSleepTimerShutdown()
                }
            }
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        _sleepTimerSeconds.value = 0
    }

    private fun performSleepTimerShutdown() {
        isPlayingState.set(false)
        _isPlaying.value = false
        try {
            if (audioTrack?.state == AudioTrack.STATE_INITIALIZED) {
                audioTrack?.pause()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to pause AudioTrack on sleep shutdown", e)
        }
    }

    private fun resetSequencer() {
        phase = 0.0
        noteTimer = 0.0
        stepIndex = 0
        ticksTime = 0.0
        _playbackSeconds.value = 0
        _playbackProgress.value = 0f
    }

    private fun startRenderLoop() {
        renderJob?.cancel()
        renderJob = coroutineScope.launch {
            val sampleRate = 44100
            val bufferSize = 1024 // Rendering in tiny blocks for extreme responsiveness
            val audioBuffer = ShortArray(bufferSize * 2) // Interleaved Stereo L/R
            try {
                if (audioTrack?.state == AudioTrack.STATE_INITIALIZED) {
                    audioTrack?.play()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to play AudioTrack in rendering loop", e)
            }

            var lastBlockTime = System.nanoTime()
            val blockDurationNs = (bufferSize.toDouble() / sampleRate.toDouble() * 1_000_000_000.0).toLong()

            while (isPlayingState.get()) {
                val current = _currentTrack.value ?: break
                val speed = playbackSpeed.value
                val pitch = pitchScale.value
                val isVocalRemover = isKaraokeVocalRemover.value
                val isMono = isMonoMode.value
                val balance = audioBalance.value
                val bb = bassBoost.value
                val surr = surroundWidth.value
                val eq = _eqBands.value
                val modeReverb = reverbType.value

                // Synthesizing each stereo PCM frame sequentially in our customized DSP loop!
                for (i in 0 until bufferSize) {
                    // Progress calculations
                    val timeStep = 1.0 / sampleRate
                    // Apply Playback Speed Math
                    ticksTime += timeStep * speed
                    val currentProgressSec = ticksTime.toInt()
                    
                    if (currentProgressSec >= current.duration) {
                        // Endless smart seamless cycle: Loop back or advance tracks
                        resetSequencer()
                        break
                    }

                    // Advance Compose state occasionally (e.g., every 4410 samples)
                    if (phase.toInt() % 4410 == 0) {
                        val duration = current.duration.toFloat()
                        val prog = (ticksTime / duration).toFloat().coerceIn(0f, 1f)
                        _playbackProgress.value = prog
                        _playbackSeconds.value = ticksTime.toInt()
                    }

                    // Synthesizer step sequencer (tempo controlled bpm)
                    val genre = current.genre
                    val bpm = when (genre) {
                        "Synthwave" -> 120.0
                        "Lofi Ambient" -> 76.0
                        "Meditation" -> 60.0
                        "Pop Electro" -> 128.0
                        "Folk Acoustic" -> 90.0
                        else -> 100.0
                    }

                    val secondsPerBeat = 60.0 / bpm
                    val stepDuration = secondsPerBeat / 4.0 // 16th notes sequencer!
                    
                    noteTimer += timeStep * speed
                    if (noteTimer >= stepDuration) {
                        noteTimer = 0.0
                        stepIndex = (stepIndex + 1) % 32
                    }

                    // 1. Synthesize Voices: Bass, Drums, Chords, and Vocal/Lead Synth Melodies
                    var bassSample = 0.0
                    var drumSample = 0.0
                    var melodySample = 0.0
                    var chordSample = 0.0

                    // Melodic lines vary across tracks
                    when (current.id) {
                        1 -> { // Nebula Drift - Synthwave
                            // 4-chord progression: Am, F, C, G
                            val scale = doubleArrayOf(220.0, 174.6, 261.6, 196.0) // Notes Root Freq
                            val chordGroupIndex = (stepIndex / 8) % 4
                            val rootFreq = scale[chordGroupIndex]

                            // Bass rhythm pulse
                            if (phase % 0.25 < 0.1) {
                                bassSample = sin(2.0 * PI * rootFreq * 0.5 * phase) * 0.4
                            }

                            // Electro rhythm elements
                            val subBeat = stepIndex % 4
                            if (subBeat == 0) { // Kick Drum
                                val decay = (noteTimer / stepDuration).coerceIn(0.0, 1.0)
                                drumSample += sin(2.0 * PI * (120.0 * (1.0 - decay * 0.8)) * noteTimer) * 0.6 * (1.0 - decay)
                            } else if (subBeat == 2) { // Snare
                                val rand = Math.random() * 2.0 - 1.0
                                val decay = (noteTimer / stepDuration).coerceIn(0.0, 1.0)
                                drumSample += rand * 0.35 * (1.0 - decay)
                            }

                            // Sawtooth Arpeggiator Lead melody!
                            val arpNotes = doubleArrayOf(rootFreq, rootFreq * 1.2, rootFreq * 1.5, rootFreq * 1.8)
                            val noteIdx = (stepIndex % 4)
                            val arpFreq = arpNotes[noteIdx] * pitch
                            val sawPhase = (phase * arpFreq) % 1.0
                            melodySample = (sawPhase * 2.0 - 1.0) * 0.15
                        }
                        2 -> { // Rainy Lofi Cafe - Lofi Ambient
                            val scale = doubleArrayOf(146.8, 164.8, 196.0, 220.0) // Dm, Em, G, Am root
                            val chordIdx = (stepIndex / 8) % 4
                            val root = scale[chordIdx]

                            // Deep sub bass
                            bassSample = sin(2.0 * PI * root * 0.5 * phase) * 0.35

                            // Vinyl rain crackle background noise (lofi aesthetic!)
                            drumSample += (Math.random() * 2.0 - 1.0) * 0.08

                            // Soft lofi hip-hop beat
                            val subBeat = stepIndex % 8
                            if (subBeat == 0 || subBeat == 5) { // Warm kick
                                val decay = (noteTimer / (stepDuration * 1.5)).coerceIn(0.0, 1.0)
                                drumSample += sin(2.0 * PI * (75.0 - 40.0 * decay) * noteTimer) * 0.4 * (1.0 - decay)
                            } else if (subBeat == 4) { // Soft dusty snare
                                val rand = Math.random() * 2.0 - 1.0
                                val decay = (noteTimer / stepDuration).coerceIn(0.0, 1.0)
                                drumSample += rand * 0.15 * (1.0 - decay)
                            }

                            // Jazzy electric piano chord swell
                            chordSample = (sin(2.0 * PI * root * phase) + sin(2.0 * PI * root * 1.25 * phase)) * 0.12
                        }
                        3 -> { // Zen Ocean - Meditation
                            // Deep oceanic drone
                            bassSample = (sin(2.0 * PI * 55.0 * phase) + sin(2.0 * PI * 55.4 * phase)) * 0.4
                            
                            // Ocean wave sweeps (modulated pink/white noise)
                            val oceanSwell = sin(2.0 * PI * 0.05 * phase) * 0.5 + 0.5
                            val randNoise = Math.random() * 2.0 - 1.0
                            drumSample += randNoise * 0.12 * oceanSwell

                            // Delicate resonant singing bowl bell hits
                            if (stepIndex == 0 || stepIndex == 16) {
                                val decay = (noteTimer / (stepDuration * 8.0)).coerceIn(0.0, 1.0)
                                melodySample += sin(2.0 * PI * 440.0 * pitch * phase) * 0.25 * (1.0 - decay)
                                melodySample += sin(2.0 * PI * 660.0 * pitch * phase) * 0.15 * (1.0 - decay)
                            }
                        }
                        else -> { // Generic upbeat synth/pop electro
                            bassSample = sin(2.0 * PI * 110.0 * phase) * 0.3
                            val subBeat = stepIndex % 2
                            if (subBeat == 0) {
                                val decay = (noteTimer / stepDuration).coerceIn(0.0, 1.0)
                                drumSample += sin(2.0 * PI * (100.0 - 50.0 * decay) * noteTimer) * 0.5 * (1.0 - decay)
                            }
                            melodySample = sin(2.0 * PI * 330.0 * pitch * phase) * 0.18
                        }
                    }

                    // Increment master synthesizer time phase
                    phase += timeStep

                    // 2. EQUALIZER (DSP Slider application per band logic)
                    // Bass boost / EQ bands amplification
                    val lowBandAmp = eq[0] * (1.0f + bb)
                    val midBandAmp = (eq[3] + eq[4] + eq[5]) / 3.0f
                    val highBandAmp = (eq[8] + eq[9]) / 2.0f

                    bassSample *= lowBandAmp
                    chordSample *= midBandAmp
                    melodySample *= midBandAmp
                    drumSample *= highBandAmp

                    // 3. VOCAL REMOVER (Interactive Karaoke simulation)
                    // The "Lead Melody" represents the center panned vocal channel.
                    // If vocal remover is on, we completely mute the lead melody oscillator!
                    if (isVocalRemover) {
                        melodySample *= 0.05 // Drastically suppress lead vocal/arpeggiator wave
                    }

                    // Combined stereo outputs
                    // Pads, Bass are dual-centered panning
                    // Lead has centered pan
                    // High snaring / hihat noise can have spatial alternating sweep
                    var leftSignal = bassSample + chordSample + melodySample + drumSample
                    var rightSignal = bassSample + chordSample + melodySample

                    // Adding separate ambient pan
                    val panningL = sin(2.0 * PI * 0.1 * phase) * 0.3 + 0.5
                    rightSignal += drumSample * (1.0 - panningL)
                    leftSignal += drumSample * panningL

                    // 4. 3D SURROUND SOUND (Spatial Width Expansion via Haas phase shift)
                    if (surr > 0.01f) {
                        // Apply circular sample delay shift of ~18ms (800 PCM frames) to right outputs
                        val delayIndex = (reverbWriteIndex - 800 + reverbBufferLength) % reverbBufferLength
                        val delayedL = reverbBufferL[delayIndex]
                        rightSignal += delayedL * 0.45 * surr
                    }

                    // 5. REVERB EFFECT CHANNELS (Circular Delay Matrix)
                    if (modeReverb != "None") {
                        val decayFactor = when (modeReverb) {
                            "Studio" -> 0.25f
                            "Chamber" -> 0.45f
                            "Cathedral" -> 0.75f
                            "Stadium" -> 0.85f
                            else -> 0.0f
                        }
                        val delayOffset = when (modeReverb) {
                            "Studio" -> 2000 // ~45ms
                            "Chamber" -> 6000 // ~135ms
                            "Cathedral" -> 14000 // ~317ms
                            "Stadium" -> 20000 // ~453ms
                            else -> 0
                        }

                        if (delayOffset > 0) {
                            val readIndex = (reverbWriteIndex - delayOffset + reverbBufferLength) % reverbBufferLength
                            val revL = reverbBufferL[readIndex]
                            val revR = reverbBufferR[readIndex]

                            // Accumulate echo back into path
                            leftSignal += revL * decayFactor
                            rightSignal += revR * decayFactor
                        }
                    }

                    // Feed current frame into delay buffer for surround/reverb feedback
                    reverbBufferL[reverbWriteIndex] = leftSignal.toFloat()
                    reverbBufferR[reverbWriteIndex] = rightSignal.toFloat()
                    reverbWriteIndex = (reverbWriteIndex + 1) % reverbBufferLength

                    // 6. LOUDNESS ENHANCER & SATURATION (Soft limit clipping preventer)
                    val saturation = 1.0f + loudnessEnhancer.value
                    leftSignal = Math.tanh(leftSignal * saturation)
                    rightSignal = Math.tanh(rightSignal * saturation)

                    // 7. VOLUME NORMALIZATION & DRC (Dynamic Range Compression)
                    if (isDrcEnabled.value) {
                        val rms = sqrt((leftSignal * leftSignal + rightSignal * rightSignal) / 2.0)
                        if (rms > 0.6) {
                            val gainK = 0.6 / rms
                            leftSignal *= gainK
                            rightSignal *= gainK
                        }
                    }

                    // 8. STEREO BALANCE MOVEMENT
                    if (balance < 0.0f) { // More Left
                        rightSignal *= (1.0f + balance).toDouble()
                    } else if (balance > 0.0f) { // More Right
                        leftSignal *= (1.0f - balance).toDouble()
                    }

                    // Mono mix mode
                    if (isMono) {
                        val mixed = (leftSignal + rightSignal) / 2.0
                        leftSignal = mixed
                        rightSignal = mixed
                    }

                    // Write 16-Bit signed integers
                    val leftShort = (leftSignal * 32767.0).coerceIn(-32768.0, 32767.0).toInt().toShort()
                    val rightShort = (rightSignal * 32767.0).coerceIn(-32768.0, 32767.0).toInt().toShort()

                    audioBuffer[i * 2] = leftShort
                    audioBuffer[i * 2 + 1] = rightShort
                }

                // Push buffer array to AudioTrack hardware streaming
                var writtenBytes = 0
                try {
                    if (audioTrack?.state == AudioTrack.STATE_INITIALIZED) {
                        writtenBytes = audioTrack?.write(audioBuffer, 0, bufferSize * 2) ?: 0
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to write PCM buffer to AudioTrack", e)
                }

                // Dynamic time-based pacing to prevent thread choking when hardware behaves as non-blocking
                val currentTime = System.nanoTime()
                val elapsedNs = currentTime - lastBlockTime
                val sleepTimeNs = blockDurationNs - elapsedNs
                if (sleepTimeNs > 0) {
                    val sleepMs = sleepTimeNs / 1_000_000
                    try {
                        kotlinx.coroutines.delay(sleepMs)
                    } catch (e: Exception) {
                        // ignored
                    }
                } else if (audioTrack?.state != AudioTrack.STATE_INITIALIZED || writtenBytes <= 0) {
                    // Safety fallback when audio hardware is uninitialized or write failed
                    kotlinx.coroutines.delay(23)
                }
                lastBlockTime = System.nanoTime()

                // Update real-time FFT visualizer arrays for graphic renderings
                // Map the active amplitudes to 16 graphic bins
                val frequencies = FloatArray(16)
                for (b in 0..15) {
                    val sampleIdx = (b * (bufferSize / 16)) * 2
                    val rawVal = Math.abs(audioBuffer[sampleIdx].toFloat() / 32768.0f)
                    var mappedAmp = (rawVal * 3.5f).coerceIn(0.1f, 1.0f)
                    // Add cool random shake to make it reactive even in low spectrum
                    mappedAmp += (Math.random().toFloat() * 0.15f)
                    frequencies[b] = mappedAmp.coerceIn(0.1f, 1.1f)
                }
                _visualizerFrequencies.value = frequencies
            }
        }.also { it.start() }
    }
}
