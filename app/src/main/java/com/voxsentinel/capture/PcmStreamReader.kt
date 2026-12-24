package com.voxsentinel.capture

import java.io.BufferedInputStream
import java.io.DataInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.InetSocketAddress
import java.net.Socket

data class PcmHeader(val sampleRate: Int, val channels: Int, val bits: Int)

class PcmStreamReader(
    private val port: Int,
    private val token: String,
    private val outFile: File,
    private val onStatus: (String) -> Unit
) {
    @Volatile private var running = false
    private var socket: Socket? = null

    fun start() {
        running = true
        Thread {
            var totalBytes = 0L
            try {
                val s = Socket()
                s.connect(InetSocketAddress("127.0.0.1", port), 5_000)
                s.tcpNoDelay = true
                socket = s

                // Send token
                s.getOutputStream().apply {
                    write(token.toByteArray(Charsets.UTF_8))
                    flush()
                }

                val input = DataInputStream(
                    BufferedInputStream(s.getInputStream(), 32 * 1024)
                )

                // Read header
                val magic = ByteArray(4)
                input.readFully(magic)
                if (String(magic) != "VSC1") {
                    onStatus("Bad header: ${String(magic)}")
                    return@Thread
                }
                val header = PcmHeader(
                    sampleRate = input.readInt(),
                    channels = input.readInt(),
                    bits = input.readInt()
                )
                onStatus("Stream: ${header.sampleRate}Hz ${header.channels}ch ${header.bits}bit")

                // Write raw PCM to file
                outFile.parentFile?.mkdirs()
                FileOutputStream(outFile).use { fos ->
                    val frameBytes = header.sampleRate / 50 * 2  // 20ms mono PCM16
                    val buf = ByteArray(frameBytes)
                    while (running) {
                        try {
                            input.readFully(buf)
                        } catch (_: java.io.EOFException) {
                            break
                        }
                        fos.write(buf)
                        totalBytes += buf.size
                    }
                    onStatus("Saved ${totalBytes / 1024} KB to ${outFile.name}")
                }
            } catch (t: Throwable) {
                if (running) {
                    onStatus("Reader error: ${t.message}")
                } else {
                    onStatus("Stopped by user — saved ${totalBytes / 1024} KB to ${outFile.name}")
                }
            } finally {
                try { socket?.close() } catch (_: Throwable) {}
            }
        }.start()
    }

    fun stop() {
        running = false
        try { socket?.close() } catch (_: Throwable) {}
    }
}
