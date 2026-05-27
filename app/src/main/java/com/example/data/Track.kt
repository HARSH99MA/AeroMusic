package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tracks")
data class Track(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Int, // in seconds
    val genre: String,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayed: Long = 0,
    val isHidden: Boolean = false,
    val folderPath: String = "Internal Memory/Music",
    val primaryColor: String = "#FF1E1E24" // Cool Hex String representation for adaptive background gradient in UI
)
