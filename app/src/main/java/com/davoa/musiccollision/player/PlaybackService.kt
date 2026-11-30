package com.davoa.musiccollision.player

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.davoa.musiccollision.MainActivity
import com.davoa.musiccollision.MusicCollisionApp

/** Background playback with the media notification, lock-screen controls and streaming from Telegram. */
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val container = (application as MusicCollisionApp).container

        // tg:// -> Telegram, ym:// -> Yandex Music, file:// -> local
        val dataSourceFactory = AudioSources.factory(this, container.telegram, container.yandex)

        // Start playing after ~1 s of audio instead of the default 2.5 s
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 60_000, 1_000, 2_000)
            .build()

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        // Own audio session so the equalizer / visualizer can attach to it
        val sessionId = (getSystemService(AUDIO_SERVICE) as android.media.AudioManager).generateAudioSessionId()
        player.audioSessionId = sessionId
        container.audioFx.attach(sessionId)
        fadeLoop(player, container.settings)

        // Preload the next couple of tracks so skipping is instant.
        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                var index = player.currentMediaItemIndex
                repeat(2) { n ->
                    index = player.currentTimeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, player.shuffleModeEnabled)
                    if (index == C.INDEX_UNSET) return
                    MediaItems.fileIdOf(player.getMediaItemAt(index).mediaId)?.let {
                        container.telegramMusic.prefetch(it, priority = 8 - n * 3)
                    }
                }
            }
        })

        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        setMediaNotificationProvider(CassetteNotificationProvider(this, container.settings))

        session = MediaSession.Builder(this, player)
            .setSessionActivity(openApp)
            .build()
    }

    private val handler = android.os.Handler(android.os.Looper.getMainLooper())

    /**
     * Smooth transition: the volume fades out over the last N seconds of a track and fades
     * back in at the start of the next one (N from settings, 0 = off).
     */
    private fun fadeLoop(player: ExoPlayer, settings: com.davoa.musiccollision.data.AppSettings) {
        val tick = object : Runnable {
            override fun run() {
                val fadeMs = settings.crossfadeSec * 1000L
                if (fadeMs > 0 && player.isPlaying) {
                    val pos = player.currentPosition
                    val dur = player.duration
                    val out = if (dur > fadeMs * 2) ((dur - pos).toFloat() / fadeMs).coerceIn(0f, 1f) else 1f
                    val inn = if (dur > fadeMs * 2) (pos.toFloat() / fadeMs).coerceIn(0f, 1f) else 1f
                    player.volume = (minOf(out, inn)).coerceAtLeast(0.02f)
                    fadeTouched = true
                } else if (fadeMs == 0L && fadeTouched) {
                    player.volume = 1f
                    fadeTouched = false
                }
                tape.tick(player, settings.tapeEffect)
                handler.postDelayed(this, 100)
            }
        }
        handler.post(tick)
    }

    private var fadeTouched = false
    private val tape = TapeEffect()

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = session?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        tape.release()
        (application as MusicCollisionApp).container.audioFx.release()
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }
}
