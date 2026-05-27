package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

data class GenreStat(
    val genre: String,
    val count: Int
)

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks WHERE isHidden = 0 ORDER BY id ASC")
    fun getAllTracks(): Flow<List<Track>>

    @Query("SELECT * FROM tracks WHERE isFavorite = 1 AND isHidden = 0")
    fun getFavorites(): Flow<List<Track>>

    @Query("SELECT * FROM tracks WHERE id = :id")
    suspend fun getTrackById(id: Int): Track?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(track: Track)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tracks: List<Track>)

    @Update
    suspend fun update(track: Track)

    @Query("DELETE FROM tracks WHERE id = :id")
    suspend fun deleteTrackById(id: Int)
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists WHERE isHidden = 0")
    fun getAllPlaylists(): Flow<List<Playlist>>

    @Query("""
        SELECT t.* FROM tracks t 
        INNER JOIN playlist_tracks pt ON t.id = pt.trackId 
        WHERE pt.playlistId = :playlistId AND t.isHidden = 0
    """)
    fun getPlaylistTracks(playlistId: Int): Flow<List<Track>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: Playlist): Long

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTrack(playlistTrack: PlaylistTrack)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun deletePlaylistTrack(playlistId: Int, trackId: Int)
}

@Dao
interface PlayHistoryDao {
    @Query("""
        SELECT t.* FROM tracks t 
        INNER JOIN play_history h ON t.id = h.trackId 
        ORDER BY h.timestamp DESC LIMIT 30
    """)
    fun getRecentlyPlayed(): Flow<List<Track>>

    @Query("""
        SELECT t.* FROM tracks t 
        ORDER BY t.playCount DESC LIMIT 30
    """)
    fun getMostPlayed(): Flow<List<Track>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistoryEntry(entry: PlayHistory)

    @Query("SELECT genre, COUNT(*) as count FROM tracks GROUP BY genre ORDER BY count DESC")
    fun getGenreStats(): Flow<List<GenreStat>>
    
    @Query("DELETE FROM play_history")
    suspend fun clearHistory()
}

@Database(entities = [Track::class, Playlist::class, PlaylistTrack::class, PlayHistory::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun playHistoryDao(): PlayHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "aero_music_database"
                )
                .addCallback(AppDatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class AppDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDatabase(database)
                }
            }
        }

        suspend fun populateDatabase(db: AppDatabase) {
            val trackDao = db.trackDao()
            val playlistDao = db.playlistDao()

            // Pre-bake beautiful synthetic songs which play beautifully using our dsp audio synthesis engine
            val initialTracks = listOf(
                Track(
                    id = 1,
                    title = "Nebula Drift",
                    artist = "Hyper Cyber",
                    album = "Retro Galaxies",
                    duration = 192,
                    genre = "Synthwave",
                    isFavorite = true,
                    primaryColor = "#FF332940" // Deep Purple Cyberpunk theme
                ),
                Track(
                    id = 2,
                    title = "Rainy Lofi Cafe",
                    artist = "Chillscape Duo",
                    album = "Beats & Brews",
                    duration = 240,
                    genre = "Lofi Ambient",
                    isFavorite = false,
                    primaryColor = "#FF22333B" // Misty Slate Cool tone
                ),
                Track(
                    id = 3,
                    title = "Zen Ocean",
                    artist = "Soluna Resonance",
                    album = "Inner Tranquility",
                    duration = 320,
                    genre = "Meditation",
                    isFavorite = true,
                    primaryColor = "#FF132E35" // Oceanic Teal Deep theme
                ),
                Track(
                    id = 4,
                    title = "Synti-Pop Velocity",
                    artist = "Neon Flash",
                    album = "Starlit Boulevard",
                    duration = 168,
                    genre = "Pop Electro",
                    isFavorite = false,
                    primaryColor = "#FF4E1A3D" // Neon Pink glow
                ),
                Track(
                    id = 5,
                    title = "Acoustic Fireplace",
                    artist = "Fireside Guitarist",
                    album = "Cozy Cabin Tapes",
                    duration = 205,
                    genre = "Folk Acoustic",
                    isFavorite = false,
                    primaryColor = "#FF3E2723" // Warm Coffee Amber
                ),
                Track(
                    id = 6,
                    title = "Quantum Void",
                    artist = "Dark Matter",
                    album = "Gravitational Collapse",
                    duration = 280,
                    genre = "Dark Tech",
                    isFavorite = false,
                    primaryColor = "#FF121212" // True AMOLED Black theme
                )
            )

            trackDao.insertAll(initialTracks)

            // Dynamic Playlists Configuration
            val chillVibeId = playlistDao.insertPlaylist(
                Playlist(name = "Midnight Chill", description = "Perfect lofi, ambient acoustic jams for late nights.")
            )
            val cyberDriveId = playlistDao.insertPlaylist(
                Playlist(name = "Cyberpunk Drive", description = "High-energy retro futurescape synth beats.")
            )

            // Associate tracks appropriately
            playlistDao.insertPlaylistTrack(PlaylistTrack(chillVibeId.toInt(), 2))
            playlistDao.insertPlaylistTrack(PlaylistTrack(chillVibeId.toInt(), 3))
            playlistDao.insertPlaylistTrack(PlaylistTrack(chillVibeId.toInt(), 5))

            playlistDao.insertPlaylistTrack(PlaylistTrack(cyberDriveId.toInt(), 1))
            playlistDao.insertPlaylistTrack(PlaylistTrack(cyberDriveId.toInt(), 4))
            playlistDao.insertPlaylistTrack(PlaylistTrack(cyberDriveId.toInt(), 6))
        }
    }
}
