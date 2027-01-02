package com.voxsentinel.capture

import android.content.Context
import org.json.JSONArray

/**
 * Demo-mode transcript feeder (Phase 5, Option A).
 *
 * Real pipeline:  PCM → localhost TCP → PC Whisper → text back → risk engine.
 * Demo pipeline:  pre-computed transcripts played chunk-by-chunk through the
 * SAME RiskEngine the live pipeline will use — proves end-to-end alerting
 * on the device today without whisper.cpp.
 *
 * Loads chunks from assets/demo_transcripts.json:
 *   [ {"text": "...", "isVictim": false, "delayMs": 2500}, ... ]
 * Falls back to a built-in scam sketch if the asset is missing.
 */
data class DemoChunk(
    val text: String,
    val isVictim: Boolean,
    val delayMs: Long
)

object DemoTranscriptFeeder {

    fun load(context: Context): List<DemoChunk> {
        try {
            val raw = context.assets.open("demo_transcripts.json")
                .bufferedReader().use { it.readText() }
            val arr = JSONArray(raw)
            val out = ArrayList<DemoChunk>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    DemoChunk(
                        text = o.getString("text"),
                        isVictim = o.optBoolean("isVictim", false),
                        delayMs = o.optLong("delayMs", 2500)
                    )
                )
            }
            if (out.isNotEmpty()) return out
        } catch (_: Exception) { /* fall through to built-in script */ }
        return builtinScamSketch()
    }

    /** Fallback: condensed sc01-style arrest-warrant sketch, Tanglish. */
    fun builtinScamSketch(): List<DemoChunk> = listOf(
        DemoChunk("Hello sir, naan Chennai cyber crime department officer Mehta pesuren.",
            isVictim = false, delayMs = 2500),
        DemoChunk("Ungal aadhaar number ku oru complaint register aagirku sir.",
            isVictim = false, delayMs = 2500),
        DemoChunk("Aiyo, enna sollureenga? Naan onnum pannala sir.",
            isVictim = true, delayMs = 2500),
        DemoChunk("Case la ungala arrest panna warrant iruku sir. Ippove legal action eduppom.",
            isVictim = false, delayMs = 2500),
        DemoChunk("24 hours la resolve pannanum na, OTP unga phone ku vandhurkum, atha sollunga sir.",
            isVictim = false, delayMs = 2500),
        DemoChunk("Seri seri, OTP naan solluren, 4 8 2 1 9 1.",
            isVictim = true, delayMs = 2500),
        DemoChunk("Nalla. Ippo fine amount transfer pannunga sir, refund varum. Account details anuppuren.",
            isVictim = false, delayMs = 2500),
        DemoChunk("Sari, transfer panren sir.",
            isVictim = true, delayMs = 2500)
    )
}
