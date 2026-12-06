package com.opencapture.openpocketcine.watch

import android.app.Activity
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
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

/**
 * In-process watch relay. It deliberately does not use MediaProjection or
 * AccessibilityService: status comes from the real camera session, commands go
 * through AppModel, and frames are copied from the live preview surface.
 */
class WatchRelayCoordinator(
    private val activity: Activity,
    private val model: AppModel,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val frameCapture = WatchRelayFrameCapture(activity)
    private val server = WatchRelayServer(
        status = { currentStatus() },
        jpeg = { frameCapture.latestJpeg() },
        command = ::handleCommand,
    )
    private var statusJob: Job? = null
    private var started = false

    fun start() {
        if (started) return
        started = true
        frameCapture.start()
        server.start()
        statusJob = scope.launch {
            model.session.status.collect { status ->
                server.publishStatus(status.toRelayStatus())
            }
        }
        server.publishStatus(currentStatus())
    }

    fun stop() {
        if (!started) return
        started = false
        statusJob?.cancel()
        statusJob = null
        frameCapture.stop()
        server.stop()
    }

    fun close() {
        stop()
        scope.cancel()
    }

    private fun currentStatus(): WatchRelayStatus = model.session.status.value.toRelayStatus()

    private fun handleCommand(action: Int): Boolean {
        val accepted = action == 1 || action == 3
        if (!accepted) return false
        // Camera commands must be applied on the UI thread.
        activity.runOnUiThread {
            val status = model.session.status.value
            when (action) {
                1 -> model.pressShutter()
                3 -> if (!status.isRecording) {
                    model.setShootingMode(if (status.isPhoto) 0x01 else 0x17)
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
    private var latest: ByteArray? = null

    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            capture()
            handler.postDelayed(this, 2_000L)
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
    }

    fun latestJpeg(): ByteArray? = latest

    private fun capture() {
        if (capturing) return
        val view = largestSurface(activity.window.decorView) ?: return
        when (view) {
            is SurfaceView -> {
                if (view.width <= 0 || view.height <= 0 || !view.holder.surface.isValid) return
                val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                capturing = true
                PixelCopy.request(view, bitmap, { result ->
                    capturing = false
                    if (result == PixelCopy.SUCCESS && running) finish(bitmap) else bitmap.recycle()
                }, handler)
            }
            is TextureView -> {
                if (!view.isAvailable) return
                val bitmap = view.getBitmap(view.width, view.height) ?: return
                finish(bitmap)
            }
        }
    }

    private fun finish(source: Bitmap) {
        if (!running || source.width <= 0 || source.height <= 0) {
            source.recycle()
            return
        }
        val cropped = centerCrop16x9(source)
        val scaled = Bitmap.createScaledBitmap(cropped, 320, 180, true)
        val output = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 58, output)
        latest = output.toByteArray()
        if (scaled !== cropped) scaled.recycle()
        cropped.recycle()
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
    @Volatile private var publishedStatus: WatchRelayStatus? = null
    @Volatile private var running = false
    private var socket: java.net.ServerSocket? = null
    private var thread: Thread? = null

    fun publishStatus(value: WatchRelayStatus) {
        publishedStatus = value
    }

    fun start() {
        if (running) return
        running = true
        thread = Thread({
            try {
                val server = java.net.ServerSocket()
                server.reuseAddress = true
                server.bind(java.net.InetSocketAddress(8765))
                socket = server
                while (running) {
                    val client = server.accept()
                    Thread { handle(client) }.start()
                }
            } catch (_: Exception) {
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
                        send(output, 200, "text/plain", "PONG".toByteArray())
                    parts[0] == "GET" && parts[1].startsWith("/status") ->
                        send(output, 200, "application/json; charset=utf-8", statusJson().toByteArray())
                    parts[0] == "GET" && parts[1].startsWith("/frame") -> {
                        val bytes = jpeg()
                        if (bytes == null) send(output, 503, "text/plain", "NO FRAME".toByteArray())
                        else send(output, 200, "image/jpeg", bytes)
                    }
                    parts[0] == "POST" && parts[1].startsWith("/command") -> {
                        val action = Regex("\"action\"\\s*:\\s*(\\d+)")
                            .find(String(body))?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 3
                        val accepted = command(action)
                        send(output, 200, "application/json; charset=utf-8",
                            "{\"accepted\":$accepted,\"recording\":false,\"errorCode\":${if (accepted) 0 else 4}}".toByteArray())
                    }
                    else -> send(output, 404, "text/plain", "NOT FOUND".toByteArray())
                }
            }
        } catch (_: Exception) {}
    }

    private fun statusJson(): String {
        val value = publishedStatus ?: status()
        val tc = value.timecode + if (value.recording) 2L else 0L
        return "{\"connected\":${value.connected},\"recording\":${value.recording},\"photo\":${value.photo}," +
            "\"battery\":${value.battery},\"storage\":${value.storage},\"timecode\":$tc}"
    }

    private fun readLine(input: java.io.InputStream): String? {
        val out = ByteArrayOutputStream()
        var previous = -1
        while (true) {
            val current = input.read()
            if (current < 0) return if (out.size() == 0) null else out.toString("UTF-8")
            if (previous == '\r'.code && current == '\n'.code) {
                val bytes = out.toByteArray()
                return String(bytes, 0, (bytes.size - 1).coerceAtLeast(0), Charsets.UTF_8)
            }
            out.write(current)
            previous = current
        }
    }

    private fun send(output: java.io.OutputStream, code: Int, type: String, body: ByteArray) {
        val reason = when (code) { 200 -> "OK"; 404 -> "Not Found"; 503 -> "Service Unavailable"; else -> "Error" }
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
