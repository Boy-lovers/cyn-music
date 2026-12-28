package com.cynmusic.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object MusicEngine {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    @Volatile private var initialized = false
    private fun ensureInit() {
        if (!initialized) synchronized(this) {
            if (!initialized) {
                NewPipe.init(OkHttpDownloader(client), Localization("ID", "id"))
                initialized = true
            }
        }
    }

    suspend fun searchYouTube(query: String): List<Track> = withContext(Dispatchers.IO) {
        ensureInit()
        val info = SearchInfo.getInfo(ServiceList.YouTube, ServiceList.YouTube.searchQHFactory.fromQuery(query))
        info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull { item ->
            val vid = extractVideoId(item.url) ?: return@mapNotNull null
            Track(vid, item.name.orEmpty().ifBlank { "Tanpa Judul" }, item.uploaderName.orEmpty().ifBlank { "YouTube" }, item.duration.coerceAtLeast(0L))
        }.take(16)
    }

    suspend fun resolveAudioStream(videoId: String): ResolvedAudio = withContext(Dispatchers.IO) {
        ensureInit()
        val info = StreamInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=$videoId")
        val chosen = info.audioStreams.filter { it.content.isNotBlank() }
            .sortedWith(
                compareByDescending<org.schabi.newpipe.extractor.stream.AudioStream> {
                    it.format?.name?.contains("M4A", ignoreCase = true) == true
                }.thenByDescending { it.averageBitrate }
            )
            .firstOrNull() ?: error("Stream audio tidak ditemukan")
        val fmt = chosen.format?.name ?: "Opus"
        val kbps = if (chosen.averageBitrate > 0) chosen.averageBitrate else 131
        ResolvedAudio(chosen.content, "$fmt · $kbps kbps")
    }

    suspend fun fetchLyrics(title: String, artist: String): List<LyricLine> = withContext(Dispatchers.IO) {
        val ct = cleanQuery(title)
        val ca = artist.substringBefore(",").substringBefore("feat.").trim()
        parseLrcLibGet(ct, ca)?.let { return@withContext it }
        parseLrcLibSearch(ct, ca)?.let { return@withContext it }
        parseLyricsOvh(ct, ca)?.let { return@withContext it }
        emptyList()
    }

    private fun parseLrcLibGet(title: String, artist: String): List<LyricLine>? = runCatching {
        val body = httpGet("https://lrclib.net/api/get?track_name=${URLEncoder.encode(title, "UTF-8")}&artist_name=${URLEncoder.encode(artist, "UTF-8")}") ?: return null
        val j = JSONObject(body)
        j.optString("syncedLyrics", "").takeIf { it.isNotBlank() }?.let { return parseLrc(it) }
        j.optString("plainLyrics", "").takeIf { it.isNotBlank() }?.let { return plainToLines(it) }
        null
    }.getOrNull()

    private fun parseLrcLibSearch(title: String, artist: String): List<LyricLine>? = runCatching {
        val body = httpGet("https://lrclib.net/api/search?q=${URLEncoder.encode("$title $artist".trim(), "UTF-8")}") ?: return null
        val arr = JSONArray(body)
        for (i in 0 until arr.length()) arr.getJSONObject(i).optString("syncedLyrics", "").takeIf { it.isNotBlank() }?.let { return parseLrc(it) }
        if (arr.length() > 0) arr.getJSONObject(0).optString("plainLyrics", "").takeIf { it.isNotBlank() }?.let { return plainToLines(it) }
        null
    }.getOrNull()

    private fun parseLyricsOvh(title: String, artist: String): List<LyricLine>? = runCatching {
        if (artist.isBlank()) return null
        val body = httpGet("https://api.lyrics.ovh/v1/${URLEncoder.encode(artist, "UTF-8")}/${URLEncoder.encode(title, "UTF-8")}") ?: return null
        JSONObject(body).optString("lyrics", "").takeIf { it.isNotBlank() }?.let { plainToLines(it) }
    }.getOrNull()

    private fun httpGet(url: String): String? {
        val req = okhttp3.Request.Builder().url(url).header("User-Agent", "CynMusic/3.0 (Android)").build()
        client.newCall(req).execute().use { return if (it.isSuccessful) it.body?.string() else null }
    }

    private fun parseLrc(raw: String): List<LyricLine> {
        val r = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?](.*)""")
        return raw.lines().mapNotNull { line ->
            val m = r.find(line) ?: return@mapNotNull null
            val ms = (m.groupValues[1].toLongOrNull() ?: 0L) * 60_000L + (m.groupValues[2].toLongOrNull() ?: 0L) * 1000L + (m.groupValues[3].padEnd(3, '0').take(3).toLongOrNull() ?: 0L)
            m.groupValues[4].trim().takeIf { it.isNotEmpty() }?.let { LyricLine(ms, it) }
        }
    }

    private fun plainToLines(raw: String): List<LyricLine> =
        raw.lines().map { it.trim() }.filter { it.isNotEmpty() }.mapIndexed { i, l -> LyricLine(i * 4000L, l) }

    private fun cleanQuery(title: String): String =
        title.replace(Regex("""\(.*?official.*?\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\[.*?official.*?]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\(.*?lyrics.*?\)""", RegexOption.IGNORE_CASE), "")
            .trim()

    private fun extractVideoId(url: String?): String? =
        if (url.isNullOrBlank()) null else Regex("""(?:v=|youtu\.be/|shorts/)([A-Za-z0-9_-]{11})""").find(url)?.groupValues?.getOrNull(1)
}

private class OkHttpDownloader(private val client: OkHttpClient) : Downloader() {
    override fun execute(request: Request): Response {
        val method = request.httpMethod()
        val body = if (method == "POST" || method == "PUT" || method == "PATCH") (request.dataToSend() ?: ByteArray(0)).toRequestBody("application/json".toMediaTypeOrNull()) else null
        val b = okhttp3.Request.Builder().url(request.url()).method(method, body)
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
        request.headers().forEach { (k, vals) -> b.removeHeader(k); vals.forEach { b.addHeader(k, it) } }
        client.newCall(b.build()).execute().use { resp ->
            if (resp.code == 429) throw ReCaptchaException("reCaptcha", request.url())
            return Response(resp.code, resp.message, resp.headers.toMultimap(), resp.body?.string(), resp.request.url.toString())
        }
    }
}
