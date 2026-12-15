package com.wang.screenlingo.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wang.screenlingo.ScreenLingoApp
import com.wang.screenlingo.data.model.DisplayMode
import com.wang.screenlingo.data.model.TranslationPreset
import com.wang.screenlingo.data.model.TranslationSettings
import com.wang.screenlingo.service.ScreenTranslationService
import com.wang.screenlingo.translation.MlKitTranslationEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = (application as ScreenLingoApp).settingsRepository
    private val mlKitEngine = MlKitTranslationEngine()

    val settings: StateFlow<TranslationSettings> = repo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TranslationSettings())

    val isServiceRunning: StateFlow<Boolean> = ScreenTranslationService.isRunning

    private val _downloadedLanguages = MutableStateFlow<Set<String>>(emptySet())
    val downloadedLanguages: StateFlow<Set<String>> = _downloadedLanguages.asStateFlow()

    private val _downloadingCode = MutableStateFlow<String?>(null)
    val downloadingCode: StateFlow<String?> = _downloadingCode.asStateFlow()

    init {
        refreshDownloadedModels()
    }

    fun refreshDownloadedModels() {
        viewModelScope.launch {
            runCatching { mlKitEngine.getDownloadedLanguageCodes() }
                .onSuccess { _downloadedLanguages.value = it }
        }
    }

    fun downloadLanguageModel(code: String) {
        viewModelScope.launch {
            _downloadingCode.value = code
            runCatching { mlKitEngine.downloadLanguageModel(code) }
            refreshDownloadedModels()
            _downloadingCode.value = null
        }
    }

    fun setAutoStart(enabled: Boolean) {
        viewModelScope.launch { repo.updateAutoStart(enabled) }
    }

    fun setSourceLanguage(code: String) {
        viewModelScope.launch { repo.updateLanguages(code, settings.value.targetLang) }
    }

    fun setTargetLanguage(code: String) {
        viewModelScope.launch { repo.updateLanguages(settings.value.sourceLang, code) }
    }

    fun swapLanguages() {
        val src = settings.value.sourceLang
        val tgt = settings.value.targetLang
        if (src == "auto") return
        viewModelScope.launch { repo.updateLanguages(tgt, src) }
    }

    fun applyPreset(preset: TranslationPreset) {
        viewModelScope.launch { repo.applyPreset(preset) }
    }

    fun setDisplayMode(mode: DisplayMode) {
        viewModelScope.launch { repo.updateDisplayMode(mode) }
    }

    fun setShowBilingual(enabled: Boolean) {
        viewModelScope.launch { repo.updateShowBilingual(enabled) }
    }

    fun setTapToCopy(enabled: Boolean) {
        viewModelScope.launch { repo.updateTapToCopy(enabled) }
    }

    fun setSubtitleOpacity(opacity: Float) {
        viewModelScope.launch { repo.updateSubtitleOpacity(opacity) }
    }

    fun setSubtitleFontSize(sizeSp: Float) {
        viewModelScope.launch { repo.updateSubtitleFontSize(sizeSp) }
    }

    override fun onCleared() {
        mlKitEngine.close()
        super.onCleared()
    }
}
