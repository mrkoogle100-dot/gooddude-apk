package com.example

import android.app.Application
import android.content.Context
import com.example.data.db.PulseWaveDatabase
import com.example.data.prefs.SettingsRepository
import com.example.data.repository.MusicRepository
import com.example.data.scanner.BackupManager
import com.example.data.scanner.DuplicateDetector
import com.example.data.scanner.LyricsLoader
import com.example.data.scanner.MediaStoreScanner
import com.example.player.ChannelBalanceAudioProcessor
import com.example.player.EqualizerController
import com.example.player.PlaybackManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: PulseWaveDatabase by lazy { PulseWaveDatabase.getInstance(appContext) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext) }
    val scanner: MediaStoreScanner by lazy { MediaStoreScanner(appContext) }
    val duplicateDetector: DuplicateDetector by lazy { DuplicateDetector(appContext) }
    val backupManager: BackupManager by lazy { BackupManager(appContext) }
    val lyricsLoader: LyricsLoader by lazy { LyricsLoader(appContext, database.lyricsDao()) }

    val musicRepository: MusicRepository by lazy {
        MusicRepository(
            context = appContext,
            songDao = database.songDao(),
            playlistDao = database.playlistDao(),
            lyricsDao = database.lyricsDao(),
            scanner = scanner,
            duplicateDetector = duplicateDetector,
            backupManager = backupManager,
        )
    }

    val equalizerController: EqualizerController by lazy { EqualizerController() }
    val balanceAudioProcessor: ChannelBalanceAudioProcessor by lazy { ChannelBalanceAudioProcessor() }

    val playbackManager: PlaybackManager by lazy {
        PlaybackManager(
            context = appContext,
            musicRepository = musicRepository,
            settingsRepository = settingsRepository,
            equalizerController = equalizerController,
        )
    }
}

class PulseWaveApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
