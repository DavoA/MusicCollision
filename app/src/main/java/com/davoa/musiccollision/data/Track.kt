package com.davoa.musiccollision.data

/** Where a track comes from. Yandex Music will be added later. */
enum class TrackSource { TELEGRAM }

data class Track(
    val source: TrackSource,
    val messageId: Long,
    val chatId: Long,
    val fileId: Int,
    val title: String,
    val performer: String,
    val durationSec: Int,
    val sizeBytes: Long,
    val coverFileId: Int?,
    val localPath: String?,
    val date: Int,
) {
    val key: String get() = "${source.name}:$fileId"

    val durationText: String
        get() = if (durationSec <= 0) "--:--" else "%d:%02d".format(durationSec / 60, durationSec % 60)
}
