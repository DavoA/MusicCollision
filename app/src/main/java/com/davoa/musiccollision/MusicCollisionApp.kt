package com.davoa.musiccollision

import android.app.Application
import com.davoa.musiccollision.data.AppSettings
import com.davoa.musiccollision.telegram.TelegramClient
import com.davoa.musiccollision.telegram.TelegramMusicRepository

/** Holds the app-wide singletons. */
class AppContainer(app: Application) {
    val settings = AppSettings(app)
    val telegram = TelegramClient(app)
    val telegramMusic = TelegramMusicRepository(telegram)
}

class MusicCollisionApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Start Telegram right away so background playback works even before the UI opens.
        with(container.settings) {
            if (hasKeys) container.telegram.start(apiId, apiHash)
        }
    }
}
