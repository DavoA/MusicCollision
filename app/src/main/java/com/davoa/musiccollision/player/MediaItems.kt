package com.davoa.musiccollision.player

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.davoa.musiccollision.data.Track
import com.davoa.musiccollision.telegram.TdlibDataSource
import java.io.File

object MediaItems {

    /** Local file when it is fully downloaded, otherwise stream it from Telegram. */
    fun fromTrack(track: Track, coverPath: String?): MediaItem {
        val local = track.localPath?.let { File(it) }?.takeIf { it.exists() }
        val uri = if (local != null) Uri.fromFile(local) else TdlibDataSource.uriFor(track.fileId)
        val meta = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.performer.ifBlank { null })
            .apply { coverPath?.let { setArtworkUri(Uri.fromFile(File(it))) } }
            .build()
        return MediaItem.Builder()
            .setMediaId(track.key)
            .setUri(uri)
            .setMediaMetadata(meta)
            .build()
    }

    /** "TELEGRAM:123" -> 123 */
    fun fileIdOf(mediaId: String?): Int? = mediaId?.substringAfter(':', "")?.toIntOrNull()
}
