package com.example

import android.app.Application
import android.content.Context
import com.example.auth.GoogleSignInManager
import com.example.data.local.KyoutifyDatabase
import com.example.data.local.MixerPreferencesDataStore
import com.example.data.remote.FirestoreProfileRepository
import com.example.data.repository.MusicLibraryRepository
import com.example.playback.AudioMixerController
import com.example.playback.PlaybackController

class AppContainer(application: Application) {
    val appContext: Context = application.applicationContext
    private val database by lazy { KyoutifyDatabase.getInstance(application) }
    val mixerPreferences by lazy { MixerPreferencesDataStore(application) }

    val audioMixerController by lazy {
        AudioMixerController(application, mixerPreferences, database.kyoutifyDao())
    }
    val musicRepository by lazy { MusicLibraryRepository(application, database.kyoutifyDao()) }
    val googleSignInManager by lazy { GoogleSignInManager(application) }
    val firestoreProfileRepository by lazy { FirestoreProfileRepository(application) }
    val playbackController by lazy {
        PlaybackController(application, musicRepository, audioMixerController)
    }
}

class KyoutifyApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
