package com.example

import android.app.Application
import com.example.data.db.SwiftFlowDatabase
import com.example.data.prefs.KeyboardPreferences
import com.example.data.repository.KeyboardRepository
import com.example.domain.engine.SmartPredictionEngine
import com.example.ime.KeyboardFeedbackManager

class AppContainer(application: Application) {
    private val database: SwiftFlowDatabase = SwiftFlowDatabase.getInstance(application)
    private val preferences: KeyboardPreferences = KeyboardPreferences(application)

    val repository: KeyboardRepository = KeyboardRepository(
        preferences = preferences,
        learnedWordDao = database.learnedWordDao(),
        clipboardDao = database.clipboardDao(),
        customThemeDao = database.customThemeDao()
    )

    val predictionEngine: SmartPredictionEngine = SmartPredictionEngine()
    val feedbackManager: KeyboardFeedbackManager = KeyboardFeedbackManager(application)
}

class SwiftFlowApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
