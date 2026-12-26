package com.example.data

import android.app.DownloadManager
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Environment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Downloads for the URL player. The app writes the file itself (phone storage or SD card) so the
 * video can be PLAYED WHILE IT IS STILL DOWNLOADING: the player reads the growing file through
 * [GrowingFileDataSource] and simply waits when it catches up with the download.
 *
 * Downloads retry (and resume with HTTP Range) on network errors, and [DownloadService] keeps the
 * process alive with a notification while anything is downloading.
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
        val onSd: Boolean = false,
        /** content:// document of the partial file when saving to the SD card. */
        val sdDoc: String? = null
    ) {
        val isActive: Boolean
            get() = status == DownloadManager.STATUS_PENDING ||
                status == DownloadManager.STATUS_RUNNING ||
                status == DownloadManager.STATUS_PAUSED
        val isDone: Boolean get() = status == DownloadManager.STATUS_SUCCESSFUL
        val isFailed: Boolean get() = status == DownloadManager.STATUS_FAILED

        /** Enough data is on disk to start playing (about 1 MB). */
        val canPlayNow: Boolean get() = isDone || (isActive && downloadedBytes >= 1_000_000L)
    }

    private val _items = MutableStateFlow<List<Item>>(emptyList())
    val items: StateFlow<List<Item>> = _items

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val ids = AtomicLong(1L)
    private val jobs = ConcurrentHashMap<Long, Job>()

    /** Exact bytes written so far (updated on every write, the UI list is throttled). */
    private val liveBytes = ConcurrentHashMap<Long, AtomicLong>()

    fun get(id: Long): Item? = _items.value.firstOrNull { it.id == id }

    fun writtenBytes(id: Long): Long = liveBytes[id]?.get() ?: get(id)?.downloadedBytes ?: 0L

    /** Uri the player uses to read a (partial) download, see [GrowingFileDataSource]. */
    fun playbackUri(item: Item): Uri =
        Uri.Builder().scheme(GrowingFileDataSource.SCHEME).authority(item.id.toString()).appendPath(item.name).build()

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

        val id = ids.getAndIncrement()
        return try {
            if (toSd) {
                val tree = SdCardStorage.savedTree(app)
                    ?: return "SD card folder not set. Choose an SD card folder first."
                val doc = SdCardStorage.createFile(app, tree, name, SdCardStorage.mimeFor(name))
                    ?: return "Could not create the file on the SD card"
                val folder = SdCardStorage.treePath(tree) ?: ""
                val item = Item(
                    id = id, url = url, name = name, path = "$folder/$name",
                    status = DownloadManager.STATUS_PENDING, onSd = true, sdDoc = doc.toString()
                )
                _items.update { listOf(item) + it }
                launchJob(app, item) { append -> app.contentResolver.openOutputStream(doc, if (append) "wa" else "w") }
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                    "CastPlayer/Downloads"
                )
                dir.mkdirs()
                val dest = uniqueFile(dir, name)
                val item = Item(id = id, url = url, name = dest.name, path = dest.absolutePath)
                _items.update { listOf(item) + it }
                launchJob(app, item) { append -> FileOutputStream(dest, append) }
            }
            DownloadService.start(app)
            null
        } catch (e: Exception) {
            "Could not start download"
        }
    }

    private fun uniqueFile(dir: File, name: String): File {
        var f = File(dir, name)
        if (!f.exists()) return f
        val base = name.substringBeforeLast('.', name)
        val ext = name.substringAfterLast('.', "")
        var n = 1
        while (f.exists()) {
            f = File(dir, if (ext.isEmpty()) "$base ($n)" else "$base ($n).$ext")
            n++
        }
        return f
    }

    private fun launchJob(app: Context, item: Item, openOut: (append: Boolean) -> OutputStream?) {
        val id = item.id
        val counter = AtomicLong(0L).also { liveBytes[id] = it }
        jobs[id] = scope.launch {
            var ok = false
            var attempts = 0
            var total = -1L
            updateItem(id) { it.copy(status = DownloadManager.STATUS_RUNNING) }
            try {
                while (true) {
                    ensureActive()
                    try {
                        total = downloadOnce(item.url, counter.get(), total, openOut, counter) { done, tot ->
                            updateItem(id) {
                                it.copy(
                                    status = DownloadManager.STATUS_RUNNING,
                                    downloadedBytes = done,
                                    totalBytes = tot,
                                    progress = if (tot > 0) (done.toFloat() / tot).coerceIn(0f, 1f) else 0f
                                )
                            }
                        }
                        ok = true
                        break
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        // Lost connection / server hiccup: wait and resume from where we stopped
                        if (total > 0 && counter.get() >= total) { ok = true; break }
                        if (++attempts > 8) throw e
                        updateItem(id) { it.copy(status = DownloadManager.STATUS_PAUSED) }
                        delay(3000L * attempts)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ok = false
            }
            jobs.remove(id)
            if (ok) {
                updateItem(id) {
                    it.copy(
                        status = DownloadManager.STATUS_SUCCESSFUL,
                        progress = 1f,
                        downloadedBytes = counter.get(),
                        totalBytes = if (it.totalBytes > 0) it.totalBytes else counter.get()
                    )
                }
                MediaScannerConnection.scanFile(app, arrayOf(item.path), null, null)
            } else {
                updateItem(id) { it.copy(status = DownloadManager.STATUS_FAILED) }
            }
        }
    }

    /**
     * One HTTP attempt, starting at byte [offset] (Range request when > 0).
     * Returns the total size when known (or -1).
     */
    private suspend fun downloadOnce(
        url: String,
        offset: Long,
        knownTotal: Long,
        openOut: (append: Boolean) -> OutputStream?,
        counter: AtomicLong,
        onProgress: (done: Long, total: Long) -> Unit
    ): Long {
        // Follow redirects ourselves (HttpURLConnection will not switch http -> https)
        var target = url
        var conn: HttpURLConnection? = null
        for (hop in 0..5) {
            val c = URL(target).openConnection() as HttpURLConnection
            c.connectTimeout = 15000
            c.readTimeout = 30000
            c.instanceFollowRedirects = false
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) CastPlayer")
            if (offset > 0) c.setRequestProperty("Range", "bytes=$offset-")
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
        // 206 = server honoured the Range request. 200 = it sent the whole file again, so start over.
        val resumed = offset > 0 && c.responseCode == 206
        val startAt = if (resumed) offset else 0L
        val total = when {
            resumed -> {
                val cr = c.getHeaderField("Content-Range") // bytes 100-999/1000
                cr?.substringAfter('/', "")?.toLongOrNull() ?: if (knownTotal > 0) knownTotal else -1L
            }
            else -> c.contentLengthLong
        }
        counter.set(startAt)
        try {
            c.inputStream.use { input ->
                val out = openOut(resumed) ?: throw IOException("Cannot write")
                out.use { o ->
                    val buf = ByteArray(64 * 1024)
                    var lastUi = 0L
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        o.write(buf, 0, n)
                        val done = counter.addAndGet(n.toLong())
                        val now = System.currentTimeMillis()
                        if (now - lastUi > 400) {
                            lastUi = now
                            onProgress(done, total)
                        }
                    }
                    o.flush()
                }
            }
        } finally {
            c.disconnect()
        }
        if (total > 0 && counter.get() < total) throw IOException("Connection closed early")
        onProgress(counter.get(), total)
        return total
    }

    private fun updateItem(id: Long, f: (Item) -> Item) {
        _items.update { list -> list.map { if (it.id == id) f(it) else it } }
    }

    fun cancel(context: Context, id: Long) {
        val item = get(id)
        jobs.remove(id)?.cancel()
        _items.update { list -> list.filter { it.id != id } }
        liveBytes.remove(id)
        // Remove the unfinished file
        if (item != null && !item.isDone) {
            try {
                if (item.sdDoc != null) SdCardStorage.deleteDocument(context.applicationContext, Uri.parse(item.sdDoc))
                else File(item.path).delete()
            } catch (_: Exception) { }
        }
    }

    fun clearFinished() {
        _items.value = _items.value.filter { it.isActive }
    }
}
