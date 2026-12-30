package com.cyn.music.media

import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import android.media.audiofx.Equalizer
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.util.Util
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.cyn.music.MainActivity
import com.cyn.music.data.Library
import com.cyn.music.data.Online
import com.cyn.music.data.Prefs
import com.cyn.music.data.USER_AGENT
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import java.io.IOException

/** Pemilik ExoPlayer: antrean, auto-next, notifikasi, dan pemutaran latar. */
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    private val handler = Handler(Looper.getMainLooper())
    private var startedAt = 0L
    private var heardMs = 0
    private var unsaved = 0
    private var island: IslandController? = null
    private var equalizer: Equalizer? = null
    private var appliedEq = ""

    /** Kecepatan, nada, dan EQ mengikuti lembar Suara. */
    private fun applySound(player: Player) {
        val pitch = Math.pow(2.0, Prefs.semitone / 12.0).toFloat()
        val current = player.playbackParameters
        if (current.speed != Prefs.speed || current.pitch != pitch) player.playbackParameters = PlaybackParameters(Prefs.speed, pitch)
        if (appliedEq == Prefs.eq) return
        appliedEq = Prefs.eq
        val gains = Prefs.eq.split(",").map { it.toFloatOrNull() ?: 0f }
        val centers = listOf(60.0, 230.0, 910.0, 3600.0, 14000.0)
        runCatching {
            equalizer?.let { eq ->
                val range = eq.bandLevelRange
                for (band in 0 until eq.numberOfBands) {
                    val hz = eq.getCenterFreq(band.toShort()) / 1000.0
                    val nearest = centers.indices.minByOrNull { kotlin.math.abs(Math.log(hz / centers[it])) } ?: 0
                    val level = ((gains.getOrNull(nearest) ?: 0f) * 100).toInt().coerceIn(range[0].toInt(), range[1].toInt())
                    eq.setBandLevel(band.toShort(), level.toShort())
                }
                eq.enabled = gains.any { it != 0f }
            }
        }
    }

    /** Menghitung waktu dengar, timer tidur, dan pudar antar lagu. */
    private val ticker = object : Runnable {
        override fun run() {
            session?.player?.let {
                applySound(it)
                tick(it)
            }
            island?.update()
            handler.postDelayed(this, 250)
        }
    }

    private fun tick(player: Player) {
        if (Prefs.sleepUntil > 0L && System.currentTimeMillis() >= Prefs.sleepUntil) {
            Prefs.sleepUntil = 0L
            player.pause()
        }
        if (!player.isPlaying) return
        heardMs += 250
        if (heardMs >= 1000) {
            heardMs = 0
            player.currentMediaItem?.let { Library.listened(it.toSong(), startedAt) }
            unsaved += 1
            if (unsaved >= 10) {
                unsaved = 0
                Library.saveListening()
            }
        }
        val window = Prefs.fade * 1000f
        val duration = player.duration
        player.volume = if (window > 0f && duration > 0) {
            (minOf(player.currentPosition, duration - player.currentPosition) / window).coerceIn(0f, 1f)
        } else {
            1f
        }
    }

    private fun preload(player: Player) {
        if (!Prefs.preload) return
        val next = player.nextMediaItemIndex
        if (next == C.INDEX_UNSET) return
        val item = player.getMediaItemAt(next)
        if (item.requestMetadata.mediaUri?.scheme != "cyn") return
        Thread { runCatching { Online.streamUrl(item.mediaId) } }.start()
    }

    override fun onCreate() {
        super.onCreate()
        Library.init(this)
        Prefs.init(this)
        val http = DefaultHttpDataSource.Factory().setUserAgent(USER_AGENT).setAllowCrossProtocolRedirects(true)
        // URL YouTube dicari tepat sebelum dimuat, di thread pemuat.
        val source = ResolvingDataSource.Factory(
            DefaultDataSource.Factory(this, http),
            ResolvingDataSource.Resolver { spec ->
                if (spec.uri.scheme != "cyn") {
                    spec
                } else {
                    val id = spec.uri.lastPathSegment.orEmpty()
                    val url = try {
                        if (spec.uri.getQueryParameter("v") == "1") Online.videoUrl(id) else Online.streamUrl(id)
                    } catch (e: Exception) {
                        throw IOException(e.message ?: e.javaClass.simpleName, e)
                    }
                    spec.withUri(android.net.Uri.parse(url))
                }
            },
        )
        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(this).setDataSourceFactory(source))
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        val audioSession = Util.generateAudioSessionIdV21(this)
        player.audioSessionId = audioSession
        equalizer = runCatching { Equalizer(0, audioSession) }.getOrNull()
        island = IslandController(this, player)
        player.addListener(object : Player.Listener {
            private var failedId = ""
            private var failures = 0

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                startedAt = System.currentTimeMillis()
                heardMs = 0
                Library.saveListening()
                mediaItem?.let { Library.played(it.toSong()) }
                player.pauseAtEndOfMediaItems = Prefs.stopAfterSong
                preload(player)
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) {
                    Prefs.stopAfterSong = false
                    player.pauseAtEndOfMediaItems = false
                }
                if (!playWhenReady) Library.saveListening()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) failures = 0
                player.pauseAtEndOfMediaItems = Prefs.stopAfterSong
            }

            override fun onPlayerError(error: PlaybackException) {
                val id = player.currentMediaItem?.mediaId ?: return
                if (failedId != id) {
                    failedId = id
                    failures = 0
                }
                failures += 1
                // Percobaan 1: URL segar. Percobaan 2: stream alternatif.
                if (failures == 1) {
                    Online.forget(id)
                    player.prepare()
                } else if (failures == 2 && Online.useAlternative(id)) {
                    player.prepare()
                }
            }
        })
        val callback = object : MediaSession.Callback {
            override fun onAddMediaItems(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo,
                mediaItems: MutableList<MediaItem>,
            ): ListenableFuture<MutableList<MediaItem>> = Futures.immediateFuture(
                mediaItems.map { it.buildUpon().setUri(it.requestMetadata.mediaUri).build() }.toMutableList(),
            )
        }
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        session = MediaSession.Builder(this, player).setCallback(callback).setSessionActivity(open).build()
        handler.post(ticker)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        island?.release()
        island = null
        equalizer?.release()
        equalizer = null
        Library.saveListening()
        session?.let {
            it.player.release()
            it.release()
        }
        session = null
        super.onDestroy()
    }
}
