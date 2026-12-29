package com.cyn.music.data

import com.cyn.music.model.LyricLine
import com.cyn.music.model.Song
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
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
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem

const val USER_AGENT = "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"

private class OkDownloader(private val http: OkHttpClient) : Downloader() {
    override fun execute(request: Request): Response {
        val method = request.httpMethod()
        val data = request.dataToSend()
        val body = data?.toRequestBody() ?: if (method == "POST") ByteArray(0).toRequestBody() else null
        val builder = okhttp3.Request.Builder().url(request.url()).method(method, body).header("User-Agent", USER_AGENT)
        for ((name, values) in request.headers()) {
            builder.removeHeader(name)
            for (value in values) builder.addHeader(name, value)
        }
        val result = http.newCall(builder.build()).execute()
        return result.use { r ->
            Response(r.code, r.message, r.headers.toMultimap(), r.body?.string(), r.request.url.toString())
        }
    }
}

private class Stream(val url: String, val label: String, val at: Long)

/** Semua fungsi memblokir: panggil di luar thread utama. */
object Online {
    private val http = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()
    private val started: Boolean by lazy {
        NewPipe.init(OkDownloader(http), Localization("id", "ID"), ContentCountry("ID"))
        true
    }
    private val streams = ConcurrentHashMap<String, Stream>()

    fun search(query: String): List<Song> {
        check(started)
        val music = runCatching { results(query, true) }.getOrDefault(emptyList())
        return if (music.isNotEmpty()) music else results(query, false)
    }

    private fun results(query: String, music: Boolean): List<Song> {
        val extractor = if (music) ServiceList.YouTube.getSearchExtractor(query, listOf("music_songs"), "")
        else ServiceList.YouTube.getSearchExtractor(query)
        extractor.fetchPage()
        return extractor.initialPage.items.filterIsInstance<StreamInfoItem>().mapNotNull { item ->
            val id = Parsers.videoId(item.url) ?: return@mapNotNull null
            Song(id, item.name, item.uploaderName.orEmpty().removeSuffix(" - Topic"), "https://i.ytimg.com/vi/$id/hqdefault.jpg", "cyn://yt/$id")
        }.distinctBy { it.id }
    }

    fun streamUrl(id: String): String {
        streams[id]?.let { if (System.currentTimeMillis() - it.at < 3_600_000) return it.url }
        check(started)
        val info = StreamInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=$id")
        val usable = info.audioStreams.filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
        val best = usable.filter { it.format == MediaFormat.M4A }.ifEmpty { usable }.maxByOrNull { it.averageBitrate }
            ?: throw IOException("Stream audio tidak ditemukan")
        val codec = if (best.format == MediaFormat.M4A) "AAC" else "Opus"
        val label = if (best.averageBitrate > 0) "$codec · ${best.averageBitrate} kbps" else codec
        streams[id] = Stream(best.content, label, System.currentTimeMillis())
        return best.content
    }

    fun label(id: String): String = streams[id]?.label.orEmpty()
    fun forget(id: String) {
        streams.remove(id)
    }

    private fun get(url: String): String? {
        val request = okhttp3.Request.Builder().url(url).header("User-Agent", "CynMusic/1.0").build()
        return http.newCall(request).execute().use { if (it.isSuccessful) it.body?.string() else null }
    }

    private fun fromLrcLib(o: JSONObject): List<LyricLine> {
        val synced = if (o.isNull("syncedLyrics")) "" else o.optString("syncedLyrics")
        if (synced.isNotBlank()) return Parsers.lrc(synced)
        return if (o.isNull("plainLyrics")) emptyList() else Parsers.plain(o.optString("plainLyrics"))
    }

    fun lyrics(title: String, artist: String): List<LyricLine> {
        val (t, a) = Parsers.cleanTitle(title, artist)
        var failure: Throwable? = null
        fun attempt(block: () -> List<LyricLine>): List<LyricLine> =
            runCatching(block).onFailure { failure = it }.getOrDefault(emptyList())

        val base = "https://lrclib.net/api".toHttpUrl()
        var lines = attempt {
            val url = base.newBuilder().addPathSegment("get").addQueryParameter("track_name", t).addQueryParameter("artist_name", a).build()
            get(url.toString())?.let { fromLrcLib(JSONObject(it)) }.orEmpty()
        }
        if (lines.isEmpty()) lines = attempt {
            val url = base.newBuilder().addPathSegment("search").addQueryParameter("q", "$t $a").build()
            val found = JSONArray(get(url.toString()) ?: "[]")
            val all = (0 until found.length()).map { fromLrcLib(found.getJSONObject(it)) }
            all.firstOrNull { l -> l.isNotEmpty() && l[0].ms >= 0 } ?: all.firstOrNull { it.isNotEmpty() }.orEmpty()
        }
        if (lines.isEmpty()) lines = attempt {
            val url = "https://api.lyrics.ovh/v1".toHttpUrl().newBuilder().addPathSegment(a).addPathSegment(t).build()
            get(url.toString())?.let { Parsers.plain(JSONObject(it).optString("lyrics")) }.orEmpty()
        }
        val error = failure
        if (lines.isEmpty() && error != null) throw error
        return lines
    }
}
