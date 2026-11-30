package com.davoa.musiccollision.data

/** Where a track comes from. */
enum class TrackSource { TELEGRAM, YANDEX }

data class Track(
    val source: TrackSource,
    val messageId: Long,
    val chatId: Long,
    /** Telegram file id (0 for Yandex). */
    val fileId: Int,
    val title: String,
    val performer: String,
    val durationSec: Int,
    val sizeBytes: Long,
    val coverFileId: Int?,
    val localPath: String?,
    val date: Int,
    /** Telegram file id or Yandex track id. */
    val remoteId: String = fileId.toString(),
    /** Yandex album id (needed to like a track). */
    val albumId: String? = null,
    /** Yandex artist id (opens the artist page directly). */
    val artistId: String? = null,
) {
    val key: String get() = "${source.name}:$remoteId"

    val durationText: String
        get() = if (durationSec <= 0) "--:--" else "%d:%02d".format(durationSec / 60, durationSec % 60)
}
