\# Dataset 2C — ASR WER/CER (28 calls, 4 voices)



\## Setup

\- VAD: faster-whisper built-in `vad\_filter=True`

\- ASR: faster-whisper small, language=ta

\- initial\_prompt: Latin Tanglish (forces Latin script)

\- condition\_on\_previous\_text=False

\- 28 calls (20 scam + 8 normal), 4 voices (Arjun, Bhuvan / Ishwari, Meera)

\- Reference: dataset2C\_references\_real.json (VAD-aligned timestamps)



\## Per-call results

\[paste full per-call table from dataset2C\_wer\_cer\_2C.txt]



\## AVG

\[clean   ] raw WER=0.824 CER=0.726 | norm WER=0.819 CER=0.722

\[degraded] raw WER=0.858 CER=0.734 | norm WER=0.857 CER=0.732



\## Notes

\- Clean WER \~0.82 / CER \~0.73 avg (improved from Dataset 2B: \~0.96 WER / \~1.05 CER)

\- Degraded audio has harder cases: sc04, sc19, sc17 (VAD collapses → CER \~0.99, segment count drops to 1–3)

\- Best calls: nm07\_order\_support\_legit (CER 0.213), sc15\_fake\_police\_video (0.368), sc12\_olx\_qr (0.393) — English-heavy speech preserved better

\- Reference is Latin Tanglish; Whisper still emits Tamil script for Tamil words → WER remains inflated; this is a known code-switch ASR artifact

\- Telephony degradation recipe (noise 12 dB + echo 40 ms + dropouts 1%) may be slightly too aggressive for some calls

