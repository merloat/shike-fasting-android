package com.shike.fasting.designSystem.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat

val LocalShikeColors = staticCompositionLocalOf { LightExtendedColors }

object ShikeThemeDefaults {
    val extendedColors: ShikeExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalShikeColors.current
}

@Composable
fun ShikeTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    useDynamicColor: Boolean = false,
    brandPalette: BrandPalette = BrandPalette.FOREST,
    fontScaleMultiplier: Float = 1.0f,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // Keep system status bar & gesture nav bar icon contrast synced only when darkTheme flips
    val view = LocalView.current
    if (!view.isInEditMode) {
        LaunchedEffect(darkTheme) {
            val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    val context = LocalContext.current
    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> when (brandPalette) {
            BrandPalette.FOREST -> if (darkTheme) ForestDarkColorScheme else ForestLightColorScheme
            BrandPalette.SAGE -> if (darkTheme) SageDarkColorScheme else SageLightColorScheme
            BrandPalette.TERRACOTTA -> if (darkTheme) TerracottaDarkColorScheme else TerracottaLightColorScheme
            BrandPalette.OCEAN -> if (darkTheme) OceanDarkColorScheme else OceanLightColorScheme
        }
    }

    val extended = extendedColorsFor(brandPalette, darkTheme)
    val currentDensity = LocalDensity.current
    val adjustedDensity = Density(
        density = currentDensity.density,
        fontScale = (currentDensity.fontScale * fontScaleMultiplier).coerceIn(0.85f, 1.45f)
    )

    CompositionLocalProvider(
        LocalShikeColors provides extended,
        LocalReducedMotion provides reducedMotion,
        LocalDensity provides adjustedDensity
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            typography = ShikeTypography,
            shapes = ShikeShapes,
            motionScheme = if (reducedMotion) MotionScheme.standard() else MotionScheme.expressive(),
            content = content
        )
    }
}
