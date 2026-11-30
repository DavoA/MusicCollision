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

    // ---------- inline bot search (e.g. @DeezLoadApp) ----------

    data class InlineHit(
        val track: Track,
        val playable: Boolean,
        val subtitle: String,
        val queryId: Long,
        val resultId: String,
        val botChatId: Long,
        val thumbFileId: Int?,
    )

    /** Same as typing "@bot query" in Telegram. Audio results play directly, others are sent to the bot. */
    suspend fun inlineSearch(botUsername: String, query: String): List<InlineHit> {
        val clean = botUsername.trim().removePrefix("@")
        val chat = tg.send(TdApi.SearchPublicChat().apply { username = clean })
        val botId = (chat.type as? TdApi.ChatTypePrivate)?.userId ?: throw IllegalStateException("@$clean — это не бот")
        val res = tg.send(TdApi.GetInlineQueryResults().apply {
            botUserId = botId
            chatId = chat.id
            userLocation = null
            this.query = query
            offset = ""
        })
        val now = (System.currentTimeMillis() / 1000).toInt()
        return res.results.mapNotNull { r ->
            when (r) {
                is TdApi.InlineQueryResultAudio -> {
                    val a = r.audio
                    InlineHit(
                        Track(
                            source = TrackSource.TELEGRAM, messageId = 0, chatId = chat.id, fileId = a.audio.id,
                            title = a.title.ifBlank { a.fileName.substringBeforeLast('.') }.ifBlank { "Без названия" },
                            performer = a.performer.orEmpty(), durationSec = a.duration, sizeBytes = a.audio.size,
                            coverFileId = a.albumCoverThumbnail?.file?.id, localPath = null, date = now,
                        ),
                        playable = true, subtitle = a.performer.orEmpty(), queryId = res.inlineQueryId, resultId = r.id,
                        botChatId = chat.id, thumbFileId = a.albumCoverThumbnail?.file?.id,
                    )
                }
                is TdApi.InlineQueryResultDocument -> {
                    val d = r.document
                    val ext = d.fileName.substringAfterLast('.', "").lowercase()
                    if (!(d.mimeType.orEmpty().startsWith("audio/") || ext in AUDIO_EXTENSIONS)) return@mapNotNull null
                    InlineHit(
                        Track(
                            source = TrackSource.TELEGRAM, messageId = 0, chatId = chat.id, fileId = d.document.id,
                            title = r.title.ifBlank { d.fileName.substringBeforeLast('.') }, performer = r.description.orEmpty(),
                            durationSec = 0, sizeBytes = d.document.size, coverFileId = d.thumbnail?.file?.id, localPath = null, date = now,
                        ),
                        playable = true, subtitle = r.description.orEmpty(), queryId = res.inlineQueryId, resultId = r.id,
                        botChatId = chat.id, thumbFileId = d.thumbnail?.file?.id,
                    )
                }
                is TdApi.InlineQueryResultArticle -> InlineHit(
                    Track(
                        source = TrackSource.TELEGRAM, messageId = 0, chatId = chat.id, fileId = 0,
                        title = r.title, performer = r.description.orEmpty(), durationSec = 0, sizeBytes = 0,
                        coverFileId = r.thumbnail?.file?.id, localPath = null, date = now, remoteId = "inline:" + r.id,
                    ),
                    playable = false, subtitle = r.description.orEmpty(), queryId = res.inlineQueryId, resultId = r.id,
                    botChatId = chat.id, thumbFileId = r.thumbnail?.file?.id,
                )
                else -> null
            }
        }
    }

    /** Sends the chosen inline result into the chat with the bot (it then shows up in the library). */
    suspend fun sendInline(hit: InlineHit) {
        tg.send(TdApi.SendInlineQueryResultMessage().apply {
            chatId = hit.botChatId
            topicId = null
            replyTo = null
            options = null
            queryId = hit.queryId
            resultId = hit.resultId
            hideViaBot = false
        })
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
