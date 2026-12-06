package com.opencapture.openpocketcine.watch

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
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
 * real camera session, commands go through AppModel, and frames are copied from the live preview
 * surface. The relay can be disabled from the phone UI; when enabled it only serves while this
 * activity is in the foreground.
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
        private const val MODE_PHOTO = 0x01
        private const val MODE_VIDEO = 0x17
    }

    private val preferences = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val _enabled = mutableStateOf(preferences.getBoolean(PREF_ENABLED, true))
    private val _running = mutableStateOf(false)
    private val _status = mutableStateOf<WatchRelayStatus?>(null)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val frameCapture = WatchRelayFrameCapture(activity)
    private val server = WatchRelayServer(
        status = { currentStatus() },
        jpeg = { frameCapture.latestJpeg() },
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
        frameCapture.start()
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
        frameCapture.stop()
        server.stop()
        _running.value = false
        _status.value = null
    }

    fun close() {
        stop()
        scope.cancel()
    }

    private fun currentStatus(): WatchRelayStatus = model.session.status.value.toRelayStatus()

    private fun publishStatus() {
        val snapshot = currentStatus()
        server.publishStatus(snapshot)
        _status.value = snapshot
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

private class WatchRelayFrameCapture(private val activity: Activity) {
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var capturing = false

    @Volatile
    private var latest: ByteArray? = null

    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            capture()
            handler.postDelayed(this, FRAME_INTERVAL_MS)
        }
    }

    fun start() {
        if (running) return
        running = true
        handler.post(tick)
    }

    fun stop() {
        running = false
        handler.removeCallbacks(tick)
        capturing = false
        latest = null
    }

    fun latestJpeg(): ByteArray? = latest

    private fun capture() {
        if (capturing || activity.isFinishing) return
        val view = largestSurface(activity.window.decorView) ?: return
        when (view) {
            is SurfaceView -> {
                if (view.width <= 0 || view.height <= 0 || !view.holder.surface.isValid) return
                val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                capturing = true
                try {
                    PixelCopy.request(view, bitmap, { result ->
                        capturing = false
                        if (result == PixelCopy.SUCCESS && running) finish(bitmap) else bitmap.recycle()
                    }, handler)
                } catch (_: Exception) {
                    capturing = false
                    bitmap.recycle()
                }
            }
            is TextureView -> {
                if (!view.isAvailable || view.width <= 0 || view.height <= 0) return
                val bitmap = try { view.getBitmap(view.width, view.height) } catch (_: Exception) { null }
                    ?: return
                finish(bitmap)
            }
        }
    }

    private fun finish(source: Bitmap) {
        if (!running || source.width <= 0 || source.height <= 0) {
            source.recycle()
            return
        }
        try {
            val cropped = centerCrop16x9(source)
            val scaled = Bitmap.createScaledBitmap(cropped, 320, 180, true)
            val output = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 58, output)
            val bytes = output.toByteArray()
            if (bytes.isNotEmpty()) latest = bytes
            if (scaled !== cropped) scaled.recycle()
            cropped.recycle()
        } finally {
            source.recycle()
        }
    }

    private fun centerCrop16x9(source: Bitmap): Bitmap {
        val target = 16f / 9f
        val ratio = source.width.toFloat() / source.height.toFloat()
        val width: Int
        val height: Int
        if (ratio > target) {
            height = source.height
            width = (height * target).toInt().coerceAtLeast(1)
        } else {
            width = source.width
            height = (width / target).toInt().coerceAtLeast(1)
        }
        val x = (source.width - width) / 2
        val y = (source.height - height) / 2
        return Bitmap.createBitmap(source, x, y, width, height)
    }

    private fun largestSurface(root: View): View? {
        var best: View? = null
        var bestArea = 0
        fun visit(view: View) {
            if (view.visibility != View.VISIBLE) return
            if ((view is SurfaceView || view is TextureView) && view.width > 0 && view.height > 0) {
                val area = view.width * view.height
                if (area > bestArea) {
                    best = view
                    bestArea = area
                }
            }
            if (view is ViewGroup) {
                for (index in 0 until view.childCount) visit(view.getChildAt(index))
            }
        }
        visit(root)
        return best
    }
}

private class WatchRelayServer(
    private val status: () -> WatchRelayStatus,
    private val jpeg: () -> ByteArray?,
    private val command: (Int) -> Boolean,
) {
    @Volatile
    private var publishedStatus: WatchRelayStatus? = null

    @Volatile
    private var running = false
    private var socket: java.net.ServerSocket? = null

    fun publishStatus(value: WatchRelayStatus) {
        publishedStatus = value
    }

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
                        send(
                            output,
                            200,
                            "application/json; charset=utf-8",
                            "{\"accepted\":$accepted,\"recording\":${current.recording}," +
                                "\"photo\":${current.photo},\"errorCode\":${if (accepted) 0 else 4}}".toByteArray(),
                        )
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
