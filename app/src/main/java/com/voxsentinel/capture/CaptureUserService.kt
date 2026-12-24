package com.voxsentinel.capture

import android.annotation.SuppressLint
import android.content.Context
import android.content.ContextWrapper
import android.media.AudioFormat
import android.media.AudioRecord
import android.os.Binder
import android.os.Build
import android.os.Process
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread
import kotlin.math.max
import kotlin.system.exitProcess

class CaptureUserService : ICaptureService.Stub() {

    private val running = AtomicBoolean(false)

    @Volatile
    private var status: String = "IDLE"
    @Volatile
    private var server: ServerSocket? = null
    @Volatile
    private var client: Socket? = null
    @Volatile
    private var recorder: AudioRecord? = null

    override fun startCapture(token: String, source: Int, sampleRate: Int): String {
        val uid = Process.myUid()
        if (uid != 2000 && uid != 0) {
            status = "ERROR: unexpected helper uid $uid"
            return "-1"
        }
        if (token.length !in 16..128 || !running.compareAndSet(false, true)) {
            return "-1"
        }

        return try {
            val ss = ServerSocket()
            ss.reuseAddress = true
            ss.bind(InetSocketAddress("127.0.0.1", 0))
            ss.soTimeout = 15_000
            server = ss
            status = "WAITING_FOR_APP uid=$uid"

            thread(start = true, name = "vsc-capture") {
                runSession(ss, token, source, sampleRate)
            }
            ss.localPort.toString()
        } catch (t: Throwable) {
            running.set(false)
            status = "ERROR: socket setup: ${t.message}"
            "-1"
        }
    }

    private fun runSession(
        ss: ServerSocket,
        token: String,
        source: Int,
        requestedRate: Int
    ) {
        var localRecorder: AudioRecord? = null
        var framesRead = 0L

        try {
            val socket = try {
                ss.accept()
            } catch (_: SocketTimeoutException) {
                throw IllegalStateException("app did not connect within 15s")
            }
            client = socket
            socket.tcpNoDelay = true

            val input = DataInputStream(socket.getInputStream())
            val expected = token.toByteArray(Charsets.UTF_8)
            val received = ByteArray(expected.size)
            input.readFully(received)
            if (!MessageDigest.isEqual(expected, received)) {
                throw SecurityException("bad session token")
            }

            val identity = Binder.clearCallingIdentity()
            try {
                val opened = openRecorder(source, requestedRate)
                val record = opened.first
                val actualRate = opened.second
                localRecorder = record
                recorder = record

                record.startRecording()
                if (record.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                    throw IllegalStateException("AudioRecord not recording")
                }
                status = "RECORDING uid=${Process.myUid()} rate=$actualRate"

                val out = DataOutputStream(
                    BufferedOutputStream(socket.getOutputStream(), 32 * 1024)
                )
                out.writeBytes("VSC1")
                out.writeInt(actualRate)
                out.writeInt(1)
                out.writeInt(16)
                out.flush()

                val shortBuf = ShortArray(max(1, actualRate / 50))
                val byteBuf = ByteArray(shortBuf.size * 2)

                while (running.get()) {
                    val count = record.read(
                        shortBuf, 0, shortBuf.size,
                        AudioRecord.READ_BLOCKING
                    )
                    if (count < 0) throw IllegalStateException("read failed: $count")
                    if (count == 0) continue

                    for (i in 0 until count) {
                        val v = shortBuf[i].toInt() and 0xffff
                        byteBuf[i * 2] = (v and 0xff).toByte()
                        byteBuf[i * 2 + 1] = ((v ushr 8) and 0xff).toByte()
                    }
                    out.write(byteBuf, 0, count * 2)
                    out.flush()
                    framesRead += count.toLong()
                }

                status = "STOPPED frames=$framesRead"
            } finally {
                Binder.restoreCallingIdentity(identity)
            }
        } catch (t: Throwable) {
            status = "ERROR: ${t.javaClass.simpleName}: ${t.message}; frames=$framesRead"
        } finally {
            running.set(false)
            try { localRecorder?.stop() } catch (_: Throwable) {}
            try { localRecorder?.release() } catch (_: Throwable) {}
            recorder = null
            try { client?.close() } catch (_: Throwable) {}
            client = null
            try { ss.close() } catch (_: Throwable) {}
            if (server === ss) server = null
        }
    }

    private class ShellContext(base: Context?) : ContextWrapper(base) {
        override fun getPackageName(): String = "com.android.shell"
        override fun getOpPackageName(): String = "com.android.shell"

        override fun getAttributionSource(): android.content.AttributionSource {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                return super.getAttributionSource()
            }

            return try {
                val builderCls = Class.forName("android.content.AttributionSource\$Builder")
                val builder = builderCls
                    .getConstructor(Int::class.javaPrimitiveType)
                    .newInstance(2000)

                builderCls.getMethod("setPackageName", String::class.java)
                    .invoke(builder, "com.android.shell")
                builderCls.getMethod("setAttributionTag", String::class.java)
                    .invoke(builder, null)

                builderCls.getMethod("build").invoke(builder) as android.content.AttributionSource
            } catch (_: Throwable) {
                super.getAttributionSource()
            }
        }
    }

    private fun getShellContext(): Context {
        val base = try {
            val at = Class.forName("android.app.ActivityThread")
            at.getMethod("currentApplication").invoke(null) as? Context
        } catch (_: Throwable) {
            null
        }
        return ShellContext(base)
    }

    @SuppressLint("MissingPermission")
    private fun openRecorder(source: Int, requestedRate: Int): Pair<AudioRecord, Int> {
        val shellContext = getShellContext()
        val rates = listOf(requestedRate, 48_000, 16_000, 8_000).distinct()
        var lastError: Throwable? = null

        for (rate in rates) {
            val minBuf = AudioRecord.getMinBufferSize(
                rate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) continue

            var candidate: AudioRecord? = null
            try {
                val builder = AudioRecord.Builder()
                    .setAudioSource(source)
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(rate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(max(minBuf * 2, rate / 5 * 2))

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    builder.setContext(shellContext)
                }

                candidate = builder.build()

                if (candidate.state != AudioRecord.STATE_INITIALIZED) {
                    throw IllegalStateException("not INITIALIZED")
                }
                return candidate to rate
            } catch (t: Throwable) {
                lastError = t
                try { candidate?.release() } catch (_: Throwable) {}
            }
        }

        throw IllegalStateException(
            "No supported AudioRecord config: ${lastError?.message}", lastError
        )
    }

    override fun stopCapture() {
        running.set(false)
        status = "STOPPING"
        try { client?.close() } catch (_: Throwable) {}
        try { server?.close() } catch (_: Throwable) {}
        val r = recorder
        recorder = null
        try { r?.stop() } catch (_: Throwable) {}
        try { r?.release() } catch (_: Throwable) {}
    }

    override fun getStatus(): String = status

    override fun destroy() {
        stopCapture()
        exitProcess(0)
    }
}