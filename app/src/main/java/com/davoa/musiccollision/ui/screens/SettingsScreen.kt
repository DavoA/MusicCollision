package com.davoa.musiccollision.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import com.davoa.musiccollision.AccountUi
import com.davoa.musiccollision.YandexUi
import com.davoa.musiccollision.ui.theme.BadgeFont
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.davoa.musiccollision.BuildConfig
import com.davoa.musiccollision.ui.components.ButtonStyle
import com.davoa.musiccollision.ui.components.JukeButton
import com.davoa.musiccollision.ui.components.JukeField
import com.davoa.musiccollision.ui.components.NeonHeading
import com.davoa.musiccollision.ui.components.NeonSign
import com.davoa.musiccollision.ui.components.chromeFrame
import com.davoa.musiccollision.ui.components.glow
import com.davoa.musiccollision.ui.theme.Juke

@Composable
fun SettingsScreen(
    theme: com.davoa.musiccollision.AppTheme,
    onTheme: (com.davoa.musiccollision.AppTheme) -> Unit,
    botUsername: String,
    onBotUsernameChange: (String) -> Unit,
    onReload: () -> Unit,
    loading: Boolean,
    account: AccountUi?,
    cacheSize: Long?,
    busy: Boolean,
    onRefreshCache: () -> Unit,
    onClearCache: () -> Unit,
    onResetKeys: () -> Unit,
    onLogOut: () -> Unit,
    yandex: YandexUi,
    onYandexLogin: () -> Unit,
    onYandexCancel: () -> Unit,
    onYandexReload: () -> Unit,
    onYandexLogout: () -> Unit,
    sound: @Composable () -> Unit = {},
    backup: @Composable () -> Unit = {},
) {
    LaunchedEffect(Unit) { onRefreshCache() }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        NeonSign(Modifier.padding(top = 10.dp), fontSize = 24.sp, subtitle = null)
        NeonHeading("Настройки", color = Juke.NeonCyan, size = 30.sp)

        JukeCard("Оформление") {
            com.davoa.musiccollision.ui.modern.ThemePicker(theme, onTheme, modern = false)
        }

        JukeCard("Звук") { sound() }

        JukeCard("Бот с музыкой") {
            Hint("Username бота, у которого ты брал музыку в личке")
            JukeField(
                value = botUsername,
                onValueChange = onBotUsernameChange,
                label = "Username",
                placeholder = "@music_bot",
                leading = "@",
                modifier = Modifier.fillMaxWidth(),
            )
            JukeButton("Обновить пластинки", onReload, loading = loading)
        }

        JukeCard("Яндекс Музыка") {
            YandexSection(yandex, onYandexLogin, onYandexCancel, onYandexReload, onYandexLogout)
        }

        JukeCard("Резервная копия") { backup() }

        JukeCard("Аккаунт Telegram") {
            Value(account?.name?.ifBlank { null } ?: "—")
            if (!account?.phone.isNullOrBlank()) Hint(account!!.phone)
            JukeButton("Выйти из Telegram", onLogOut, loading = busy, style = ButtonStyle.CHROME)
        }

        JukeCard("Скачанная музыка") {
            Value(cacheSize?.let { formatBytes(it) } ?: "считаем…")
            Hint("Треки, которые уже слушал, хранятся на телефоне и играют без интернета")
            JukeButton("Очистить", onClearCache, loading = busy, style = ButtonStyle.CHROME)
        }

        JukeCard("Ключи my.telegram.org") {
            Hint("api_id и api_hash хранятся только на этом телефоне")
            JukeButton("Изменить ключи", onResetKeys, style = ButtonStyle.CHROME)
        }

        Text(
            "Music Collision ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall,
            color = Juke.InkSoft,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun JukeCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(12.dp))
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Juke.NightRaised, Juke.NightPanel)), RoundedCornerShape(12.dp))
            .chromeFrame(12.dp)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge.copy(shadow = glow(Juke.NeonAmber, 16f)), color = Juke.NeonAmber)
        content()
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = Juke.Mist)
}

@Composable
private fun Value(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = Juke.Cream)
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1L shl 30 -> "%.1f ГБ".format(bytes / (1L shl 30).toDouble())
    bytes >= 1L shl 20 -> "%.0f МБ".format(bytes / (1L shl 20).toDouble())
    bytes >= 1L shl 10 -> "%.0f КБ".format(bytes / (1L shl 10).toDouble())
    else -> "$bytes Б"
}

@Composable
private fun YandexSection(
    state: YandexUi,
    onLogin: () -> Unit,
    onCancel: () -> Unit,
    onReload: () -> Unit,
    onLogout: () -> Unit,
) {
    val uri = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    when {
        state.userCode != null -> {
            Hint("1. Скопируй код  2. Открой страницу и войди в Яндекс  3. Введи код — приложение подхватит вход само")
            Text(
                state.userCode,
                style = MaterialTheme.typography.displaySmall.copy(fontFamily = BadgeFont, letterSpacing = 6.sp),
                color = Juke.NeonAmber,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            JukeButton("Скопировать код", { clipboard.setText(AnnotatedString(state.userCode)) }, style = ButtonStyle.CHROME)
            JukeButton("Открыть ya.ru/device", {
                clipboard.setText(AnnotatedString(state.userCode))
                uri.openUri(state.verificationUrl ?: "https://ya.ru/device")
            })
            JukeButton("Отмена", onCancel, style = ButtonStyle.CHROME)
        }
        state.connected -> {
            Value(if (state.loading) "Загружаем «Мне нравится»…" else "Подключено · треков: ${state.trackCount}")
            Hint("На полке показываются треки из «Мне нравится»")
            JukeButton("Обновить", onReload, loading = state.loading)
            JukeButton("Выйти из Яндекса", onLogout, style = ButtonStyle.CHROME)
        }
        else -> {
            Hint("Войди, чтобы добавить на полку треки из «Мне нравится». Нужна подписка Плюс.")
            JukeButton("Войти через Яндекс", onLogin, loading = state.loading)
        }
    }
}
