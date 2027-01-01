\# Dataset 2B — Synthetic Telephony Vishing Pilot



\## Generation details

\- TTS: ElevenLabs `eleven\_multilingual\_v2`

\- Scammer voice: Arjun (bx9yHra8BnySloO8G3NG) — male

\- Victim voice: Yazhini (NtmlWSuBXgROV04A4CQ0) — female

\- Format: 16 kHz mono PCM16LE WAV

\- Pauses between turns: 0.8–1.6 s (randomized)

\- Telephony degradation: bandpass 300–3400 Hz, background noise at 12 dB SNR, hiss 0.002, echo 40 ms @ 0.35 gain, packet-loss dropouts 1% probability (20–50 ms)



\## Calls

| Call ID | Intent | Approx duration | Clean file | Degraded file |

|---|---|---:|---|---|

| T01 | Bank/KYC Fraud | \~70 s | T01\_clean.wav | T01.wav |

| T02 | Bank/KYC Fraud | \~75 s | T02\_clean.wav | T02.wav |

| T05 | Digital Arrest (CBI) | \~65 s | T05\_clean.wav | T05.wav |

| T09 | UPI Scam | 84.2 s | T09\_clean.wav | T09.wav |

| T13 | Job/Lottery Scam | 93.2 s | T13\_clean.wav | T13.wav |

| T17 | Tech Support Scam | 80.7 s | T17\_clean.wav | T17.wav |

| N01 | Normal | 32.5 s | N01\_clean.wav | N01.wav |

| N02 | Normal | 25.1 s | N02\_clean.wav | N02.wav |



\## Gender consistency

\- Scammer addresses female victim as "madam"

\- Victim name: Priya / Priya Kumar



\## Not pushed to GitHub

\- WAV files are stored locally at `C:\\platform-tools\\dataset2B\\` (gitignored, privacy/size)

