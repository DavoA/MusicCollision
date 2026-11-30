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
import com.davoa.musiccollision.ui.theme.TypewriterFont
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.davoa.musiccollision.BuildConfig
import com.davoa.musiccollision.ui.components.BrassButton
import com.davoa.musiccollision.ui.components.SaloonField
import com.davoa.musiccollision.ui.components.SaloonHeader
import com.davoa.musiccollision.ui.components.SectionTitle
import com.davoa.musiccollision.ui.components.brassFrame
import com.davoa.musiccollision.ui.theme.Saloon

@Composable
fun SettingsScreen(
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
) {
    LaunchedEffect(Unit) { onRefreshCache() }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SaloonHeader(Modifier.padding(top = 14.dp))
        SectionTitle("Настройки")

        SaloonCard("Бот с музыкой") {
            Hint("Username бота, у которого ты брал музыку в личке")
            SaloonField(
                value = botUsername,
                onValueChange = onBotUsernameChange,
                label = "Username",
                placeholder = "@music_bot",
                leading = "@",
                modifier = Modifier.fillMaxWidth(),
            )
            BrassButton("Обновить полку", onReload, loading = loading)
        }

        SaloonCard("Яндекс Музыка") {
            YandexSection(yandex, onYandexLogin, onYandexCancel, onYandexReload, onYandexLogout)
        }

        SaloonCard("Аккаунт Telegram") {
            Value(account?.name?.ifBlank { null } ?: "—")
            if (!account?.phone.isNullOrBlank()) Hint(account!!.phone)
            BrassButton("Выйти из Telegram", onLogOut, loading = busy, container = Saloon.WoodLight)
        }

        SaloonCard("Скачанная музыка") {
            Value(cacheSize?.let { formatBytes(it) } ?: "считаем…")
            Hint("Треки, которые уже слушал, хранятся на телефоне и играют без интернета")
            BrassButton("Очистить", onClearCache, loading = busy, container = Saloon.WoodLight)
        }

        SaloonCard("Ключи my.telegram.org") {
            Hint("api_id и api_hash хранятся только на этом телефоне")
            BrassButton("Изменить ключи", onResetKeys, container = Saloon.WoodLight)
        }

        Text(
            "Music Collision ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall,
            color = Saloon.InkSoft,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SaloonCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(12.dp))
            .background(Saloon.WoodDarkest.copy(alpha = 0.82f), RoundedCornerShape(12.dp))
            .brassFrame(corner = 30f)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title.uppercase(), style = MaterialTheme.typography.titleLarge, color = Saloon.Brass)
        content()
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = Saloon.ParchmentDark)
}

@Composable
private fun Value(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = Saloon.Cream)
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
                style = MaterialTheme.typography.displaySmall.copy(fontFamily = TypewriterFont, letterSpacing = 6.sp),
                color = Saloon.Brass,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            BrassButton("Скопировать код", { clipboard.setText(AnnotatedString(state.userCode)) }, container = Saloon.WoodLight)
            BrassButton("Открыть ya.ru/device", {
                clipboard.setText(AnnotatedString(state.userCode))
                uri.openUri(state.verificationUrl ?: "https://ya.ru/device")
            })
            BrassButton("Отмена", onCancel, container = Saloon.WoodLight)
        }
        state.connected -> {
            Value(if (state.loading) "Загружаем «Мне нравится»…" else "Подключено · треков: ${state.trackCount}")
            Hint("На полке показываются треки из «Мне нравится»")
            BrassButton("Обновить", onReload, loading = state.loading)
            BrassButton("Выйти из Яндекса", onLogout, container = Saloon.WoodLight)
        }
        else -> {
            Hint("Войди, чтобы добавить на полку треки из «Мне нравится». Нужна подписка Плюс.")
            BrassButton("Войти через Яндекс", onLogin, loading = state.loading)
        }
    }
}
