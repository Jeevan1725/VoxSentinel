# VoxSentinel — Privacy-Preserving Edge AI for Real-Time Voice Phishing Detection

VoxSentinel is an on-device, offline Android framework for detecting voice phishing during an active phone call, built for Indian code-mixed speech (Tamil/Kannada + English) on budget hardware.

## Status

### ✅ Phase 1 — Live Dual-Party Capture
- Shizuku UserService with `com.android.shell` attribution fix
- `ContextWrapper` reporting `com.android.shell` + `AttributionSource(uid=2000, package="com.android.shell")`
- `AudioRecord.Builder.setContext(shellContext)` + `Binder.clearCallingIdentity()`
- Foreground Service + TelephonyCallback (auto start on OFFHOOK, auto stop on IDLE)
- 16 kHz mono PCM16LE over localhost TCP
- Verified both sides audible on real calls (VoLTE ON and OFF), no speakerphone, no root, no OEM lock-in
- Tag: `v0.1-capture`

### ✅ Phase 2 — Tamil-English Vishing Taxonomy + Dataset 2B
- `docs/taxonomy_v1.md` — 5-stage taxonomy (Authority → Info → Urgency → Credential → Transfer) + 5 multi-label intents
- `docs/scripts_dataset2B.md` — 20 Tanglish scam scripts + 10 normal scripts
- `docs/pilot_8_scripts.md` — 8 longer natural scripts
- `docs/dataset_strategy.md` — three-tier dataset plan
- `docs/dataset2B_metadata.md` — 8 synthetic telephony calls
- 16 WAV files generated via ElevenLabs (`eleven_multilingual_v2`) with telephony degradation (bandpass 300–3400 Hz, noise SNR 12 dB, echo 40 ms, dropouts 1%, hiss 0.002)

### ✅ Phase 3 — VAD + ASR + WER/CER Evaluation
- Silero VAD (threshold 0.5, min speech 250 ms, min silence 100 ms)
- faster-whisper `small`, `language=ta`
- `dataset2B_transcripts.json` (chunk-level with timestamps)
- `dataset2B_references.json` (ground truth Tanglish text)
- Raw WER/CER: clean 0.963/1.049, degraded 0.981/1.125
- Post-transliteration CER (Tamil→ITRANS): clean 0.632, degraded 0.758
- Key finding: telephony degradation adds +0.126 CER; Whisper outputs Tamil script for English words (code-switch mismatch)
- `docs/dataset2B_wer_cer.md`

### ⏳ Phase 4 — Code-switch normalizer + MuRIL + risk engine
### ⏳ Phase 5 — On-device integration + alert UI
### ⏳ Phase 6 — Evaluation + demo + report

## Capture Attribution Fix
Naive Shizuku calls fail with:
`AppOps SecurityException: package ... under uid 2000`

Fixed using:
- `ContextWrapper` reporting `com.android.shell`
- Explicit `AttributionSource(uid=2000, package="com.android.shell")`
- `AudioRecord.Builder.setContext(shellContext)`
- `Binder.clearCallingIdentity()`