package com.example.data.transfer

import android.content.Context
import android.net.wifi.WifiManager
import android.text.format.Formatter
import com.example.data.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

class LocalTransferServer(private val context: Context) {

    private var serverSocket: ServerSocket? = null
    private val isRunning = AtomicBoolean(false)
    private var sharedVideos: List<VideoItem> = emptyList()

    fun getLocalIpAddress(): String {
        try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val wifiIp = wifiManager?.connectionInfo?.ipAddress ?: 0
            if (wifiIp != 0) {
                return Formatter.formatIpAddress(wifiIp)
            }
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (iface.isLoopback || !iface.isUp) continue
                val addresses = iface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val addr = addresses.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        return addr.hostAddress ?: "127.0.0.1"
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return "192.168.1.50"
    }

    suspend fun startServer(port: Int = 8080, videos: List<VideoItem>): String = withContext(Dispatchers.IO) {
        stopServer()
        sharedVideos = videos
        val server = ServerSocket(port)
        serverSocket = server
        isRunning.set(true)

        val ip = getLocalIpAddress()
        val serverUrl = "http://$ip:$port"

        Thread {
            while (isRunning.get() && !server.isClosed) {
                try {
                    val client = server.accept()
                    Thread { handleClient(client) }.start()
                } catch (e: Exception) {
                    if (!isRunning.get()) break
                }
            }
        }.start()

        serverUrl
    }

    fun stopServer() {
        isRunning.set(false)
        try {
            serverSocket?.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        serverSocket = null
    }

    private fun handleClient(socket: Socket) {
        try {
            socket.use { s ->
                val reader = s.getInputStream().bufferedReader()
                val line = reader.readLine() ?: return
                val parts = line.split(" ")
                if (parts.size < 2) return

                val method = parts[0]
                val path = parts[1]

                val out = BufferedOutputStream(s.getOutputStream())

                when {
                    path == "/api/files" -> {
                        // Return JSON array of shared files
                        val json = buildString {
                            append("[")
                            sharedVideos.forEachIndexed { idx, v ->
                                if (idx > 0) append(",")
                                append("""{"id":$idx,"title":"${escapeJson(v.title)}","size":${v.sizeBytes},"format":"${v.format}"}""")
                            }
                            append("]")
                        }
                        sendHttpResponse(out, 200, "OK", "application/json", json.toByteArray())
                    }
                    path.startsWith("/download") -> {
                        val idParam = path.substringAfter("id=", "0").substringBefore("&").toIntOrNull() ?: 0
                        val video = sharedVideos.getOrNull(idParam)
                        if (video != null) {
                            serveFile(out, video)
                        } else {
                            val notFound = "File not found"
                            sendHttpResponse(out, 404, "Not Found", "text/plain", notFound.toByteArray())
                        }
                    }
                    else -> {
                        // Serve Web Portal for easy browser download on any PC or phone
                        val html = buildWebPortalHtml(sharedVideos)
                        sendHttpResponse(out, 200, "OK", "text/html; charset=utf-8", html.toByteArray())
                    }
                }
            }
        } catch (e: Exception) {
            // Socket or client closed
        }
    }

    private fun serveFile(out: OutputStream, video: VideoItem) {
        val file = File(video.path)
        val fileLength = if (file.exists()) file.length() else video.sizeBytes
        val filename = "${video.title}.${video.format.lowercase()}"

        val header = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: video/mp4\r\n" +
                "Content-Length: $fileLength\r\n" +
                "Content-Disposition: attachment; filename=\"$filename\"\r\n" +
                "Connection: close\r\n\r\n"

        out.write(header.toByteArray())
        out.flush()

        if (file.exists()) {
            FileInputStream(file).use { fis ->
                val buffer = ByteArray(64 * 1024)
                var bytesRead: Int
                while (fis.read(buffer).also { bytesRead = it } != -1) {
                    out.write(buffer, 0, bytesRead)
                }
                out.flush()
            }
        }
    }

    private fun sendHttpResponse(out: OutputStream, code: Int, status: String, contentType: String, body: ByteArray) {
        val header = "HTTP/1.1 $code $status\r\n" +
                "Content-Type: $contentType\r\n" +
                "Content-Length: ${body.size}\r\n" +
                "Access-Control-Allow-Origin: *\r\n" +
                "Connection: close\r\n\r\n"
        out.write(header.toByteArray())
        out.write(body)
        out.flush()
    }

    private fun buildWebPortalHtml(videos: List<VideoItem>): String {
        return buildString {
            append("<!DOCTYPE html><html><head><meta charset='utf-8'><title>EvaPlayer Share</title>")
            append("<meta name='viewport' content='width=device-width, initial-scale=1'>")
            append("<style>body{background:#121212;color:#fff;font-family:sans-serif;padding:20px;}")
            append("h1{color:#00E676;}ul{list-style:none;padding:0;}")
            append("li{background:#1E1E1E;margin:10px 0;padding:15px;border-radius:8px;display:flex;justify-content:space-between;align-items:center;}")
            append("a{background:#00E676;color:#000;text-decoration:none;padding:8px 16px;border-radius:4px;font-weight:bold;}")
            append("</style></head><body>")
            append("<h1>EvaPlayer Wi-Fi Transfer</h1>")
            append("<p>Shared files (${videos.size}):</p><ul>")
            videos.forEachIndexed { index, item ->
                append("<li><span>${item.title} (${item.sizeFormatted})</span>")
                append("<a href='/download?id=$index' download>Download</a></li>")
            }
            append("</ul></body></html>")
        }
    }

    private fun escapeJson(str: String): String {
        return str.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ")
    }
}
