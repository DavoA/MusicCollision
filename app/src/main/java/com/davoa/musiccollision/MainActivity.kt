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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.davoa.musiccollision.ui.components.BubbleTubes
import com.davoa.musiccollision.ui.components.NeonHeading
import com.davoa.musiccollision.ui.components.NeonSign
import com.davoa.musiccollision.ui.components.glow
import com.davoa.musiccollision.ui.features.EqualizerSheet
import com.davoa.musiccollision.ui.features.SearchScreen
import com.davoa.musiccollision.ui.features.ArtistOverlay
import com.davoa.musiccollision.ui.features.BackupSection
import com.davoa.musiccollision.ui.features.FeatureStyle
import com.davoa.musiccollision.ui.features.LyricsSheet
import com.davoa.musiccollision.ui.features.SoundSettings
import com.davoa.musiccollision.ui.features.StatsScreen
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.sp
import com.davoa.musiccollision.ui.modern.ModernNowPlaying
import com.davoa.musiccollision.ui.modern.ModernScaffold
import com.davoa.musiccollision.ui.modern.ModernSettings
import com.davoa.musiccollision.ui.modern.ModernShelf
import com.davoa.musiccollision.ui.theme.Modern
import com.davoa.musiccollision.ui.theme.ModernTheme
import com.davoa.musiccollision.ui.theme.Skins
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
            CrashReportDialog()
            val theme by vm.theme.collectAsStateWithLifecycle()
            val view = androidx.compose.ui.platform.LocalView.current
            androidx.compose.runtime.SideEffect {
                androidx.core.view.WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = theme == AppTheme.LIGHT
                androidx.core.view.WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = theme == AppTheme.LIGHT
            }
            Crossfade(theme, animationSpec = tween(500), label = "theme") { t ->
                if (t != AppTheme.JUKEBOX) {
                    Modern.skin = when (t) {
                        AppTheme.CYBER -> Skins.Cyber
                        AppTheme.CASSETTE -> Skins.Cassette
                        AppTheme.LIGHT -> Skins.Light
                        else -> Skins.Modern
                    }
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
    val eq by vm.eq.collectAsStateWithLifecycle()
    val spectrum by vm.spectrum.collectAsStateWithLifecycle()
    val visualizerOn by vm.visualizerOn.collectAsStateWithLifecycle()
    val crossfade by vm.crossfade.collectAsStateWithLifecycle()
    val lyrics by vm.lyrics.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    val statsPeriod by vm.statsPeriod.collectAsStateWithLifecycle()
    var showLyrics by rememberSaveable { mutableStateOf(false) }
    var showEq by rememberSaveable { mutableStateOf(false) }
    val modern = theme != AppTheme.JUKEBOX
    val fStyle = if (modern) modernFeatureStyle() else jukeFeatureStyle()
    val liveSpectrum = if (visualizerOn) spectrum else null

    // Lyrics follow the current track while open
    LaunchedEffect(playback.track?.key, showLyrics) { if (showLyrics) vm.requestLyrics() }
    if (showLyrics) {
        LyricsSheet(lyrics, playback.positionMs, fStyle, onRequest = vm::requestLyrics, onSeek = { vm.seekToMs(it) }, onDismiss = { showLyrics = false })
    }
    if (showEq) {
        EqualizerSheet(eq, fStyle, onDismiss = { showEq = false }, onEnabled = vm::setEqEnabled, onPreset = vm::setEqPreset, onBand = vm::setEqBand, onBass = vm::setBass)
    }
    val sfx by vm.sfx.collectAsStateWithLifecycle()
    val tape by vm.tapeEffect.collectAsStateWithLifecycle()
    val cassetteNotif by vm.cassetteNotification.collectAsStateWithLifecycle()
    val waveActive by vm.waveActive.collectAsStateWithLifecycle()
    val waveLoading by vm.waveLoading.collectAsStateWithLifecycle()
    val side by vm.side.collectAsStateWithLifecycle()
    val likedKeys by vm.likedKeys.collectAsStateWithLifecycle()
    val searchState by vm.search.collectAsStateWithLifecycle()
    val artistState by vm.artist.collectAsStateWithLifecycle()
    val sort by vm.sort.collectAsStateWithLifecycle()
    val downloaded by vm.downloaded.collectAsStateWithLifecycle()
    val openArtist: (com.davoa.musiccollision.data.Track) -> Unit = { t -> vm.openArtist(t.performer, t.artistId) }
    val artistOverlay: @Composable () -> Unit = {
        ArtistOverlay(
            state = artistState, style = fStyle, covers = covers, playback = playback, favorites = favorites, likedKeys = likedKeys,
            onClose = vm::closeArtist, onPlay = vm::playList, onAlbum = vm::openAlbum, onCloseAlbum = vm::closeAlbum,
            onFavorite = vm::toggleFavorite, onLike = vm::toggleYandexLike,
        )
    }
    val searchScreen: @Composable (@Composable () -> Unit) -> Unit = { header ->
        SearchScreen(
            state = searchState, style = fStyle, covers = covers, playback = playback,
            favorites = favorites, likedKeys = likedKeys, hasYandex = yandex.connected,
            onQuery = vm::setSearchQuery, onSubmit = { vm.runSearch() }, onSource = vm::setSearchSource, onBot = vm::setSearchBot,
            onPlay = vm::playHit, onSave = vm::saveHitToBot,
            onToggleFavorite = { vm.toggleFavorite(it.track) }, onToggleLike = { vm.toggleYandexLike(it.track) },
            header = header,
        )
    }
    val currentLiked = playback.track?.let { it.key in likedKeys } == true
    val sound: @Composable () -> Unit = {
        SoundSettings(
            crossfade, vm::setCrossfade, visualizerOn, vm::setVisualizer, { showEq = true }, fStyle,
            sfx = sfx, onSfx = vm::setSfx, tape = tape, onTape = vm::setTapeEffect,
            cassetteNotif = cassetteNotif, onCassetteNotif = vm::setCassetteNotification,
        )
    }
    val backup: @Composable () -> Unit = { BackupSection(fStyle, vm::exportBackup, vm::importBackup) }

    if (theme != AppTheme.JUKEBOX) {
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
                    onWave = vm::startWave,
                    waveActive = waveActive,
                    waveLoading = waveLoading,
                    likedKeys = likedKeys,
                    onToggleLike = vm::toggleYandexLike,
                    sort = sort,
                    downloaded = downloaded,
                    onSort = vm::setSort,
                    onArtist = openArtist,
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
                    onLyrics = { showLyrics = true },
                    onEqualizer = { showEq = true },
                    spectrum = liveSpectrum,
                    isLiked = currentLiked,
                    onToggleLike = { playback.track?.let(vm::toggleYandexLike) },
                    onArtist = openArtist,
                    side = side,
                    onFlip = vm::flipCassette,
                )
                Tab.SEARCH -> searchScreen {
                    Text("Поиск", style = MaterialTheme.typography.displaySmall, color = Modern.Text, modifier = Modifier.padding(top = 20.dp))
                }
                Tab.STATS -> StatsScreen(stats, statsPeriod, vm::loadStats, vm::clearHistory, fStyle) {
                    Text("Итоги", style = MaterialTheme.typography.displaySmall, color = Modern.Text, modifier = Modifier.padding(top = 20.dp))
                }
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
                    sound = sound,
                    backup = backup,
                )
            }
        }
        artistOverlay()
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
                onWave = vm::startWave,
                waveActive = waveActive,
                waveLoading = waveLoading,
                likedKeys = likedKeys,
                onToggleLike = vm::toggleYandexLike,
                sort = sort,
                downloaded = downloaded,
                onSort = vm::setSort,
                onArtist = openArtist,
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
                onLyrics = { showLyrics = true },
                onEqualizer = { showEq = true },
                spectrum = liveSpectrum,
                isLiked = currentLiked,
                onToggleLike = { playback.track?.let(vm::toggleYandexLike) },
                onArtist = openArtist,
            )
            Tab.SEARCH -> searchScreen {
                NeonSign(Modifier.padding(top = 10.dp), fontSize = 24.sp, subtitle = null)
                NeonHeading("Поиск", color = Juke.NeonCyan, size = 30.sp)
            }
            Tab.STATS -> StatsScreen(stats, statsPeriod, vm::loadStats, vm::clearHistory, fStyle) {
                NeonSign(Modifier.padding(top = 10.dp), fontSize = 24.sp, subtitle = null)
                NeonHeading("Итоги", color = Juke.NeonCyan, size = 30.sp)
            }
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
                sound = sound,
                backup = backup,
            )
        }
    }
    artistOverlay()
}

@Composable
private fun jukeFeatureStyle() = FeatureStyle(
    sheet = Juke.NightPanel,
    card = Juke.NightRaised,
    text = Juke.Cream,
    textDim = Juke.Mist,
    accent = Juke.NeonAmber,
    accent2 = Juke.NeonPink,
    onAccent = Juke.Night,
    title = MaterialTheme.typography.headlineSmall.copy(shadow = glow(Juke.NeonAmber, 16f)),
    glow = true,
)

@Composable
private fun modernFeatureStyle() = FeatureStyle(
    sheet = Modern.Surface,
    card = Modern.SurfaceHigh,
    text = Modern.Text,
    textDim = Modern.TextDim,
    accent = Modern.Accent,
    accent2 = Modern.Accent2,
    onAccent = Modern.OnAccent,
    title = MaterialTheme.typography.headlineSmall,
)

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


/** Shows what made the app close last time, with a button to copy it. */
@androidx.compose.runtime.Composable
private fun CrashReportDialog() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var text by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(com.davoa.musiccollision.data.CrashLog.read(ctx)) }
    val report = text ?: return
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val close = { com.davoa.musiccollision.data.CrashLog.clear(ctx); text = null }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = close,
        title = { androidx.compose.material3.Text("Приложение закрылось с ошибкой") },
        text = {
            androidx.compose.foundation.layout.Column {
                androidx.compose.material3.Text("Скопируй текст ниже и пришли его в чат — так проще найти причину.")
                androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(8.dp))
                androidx.compose.foundation.layout.Box(
                    androidx.compose.ui.Modifier.heightIn(max = 320.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()),
                ) {
                    androidx.compose.material3.Text(
                        report,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        fontSize = 10.sp,
                    )
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = {
                clipboard.setText(androidx.compose.ui.text.AnnotatedString(report))
                android.widget.Toast.makeText(ctx, "Скопировано", android.widget.Toast.LENGTH_SHORT).show()
                close()
            }) { androidx.compose.material3.Text("Скопировать") }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = close) { androidx.compose.material3.Text("Закрыть") } },
    )
}
