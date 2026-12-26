package com.example.data.transfer

import android.content.Context
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class RemoteFileItem(
    val id: Int,
    val title: String,
    val sizeBytes: Long,
    val format: String,
    val progress: Float = 0f,
    val speed: String = "",
    val receivedBytes: Long = 0L,
    val queued: Boolean = false,
    val isCompleted: Boolean = false,
    val isFailed: Boolean = false,
    val savedPath: String = ""
)

class TransferClient(private val context: Context) {

    private fun clean(baseUrl: String) = if (baseUrl.endsWith("/")) baseUrl.dropLast(1) else baseUrl

    /** Tells the other phone "I am here, my server is on [myPort]" so it can pull my files too. */
    suspend fun hello(baseUrl: String, myPort: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            val conn = URL("${clean(baseUrl)}/hello?port=$myPort").openConnection() as HttpURLConnection
            conn.connectTimeout = 4000
            conn.readTimeout = 4000
            try {
                conn.responseCode == 200
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            false
        }
    }

    suspend fun fetchRemoteFiles(baseUrl: String): List<RemoteFileItem> = withContext(Dispatchers.IO) {
        val url = URL("${clean(baseUrl)}/api/files")
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 5000
        conn.readTimeout = 5000
        conn.requestMethod = "GET"

        try {
            val response = conn.inputStream.bufferedReader().use { it.readText() }
            val jsonArray = JSONArray(response)
            val list = mutableListOf<RemoteFileItem>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    RemoteFileItem(
                        id = obj.getInt("id"),
                        title = obj.getString("title"),
                        sizeBytes = obj.optLong("size", 0L),
                        format = obj.optString("format", "mp4")
                    )
                )
            }
            list
        } finally {
            conn.disconnect()
        }
    }

    /** "movie.mkv" -> "movie (1).mkv" when a file with that name already exists. */
    private fun uniqueFile(dir: File, name: String): File {
        var f = File(dir, name)
        if (!f.exists()) return f
        val base = name.substringBeforeLast('.', name)
        val ext = name.substringAfterLast('.', "")
        var i = 1
        while (f.exists()) {
            f = File(dir, if (ext.isEmpty()) "$base ($i)" else "$base ($i).$ext")
            i++
        }
        return f
    }

    suspend fun downloadFile(
        baseUrl: String,
        fileItem: RemoteFileItem,
        onProgress: (progress: Float, speedStr: String, receivedBytes: Long) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        val url = URL("${clean(baseUrl)}/download?id=${fileItem.id}")
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 10000
        conn.readTimeout = 30000
        var destinationFile: File? = null

        try {
            if (conn.responseCode != 200) return@withContext null

            // Prefer Movies/CastPlayer/Received; fall back to the app's own folder if the system refuses writes
            val publicDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                "CastPlayer/Received"
            )
            // Never trust the name sent by the other phone: no folders, no odd characters
            val rawName = if (fileItem.format.isBlank()) fileItem.title else "${fileItem.title}.${fileItem.format.lowercase()}"
            val fileName = rawName.replace('/', '_').replace('\\', '_').trim().ifEmpty { "received_file" }

            val outputStream: FileOutputStream = try {
                publicDir.mkdirs()
                val f = uniqueFile(publicDir, fileName)
                destinationFile = f
                FileOutputStream(f)
            } catch (e: Exception) {
                val fallbackDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "Received")
                fallbackDir.mkdirs()
                val f = uniqueFile(fallbackDir, fileName)
                destinationFile = f
                FileOutputStream(f)
            }
            val inputStream = BufferedInputStream(conn.inputStream)

            val totalBytes = if (conn.contentLengthLong > 0) conn.contentLengthLong else fileItem.sizeBytes
            var bytesReadTotal = 0L
            val buffer = ByteArray(64 * 1024)
            var bytes: Int
            val startTime = System.currentTimeMillis()
            var lastUpdate = 0L

            outputStream.use { out ->
                inputStream.use { input ->
                    while (input.read(buffer).also { bytes = it } != -1) {
                        out.write(buffer, 0, bytes)
                        bytesReadTotal += bytes

                        val now = System.currentTimeMillis()
                        if (now - lastUpdate >= 150) {
                            lastUpdate = now
                            val elapsedSec = ((now - startTime) / 1000.0).coerceAtLeast(0.1)
                            val speedStr = String.format("%.1f MB/s", bytesReadTotal / elapsedSec / (1024 * 1024))
                            val prog = if (totalBytes > 0) (bytesReadTotal.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
                            onProgress(prog, speedStr, bytesReadTotal)
                        }
                    }
                    out.flush()
                }
            }

            if (totalBytes > 0 && bytesReadTotal < totalBytes) {
                // connection closed early
                destinationFile?.delete()
                null
            } else {
                destinationFile
            }
        } catch (e: Exception) {
            e.printStackTrace()
            try { destinationFile?.delete() } catch (_: Exception) { }
            null
        } finally {
            conn.disconnect()
        }
    }
}
