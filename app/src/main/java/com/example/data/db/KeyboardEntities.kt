package com.example.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.KeyFontStyle
import com.example.domain.model.KeyboardThemeConfig
import com.example.domain.model.PatternOverlay

@Entity(
    tableName = "learned_words",
    indices = [Index(value = ["word", "languageCode"], unique = true)]
)
data class LearnedWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val word: String,
    val languageCode: String,
    val frequency: Int = 1,
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "word_bigrams",
    indices = [Index(value = ["previousWord", "nextWord", "languageCode"], unique = true)]
)
data class BigramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val previousWord: String,
    val nextWord: String,
    val languageCode: String,
    val frequency: Int = 1
)

@Entity(tableName = "clipboard_items")
data class ClipboardItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val shortcut: String? = null,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_themes")
data class CustomThemeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val backgroundStartArgb: Long,
    val backgroundEndArgb: Long,
    val backgroundAngle: Float,
    val backgroundImageUri: String?,
    val backgroundDimAlpha: Float,
    val patternOverlay: String,
    val patternAlpha: Float,
    val keyFillArgb: Long,
    val keyAlpha: Float,
    val specialKeyFillArgb: Long,
    val accentKeyFillArgb: Long,
    val keyTextArgb: Long,
    val hintTextArgb: Long,
    val accentTextArgb: Long,
    val toolbarBackgroundArgb: Long,
    val suggestionHighlightArgb: Long,
    val glideTrailArgb: Long,
    val keyCornerRadiusDp: Float,
    val showKeyBorders: Boolean,
    val keyBorderArgb: Long,
    val keyElevation: Boolean,
    val fontStyle: String,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toModel(): KeyboardThemeConfig = KeyboardThemeConfig(
        id = id,
        name = name,
        nameFa = name,
        isCustom = true,
        backgroundStartArgb = backgroundStartArgb,
        backgroundEndArgb = backgroundEndArgb,
        backgroundAngle = backgroundAngle,
        backgroundImageUri = backgroundImageUri,
        backgroundDimAlpha = backgroundDimAlpha,
        patternOverlay = runCatching { PatternOverlay.valueOf(patternOverlay) }
            .getOrDefault(PatternOverlay.NONE),
        patternAlpha = patternAlpha,
        keyFillArgb = keyFillArgb,
        keyAlpha = keyAlpha,
        specialKeyFillArgb = specialKeyFillArgb,
        accentKeyFillArgb = accentKeyFillArgb,
        keyTextArgb = keyTextArgb,
        hintTextArgb = hintTextArgb,
        accentTextArgb = accentTextArgb,
        toolbarBackgroundArgb = toolbarBackgroundArgb,
        suggestionHighlightArgb = suggestionHighlightArgb,
        glideTrailArgb = glideTrailArgb,
        keyCornerRadiusDp = keyCornerRadiusDp,
        showKeyBorders = showKeyBorders,
        keyBorderArgb = keyBorderArgb,
        keyElevation = keyElevation,
        fontStyle = runCatching { KeyFontStyle.valueOf(fontStyle) }
            .getOrDefault(KeyFontStyle.MODERN_VAZIR)
    )

    companion object {
        fun fromModel(model: KeyboardThemeConfig): CustomThemeEntity = CustomThemeEntity(
            id = model.id,
            name = model.nameFa.ifBlank { model.name },
            backgroundStartArgb = model.backgroundStartArgb,
            backgroundEndArgb = model.backgroundEndArgb,
            backgroundAngle = model.backgroundAngle,
            backgroundImageUri = model.backgroundImageUri,
            backgroundDimAlpha = model.backgroundDimAlpha,
            patternOverlay = model.patternOverlay.name,
            patternAlpha = model.patternAlpha,
            keyFillArgb = model.keyFillArgb,
            keyAlpha = model.keyAlpha,
            specialKeyFillArgb = model.specialKeyFillArgb,
            accentKeyFillArgb = model.accentKeyFillArgb,
            keyTextArgb = model.keyTextArgb,
            hintTextArgb = model.hintTextArgb,
            accentTextArgb = model.accentTextArgb,
            toolbarBackgroundArgb = model.toolbarBackgroundArgb,
            suggestionHighlightArgb = model.suggestionHighlightArgb,
            glideTrailArgb = model.glideTrailArgb,
            keyCornerRadiusDp = model.keyCornerRadiusDp,
            showKeyBorders = model.showKeyBorders,
            keyBorderArgb = model.keyBorderArgb,
            keyElevation = model.keyElevation,
            fontStyle = model.fontStyle.name
        )
    }
}
