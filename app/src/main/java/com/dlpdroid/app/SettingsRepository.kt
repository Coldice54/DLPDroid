package com.dlpdroid.app

import android.content.Context
import android.os.Environment
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

object SettingsKeys {
    val DOWNLOAD_FOLDER = stringPreferencesKey("download_folder")
    val CLIPBOARD_AUTO_DETECT = booleanPreferencesKey("clipboard_auto_detect")
}

class SettingsRepository(private val context: Context) {

    companion object {
        fun defaultDownloadFolder(): String {
            return File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "DLPDroid"
            ).absolutePath
        }
    }

    val downloadFolder: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[SettingsKeys.DOWNLOAD_FOLDER] ?: defaultDownloadFolder()
    }

    val clipboardAutoDetect: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[SettingsKeys.CLIPBOARD_AUTO_DETECT] ?: true
    }

    suspend fun setDownloadFolder(path: String) {
        context.dataStore.edit { prefs ->
            prefs[SettingsKeys.DOWNLOAD_FOLDER] = path
        }
    }

    suspend fun setClipboardAutoDetect(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[SettingsKeys.CLIPBOARD_AUTO_DETECT] = enabled
        }
    }
}
