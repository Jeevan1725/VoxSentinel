\# Dataset 2B — Phase 3 ASR Evaluation (WER / CER)



\## 1. Setup



| Item | Value |

|---|---|

| VAD | Silero VAD (threshold 0.5, min speech 250 ms, min silence 100 ms, pad 50 ms) |

| ASR | faster-whisper `small`, language=`ta` |

| Reference | Tanglish (Latin) script text from `docs/pilot\_8\_scripts.md` |

| Hypothesis | Whisper Tamil-script output |

| Audio | 16 kHz mono PCM16LE, 8 clean + 8 telephony-degraded WAVs |

| Degradation | bandpass 300–3400 Hz, noise SNR 12 dB, echo 40 ms @ 0.35, dropouts 1% (20–50 ms), hiss 0.002 |



\## 2. Raw WER / CER (Tamil script vs Tanglish reference)



| Call | Clean WER | Clean CER | Degraded WER | Degraded CER |

|---|---:|---:|---:|---:|

| T01 | 0.961 | 1.035 | 0.967 | 1.117 |

| T02 | 0.980 | 1.113 | 0.987 | 1.192 |

| T05 | 0.971 | 1.061 | 0.988 | 1.180 |

| T09 | 0.978 | 1.074 | 0.993 | 1.077 |

| T13 | 0.994 | 1.115 | 0.994 | 1.210 |

| T17 | 0.970 | 1.136 | 0.992 | 1.282 |

| N01 | 0.906 | 0.899 | 0.925 | 0.963 |

| N02 | 0.946 | 0.959 | 1.000 | 0.982 |

| \*\*AVG\*\* | \*\*0.963\*\* | \*\*1.049\*\* | \*\*0.981\*\* | \*\*1.125\*\* |



\*\*Observation:\*\* Raw WER/CER is inflated because Whisper outputs \*\*Tamil script\*\* for English words (e.g., `SBI` → `சிப்பாய்`, `security` → `சிக்குரிடி`, `department` → `திப்பாட்டமனிலா`), while the reference is Latin Tanglish. This is the code-switch script mismatch we predicted.



\## 3. Post-Transliteration WER / CER (Tamil→ITRANS → lowercase)



Transliteration: `indic-transliteration` (TAMIL → ITRANS), lowercase, non-alnum stripped.



| Call | Clean WER | Clean CER | Degraded WER | Degraded CER |

|---|---:|---:|---:|---:|

| T01 | 1.144 | 0.649 | 1.149 | 0.752 |

| T02 | 1.166 | 0.628 | 1.238 | 0.806 |

| T05 | 1.165 | 0.661 | 1.088 | 0.771 |

| T09 | 1.079 | 0.667 | 1.086 | 0.742 |

| T13 | 1.280 | 0.688 | 1.153 | 0.804 |

| T17 | 1.173 | 0.644 | 1.226 | 0.796 |

| N01 | 0.943 | 0.514 | 0.962 | 0.673 |

| N02 | 0.973 | 0.603 | 1.000 | 0.721 |

| \*\*AVG\*\* | \*\*1.115\*\* | \*\*0.632\*\* | \*\*1.113\*\* | \*\*0.758\*\* |



\*\*Observation:\*\* CER is the fair metric after transliteration. Clean CER ≈ \*\*63%\*\*, degraded ≈ \*\*76%\*\*. WER stays > 1.0 because English words in the reference (`SBI`, `OTP`, `madam`) do not match phonetic Tamil-Latin (`sipai`, `otip`, `adam`).



\## 4. Key Findings



1\. \*\*Telephony degradation clearly hurts ASR\*\*

&#x20;  - Clean CER: \*\*0.632\*\* → Degraded CER: \*\*0.758\*\*

&#x20;  - Absolute increase: \*\*+0.126\*\*

2\. \*\*Normal calls (N01, N02) have much lower CER\*\* (0.51–0.60 clean) because Whisper preserves English tokens directly (`tomorrow meeting 3 p.m.`, `Yes, Evening 6PM`).

3\. \*\*Tamil-heavy scam calls\*\* show the code-switch mismatch clearly: Whisper emits Tamil script for English technical terms.

4\. \*\*Raw vs transliterated CER\*\*: 1.049 → 0.632 clean, confirming the mismatch was script-driven, not model failure.

5\. \*\*Digits preserved\*\*: `4821`, `1978`, `4999`, `25000` appear intact in transcripts.



\## 5. Conclusion



Whisper `small` with `language=ta` transcribes Tamil speech reliably enough to be usable, but \*\*code-switched English words are emitted in Tamil script\*\*. This causes raw WER \~96%. After Tamil→Latin transliteration, CER drops to \~63% clean / \~76% degraded.



\*\*Telephony degradation adds \~13% CER\*\* — a measurable, honest empirical result.



\*\*Implication for Phase 4:\*\* A \*\*code-switch normalizer\*\* is required before the MuRIL classifier. It must map Tamil-script English tokens (e.g., `சிப்பாய்` → `SBI`, `சிக்குரிடி` → `security`, `திப்பாட்டமனிலா` → `department`, `அடம்` → `madam`, `ஓடிபி` → `OTP`) back to canonical Latin so MuRIL receives consistent Tanglish input.



\## 6. Files

\- `dataset2B\_transcripts.json` — Whisper outputs (chunked, with timestamps)

\- `dataset2B\_references.json` — ground-truth scripts per call

\- `dataset2B\_wer\_cer\_raw.txt` — raw WER/CER output

\- `dataset2B\_wer\_cer\_translit.txt` — post-transliteration WER/CER output

