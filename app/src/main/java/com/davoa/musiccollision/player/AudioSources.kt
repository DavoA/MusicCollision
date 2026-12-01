package com.davoa.musiccollision.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import com.davoa.musiccollision.telegram.TdlibDataSource
import com.davoa.musiccollision.telegram.TelegramClient
import com.davoa.musiccollision.yandex.YandexMusicClient
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * Where audio comes from:
 *  - tg://file/<id>   → Telegram, streamed while downloading (TDLib keeps the file)
 *  - ym://track/<id>  → Yandex Music, fresh link resolved on play, kept in a 500 MB LRU cache
 *  - file://…         → already downloaded file
 */
@OptIn(UnstableApi::class)
object AudioSources {
    const val YANDEX_SCHEME = "ym"

    fun yandexUri(trackId: String): Uri = Uri.parse("$YANDEX_SCHEME://track/$trackId")

    @Volatile private var cache: SimpleCache? = null

    fun cache(context: Context): SimpleCache = cache ?: synchronized(this) {
        cache ?: SimpleCache(
            File(context.cacheDir, "yandex_audio"),
            LeastRecentlyUsedCacheEvictor(500L * 1024 * 1024),
            StandaloneDatabaseProvider(context),
        ).also { cache = it }
    }

    /** True when the whole Yandex track is in the cache, so it plays without internet. */
    fun isFullyCached(context: Context, cache: SimpleCache, trackId: String): Boolean = runCatching {
        val key = "ym:$trackId"
        val len = androidx.media3.datasource.cache.ContentMetadata.getContentLength(cache.getContentMetadata(key))
        if (len > 0) return@runCatching cache.isCached(key, 0, len)
        // length unknown: trust our own "fully written" mark while the data is still there
        trackId in doneSet(context) && cache.getCachedBytes(key, 0, Long.MAX_VALUE) > 0
    }.getOrDefault(false)

    private fun prefs(context: Context) = context.getSharedPreferences("ym_offline", Context.MODE_PRIVATE)
    private fun doneSet(context: Context): Set<String> = prefs(context).getStringSet("done", emptySet()) ?: emptySet()
    private fun markDone(context: Context, id: String) {
        prefs(context).edit().putStringSet("done", doneSet(context) + id).apply()
    }

    @Volatile private var writerFactory: CacheDataSource.Factory? = null
    private val writing: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /**
     * Pulls the whole Yandex track into the cache (fills gaps left by seeking/skipping),
     * so it is really playable offline. Blocking — call from a background thread.
     */
    fun downloadFully(context: Context, trackId: String): Boolean {
        val factory = writerFactory ?: return false
        val c = cache(context)
        if (isFullyCached(context, c, trackId)) return true
        if (!writing.add(trackId)) return false
        try {
            val spec = DataSpec.Builder().setUri(yandexUri(trackId)).setKey("ym:$trackId").build()
            repeat(3) {
                val ok = runCatching {
                    androidx.media3.datasource.cache.CacheWriter(factory.createDataSource(), spec, null, null).cache()
                }.isSuccess
                if (ok) markDone(context, trackId)
                if (isFullyCached(context, c, trackId)) return true
                Thread.sleep(3_000)
            }
            return false
        } finally {
            writing.remove(trackId)
        }
    }

    fun cacheBytes(context: Context): Long = runCatching { cache(context).cacheSpace }.getOrDefault(0L)

    fun clearCache(context: Context) {
        val c = cache(context)
        c.keys.toList().forEach { runCatching { c.removeResource(it) } }
        prefs(context).edit().clear().apply()
    }

    fun factory(context: Context, telegram: TelegramClient, yandex: YandexMusicClient): DataSource.Factory {
        // Yandex: ym:// -> resolve to a short-lived https link -> HTTP, cached by track id
        val resolvedLinks = ConcurrentHashMap<String, Pair<String, Long>>()
        val http = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
        val resolving = ResolvingDataSource.Factory(http) { spec ->
            val id = spec.uri.lastPathSegment ?: throw IOException("Неверная ссылка")
            val now = System.currentTimeMillis()
            val cached = resolvedLinks[id]?.takeIf { now - it.second < 5 * 60_000 }?.first
            val url = cached ?: yandex.streamUrl(id).also { resolvedLinks[id] = it to now }
            spec.withUri(Uri.parse(url))
        }
        val yandexFactory = CacheDataSource.Factory()
            .setCache(cache(context))
            .setUpstreamDataSourceFactory(resolving)
            .setCacheKeyFactory { spec -> "ym:" + (spec.uri.lastPathSegment ?: spec.uri.toString()) }
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        // background "download whole track" waits for the player instead of skipping its part
        writerFactory = CacheDataSource.Factory()
            .setCache(cache(context))
            .setUpstreamDataSourceFactory(resolving)
            .setCacheKeyFactory { spec -> "ym:" + (spec.uri.lastPathSegment ?: spec.uri.toString()) }
            .setFlags(CacheDataSource.FLAG_BLOCK_ON_CACHE)

        val telegramFactory = TdlibDataSource.Factory(telegram)
        val defaultFactory = DefaultDataSource.Factory(context)

        return DataSource.Factory {
            SchemeRoutingDataSource(
                mapOf(
                    TdlibDataSource.SCHEME to telegramFactory,
                    YANDEX_SCHEME to yandexFactory,
                ),
                defaultFactory,
            )
        }
    }
}

/** Picks the right data source by URI scheme when opened. */
@OptIn(UnstableApi::class)
private class SchemeRoutingDataSource(
    private val byScheme: Map<String, DataSource.Factory>,
    private val fallback: DataSource.Factory,
) : DataSource {
    private val listeners = mutableListOf<TransferListener>()
    private var current: DataSource? = null

    override fun addTransferListener(transferListener: TransferListener) {
        listeners += transferListener
    }

    override fun open(dataSpec: DataSpec): Long {
        val factory = byScheme[dataSpec.uri.scheme] ?: fallback
        val source = factory.createDataSource()
        listeners.forEach { source.addTransferListener(it) }
        current = source
        return source.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        current?.read(buffer, offset, length) ?: throw IOException("Источник не открыт")

    override fun getUri(): Uri? = current?.uri

    override fun getResponseHeaders(): Map<String, List<String>> = current?.responseHeaders ?: emptyMap()

    override fun close() {
        try {
            current?.close()
        } finally {
            current = null
        }
    }
}
