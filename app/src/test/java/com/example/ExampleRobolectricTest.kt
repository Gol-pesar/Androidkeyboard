package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.engine.SmartPredictionEngine
import com.example.domain.model.KeyboardSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("SwiftFlow Keyboard", appName)
    }

    @Test
    fun `smart prediction supports finglish and multilingual glide`() {
        val engine = SmartPredictionEngine()
        val settings = KeyboardSettings(
            activeLanguageCodes = listOf("fa", "en"),
            currentLanguageCode = "en",
            smartFinglishEnabled = true,
            autoDetectLanguage = true
        )

        val finglishPreds = engine.predict(
            currentWord = "salam",
            previousWord = null,
            settings = settings,
            learnedWords = emptyList(),
            learnedBigrams = emptyList()
        )
        assertTrue(finglishPreds.any { it.text == "سلام" })

        val glideDecoded = engine.decodeGlidePath(
            keySequence = "hgeklko",
            settings = settings,
            learnedWords = emptyList()
        )
        assertEquals("hello", glideDecoded)
    }
}
