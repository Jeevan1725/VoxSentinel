\# VoxSentinel — Dataset Strategy



\## Tier 1 — Existing resources

\- INDICA Tamil subset: bootstrap/validate IndicWhisper Tamil

\- ScamBranch Tamil-English: augment MuRIL classifier text training

\- ICFD-31k: annotation methodology + English/Hinglish benchmark comparison

\- Chakravyuh-Bench Tamil: held-out classifier generalization test



\## Tier 2 — Synthetic Tanglish transcripts (2A)

\- Scenario × persona generation (LLM), 5-stage chunk labels, intents, entities, rationale

\- Main text training set for MuRIL



\## Tier 3 — Synthetic telephony audio (2B)

\- 8 pilot scripts: T01, T02, T05, T09, T13, T17, N01, N02

\- TTS Tamil + English voices, turn-wise with 0.8–2.0 s pauses

\- Degradation: 300–3400 Hz bandpass, background noise, hiss, echo, packet loss, low-bitrate compression

\- Output: 16 kHz mono PCM16LE

\- Used for ASR WER/CER (clean vs degraded), classifier robustness, live demo



\## Optional anchor

\- 1–2 real consent-based recorded calls using the working auto-capture APK



\## Splits

\- Train/Val/Test by speaker + script family; no chunk leakage

