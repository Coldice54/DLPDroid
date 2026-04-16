package com.dlpdroid.app

import android.app.Application
import android.content.ClipboardManager
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(private val application: Application) : ViewModel() {

    private val settingsRepo = SettingsRepository(application)
    val downloadManager = DownloadManager()

    private val _url = MutableStateFlow("")
    val url: StateFlow<String> = _url.asStateFlow()

    private val _selectedFormat = MutableStateFlow(DownloadFormat.BEST_VIDEO)
    val selectedFormat: StateFlow<DownloadFormat> = _selectedFormat.asStateFlow()

    val downloadFolder = settingsRepo.downloadFolder.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        SettingsRepository.defaultDownloadFolder()
    )

    val clipboardAutoDetect = settingsRepo.clipboardAutoDetect.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        true
    )

    fun setUrl(url: String) {
        _url.value = url
    }

    fun setFormat(format: DownloadFormat) {
        _selectedFormat.value = format
    }

    fun setDownloadFolder(path: String) {
        viewModelScope.launch {
            settingsRepo.setDownloadFolder(path)
        }
    }

    fun setClipboardAutoDetect(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setClipboardAutoDetect(enabled)
        }
    }

    fun startDownload() {
        val currentUrl = _url.value.trim()
        if (currentUrl.isBlank()) return

        viewModelScope.launch {
            val folder = downloadFolder.first()
            downloadManager.download(currentUrl, _selectedFormat.value, folder)
        }
    }

    fun cancelDownload() {
        downloadManager.cancelDownload()
    }

    fun resetDownload() {
        downloadManager.reset()
    }

    fun checkClipboard() {
        viewModelScope.launch {
            if (!clipboardAutoDetect.first()) return@launch
            if (_url.value.isNotBlank()) return@launch

            val clipboard = application.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = clipboard.primaryClip
            if (clip != null && clip.itemCount > 0) {
                val text = clip.getItemAt(0).text?.toString() ?: return@launch
                if (isYouTubeUrl(text)) {
                    _url.value = text
                }
            }
        }
    }

    companion object {
        private val YOUTUBE_REGEX = Regex(
            """(https?://)?(www\.)?(youtube\.com|youtu\.be|m\.youtube\.com)/?\S*"""
        )

        fun isYouTubeUrl(text: String): Boolean {
            return YOUTUBE_REGEX.containsMatchIn(text.trim())
        }

        fun extractUrl(sharedText: String): String {
            val match = YOUTUBE_REGEX.find(sharedText.trim())
            return match?.value ?: sharedText.trim()
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(application) as T
        }
    }
}
