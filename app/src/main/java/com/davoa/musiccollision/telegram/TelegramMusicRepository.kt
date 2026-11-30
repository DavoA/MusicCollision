package com.davoa.musiccollision.telegram

import com.davoa.musiccollision.data.Track
import com.davoa.musiccollision.data.TrackSource
import kotlinx.coroutines.delay
import org.drinkless.tdlib.TdApi

/** Reads music out of the user's private chat with a (third-party) music bot. */
class TelegramMusicRepository(private val tg: TelegramClient) {

    suspend fun findChat(username: String): Long {
        val clean = username.trim().removePrefix("@").removePrefix("https://t.me/")
        val chat = tg.send(TdApi.SearchPublicChat().apply { this.username = clean })
        return chat.id
    }

    /** All audio in the chat: real audio messages plus mp3/flac/etc. sent as documents. */
    suspend fun loadTracks(chatId: Long): List<Track> {
        val result = mutableListOf<Track>()
        val filters = listOf<TdApi.SearchMessagesFilter>(
            TdApi.SearchMessagesFilterAudio(),
            TdApi.SearchMessagesFilterDocument(),
        )
        for (filter in filters) {
            var fromId = 0L
            var pages = 0
            while (pages < 100) {
                val found = tg.send(TdApi.SearchChatMessages().apply {
                    this.chatId = chatId
                    topicId = null
                    query = ""
                    senderId = null
                    fromMessageId = fromId
                    offset = 0
                    limit = 100
                    this.filter = filter
                })
                found.messages.mapNotNullTo(result) { it.toTrack() }
                if (found.messages.isEmpty() || found.nextFromMessageId == 0L) break
                fromId = found.nextFromMessageId
                pages++
                delay(250) // be gentle with Telegram
            }
        }
        return result.distinctBy { it.fileId }.sortedByDescending { it.date }
    }

    /** Downloads a file (waits until finished) and returns its local path. */
    suspend fun download(fileId: Int, priority: Int = 32): String {
        val file = tg.send(TdApi.DownloadFile().apply {
            this.fileId = fileId
            this.priority = priority
            offset = 0
            limit = 0
            synchronous = true
        })
        if (!file.local.isDownloadingCompleted || file.local.path.isNullOrBlank()) {
            throw IllegalStateException("Файл не скачался")
        }
        return file.local.path
    }

    /** Starts downloading in the background without waiting (used to preload upcoming tracks). */
    fun prefetch(fileId: Int, priority: Int = 8) {
        tg.sendAsync(TdApi.DownloadFile().apply {
            this.fileId = fileId
            this.priority = priority
            offset = 0
            limit = 0
            synchronous = false
        })
    }

    suspend fun me(): TdApi.User = tg.send(TdApi.GetMe())

    /** Size of everything Telegram has downloaded for this app (music + covers). */
    suspend fun cacheSize(): Long = tg.send(TdApi.GetStorageStatisticsFast()).filesSize

    /** Deletes all downloaded files. */
    suspend fun clearCache() {
        tg.send(TdApi.OptimizeStorage().apply {
            size = 0
            ttl = 0
            count = 0
            immunityDelay = 0
            fileTypes = arrayOf()
            chatIds = LongArray(0)
            excludeChatIds = LongArray(0)
            returnDeletedFileStatistics = false
            chatLimit = 0
        })
    }

    companion object {
        private val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "aac", "flac", "ogg", "opus", "wav", "wma", "alac", "aiff")

        fun TdApi.Message.toTrack(): Track? {
            return when (val c = content) {
                is TdApi.MessageAudio -> {
                    val a = c.audio
                    Track(
                        source = TrackSource.TELEGRAM,
                        messageId = id,
                        chatId = chatId,
                        fileId = a.audio.id,
                        title = a.title.ifBlank { a.fileName.substringBeforeLast('.') }.ifBlank { "Без названия" },
                        performer = a.performer.orEmpty(),
                        durationSec = a.duration,
                        sizeBytes = a.audio.size,
                        coverFileId = a.albumCoverThumbnail?.file?.id,
                        localPath = a.audio.local.path.takeIf { a.audio.local.isDownloadingCompleted && it.isNotBlank() },
                        date = date,
                    )
                }
                is TdApi.MessageDocument -> {
                    val d = c.document
                    val ext = d.fileName.substringAfterLast('.', "").lowercase()
                    val isAudio = d.mimeType.orEmpty().startsWith("audio/") || ext in AUDIO_EXTENSIONS
                    if (!isAudio) return null
                    val name = d.fileName.substringBeforeLast('.')
                    // "Artist - Title.mp3" is the usual naming
                    val parts = name.split(" - ", limit = 2)
                    Track(
                        source = TrackSource.TELEGRAM,
                        messageId = id,
                        chatId = chatId,
                        fileId = d.document.id,
                        title = (if (parts.size == 2) parts[1] else name).ifBlank { "Без названия" },
                        performer = if (parts.size == 2) parts[0] else "",
                        durationSec = 0,
                        sizeBytes = d.document.size,
                        coverFileId = d.thumbnail?.file?.id,
                        localPath = d.document.local.path.takeIf { d.document.local.isDownloadingCompleted && it.isNotBlank() },
                        date = date,
                    )
                }
                else -> null
            }
        }
    }
}
