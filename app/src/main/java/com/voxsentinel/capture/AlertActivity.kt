package com.voxsentinel.capture

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.TextView

/**
 * Red HANG UP alert screen (Phase 5).
 * Shown over the call UI when the risk engine fires HIGH/CRITICAL.
 */
class AlertActivity : Activity() {

    companion object {
        const val EXTRA_SCORE = "score"
        const val EXTRA_LEVEL = "level"
        const val EXTRA_STAGE = "stage"
        const val EXTRA_REASON = "reason"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_alert)

        val score = intent.getIntExtra(EXTRA_SCORE, 0)
        val level = intent.getStringExtra(EXTRA_LEVEL) ?: "HIGH"
        val stage = intent.getIntExtra(EXTRA_STAGE, 0)
        val reason = intent.getStringExtra(EXTRA_REASON) ?: ""

        findViewById<TextView>(R.id.alertTitle).text = "POSSIBLE SCAM CALL — $level"
        findViewById<TextView>(R.id.alertDetail).text =
            "Risk score: $score\nStage reached: $stage / 5\n\nMatched: $reason"

        // HANG UP: production build routes this through TelecomManager.endCall()
        // (requires READ_PHONE_STATE / ROLE_DIALER); demo build just exits.
        findViewById<Button>(R.id.btnHangUp).setOnClickListener {
            // TODO(Option B): (getSystemService(TELECOM_SERVICE) as TelecomManager)
            //   .endCall()  — API 28+
            finish()
        }
        findViewById<Button>(R.id.btnDismiss).setOnClickListener { finish() }
    }
}
