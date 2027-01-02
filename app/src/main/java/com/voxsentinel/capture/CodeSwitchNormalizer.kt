package com.voxsentinel.capture

/**
 * Code-switch normalizer — Kotlin port of the Phase 4A Python dict.
 * Maps Tamil-script loanwords to canonical Latin forms so the rule engine
 * and ML head see consistent tokens regardless of ASR script drift.
 *
 * In the live pipeline call this BEFORE RiskEngine.scoreChunk() on raw
 * Whisper output; RiskEngine also normalizes internally as a safety net.
 */
object CodeSwitchNormalizer {

    private val dictionary: Map<String, String> = mapOf(
        // documented entries (docs: Phase 4A)
        "சிப்பாய்" to "SBI",
        "சிக்குரிடி" to "security",
        "திப்பாட்டமனிலா" to "department",
        "ஓடிபி" to "OTP",
        // extended loanword table
        "போலீஸ்" to "police",
        "வங்கி" to "bank",
        "அக்கவுண்ட்" to "account",
        "கார்டு" to "card",
        "டிரான்ஸ்ஃபர்" to "transfer",
        "மணி" to "money",
        "அரெஸ்ட்" to "arrest",
        "பாஸ்வர்ட்" to "password",
        "கேசு" to "case",
        "டிபார்ட்மென்ட்" to "department",
        "வெரிஃபை" to "verify",
        "சஸ்பெண்ட்" to "suspend",
        "பிளாக்" to "block",
        "ஃப்ரீஸ்" to "freeze",
        "உடனே" to "immediately",
        "இன்கம் டேக்ஸ்" to "income tax",
        "ஆதார்" to "aadhaar",
        "பேன்" to "PAN",
        "சைபர் கிரைம்" to "cyber crime",
        "கம்ப்ளைன்ட்" to "complaint",
        "அப்ளிகேஷன்" to "application",
        "இன்ஸ்டால்" to "install",
        "லிங்க்" to "link",
        "ரெஃபண்ட்" to "refund",
        "பேமென்ட்" to "payment"
    )

    /** Tamil-script keywords → Latin canonical form. Case-insensitive. */
    fun normalize(text: String): String {
        var out = text
        for ((ta, en) in dictionary) {
            out = out.replace(ta, en, ignoreCase = true)
        }
        return out
    }
}
