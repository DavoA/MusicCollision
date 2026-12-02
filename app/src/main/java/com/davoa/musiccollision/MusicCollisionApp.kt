package com.davoa.musiccollision

import android.app.Application
import com.davoa.musiccollision.data.AppSettings
import com.davoa.musiccollision.telegram.TelegramClient
import com.davoa.musiccollision.telegram.TelegramMusicRepository
import com.davoa.musiccollision.yandex.YandexMusicClient

/** Holds the app-wide singletons. */
class AppContainer(app: Application) {
    val settings = AppSettings(app)
    val telegram = TelegramClient(app)
    val telegramMusic = TelegramMusicRepository(telegram)
    val yandex = YandexMusicClient { settings.yandexToken }
    val audioFx = com.davoa.musiccollision.player.AudioFx(settings)
    val history = com.davoa.musiccollision.data.PlayHistory(app)
    val lyrics = com.davoa.musiccollision.data.LyricsRepository(yandex)
}

class MusicCollisionApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        com.davoa.musiccollision.data.CrashLog.install(this)
        container = AppContainer(this)
        com.davoa.musiccollision.player.Sfx.init(container.settings)
        // Start Telegram right away so background playback works even before the UI opens.
        with(container.settings) {
            if (hasKeys) container.telegram.start(apiId, apiHash)
        }
    }
}
