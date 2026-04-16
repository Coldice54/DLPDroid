package com.dlpdroid.app

import android.app.Application
import android.util.Log
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DLPDroidApp : Application() {

    companion object {
        private const val TAG = "DLPDroidApp"
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        try {
            YoutubeDL.getInstance().init(this)
            FFmpeg.getInstance().init(this)
            Log.i(TAG, "yt-dlp and FFmpeg initialized successfully")
        } catch (e: YoutubeDLException) {
            Log.e(TAG, "Failed to initialize yt-dlp", e)
        }

        // Update yt-dlp in background on launch
        appScope.launch {
            try {
                YoutubeDL.getInstance().updateYoutubeDL(
                    this@DLPDroidApp,
                    YoutubeDL.UpdateChannel.NIGHTLY
                )
                Log.i(TAG, "yt-dlp updated successfully")
            } catch (e: Exception) {
                Log.w(TAG, "yt-dlp update check failed (non-critical)", e)
            }
        }
    }
}
