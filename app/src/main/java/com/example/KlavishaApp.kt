package com.example

import android.app.Application
import com.example.ai.PredictionEngine
import com.example.data.ClipboardRepository
import com.example.data.PredictionRepository
import com.example.data.SettingsRepository
import com.example.data.local.KlavishaDatabase
import com.example.feedback.FeedbackEngine

class AppContainer(application: Application) {
    val database: KlavishaDatabase = KlavishaDatabase.getInstance(application)
    val clipboardRepository: ClipboardRepository = ClipboardRepository(database.clipboardDao())
    val predictionRepository: PredictionRepository = PredictionRepository(database.wordLearningDao())
    val settingsRepository: SettingsRepository = SettingsRepository(application)
    val feedbackEngine: FeedbackEngine = FeedbackEngine(application)
    val predictionEngine: PredictionEngine = PredictionEngine(application, predictionRepository)
}

class KlavishaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
