package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiService
import com.example.ai.Recommendation
import com.example.audio.DSPPlaybackEngine
import com.example.data.AppDatabase
import com.example.data.GenreStat
import com.example.data.MusicRepository
import com.example.data.Playlist
import com.example.data.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class AudioTheme {
    ATMOSPHERIC,
    MATERIAL_YOU,
    GLASSMORPHISM,
    AMOLED_DARK,
    NEON_CYBERPUNK,
    RETRO_CASSETTE
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    // Database and Repository Singletons
    private val database = AppDatabase.getDatabase(application, viewModelScope)
    val repository = MusicRepository(
        database.trackDao(),
        database.playlistDao(),
        database.playHistoryDao()
    )

    // Hardware Audio and AI Services Singletons
    val playbackEngine = DSPPlaybackEngine()
    private val geminiService = GeminiService()

    // --- Observable Global Flow States ---
    val allTracks = repository.allTracks
    val favorites = repository.favorites
    val playlists = repository.allPlaylists
    val recentlyPlayed = repository.recentlyPlayed
    val mostPlayed = repository.mostPlayed
    val genreStats = repository.genreStats

    // Playback state replication
    private val _currentQueue = MutableStateFlow<List<Track>>(emptyList())
    val currentQueue: StateFlow<List<Track>> = _currentQueue.asStateFlow()

    private val _currentQueueIndex = MutableStateFlow(-1)
    val currentQueueIndex: StateFlow<Int> = _currentQueueIndex.asStateFlow()

    val currentTrack = playbackEngine.currentTrack
    val isPlaying = playbackEngine.isPlaying
    val progress = playbackEngine.playbackProgress
    val seconds = playbackEngine.playbackSeconds
    val frequencies = playbackEngine.visualizerFrequencies
    val sleepTimerRemaining = playbackEngine.sleepTimerSeconds

    // UI Styles & Appearance Settings
    private val _activeTheme = MutableStateFlow(AudioTheme.ATMOSPHERIC)
    val activeTheme: StateFlow<AudioTheme> = _activeTheme.asStateFlow()

    // AI Dynamic states
    private val _aiDjLog = MutableStateFlow<List<String>>(
        listOf("*(AI DJ Core Initialized)* Ready to scan your audio matrix. Transition voices loaded.")
    )
    val aiDjLog: StateFlow<List<String>> = _aiDjLog.asStateFlow()

    private val _isGeneratingDjIntro = MutableStateFlow(false)
    val isGeneratingDjIntro: StateFlow<Boolean> = _isGeneratingDjIntro.asStateFlow()

    private val _activeLyricsLines = MutableStateFlow<List<String>>(emptyList())
    val activeLyricsLines: StateFlow<List<String>> = _activeLyricsLines.asStateFlow()

    private val _currentActiveLyricIndex = MutableStateFlow(0)
    val currentActiveLyricIndex: StateFlow<Int> = _currentActiveLyricIndex.asStateFlow()

    private val _isGeneratingLyrics = MutableStateFlow(false)
    val isGeneratingLyrics: StateFlow<Boolean> = _isGeneratingLyrics.asStateFlow()

    private val _aiSuggestions = MutableStateFlow<List<Recommendation>>(emptyList())
    val aiSuggestions: StateFlow<List<Recommendation>> = _aiSuggestions.asStateFlow()

    private val _isGeneratingSuggestions = MutableStateFlow(false)
    val isGeneratingSuggestions: StateFlow<Boolean> = _isGeneratingSuggestions.asStateFlow()

    private val _vocalRemoverActive = playbackEngine.isKaraokeVocalRemover
    val vocalRemoverActive = _vocalRemoverActive

    private val _smartShuffleActive = MutableStateFlow(false)
    val smartShuffleActive: StateFlow<Boolean> = _smartShuffleActive.asStateFlow()

    // EQ Preset Configuration
    private val _eqActivePreset = MutableStateFlow("Custom/Flat")
    val eqActivePreset: StateFlow<String> = _eqActivePreset.asStateFlow()

    // Interactive Advanced Settings
    var isEdgeLightingEnabled = MutableStateFlow(true)
    var isGaplessPlaybackEnabled = MutableStateFlow(true)
    var isBluetoothAutoPlayEnabled = MutableStateFlow(false)
    var partyModeEnabled = MutableStateFlow(false)

    init {
        // Collect tracks to initialize local queue
        viewModelScope.launch {
            allTracks.collectLatest { list ->
                if (list.isNotEmpty() && _currentQueue.value.isEmpty()) {
                    _currentQueue.value = list
                    _currentQueueIndex.value = 0
                }
            }
        }

        // Monitor track progress specifically to synchronize Karaoke lyrics
        viewModelScope.launch {
            seconds.collectLatest { elapsed ->
                synchronizeActiveLyricsRow(elapsed)
            }
        }
        
        // Monitor track changes to trigger AI DJ announcements on transitions
        viewModelScope.launch {
            currentTrack.collectLatest { newTrack ->
                if (newTrack != null) {
                    // Update play statistics in database
                    viewModelScope.launch {
                        repository.updateTrackPlayCount(newTrack.id)
                    }
                    generateAiDjAnnounceTransition()
                    fetchActiveLyrics(newTrack)
                }
            }
        }
    }

    // --- Audio Playback controls ---
    fun selectAndPlay(track: Track, newQueue: List<Track>) {
        _currentQueue.value = newQueue
        val idx = newQueue.indexOfFirst { it.id == track.id }
        _currentQueueIndex.value = if (idx != -1) idx else 0
        playbackEngine.playTrack(track)
    }

    fun togglePlayPause() {
        if (currentTrack.value == null && _currentQueue.value.isNotEmpty()) {
            val idx = _currentQueueIndex.value.coerceAtLeast(0)
            selectAndPlay(_currentQueue.value[idx], _currentQueue.value)
        } else {
            playbackEngine.togglePlayPause()
        }
    }

    fun playNext() {
        val q = _currentQueue.value
        if (q.isEmpty()) return
        var nextIdx = _currentQueueIndex.value + 1
        if (smartShuffleActive.value) {
            nextIdx = (Math.random() * q.size).toInt()
        } else if (nextIdx >= q.size) {
            nextIdx = 0
        }
        _currentQueueIndex.value = nextIdx
        playbackEngine.playTrack(q[nextIdx])
    }

    fun playPrevious() {
        val q = _currentQueue.value
        if (q.isEmpty()) return
        var nextIdx = _currentQueueIndex.value - 1
        if (nextIdx < 0) {
            nextIdx = q.size - 1
        }
        _currentQueueIndex.value = nextIdx
        playbackEngine.playTrack(q[nextIdx])
    }

    fun toggleSmartShuffle() {
        _smartShuffleActive.value = !_smartShuffleActive.value
    }

    fun seekTo(fraction: Float) {
        playbackEngine.seekToFraction(fraction)
    }

    // --- Database Playlist Operations ---
    fun createCustomPlaylist(name: String, desc: String) {
        viewModelScope.launch {
            repository.createPlaylist(name, desc)
        }
    }

    fun addTrackToPlaylist(playlistId: Int, trackId: Int) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, trackId)
        }
    }

    fun removeTrackFromPlaylist(playlistId: Int, trackId: Int) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun toggleFavorite(trackId: Int) {
        viewModelScope.launch {
            repository.toggleFavorite(trackId)
        }
    }

    fun deleteTrack(trackId: Int) {
        viewModelScope.launch {
            repository.deleteTrackById(trackId)
            // Fix index boundaries
            val q = _currentQueue.value.filter { it.id != trackId }
            _currentQueue.value = q
            if (_currentQueueIndex.value >= q.size) {
                _currentQueueIndex.value = q.size - 1
            }
        }
    }

    fun toggleVocalRemover() {
        playbackEngine.isKaraokeVocalRemover.value = !playbackEngine.isKaraokeVocalRemover.value
    }

    // --- Equalizer Controls & Presets ---
    fun applyEqualizerBand(bandIndex: Int, value: Float) {
        val bands = playbackEngine.eqBands.value.copyOf()
        if (bandIndex in bands.indices) {
            bands[bandIndex] = value
            playbackEngine.setEqBands(bands)
            _eqActivePreset.value = "Custom/Unsaved"
        }
    }

    fun applyEqPreset(presetName: String) {
        _eqActivePreset.value = presetName
        val presetBands = when (presetName) {
            "Heavy Bass Boost" -> floatArrayOf(2.0f, 1.8f, 1.4f, 1.1f, 1.0f, 0.9f, 0.8f, 0.7f, 0.6f, 0.5f)
            "Aero Space Pop" -> floatArrayOf(1.2f, 1.1f, 1.0f, 0.8f, 0.9f, 1.2f, 1.4f, 1.5f, 1.3f, 1.1f)
            "Cyber Grind Electro" -> floatArrayOf(1.5f, 1.4f, 1.0f, 1.1f, 0.8f, 1.2f, 1.5f, 1.6f, 1.4f, 1.5f)
            "Acoustic Warm Live" -> floatArrayOf(1.3f, 1.3f, 1.2f, 1.1f, 1.0f, 1.0f, 1.1f, 1.0f, 0.9f, 0.8f)
            "Vibrational Zen" -> floatArrayOf(0.9f, 0.8f, 1.0f, 1.1f, 1.2f, 1.2f, 1.1f, 1.0f, 0.9f, 0.8f)
            else -> FloatArray(10) { 1.0f } // Flat / Normal
        }
        playbackEngine.setEqBands(presetBands)
        // Also sync bass boost dial for low bands
        if (presetName == "Heavy Bass Boost") {
            playbackEngine.bassBoost.value = 1.6f
        } else if (presetName == "Vibrational Zen") {
            playbackEngine.bassBoost.value = 0.2f
        }
    }

    // --- Theme Settings ---
    fun setTheme(theme: AudioTheme) {
        _activeTheme.value = theme
    }

    // --- AI DJ Transitions ---
    private fun generateAiDjAnnounceTransition() {
        val track = currentTrack.value ?: return
        val currentQueueList = _currentQueue.value
        val idx = _currentQueueIndex.value
        
        // Find previous played song
        val previousTrack = if (idx > 0 && idx - 1 < currentQueueList.size) {
            currentQueueList[idx - 1]
        } else {
            null
        }

        viewModelScope.launch {
            _isGeneratingDjIntro.value = true
            val announcerText = geminiService.generateDJIntro(
                oldSong = previousTrack?.title ?: "No past track",
                oldArtist = previousTrack?.artist ?: "Silence matrix",
                newSong = track.title,
                newArtist = track.artist
            )
            // Add announcement log
            val list = _aiDjLog.value.toMutableList()
            list.add(0, announcerText) // Prefix on top
            _aiDjLog.value = list.take(15) // Keep last 15 voiceovers
            _isGeneratingDjIntro.value = false
        }
    }

    // --- AI Lyrics Synchronizer ---
    fun fetchActiveLyrics(track: Track, translateTo: String? = null) {
        viewModelScope.launch {
            _isGeneratingLyrics.value = true
            _currentActiveLyricIndex.value = 0
            val lines = geminiService.generateLyrics(track.title, track.artist, track.genre, translateTo)
            _activeLyricsLines.value = lines
            _isGeneratingLyrics.value = false
        }
    }

    private fun synchronizeActiveLyricsRow(secondsElapsed: Int) {
        val lines = _activeLyricsLines.value
        if (lines.isEmpty()) return

        var activeIdx = 0
        for (i in lines.indices) {
            val line = lines[i]
            val regex = Regex("\\[(\\d{2}):(\\d{2})\\]")
            val match = regex.find(line)
            if (match != null) {
                val min = match.groupValues[1].toInt()
                val sec = match.groupValues[2].toInt()
                val totalSec = min * 60 + sec
                if (secondsElapsed >= totalSec) {
                    activeIdx = i
                }
            }
        }
        _currentActiveLyricIndex.value = activeIdx
    }

    // --- Mood Search Suggestions ---
    fun getMoodSuggestions(mood: String) {
        viewModelScope.launch {
            _isGeneratingSuggestions.value = true
            val recommendations = geminiService.getMoodRecommendations(mood)
            _aiSuggestions.value = recommendations
            _isGeneratingSuggestions.value = false
        }
    }

    // --- Advanced Tools simulations ---
    // Fast mock tools for Ringtone Cutters or Audio Tag Editors to avoid dead-ends
    fun saveRingtonesCutter(startSec: Int, endSec: Int): Boolean {
        // Returns success output
        return true
    }

    fun updateTags(title: String, artist: String, album: String, genre: String) {
        val track = currentTrack.value ?: return
        viewModelScope.launch {
            val updated = track.copy(title = title, artist = artist, album = album, genre = genre)
            repository.updateTrack(updated)
            // Reload into active state and sync queue list
            playbackEngine.playTrack(updated)
            val updatedQueue = _currentQueue.value.map { if (it.id == updated.id) updated else it }
            _currentQueue.value = updatedQueue
        }
    }

    fun optimizeCache(context: File) {
        // Recycles space
        viewModelScope.launch {
            repository.clearHistory()
        }
    }
}

class MainViewModelFactory(
    private val application: Application
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
