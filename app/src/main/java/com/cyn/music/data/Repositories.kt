package com.cyn.music.data

import com.cyn.music.model.LyricLine
import com.cyn.music.model.Playlist
import com.cyn.music.model.Song

/** Sambungkan penyedia resmi (mis. YouTube Data API) dengan mengimplementasikan kontrak ini. */
interface MusicRepository {
    val isDemo: Boolean
    fun songs(): List<Song>
    fun playlists(): List<Playlist>
    suspend fun search(query: String): List<Song>
}

/** Hanya untuk sumber lirik berlisensi. */
interface LyricsRepository {
    suspend fun lyrics(songId: String): List<LyricLine>
}
