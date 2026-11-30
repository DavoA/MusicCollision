package com.davoa.musiccollision.player

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * "Old tape": a quiet looping hiss under the music and gentle wow & flutter
 * (the speed wobbles by a fraction of a percent, like a worn cassette).
 */
class TapeEffect {
    private var hiss: AudioTrack? = null
    private var baseSpeed = 1f
    private var lastSet = 1f
    private var t = 0.0

    /** Call ~10 times a second from the service. */
    fun tick(player: ExoPlayer, enabled: Boolean) {
        val current = player.playbackParameters.speed
        if (kotlin.math.abs(current - lastSet) > 0.0005f) baseSpeed = current // user changed the speed
        if (!enabled) {
            if (lastSet != baseSpeed) set(player, baseSpeed, 1f)
            stopHiss()
            return
        }
        t += 0.1
        val wobble = 1f + (0.0035 * sin(2 * PI * 0.55 * t) + 0.0012 * sin(2 * PI * 6.3 * t)).toFloat()
        set(player, baseSpeed * wobble, wobble)
        if (player.isPlaying) startHiss(player.volume) else stopHiss()
    }

    private fun set(player: ExoPlayer, speed: Float, pitch: Float) {
        lastSet = speed
        player.playbackParameters = PlaybackParameters(speed, pitch)
    }

    private fun startHiss(volume: Float) {
        val h = hiss ?: runCatching { createHiss() }.getOrNull()?.also { hiss = it } ?: return
        h.setVolume(0.06f * volume)
        if (h.playState != AudioTrack.PLAYSTATE_PLAYING) h.play()
    }

    private fun stopHiss() {
        hiss?.let { if (it.playState == AudioTrack.PLAYSTATE_PLAYING) it.pause() }
    }

    private fun createHiss(): AudioTrack {
        val rate = 22_050
        val n = rate * 2
        val rnd = Random(3)
        var b0 = 0.0
        var b1 = 0.0
        val pcm = ShortArray(n) {
            // soft, slightly filtered noise
            val white = rnd.nextDouble() * 2 - 1
            b0 = 0.97 * b0 + white * 0.1
            b1 = 0.6 * b1 + white * 0.3
            ((b0 + b1) * 0.6 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(n * 2)
            .build()
        track.write(pcm, 0, n)
        track.setLoopPoints(0, n, -1)
        return track
    }

    fun release() {
        runCatching { hiss?.release() }
        hiss = null
    }
}
