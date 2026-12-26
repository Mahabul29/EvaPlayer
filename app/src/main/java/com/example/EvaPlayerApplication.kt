package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import com.example.data.db.EvaDatabase
import com.example.data.repository.MediaRepository
import com.example.data.repository.PlaybackRepository
import com.example.data.repository.SettingsRepository

class EvaPlayerApplication : Application(), ImageLoaderFactory {

    lateinit var database: EvaDatabase
        private set

    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var mediaRepository: MediaRepository
        private set

    lateinit var playbackRepository: PlaybackRepository
        private set

    override fun onCreate() {
        super.onCreate()
        appContext = applicationContext
        database = EvaDatabase.getDatabase(this)
        settingsRepository = SettingsRepository(this)
        mediaRepository = MediaRepository(this)
        playbackRepository = PlaybackRepository(database.evaDao())

        createNotificationChannels()
        com.example.ads.initAdMob(this)
    }

    /** Lets Coil draw real thumbnails for video files (otherwise list tiles stay grey). */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .components { add(VideoFrameDecoder.Factory()) }
            .memoryCache {
                coil.memory.MemoryCache.Builder(this)
                    .maxSizePercent(0.25) // keep many thumbnails in RAM so scrolling back is instant
                    .build()
            }
            .crossfade(150)
            .build()

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                PLAYBACK_CHANNEL_ID,
                "CastPlayer Media Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows media controls for background video and music playback"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
            manager?.createNotificationChannel(
                NotificationChannel(
                    DOWNLOAD_CHANNEL_ID,
                    "CastPlayer Downloads",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "Progress of video downloads" }
            )
        }
    }

    companion object {
        const val PLAYBACK_CHANNEL_ID = "evaplayer_media_channel"
        const val DOWNLOAD_CHANNEL_ID = "evaplayer_download_channel"

        lateinit var appContext: android.content.Context
            private set
    }
}
