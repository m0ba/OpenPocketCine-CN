package com.opencapture.openpocketcine.watch

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.YuvImage
import android.os.SystemClock
import androidx.compose.runtime.mutableStateOf
import com.opencapture.opencine.vocabulary.CameraStatus
import com.opencapture.opencine.vocabulary.ConnectionPhase
import com.opencapture.openpocketcine.AppModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.NetworkInterface

/**
 * In-process watch relay.
 *
 * It deliberately does not use MediaProjection or AccessibilityService: status comes from the
 * real camera session, commands go through AppModel, and frames come from the live host's
 * 320x180 face-readback tap. The relay can be disabled from the phone UI; when enabled it only
 * serves while this activity is in the foreground.
 */
class WatchRelayCoordinator(
    private val activity: Activity,
    private val model: AppModel,
) {
    companion object {
        const val PORT = 8765
        private const val PREFS = "openpocketcine.watch_relay"
        private const val PREF_ENABLED = "enabled"
        const val FRAME_INTERVAL_MS = 2_000L
        // OpenCine's raw values: Pocket 4 photo is 0x17, video is 0x01.
        private const val MODE_PHOTO = 0x17
        private const val MODE_VIDEO = 0x01
    }

    private val preferences = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val _enabled = mutableStateOf(preferences.getBoolean(PREF_ENABLED, true))
    private val _running = mutableStateOf(false)
    private val _status = mutableStateOf<WatchRelayStatus?>(null)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val frameSource = WatchRelayFrameSink()
    private val server = WatchRelayServer(
        status = { currentStatus() },
        jpeg = { frameSource.latestJpeg() },
        command = ::handleCommand,
    )
    private var statusJob: Job? = null
    private var phaseJob: Job? = null
    private var started = false

    /** UI state read by the phone-side watch relay panel. */
    val enabled: Boolean get() = _enabled.value
    val running: Boolean get() = _running.value
    val status: WatchRelayStatus? get() = _status.value

    /** A URL the watch can use on the current Wi-Fi network. */
    val serverAddress: String
        get() = "http://${localIpv4Address() ?: "手机IP"}:$PORT"

    fun setEnabled(value: Boolean) {
        _enabled.value = value
        preferences.edit().putBoolean(PREF_ENABLED, value).apply()
        if (value) start() else stop()
    }

    fun startIfEnabled() {
        if (_enabled.value) start()
    }

    fun start() {
        if (started) return
        started = true
        _running.value = true
        model.installWatchRelayFrameSink(frameSource::frameDue, frameSource::submitNv21, frameSource::submitBitmap)
        server.start()
        statusJob = scope.launch {
            model.session.status.collect { publishStatus() }
        }
        phaseJob = scope.launch {
            model.session.phaseFlow.collect { publishStatus() }
        }
        publishStatus()
    }

    fun stop() {
        if (!started) return
        started = false
        statusJob?.cancel()
        statusJob = null
        phaseJob?.cancel()
        phaseJob = null
        model.clearWatchRelayFrameSink()
        frameSource.clear()
        server.stop()
        _running.value = false
        _status.value = null
    }

    fun close() {
        stop()
        frameSource.close()
        scope.cancel()
    }

    private fun currentStatus(): WatchRelayStatus = model.session.status.value.toRelayStatus()

    private fun publishStatus() {
        _status.value = currentStatus()
    }

    private fun handleCommand(action: Int): Boolean {
        if (action != 1 && action != 3) return false
        if (model.session.phase != ConnectionPhase.LIVE) return false
        val current = model.session.status.value
        if (action == 3 && current.isRecording) return false

        // Camera commands must be applied on the UI thread.
        activity.runOnUiThread {
            when (action) {
                1 -> model.pressShutter()
                3 -> if (!model.session.status.value.isRecording) {
                    model.setShootingMode(if (current.isPhoto) MODE_VIDEO else MODE_PHOTO)
                }
            }
        }
        return true
    }

    private fun CameraStatus.toRelayStatus(): WatchRelayStatus {
        val storagePercent = if (storageTotalMb > 0) {
            (storageFreeMb.toLong() * 100L / storageTotalMb).toInt().coerceIn(0, 100)
        } else {
            -1
        }
        return WatchRelayStatus(
            connected = model.session.phase == ConnectionPhase.LIVE,
            recording = isRecording,
            photo = isPhoto,
            battery = batteryPercent.coerceIn(-1, 100),
            storage = storagePercent,
            timecode = recordElapsedSec.toLong().coerceAtLeast(0L),
        )
    }

    private fun localIpv4Address(): String? {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            var fallback: String? = null
            while (interfaces.hasMoreElements()) {
                val network = interfaces.nextElement()
                if (!network.isUp || network.isLoopback) continue
                val addresses = network.inetAddresses
                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()
                    if (address !is Inet4Address || address.isLoopbackAddress) continue
                    val host = address.hostAddress ?: continue
                    if (host.startsWith("169.254.")) continue
                    if (network.name == "wlan0" || network.name.startsWith("wlan")) return host
                    if (fallback == null) fallback = host
                }
            }
            return fallback
        } catch (_: Exception) {
            return null
        }
    }
}

data class WatchRelayStatus(
    val connected: Boolean,
    val recording: Boolean,
    val photo: Boolean,
    val battery: Int,
    val storage: Int,
    val timecode: Long,
)

private class WatchRelayFrameSink : AutoCloseable {
    private val lock = Any()
    private val encoderScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile private var latest: ByteArray? = null
    private var lastAcceptedAt = 0L

    /** Called by the live feed pump on the main thread; false keeps GPU readback idle. */
    fun frameDue(): Boolean = synchronized(lock) {
        SystemClock.elapsedRealtime() - lastAcceptedAt >= WatchRelayCoordinator.FRAME_INTERVAL_MS
    }

    fun submitNv21(bytes: ByteArray, width: Int, height: Int) {
        if (!accept()) return
        val copy = bytes.copyOf()
        encoderScope.launch {
            val jpeg = encodeNv21(copy, width, height)
            if (jpeg != null) latest = jpeg
        }
    }

    fun submitBitmap(bitmap: Bitmap) {
        if (!accept()) return
        val copy = bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: return
        encoderScope.launch {
            try {
                val output = ByteArrayOutputStream()
                copy.compress(Bitmap.CompressFormat.JPEG, 58, output)
                val bytes = output.toByteArray()
                if (bytes.isNotEmpty()) latest = bytes
            } finally {
                copy.recycle()
            }
        }
    }

    fun latestJpeg(): ByteArray? = latest

    fun clear() {
        synchronized(lock) {
            lastAcceptedAt = 0L
            latest = null
        }
    }

    override fun close() {
        clear()
        encoderScope.cancel()
    }

    private fun accept(): Boolean = synchronized(lock) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastAcceptedAt < WatchRelayCoordinator.FRAME_INTERVAL_MS) return false
        lastAcceptedAt = now
        true
    }

    private fun encodeNv21(bytes: ByteArray, width: Int, height: Int): ByteArray? {
        if (width <= 0 || height <= 0 || bytes.size < width * height * 3 / 2) return null
        return try {
            val output = ByteArrayOutputStream()
            YuvImage(bytes, ImageFormat.NV21, width, height, null)
                .compressToJpeg(Rect(0, 0, width, height), 58, output)
            output.toByteArray().takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }
}

private class WatchRelayServer(
    private val status: () -> WatchRelayStatus,
    private val jpeg: () -> ByteArray?,
    private val command: (Int) -> Boolean,
) {
    @Volatile
    private var running = false
    private var socket: java.net.ServerSocket? = null

    fun start() {
        if (running) return
        running = true
        Thread({
            try {
                val server = java.net.ServerSocket()
                server.reuseAddress = true
                server.bind(java.net.InetSocketAddress("0.0.0.0", WatchRelayCoordinator.PORT))
                socket = server
                while (running) {
                    val client = server.accept()
                    Thread { handle(client) }.start()
                }
            } catch (_: Exception) {
                running = false
            }
        }, "OpenPocketCine-WatchRelay").also { it.start() }
    }

    fun stop() {
        running = false
        try { socket?.close() } catch (_: Exception) {}
        socket = null
    }

    private fun handle(client: java.net.Socket) {
        try {
            client.use { socket ->
                socket.soTimeout = 5_000
                val input = java.io.BufferedInputStream(socket.getInputStream())
                val output = java.io.BufferedOutputStream(socket.getOutputStream())
                val requestLine = readLine(input) ?: return
                val parts = requestLine.split(' ')
                if (parts.size < 2) return
                var contentLength = 0
                while (true) {
                    val line = readLine(input) ?: break
                    if (line.isEmpty()) break
                    if (line.startsWith("content-length:", ignoreCase = true)) {
                        contentLength = line.substringAfter(':').trim().toIntOrNull() ?: 0
                    }
                }
                val body = if (contentLength > 0) ByteArray(contentLength).also { buf ->
                    var offset = 0
                    while (offset < buf.size) {
                        val n = input.read(buf, offset, buf.size - offset)
                        if (n < 0) break
                        offset += n
                    }
                } else ByteArray(0)
                when {
                    parts[0] == "GET" && parts[1].startsWith("/ping") ->
                        send(output, 200, "text/plain; charset=utf-8", "PONG".toByteArray())
                    parts[0] == "GET" && parts[1].startsWith("/status") ->
                        send(output, 200, "application/json; charset=utf-8", statusJson().toByteArray())
                    parts[0] == "GET" && parts[1].startsWith("/frame") -> {
                        val bytes = jpeg()
                        if (bytes == null) send(output, 503, "text/plain", "NO FRAME".toByteArray())
                        else send(output, 200, "image/jpeg", bytes)
                    }
                    parts[0] == "POST" && parts[1].startsWith("/command") -> {
                        val action = Regex("\"action\"\\s*:\\s*(\\d+)")
                            .find(String(body))?.groupValues?.getOrNull(1)?.toIntOrNull() ?: -1
                        val accepted = command(action)
                        val current = status()
                        val response = "{\"accepted\":$accepted,\"recording\":${current.recording}," +
                            "\"photo\":${current.photo},\"errorCode\":${if (accepted) 0 else 4}}"
                        send(output, 200, "application/json; charset=utf-8", response.toByteArray())
                    }
                    parts[0] == "OPTIONS" ->
                        send(output, 200, "text/plain", ByteArray(0))
                    else -> send(output, 404, "text/plain", "NOT FOUND".toByteArray())
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun statusJson(): String {
        val value = status()
        val tc = value.timecode + if (value.recording) 2L else 0L
        return "{\"connected\":${value.connected},\"recording\":${value.recording},\"photo\":${value.photo}," +
            "\"battery\":${value.battery},\"storage\":${value.storage},\"timecode\":$tc}"
    }

    private fun readLine(input: java.io.InputStream): String? {
        val out = ByteArrayOutputStream()
        var previous = -1
        while (true) {
            val current = input.read()
            if (current < 0) return if (out.size() == 0) null else trimLineEnding(out.toByteArray())
            if (previous == '\r'.code && current == '\n'.code) {
                return trimLineEnding(out.toByteArray())
            }
            out.write(current)
            previous = current
        }
    }

    private fun trimLineEnding(bytes: ByteArray): String {
        var end = bytes.size
        while (end > 0 && (bytes[end - 1] == '\r'.code.toByte() || bytes[end - 1] == '\n'.code.toByte())) end--
        return String(bytes, 0, end, Charsets.UTF_8)
    }

    private fun send(output: java.io.OutputStream, code: Int, type: String, body: ByteArray) {
        val reason = when (code) {
            200 -> "OK"
            404 -> "Not Found"
            503 -> "Service Unavailable"
            else -> "Error"
        }
        val header = "HTTP/1.1 $code $reason\r\n" +
            "Content-Type: $type\r\n" +
            "Content-Length: ${body.size}\r\n" +
            "Cache-Control: no-store\r\n" +
            "Access-Control-Allow-Origin: *\r\n" +
            "Connection: close\r\n\r\n"
        output.write(header.toByteArray())
        output.write(body)
        output.flush()
    }
}
