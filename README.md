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

### ✅ Phase 3B — Dataset 2C (28 calls, 4 voices, 20 archetypes)

- 28 calls (20 scam + 8 normal), 4 voices: Arjun + Bhuvan (scammers), Ishwari + Meera (victims)
- VAD-aligned turn boundaries (`remeasure_timestamps.py`, all 28 calls: aligned == ref_turns)
- `initial_prompt` (Latin Tanglish) + `condition_on_previous_text=False` → ASR runs on faster-whisper `small`
- WER/CER: clean **0.824 / 0.726**, degraded **0.858 / 0.734** (avg)
- Best: `nm07_order_support_legit` (CER 0.213); worst degraded: `sc04_microsoft_virus` (CER 0.994, VAD collapse)
- Chunk annotations: **711 chunks, 707 aligned (99.4%)**, stages 0–5 all represented
- `docs/dataset2C_wer_cer.md`, `docs/dataset2C_annotations.md`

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