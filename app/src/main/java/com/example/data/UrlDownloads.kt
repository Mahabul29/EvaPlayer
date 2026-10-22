package com.example.data

import android.app.DownloadManager
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Environment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.update

/**
 * Downloads for the URL player only. Uses Android's DownloadManager (background, notification,
 * resumable) and exposes live progress so the UI can show it.
 */
object UrlDownloads {

    data class Item(
        val id: Long,
        val url: String,
        val name: String,
        val path: String,
        val progress: Float = 0f,
        val status: Int = DownloadManager.STATUS_PENDING,
        val downloadedBytes: Long = 0L,
        val totalBytes: Long = -1L,
        val onSd: Boolean = false
    ) {
        val isActive: Boolean
            get() = status == DownloadManager.STATUS_PENDING ||
                status == DownloadManager.STATUS_RUNNING ||
                status == DownloadManager.STATUS_PAUSED
        val isDone: Boolean get() = status == DownloadManager.STATUS_SUCCESSFUL
        val isFailed: Boolean get() = status == DownloadManager.STATUS_FAILED
    }

    private val _items = MutableStateFlow<List<Item>>(emptyList())
    val items: StateFlow<List<Item>> = _items

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollJob: Job? = null

    // SD card downloads run in-app (DownloadManager cannot write to an SD card); they use negative ids.
    private val sdIds = AtomicLong(-1L)
    private val sdJobs = ConcurrentHashMap<Long, Job>()

    /** Returns an error message, or null when the download was queued. */
    fun start(context: Context, rawUrl: String, rawTitle: String, toSd: Boolean = false): String? {
        val app = context.applicationContext
        val url = rawUrl.trim()
        if (!(url.startsWith("http://") || url.startsWith("https://"))) {
            return "Enter a valid http/https link to download"
        }
        if (url.contains(".m3u8", ignoreCase = true)) return "Live / HLS streams can't be downloaded"
        if (_items.value.any { it.url == url && it.isActive }) return "This video is already downloading"

        var name = rawTitle.substringBefore('?').replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
        if (name.isBlank()) name = "video_${System.currentTimeMillis()}"
        if (!name.substringAfterLast('.', "").let { it.length in 2..4 }) name += ".mp4"

        // "Save to SD card" is on: stream the download straight into the chosen SD card folder
        if (toSd) {
            val tree = SdCardStorage.savedTree(app)
                ?: return "SD card folder not set. Choose an SD card folder first."
            return startOnSd(app, url, name, tree)
        }

        return try {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                "EvaPlayer/Downloads"
            )
            dir.mkdirs()
            val dest = File(dir, name)
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle(name)
                .setDescription("EvaPlayer download")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
                .setDestinationUri(Uri.fromFile(dest))
            val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val id = dm.enqueue(request)
            _items.value = listOf(Item(id = id, url = url, name = name, path = dest.absolutePath)) +
                _items.value.filter { it.id != id }
            ensurePolling(app, dm)
            null
        } catch (e: Exception) {
            "Could not start download"
        }
    }

    private fun startOnSd(app: Context, url: String, name: String, tree: Uri): String? {
        val doc = SdCardStorage.createFile(app, tree, name, SdCardStorage.mimeFor(name))
            ?: return "Could not create the file on the SD card"
        val id = sdIds.getAndDecrement()
        val folder = SdCardStorage.treePath(tree) ?: ""
        _items.update {
            listOf(Item(id = id, url = url, name = name, path = "$folder/$name", status = DownloadManager.STATUS_RUNNING, onSd = true)) + it
        }
        sdJobs[id] = scope.launch {
            var ok = false
            try {
                // Follow redirects ourselves (HttpURLConnection will not switch http -> https)
                var target = url
                var conn: HttpURLConnection? = null
                for (hop in 0..5) {
                    val c = URL(target).openConnection() as HttpURLConnection
                    c.connectTimeout = 15000
                    c.readTimeout = 30000
                    c.instanceFollowRedirects = false
                    c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) EvaPlayer")
                    c.connect()
                    val code = c.responseCode
                    if (code in 300..399) {
                        val loc = c.getHeaderField("Location")
                        c.disconnect()
                        if (loc.isNullOrBlank()) throw IOException("Bad redirect")
                        target = URL(URL(target), loc).toString()
                        continue
                    }
                    if (code !in 200..299) { c.disconnect(); throw IOException("HTTP $code") }
                    conn = c
                    break
                }
                val c = conn ?: throw IOException("Too many redirects")
                val total = c.contentLengthLong
                c.inputStream.use { input ->
                    val out = app.contentResolver.openOutputStream(doc, "w") ?: throw IOException("Cannot write")
                    out.use { o ->
                        val buf = ByteArray(64 * 1024)
                        var done = 0L
                        var lastUi = 0L
                        while (true) {
                            ensureActive()
                            val n = input.read(buf)
                            if (n < 0) break
                            o.write(buf, 0, n)
                            done += n
                            val now = System.currentTimeMillis()
                            if (now - lastUi > 400) {
                                lastUi = now
                                updateItem(id) {
                                    it.copy(
                                        downloadedBytes = done,
                                        totalBytes = total,
                                        progress = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
                                    )
                                }
                            }
                        }
                        o.flush()
                    }
                }
                c.disconnect()
                ok = true
            } catch (e: CancellationException) {
                SdCardStorage.deleteDocument(app, doc)
                throw e
            } catch (_: Exception) {
                ok = false
            }
            sdJobs.remove(id)
            if (ok) {
                updateItem(id) { it.copy(status = DownloadManager.STATUS_SUCCESSFUL, progress = 1f) }
                MediaScannerConnection.scanFile(app, arrayOf("$folder/$name"), null, null)
            } else {
                SdCardStorage.deleteDocument(app, doc)
                updateItem(id) { it.copy(status = DownloadManager.STATUS_FAILED) }
            }
        }
        return null
    }

    private fun updateItem(id: Long, f: (Item) -> Item) {
        _items.update { list -> list.map { if (it.id == id) f(it) else it } }
    }

    fun cancel(context: Context, id: Long) {
        if (id < 0) {
            sdJobs.remove(id)?.cancel()
            _items.update { list -> list.filter { it.id != id } }
            return
        }
        try {
            (context.applicationContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).remove(id)
        } catch (_: Exception) { }
        _items.value = _items.value.filter { it.id != id }
    }

    fun clearFinished() {
        _items.value = _items.value.filter { it.isActive }
    }

    private fun ensurePolling(app: Context, dm: DownloadManager) {
        if (pollJob?.isActive == true) return
        pollJob = scope.launch {
            while (_items.value.any { it.isActive }) {
                refresh(app, dm)
                delay(700)
            }
            refresh(app, dm)
        }
    }

    private fun refresh(app: Context, dm: DownloadManager) {
        val ids = _items.value.map { it.id }.filter { it > 0 }
        if (ids.isEmpty()) return
        data class Info(val status: Int, val done: Long, val total: Long)
        val infos = HashMap<Long, Info>()
        try {
            dm.query(DownloadManager.Query().setFilterById(*ids.toLongArray()))?.use { c ->
                val idCol = c.getColumnIndexOrThrow(DownloadManager.COLUMN_ID)
                val stCol = c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
                val doneCol = c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                val totCol = c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                while (c.moveToNext()) {
                    infos[c.getLong(idCol)] = Info(c.getInt(stCol), c.getLong(doneCol), c.getLong(totCol))
                }
            }
        } catch (_: Exception) { }
        if (infos.isEmpty()) return
        _items.update { list ->
            list.map { old ->
                val info = infos[old.id] ?: return@map old
                val prog = when {
                    info.status == DownloadManager.STATUS_SUCCESSFUL -> 1f
                    info.total > 0 -> (info.done.toFloat() / info.total).coerceIn(0f, 1f)
                    else -> 0f
                }
                if (info.status == DownloadManager.STATUS_SUCCESSFUL && !old.isDone) {
                    MediaScannerConnection.scanFile(app, arrayOf(old.path), null, null)
                }
                old.copy(status = info.status, downloadedBytes = info.done, totalBytes = info.total, progress = prog)
            }
        }
    }
}
