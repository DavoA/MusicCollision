package com.davoa.musiccollision.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.davoa.musiccollision.ui.components.ButtonStyle
import com.davoa.musiccollision.ui.components.CenteredTitle
import com.davoa.musiccollision.ui.components.ChromePanel
import com.davoa.musiccollision.ui.components.Hint
import com.davoa.musiccollision.ui.components.JukeButton
import com.davoa.musiccollision.ui.components.JukeField
import com.davoa.musiccollision.ui.components.NeonSign
import com.davoa.musiccollision.ui.components.VinylRecord
import com.davoa.musiccollision.ui.theme.Juke

@Composable
private fun AuthLayout(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        NeonSign()
        VinylRecord(size = 150.dp, spinning = true)
        content()
    }
}

@Composable
fun KeysScreen(busy: Boolean, onSave: (String, String) -> Unit) {
    var apiId by rememberSaveable { mutableStateOf("") }
    var apiHash by rememberSaveable { mutableStateOf("") }
    AuthLayout {
        ChromePanel {
            CenteredTitle("Ключи")
            Hint("Введи api_id и api_hash с my.telegram.org. Они хранятся только на этом телефоне.", center = true)
            JukeField(apiId, { apiId = it }, "api_id", keyboardType = KeyboardType.Number)
            JukeField(apiHash, { apiHash = it }, "api_hash")
            JukeButton("Сохранить", { onSave(apiId, apiHash) }, loading = busy)
        }
    }
}

@Composable
fun PhoneScreen(busy: Boolean, onSubmit: (String) -> Unit, onResetKeys: () -> Unit) {
    var phone by rememberSaveable { mutableStateOf("+") }
    AuthLayout {
        ChromePanel {
            CenteredTitle("Вход в Telegram")
            Hint("Номер телефона твоего аккаунта", center = true)
            JukeField(phone, { phone = it }, "Телефон", keyboardType = KeyboardType.Phone)
            JukeButton("Получить код", { onSubmit(phone) }, loading = busy)
        }
        JukeButton("Изменить api_id / api_hash", onResetKeys, style = ButtonStyle.NEON)
    }
}

@Composable
fun CodeScreen(busy: Boolean, onSubmit: (String) -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    AuthLayout {
        ChromePanel {
            CenteredTitle("Код")
            Hint("Telegram прислал код в приложение (или SMS)", center = true)
            JukeField(code, { code = it }, "Код", keyboardType = KeyboardType.Number)
            JukeButton("Войти", { onSubmit(code) }, loading = busy)
        }
    }
}

@Composable
fun PasswordScreen(hint: String, busy: Boolean, onSubmit: (String) -> Unit) {
    var password by rememberSaveable { mutableStateOf("") }
    AuthLayout {
        ChromePanel {
            CenteredTitle("Пароль")
            Hint(if (hint.isBlank()) "Включена двухэтапная проверка" else "Подсказка: $hint", center = true)
            JukeField(password, { password = it }, "Облачный пароль", keyboardType = KeyboardType.Password, password = true)
            JukeButton("Войти", { onSubmit(password) }, loading = busy)
        }
    }
}

@Composable
fun MessageScreen(title: String, text: String) {
    AuthLayout {
        ChromePanel {
            CenteredTitle(title.lowercase().replaceFirstChar { it.uppercase() })
            Hint(text, center = true)
        }
    }
}

@Composable
fun LoadingScreen() {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        NeonSign()
        Spacer(Modifier.height(24.dp))
        VinylRecord(size = 170.dp, spinning = true)
        Spacer(Modifier.height(20.dp))
        Text("Опускаем монетку…", style = MaterialTheme.typography.titleLarge, color = Juke.NeonAmber)
        Spacer(Modifier.height(12.dp))
        CircularProgressIndicator(color = Juke.NeonCyan)
    }
}
