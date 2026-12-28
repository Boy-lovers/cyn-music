package com.cynmusic.app

import android.content.Context
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

data class Track(val id: String, val title: String, val artist: String, val durationSec: Long) {
    val thumbUrl: String get() = "https://i.ytimg.com/vi/$id/hqdefault.jpg"
}
data class LyricLine(val timeMs: Long, val text: String)
data class ResolvedAudio(val url: String, val qualityLabel: String)
data class UserPlaylist(val name: String, val trackIds: List<String>)
data class StreakTier(val label: String, val color: Color, val glow: Color)

fun streakTierFor(days: Int): StreakTier = when {
    days >= 50 -> StreakTier("Api Biru", Color(0xFF3B82F6), Color(0x553B82F6))
    days >= 10 -> StreakTier("Api Ungu", Color(0xFFA855F7), Color(0x55A855F7))
    else -> StreakTier("Lilin", Color(0xFFFF8C24), Color(0x55FF8C24))
}

val DEFAULT_SONGS = listOf(
    Track("Lo4_K4relMg", "SNAP", "Rosa Linn", 179),
    Track("RgKAFK5djSk", "See You Again (feat. Charlie Puth)", "Wiz Khalifa", 230),
    Track("kPa7bsKwL-c", "Die With A Smile", "Lady Gaga, Bruno Mars", 252),
    Track("fHI8X4OXluQ", "Blinding Lights", "The Weeknd", 200),
    Track("8xg3vE8Ie_E", "Love Story", "Taylor Swift", 235),
    Track("JGwWNGJdvx8", "Shape of You", "Ed Sheeran", 233)
)

data class PersistedState(
    val userName: String = "Cyn User",
    val userHandle: String = "@cynmusic",
    val streakDays: Int = 0,
    val listenedTodaySec: Int = 0,
    val streakIncrementedToday: Boolean = false,
    val likedIds: Set<String> = emptySet(),
    val historyIds: List<String> = emptyList(),
    val searchHistory: List<String> = emptyList(),
    val playlists: List<UserPlaylist> = emptyList(),
    val fairyLightsOn: Boolean = true,
    val lyricStyle: String = "baris",
    val playerLayout: String = "tegak",
    val playerBackdrop: String = "kabut",
    val eqPreset: String = "Jernih"
)

class PrefsStore(context: Context) {
    private val prefs = context.getSharedPreferences("cyn_music_v3", Context.MODE_PRIVATE)
    fun load(): PersistedState {
        val raw = prefs.getString("state", null) ?: return PersistedState()
        return runCatching {
            val o = JSONObject(raw)
            val liked = mutableSetOf<String>()
            o.optJSONArray("likedIds")?.let { a -> for (i in 0 until a.length()) liked.add(a.getString(i)) }
            val hist = mutableListOf<String>()
            o.optJSONArray("historyIds")?.let { a -> for (i in 0 until a.length()) hist.add(a.getString(i)) }
            val sh = mutableListOf<String>()
            o.optJSONArray("searchHistory")?.let { a -> for (i in 0 until a.length()) sh.add(a.getString(i)) }
            val pls = mutableListOf<UserPlaylist>()
            o.optJSONArray("playlists")?.let { a ->
                for (i in 0 until a.length()) {
                    val p = a.getJSONObject(i)
                    val ids = mutableListOf<String>()
                    p.optJSONArray("trackIds")?.let { ta -> for (j in 0 until ta.length()) ids.add(ta.getString(j)) }
                    pls.add(UserPlaylist(p.optString("name", "Playlist"), ids))
                }
            }
            PersistedState(
                userName = o.optString("userName", "Cyn User"),
                userHandle = o.optString("userHandle", "@cynmusic"),
                streakDays = o.optInt("streakDays", 0),
                listenedTodaySec = o.optInt("listenedTodaySec", 0),
                streakIncrementedToday = o.optBoolean("streakIncrementedToday", false),
                likedIds = liked, historyIds = hist, searchHistory = sh, playlists = pls,
                fairyLightsOn = o.optBoolean("fairyLightsOn", true),
                lyricStyle = o.optString("lyricStyle", "baris"),
                playerLayout = o.optString("playerLayout", "tegak"),
                playerBackdrop = o.optString("playerBackdrop", "kabut"),
                eqPreset = o.optString("eqPreset", "Jernih")
            )
        }.getOrDefault(PersistedState())
    }
    fun save(s: PersistedState) {
        val o = JSONObject()
        o.put("userName", s.userName).put("userHandle", s.userHandle)
        o.put("streakDays", s.streakDays).put("listenedTodaySec", s.listenedTodaySec)
        o.put("streakIncrementedToday", s.streakIncrementedToday)
        o.put("likedIds", JSONArray(s.likedIds.toList()))
        o.put("historyIds", JSONArray(s.historyIds.take(100)))
        o.put("searchHistory", JSONArray(s.searchHistory.take(20)))
        val pls = JSONArray()
        s.playlists.forEach { pls.put(JSONObject().put("name", it.name).put("trackIds", JSONArray(it.trackIds))) }
        o.put("playlists", pls).put("fairyLightsOn", s.fairyLightsOn)
        o.put("lyricStyle", s.lyricStyle).put("playerLayout", s.playerLayout)
        o.put("playerBackdrop", s.playerBackdrop).put("eqPreset", s.eqPreset)
        prefs.edit().putString("state", o.toString()).apply()
    }
}

fun formatTime(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    return "${total / 60L}:${(total % 60L).toString().padStart(2, '0')}"
}
