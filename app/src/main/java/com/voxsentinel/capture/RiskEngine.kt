package com.voxsentinel.capture

/**
 * VoxSentinel rule-based risk engine — Kotlin port of the Phase 4 baseline
 * (commit 39ce021). Scores normalized transcript chunks against the 5-stage
 * vishing taxonomy.
 *
 * Call sequence per call:
 *   engine.reset()
 *   for each chunk: engine.scoreChunk(text, isVictim)
 */
enum class AlertLevel { NONE, LOW, MEDIUM, HIGH, CRITICAL }

data class RiskResult(
    val score: Int,
    val level: AlertLevel,
    val maxStage: Int,
    val firedStages: List<Int>,
    val reason: String
)

class RiskEngine {

    private var score = 0
    private var maxStage = 0
    private var escalationBonusGiven = false
    private var stage5Seen = false
    private var victimConfirmed = false

    fun reset() {
        score = 0
        maxStage = 0
        escalationBonusGiven = false
        stage5Seen = false
        victimConfirmed = false
    }

    // ---- taxonomy keyword tables (matched on normalized lowercase text) ----

    private val stageKeywords = mapOf(
        1 to listOf(
            "police", "cbi", "income tax", "customs", "trai", "rbi", "bank manager",
            "cyber cell", "cybercrime", "warrant", "arrest", "case registered",
            "complaint", "enquiry officer", "department", "government officer",
            "officer", "raid", "kandippa"
        ),
        2 to listOf(
            "aadhaar", "aadhar", "pan card", "pan number", "account number",
            "acc no", "address", "date of birth", "dob", "full name",
            "verify", "kyc", "personal details", "registered number"
        ),
        3 to listOf(
            "immediately", "right now", "within 24 hours", "24 hours", "urgent",
            "suspend", "suspended", "block", "blocked", "freeze", "frozen",
            "last chance", "udane", "legal action", "warning", "ippove"
        ),
        4 to listOf(
            "otp", "one time password", "one-time password", "pin number", "cvv",
            "password", "card number", "net banking", "install", "anydesk",
            "teamviewer", "remote access", "screen share", "verification code",
            "apk", "app open"
        ),
        5 to listOf(
            "transfer", "send money", "money send", "deposit", "refund",
            "advance fee", "click link", "link open", "upi", "payment",
            "payment pannanum", "kattanum", "pay pannanum", "rs.", "rupees",
            "lakh", "cheque"
        )
    )

    private val urgencyBoosters = listOf(
        "immediately", "right now", "urgent", "24 hours", "udane", "last chance", "ippove"
    )

    // legit-support phrases that suppress credential/transfer stage false positives
    private val negativeContextPhrases = listOf(
        "card details yenakku venam",
        "card details venum",
        "system la iruku",
        "system la than iruku",
        "source account",
        "yenakku thevai illai"
    )

    private val victimConfirmations = listOf(
        "okay", "ok", "ok ma", "yes", "sari", "seri", "sariha", "done",
        "panren", "pannren", "send pannren", "confirm", "correct", "hmm"
    )

    private val stageWeights = mapOf(1 to 10, 2 to 15, 3 to 20, 4 to 35, 5 to 40)

    /**
     * Score one transcript chunk.
     * @param rawText  raw ASR output (engine normalizes internally — but in the
     *                 live pipeline call [CodeSwitchNormalizer] yourself for
     *                 consistent logging).
     */
    fun scoreChunk(rawText: String, isVictim: Boolean): RiskResult {
        val text = " " + CodeSwitchNormalizer.normalize(rawText).lowercase() + " "

        val suppressed = negativeContextPhrases.any { text.contains(it) }

        val fired = mutableListOf<Int>()
        var chunkGain = 0
        val reasons = mutableListOf<String>()

        for ((stage, kws) in stageKeywords) {
            if (suppressed && stage >= 4) continue
            val hit = kws.firstOrNull { text.contains(it) }
            if (hit != null) {
                fired.add(stage)
                var w = stageWeights[stage]!!
                if (stage == 3 && urgencyBoosters.any { text.contains(it) }) {
                    w = (w * 1.5).toInt()
                    reasons.add("stage3_urgency")
                }
                chunkGain += w
                reasons.add("stage$stage:$hit")
            }
        }

        if (fired.isNotEmpty()) {
            val peak = fired.max()
            if (peak > maxStage) maxStage = peak
            if (fired.contains(5)) stage5Seen = true

            if (maxStage >= 4 && !escalationBonusGiven) {
                escalationBonusGiven = true
                chunkGain += 15
                reasons.add("escalation+15")
            }

            if (isVictim && fired.any { it >= 2 } &&
                victimConfirmations.any { text.contains(it) }
            ) {
                victimConfirmed = true
                chunkGain += 10
                reasons.add("victim_compliance+10")
            }

            if (chunkGain > 40) chunkGain = 40
            score = (score + chunkGain).coerceAtMost(100)
        } else {
            score = (score - 2).coerceAtLeast(0)
        }

        return RiskResult(score, computeLevel(), maxStage, fired, reasons.joinToString(", "))
    }

    private fun computeLevel(): AlertLevel {
        // hard CRITICAL: stage 5 observed + victim confirmed
        if (stage5Seen && victimConfirmed && score >= 70) return AlertLevel.CRITICAL

        val raw = when {
            score >= 90 -> AlertLevel.CRITICAL
            score >= 70 -> AlertLevel.HIGH
            score >= 40 -> AlertLevel.MEDIUM
            score >= 15 -> AlertLevel.LOW
            else -> AlertLevel.NONE
        }

        // alert-level cap by max_stage: cannot be CRITICAL before stage 3
        return when {
            maxStage >= 5 -> raw
            maxStage >= 3 -> if (raw == AlertLevel.CRITICAL) AlertLevel.HIGH else raw
            else -> if (raw.ordinal > AlertLevel.MEDIUM.ordinal) AlertLevel.MEDIUM else raw
        }
    }
}
