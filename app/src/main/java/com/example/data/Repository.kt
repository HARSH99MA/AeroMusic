package com.example.data

import kotlinx.coroutines.flow.Flow
import java.lang.System.currentTimeMillis

class MusicRepository(
    private val trackDao: TrackDao,
    private val playlistDao: PlaylistDao,
    private val playHistoryDao: PlayHistoryDao
) {
    val allTracks: Flow<List<Track>> = trackDao.getAllTracks()
    val favorites: Flow<List<Track>> = trackDao.getFavorites()
    val allPlaylists: Flow<List<Playlist>> = playlistDao.getAllPlaylists()
    val recentlyPlayed: Flow<List<Track>> = playHistoryDao.getRecentlyPlayed()
    val mostPlayed: Flow<List<Track>> = playHistoryDao.getMostPlayed()
    val genreStats: Flow<List<GenreStat>> = playHistoryDao.getGenreStats()

    fun getPlaylistTracks(playlistId: Int): Flow<List<Track>> {
        return playlistDao.getPlaylistTracks(playlistId)
    }

    suspend fun getTrackById(trackId: Int): Track? {
        return trackDao.getTrackById(trackId)
    }

    suspend fun toggleFavorite(trackId: Int) {
        val track = trackDao.getTrackById(trackId)
        if (track != null) {
            trackDao.update(track.copy(isFavorite = !track.isFavorite))
        }
    }

    suspend fun updateTrackPlayCount(trackId: Int) {
        val track = trackDao.getTrackById(trackId)
        if (track != null) {
            val updated = track.copy(
                playCount = track.playCount + 1,
                lastPlayed = currentTimeMillis()
            )
            trackDao.update(updated)
            
            // Also log to Play History
            playHistoryDao.insertHistoryEntry(
                PlayHistory(trackId = trackId, durationListened = track.duration)
            )
        }
    }

    suspend fun createPlaylist(name: String, description: String = "") {
        playlistDao.insertPlaylist(Playlist(name = name, description = description))
    }

    suspend fun deletePlaylist(playlistId: Int) {
        playlistDao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Int, trackId: Int) {
        playlistDao.insertPlaylistTrack(PlaylistTrack(playlistId, trackId))
    }

    suspend fun removeTrackFromPlaylist(playlistId: Int, trackId: Int) {
        playlistDao.deletePlaylistTrack(playlistId, trackId)
    }

    suspend fun updateTrack(track: Track) {
        trackDao.update(track)
    }

    suspend fun insertTrack(track: Track) {
        trackDao.insert(track)
    }

    suspend fun deleteTrackById(trackId: Int) {
        trackDao.deleteTrackById(trackId)
    }

    suspend fun clearHistory() {
        playHistoryDao.clearHistory()
    }
}
