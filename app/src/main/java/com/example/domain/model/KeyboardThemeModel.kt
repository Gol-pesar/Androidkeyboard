package com.example.domain.model

import androidx.compose.ui.graphics.Color

enum class PatternOverlay(val displayNameFa: String) {
    NONE("ساده"),
    PERSIAN_GEO("هندسی ایرانی"),
    HEX_GRID("شش‌ضلعی"),
    DOTS("نقطه‌ای"),
    WAVES("موج‌دار"),
    DIAGONAL_LINES("خطوط مورب")
}

enum class KeyFontStyle(val displayNameFa: String) {
    MODERN_VAZIR("وزیرمتن مدرن"),
    JAKARTA_CLEAN("جاکارتا مدرن"),
    MONO_TECH("مونو تکنیکال")
}

data class KeyboardThemeConfig(
    val id: String,
    val name: String,
    val nameFa: String,
    val isCustom: Boolean = false,
    val backgroundStartArgb: Long,
    val backgroundEndArgb: Long,
    val backgroundAngle: Float = 135f,
    val backgroundImageUri: String? = null,
    val backgroundDimAlpha: Float = 0.45f,
    val patternOverlay: PatternOverlay = PatternOverlay.NONE,
    val patternAlpha: Float = 0.12f,
    val keyFillArgb: Long,
    val keyAlpha: Float = 0.94f,
    val specialKeyFillArgb: Long,
    val accentKeyFillArgb: Long,
    val keyTextArgb: Long,
    val hintTextArgb: Long,
    val accentTextArgb: Long,
    val toolbarBackgroundArgb: Long,
    val suggestionHighlightArgb: Long,
    val glideTrailArgb: Long,
    val keyCornerRadiusDp: Float = 8f,
    val showKeyBorders: Boolean = true,
    val keyBorderArgb: Long = 0x26FFFFFF,
    val keyElevation: Boolean = true,
    val fontStyle: KeyFontStyle = KeyFontStyle.MODERN_VAZIR
) {
    val isBorderlessFlat: Boolean
        get() = keyAlpha <= 0.05f && !showKeyBorders && !keyElevation

    val bgStartColor: Color get() = Color(backgroundStartArgb)
    val bgEndColor: Color get() = Color(backgroundEndArgb)
    val keyFillColor: Color get() = Color(keyFillArgb).copy(alpha = keyAlpha.coerceIn(0f, 1f))
    val specialKeyColor: Color get() = Color(specialKeyFillArgb).copy(alpha = keyAlpha.coerceIn(0f, 1f))
    val accentKeyColor: Color get() = Color(accentKeyFillArgb)
    val keyTextColor: Color get() = Color(keyTextArgb)
    val hintTextColor: Color get() = Color(hintTextArgb)
    val accentTextColor: Color get() = Color(accentTextArgb)
    val toolbarColor: Color get() = Color(toolbarBackgroundArgb)
    val suggestionHighlightColor: Color get() = Color(suggestionHighlightArgb)
    val glideTrailColor: Color get() = Color(glideTrailArgb)
    val keyBorderColor: Color get() = Color(keyBorderArgb)
}

object BuiltInThemes {
    val SwiftKeyPitch = KeyboardThemeConfig(
        id = "swiftkey_pitch",
        name = "SwiftKey Pitch",
        nameFa = "مشکی خالص سوییفت‌کی",
        backgroundStartArgb = 0xFF000000,
        backgroundEndArgb = 0xFF000000,
        patternOverlay = PatternOverlay.NONE,
        keyFillArgb = 0xFF000000,
        keyAlpha = 0f,
        specialKeyFillArgb = 0xFF000000,
        accentKeyFillArgb = 0xFFE2E8F0,
        keyTextArgb = 0xFFFFFFFF,
        hintTextArgb = 0xFFB0B7C3,
        accentTextArgb = 0xFF000000,
        toolbarBackgroundArgb = 0xFF000000,
        suggestionHighlightArgb = 0xFF181B22,
        glideTrailArgb = 0xFF60A5FA,
        keyCornerRadiusDp = 8f,
        showKeyBorders = false,
        keyBorderArgb = 0x00000000,
        keyElevation = false
    )

    val GraphiteMinimal = KeyboardThemeConfig(
        id = "graphite_minimal",
        name = "Graphite Pro",
        nameFa = "گرافیت مینیمال",
        backgroundStartArgb = 0xFF0E1015,
        backgroundEndArgb = 0xFF13161D,
        patternOverlay = PatternOverlay.NONE,
        keyFillArgb = 0xFF1D212B,
        keyAlpha = 0.96f,
        specialKeyFillArgb = 0xFF161922,
        accentKeyFillArgb = 0xFF3B82F6,
        keyTextArgb = 0xFFF8FAFC,
        hintTextArgb = 0xFF8B95A5,
        accentTextArgb = 0xFFFFFFFF,
        toolbarBackgroundArgb = 0xFF0B0D12,
        suggestionHighlightArgb = 0xFF1E2430,
        glideTrailArgb = 0xFF60A5FA,
        keyCornerRadiusDp = 7f,
        showKeyBorders = true,
        keyBorderArgb = 0x1AFFFFFF,
        keyElevation = false
    )

    val FluentLight = KeyboardThemeConfig(
        id = "fluent_light",
        name = "Fluent Light",
        nameFa = "فلوئنت روشن",
        backgroundStartArgb = 0xFFE8EDF5,
        backgroundEndArgb = 0xFFDFE6F0,
        patternOverlay = PatternOverlay.NONE,
        keyFillArgb = 0xFFFFFFFF,
        specialKeyFillArgb = 0xFFCFD8E6,
        accentKeyFillArgb = 0xFF1E293B,
        keyTextArgb = 0xFF0F172A,
        hintTextArgb = 0xFF64748B,
        accentTextArgb = 0xFFFFFFFF,
        toolbarBackgroundArgb = 0xFFF1F5F9,
        suggestionHighlightArgb = 0xFFDCE5F2,
        glideTrailArgb = 0xFF2563EB,
        keyCornerRadiusDp = 8f,
        showKeyBorders = true,
        keyBorderArgb = 0x1F0F172A
    )

    val PersianTurquoise = KeyboardThemeConfig(
        id = "persian_turquoise",
        name = "Persian Turquoise",
        nameFa = "فیروزه نیشابور",
        backgroundStartArgb = 0xFF081A22,
        backgroundEndArgb = 0xFF0E2C38,
        backgroundAngle = 145f,
        patternOverlay = PatternOverlay.PERSIAN_GEO,
        patternAlpha = 0.14f,
        keyFillArgb = 0xFF123947,
        keyAlpha = 0.88f,
        specialKeyFillArgb = 0xFF0B2732,
        accentKeyFillArgb = 0xFF14B8A6,
        keyTextArgb = 0xFFF0FDFA,
        hintTextArgb = 0xFF7DD3C8,
        accentTextArgb = 0xFF042F2E,
        toolbarBackgroundArgb = 0xFF06151C,
        suggestionHighlightArgb = 0xFF134147,
        glideTrailArgb = 0xFF2DD4BF,
        keyCornerRadiusDp = 9f,
        showKeyBorders = true,
        keyBorderArgb = 0x335EEAD4
    )

    val AmoledObsidian = KeyboardThemeConfig(
        id = "amoled_obsidian",
        name = "Obsidian Keys",
        nameFa = "ابسیدین کلیددار",
        backgroundStartArgb = 0xFF000000,
        backgroundEndArgb = 0xFF05070A,
        patternOverlay = PatternOverlay.NONE,
        keyFillArgb = 0xFF15181F,
        specialKeyFillArgb = 0xFF0E1016,
        accentKeyFillArgb = 0xFFE2E8F0,
        keyTextArgb = 0xFFFFFFFF,
        hintTextArgb = 0xFF7C8798,
        accentTextArgb = 0xFF090B0E,
        toolbarBackgroundArgb = 0xFF000000,
        suggestionHighlightArgb = 0xFF1A1F29,
        glideTrailArgb = 0xFF94A3B8,
        keyCornerRadiusDp = 7f,
        showKeyBorders = true,
        keyBorderArgb = 0x1EFFFFFF,
        keyElevation = false
    )

    val MidnightSlate = KeyboardThemeConfig(
        id = "midnight_slate",
        name = "Midnight Slate",
        nameFa = "سرمه‌ای سنگین",
        backgroundStartArgb = 0xFF0B1120,
        backgroundEndArgb = 0xFF111827,
        backgroundAngle = 135f,
        patternOverlay = PatternOverlay.DOTS,
        patternAlpha = 0.10f,
        keyFillArgb = 0xFF1E293B,
        keyAlpha = 0.90f,
        specialKeyFillArgb = 0xFF151E2E,
        accentKeyFillArgb = 0xFF60A5FA,
        keyTextArgb = 0xFFF8FAFC,
        hintTextArgb = 0xFF94A3B8,
        accentTextArgb = 0xFF081426,
        toolbarBackgroundArgb = 0xFF090E1B,
        suggestionHighlightArgb = 0xFF1E293B,
        glideTrailArgb = 0xFF60A5FA,
        keyCornerRadiusDp = 8f,
        showKeyBorders = true,
        keyBorderArgb = 0x22FFFFFF
    )

    val SunsetDesert = KeyboardThemeConfig(
        id = "sunset_desert",
        name = "Bronze Dusk",
        nameFa = "برنز کویر",
        backgroundStartArgb = 0xFF1E1311,
        backgroundEndArgb = 0xFF33201B,
        backgroundAngle = 160f,
        patternOverlay = PatternOverlay.DOTS,
        patternAlpha = 0.12f,
        keyFillArgb = 0xFF3A251F,
        keyAlpha = 0.90f,
        specialKeyFillArgb = 0xFF2A1A16,
        accentKeyFillArgb = 0xFFD97706,
        keyTextArgb = 0xFFFFF7ED,
        hintTextArgb = 0xFFD6A888,
        accentTextArgb = 0xFF1C0F04,
        toolbarBackgroundArgb = 0xFF190F0E,
        suggestionHighlightArgb = 0xFF472B23,
        glideTrailArgb = 0xFFF59E0B,
        keyCornerRadiusDp = 8f,
        showKeyBorders = true,
        keyBorderArgb = 0x2DFDBA74
    )

    val EmeraldForest = KeyboardThemeConfig(
        id = "emerald_forest",
        name = "Deep Pine",
        nameFa = "زمرد تیره",
        backgroundStartArgb = 0xFF091712,
        backgroundEndArgb = 0xFF102820,
        patternOverlay = PatternOverlay.HEX_GRID,
        patternAlpha = 0.11f,
        keyFillArgb = 0xFF17362B,
        keyAlpha = 0.90f,
        specialKeyFillArgb = 0xFF0F261E,
        accentKeyFillArgb = 0xFF10B981,
        keyTextArgb = 0xFFECFDF5,
        hintTextArgb = 0xFF86BFA9,
        accentTextArgb = 0xFF022C22,
        toolbarBackgroundArgb = 0xFF06120E,
        suggestionHighlightArgb = 0xFF1B3F32,
        glideTrailArgb = 0xFF34D399,
        keyCornerRadiusDp = 8f,
        showKeyBorders = true,
        keyBorderArgb = 0x286EE7B7
    )

    val MinimalistPaper = KeyboardThemeConfig(
        id = "minimalist_paper",
        name = "Warm Paper",
        nameFa = "کاغذ مینیمال",
        backgroundStartArgb = 0xFFF4F1EA,
        backgroundEndArgb = 0xFFEAE5DA,
        patternOverlay = PatternOverlay.NONE,
        keyFillArgb = 0xFFFFFDF9,
        specialKeyFillArgb = 0xFFE2DBCC,
        accentKeyFillArgb = 0xFF292524,
        keyTextArgb = 0xFF1C1917,
        hintTextArgb = 0xFF78716C,
        accentTextArgb = 0xFFFAFAF9,
        toolbarBackgroundArgb = 0xFFF7F4EE,
        suggestionHighlightArgb = 0xFFE7E2D6,
        glideTrailArgb = 0xFF57534E,
        keyCornerRadiusDp = 6f,
        showKeyBorders = false,
        keyBorderArgb = 0x1A1C1917
    )

    val OceanicGlass = KeyboardThemeConfig(
        id = "oceanic_glass",
        name = "Arctic Glass",
        nameFa = "شیشه یخی",
        backgroundStartArgb = 0xFF0B1626,
        backgroundEndArgb = 0xFF132942,
        backgroundAngle = 110f,
        patternOverlay = PatternOverlay.WAVES,
        patternAlpha = 0.14f,
        keyFillArgb = 0xFF1E3A5A,
        keyAlpha = 0.62f,
        specialKeyFillArgb = 0xFF142A44,
        accentKeyFillArgb = 0xFF93C5FD,
        keyTextArgb = 0xFFF0F9FF,
        hintTextArgb = 0xFF93B4D1,
        accentTextArgb = 0xFF081E38,
        toolbarBackgroundArgb = 0xFF08121F,
        suggestionHighlightArgb = 0xFF1B3554,
        glideTrailArgb = 0xFF93C5FD,
        keyCornerRadiusDp = 12f,
        showKeyBorders = true,
        keyBorderArgb = 0x3D93C5FD
    )

    val CyberpunkPulse = KeyboardThemeConfig(
        id = "cyberpunk_pulse",
        name = "Carbon Mono",
        nameFa = "کربن مونو",
        backgroundStartArgb = 0xFF0A0A0D,
        backgroundEndArgb = 0xFF141419,
        patternOverlay = PatternOverlay.DIAGONAL_LINES,
        patternAlpha = 0.10f,
        keyFillArgb = 0xFF18181F,
        keyAlpha = 0.96f,
        specialKeyFillArgb = 0xFF111116,
        accentKeyFillArgb = 0xFFEAB308,
        keyTextArgb = 0xFFF4F4F5,
        hintTextArgb = 0xFF9CA3AF,
        accentTextArgb = 0xFF09090B,
        toolbarBackgroundArgb = 0xFF08080A,
        suggestionHighlightArgb = 0xFF23232C,
        glideTrailArgb = 0xFFEAB308,
        keyCornerRadiusDp = 4f,
        showKeyBorders = true,
        keyBorderArgb = 0x38EAB308,
        fontStyle = KeyFontStyle.MONO_TECH
    )

    val RoyalVelvet = KeyboardThemeConfig(
        id = "royal_velvet",
        name = "Royal Noir",
        nameFa = "مخمل شاهانه",
        backgroundStartArgb = 0xFF180C14,
        backgroundEndArgb = 0xFF2B1322,
        patternOverlay = PatternOverlay.PERSIAN_GEO,
        patternAlpha = 0.12f,
        keyFillArgb = 0xFF3A1A2D,
        keyAlpha = 0.90f,
        specialKeyFillArgb = 0xFF27101E,
        accentKeyFillArgb = 0xFFD4AF37,
        keyTextArgb = 0xFFFEFCE8,
        hintTextArgb = 0xFFD4B982,
        accentTextArgb = 0xFF1F1200,
        toolbarBackgroundArgb = 0xFF13080F,
        suggestionHighlightArgb = 0xFF442035,
        glideTrailArgb = 0xFFD4AF37,
        keyCornerRadiusDp = 8f,
        showKeyBorders = true,
        keyBorderArgb = 0x33D4AF37
    )

    val all: List<KeyboardThemeConfig> = listOf(
        SwiftKeyPitch,
        GraphiteMinimal,
        AmoledObsidian,
        MidnightSlate,
        FluentLight,
        PersianTurquoise,
        OceanicGlass,
        MinimalistPaper,
        EmeraldForest,
        SunsetDesert,
        CyberpunkPulse,
        RoyalVelvet
    )

    fun byId(id: String): KeyboardThemeConfig = all.firstOrNull { it.id == id } ?: SwiftKeyPitch
}
