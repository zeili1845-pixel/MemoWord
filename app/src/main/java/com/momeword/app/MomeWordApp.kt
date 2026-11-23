package com.momeword.app

import android.app.Application
import com.momeword.app.data.ai.AiAssistantClient
import com.momeword.app.data.audio.PronunciationManager
import com.momeword.app.data.importer.BackupManager
import com.momeword.app.data.importer.WordbookImporter
import com.momeword.app.data.local.AppIconManager
import com.momeword.app.data.local.MomeWordDatabase
import com.momeword.app.data.local.SettingsRepository
import com.momeword.app.data.online.DictionaryLookupService
import com.momeword.app.data.online.OnlineWordbookFetcher
import com.momeword.app.data.repository.MomeWordRepository
import com.momeword.app.notification.ReviewAlarmScheduler
import com.momeword.app.notification.ReviewNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: MomeWordDatabase = MomeWordDatabase.getInstance(application)
    val settingsRepository: SettingsRepository = SettingsRepository(application)
    val appIconManager: AppIconManager = AppIconManager(application)
    val aiClient: AiAssistantClient = AiAssistantClient()
    val wordbookImporter: WordbookImporter = WordbookImporter(application)
    val onlineWordbookFetcher: OnlineWordbookFetcher = OnlineWordbookFetcher()
    val dictionaryLookupService: DictionaryLookupService = DictionaryLookupService()
    val backupManager: BackupManager = BackupManager(application, database, settingsRepository)
    val alarmScheduler: ReviewAlarmScheduler = ReviewAlarmScheduler(application)
    val pronunciationManager: PronunciationManager = PronunciationManager(application)
    val repository: MomeWordRepository = MomeWordRepository(
        context = application,
        db = database,
        settingsRepo = settingsRepository,
        aiClient = aiClient,
        importer = wordbookImporter,
        onlineFetcher = onlineWordbookFetcher,
        dictionaryService = dictionaryLookupService,
        backupManager = backupManager,
        alarmScheduler = alarmScheduler
    )
}

class MomeWordApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReviewNotificationHelper.createChannels(this)
        appScope.launch {
            container.repository.initialize()
        }
    }
}
