package com.example

import android.app.Application
import com.example.data.db.AppDatabase
import com.example.data.media.MediaStoreScanner
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.repository.MediaRepository
import com.example.playback.AudioEffectsManager
import com.example.playback.PlaybackControllerManager

class AppContainer(application: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    val scanner: MediaStoreScanner by lazy { MediaStoreScanner(application) }
    val repository: MediaRepository by lazy { MediaRepository(scanner, database.appDao()) }
    val preferences: UserPreferencesRepository by lazy { UserPreferencesRepository(application) }
    val audioEffectsManager: AudioEffectsManager by lazy { AudioEffectsManager() }
    val playbackManager: PlaybackControllerManager by lazy {
        PlaybackControllerManager(application, repository)
    }
}

class PremiumMusicApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
