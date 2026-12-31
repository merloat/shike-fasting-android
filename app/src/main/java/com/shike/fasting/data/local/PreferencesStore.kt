package com.shike.fasting.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shike.fasting.designSystem.theme.BrandPalette
import com.shike.fasting.designSystem.theme.ThemeMode
import com.shike.fasting.domain.model.ClockFormat
import com.shike.fasting.domain.model.VolumeUnit
import com.shike.fasting.domain.model.WeightUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.shikeDataStore: DataStore<Preferences> by preferencesDataStore(name = "shike_prefs")

data class QuickPrefsSnapshot(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false,
    val brandPalette: BrandPalette = BrandPalette.FOREST,
    val fontScaleMultiplier: Float = 1.0f,
    val reducedMotion: Boolean = false,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val volumeUnit: VolumeUnit = VolumeUnit.ML,
    val clockFormat: ClockFormat = ClockFormat.H24,
    val waterGoalMl: Int = 1800,
    val favoriteCupMl: Int = 250,
    val hideWeightNumbers: Boolean = false,
    val hideSensitiveNotifications: Boolean = true,
    val biometricLockEnabled: Boolean = false,
    val ongoingTimerNotificationEnabled: Boolean = false,
    val dndEnabled: Boolean = true,
    val dndStartMinute: Int = 22 * 60 + 30,
    val dndEndMinute: Int = 7 * 60 + 30,
    val articleFontScale: Float = 1.0f,
    val articleDarkReader: Boolean = false,
    val healthConnectSyncEnabled: Boolean = false
)

class PreferencesStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val BRAND_PALETTE = stringPreferencesKey("brand_palette")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val WEIGHT_UNIT = stringPreferencesKey("weight_unit")
        val VOLUME_UNIT = stringPreferencesKey("volume_unit")
        val CLOCK_FORMAT = stringPreferencesKey("clock_format")
        val WATER_GOAL_ML = intPreferencesKey("water_goal_ml")
        val FAVORITE_CUP_ML = intPreferencesKey("favorite_cup_ml")
        val HIDE_WEIGHT = booleanPreferencesKey("hide_weight")
        val HIDE_SENSITIVE_NOTIF = booleanPreferencesKey("hide_sensitive_notif")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val ONGOING_TIMER_NOTIF = booleanPreferencesKey("ongoing_timer_notif")
        val DND_ENABLED = booleanPreferencesKey("dnd_enabled")
        val DND_START_MIN = intPreferencesKey("dnd_start_min")
        val DND_END_MIN = intPreferencesKey("dnd_end_min")
        val ARTICLE_FONT_SCALE = floatPreferencesKey("article_font_scale")
        val ARTICLE_DARK_READER = booleanPreferencesKey("article_dark_reader")
        val HEALTH_CONNECT_SYNC = booleanPreferencesKey("health_connect_sync")
    }

    val prefsFlow: Flow<QuickPrefsSnapshot> = context.shikeDataStore.data.map { p ->
        QuickPrefsSnapshot(
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
            useDynamicColor = p[Keys.DYNAMIC_COLOR] ?: false,
            brandPalette = runCatching { BrandPalette.valueOf(p[Keys.BRAND_PALETTE] ?: "FOREST") }.getOrDefault(BrandPalette.FOREST),
            fontScaleMultiplier = p[Keys.FONT_SCALE] ?: 1.0f,
            reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
            weightUnit = runCatching { WeightUnit.valueOf(p[Keys.WEIGHT_UNIT] ?: "KG") }.getOrDefault(WeightUnit.KG),
            volumeUnit = runCatching { VolumeUnit.valueOf(p[Keys.VOLUME_UNIT] ?: "ML") }.getOrDefault(VolumeUnit.ML),
            clockFormat = runCatching { ClockFormat.valueOf(p[Keys.CLOCK_FORMAT] ?: "H24") }.getOrDefault(ClockFormat.H24),
            waterGoalMl = p[Keys.WATER_GOAL_ML] ?: 1800,
            favoriteCupMl = p[Keys.FAVORITE_CUP_ML] ?: 250,
            hideWeightNumbers = p[Keys.HIDE_WEIGHT] ?: false,
            hideSensitiveNotifications = p[Keys.HIDE_SENSITIVE_NOTIF] ?: true,
            biometricLockEnabled = p[Keys.BIOMETRIC_LOCK] ?: false,
            ongoingTimerNotificationEnabled = p[Keys.ONGOING_TIMER_NOTIF] ?: false,
            dndEnabled = p[Keys.DND_ENABLED] ?: true,
            dndStartMinute = p[Keys.DND_START_MIN] ?: (22 * 60 + 30),
            dndEndMinute = p[Keys.DND_END_MIN] ?: (7 * 60 + 30),
            articleFontScale = p[Keys.ARTICLE_FONT_SCALE] ?: 1.0f,
            articleDarkReader = p[Keys.ARTICLE_DARK_READER] ?: false,
            healthConnectSyncEnabled = p[Keys.HEALTH_CONNECT_SYNC] ?: false
        )
    }

    suspend fun update(block: (QuickPrefsSnapshot) -> QuickPrefsSnapshot) {
        context.shikeDataStore.edit { p ->
            val current = QuickPrefsSnapshot(
                onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
                themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
                useDynamicColor = p[Keys.DYNAMIC_COLOR] ?: false,
                brandPalette = runCatching { BrandPalette.valueOf(p[Keys.BRAND_PALETTE] ?: "FOREST") }.getOrDefault(BrandPalette.FOREST),
                fontScaleMultiplier = p[Keys.FONT_SCALE] ?: 1.0f,
                reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
                weightUnit = runCatching { WeightUnit.valueOf(p[Keys.WEIGHT_UNIT] ?: "KG") }.getOrDefault(WeightUnit.KG),
                volumeUnit = runCatching { VolumeUnit.valueOf(p[Keys.VOLUME_UNIT] ?: "ML") }.getOrDefault(VolumeUnit.ML),
                clockFormat = runCatching { ClockFormat.valueOf(p[Keys.CLOCK_FORMAT] ?: "H24") }.getOrDefault(ClockFormat.H24),
                waterGoalMl = p[Keys.WATER_GOAL_ML] ?: 1800,
                favoriteCupMl = p[Keys.FAVORITE_CUP_ML] ?: 250,
                hideWeightNumbers = p[Keys.HIDE_WEIGHT] ?: false,
                hideSensitiveNotifications = p[Keys.HIDE_SENSITIVE_NOTIF] ?: true,
                biometricLockEnabled = p[Keys.BIOMETRIC_LOCK] ?: false,
                ongoingTimerNotificationEnabled = p[Keys.ONGOING_TIMER_NOTIF] ?: false,
                dndEnabled = p[Keys.DND_ENABLED] ?: true,
                dndStartMinute = p[Keys.DND_START_MIN] ?: (22 * 60 + 30),
                dndEndMinute = p[Keys.DND_END_MIN] ?: (7 * 60 + 30),
                articleFontScale = p[Keys.ARTICLE_FONT_SCALE] ?: 1.0f,
                articleDarkReader = p[Keys.ARTICLE_DARK_READER] ?: false,
                healthConnectSyncEnabled = p[Keys.HEALTH_CONNECT_SYNC] ?: false
            )
            val next = block(current)
            p[Keys.ONBOARDING_COMPLETED] = next.onboardingCompleted
            p[Keys.THEME_MODE] = next.themeMode.name
            p[Keys.DYNAMIC_COLOR] = next.useDynamicColor
            p[Keys.BRAND_PALETTE] = next.brandPalette.name
            p[Keys.FONT_SCALE] = next.fontScaleMultiplier
            p[Keys.REDUCED_MOTION] = next.reducedMotion
            p[Keys.WEIGHT_UNIT] = next.weightUnit.name
            p[Keys.VOLUME_UNIT] = next.volumeUnit.name
            p[Keys.CLOCK_FORMAT] = next.clockFormat.name
            p[Keys.WATER_GOAL_ML] = next.waterGoalMl.coerceIn(500, 5000)
            p[Keys.FAVORITE_CUP_ML] = next.favoriteCupMl.coerceIn(50, 1000)
            p[Keys.HIDE_WEIGHT] = next.hideWeightNumbers
            p[Keys.HIDE_SENSITIVE_NOTIF] = next.hideSensitiveNotifications
            p[Keys.BIOMETRIC_LOCK] = next.biometricLockEnabled
            p[Keys.ONGOING_TIMER_NOTIF] = next.ongoingTimerNotificationEnabled
            p[Keys.DND_ENABLED] = next.dndEnabled
            p[Keys.DND_START_MIN] = next.dndStartMinute
            p[Keys.DND_END_MIN] = next.dndEndMinute
            p[Keys.ARTICLE_FONT_SCALE] = next.articleFontScale.coerceIn(0.85f, 1.4f)
            p[Keys.ARTICLE_DARK_READER] = next.articleDarkReader
            p[Keys.HEALTH_CONNECT_SYNC] = next.healthConnectSyncEnabled
        }
    }
}
