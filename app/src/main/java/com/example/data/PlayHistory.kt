package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "play_history")
data class PlayHistory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val trackId: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val durationListened: Int = 0 // in seconds
)
