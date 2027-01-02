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
- WER/CER: clean 0.824 / 0.726, degraded 0.858 / 0.734 (avg)
- Best: `nm07_order_support_legit` (CER 0.213); worst degraded: `sc04_microsoft_virus` (CER 0.994, VAD collapse)
- Chunk annotations: 711 chunks, 707 aligned (99.4%), stages 0–5 all represented
- `docs/dataset2C_wer_cer.md`, `docs/dataset2C_annotations.md`

### ✅ Phase 4 — Code-switch normalizer + MuRIL classifier + Rule-based risk engine

- `code_switch_normalizer.py` — Tamil-script → Latin keyword dict (சிப்பாய்→SBI, ஓடிபி→OTP, etc.)
- MuRIL classifier (`google/muril-base-cased`) — clean-text retry (Option B): **test stage macro F1 0.528**, accuracy 0.75
  - Per-stage F1: stage0=0.83, stage3=0.67, stage4=1.00, stage5=0.67; stage1/2=0.00 (only 2 test samples each)
  - Intent head: F1 0.000 (BCE without pos_weight — documented limitation)
  - `docs/muril_results.md` — honest record: v1 (0.075), v2 (0.159), Option A frozen (0.159), Option B clean (0.528)
  - Decision (pre-registered): ≥ 0.50 → ML head viable → ONNX export + hybrid fusion
- **Rule-based risk engine** (`39ce021`) — Kotlin + Python ports:
  - Stage weights: 1=10, 2=15, 3=20 (×1.5 urgency), 4=35, 5=40
  - Escalation bonus, victim-compliance +10, decay 2/chunk, per-chunk gain cap 40
  - Alert-level cap by `max_stage` (no CRITICAL before stage 3)
  - Hard CRITICAL: stage 5 + victim confirmation
  - Negative-context suppression (`card details yenakku venam`, `system la iruku`, `source account`) — fixes nm07 false positive
  - `docs/risk_engine_results.md`

### ✅ Phase 5 — On-device live demo (rule engine + alert UI)

- `app/src/main/java/com/voxsentinel/capture/RiskEngine.kt` — Kotlin port of the rule-based risk engine
- `app/src/main/java/com/voxsentinel/capture/CodeSwitchNormalizer.kt` — Tamil-script → Latin dict
- `app/src/main/java/com/voxsentinel/capture/DemoTranscriptFeeder.kt` + `assets/demo_transcripts.json` — 8-chunk scam sketch
- `app/src/main/java/com/voxsentinel/capture/CaptureForegroundService.kt` — demo-mode wiring
- `app/src/main/java/com/voxsentinel/capture/AlertActivity.kt` + `app/src/main/res/layout/activity_alert.xml` — red full-screen HANG UP alert
- `app/src/main/java/com/voxsentinel/capture/MainActivity.kt` — Start Capture button wired to `startDemoMode()`
- **Verified on Redmi Note 9 Pro (Android 12 / MIUI 14)**:
  - `POSSIBLE SCAM CALL — HIGH`, risk score 100, stage reached 4/5
  - Matched reasons: `stage3_urgency`, `stage3:24 hours`, `stage4:otp`, `escalation+15`
  - `AlertActivity` Displayed in **138 ms** from Start Capture (logcat confirmed)
  - Alert fires at stage 4 (OTP request) — early warning before money transfer
  - Bug fixed: `ActivityNotFoundException` on first install (stale APK) → `gradlew clean assembleDebug` resolved it
- `docs/phase5_demo.md`

### ⏳ Phase 5b — Live on-device ASR + hybrid MuRIL fusion (pending)

- Port whisper.cpp / CTranslate2 Android for live on-device ASR
- Replace `DemoTranscriptFeeder` with live ASR text stream
- Fuse MuRIL ONNX stage logits with rule score (`final_alert = max(rule, ML)`)
- `HANG UP NOW` → wire to `TelecomManager.endCall()`
- Trusted-contact SMS escalation (consent-based)

### ⏳ Phase 6 — Evaluation + demo + report (pending)

- Time-to-alert metric (the real headline number)
- Per-stage F1, false-alarm rate, latency per 2 s update
- Real role-play calls (5–10 consented) — held-out test set
- Intent-head fix (pos_weight BCE)
- Demo video
- Final report