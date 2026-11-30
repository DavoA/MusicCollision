package com.davoa.musiccollision.telegram

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import org.drinkless.tdlib.TdApi
import java.io.IOException
import java.io.RandomAccessFile

/**
 * Plays a Telegram file *while it downloads*: `tg://file/<fileId>`.
 * Asks TDLib to download from the position the player needs and reads the
 * bytes from the partially written file as soon as they arrive.
 */
@OptIn(UnstableApi::class)
class TdlibDataSource(private val tg: TelegramClient) : BaseDataSource(/* isNetwork = */ true) {

    private var uri: Uri? = null
    private var fileId = 0
    private var position = 0L
    private var bytesRemaining = C.LENGTH_UNSET.toLong()
    private var raf: RandomAccessFile? = null
    private var rafPath: String? = null
    private var requestedOffset = -1L

    override fun open(dataSpec: DataSpec): Long {
        uri = dataSpec.uri
        fileId = dataSpec.uri.lastPathSegment?.toIntOrNull()
            ?: throw IOException("Неверная ссылка на файл: ${dataSpec.uri}")
        transferInitializing(dataSpec)

        position = dataSpec.position
        val file = try {
            currentFile()
        } catch (e: Exception) {
            throw IOException(e.message, e)
        }
        val size = if (file.size > 0) file.size else file.expectedSize
        requestDownloadFrom(position)

        bytesRemaining = when {
            dataSpec.length != C.LENGTH_UNSET.toLong() -> dataSpec.length
            size > 0 -> (size - position).coerceAtLeast(0)
            else -> C.LENGTH_UNSET.toLong()
        }
        transferStarted(dataSpec)
        return bytesRemaining
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT

        val available = waitForData(position)
        if (available <= 0) return C.RESULT_END_OF_INPUT

        var toRead = minOf(length.toLong(), available)
        if (bytesRemaining != C.LENGTH_UNSET.toLong()) toRead = minOf(toRead, bytesRemaining)

        val file = openFile()
        file.seek(position)
        val read = file.read(buffer, offset, toRead.toInt())
        if (read <= 0) return C.RESULT_END_OF_INPUT

        position += read
        if (bytesRemaining != C.LENGTH_UNSET.toLong()) bytesRemaining -= read
        bytesTransferred(read)
        return read
    }

    /** Returns how many bytes are readable at [pos], waiting for the download if needed. 0 = end of file. */
    private fun waitForData(pos: Long): Long {
        val deadline = System.currentTimeMillis() + 60_000
        while (true) {
            val f = currentFile()
            val local = f.local
            val size = if (f.size > 0) f.size else f.expectedSize

            if (local.isDownloadingCompleted) {
                val total = if (size > 0) size else java.io.File(local.path).length()
                return (total - pos).coerceAtLeast(0)
            }
            val start = local.downloadOffset
            val end = start + local.downloadedPrefixSize
            if (local.path.isNotBlank() && pos >= start && pos < end) return end - pos
            if (size in 1..pos) return 0

            // The player jumped outside the downloaded part — download from there.
            if (pos < start || pos > end + 512 * 1024) requestDownloadFrom(pos)
            if (System.currentTimeMillis() > deadline) throw IOException("Слишком долго качается")
            tg.awaitFileChange(250)
        }
    }

    private fun requestDownloadFrom(pos: Long) {
        if (requestedOffset == pos) return
        requestedOffset = pos
        tg.sendAsync(TdApi.DownloadFile().apply {
            fileId = this@TdlibDataSource.fileId
            priority = 32
            offset = pos
            limit = 0
            synchronous = false
        })
    }

    private fun currentFile(): TdApi.File {
        tg.fileState(fileId)?.let { return it }
        val f = tg.sendBlocking(TdApi.GetFile().apply { fileId = this@TdlibDataSource.fileId })
        tg.rememberFile(f)
        return f
    }

    private fun openFile(): RandomAccessFile {
        val path = currentFile().local.path
        val existing = raf
        if (existing != null && rafPath == path) return existing
        existing?.close()
        return RandomAccessFile(path, "r").also {
            raf = it
            rafPath = path
        }
    }

    override fun getUri(): Uri? = uri

    override fun close() {
        try {
            raf?.close()
        } finally {
            raf = null
            rafPath = null
            requestedOffset = -1L
            if (uri != null) {
                uri = null
                transferEnded()
            }
        }
    }

    class Factory(private val tg: TelegramClient) : DataSource.Factory {
        override fun createDataSource(): DataSource = TdlibDataSource(tg)
    }

    companion object {
        const val SCHEME = "tg"
        fun uriFor(fileId: Int): Uri = Uri.parse("$SCHEME://file/$fileId")
    }
}
