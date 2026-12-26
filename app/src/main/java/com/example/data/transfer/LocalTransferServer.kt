package com.example.data.transfer

import android.content.Context
import android.net.wifi.WifiManager
import android.text.format.Formatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

enum class OfferState { WAITING, SENDING, DONE, FAILED }

/** One file this phone is offering to the other phone, plus how far the other phone has pulled it. */
data class Offer(
    val id: Int,
    val item: ShareItem,
    val state: OfferState = OfferState.WAITING,
    val sentBytes: Long = 0L,
    val speedBps: Double = 0.0
) {
    val progress: Float
        get() = when {
            state == OfferState.DONE -> 1f
            item.sizeBytes > 0 -> (sentBytes.toFloat() / item.sizeBytes).coerceIn(0f, 1f)
            else -> 0f
        }
}

/**
 * Tiny HTTP server. Both phones run one: whatever a phone offers is pulled by the other phone.
 *  GET /api/files        -> JSON list of offered files
 *  GET /download?id=N    -> the file (progress is tracked per offer)
 *  GET /hello?port=P     -> the other phone says "I am here, my server is on port P"
 */
class LocalTransferServer(private val context: Context) {

    private var serverSocket: ServerSocket? = null
    private val isRunning = AtomicBoolean(false)
    private val nextId = AtomicInteger(0)

    private val _offers = MutableStateFlow<List<Offer>>(emptyList())
    val offers: StateFlow<List<Offer>> = _offers.asStateFlow()

    /** Called (on a server thread) when the other phone says hello. */
    @Volatile
    var onPeerHello: ((host: String, port: Int) -> Unit)? = null

    // ------------------------------------------------------------------ offers

    /** Offers [items]. A file that is already offered gets a fresh offer, i.e. it is "sent again". */
    fun submit(items: List<ShareItem>) {
        _offers.update { current ->
            var list = current
            for (item in items) {
                val existing = list.firstOrNull { it.item.key == item.key }
                list = if (existing != null) {
                    list.map { if (it.id == existing.id) Offer(nextId.getAndIncrement(), item) else it }
                } else {
                    list + Offer(nextId.getAndIncrement(), item)
                }
            }
            list
        }
    }

    /** Send one finished (or failed) file again: it gets a new id so the other phone downloads it again. */
    fun resend(offerId: Int) {
        _offers.update { current ->
            current.map { if (it.id == offerId) Offer(nextId.getAndIncrement(), it.item) else it }
        }
    }

    fun clearOffers() {
        _offers.value = emptyList()
    }

    private fun patch(id: Int, change: (Offer) -> Offer) {
        _offers.update { list -> list.map { if (it.id == id) change(it) else it } }
    }

    // ------------------------------------------------------------------ server

    fun getLocalIpAddress(): String {
        try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            @Suppress("DEPRECATION")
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

    suspend fun startServer(port: Int = 8080): String = withContext(Dispatchers.IO) {
        stopServer()
        // Use the preferred port, or the next free one if it is busy
        var server: ServerSocket? = null
        var chosenPort = port
        for (candidate in port..(port + 10)) {
            try {
                server = ServerSocket(candidate)
                chosenPort = candidate
                break
            } catch (e: Exception) {
                // port busy, try next
            }
        }
        val activeServer: ServerSocket = server ?: throw java.io.IOException("No free port available")
        serverSocket = activeServer
        isRunning.set(true)

        val ip = getLocalIpAddress()
        val serverUrl = "http://$ip:$chosenPort"

        Thread {
            while (isRunning.get() && !activeServer.isClosed) {
                try {
                    val client = activeServer.accept()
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

                val path = parts[1]
                val out = BufferedOutputStream(s.getOutputStream())

                when {
                    path.startsWith("/api/files") -> {
                        val json = buildString {
                            append("[")
                            _offers.value.forEachIndexed { idx, o ->
                                if (idx > 0) append(",")
                                append("""{"id":${o.id},"title":"${escapeJson(o.item.baseName)}","size":${o.item.sizeBytes},"format":"${escapeJson(o.item.extension)}"}""")
                            }
                            append("]")
                        }
                        sendHttpResponse(out, 200, "OK", "application/json", json.toByteArray())
                    }
                    path.startsWith("/hello") -> {
                        val port = path.substringAfter("port=", "").substringBefore("&").toIntOrNull()
                        val host = s.inetAddress?.hostAddress
                        if (port != null && host != null) {
                            sendHttpResponse(out, 200, "OK", "text/plain", "ok".toByteArray())
                            onPeerHello?.invoke(host, port)
                        } else {
                            sendHttpResponse(out, 400, "Bad Request", "text/plain", "bad hello".toByteArray())
                        }
                    }
                    path.startsWith("/download") -> {
                        val idParam = path.substringAfter("id=", "-1").substringBefore("&").toIntOrNull() ?: -1
                        val offer = _offers.value.firstOrNull { it.id == idParam }
                        if (offer != null) {
                            serveFile(out, offer)
                        } else {
                            sendHttpResponse(out, 404, "Not Found", "text/plain", "File not found".toByteArray())
                        }
                    }
                    else -> {
                        // Web page so any browser on the same network can also download the files
                        val html = buildWebPortalHtml(_offers.value)
                        sendHttpResponse(out, 200, "OK", "text/html; charset=utf-8", html.toByteArray())
                    }
                }
            }
        } catch (e: Exception) {
            // Socket or client closed
        }
    }

    private fun openStream(item: ShareItem): java.io.InputStream? {
        val file = if (item.path.isNotEmpty()) File(item.path) else null
        if (file != null && file.exists() && file.canRead()) return FileInputStream(file)
        return try {
            context.contentResolver.openInputStream(android.net.Uri.parse(item.uriString))
        } catch (e: Exception) {
            null
        }
    }

    private fun serveFile(out: OutputStream, offer: Offer) {
        val item = offer.item
        val stream = openStream(item)
        if (stream == null) {
            patch(offer.id) { it.copy(state = OfferState.FAILED, speedBps = 0.0) }
            sendHttpResponse(out, 404, "Not Found", "text/plain", "File not available".toByteArray())
            return
        }
        val safeName = item.name.replace('"', '_')
        val header = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: ${item.mime}\r\n" +
                (if (item.sizeBytes > 0) "Content-Length: ${item.sizeBytes}\r\n" else "") +
                "Content-Disposition: attachment; filename=\"$safeName\"\r\n" +
                "Connection: close\r\n\r\n"

        patch(offer.id) { it.copy(state = OfferState.SENDING, sentBytes = 0L, speedBps = 0.0) }

        var sent = 0L
        var ok = false
        val start = System.currentTimeMillis()
        var lastUpdate = 0L
        try {
            out.write(header.toByteArray())
            out.flush()
            stream.use { input ->
                val buffer = ByteArray(64 * 1024)
                var bytesRead: Int
                while (input.read(buffer).also { bytesRead = it } != -1) {
                    out.write(buffer, 0, bytesRead)
                    sent += bytesRead
                    val now = System.currentTimeMillis()
                    if (now - lastUpdate >= 150) {
                        lastUpdate = now
                        val seconds = ((now - start) / 1000.0).coerceAtLeast(0.1)
                        val total = sent
                        val speed = total / seconds
                        patch(offer.id) { it.copy(sentBytes = total, speedBps = speed) }
                    }
                }
                out.flush()
            }
            ok = true
        } catch (e: Exception) {
            ok = false
        }
        val finalSent = sent
        patch(offer.id) {
            it.copy(
                state = if (ok) OfferState.DONE else OfferState.FAILED,
                sentBytes = if (ok) maxOf(finalSent, it.item.sizeBytes) else finalSent,
                speedBps = 0.0
            )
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

    private fun buildWebPortalHtml(items: List<Offer>): String {
        return buildString {
            append("<!DOCTYPE html><html><head><meta charset='utf-8'><title>CastPlayer Share</title>")
            append("<meta name='viewport' content='width=device-width, initial-scale=1'>")
            append("<style>body{background:#0F1117;color:#fff;font-family:sans-serif;padding:20px;}")
            append("h1{color:#4C8DFF;}ul{list-style:none;padding:0;}")
            append("li{background:#1E222D;margin:10px 0;padding:15px;border-radius:8px;display:flex;justify-content:space-between;align-items:center;}")
            append("a{background:#2F80FF;color:#fff;text-decoration:none;padding:8px 16px;border-radius:4px;font-weight:bold;}")
            append("</style></head><body>")
            append("<h1>CastPlayer Wi-Fi Transfer</h1>")
            append("<p>Shared files (${items.size}):</p><ul>")
            items.forEach { offer ->
                val shownName = offer.item.name.replace('<', ' ')
                append("<li><span>$shownName (${offer.item.sizeFormatted})</span>")
                append("<a href='/download?id=${offer.id}' download>Download</a></li>")
            }
            append("</ul></body></html>")
        }
    }

    private fun escapeJson(str: String): String {
        return str.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ")
    }
}
