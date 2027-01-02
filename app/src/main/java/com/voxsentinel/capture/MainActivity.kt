package com.voxsentinel.capture

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import java.io.File
import java.util.UUID

class MainActivity : AppCompatActivity() {

    private lateinit var statusView: TextView
    private lateinit var startBtn: Button
    private lateinit var stopBtn: Button

    private var shizuku: ShizukuManager? = null
    private var reader: PcmStreamReader? = null
    private var service: ICaptureService? = null
    private var currentToken: String? = null

    private lateinit var telephonyManager: TelephonyManager
    private var callbackRegistered = false

    private val PHONE_STATE_REQUEST = 100

    private val callStateCallback =
        object : TelephonyCallback(), TelephonyCallback.CallStateListener {
            override fun onCallStateChanged(state: Int) {
                when (state) {
                    TelephonyManager.CALL_STATE_OFFHOOK -> {
                        // Demo-mode: manual Start Capture triggers demo.
                        // In Phase 5b re-enable startCapture() for live ASR.
                    }

                    TelephonyManager.CALL_STATE_IDLE -> {
                        runOnUiThread {
                            if (reader != null || service != null) {
                                stopCapture()
                            }
                        }
                    }
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ShizukuManager.appContext = applicationContext

        setContentView(R.layout.activity_main)
        statusView = findViewById(R.id.statusView)
        startBtn = findViewById(R.id.startBtn)
        stopBtn = findViewById(R.id.stopBtn)

        startBtn.setOnClickListener { startDemoMode() }
        stopBtn.setOnClickListener { stopCapture() }
        stopBtn.isEnabled = false

        telephonyManager = getSystemService(TelephonyManager::class.java)

        startForegroundServiceNow()

        val missing = mutableListOf<String>()
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE)
            != PackageManager.PERMISSION_GRANTED
        ) missing.add(Manifest.permission.READ_PHONE_STATE)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) missing.add(Manifest.permission.POST_NOTIFICATIONS)

        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), PHONE_STATE_REQUEST)
        } else {
            registerCallStateCallback()
        }
    }

    private fun registerCallStateCallback() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !callbackRegistered) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE)
                == PackageManager.PERMISSION_GRANTED
            ) {
                telephonyManager.registerTelephonyCallback(mainExecutor, callStateCallback)
                callbackRegistered = true
            }
        }
    }

    private fun startForegroundServiceNow() {
        val intent = Intent(this, CaptureForegroundService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    private fun startDemoMode() {
        val intent = Intent(this, CaptureForegroundService::class.java).apply {
            putExtra(CaptureForegroundService.EXTRA_DEMO_MODE, true)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        statusView.text = "Demo mode started — watch notification for score"
    }

    private fun stopForegroundServiceNow() {
        stopService(Intent(this, CaptureForegroundService::class.java))
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PHONE_STATE_REQUEST) {
            registerCallStateCallback()
        }
    }

    private fun startCapture() {
        if (!rikka.shizuku.Shizuku.pingBinder()) {
            statusView.text = "Shizuku is not running"
            return
        }

        if (rikka.shizuku.Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            rikka.shizuku.Shizuku.requestPermission(41)
            return
        }

        statusView.text = "Binding Shizuku..."
        startBtn.isEnabled = false

        shizuku = ShizukuManager(
            onReady = { svc ->
                service = svc
                beginSession(svc)
            },
            onError = { msg ->
                runOnUiThread {
                    statusView.text = "Shizuku: $msg"
                    startBtn.isEnabled = true
                }
            }
        )
        shizuku?.bind()
    }

    private fun beginSession(svc: ICaptureService) {
        val token = UUID.randomUUID().toString()
        currentToken = token

        val portStr = svc.startCapture(
            token,
            MediaRecorder.AudioSource.VOICE_CALL,
            16_000
        )
        if (portStr == "-1") {
            statusView.text = "startCapture failed: ${svc.status}"
            startBtn.isEnabled = true
            return
        }

        val port = portStr.toInt()
        val outFile = File(
            getExternalFilesDir(null),
            "capture-${System.currentTimeMillis()}.pcm"
        )
        statusView.text = "Capturing on port $port → ${outFile.name}"

        reader = PcmStreamReader(
            port = port,
            token = token,
            outFile = outFile,
            onStatus = { s -> runOnUiThread { statusView.text = s } }
        )
        reader?.start()

        stopBtn.isEnabled = true
    }

    private fun stopCapture() {
        statusView.text = "Stopping..."
        reader?.stop()
        reader = null
        service?.stopCapture()
        shizuku?.unbind()
        shizuku = null
        service = null
        startBtn.isEnabled = true
        stopBtn.isEnabled = false
        statusView.text = "Stopped. File in Android/data/${packageName}/files/"
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && callbackRegistered) {
            telephonyManager.unregisterTelephonyCallback(callStateCallback)
            callbackRegistered = false
        }
        stopCapture()
        super.onDestroy()
    }
}