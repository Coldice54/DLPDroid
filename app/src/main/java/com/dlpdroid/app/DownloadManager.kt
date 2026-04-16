package com.dlpdroid.app

import android.os.Environment
import android.util.Log
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

enum class DownloadFormat(val label: String, val ytdlpArgs: List<Pair<String, String>>) {
    BEST_VIDEO(
        "Best Video (MP4)",
        listOf("-f" to "bestvideo[ext=mp4]+bestaudio[ext=m4a]/best[ext=mp4]/best")
    ),
    VIDEO_720P(
        "720p Video",
        listOf("-f" to "bestvideo[height<=720][ext=mp4]+bestaudio[ext=m4a]/best[height<=720][ext=mp4]/best")
    ),
    VIDEO_480P(
        "480p Video",
        listOf("-f" to "bestvideo[height<=480][ext=mp4]+bestaudio[ext=m4a]/best[height<=480][ext=mp4]/best")
    ),
    AUDIO_ONLY(
        "Audio Only (MP3)",
        listOf(
            "-x" to "",
            "--audio-format" to "mp3",
            "--audio-quality" to "0"
        )
    );
}

data class DownloadProgress(
    val progress: Float = 0f,
    val etaSeconds: Long = 0,
    val status: DownloadStatus = DownloadStatus.IDLE,
    val message: String = ""
)

enum class DownloadStatus {
    IDLE,
    FETCHING_INFO,
    DOWNLOADING,
    COMPLETED,
    ERROR
}

class DownloadManager {

    companion object {
        private const val TAG = "DownloadManager"
        private const val PROCESS_ID = "dlpdroid_download"
    }

    private val _progress = MutableStateFlow(DownloadProgress())
    val progress: StateFlow<DownloadProgress> = _progress.asStateFlow()

    suspend fun download(url: String, format: DownloadFormat, downloadFolder: String) {
        withContext(Dispatchers.IO) {
            try {
                _progress.value = DownloadProgress(
                    status = DownloadStatus.FETCHING_INFO,
                    message = "Fetching video info…"
                )

                val dir = File(downloadFolder)
                if (!dir.exists()) {
                    dir.mkdirs()
                }

                val request = YoutubeDLRequest(url)
                request.addOption("-o", "${dir.absolutePath}/%(title)s.%(ext)s")
                request.addOption("--no-mtime")

                // Add format-specific options
                for ((key, value) in format.ytdlpArgs) {
                    if (value.isEmpty()) {
                        request.addOption(key)
                    } else {
                        request.addOption(key, value)
                    }
                }

                _progress.value = DownloadProgress(
                    status = DownloadStatus.DOWNLOADING,
                    message = "Starting download…"
                )

                Log.i(TAG, "Starting download: $url with format ${format.label}")

                YoutubeDL.getInstance().execute(
                    request,
                    PROCESS_ID
                ) { progress, etaInSeconds, _ ->
                    _progress.value = DownloadProgress(
                        progress = progress,
                        etaSeconds = etaInSeconds,
                        status = DownloadStatus.DOWNLOADING,
                        message = "Downloading… ${progress.toInt()}%"
                    )
                }

                _progress.value = DownloadProgress(
                    progress = 100f,
                    status = DownloadStatus.COMPLETED,
                    message = "Download complete!"
                )
                Log.i(TAG, "Download completed: $url")

            } catch (e: Exception) {
                Log.e(TAG, "Download failed", e)
                _progress.value = DownloadProgress(
                    status = DownloadStatus.ERROR,
                    message = "Error: ${e.message ?: "Download failed"}"
                )
            }
        }
    }

    fun cancelDownload() {
        try {
            YoutubeDL.getInstance().destroyProcessById(PROCESS_ID)
            _progress.value = DownloadProgress(
                status = DownloadStatus.IDLE,
                message = "Download cancelled"
            )
        } catch (e: Exception) {
            Log.w(TAG, "Cancel failed", e)
        }
    }

    fun reset() {
        _progress.value = DownloadProgress()
    }
}
