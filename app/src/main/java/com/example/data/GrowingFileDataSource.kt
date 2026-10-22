package com.example.data

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import java.io.FileInputStream
import java.io.IOException
import java.io.InterruptedIOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.channels.FileChannel

/**
 * Reads a file that is still being downloaded by [UrlDownloads]. When the player catches up with
 * the download it waits (the player shows buffering) until more bytes arrive, so a video can be
 * watched at 30% while the rest is still downloading.
 *
 * URI form: evadl://<downloadId>/<file name>
 */
@UnstableApi
class GrowingFileDataSource : BaseDataSource(/* isNetwork = */ false) {

    companion object {
        const val SCHEME = "evadl"
    }

    private var uri: Uri? = null
    private var channel: FileChannel? = null
    private var pfd: android.os.ParcelFileDescriptor? = null
    private var raf: RandomAccessFile? = null
    private var downloadId = -1L
    private var position = 0L
    private var opened = false

    override fun open(dataSpec: DataSpec): Long {
        val u = dataSpec.uri
        uri = u
        transferInitializing(dataSpec)
        downloadId = u.host?.toLongOrNull() ?: throw IOException("Bad download uri")
        val item = UrlDownloads.get(downloadId) ?: throw IOException("Download not found")
        try {
            if (item.sdDoc != null) {
                val ctx = com.example.EvaPlayerApplication.appContext
                val p = ctx.contentResolver.openFileDescriptor(Uri.parse(item.sdDoc), "r")
                    ?: throw IOException("Cannot open file on SD card")
                pfd = p
                channel = FileInputStream(p.fileDescriptor).channel
            } else {
                val r = RandomAccessFile(item.path, "r")
                raf = r
                channel = r.channel
            }
        } catch (e: IOException) {
            throw e
        } catch (e: Exception) {
            throw IOException(e)
        }
        position = dataSpec.position
        opened = true
        transferStarted(dataSpec)
        val total = item.totalBytes
        return when {
            dataSpec.length != C.LENGTH_UNSET.toLong() -> dataSpec.length
            total > 0 -> (total - position).coerceAtLeast(0L)
            else -> C.LENGTH_UNSET.toLong()
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        val ch = channel ?: throw IOException("Not open")
        while (true) {
            val item = UrlDownloads.get(downloadId)
            val written = UrlDownloads.writtenBytes(downloadId)
            val avail = written - position
            if (avail > 0) {
                val n = minOf(length.toLong(), avail).toInt()
                val bb = ByteBuffer.wrap(buffer, offset, n)
                val read = ch.read(bb, position)
                if (read <= 0) {
                    Thread.sleep(100)
                    continue
                }
                position += read
                bytesTransferred(read)
                return read
            }
            // Nothing new on disk yet
            when {
                item == null -> throw IOException("Download was cancelled")
                item.isDone -> return C.RESULT_END_OF_INPUT
                item.isFailed -> throw IOException("Download failed")
            }
            try {
                Thread.sleep(150)
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                throw InterruptedIOException()
            }
        }
    }

    override fun getUri(): Uri? = uri

    override fun close() {
        uri = null
        try { channel?.close() } catch (_: Exception) { }
        try { raf?.close() } catch (_: Exception) { }
        try { pfd?.close() } catch (_: Exception) { }
        channel = null; raf = null; pfd = null
        if (opened) {
            opened = false
            transferEnded()
        }
    }
}

/** Sends evadl:// uris to [GrowingFileDataSource] and everything else to the normal data source. */
@UnstableApi
class RoutingDataSourceFactory(private val base: DataSource.Factory) : DataSource.Factory {
    override fun createDataSource(): DataSource = Routing(base.createDataSource())

    private class Routing(private val default: DataSource) : DataSource {
        private val growing = GrowingFileDataSource()
        private var active: DataSource = default

        override fun addTransferListener(transferListener: TransferListener) {
            default.addTransferListener(transferListener)
            growing.addTransferListener(transferListener)
        }

        override fun open(dataSpec: DataSpec): Long {
            active = if (dataSpec.uri.scheme == GrowingFileDataSource.SCHEME) growing else default
            return active.open(dataSpec)
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int = active.read(buffer, offset, length)
        override fun getUri(): Uri? = active.uri
        override fun getResponseHeaders(): Map<String, List<String>> = active.responseHeaders
        override fun close() { active.close() }
    }
}
