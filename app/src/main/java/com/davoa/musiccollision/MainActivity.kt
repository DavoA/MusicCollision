package com.davoa.musiccollision

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.davoa.musiccollision.ui.components.BubbleTubes
import com.davoa.musiccollision.ui.modern.ModernNowPlaying
import com.davoa.musiccollision.ui.modern.ModernScaffold
import com.davoa.musiccollision.ui.modern.ModernSettings
import com.davoa.musiccollision.ui.modern.ModernShelf
import com.davoa.musiccollision.ui.theme.Modern
import com.davoa.musiccollision.ui.theme.ModernTheme
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import com.davoa.musiccollision.ui.components.NeonToast
import com.davoa.musiccollision.ui.components.jukeBackground
import com.davoa.musiccollision.ui.screens.CodeScreen
import com.davoa.musiccollision.ui.screens.KeysScreen
import com.davoa.musiccollision.ui.screens.MainScaffold
import com.davoa.musiccollision.ui.screens.NowPlayingScreen
import com.davoa.musiccollision.ui.screens.SettingsScreen
import com.davoa.musiccollision.ui.screens.ShelfScreen
import com.davoa.musiccollision.ui.screens.Tab
import com.davoa.musiccollision.ui.screens.LoadingScreen
import com.davoa.musiccollision.ui.screens.MessageScreen
import com.davoa.musiccollision.ui.screens.PasswordScreen
import com.davoa.musiccollision.ui.screens.PhoneScreen
import com.davoa.musiccollision.ui.theme.Juke
import com.davoa.musiccollision.ui.theme.JukeTheme
import kotlinx.coroutines.delay
import org.drinkless.tdlib.TdApi

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            val theme by vm.theme.collectAsStateWithLifecycle()
            Crossfade(theme, animationSpec = tween(500), label = "theme") { t ->
                if (t == AppTheme.MODERN) {
                    ModernTheme {
                        Box(Modifier.fillMaxSize().background(Modern.Bg)) {
                            Box(Modifier.fillMaxSize().systemBarsPadding()) {
                                AppRoot(vm)
                                ErrorBanner(vm)
                            }
                        }
                    }
                } else {
                    JukeTheme {
                        Box(Modifier.fillMaxSize()) {
                            Box(Modifier.fillMaxSize().jukeBackground()) {
                                BubbleTubes()
                            }
                            Box(Modifier.fillMaxSize().systemBarsPadding()) {
                                AppRoot(vm)
                                ErrorBanner(vm)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRoot(vm: MainViewModel) {
    val hasKeys by vm.hasKeys.collectAsStateWithLifecycle()
    val auth by vm.authState.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    if (!hasKeys) {
        KeysScreen(busy = busy, onSave = vm::saveKeys)
        return
    }

    when (val state = auth) {
        is TdApi.AuthorizationStateWaitPhoneNumber ->
            PhoneScreen(busy = busy, onSubmit = vm::submitPhone, onResetKeys = vm::resetKeys)
        is TdApi.AuthorizationStateWaitCode ->
            CodeScreen(busy = busy, onSubmit = vm::submitCode)
        is TdApi.AuthorizationStateWaitPassword ->
            PasswordScreen(hint = state.passwordHint.orEmpty(), busy = busy, onSubmit = vm::submitPassword)
        is TdApi.AuthorizationStateWaitOtherDeviceConfirmation ->
            MessageScreen("ПОДТВЕРДИ", "Подтверди вход на другом устройстве, где открыт Telegram.")
        is TdApi.AuthorizationStateWaitRegistration ->
            MessageScreen("НЕТ АККАУНТА", "На этот номер не зарегистрирован Telegram. Сначала зарегистрируйся в официальном приложении.")
        is TdApi.AuthorizationStateWaitEmailAddress, is TdApi.AuthorizationStateWaitEmailCode ->
            MessageScreen("ПОЧТА", "Telegram требует вход через почту. Войди один раз в официальном приложении и попробуй снова.")
        is TdApi.AuthorizationStateReady -> LibraryRoute(vm)
        else -> LoadingScreen()
    }
}

@Composable
private fun LibraryRoute(vm: MainViewModel) {
    var tab by rememberSaveable { mutableStateOf(Tab.SHELF) }
    val botUsername by vm.botUsername.collectAsStateWithLifecycle()
    val allTracks by vm.tracks.collectAsStateWithLifecycle()
    val visible by vm.visibleTracks.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val covers by vm.covers.collectAsStateWithLifecycle()
    val loading by vm.loadingLibrary.collectAsStateWithLifecycle()
    val playback by vm.playback.collectAsStateWithLifecycle()
    val account by vm.account.collectAsStateWithLifecycle()
    val cacheSize by vm.cacheSize.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val sourceFilter by vm.sourceFilter.collectAsStateWithLifecycle()
    val yandex by vm.yandexUi.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val sleepTimer by vm.sleepTimer.collectAsStateWithLifecycle()
    val currentCover = playback.track?.let { covers[it.key] }
    val theme by vm.theme.collectAsStateWithLifecycle()

    if (theme == AppTheme.MODERN) {
        ModernScaffold(
            tab = tab,
            onTab = { tab = it },
            playback = playback,
            coverPath = currentCover,
            onToggle = vm::togglePlay,
            onNext = vm::next,
        ) { current ->
            when (current) {
                Tab.SHELF -> ModernShelf(
                    tracks = visible,
                    totalCount = allTracks.size,
                    query = query,
                    onQueryChange = vm::setQuery,
                    loading = loading || yandex.loading,
                    hasSource = botUsername.isNotBlank() || yandex.connected,
                    covers = covers,
                    playback = playback,
                    onPlay = vm::play,
                    onOpenSettings = { tab = Tab.SETTINGS },
                    sourceFilter = sourceFilter,
                    onSourceFilter = vm::setSourceFilter,
                    hasYandex = yandex.connected,
                    favorites = favorites,
                    onToggleFavorite = vm::toggleFavorite,
                    onPlayNext = vm::playNext,
                    onAddToQueue = vm::addToQueue,
                    onRefresh = vm::refreshAll,
                )
                Tab.NOW -> ModernNowPlaying(
                    playback = playback,
                    coverPath = currentCover,
                    covers = covers,
                    onClose = { tab = Tab.SHELF },
                    onToggle = vm::togglePlay,
                    onNext = vm::next,
                    onPrevious = vm::previous,
                    onSeek = vm::seekTo,
                    onShuffle = vm::toggleShuffle,
                    onRepeat = vm::cycleRepeat,
                    onQueueItem = vm::playQueueEntry,
                    onQueueRemove = vm::removeFromQueue,
                    isFavorite = playback.track?.let { it.key in favorites } == true,
                    onToggleFavorite = { playback.track?.let(vm::toggleFavorite) },
                    onSkipBy = vm::skipBy,
                    speed = playback.speed,
                    onSpeed = vm::setSpeed,
                    sleepTimer = sleepTimer,
                    onSleepTimer = vm::setSleepTimer,
                )
                Tab.SETTINGS -> ModernSettings(
                    theme = theme,
                    onTheme = vm::setTheme,
                    botUsername = botUsername,
                    onBotUsernameChange = vm::setBotUsername,
                    onReload = { vm.loadLibrary(); tab = Tab.SHELF },
                    loading = loading,
                    account = account,
                    cacheSize = cacheSize,
                    busy = busy,
                    onRefreshCache = vm::refreshCacheSize,
                    onClearCache = vm::clearCache,
                    onResetKeys = vm::resetKeys,
                    onLogOut = vm::logOut,
                    yandex = yandex,
                    onYandexLogin = vm::startYandexLogin,
                    onYandexCancel = vm::cancelYandexLogin,
                    onYandexReload = vm::loadYandex,
                    onYandexLogout = vm::yandexLogout,
                )
            }
        }
        return
    }

    MainScaffold(
        tab = tab,
        onTab = { tab = it },
        playback = playback,
        coverPath = currentCover,
        onToggle = vm::togglePlay,
        onNext = vm::next,
    ) { current ->
        when (current) {
            Tab.SHELF -> ShelfScreen(
                tracks = visible,
                totalCount = allTracks.size,
                query = query,
                onQueryChange = vm::setQuery,
                loading = loading || yandex.loading,
                hasBot = botUsername.isNotBlank(),
                covers = covers,
                playback = playback,
                onPlay = vm::play,
                onOpenSettings = { tab = Tab.SETTINGS },
                sourceFilter = sourceFilter,
                onSourceFilter = vm::setSourceFilter,
                hasYandex = yandex.connected,
                favorites = favorites,
                onToggleFavorite = vm::toggleFavorite,
                onPlayNext = vm::playNext,
                onAddToQueue = vm::addToQueue,
                onOpenPlayer = { tab = Tab.NOW },
                onRefresh = vm::refreshAll,
            )
            Tab.NOW -> NowPlayingScreen(
                playback = playback,
                coverPath = currentCover,
                onClose = { tab = Tab.SHELF },
                onToggle = vm::togglePlay,
                onNext = vm::next,
                onPrevious = vm::previous,
                onSeek = vm::seekTo,
                onShuffle = vm::toggleShuffle,
                onRepeat = vm::cycleRepeat,
                onQueueItem = vm::playQueueEntry,
                onQueueRemove = vm::removeFromQueue,
                covers = covers,
                isFavorite = playback.track?.let { it.key in favorites } == true,
                onToggleFavorite = { playback.track?.let(vm::toggleFavorite) },
                onSkipBy = vm::skipBy,
                speed = playback.speed,
                onSpeed = vm::setSpeed,
                sleepTimer = sleepTimer,
                onSleepTimer = vm::setSleepTimer,
            )
            Tab.SETTINGS -> SettingsScreen(
                theme = theme,
                onTheme = vm::setTheme,
                botUsername = botUsername,
                onBotUsernameChange = vm::setBotUsername,
                onReload = { vm.loadLibrary(); tab = Tab.SHELF },
                loading = loading,
                account = account,
                cacheSize = cacheSize,
                busy = busy,
                onRefreshCache = vm::refreshCacheSize,
                onClearCache = vm::clearCache,
                onResetKeys = vm::resetKeys,
                onLogOut = vm::logOut,
                yandex = yandex,
                onYandexLogin = vm::startYandexLogin,
                onYandexCancel = vm::cancelYandexLogin,
                onYandexReload = vm::loadYandex,
                onYandexLogout = vm::yandexLogout,
            )
        }
    }
}

@Composable
private fun ErrorBanner(vm: MainViewModel) {
    val error by vm.error.collectAsStateWithLifecycle()
    LaunchedEffect(error) {
        if (error != null) {
            delay(4000)
            vm.clearError()
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        NeonToast(error, onDismiss = vm::clearError)
    }
}
