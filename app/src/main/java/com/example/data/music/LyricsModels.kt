package com.example.data.music

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_lyrics")
data class CachedLyricsEntity(
    @PrimaryKey val trackKey: String,
    val syncedLrc: String? = null,
    val plainLyrics: String? = null,
    val isInstrumental: Boolean = false,
    val fetchedAt: Long
)
