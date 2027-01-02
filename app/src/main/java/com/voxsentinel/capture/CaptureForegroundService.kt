package com.voxsentinel.capture

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper

class CaptureForegroundService : Service() {

    companion object {
        const val EXTRA_DEMO_MODE = "demo_mode"
    }

    private val handler = Handler(Looper.getMainLooper())
    private var demoStep: Runnable? = null
    private val engine = RiskEngine()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundWithNotification("VoxSentinel active", "Listening for vishing patterns on this call")

        // ---- Phase 5 demo wiring ----
        if (intent?.getBooleanExtra(EXTRA_DEMO_MODE, false) == true) {
            startDemoMode()
        }

        return START_STICKY
    }

    private fun startForegroundWithNotification(title: String, text: String) {
        val channelId = "voxsentinel_capture"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId, "VoxSentinel Capture", NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }

        val notification: Notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
                .setContentTitle(title).setContentText(text)
                .setSmallIcon(android.R.drawable.ic_btn_speak_now).build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle(title).setContentText(text)
                .setSmallIcon(android.R.drawable.ic_btn_speak_now).build()
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(1001, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(1001, notification)
        }
    }

    /**
     * Demo-mode (Phase 5 Option A): stream pre-computed transcript chunks
     * through the risk engine at speech pace. On HIGH/CRITICAL the red
     * AlertActivity overlay is launched. Live ASR replaces [DemoTranscriptFeeder]
     * with a TCP text stream in Option B — engine call stays identical.
     */
    private fun startDemoMode() {
        val chunks = DemoTranscriptFeeder.load(this)
        engine.reset()

        var index = 0
        val step = object : Runnable {
            override fun run() {
                if (index >= chunks.size) {
                    startForegroundWithNotification("Demo complete", "No scam detected")
                    stopSelf()
                    return
                }
                val chunk = chunks[index++]
                val result = engine.scoreChunk(chunk.text, chunk.isVictim)

                startForegroundWithNotification(
                    "VoxSentinel demo | score=${result.score} maxStage=${result.maxStage}",
                    "chunk: ${chunk.text.take(60)} | level=${result.level}"
                )

                if (result.level == AlertLevel.HIGH || result.level == AlertLevel.CRITICAL) {
                    val alert = Intent(this@CaptureForegroundService, AlertActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        putExtra(AlertActivity.EXTRA_SCORE, result.score)
                        putExtra(AlertActivity.EXTRA_LEVEL, result.level.name)
                        putExtra(AlertActivity.EXTRA_STAGE, result.maxStage)
                        putExtra(AlertActivity.EXTRA_REASON, result.reason)
                    }
                    startActivity(alert)
                    stopSelf()
                    return
                }
                handler.postDelayed(this, chunk.delayMs)
            }
        }
        demoStep = step
        handler.post(step)
    }

    override fun onDestroy() {
        demoStep?.let { handler.removeCallbacks(it) }
        super.onDestroy()
    }
}
