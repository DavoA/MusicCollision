package com.davoa.musiccollision

import android.app.Application
import android.content.ComponentName
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.davoa.musiccollision.data.Track
import com.davoa.musiccollision.data.TrackSource
import com.davoa.musiccollision.player.AudioSources
import com.davoa.musiccollision.yandex.YandexException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.davoa.musiccollision.player.MediaItems
import com.davoa.musiccollision.player.PlaybackService
import com.davoa.musiccollision.telegram.TelegramClient
import com.davoa.musiccollision.telegram.TelegramMusicRepository.Companion.toTrack
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.drinkless.tdlib.TdApi

data class QueueEntry(val index: Int, val track: Track)

enum class RepeatMode { OFF, ALL, ONE }

data class PlaybackUi(
    val track: Track? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val shuffle: Boolean = false,
    val repeat: RepeatMode = RepeatMode.OFF,
    val upNext: List<QueueEntry> = emptyList(),
    val speed: Float = 1f,
)

/** Sleep timer: either a moment in time or "after this track". */
data class SleepTimerUi(val endsAtMs: Long? = null, val endOfTrack: Boolean = false) {
    val active: Boolean get() = endsAtMs != null || endOfTrack
}

sealed interface LyricsUi {
    data object Idle : LyricsUi
    data class Loading(val key: String) : LyricsUi
    data class NotFound(val key: String) : LyricsUi
    data class Ready(val key: String, val lyrics: com.davoa.musiccollision.data.Lyrics) : LyricsUi
}

enum class SearchSource(val title: String) { YANDEX("Яндекс Музыка"), TELEGRAM("Telegram-бот") }

data class SearchHit(val track: Track, val playable: Boolean, val subtitle: String = track.performer)

/** One search box with its own query and results (Yandex and Telegram each have one). */
data class SearchPane(
    val query: String = "",
    val loading: Boolean = false,
    val results: List<SearchHit> = emptyList(),
    val message: String? = null,
)

data class SearchUi(
    val source: SearchSource = SearchSource.YANDEX,
    val bot: String = "DeezLoadApp",
    val panes: Map<SearchSource, SearchPane> = SearchSource.entries.associateWith { SearchPane() },
) {
    fun pane(s: SearchSource): SearchPane = panes[s] ?: SearchPane()
    val current: SearchPane get() = pane(source)
}

data class ArtistUi(
    val name: String,
    val loading: Boolean = false,
    val artist: com.davoa.musiccollision.yandex.YandexArtist? = null,
    val popular: List<Track> = emptyList(),
    val albums: List<com.davoa.musiccollision.yandex.YandexAlbum> = emptyList(),
    val mine: List<Track> = emptyList(),
    val album: com.davoa.musiccollision.yandex.YandexAlbum? = null,
    val albumTracks: List<Track> = emptyList(),
    val albumLoading: Boolean = false,
    val message: String? = null,
)

data class AccountUi(val name: String, val phone: String)

enum class AppTheme(val title: String) {
    JUKEBOX("Музыкальный автомат"),
    MODERN("Современный"),
    CYBER("Неон-киберпанк"),
    CASSETTE("Кассета 80-х"),
    LIGHT("Светлая"),
}

enum class SortMode(val title: String) { DATE("По дате"), TITLE("По названию"), ARTIST("По исполнителю"), DURATION("По длительности") }

enum class SourceFilter { ALL, FAVORITES, DOWNLOADED, TELEGRAM, YANDEX }

data class YandexUi(
    val connected: Boolean = false,
    val loading: Boolean = false,
    val userCode: String? = null,
    val verificationUrl: String? = null,
    val trackCount: Int = 0,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as MusicCollisionApp).container
    private val settings = container.settings
    private val tg = container.telegram
    private val repo = container.telegramMusic
    private val yandex = container.yandex

    val authState: StateFlow<TdApi.AuthorizationState?> = tg.authState

    private val _hasKeys = MutableStateFlow(settings.hasKeys)
    val hasKeys = _hasKeys.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()

    private val _botUsername = MutableStateFlow(settings.botUsername)
    val botUsername = _botUsername.asStateFlow()

    // Telegram + Yandex merged, newest first
    private val _tgTracks = MutableStateFlow<List<Track>>(emptyList())
    private val _ymTracks = MutableStateFlow<List<Track>>(emptyList())
    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks = _tracks.asStateFlow()

    private val _sourceFilter = MutableStateFlow(SourceFilter.ALL)
    val sourceFilter = _sourceFilter.asStateFlow()

    private val _yandexUi = MutableStateFlow(YandexUi(connected = settings.yandexToken != null))
    val yandexUi = _yandexUi.asStateFlow()
    private var yandexLoginJob: Job? = null

    private fun setTg(transform: (List<Track>) -> List<Track>) {
        _tgTracks.value = transform(_tgTracks.value)
        rebuildTracks()
    }

    private fun setYm(list: List<Track>) {
        _ymTracks.value = list
        rebuildTracks()
    }

    private fun rebuildTracks() {
        _tracks.value = (_tgTracks.value + _ymTracks.value).sortedByDescending { it.date }
    }

    private val _query = MutableStateFlow("")
    val query = _query.asStateFlow()

    private val _theme = MutableStateFlow(runCatching { AppTheme.valueOf(settings.theme) }.getOrDefault(AppTheme.JUKEBOX))
    val theme = _theme.asStateFlow()

    fun setTheme(theme: AppTheme) {
        _theme.value = theme
        settings.theme = theme.name
    }

    private val _favorites = MutableStateFlow(settings.favorites)
    val favorites = _favorites.asStateFlow()

    private val _sleepTimer = MutableStateFlow(SleepTimerUi())
    val sleepTimer = _sleepTimer.asStateFlow()
    private var sleepJob: Job? = null

    private val _sort = MutableStateFlow(runCatching { SortMode.valueOf(settings.sortMode) }.getOrDefault(SortMode.DATE))
    val sort = _sort.asStateFlow()
    fun setSort(mode: SortMode) {
        _sort.value = mode
        settings.sortMode = mode.name
    }

    /** Keys of tracks that are fully on the phone and play offline. */
    private val _downloaded = MutableStateFlow<Set<String>>(emptySet())
    val downloaded = _downloaded.asStateFlow()
    private var downloadedJob: Job? = null

    fun refreshDownloaded() {
        downloadedJob?.cancel()
        downloadedJob = viewModelScope.launch(Dispatchers.IO) {
            delay(300)
            val set = try {
            val cache = AudioSources.cache(getApplication())
            _tracks.value.filter { t ->
                when (t.source) {
                    TrackSource.TELEGRAM -> t.localPath?.let { java.io.File(it).exists() } == true
                    TrackSource.YANDEX -> AudioSources.isFullyCached(getApplication(), cache, t.remoteId)
                }
            }.mapTo(HashSet()) { it.key }
            } catch (e: CancellationException) { throw e } catch (e: Throwable) { return@launch }
            _downloaded.value = set
        }
    }

    init {
        viewModelScope.launch { _tracks.collect { refreshDownloaded() } }
        // the playing Yandex track finishes caching mid-song — re-check now and then
        viewModelScope.launch {
            while (true) {
                delay(20_000)
                if (controller?.isPlaying == true) {
                    refreshDownloaded()
                    // listened 20+ s to a Yandex track → save it whole for offline
                    val t = _playback.value.track
                    if (t != null && t.source == TrackSource.YANDEX) {
                        val id = t.remoteId
                        launch(Dispatchers.IO) {
                            val ok = try { AudioSources.downloadFully(getApplication(), id) } catch (e: Throwable) { false }
                            if (ok) refreshDownloaded()
                        }
                    }
                }
            }
        }
    }

    val visibleTracks: StateFlow<List<Track>> = combine(_tracks, _query, _sourceFilter, _favorites.combine(_downloaded) { a, b -> a to b }, _sort) { list, q, filter, _, sort ->
        val needle = q.trim()
        list.filter {
            when (filter) {
                SourceFilter.ALL -> true
                SourceFilter.FAVORITES -> it.key in _favorites.value
                SourceFilter.DOWNLOADED -> it.key in _downloaded.value
                SourceFilter.TELEGRAM -> it.source == TrackSource.TELEGRAM
                SourceFilter.YANDEX -> it.source == TrackSource.YANDEX
            }
        }.filter {
            needle.isEmpty() || it.title.contains(needle, ignoreCase = true) || it.performer.contains(needle, ignoreCase = true)
        }.let { l -> sortTracks(l, sort) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private fun sortTracks(list: List<Track>, mode: SortMode): List<Track> = when (mode) {
        SortMode.DATE -> list
        SortMode.TITLE -> list.sortedBy { it.title.lowercase() }
        SortMode.ARTIST -> list.sortedWith(compareBy<Track>({ it.performer.isBlank() }, { it.performer.lowercase() }, { it.title.lowercase() }))
        SortMode.DURATION -> list.sortedByDescending { it.durationSec }
    }


    private val _loadingLibrary = MutableStateFlow(false)
    val loadingLibrary = _loadingLibrary.asStateFlow()

    private val _covers = MutableStateFlow<Map<String, String>>(emptyMap())
    val covers = _covers.asStateFlow()

    private val _playback = MutableStateFlow(PlaybackUi())
    val playback = _playback.asStateFlow()

    private val _account = MutableStateFlow<AccountUi?>(null)
    val account = _account.asStateFlow()

    private val _cacheSize = MutableStateFlow<Long?>(null)
    val cacheSize = _cacheSize.asStateFlow()

    private var chatId: Long? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var coversJob: Job? = null

    init {
        if (settings.hasKeys) tg.start(settings.apiId, settings.apiHash)
        connectPlayer()
        loadYandex()

        viewModelScope.launch {
            tg.errors.collect { _error.value = it }
        }
        viewModelScope.launch {
            tg.authState.collect { state ->
                if (state is TdApi.AuthorizationStateReady) {
                    loadAccount()
                    if (_tgTracks.value.isEmpty() && settings.botUsername.isNotBlank()) loadLibrary()
                }
            }
        }
        viewModelScope.launch {
            tg.updates.collect { update ->
                when (update) {
                    // New tracks the bot sends while the app is open appear at the top.
                    is TdApi.UpdateNewMessage -> if (update.message.chatId == chatId) {
                        val track = update.message.toTrack() ?: return@collect
                        setTg { list -> if (list.any { it.key == track.key }) list else listOf(track) + list }
                    }
                    // Mark tracks as "on the shelf" once fully downloaded.
                    is TdApi.UpdateFile -> {
                        val f = update.file
                        if (f.local.isDownloadingCompleted && _tgTracks.value.any { it.fileId == f.id && it.localPath == null }) {
                            setTg { list ->
                                list.map { if (it.fileId == f.id) it.copy(localPath = f.local.path) else it }
                            }
                        }
                    }
                    else -> Unit
                }
            }
        }
        // Progress ticker
        viewModelScope.launch {
            while (isActive) {
                controller?.let { c ->
                    _playback.update {
                        it.copy(
                            positionMs = c.currentPosition.coerceAtLeast(0),
                            durationMs = c.duration.takeIf { d -> d > 0 } ?: 0L,
                        )
                    }
                    trackListening(c)
                    if (++tick % 20 == 0) saveResume(c)
                }
                delay(250)
            }
        }
    }

    // ---------- listening history ----------

    private val history = container.history
    private var tick = 0
    private var listenKey: String? = null
    private var listenMs = 0L
    private var listenEvent: com.davoa.musiccollision.data.PlayEvent? = null

    private fun trackListening(c: MediaController) {
        val track = _playback.value.track
        if (track?.key != listenKey) {
            finishListen()
            listenKey = track?.key
            listenMs = 0
        }
        if (track == null || !c.isPlaying) return
        listenMs += 250
        if (listenEvent == null && listenMs >= 30_000) {
            val ms = listenMs
            viewModelScope.launch(Dispatchers.IO) { listenEvent = history.add(track, ms) }
        }
    }

    private fun finishListen() {
        val e = listenEvent ?: return
        val ms = listenMs
        listenEvent = null
        viewModelScope.launch(Dispatchers.IO) { history.update(e, ms) }
    }

    private val _statsPeriod = MutableStateFlow(com.davoa.musiccollision.data.StatsPeriod.MONTH)
    val statsPeriod = _statsPeriod.asStateFlow()
    private val _stats = MutableStateFlow<com.davoa.musiccollision.data.Stats?>(null)
    val stats = _stats.asStateFlow()

    fun loadStats(period: com.davoa.musiccollision.data.StatsPeriod = _statsPeriod.value) {
        _statsPeriod.value = period
        viewModelScope.launch(Dispatchers.IO) { _stats.value = history.stats(period) }
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            history.clear()
            _stats.value = history.stats(_statsPeriod.value)
        }
    }

    // ---------- continue where you left off ----------

    private var restored = false
    private var queueDirty = true

    private fun saveResume(c: MediaController) {
        if (!restored || c.mediaItemCount == 0) return
        if (queueDirty) {
            settings.resumeKeys = (0 until c.mediaItemCount).map { c.getMediaItemAt(it).mediaId }
            queueDirty = false
        }
        settings.resumeIndex = c.currentMediaItemIndex
        settings.resumePositionMs = c.currentPosition
        settings.resumeShuffle = c.shuffleModeEnabled
        settings.resumeRepeat = c.repeatMode
    }

    /** After the library loads, put back the last queue, track and position (paused). */
    private fun tryRestore() {
        val c = controller ?: return
        if (restored) return
        if (c.mediaItemCount > 0) {
            restored = true
            return
        }
        val keys = settings.resumeKeys
        if (keys.isEmpty()) {
            restored = true
            return
        }
        val byKey = allByKey()
        val currentKey = keys.getOrNull(settings.resumeIndex) ?: keys.first()
        if (byKey[currentKey] == null) return // its source hasn't loaded yet
        val available = keys.mapNotNull { byKey[it] }
        val index = available.indexOfFirst { it.key == currentKey }.coerceAtLeast(0)
        val covers = _covers.value
        c.setMediaItems(available.map { MediaItems.fromTrack(it, covers[it.key]) }, index, settings.resumePositionMs)
        c.shuffleModeEnabled = settings.resumeShuffle
        c.repeatMode = settings.resumeRepeat
        c.prepare()
        restored = true
        syncFromPlayer(c)
    }

    // ---------- sound: equalizer, fades, visualizer, lyrics ----------

    private val fx = container.audioFx
    val eq = fx.ui
    val spectrum = fx.spectrum
    val visualizerOn = fx.visualizerOn
    fun setEqEnabled(on: Boolean) = fx.setEnabled(on)
    fun setEqPreset(name: String) = fx.setPreset(name)
    fun setEqBand(index: Int, levelMb: Int) = fx.setBand(index, levelMb)
    fun setBass(strength: Int) = fx.setBass(strength)
    fun setVisualizer(on: Boolean) = fx.setVisualizer(on)

    private val _crossfade = MutableStateFlow(settings.crossfadeSec)
    val crossfade = _crossfade.asStateFlow()
    fun setCrossfade(sec: Int) {
        settings.crossfadeSec = sec
        _crossfade.value = sec
    }

    private val lyricsRepo = container.lyrics
    private val _lyrics = MutableStateFlow<LyricsUi>(LyricsUi.Idle)
    val lyrics = _lyrics.asStateFlow()

    fun requestLyrics() {
        val track = _playback.value.track ?: return
        val current = _lyrics.value
        if (current is LyricsUi.Ready && current.key == track.key) return
        if (current is LyricsUi.Loading && current.key == track.key) return
        _lyrics.value = LyricsUi.Loading(track.key)
        viewModelScope.launch {
            val dur = (_playback.value.durationMs / 1000).toInt().takeIf { it > 0 } ?: track.durationSec
            val found = withContext(Dispatchers.IO) { lyricsRepo.find(track, dur) }
            if (_playback.value.track?.key == track.key) {
                _lyrics.value = if (found == null) LyricsUi.NotFound(track.key) else LyricsUi.Ready(track.key, found)
            }
        }
    }

    // ---------- keys & login ----------

    fun saveKeys(apiIdText: String, apiHash: String) {
        val id = apiIdText.trim().toIntOrNull()
        if (id == null || id <= 0 || apiHash.trim().length < 10) {
            _error.value = "Проверь api_id (число) и api_hash"
            return
        }
        settings.saveKeys(id, apiHash.trim())
        _hasKeys.value = true
        tg.start(id, apiHash.trim())
    }

    fun resetKeys() {
        settings.clearKeys()
        _hasKeys.value = false
    }

    fun submitPhone(phone: String) = authCall {
        tg.send(TdApi.SetAuthenticationPhoneNumber().apply {
            phoneNumber = phone.filter { it.isDigit() || it == '+' }
            this.settings = null
        })
    }

    fun submitCode(code: String) = authCall {
        tg.send(TdApi.CheckAuthenticationCode().apply { this.code = code.trim() })
    }

    fun submitPassword(password: String) = authCall {
        tg.send(TdApi.CheckAuthenticationPassword().apply { this.password = password })
    }

    fun logOut() = authCall {
        controller?.stop()
        controller?.clearMediaItems()
        setTg { emptyList() }
        _covers.update { map -> map.filterKeys { it.startsWith("YANDEX:") } }
        _playback.value = PlaybackUi()
        _account.value = null
        chatId = null
        tg.send(TdApi.LogOut())
    }

    private fun authCall(block: suspend () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = TelegramClient.humanize(e.message)
            } finally {
                _busy.value = false
            }
        }
    }

    fun clearError() {
        _error.value = null
    }

    // ---------- account & storage ----------

    private fun loadAccount() {
        viewModelScope.launch {
            runCatching { repo.me() }.getOrNull()?.let { u ->
                _account.value = AccountUi(
                    name = listOf(u.firstName, u.lastName).filter { !it.isNullOrBlank() }.joinToString(" "),
                    phone = if (u.phoneNumber.isNullOrBlank()) "" else "+${u.phoneNumber}",
                )
            }
        }
    }

    fun refreshCacheSize() {
        viewModelScope.launch {
            _cacheSize.value = runCatching {
                repo.cacheSize() + withContext(Dispatchers.IO) { AudioSources.cacheBytes(getApplication()) }
            }.getOrNull()
        }
    }

    /** Pull-to-refresh: reload Telegram and Yandex. */
    fun refreshAll() {
        if (settings.botUsername.isNotBlank()) loadLibrary()
        loadYandex()
    }

    fun setSourceFilter(filter: SourceFilter) {
        _sourceFilter.value = filter
    }

    // ---------- Yandex Music ----------

    /** Device-flow login: show a code, the user confirms it on ya.ru/device, we poll for the token. */
    fun startYandexLogin() {
        yandexLoginJob?.cancel()
        yandexLoginJob = viewModelScope.launch {
            _yandexUi.update { it.copy(loading = true) }
            try {
                val code = withContext(Dispatchers.IO) { yandex.requestDeviceCode() }
                _yandexUi.update { it.copy(loading = false, userCode = code.userCode, verificationUrl = code.verificationUrl) }
                val deadline = System.currentTimeMillis() + code.expiresInSec * 1000L
                var token: String? = null
                while (token == null && System.currentTimeMillis() < deadline) {
                    delay(code.intervalSec * 1000L)
                    token = withContext(Dispatchers.IO) { yandex.pollToken(code.deviceCode) }
                }
                if (token == null) throw IllegalStateException("Время на вход вышло, попробуй ещё раз")
                settings.yandexToken = token
                _yandexUi.update { it.copy(connected = true, userCode = null, verificationUrl = null) }
                if (!withContext(Dispatchers.IO) { yandex.hasPlus() }) {
                    _error.value = "На аккаунте нет Плюса — будут только 30-секундные отрывки"
                }
                loadYandex()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _yandexUi.update { it.copy(loading = false, userCode = null, verificationUrl = null) }
                _error.value = e.message ?: "Не удалось войти в Яндекс"
            }
        }
    }

    fun cancelYandexLogin() {
        yandexLoginJob?.cancel()
        _yandexUi.update { it.copy(loading = false, userCode = null, verificationUrl = null) }
    }

    fun yandexLogout() {
        settings.yandexToken = null
        setYm(emptyList())
        _covers.update { map -> map.filterKeys { !it.startsWith("YANDEX:") } }
        _yandexUi.value = YandexUi()
    }

    fun loadYandex() {
        if (settings.yandexToken == null) return
        viewModelScope.launch {
            _yandexUi.update { it.copy(loading = true) }
            try {
                val liked = withContext(Dispatchers.IO) { yandex.likedTracks() }
                val list = liked.map {
                    Track(
                        source = TrackSource.YANDEX,
                        messageId = 0,
                        chatId = 0,
                        fileId = 0,
                        title = it.title,
                        performer = it.artists,
                        durationSec = (it.durationMs / 1000).toInt(),
                        sizeBytes = 0,
                        coverFileId = null,
                        localPath = null,
                        date = it.likedAt,
                        remoteId = it.id,
                        albumId = it.albumId,
                        artistId = it.artistId,
                    )
                }
                _covers.update { map -> map + liked.mapNotNull { t -> t.coverUrl?.let { "YANDEX:${t.id}" to it } } }
                setYm(list)
                _yandexUi.update { it.copy(connected = true, loading = false, trackCount = list.size) }
                syncCurrentTrack()
                tryRestore()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _yandexUi.update { it.copy(loading = false) }
                if ((e as? YandexException)?.code == 401) {
                    settings.yandexToken = null
                    _yandexUi.value = YandexUi()
                }
                _error.value = "Яндекс: ${e.message}"
            }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            _busy.value = true
            try {
                controller?.stop()
                repo.clearCache()
                withContext(Dispatchers.IO) { AudioSources.clearCache(getApplication()) }
                setTg { list -> list.map { it.copy(localPath = null) } }
                _covers.update { map -> map.filterKeys { it.startsWith("YANDEX:") } }
                _cacheSize.value = runCatching { repo.cacheSize() }.getOrNull()
                refreshDownloaded()
                loadCovers()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = TelegramClient.humanize(e.message)
            } finally {
                _busy.value = false
            }
        }
    }

    // ---------- library ----------

    fun setBotUsername(value: String) {
        _botUsername.value = value
    }

    fun setQuery(value: String) {
        _query.value = value
    }

    fun loadLibrary() {
        val username = _botUsername.value.trim()
        if (username.isBlank()) {
            _error.value = "Введи username бота в настройках"
            return
        }
        settings.botUsername = username
        viewModelScope.launch {
            _loadingLibrary.value = true
            try {
                val id = repo.findChat(username)
                chatId = id
                val loaded = repo.loadTracks(id)
                setTg { loaded }
                if (loaded.isEmpty()) _error.value = "В чате с ботом не нашлось музыки"
                syncCurrentTrack()
                tryRestore()
                loadCovers()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = TelegramClient.humanize(e.message)
            } finally {
                _loadingLibrary.value = false
            }
        }
    }

    private fun loadCovers() {
        coversJob?.cancel()
        coversJob = viewModelScope.launch {
            for (track in _tgTracks.value) {
                val coverId = track.coverFileId ?: continue
                if (_covers.value.containsKey(track.key)) continue
                try {
                    val path = repo.download(coverId, priority = 1)
                    _covers.update { it + (track.key to path) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
        }
    }

    // ---------- playback ----------

    private fun connectPlayer() {
        val app = getApplication<Application>()
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        controllerFuture = future
        future.addListener({
            val c = runCatching { future.get() }.getOrNull() ?: return@addListener
            controller = c
            c.addListener(object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    if (events.contains(Player.EVENT_TIMELINE_CHANGED)) queueDirty = true
                    syncFromPlayer(player)
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    refreshDownloaded()
                    controller?.let { onWaveTransition(it, reason) }
                    if (_sleepTimer.value.endOfTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                        controller?.pause()
                        _sleepTimer.value = SleepTimerUi()
                    }
                }
            })
            syncFromPlayer(c)
            tryRestore()
        }, ContextCompat.getMainExecutor(app))
    }

    private fun syncCurrentTrack() {
        controller?.let { syncFromPlayer(it) }
    }

    private fun syncFromPlayer(p: Player) {
        val byKey = allByKey()
        val current = p.currentMediaItem?.mediaId?.let { byKey[it] }

        // Up next, in the order the player will actually play (respects shuffle)
        val upNext = mutableListOf<QueueEntry>()
        if (p.mediaItemCount > 0 && p.currentMediaItemIndex != C.INDEX_UNSET) {
            var index = p.currentMediaItemIndex
            while (upNext.size < 50) {
                index = p.currentTimeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, p.shuffleModeEnabled)
                if (index == C.INDEX_UNSET) break
                byKey[p.getMediaItemAt(index).mediaId]?.let { upNext += QueueEntry(index, it) }
            }
        }

        _playback.update {
            it.copy(
                track = current ?: it.track.takeIf { p.mediaItemCount > 0 },
                isPlaying = p.isPlaying,
                isBuffering = p.playbackState == Player.STATE_BUFFERING,
                shuffle = p.shuffleModeEnabled,
                repeat = when (p.repeatMode) {
                    Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                    Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                    else -> RepeatMode.OFF
                },
                upNext = upNext,
                speed = p.playbackParameters.speed,
            )
        }
    }

    /** Puts the whole shelf into the player queue and starts from [track]. Streams instantly. */
    fun play(track: Track) {
        restored = true
        _waveActive.value = false
        val c = controller ?: run {
            _error.value = "Плеер ещё не готов"
            return
        }
        val list = visibleTracks.value.takeIf { l -> l.any { it.key == track.key } } ?: _tracks.value
        val index = list.indexOfFirst { it.key == track.key }
        if (index < 0) return

        val samePlaylist = c.mediaItemCount == list.size &&
            (0 until minOf(list.size, 3)).all { c.getMediaItemAt(it).mediaId == list[it].key } &&
            c.getMediaItemAt(index).mediaId == track.key
        if (samePlaylist) {
            c.seekToDefaultPosition(index)
        } else {
            val covers = _covers.value
            val items: List<MediaItem> = list.map { MediaItems.fromTrack(it, covers[it.key]) }
            c.setMediaItems(items, index, 0L)
            c.prepare()
        }
        c.play()
        _playback.update { it.copy(track = track) }
    }

    fun playQueueEntry(entry: QueueEntry) {
        controller?.run {
            seekToDefaultPosition(entry.index)
            play()
        }
    }

    fun removeFromQueue(entry: QueueEntry) {
        controller?.removeMediaItem(entry.index)
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.mediaItemCount == 0) {
            _tracks.value.firstOrNull()?.let { play(it) }
            return
        }
        if (c.isPlaying) c.pause() else c.play()
    }

    fun next() {
        controller?.seekToNext()
    }

    fun previous() {
        controller?.seekToPrevious()
    }

    fun seekToMs(ms: Long) {
        controller?.seekTo(ms)
    }

    fun seekTo(fraction: Float) {
        val c = controller ?: return
        if (c.duration > 0) c.seekTo((c.duration * fraction).toLong())
    }

    fun toggleShuffle() {
        controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }

    // ---------- quality-of-life ----------

    /** ★ — the app's own favourites (local, any source). */
    fun toggleFavorite(track: Track) {
        val now = _favorites.value.toMutableSet()
        if (!now.add(track.key)) now.remove(track.key)
        _favorites.value = now
        settings.favorites = now
    }

    /** Keys of tracks that are in Yandex «Мне нравится». */
    val likedKeys: StateFlow<Set<String>> = _ymTracks
        .map { list -> list.map { it.key }.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    /** ♥ — like / unlike in Yandex Music «Мне нравится» (Yandex tracks only). */
    fun toggleYandexLike(track: Track) {
        if (track.source != com.davoa.musiccollision.data.TrackSource.YANDEX) return
        val liked = _ymTracks.value.any { it.key == track.key }
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { yandex.like(track.remoteId, track.albumId, !liked) }.isSuccess }
            if (!ok) {
                _error.value = "Яндекс не ответил, попробуй ещё раз"
                return@launch
            }
            if (liked) {
                setYm(_ymTracks.value.filterNot { it.key == track.key })
                extraTracks[track.key] = track // keep it playable in the current queue
                _error.value = "Убрано из «Мне нравится»"
            } else {
                setYm(listOf(track.copy(date = (System.currentTimeMillis() / 1000).toInt())) + _ymTracks.value)
                _error.value = "Добавлено в «Мне нравится»"
            }
            _yandexUi.update { it.copy(trackCount = _ymTracks.value.size) }
        }
    }

    // ---------- «Моя волна» ----------

    private val extraTracks = java.util.concurrent.ConcurrentHashMap<String, Track>()
    private fun allByKey(): Map<String, Track> = extraTracks + _tracks.value.associateBy { it.key }

    private val _waveActive = MutableStateFlow(false)
    val waveActive = _waveActive.asStateFlow()
    private val _waveLoading = MutableStateFlow(false)
    val waveLoading = _waveLoading.asStateFlow()
    private var waveBatch: String? = null
    private var waveFetching = false

    private fun waveToTrack(t: com.davoa.musiccollision.yandex.YandexTrack) = Track(
        source = com.davoa.musiccollision.data.TrackSource.YANDEX,
        messageId = 0, chatId = 0, fileId = 0,
        title = t.title, performer = t.artists,
        durationSec = (t.durationMs / 1000).toInt(), sizeBytes = 0, coverFileId = null, localPath = null,
        date = t.likedAt, remoteId = t.id, albumId = t.albumId, artistId = t.artistId,
    )

    fun startWave() {
        if (settings.yandexToken == null) {
            _error.value = "Сначала войди в Яндекс в настройках"
            return
        }
        viewModelScope.launch {
            _waveLoading.value = true
            try {
                val (batch, list) = withContext(Dispatchers.IO) { yandex.waveTracks() }
                if (list.isEmpty()) throw IllegalStateException("Волна пустая")
                waveBatch = batch
                withContext(Dispatchers.IO) { yandex.waveFeedback("radioStarted", null, batch) }
                val tracks = list.map { waveToTrack(it) }
                tracks.forEach { extraTracks[it.key] = it }
                _covers.update { m -> m + list.mapNotNull { t -> t.coverUrl?.let { "YANDEX:${t.id}" to it } } }
                val c = controller ?: return@launch
                restored = true
                c.setMediaItems(tracks.map { MediaItems.fromTrack(it, _covers.value[it.key]) }, 0, 0L)
                c.shuffleModeEnabled = false
                c.prepare()
                c.play()
                _waveActive.value = true
                _side.value = 'A'
                syncFromPlayer(c)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = "Моя волна: ${e.message}"
            } finally {
                _waveLoading.value = false
            }
        }
    }

    /** Called on every track change while the wave plays: feedback + keep the queue topped up. */
    private fun onWaveTransition(c: MediaController, reason: Int) {
        if (!_waveActive.value) return
        val id = c.currentMediaItem?.mediaId?.substringAfter(':') ?: return
        val batch = waveBatch
        viewModelScope.launch(Dispatchers.IO) { yandex.waveFeedback("trackStarted", id, batch) }
        if (c.mediaItemCount - c.currentMediaItemIndex <= 2 && !waveFetching) {
            waveFetching = true
            viewModelScope.launch {
                try {
                    val (nb, list) = withContext(Dispatchers.IO) { yandex.waveTracks(afterTrackId = id) }
                    waveBatch = nb
                    val known = (0 until c.mediaItemCount).map { c.getMediaItemAt(it).mediaId }.toSet()
                    val tracks = list.map { waveToTrack(it) }.filter { it.key !in known }
                    tracks.forEach { extraTracks[it.key] = it }
                    _covers.update { m -> m + list.mapNotNull { t -> t.coverUrl?.let { "YANDEX:${t.id}" to it } } }
                    c.addMediaItems(tracks.map { MediaItems.fromTrack(it, _covers.value[it.key]) })
                } catch (_: Exception) {
                } finally {
                    waveFetching = false
                }
            }
        }
    }

    // ---------- search: Yandex catalogue + Telegram inline bot ----------

    private val _search = MutableStateFlow(SearchUi(bot = settings.searchBot))
    val search = _search.asStateFlow()
    private val searchJobs = HashMap<SearchSource, Job>()
    private var hits: List<com.davoa.musiccollision.telegram.TelegramMusicRepository.InlineHit> = emptyList()

    private fun updatePane(src: SearchSource, f: (SearchPane) -> SearchPane) {
        _search.update { st -> st.copy(panes = st.panes + (src to f(st.pane(src)))) }
    }

    /** Switching only changes which box is shown; each keeps its own text and results. */
    fun setSearchSource(source: SearchSource) {
        _search.update { it.copy(source = source) }
    }

    fun setSearchBot(bot: String) {
        settings.searchBot = bot.trim().removePrefix("@")
        _search.update { it.copy(bot = settings.searchBot) }
    }

    fun setSearchQuery(q: String) {
        val src = _search.value.source
        updatePane(src) { it.copy(query = q) }
        runSearch(debounce = true, src = src)
    }

    fun runSearch(debounce: Boolean = false, src: SearchSource = _search.value.source) {
        searchJobs[src]?.cancel()
        val q = _search.value.pane(src).query.trim()
        if (q.length < 2) {
            updatePane(src) { it.copy(results = emptyList(), loading = false, message = null) }
            return
        }
        searchJobs[src] = viewModelScope.launch {
            if (debounce) delay(600)
            updatePane(src) { it.copy(loading = true, message = null) }
            try {
                val results: List<SearchHit> = when (src) {
                    SearchSource.YANDEX -> {
                        if (settings.yandexToken == null) throw IllegalStateException("Войди в Яндекс в настройках")
                        val list = withContext(Dispatchers.IO) { yandex.search(q) }
                        _covers.update { m -> m + list.mapNotNull { t -> t.coverUrl?.let { "YANDEX:${t.id}" to it } } }
                        list.map { SearchHit(waveToTrack(it), playable = true) }
                    }
                    SearchSource.TELEGRAM -> {
                        val found = repo.inlineSearch(_search.value.bot, q)
                        hits = found
                        loadHitCovers(found)
                        found.map { SearchHit(it.track, it.playable, it.subtitle) }
                    }
                }
                    .distinctBy { it.track.key } // the list crashes on repeated keys
                results.forEach { if (it.playable) extraTracks[it.track.key] = it.track }
                updatePane(src) { it.copy(loading = false, results = results, message = if (results.isEmpty()) "Ничего не нашлось" else null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updatePane(src) { it.copy(loading = false, message = TelegramClient.humanize(e.message)) }
            }
        }
    }

    private fun loadHitCovers(found: List<com.davoa.musiccollision.telegram.TelegramMusicRepository.InlineHit>) {
        viewModelScope.launch {
            for (h in found.take(25)) {
                val id = h.thumbFileId ?: continue
                if (_covers.value.containsKey(h.track.key)) continue
                runCatching { repo.download(id, priority = 1) }.getOrNull()?.let { path -> _covers.update { it + (h.track.key to path) } }
            }
        }
    }

    /** Play a search result; playable neighbours become the queue. */
    fun playHit(hit: SearchHit) {
        if (!hit.playable) {
            requestFromBot(hit)
            return
        }
        val c = controller ?: return
        val list = _search.value.panes.values.flatMap { it.results }.let { all ->
            (all.firstOrNull { it.track.key == hit.track.key }?.let { h -> _search.value.panes.values.first { p -> h in p.results }.results } ?: all)
        }.filter { it.playable }.map { it.track }
        val index = list.indexOfFirst { it.key == hit.track.key }.coerceAtLeast(0)
        _waveActive.value = false
        restored = true
        c.setMediaItems(list.map { MediaItems.fromTrack(it, _covers.value[it.key]) }, index, 0L)
        c.prepare()
        c.play()
        syncFromPlayer(c)
    }

    /** Telegram result → send it into the chat with the bot so it's saved in the library. */
    fun saveHitToBot(hit: SearchHit) {
        val inline = hits.firstOrNull { it.track.key == hit.track.key } ?: return
        viewModelScope.launch {
            runCatching { repo.sendInline(inline) }
                .onSuccess { _error.value = "Отправлено в чат с @${_search.value.bot}" }
                .onFailure { _error.value = TelegramClient.humanize(it.message) }
        }
    }

    /** Non-audio result: send it to the bot and play the audio the bot replies with. */
    private fun requestFromBot(hit: SearchHit) {
        val inline = hits.firstOrNull { it.track.key == hit.track.key } ?: return
        viewModelScope.launch {
            updatePane(SearchSource.TELEGRAM) { it.copy(loading = true, message = "Просим бота прислать трек…") }
            try {
                repo.sendInline(inline)
                val track = kotlinx.coroutines.withTimeoutOrNull(90_000) {
                    tg.updates
                        .mapNotNull { u ->
                            (u as? TdApi.UpdateNewMessage)?.message
                                ?.takeIf { it.chatId == inline.botChatId && !it.isOutgoing }
                                ?.toTrack()
                        }
                        .first()
                }
                if (track == null) {
                    updatePane(SearchSource.TELEGRAM) { it.copy(loading = false, message = "Бот не прислал аудио") }
                    return@launch
                }
                extraTracks[track.key] = track
                updatePane(SearchSource.TELEGRAM) { it.copy(loading = false, message = null) }
                val c = controller ?: return@launch
                c.setMediaItem(MediaItems.fromTrack(track, null))
                c.prepare()
                c.play()
                syncFromPlayer(c)
            } catch (e: Exception) {
                updatePane(SearchSource.TELEGRAM) { it.copy(loading = false, message = TelegramClient.humanize(e.message)) }
            }
        }
    }

    // ---------- artist page ----------

    private val _artist = MutableStateFlow<ArtistUi?>(null)
    val artist = _artist.asStateFlow()

    /** Opens the artist page: the full catalogue from Yandex + what you have on the shelf. */
    fun openArtist(name: String, artistId: String? = null) {
        val clean = name.split(",", "&", " feat. ", " ft. ").first().trim()
        if (clean.isBlank()) return
        val mine = _tracks.value.filter { t ->
            t.performer.split(",", "&", " feat. ", " ft. ").any { it.trim().equals(clean, ignoreCase = true) }
        }
        _artist.value = ArtistUi(name = clean, loading = settings.yandexToken != null, mine = mine)
        if (settings.yandexToken == null) {
            _artist.update { it?.copy(message = "Войди в Яндекс, чтобы увидеть все песни и альбомы исполнителя") }
            return
        }
        viewModelScope.launch {
            try {
                val (info, popular, albums) = withContext(Dispatchers.IO) {
                    val id = artistId ?: yandex.findArtist(clean)?.id ?: throw IllegalStateException("Исполнитель не найден в Яндекс Музыке")
                    yandex.artistInfo(id)
                }
                val tracks = popular.map { waveToTrack(it) }
                tracks.forEach { extraTracks[it.key] = it }
                _covers.update { m -> m + popular.mapNotNull { t -> t.coverUrl?.let { "YANDEX:${t.id}" to it } } }
                _artist.update { it?.copy(loading = false, artist = info, popular = tracks, albums = albums) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _artist.update { it?.copy(loading = false, message = e.message ?: "Не удалось загрузить") }
            }
        }
    }

    fun closeArtist() {
        _artist.value = null
    }

    fun openAlbum(album: com.davoa.musiccollision.yandex.YandexAlbum) {
        _artist.update { it?.copy(album = album, albumTracks = emptyList(), albumLoading = true) }
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { runCatching { yandex.albumTracks(album.id) }.getOrDefault(emptyList()) }
            val tracks = list.map { waveToTrack(it) }
            tracks.forEach { extraTracks[it.key] = it }
            _covers.update { m -> m + list.mapNotNull { t -> (t.coverUrl ?: album.coverUrl)?.let { "YANDEX:${t.id}" to it } } }
            _artist.update { it?.copy(albumTracks = tracks, albumLoading = false) }
        }
    }

    fun closeAlbum() {
        _artist.update { it?.copy(album = null, albumTracks = emptyList()) }
    }

    /** Play any list (artist page, album) starting from [index]. */
    fun playList(list: List<Track>, index: Int) {
        val c = controller ?: return
        if (list.isEmpty()) return
        list.forEach { if (it.source == com.davoa.musiccollision.data.TrackSource.YANDEX) extraTracks[it.key] = it }
        _waveActive.value = false
        restored = true
        c.setMediaItems(list.map { MediaItems.fromTrack(it, _covers.value[it.key]) }, index.coerceIn(0, list.size - 1), 0L)
        c.prepare()
        c.play()
        syncFromPlayer(c)
    }

    // ---------- cassette side A / side B ----------

    private val _side = MutableStateFlow('A')
    val side = _side.asStateFlow()

    /** Flip the tape: side B = shuffled favourites (or the whole shelf shuffled), side A = the shelf in order. */
    fun flipCassette() {
        val c = controller ?: return
        val newSide = if (_side.value == 'A') 'B' else 'A'
        val all = _tracks.value
        if (all.isEmpty()) return
        val list = if (newSide == 'B') {
            val favs = all.filter { it.key in _favorites.value }
            (if (favs.size >= 3) favs else all).shuffled()
        } else all
        _side.value = newSide
        _waveActive.value = false
        restored = true
        c.setMediaItems(list.map { MediaItems.fromTrack(it, _covers.value[it.key]) }, 0, 0L)
        c.shuffleModeEnabled = false
        c.prepare()
        c.play()
        _error.value = if (newSide == 'B') "Сторона B: " + (if (all.count { it.key in _favorites.value } >= 3) "избранное вперемешку" else "всё вперемешку") else "Сторона A"
    }

    // ---------- theme sounds / tape effect / cassette notification ----------

    private val _sfx = MutableStateFlow(settings.sfx)
    val sfx = _sfx.asStateFlow()
    fun setSfx(on: Boolean) { settings.sfx = on; _sfx.value = on }

    private val _tapeEffect = MutableStateFlow(settings.tapeEffect)
    val tapeEffect = _tapeEffect.asStateFlow()
    fun setTapeEffect(on: Boolean) { settings.tapeEffect = on; _tapeEffect.value = on }

    private val _cassetteNotification = MutableStateFlow(settings.cassetteNotification)
    val cassetteNotification = _cassetteNotification.asStateFlow()
    fun setCassetteNotification(on: Boolean) {
        settings.cassetteNotification = on
        _cassetteNotification.value = on
        // nudge the player so the notification is rebuilt
        controller?.let { c -> if (c.mediaItemCount > 0) c.setPlaybackSpeed(c.playbackParameters.speed) }
    }

    // ---------- backup ----------

    fun exportBackup(uri: android.net.Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val json = com.davoa.musiccollision.data.Backup.export(settings, history)
                    getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use { it.write(json.toByteArray()) }
                }.isSuccess
            }
            _error.value = if (ok) "Резервная копия сохранена" else "Не удалось сохранить копию"
        }
    }

    fun importBackup(uri: android.net.Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val text = getApplication<Application>().contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
                    com.davoa.musiccollision.data.Backup.import(text, settings, history)
                }.isSuccess
            }
            if (ok) {
                _favorites.value = settings.favorites
                _theme.value = runCatching { AppTheme.valueOf(settings.theme) }.getOrDefault(AppTheme.JUKEBOX)
                _crossfade.value = settings.crossfadeSec
                _sfx.value = settings.sfx
                _tapeEffect.value = settings.tapeEffect
                _cassetteNotification.value = settings.cassetteNotification
                _botUsername.value = settings.botUsername
                fx.setEnabled(settings.eqEnabled)
                loadStats()
                _error.value = "Восстановлено из копии"
            } else {
                _error.value = "Файл не подошёл"
            }
        }
    }

    fun skipBy(ms: Long) {
        val c = controller ?: return
        val target = (c.currentPosition + ms).coerceAtLeast(0)
        c.seekTo(if (c.duration > 0) target.coerceAtMost(c.duration - 500) else target)
    }

    fun setSpeed(speed: Float) {
        controller?.setPlaybackSpeed(speed)
    }

    /** Insert right after the current track. */
    fun playNext(track: Track) {
        val c = controller ?: return
        val item = MediaItems.fromTrack(track, _covers.value[track.key])
        if (c.mediaItemCount == 0) {
            play(track)
            return
        }
        c.addMediaItem(c.currentMediaItemIndex + 1, item)
        _error.value = "«${track.title}» сыграет следующим"
    }

    fun addToQueue(track: Track) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) {
            play(track)
            return
        }
        c.addMediaItem(MediaItems.fromTrack(track, _covers.value[track.key]))
        _error.value = "Добавлено в конец очереди"
    }

    /** minutes > 0: pause after that time; minutes == 0: after the current track; null: cancel. */
    fun setSleepTimer(minutes: Int?) {
        sleepJob?.cancel()
        when {
            minutes == null -> _sleepTimer.value = SleepTimerUi()
            minutes == 0 -> _sleepTimer.value = SleepTimerUi(endOfTrack = true)
            else -> {
                val endsAt = System.currentTimeMillis() + minutes * 60_000L
                _sleepTimer.value = SleepTimerUi(endsAtMs = endsAt)
                sleepJob = viewModelScope.launch {
                    delay(minutes * 60_000L)
                    fadeOutAndPause()
                    _sleepTimer.value = SleepTimerUi()
                }
            }
        }
    }

    private suspend fun fadeOutAndPause() {
        val c = controller ?: return
        val start = c.volume
        for (i in 10 downTo 0) {
            c.volume = start * i / 10f
            delay(300)
        }
        c.pause()
        c.volume = start
    }

    fun cycleRepeat() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    override fun onCleared() {
        controller?.let { saveResume(it) }
        finishListen()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onCleared()
    }
}
