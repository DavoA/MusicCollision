package com.davoa.musiccollision.player

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.widget.RemoteViews
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.palette.graphics.Palette
import com.davoa.musiccollision.R
import com.davoa.musiccollision.data.AppSettings
import com.google.common.collect.ImmutableList
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * Notification in the shape of a cassette (optional, see Settings → Звук).
 * When it's off, the standard media notification is used.
 */
@OptIn(UnstableApi::class)
class CassetteNotificationProvider(
    private val context: Context,
    private val settings: AppSettings,
) : MediaNotification.Provider {

    private val fallback = DefaultMediaNotificationProvider.Builder(context).build()
    private val covers = ConcurrentHashMap<String, Bitmap>()
    private val loading = ConcurrentHashMap.newKeySet<String>()
    private val io = Executors.newSingleThreadExecutor()

    override fun createNotification(
        mediaSession: MediaSession,
        customLayout: ImmutableList<CommandButton>,
        actionFactory: MediaNotification.ActionFactory,
        onNotificationChangedCallback: MediaNotification.Provider.Callback,
    ): MediaNotification {
        if (!settings.cassetteNotification) {
            return fallback.createNotification(mediaSession, customLayout, actionFactory, onNotificationChangedCallback)
        }
        ensureChannel()
        val player = mediaSession.player
        val meta = player.mediaMetadata
        val title = meta.title?.toString().orEmpty().ifBlank { "Music Collision" }
        val artist = meta.artist?.toString().orEmpty()
        val progress = if (player.duration > 0) (player.currentPosition.toFloat() / player.duration).coerceIn(0f, 1f) else 0f
        val cover = meta.artworkUri?.let { coverFor(it) { onNotificationChangedCallback.onNotificationChanged(createNotification(mediaSession, customLayout, actionFactory, onNotificationChangedCallback)) } }

        val big = renderCassette(title, artist, cover, progress, 900, 577)
        val small = Bitmap.createScaledBitmap(big, 234, 150, true)

        val prev = actionFactory.createMediaActionPendingIntent(mediaSession, Player.COMMAND_SEEK_TO_PREVIOUS.toLong())
        val playPause = actionFactory.createMediaActionPendingIntent(mediaSession, Player.COMMAND_PLAY_PAUSE.toLong())
        val next = actionFactory.createMediaActionPendingIntent(mediaSession, Player.COMMAND_SEEK_TO_NEXT.toLong())
        val playIcon = if (player.playWhenReady) R.drawable.ic_n_pause else R.drawable.ic_n_play

        val smallView = RemoteViews(context.packageName, R.layout.notif_cassette_small).apply {
            setImageViewBitmap(R.id.cassette, small)
            setTextViewText(R.id.title, title)
            setTextViewText(R.id.artist, artist)
            setImageViewResource(R.id.btn_play, playIcon)
            setOnClickPendingIntent(R.id.btn_play, playPause)
            setOnClickPendingIntent(R.id.btn_next, next)
        }
        val bigView = RemoteViews(context.packageName, R.layout.notif_cassette_big).apply {
            setImageViewBitmap(R.id.cassette, big)
            setImageViewResource(R.id.btn_play, playIcon)
            setOnClickPendingIntent(R.id.btn_prev, prev)
            setOnClickPendingIntent(R.id.btn_play, playPause)
            setOnClickPendingIntent(R.id.btn_next, next)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notif_cassette)
            .setContentTitle(title)
            .setContentText(artist)
            .setCustomContentView(smallView)
            .setCustomBigContentView(bigView)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setContentIntent(mediaSession.sessionActivity)
            .setDeleteIntent(actionFactory.createMediaActionPendingIntent(mediaSession, Player.COMMAND_STOP.toLong()))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setOngoing(player.playWhenReady)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .build()
        return MediaNotification(NOTIFICATION_ID, notification)
    }

    override fun handleCustomCommand(session: MediaSession, action: String, extras: Bundle): Boolean =
        fallback.handleCustomCommand(session, action, extras)

    private fun ensureChannel() {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Кассета", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Плеер в виде кассеты"
                    setShowBadge(false)
                },
            )
        }
    }

    /** Cover bitmap (from file right away, from the web in the background then refresh). */
    private fun coverFor(uri: Uri, onLoaded: () -> Unit): Bitmap? {
        val key = uri.toString()
        covers[key]?.let { return it }
        if (uri.scheme == "file") {
            return runCatching { BitmapFactory.decodeFile(uri.path) }.getOrNull()?.also { covers[key] = it }
        }
        if (loading.add(key)) {
            io.execute {
                runCatching { URL(key).openStream().use { BitmapFactory.decodeStream(it) } }.getOrNull()?.let {
                    covers[key] = it
                    onLoaded()
                }
                loading.remove(key)
            }
        }
        return null
    }

    /** Draws the cassette (same look as in the app: colours from the cover). */
    private fun renderCassette(title: String, artist: String, cover: Bitmap?, progress: Float, w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        var stripes = intArrayOf(0xFFFFC300.toInt(), 0xFFFF8A00.toInt(), 0xFFE63946.toInt(), 0xFF2A9D8F.toInt())
        var shell = 0xFF3A3330.toInt()
        var shellDark = 0xFF1E1A18.toInt()
        if (cover != null) {
            runCatching {
                val pal = Palette.from(cover).maximumColorCount(20).generate()
                val picks = listOfNotNull(pal.lightVibrantSwatch, pal.vibrantSwatch, pal.darkVibrantSwatch, pal.lightMutedSwatch, pal.mutedSwatch, pal.dominantSwatch)
                    .map { it.rgb }.distinct()
                if (picks.size >= 2) stripes = (picks + picks).take(4).toIntArray()
                val base = (pal.dominantSwatch ?: pal.vibrantSwatch)?.rgb
                if (base != null) {
                    shell = darken(base, 0.28f)
                    shellDark = darken(base, 0.6f)
                }
            }
        }

        val r = w * 0.04f
        p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), shell, shellDark, Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, p)
        p.shader = null

        // label + stripes
        val label = RectF(w * 0.05f, h * 0.07f, w * 0.95f, h * 0.62f)
        p.color = 0xFFF4E9D8.toInt()
        c.drawRoundRect(label, w * 0.02f, w * 0.02f, p)
        stripes.forEachIndexed { i, col ->
            p.color = col
            c.drawRect(label.left, h * (0.285f + i * 0.016f), label.right, h * (0.297f + i * 0.016f), p)
        }
        // texts
        p.color = 0xFF281E19.toInt()
        p.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        p.textSize = h * 0.075f
        c.drawText(ellipsize(title.uppercase(), p, w * 0.58f), w * 0.2f, h * 0.165f, p)
        p.typeface = Typeface.MONOSPACE
        p.textSize = h * 0.058f
        p.color = 0xFF6E5A46.toInt()
        c.drawText(ellipsize(artist, p, w * 0.58f), w * 0.2f, h * 0.245f, p)
        p.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        p.textSize = h * 0.11f
        p.color = stripes[2]
        c.drawText("A", w * 0.09f, h * 0.235f, p)
        cover?.let {
            val s = w * 0.09f
            c.drawBitmap(it, null, RectF(w * 0.84f, w * 0.06f, w * 0.84f + s, w * 0.06f + s), null)
        }

        // window + reels
        val win = RectF(w * 0.22f, h * 0.37f, w * 0.78f, h * 0.59f)
        p.color = 0xFF15110F.toInt()
        c.drawRoundRect(win, win.height() / 2, win.height() / 2, p)
        val cy = win.centerY()
        val hub = h * 0.07f
        val maxTape = h * 0.145f
        val lr = hub + (maxTape - hub) * (1f - progress)
        val rr = hub + (maxTape - hub) * progress
        p.color = 0xFF3B2A20.toInt()
        c.drawCircle(w * 0.33f, cy, lr, p)
        c.drawCircle(w * 0.67f, cy, rr, p)
        for (x in floatArrayOf(w * 0.33f, w * 0.67f)) {
            p.color = 0xFFEDE6DA.toInt()
            c.drawCircle(x, cy, hub, p)
            p.color = 0xFF8A7764.toInt()
            for (k in 0 until 6) {
                c.save()
                c.rotate(k * 60f, x, cy)
                c.drawRect(x - hub * 0.12f, cy - hub * 0.95f, x + hub * 0.12f, cy - hub * 0.6f, p)
                c.restore()
            }
            p.color = 0xFF15110F.toInt()
            c.drawCircle(x, cy, hub * 0.45f, p)
        }

        // bottom part + screws
        val path = android.graphics.Path().apply {
            moveTo(w * 0.2f, h * 0.74f); lineTo(w * 0.8f, h * 0.74f); lineTo(w * 0.86f, h.toFloat()); lineTo(w * 0.14f, h.toFloat()); close()
        }
        p.color = darken(shell, 0.3f)
        c.drawPath(path, p)
        p.color = 0xFF0E0C0B.toInt()
        for (x in floatArrayOf(0.32f, 0.44f, 0.56f, 0.68f)) c.drawCircle(w * x, h * 0.9f, h * 0.025f, p)
        p.color = 0xFF8A8A8A.toInt()
        for ((x, y) in listOf(0.05f to 0.06f, 0.95f to 0.06f, 0.05f to 0.94f, 0.95f to 0.94f)) c.drawCircle(w * x, h * y, h * 0.022f, p)
        return bmp
    }

    private fun darken(color: Int, f: Float): Int {
        val a = android.graphics.Color.alpha(color)
        val r = (android.graphics.Color.red(color) * (1 - f)).toInt()
        val g = (android.graphics.Color.green(color) * (1 - f)).toInt()
        val b = (android.graphics.Color.blue(color) * (1 - f)).toInt()
        return android.graphics.Color.argb(a, r, g, b)
    }

    private fun ellipsize(s: String, paint: Paint, max: Float): String {
        if (paint.measureText(s) <= max) return s
        var t = s
        while (t.isNotEmpty() && paint.measureText("$t…") > max) t = t.dropLast(1)
        return "$t…"
    }

    companion object {
        private const val CHANNEL = "cassette_player"
        private const val NOTIFICATION_ID = 1001
    }
}
