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
)

data class AccountUi(val name: String, val phone: String)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as MusicCollisionApp).container
    private val settings = container.settings
    private val tg = container.telegram
    private val repo = container.telegramMusic

    val authState: StateFlow<TdApi.AuthorizationState?> = tg.authState

    private val _hasKeys = MutableStateFlow(settings.hasKeys)
    val hasKeys = _hasKeys.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()

    private val _botUsername = MutableStateFlow(settings.botUsername)
    val botUsername = _botUsername.asStateFlow()

    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks = _tracks.asStateFlow()

    private val _query = MutableStateFlow("")
    val query = _query.asStateFlow()

    val visibleTracks: StateFlow<List<Track>> = combine(_tracks, _query) { list, q ->
        val needle = q.trim()
        if (needle.isEmpty()) list
        else list.filter { it.title.contains(needle, ignoreCase = true) || it.performer.contains(needle, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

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

        viewModelScope.launch {
            tg.errors.collect { _error.value = it }
        }
        viewModelScope.launch {
            tg.authState.collect { state ->
                if (state is TdApi.AuthorizationStateReady) {
                    loadAccount()
                    if (_tracks.value.isEmpty() && settings.botUsername.isNotBlank()) loadLibrary()
                }
            }
        }
        viewModelScope.launch {
            tg.updates.collect { update ->
                when (update) {
                    // New tracks the bot sends while the app is open appear at the top.
                    is TdApi.UpdateNewMessage -> if (update.message.chatId == chatId) {
                        val track = update.message.toTrack() ?: return@collect
                        _tracks.update { list -> if (list.any { it.key == track.key }) list else listOf(track) + list }
                    }
                    // Mark tracks as "on the shelf" once fully downloaded.
                    is TdApi.UpdateFile -> {
                        val f = update.file
                        if (f.local.isDownloadingCompleted && _tracks.value.any { it.fileId == f.id && it.localPath == null }) {
                            _tracks.update { list ->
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
                }
                delay(250)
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
        _tracks.value = emptyList()
        _covers.value = emptyMap()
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
            _cacheSize.value = runCatching { repo.cacheSize() }.getOrNull()
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            _busy.value = true
            try {
                controller?.stop()
                repo.clearCache()
                _tracks.update { list -> list.map { it.copy(localPath = null) } }
                _covers.value = emptyMap()
                _cacheSize.value = runCatching { repo.cacheSize() }.getOrNull()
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
                _tracks.value = repo.loadTracks(id)
                if (_tracks.value.isEmpty()) _error.value = "В чате с ботом не нашлось музыки"
                syncCurrentTrack()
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
            for (track in _tracks.value) {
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
                    syncFromPlayer(player)
                }
            })
            syncFromPlayer(c)
        }, ContextCompat.getMainExecutor(app))
    }

    private fun syncCurrentTrack() {
        controller?.let { syncFromPlayer(it) }
    }

    private fun syncFromPlayer(p: Player) {
        val byKey = _tracks.value.associateBy { it.key }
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
            )
        }
    }

    /** Puts the whole shelf into the player queue and starts from [track]. Streams instantly. */
    fun play(track: Track) {
        val c = controller ?: run {
            _error.value = "Плеер ещё не готов"
            return
        }
        val list = _tracks.value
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

    fun seekTo(fraction: Float) {
        val c = controller ?: return
        if (c.duration > 0) c.seekTo((c.duration * fraction).toLong())
    }

    fun toggleShuffle() {
        controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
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
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onCleared()
    }
}
