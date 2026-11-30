package com.davoa.musiccollision.telegram

import android.content.Context
import android.os.Build
import com.davoa.musiccollision.BuildConfig
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class TdException(val code: Int, override val message: String) : Exception(message)

/**
 * Thin coroutine wrapper around TDLib: logs in as the user's own Telegram account
 * and exposes auth state, updates and a suspend [send].
 */
class TelegramClient(private val context: Context) {

    private val _authState = MutableStateFlow<TdApi.AuthorizationState?>(null)
    val authState: StateFlow<TdApi.AuthorizationState?> = _authState

    private val _updates = MutableSharedFlow<TdApi.Object>(extraBufferCapacity = 512)
    val updates: SharedFlow<TdApi.Object> = _updates

    private val _errors = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val errors: SharedFlow<String> = _errors

    @Volatile private var client: Client? = null
    @Volatile private var keyId: Int = 0
    @Volatile private var keyHash: String = ""

    fun start(apiId: Int, apiHash: String) {
        keyId = apiId
        keyHash = apiHash
        if (client != null) {
            // Keys changed while TDLib still waits for parameters — send them again.
            if (_authState.value is TdApi.AuthorizationStateWaitTdlibParameters) sendParameters()
            return
        }
        try {
            Client.execute(TdApi.SetLogVerbosityLevel(1))
        } catch (_: Throwable) {
        }
        client = Client.create({ onUpdate(it) }, null, null)
    }

    suspend fun <T : TdApi.Object> send(function: TdApi.Function<T>): T =
        suspendCancellableCoroutine { cont ->
            val c = client
            if (c == null) {
                cont.resumeWithException(IllegalStateException("Telegram ещё не запущен"))
                return@suspendCancellableCoroutine
            }
            c.send(function) { result ->
                if (!cont.isActive) return@send
                if (result is TdApi.Error) {
                    cont.resumeWithException(TdException(result.code, result.message))
                } else {
                    @Suppress("UNCHECKED_CAST")
                    cont.resume(result as T)
                }
            }
        }

    /** Fire-and-forget request (errors are ignored). */
    fun sendAsync(function: TdApi.Function<*>) {
        client?.send(function) { }
    }

    /** Blocking request for background threads (used by the audio data source). */
    fun <T : TdApi.Object> sendBlocking(function: TdApi.Function<T>, timeoutMs: Long = 15_000): T {
        val c = client ?: throw IllegalStateException("Telegram ещё не запущен")
        val latch = CountDownLatch(1)
        var result: TdApi.Object? = null
        c.send(function) {
            result = it
            latch.countDown()
        }
        if (!latch.await(timeoutMs, TimeUnit.MILLISECONDS)) throw IllegalStateException("Telegram не ответил")
        val r = result
        if (r is TdApi.Error) throw TdException(r.code, r.message)
        @Suppress("UNCHECKED_CAST")
        return r as T
    }

    // ---------- live file states (for streaming while downloading) ----------

    private val fileStates = ConcurrentHashMap<Int, TdApi.File>()
    private val fileLock = ReentrantLock()
    private val fileChanged = fileLock.newCondition()

    fun fileState(fileId: Int): TdApi.File? = fileStates[fileId]

    fun rememberFile(file: TdApi.File) {
        fileStates[file.id] = file
        fileLock.withLock { fileChanged.signalAll() }
    }

    /** Blocks the current (background) thread until the file changes or the timeout passes. */
    fun awaitFileChange(timeoutMs: Long) {
        fileLock.withLock { fileChanged.await(timeoutMs, TimeUnit.MILLISECONDS) }
    }

    private fun onUpdate(obj: TdApi.Object) {
        when (obj) {
            is TdApi.UpdateAuthorizationState -> handleAuthState(obj.authorizationState)
            is TdApi.UpdateFile -> rememberFile(obj.file)
        }
        _updates.tryEmit(obj)
    }

    private fun handleAuthState(state: TdApi.AuthorizationState) {
        _authState.value = state
        when (state) {
            is TdApi.AuthorizationStateWaitTdlibParameters -> sendParameters()
            is TdApi.AuthorizationStateClosed -> {
                // After log out TDLib closes itself; start a fresh instance so the user can log in again.
                client = null
                if (keyId != 0) start(keyId, keyHash)
            }
            else -> Unit
        }
    }

    private fun sendParameters() {
        val params = TdApi.SetTdlibParameters().apply {
            useTestDc = false
            databaseDirectory = File(context.filesDir, "tdlib").absolutePath
            filesDirectory = File(context.filesDir, "tdlib_files").absolutePath
            databaseEncryptionKey = ByteArray(0)
            useFileDatabase = true
            useChatInfoDatabase = true
            useMessageDatabase = true
            useSecretChats = false
            apiId = keyId
            apiHash = keyHash
            systemLanguageCode = Locale.getDefault().language.ifBlank { "en" }
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}"
            systemVersion = "Android ${Build.VERSION.RELEASE}"
            applicationVersion = "Music Collision ${BuildConfig.VERSION_NAME}"
        }
        client?.send(params) { result ->
            if (result is TdApi.Error) _errors.tryEmit(humanize(result.message))
        }
    }

    companion object {
        /** Turns TDLib error codes into readable Russian messages. */
        fun humanize(message: String?): String {
            val m = message ?: return "Неизвестная ошибка"
            return when {
                "API_ID" in m -> "Неверный api_id или api_hash"
                "PHONE_NUMBER_INVALID" in m -> "Неверный номер телефона"
                "PHONE_NUMBER_BANNED" in m -> "Этот номер заблокирован в Telegram"
                "PHONE_CODE_INVALID" in m -> "Неверный код"
                "PHONE_CODE_EXPIRED" in m -> "Код устарел, запроси новый"
                "PASSWORD_HASH_INVALID" in m -> "Неверный пароль"
                "USERNAME_NOT_OCCUPIED" in m || "USERNAME_INVALID" in m -> "Бот с таким username не найден"
                "FLOOD_WAIT" in m || "Too Many Requests" in m -> "Слишком много запросов, подожди немного"
                else -> m
            }
        }
    }
}
