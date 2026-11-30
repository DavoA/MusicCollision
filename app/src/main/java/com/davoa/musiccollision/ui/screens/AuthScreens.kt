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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.davoa.musiccollision.ui.components.BrassButton
import com.davoa.musiccollision.ui.components.ParchmentCard
import com.davoa.musiccollision.ui.components.PosterField
import com.davoa.musiccollision.ui.components.PosterText
import com.davoa.musiccollision.ui.components.PosterTitle
import com.davoa.musiccollision.ui.components.SaloonHeader
import com.davoa.musiccollision.ui.components.VinylRecord
import com.davoa.musiccollision.ui.theme.Saloon

@Composable
private fun AuthLayout(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        SaloonHeader()
        VinylRecord(size = 140.dp, spinning = true)
        content()
    }
}

@Composable
fun KeysScreen(busy: Boolean, onSave: (String, String) -> Unit) {
    var apiId by rememberSaveable { mutableStateOf("") }
    var apiHash by rememberSaveable { mutableStateOf("") }
    AuthLayout {
        ParchmentCard {
            PosterTitle("КЛЮЧИ")
            PosterText("Введи api_id и api_hash с my.telegram.org. Они хранятся только на этом телефоне.")
            PosterField(apiId, { apiId = it }, "api_id", KeyboardType.Number)
            PosterField(apiHash, { apiHash = it }, "api_hash")
            BrassButton("Сохранить", { onSave(apiId, apiHash) }, loading = busy)
        }
    }
}

@Composable
fun PhoneScreen(busy: Boolean, onSubmit: (String) -> Unit, onResetKeys: () -> Unit) {
    var phone by rememberSaveable { mutableStateOf("+") }
    AuthLayout {
        ParchmentCard {
            PosterTitle("ВХОД В САЛУН")
            PosterText("Номер телефона твоего Telegram-аккаунта")
            PosterField(phone, { phone = it }, "Телефон", KeyboardType.Phone)
            BrassButton("Получить код", { onSubmit(phone) }, loading = busy)
        }
        TextButton(onClick = onResetKeys) {
            Text("Изменить api_id / api_hash", color = Saloon.ParchmentDark)
        }
    }
}

@Composable
fun CodeScreen(busy: Boolean, onSubmit: (String) -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    AuthLayout {
        ParchmentCard {
            PosterTitle("КОД")
            PosterText("Telegram прислал код в приложение (или SMS)")
            PosterField(code, { code = it }, "Код", KeyboardType.Number)
            BrassButton("Войти", { onSubmit(code) }, loading = busy)
        }
    }
}

@Composable
fun PasswordScreen(hint: String, busy: Boolean, onSubmit: (String) -> Unit) {
    var password by rememberSaveable { mutableStateOf("") }
    AuthLayout {
        ParchmentCard {
            PosterTitle("ПАРОЛЬ")
            PosterText(if (hint.isBlank()) "Включена двухэтапная проверка" else "Подсказка: $hint")
            PosterField(password, { password = it }, "Облачный пароль", KeyboardType.Password, password = true)
            BrassButton("Войти", { onSubmit(password) }, loading = busy)
        }
    }
}

@Composable
fun MessageScreen(title: String, text: String) {
    AuthLayout {
        ParchmentCard {
            PosterTitle(title)
            PosterText(text)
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
        VinylRecord(size = 160.dp, spinning = true)
        Spacer(Modifier.height(20.dp))
        Text("Ставим пластинку…", style = MaterialTheme.typography.titleMedium, color = Saloon.ParchmentDark)
        Spacer(Modifier.height(12.dp))
        CircularProgressIndicator(color = Saloon.Brass)
    }
}
