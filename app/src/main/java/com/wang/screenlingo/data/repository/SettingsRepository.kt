package com.wang.screenlingo.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.wang.screenlingo.data.model.DisplayMode
import com.wang.screenlingo.data.model.NormalizedRect
import com.wang.screenlingo.data.model.TranslationPreset
import com.wang.screenlingo.data.model.TranslationSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "screenlingo_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val AUTO_START = booleanPreferencesKey("auto_start_on_open")
        val SOURCE_LANG = stringPreferencesKey("source_lang")
        val TARGET_LANG = stringPreferencesKey("target_lang")
        val DISPLAY_MODE = stringPreferencesKey("display_mode")
        val PRESET = stringPreferencesKey("preset")
        val SHOW_BILINGUAL = booleanPreferencesKey("show_bilingual")
        val TAP_TO_COPY = booleanPreferencesKey("tap_to_copy")
        val SUBTITLE_OPACITY = floatPreferencesKey("subtitle_opacity")
        val SUBTITLE_FONT_SIZE = floatPreferencesKey("subtitle_font_size")
        val ROI_LEFT = floatPreferencesKey("roi_left")
        val ROI_TOP = floatPreferencesKey("roi_top")
        val ROI_RIGHT = floatPreferencesKey("roi_right")
        val ROI_BOTTOM = floatPreferencesKey("roi_bottom")
    }

    val settingsFlow: Flow<TranslationSettings> = context.dataStore.data.map { prefs ->
        TranslationSettings(
            autoStartOnOpen = prefs[Keys.AUTO_START] ?: true,
            sourceLang = prefs[Keys.SOURCE_LANG] ?: "auto",
            targetLang = prefs[Keys.TARGET_LANG] ?: "vi",
            displayMode = prefs[Keys.DISPLAY_MODE]?.let { name ->
                DisplayMode.entries.firstOrNull { it.name == name }
            } ?: DisplayMode.OVERLAY_REPLACE,
            preset = prefs[Keys.PRESET]?.let { name ->
                TranslationPreset.entries.firstOrNull { it.name == name }
            } ?: TranslationPreset.APP_READER,
            showBilingual = prefs[Keys.SHOW_BILINGUAL] ?: false,
            tapToCopy = prefs[Keys.TAP_TO_COPY] ?: true,
            subtitleOpacity = prefs[Keys.SUBTITLE_OPACITY] ?: 0.78f,
            subtitleFontSizeSp = prefs[Keys.SUBTITLE_FONT_SIZE] ?: 17f,
            roiRect = NormalizedRect(
                left = prefs[Keys.ROI_LEFT] ?: 0.06f,
                top = prefs[Keys.ROI_TOP] ?: 0.72f,
                right = prefs[Keys.ROI_RIGHT] ?: 0.94f,
                bottom = prefs[Keys.ROI_BOTTOM] ?: 0.93f
            )
        )
    }

    suspend fun updateAutoStart(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_START] = enabled }
    }

    suspend fun updateLanguages(source: String, target: String) {
        context.dataStore.edit {
            it[Keys.SOURCE_LANG] = source
            it[Keys.TARGET_LANG] = target
        }
    }

    suspend fun updateDisplayMode(mode: DisplayMode) {
        context.dataStore.edit { it[Keys.DISPLAY_MODE] = mode.name }
    }

    suspend fun applyPreset(preset: TranslationPreset) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PRESET] = preset.name
            when (preset) {
                TranslationPreset.APP_READER -> {
                    prefs[Keys.DISPLAY_MODE] = DisplayMode.OVERLAY_REPLACE.name
                }
                TranslationPreset.MOVIE_REALTIME -> {
                    prefs[Keys.DISPLAY_MODE] = DisplayMode.SUBTITLE_BAR.name
                }
                TranslationPreset.REGION_SELECT -> {
                    prefs[Keys.DISPLAY_MODE] = DisplayMode.ADJACENT_BOTTOM.name
                }
            }
        }
    }

    suspend fun updateShowBilingual(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_BILINGUAL] = enabled }
    }

    suspend fun updateTapToCopy(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TAP_TO_COPY] = enabled }
    }

    suspend fun updateSubtitleOpacity(opacity: Float) {
        context.dataStore.edit { it[Keys.SUBTITLE_OPACITY] = opacity.coerceIn(0.2f, 0.95f) }
    }

    suspend fun updateSubtitleFontSize(sizeSp: Float) {
        context.dataStore.edit { it[Keys.SUBTITLE_FONT_SIZE] = sizeSp.coerceIn(13f, 26f) }
    }

    suspend fun updateRoiRect(rect: NormalizedRect) {
        context.dataStore.edit {
            it[Keys.ROI_LEFT] = rect.left.coerceIn(0f, 0.9f)
            it[Keys.ROI_TOP] = rect.top.coerceIn(0f, 0.9f)
            it[Keys.ROI_RIGHT] = rect.right.coerceIn(0.1f, 1f)
            it[Keys.ROI_BOTTOM] = rect.bottom.coerceIn(0.1f, 1f)
        }
    }
}
