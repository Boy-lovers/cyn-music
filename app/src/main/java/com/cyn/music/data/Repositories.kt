package com.cyn.music.data

import com.cyn.music.model.LyricLine
import com.cyn.music.model.Playlist
import com.cyn.music.model.Song

interface MusicRepository {
    val isDemo: Boolean
    fun songs(): List<Song>
    fun playlists(): List<Playlist>
    suspend fun search(query: String): List<Song>
}

interface LyricsRepository {
    suspend fun lyrics(song: Song): List<LyricLine>
}
