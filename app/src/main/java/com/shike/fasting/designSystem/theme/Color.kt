package com.shike.fasting.designSystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Core Brand Seed Palette (Natural Forest & Botanical)
val DeepPine = Color(0xFF123F32)
val ForestGreen = Color(0xFF28634D)
val LimeAccent = Color(0xFFBEF264)
val SoftMint = Color(0xFFDDF5DC)
val WarmIvory = Color(0xFFF7F9F2)

// Feature Semantic Pastels (Light)
val WaterLavender = Color(0xFFE7E0FF)
val WaterLavenderDeep = Color(0xFF4C3A96)
val WaterWaveLight = Color(0xFFCBBDFC)

val WeightApricot = Color(0xFFFFE0C2)
val WeightApricotDeep = Color(0xFF8C4914)

val EatingAmber = Color(0xFFFFD68A)
val EatingAmberDeep = Color(0xFF6B4800)

val KnowledgeSky = Color(0xFFD6E9FF)
val KnowledgeSkyDeep = Color(0xFF1B4F82)

// Dark mode tuned semantic tones
val DarkPineHero = Color(0xFF0E3026)
val DarkPineTrack = Color(0xFF235242)
val WaterLavenderDark = Color(0xFF2E264D)
val WaterLavenderOnDark = Color(0xFFD8CEFF)
val WeightApricotDark = Color(0xFF422A16)
val WeightApricotOnDark = Color(0xFFFFD8B2)
val EatingAmberDark = Color(0xFF3E2F10)
val EatingAmberOnDark = Color(0xFFFFDF9E)
val KnowledgeSkyDark = Color(0xFF19324A)
val KnowledgeSkyOnDark = Color(0xFFC8E2FF)

enum class BrandPalette(val displayName: String, val previewHex: Long) {
    FOREST("自然森林", 0xFF123F32),
    SAGE("青苔薄荷", 0xFF2D5A4C),
    TERRACOTTA("暖陶晨光", 0xFF6B3F2E),
    OCEAN("静谧海雾", 0xFF1B4965)
}

enum class ThemeMode(val displayName: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色模式"),
    DARK("深色模式")
}

@Immutable
data class ShikeExtendedColors(
    val heroContainer: Color,
    val onHeroContainer: Color,
    val heroAccent: Color,
    val heroTrack: Color,
    val heroSubtleText: Color,
    val waterContainer: Color,
    val onWaterContainer: Color,
    val waterAccent: Color,
    val weightContainer: Color,
    val onWeightContainer: Color,
    val weightAccent: Color,
    val eatingContainer: Color,
    val onEatingContainer: Color,
    val eatingAccent: Color,
    val knowledgeContainer: Color,
    val onKnowledgeContainer: Color,
    val knowledgeAccent: Color,
    val gentleSuccess: Color,
    val gentleSuccessContainer: Color,
    val calmCaution: Color,
    val calmCautionContainer: Color,
    val restDayContainer: Color,
    val onRestDayContainer: Color
)

val LightExtendedColors = ShikeExtendedColors(
    heroContainer = DeepPine,
    onHeroContainer = Color(0xFFF3FAF4),
    heroAccent = LimeAccent,
    heroTrack = Color(0xFF275B4B),
    heroSubtleText = Color(0xFFBBD7C9),
    waterContainer = WaterLavender,
    onWaterContainer = Color(0xFF271B54),
    waterAccent = WaterLavenderDeep,
    weightContainer = WeightApricot,
    onWeightContainer = Color(0xFF452004),
    weightAccent = WeightApricotDeep,
    eatingContainer = EatingAmber,
    onEatingContainer = Color(0xFF3D2800),
    eatingAccent = EatingAmberDeep,
    knowledgeContainer = KnowledgeSky,
    onKnowledgeContainer = Color(0xFF0E2F50),
    knowledgeAccent = KnowledgeSkyDeep,
    gentleSuccess = Color(0xFF236647),
    gentleSuccessContainer = Color(0xFFD7F2DF),
    calmCaution = Color(0xFF8C5318),
    calmCautionContainer = Color(0xFFFFE9CF),
    restDayContainer = Color(0xFFE7EDE4),
    onRestDayContainer = Color(0xFF3C4D43)
)

val DarkExtendedColors = ShikeExtendedColors(
    heroContainer = DarkPineHero,
    onHeroContainer = Color(0xFFEDF7F0),
    heroAccent = LimeAccent,
    heroTrack = DarkPineTrack,
    heroSubtleText = Color(0xFFA6C9B8),
    waterContainer = WaterLavenderDark,
    onWaterContainer = WaterLavenderOnDark,
    waterAccent = Color(0xFFB6A3FF),
    weightContainer = WeightApricotDark,
    onWeightContainer = WeightApricotOnDark,
    weightAccent = Color(0xFFFFBA7A),
    eatingContainer = EatingAmberDark,
    onEatingContainer = EatingAmberOnDark,
    eatingAccent = Color(0xFFFFCE6B),
    knowledgeContainer = KnowledgeSkyDark,
    onKnowledgeContainer = KnowledgeSkyOnDark,
    knowledgeAccent = Color(0xFF8EC5FF),
    gentleSuccess = Color(0xFF7CD9A3),
    gentleSuccessContainer = Color(0xFF193C2C),
    calmCaution = Color(0xFFFFC178),
    calmCautionContainer = Color(0xFF422C12),
    restDayContainer = Color(0xFF232C27),
    onRestDayContainer = Color(0xFFB8C7BE)
)

val ForestLightColorScheme: ColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = SoftMint,
    onPrimaryContainer = DeepPine,
    secondary = Color(0xFF4A6358),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCDE9DA),
    onSecondaryContainer = Color(0xFF0A2018),
    tertiary = Color(0xFF465F76),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = KnowledgeSky,
    onTertiaryContainer = Color(0xFF0A2338),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = WarmIvory,
    onBackground = Color(0xFF161D19),
    surface = WarmIvory,
    onSurface = Color(0xFF161D19),
    surfaceVariant = Color(0xFFE4ECE3),
    onSurfaceVariant = Color(0xFF404E46),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F5EC),
    surfaceContainer = Color(0xFFEBF0E6),
    surfaceContainerHigh = Color(0xFFE4EAE0),
    surfaceContainerHighest = Color(0xFFDDE4D9),
    outline = Color(0xFF707E75),
    outlineVariant = Color(0xFFC0CBC3)
)

val ForestDarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF8CD6B1),
    onPrimary = Color(0xFF053825),
    primaryContainer = Color(0xFF1A4E3B),
    onPrimaryContainer = Color(0xFFDDF5DC),
    secondary = Color(0xFFB2CCB8),
    onSecondary = Color(0xFF1E352A),
    secondaryContainer = Color(0xFF334B3F),
    onSecondaryContainer = Color(0xFFCDE9DA),
    tertiary = Color(0xFFA9CBE8),
    onTertiary = Color(0xFF10324B),
    tertiaryContainer = Color(0xFF294962),
    onTertiaryContainer = KnowledgeSky,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF101512),
    onBackground = Color(0xFFE2E9E3),
    surface = Color(0xFF101512),
    onSurface = Color(0xFFE2E9E3),
    surfaceVariant = Color(0xFF26302B),
    onSurfaceVariant = Color(0xFFB9C6BE),
    surfaceContainerLowest = Color(0xFF0B100D),
    surfaceContainerLow = Color(0xFF161D19),
    surfaceContainer = Color(0xFF1C2420),
    surfaceContainerHigh = Color(0xFF242D28),
    surfaceContainerHighest = Color(0xFF2D3731),
    outline = Color(0xFF849189),
    outlineVariant = Color(0xFF3D4942)
)

val SageLightColorScheme = ForestLightColorScheme.copy(
    primary = Color(0xFF2D5A4C),
    primaryContainer = Color(0xFFD4F1E6),
    onPrimaryContainer = Color(0xFF0B2920),
    background = Color(0xFFF5FAF8),
    surface = Color(0xFFF5FAF8)
)

val SageDarkColorScheme = ForestDarkColorScheme.copy(
    primary = Color(0xFF85DAC1),
    primaryContainer = Color(0xFF1B4B3E)
)

val TerracottaLightColorScheme = ForestLightColorScheme.copy(
    primary = Color(0xFF7D4834),
    primaryContainer = Color(0xFFFFDFD2),
    onPrimaryContainer = Color(0xFF36160B),
    background = Color(0xFFFAF6F1),
    surface = Color(0xFFFAF6F1),
    surfaceContainerLow = Color(0xFFF4EDE6),
    surfaceContainer = Color(0xFFEEE5DC)
)

val TerracottaDarkColorScheme = ForestDarkColorScheme.copy(
    primary = Color(0xFFF0B39B),
    primaryContainer = Color(0xFF5A3122),
    onPrimaryContainer = Color(0xFFFFDFD2),
    background = Color(0xFF171210),
    surface = Color(0xFF171210),
    surfaceContainerLow = Color(0xFF1F1916),
    surfaceContainer = Color(0xFF261F1B)
)

val OceanLightColorScheme = ForestLightColorScheme.copy(
    primary = Color(0xFF1F5370),
    primaryContainer = Color(0xFFD2EAFA),
    onPrimaryContainer = Color(0xFF092435),
    background = Color(0xFFF4F8FB),
    surface = Color(0xFFF4F8FB),
    surfaceContainerLow = Color(0xFFECF3F8),
    surfaceContainer = Color(0xFFE5EEF5)
)

val OceanDarkColorScheme = ForestDarkColorScheme.copy(
    primary = Color(0xFF93CCF0),
    primaryContainer = Color(0xFF153E55),
    onPrimaryContainer = Color(0xFFD2EAFA),
    background = Color(0xFF0F1418),
    surface = Color(0xFF0F1418),
    surfaceContainerLow = Color(0xFF151C21),
    surfaceContainer = Color(0xFF1B2329)
)

fun extendedColorsFor(palette: BrandPalette, darkTheme: Boolean): ShikeExtendedColors {
    val base = if (darkTheme) DarkExtendedColors else LightExtendedColors
    return when (palette) {
        BrandPalette.FOREST -> base
        BrandPalette.SAGE -> base.copy(
            heroContainer = if (darkTheme) Color(0xFF10312A) else Color(0xFF17453C),
            heroAccent = Color(0xFFA7F3D0)
        )
        BrandPalette.TERRACOTTA -> base.copy(
            heroContainer = if (darkTheme) Color(0xFF3A2218) else Color(0xFF5C3424),
            heroAccent = Color(0xFFFFD68A),
            heroTrack = if (darkTheme) Color(0xFF5C3B2D) else Color(0xFF7B4A38),
            heroSubtleText = Color(0xFFE6C8BC)
        )
        BrandPalette.OCEAN -> base.copy(
            heroContainer = if (darkTheme) Color(0xFF10283A) else Color(0xFF143C54),
            heroAccent = Color(0xFF99E6FF),
            heroTrack = if (darkTheme) Color(0xFF214661) else Color(0xFF265A7A),
            heroSubtleText = Color(0xFFBBD6E8)
        )
    }
}
