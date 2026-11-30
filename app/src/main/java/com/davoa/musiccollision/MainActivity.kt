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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.davoa.musiccollision.ui.components.woodPlanks
import com.davoa.musiccollision.ui.screens.CodeScreen
import com.davoa.musiccollision.ui.screens.KeysScreen
import com.davoa.musiccollision.ui.screens.LibraryScreen
import com.davoa.musiccollision.ui.screens.LoadingScreen
import com.davoa.musiccollision.ui.screens.MessageScreen
import com.davoa.musiccollision.ui.screens.PasswordScreen
import com.davoa.musiccollision.ui.screens.PhoneScreen
import com.davoa.musiccollision.ui.theme.Saloon
import com.davoa.musiccollision.ui.theme.SaloonTheme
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
            SaloonTheme {
                Box(Modifier.fillMaxSize().woodPlanks().systemBarsPadding()) {
                    AppRoot(vm)
                    ErrorBanner(vm)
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
    val botUsername by vm.botUsername.collectAsStateWithLifecycle()
    val tracks by vm.tracks.collectAsStateWithLifecycle()
    val covers by vm.covers.collectAsStateWithLifecycle()
    val loading by vm.loadingLibrary.collectAsStateWithLifecycle()
    val downloadingKey by vm.downloadingKey.collectAsStateWithLifecycle()
    val playback by vm.playback.collectAsStateWithLifecycle()

    LibraryScreen(
        botUsername = botUsername,
        onBotUsernameChange = vm::setBotUsername,
        onLoad = vm::loadLibrary,
        loading = loading,
        tracks = tracks,
        covers = covers,
        downloadingKey = downloadingKey,
        playback = playback,
        onPlay = vm::play,
        onToggle = vm::togglePlay,
        onNext = vm::next,
        onPrevious = vm::previous,
        onSeek = vm::seekTo,
        onLogOut = vm::logOut,
    )
}

@Composable
private fun ErrorBanner(vm: MainViewModel) {
    val error by vm.error.collectAsStateWithLifecycle()
    val message = error ?: return
    LaunchedEffect(message) {
        delay(5000)
        vm.clearError()
    }
    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.TopCenter) {
        Snackbar(
            containerColor = Saloon.Burgundy,
            contentColor = Saloon.Cream,
            action = { TextButton(onClick = vm::clearError) { Text("OK", color = Saloon.Brass) } },
        ) {
            Text(message)
        }
    }
}
