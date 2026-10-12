package com.example.data.repository

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.data.model.AudioItem
import com.example.data.model.BrowserFileItem
import com.example.data.model.FolderItem
import com.example.data.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MediaRepository(private val context: Context) {

    private val contentResolver: ContentResolver = context.contentResolver

    // Sample video list provided when the device/emulator has no media scanned yet
    private val sampleVideos = listOf(
        VideoItem(
            id = "sample_1",
            title = "Big Buck Bunny (Animation 4K)",
            path = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
            uriString = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
            durationMs = 596000L,
            sizeBytes = 158000000L,
            dateModified = System.currentTimeMillis() / 1000,
            folderName = "Demo Streams",
            folderPath = "online_demo",
            resolution = "1920x1080",
            format = "MP4",
            isStream = true
        ),
        VideoItem(
            id = "sample_2",
            title = "Elephants Dream (Open Movie)",
            path = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
            uriString = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
            durationMs = 653000L,
            sizeBytes = 142000000L,
            dateModified = System.currentTimeMillis() / 1000 - 3600,
            folderName = "Demo Streams",
            folderPath = "online_demo",
            resolution = "1920x1080",
            format = "MP4",
            isStream = true
        ),
        VideoItem(
            id = "sample_3",
            title = "Tears of Steel (Sci-Fi VFX)",
            path = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
            uriString = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
            durationMs = 734000L,
            sizeBytes = 168000000L,
            dateModified = System.currentTimeMillis() / 1000 - 7200,
            folderName = "Demo Streams",
            folderPath = "online_demo",
            resolution = "1920x1080",
            format = "MP4",
            isStream = true
        ),
        VideoItem(
            id = "sample_4",
            title = "Apple HLS Test Stream (Adaptive Live/VOD)",
            path = "https://devstreaming-cdn.apple.com/videos/streaming/examples/bipbop_4x3/bipbop_4x3_variant.m3u8",
            uriString = "https://devstreaming-cdn.apple.com/videos/streaming/examples/bipbop_4x3/bipbop_4x3_variant.m3u8",
            durationMs = 1800000L,
            sizeBytes = 85000000L,
            dateModified = System.currentTimeMillis() / 1000 - 10800,
            folderName = "Demo Streams",
            folderPath = "online_demo",
            resolution = "Multi-bitrate",
            format = "HLS",
            isStream = true
        ),
        VideoItem(
            id = "sample_5",
            title = "EvaPlayer Intro Video (Received Sample)",
            path = "/storage/emulated/0/Movies/EvaPlayer/Received/welcome_intro.mp4",
            uriString = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
            durationMs = 15000L,
            sizeBytes = 15000000L,
            dateModified = System.currentTimeMillis() / 1000 - 600,
            folderName = "Received",
            folderPath = "/storage/emulated/0/Movies/EvaPlayer/Received",
            resolution = "1280x720",
            format = "MP4",
            isStream = false
        )
    )

    private val sampleAudios = listOf(
        AudioItem(
            id = "sample_audio_1",
            title = "Inspiring Acoustic Journey",
            artist = "Eva Studio",
            album = "Eva Soundtracks Vol. 1",
            uriString = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
            path = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
            durationMs = 372000L,
            sizeBytes = 8900000L
        ),
        AudioItem(
            id = "sample_audio_2",
            title = "Electronic Sunset Vibes",
            artist = "Neon Dreamer",
            album = "Synthwave Memories",
            uriString = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
            path = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
            durationMs = 423000L,
            sizeBytes = 10100000L
        ),
        AudioItem(
            id = "sample_audio_3",
            title = "Piano Reverie",
            artist = "Clara Schumann",
            album = "Classical Masterpieces",
            uriString = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
            path = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
            durationMs = 346000L,
            sizeBytes = 7800000L
        )
    )

    suspend fun queryAllVideos(): List<VideoItem> = withContext(Dispatchers.IO) {
        val videoList = mutableListOf<VideoItem>()

        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_MODIFIED,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME
        )

        val sortOrder = "${MediaStore.Video.Media.DATE_MODIFIED} DESC"

        try {
            val cursor: Cursor? = contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )

            cursor?.use {
                val idCol = it.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = it.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val dataCol = it.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
                val durationCol = it.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = it.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val dateCol = it.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
                val bucketCol = it.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)

                while (it.moveToNext()) {
                    val id = it.getLong(idCol)
                    val name = it.getString(nameCol) ?: "Video_$id"
                    val path = it.getString(dataCol) ?: ""
                    val duration = it.getLong(durationCol)
                    val size = it.getLong(sizeCol)
                    val date = it.getLong(dateCol)
                    val bucketName = it.getString(bucketCol) ?: "Internal"

                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                    val folderPath = if (path.isNotEmpty()) {
                        File(path).parent ?: bucketName
                    } else bucketName

                    val format = name.substringAfterLast('.', "MP4").uppercase()

                    videoList.add(
                        VideoItem(
                            id = id.toString(),
                            title = name.substringBeforeLast('.'),
                            path = path,
                            uriString = uri.toString(),
                            durationMs = duration,
                            sizeBytes = size,
                            dateModified = date,
                            folderName = bucketName,
                            folderPath = folderPath,
                            format = format,
                            isStream = false
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // If local device has 0 videos, return sample videos so user can test all features
        if (videoList.isEmpty()) {
            sampleVideos
        } else {
            // Also append sample videos for rich demo experience
            videoList + sampleVideos
        }
    }

    suspend fun queryAllAudios(): List<AudioItem> = withContext(Dispatchers.IO) {
        val audioList = mutableListOf<AudioItem>()

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE
        )

        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        try {
            val cursor: Cursor? = contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                null,
                sortOrder
            )

            cursor?.use {
                val idCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val dataCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val durationCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)

                while (it.moveToNext()) {
                    val id = it.getLong(idCol)
                    val title = it.getString(titleCol) ?: "Track_$id"
                    val artist = it.getString(artistCol) ?: "Unknown Artist"
                    val album = it.getString(albumCol) ?: "Unknown Album"
                    val path = it.getString(dataCol) ?: ""
                    val duration = it.getLong(durationCol)
                    val size = it.getLong(sizeCol)

                    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)

                    audioList.add(
                        AudioItem(
                            id = id.toString(),
                            title = title,
                            artist = artist,
                            album = album,
                            uriString = uri.toString(),
                            path = path,
                            durationMs = duration,
                            sizeBytes = size
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        if (audioList.isEmpty()) {
            sampleAudios
        } else {
            audioList + sampleAudios
        }
    }

    suspend fun getFolders(videos: List<VideoItem>): List<FolderItem> = withContext(Dispatchers.Default) {
        val folderMap = mutableMapOf<String, MutableList<VideoItem>>()

        for (v in videos) {
            val folderKey = v.folderPath.ifEmpty { v.folderName }
            val list = folderMap.getOrPut(folderKey) { mutableListOf() }
            list.add(v)
        }

        folderMap.map { (path, items) ->
            val name = items.firstOrNull()?.folderName ?: File(path).name
            val isReceived = name.equals("Received", ignoreCase = true) || path.contains("Received")
            val receivedCount = if (isReceived) items.size else 0

            FolderItem(
                path = path,
                name = name,
                videoCount = items.size,
                totalSizeBytes = items.sumOf { it.sizeBytes },
                isReceived = isReceived,
                receivedCount = receivedCount
            )
        }.sortedByDescending { it.isReceived } // Received folder shown prominently or first
    }

    suspend fun listBrowserFiles(directoryPath: String): List<BrowserFileItem> = withContext(Dispatchers.IO) {
        val result = mutableListOf<BrowserFileItem>()
        var targetDir = File(directoryPath)

        if (!targetDir.exists() || !targetDir.isDirectory) {
            val internalRoot = Environment.getExternalStorageDirectory()
            if (internalRoot != null && internalRoot.exists() && internalRoot.isDirectory && internalRoot.absolutePath != directoryPath) {
                targetDir = internalRoot
            } else {
                targetDir = context.filesDir
            }
        }

        val files = targetDir.listFiles()
        if (files == null || files.isEmpty()) {
            // Provide simulated sample files for browser testing if folder is empty
            return@withContext listOf(
                BrowserFileItem(
                    path = "${targetDir.absolutePath}/Big_Buck_Bunny.mp4",
                    name = "Big_Buck_Bunny.mp4",
                    isDirectory = false,
                    sizeBytes = 158000000L,
                    dateModified = System.currentTimeMillis(),
                    mimeType = "video/mp4",
                    isVideo = true,
                    isAudio = false,
                    isSubtitle = false
                ),
                BrowserFileItem(
                    path = "${targetDir.absolutePath}/Elephants_Dream.mkv",
                    name = "Elephants_Dream.mkv",
                    isDirectory = false,
                    sizeBytes = 240000000L,
                    dateModified = System.currentTimeMillis() - 86400000L,
                    mimeType = "video/mkv",
                    isVideo = true,
                    isAudio = false,
                    isSubtitle = false
                ),
                BrowserFileItem(
                    path = "${targetDir.absolutePath}/Subtitles_EN.srt",
                    name = "Subtitles_EN.srt",
                    isDirectory = false,
                    sizeBytes = 25400L,
                    dateModified = System.currentTimeMillis() - 172800000L,
                    mimeType = "text/srt",
                    isVideo = false,
                    isAudio = false,
                    isSubtitle = true
                ),
                BrowserFileItem(
                    path = "${targetDir.absolutePath}/Eva_Acoustic_Melody.mp3",
                    name = "Eva_Acoustic_Melody.mp3",
                    isDirectory = false,
                    sizeBytes = 8400000L,
                    dateModified = System.currentTimeMillis() - 250000000L,
                    mimeType = "audio/mp3",
                    isVideo = false,
                    isAudio = true,
                    isSubtitle = false
                )
            )
        }

        for (f in files) {
            if (f.name.startsWith(".")) continue // Skip hidden dot files

            val name = f.name
            val ext = f.extension.lowercase()
            val isDirectory = f.isDirectory

            val isVideo = ext in listOf("mp4", "mkv", "avi", "webm", "ts", "flv", "mov", "wmv", "3gp", "m4v")
            val isAudio = ext in listOf("mp3", "aac", "wav", "flac", "ogg", "m4a", "opus", "wma")
            val isSubtitle = ext in listOf("srt", "ass", "ssa", "vtt", "sub")

            result.add(
                BrowserFileItem(
                    path = f.absolutePath,
                    name = name,
                    isDirectory = isDirectory,
                    sizeBytes = if (isDirectory) 0L else f.length(),
                    dateModified = f.lastModified(),
                    mimeType = when {
                        isVideo -> "video/$ext"
                        isAudio -> "audio/$ext"
                        isSubtitle -> "text/$ext"
                        else -> null
                    },
                    isVideo = isVideo,
                    isAudio = isAudio,
                    isSubtitle = isSubtitle
                )
            )
        }

        // Folders first, then alphabetically
        result.sortedWith(
            compareByDescending<BrowserFileItem> { it.isDirectory }
                .thenBy { it.name.lowercase() }
        )
    }

    fun getStorageRoots(): List<Pair<String, String>> {
        val roots = mutableListOf<Pair<String, String>>()
        roots.add(Pair("Internal Storage", Environment.getExternalStorageDirectory().absolutePath))

        // Check external dirs for SD card / OTG
        val extDirs = context.getExternalFilesDirs(null)
        if (extDirs.size > 1) {
            for (i in 1 until extDirs.size) {
                val f = extDirs[i] ?: continue
                val root = f.absolutePath.substringBefore("/Android")
                roots.add(Pair("SD Card $i", root))
            }
        }
        return roots
    }

    suspend fun deleteVideo(video: VideoItem): Boolean = withContext(Dispatchers.IO) {
        try {
            if (video.path.startsWith("http")) return@withContext true
            val file = File(video.path)
            if (file.exists()) {
                val deleted = file.delete()
                if (deleted) {
                    contentResolver.delete(
                        Uri.parse(video.uriString),
                        null,
                        null
                    )
                    return@withContext true
                }
            }
            contentResolver.delete(
                Uri.parse(video.uriString),
                null,
                null
            ) > 0
        } catch (e: Exception) {
            false
        }
    }

    /** Tries to delete every video directly. Returns (deleted, failed). */
    suspend fun deleteVideos(videos: List<VideoItem>): Pair<List<VideoItem>, List<VideoItem>> {
        val deleted = mutableListOf<VideoItem>()
        val failed = mutableListOf<VideoItem>()
        for (v in videos) {
            if (deleteVideo(v)) deleted.add(v) else failed.add(v)
        }
        return Pair(deleted, failed)
    }

    /**
     * Android 11+: one system confirmation dialog that deletes all given videos
     * (needed for files this app does not own, e.g. from Telegram or MovieBox).
     */
    fun createDeleteRequest(videos: List<VideoItem>): IntentSender? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val uris = videos.map { Uri.parse(it.uriString) }.filter { it.scheme == "content" }
        if (uris.isEmpty()) return null
        return try {
            MediaStore.createDeleteRequest(contentResolver, uris).intentSender
        } catch (e: Exception) {
            null
        }
    }

    suspend fun renameFile(oldPath: String, newName: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val oldFile = File(oldPath)
            if (!oldFile.exists()) return@withContext false
            val newFile = File(oldFile.parentFile, newName)
            oldFile.renameTo(newFile)
        } catch (e: Exception) {
            false
        }
    }
}
