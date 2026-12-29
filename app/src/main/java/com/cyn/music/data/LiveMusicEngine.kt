package com.cyn.music.data

import com.cyn.music.model.LyricLine
import com.cyn.music.model.Playlist
import com.cyn.music.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.util.concurrent.TimeUnit

const val USER_AGENT = "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"

class CynOkHttpDownloader(private val http: OkHttpClient) : Downloader() {
    override fun execute(request: Request): Response {
        val method = request.httpMethod()
        val data = request.dataToSend()
        val body = data?.toRequestBody() ?: if (method == "POST") ByteArray(0).toRequestBody() else null
        val builder = okhttp3.Request.Builder().url(request.url()).method(method, body).header("User-Agent", USER_AGENT)
        request.headers().forEach { (name, values) ->
            builder.removeHeader(name)
            values.forEach { builder.addHeader(name, it) }
        }
        return http.newCall(builder.build()).execute().use { r ->
            Response(r.code, r.message, r.headers.toMultimap(), r.body?.string(), r.request.url.toString())
        }
    }
}

data class Resolved(val url: String, val label: String, val kbps: Int)

object LiveMusicEngine {
    val http: OkHttpClient by lazy {
        OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()
    }
    private val ready: Boolean by lazy {
        NewPipe.init(CynOkHttpDownloader(http), Localization("id", "ID"), org.schabi.newpipe.extractor.localization.ContentCountry("ID"))
        true
    }

    private fun watchUrl(id: String) = "https://www.youtube.com/watch?v=$id"

    fun searchYouTube(query: String): List<Song> {
        check(ready)
        fun run(music: Boolean): List<Song> {
            val extractor = if (music) ServiceList.YouTube.getSearchExtractor(query, listOf("music_songs"), "")
            else ServiceList.YouTube.getSearchExtractor(query)
            extractor.fetchPage()
            return extractor.initialPage.items.filterIsInstance<StreamInfoItem>().mapNotNull { item ->
                val vid = Parsers.videoId(item.url) ?: return@mapNotNull null
                Song(
                    id = vid,
                    title = item.name,
                    artist = item.uploaderName.orEmpty().removeSuffix(" - Topic"),
                    durationSec = item.duration.toInt().coerceAtLeast(0),
                    art = vid.hashCode().mod(6),
                    artworkUrl = "https://i.ytimg.com/vi/$vid/hqdefault.jpg",
                )
            }.distinctBy { it.id }
        }
        return runCatching { run(true) }.getOrNull()?.takeIf { it.isNotEmpty() } ?: run(false)
    }

    /** [quality]: 0 hemat, 1 seimbang (±128 kbps), 2 ke atas tertinggi. M4A diutamakan. */
    fun resolveAudio(videoId: String, quality: Int = 3): Resolved? {
        check(ready)
        val info = StreamInfo.getInfo(ServiceList.YouTube, watchUrl(videoId))
        val usable = info.audioStreams.filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
        val pool = usable.filter { it.format == MediaFormat.M4A }.ifEmpty { usable }
        val best = when (quality) {
            0 -> pool.minByOrNull { it.averageBitrate }
            1 -> pool.minByOrNull { kotlin.math.abs(it.averageBitrate - 128) }
            else -> pool.maxByOrNull { it.averageBitrate }
        } ?: return null
        return Resolved(best.content, best.format?.toString() ?: "Audio", best.averageBitrate)
    }

    fun resolveAudioUrl(videoId: String): Pair<String, String>? =
        resolveAudio(videoId)?.let { it.url to "${it.label} · ${it.kbps} kbps" }

    /** Stream video yang sudah berisi audio (progresif). */
    fun resolveVideoUrl(videoId: String): String? {
        check(ready)
        val info = StreamInfo.getInfo(ServiceList.YouTube, watchUrl(videoId))
        return info.videoStreams.filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
            .maxByOrNull { it.getResolution().removeSuffix("p").toIntOrNull() ?: 0 }?.content
    }

    private fun get(url: String): String? {
        val request = okhttp3.Request.Builder().url(url).header("User-Agent", "CynMusic/0.2").build()
        return http.newCall(request).execute().use { if (it.isSuccessful) it.body?.string() else null }
    }

    private fun fromLrcLib(o: JSONObject): List<LyricLine> {
        val synced = if (o.isNull("syncedLyrics")) "" else o.optString("syncedLyrics")
        if (synced.isNotBlank()) return Parsers.lrc(synced)
        return if (o.isNull("plainLyrics")) emptyList() else Parsers.plain(o.optString("plainLyrics"))
    }

    /** Melempar galat jaringan hanya bila semua sumber gagal dihubungi. */
    fun fetchLyrics(title: String, artist: String): List<LyricLine> {
        val (t, a) = Parsers.cleanTitle(title, artist)
        val base = "https://lrclib.net/api".toHttpUrl()
        var failure: Throwable? = null
        fun attempt(block: () -> List<LyricLine>): List<LyricLine> =
            runCatching(block).onFailure { failure = it }.getOrDefault(emptyList())

        var lines = attempt {
            val url = base.newBuilder().addPathSegment("get").addQueryParameter("track_name", t).addQueryParameter("artist_name", a).build()
            get(url.toString())?.let { fromLrcLib(JSONObject(it)) }.orEmpty()
        }
        if (lines.isEmpty()) lines = attempt {
            val url = base.newBuilder().addPathSegment("search").addQueryParameter("q", "$t $a").build()
            val results = JSONArray(get(url.toString()) ?: "[]")
            val all = (0 until results.length()).map { fromLrcLib(results.getJSONObject(it)) }
            all.firstOrNull { l -> l.firstOrNull()?.timeSec?.let { it >= 0 } == true } ?: all.firstOrNull { it.isNotEmpty() }.orEmpty()
        }
        if (lines.isEmpty()) lines = attempt {
            val url = "https://api.lyrics.ovh/v1".toHttpUrl().newBuilder().addPathSegment(a).addPathSegment(t).build()
            get(url.toString())?.let { Parsers.plain(JSONObject(it).optString("lyrics")) }.orEmpty()
        }
        if (lines.isEmpty()) failure?.let { throw it }
        return lines
    }
}

class LiveMusicRepository(private val store: Store) : MusicRepository {
    override val isDemo = false
    private var last: List<Song> = emptyList()
    override fun songs() = last
    override fun playlists() = store.library.value.playlists
    override suspend fun search(query: String): List<Song> = withContext(Dispatchers.IO) {
        LiveMusicEngine.searchYouTube(query).also { last = it }
    }
}

class LiveLyricsRepository : LyricsRepository {
    override suspend fun lyrics(song: Song) = withContext(Dispatchers.IO) {
        LiveMusicEngine.fetchLyrics(song.title, song.artist)
    }
}
