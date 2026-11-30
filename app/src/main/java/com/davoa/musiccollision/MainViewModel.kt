package com.davoa.musiccollision

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.davoa.musiccollision.data.Track
import com.davoa.musiccollision.player.PlaybackService
import com.davoa.musiccollision.telegram.TelegramClient
import com.davoa.musiccollision.telegram.TelegramMusicRepository.Companion.toTrack
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.drinkless.tdlib.TdApi
import java.io.File

data class PlaybackUi(
    val track: Track? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
)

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

    private val _loadingLibrary = MutableStateFlow(false)
    val loadingLibrary = _loadingLibrary.asStateFlow()

    private val _downloadingKey = MutableStateFlow<String?>(null)
    val downloadingKey = _downloadingKey.asStateFlow()

    private val _covers = MutableStateFlow<Map<String, String>>(emptyMap())
    val covers = _covers.asStateFlow()

    private val _playback = MutableStateFlow(PlaybackUi())
    val playback = _playback.asStateFlow()

    private var chatId: Long? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var playJob: Job? = null
    private var prefetchJob: Job? = null
    private var coversJob: Job? = null

    init {
        if (settings.hasKeys) tg.start(settings.apiId, settings.apiHash)
        connectPlayer()

        viewModelScope.launch {
            tg.errors.collect { _error.value = it }
        }
        viewModelScope.launch {
            tg.authState.collect { state ->
                if (state is TdApi.AuthorizationStateReady && _tracks.value.isEmpty() && settings.botUsername.isNotBlank()) {
                    loadLibrary()
                }
            }
        }
        // New tracks the bot sends while the app is open appear at the top.
        viewModelScope.launch {
            tg.updates.collect { update ->
                if (update is TdApi.UpdateNewMessage && update.message.chatId == chatId) {
                    val track = update.message.toTrack() ?: return@collect
                    _tracks.update { list -> if (list.any { it.key == track.key }) list else listOf(track) + list }
                }
            }
        }
        // Progress bar ticker
        viewModelScope.launch {
            while (isActive) {
                controller?.let { c ->
                    _playback.update {
                        it.copy(
                            isPlaying = c.isPlaying,
                            positionMs = c.currentPosition.coerceAtLeast(0),
                            durationMs = c.duration.takeIf { d -> d > 0 } ?: 0L,
                        )
                    }
                }
                delay(500)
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

    // ---------- library ----------

    fun setBotUsername(value: String) {
        _botUsername.value = value
    }

    fun loadLibrary() {
        val username = _botUsername.value.trim()
        if (username.isBlank()) {
            _error.value = "Введи username бота"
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
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _playback.update { it.copy(isPlaying = isPlaying) }
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    val track = _tracks.value.firstOrNull { it.key == mediaItem?.mediaId } ?: return
                    _playback.update { it.copy(track = track) }
                    if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) prefetchNext(track)
                }
            })
            // Restore the state if music was already playing in the background
            c.currentMediaItem?.mediaId?.let { id ->
                _playback.update { pb -> pb.copy(track = _tracks.value.firstOrNull { it.key == id } ?: pb.track) }
            }
        }, ContextCompat.getMainExecutor(app))
    }

    fun play(track: Track) {
        playJob?.cancel()
        prefetchJob?.cancel()
        playJob = viewModelScope.launch {
            _downloadingKey.value = track.key
            try {
                val path = ensureLocal(track)
                val c = controller ?: throw IllegalStateException("Плеер ещё не готов")
                c.setMediaItem(buildItem(track, path))
                c.prepare()
                c.play()
                _playback.update { it.copy(track = track) }
                prefetchNext(track)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = "Не удалось включить трек: ${TelegramClient.humanize(e.message)}"
            } finally {
                if (_downloadingKey.value == track.key) _downloadingKey.value = null
            }
        }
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
        val c = controller ?: return
        if (c.hasNextMediaItem()) {
            c.seekToNextMediaItem()
        } else {
            val current = _playback.value.track ?: return
            neighbour(current, +1)?.let { play(it) }
        }
    }

    fun previous() {
        val c = controller ?: return
        if (c.currentPosition > 3000) {
            c.seekTo(0)
            return
        }
        val current = _playback.value.track ?: return
        neighbour(current, -1)?.let { play(it) } ?: c.seekTo(0)
    }

    fun seekTo(fraction: Float) {
        val c = controller ?: return
        if (c.duration > 0) c.seekTo((c.duration * fraction).toLong())
    }

    /** Downloads the next track in the background and queues it, so playback continues on its own. */
    private fun prefetchNext(current: Track) {
        prefetchJob?.cancel()
        val next = neighbour(current, +1) ?: return
        prefetchJob = viewModelScope.launch {
            try {
                val path = ensureLocal(next)
                val c = controller ?: return@launch
                val isLast = c.currentMediaItemIndex == c.mediaItemCount - 1
                if (c.currentMediaItem?.mediaId == current.key && isLast) {
                    c.addMediaItem(buildItem(next, path))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    private fun neighbour(track: Track, step: Int): Track? {
        val list = _tracks.value
        val index = list.indexOfFirst { it.key == track.key }
        if (index < 0) return null
        return list.getOrNull(index + step)
    }

    private suspend fun ensureLocal(track: Track): String {
        track.localPath?.takeIf { File(it).exists() }?.let { return it }
        val path = repo.download(track.fileId)
        _tracks.update { list -> list.map { if (it.key == track.key) it.copy(localPath = path) else it } }
        return path
    }

    private fun buildItem(track: Track, path: String): MediaItem {
        val meta = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.performer.ifBlank { null })
            .apply { _covers.value[track.key]?.let { setArtworkUri(Uri.fromFile(File(it))) } }
            .build()
        return MediaItem.Builder()
            .setMediaId(track.key)
            .setUri(Uri.fromFile(File(path)))
            .setMediaMetadata(meta)
            .build()
    }

    override fun onCleared() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onCleared()
    }
}
