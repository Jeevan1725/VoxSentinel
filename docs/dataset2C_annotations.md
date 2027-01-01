\# Dataset 2C — Chunk-Level Annotations (Phase 4B)



\## Inputs

\- `dataset2C\_transcripts.json` — Whisper segments (28 calls × clean + degraded)

\- `dataset2C\_transcripts\_normalized.json` — code-switch normalized text

\- `dataset2C\_references\_real.json` — VAD-aligned reference turns



\## Output

\- `dataset2C\_chunk\_annotations.json` — per-chunk labels for MuRIL training



\## Counts

\- Total chunks: \*\*711\*\*

\- Aligned to reference turn (overlap ≥ 0.25): \*\*707 (99.4%)\*\*

\- Unaligned: \*\*4\*\*



\## Stage distribution (clean condition)



| Stage | Chunks |

|---|---:|

| 0 — normal | 103 |

| 1 — authority | 69 |

| 2 — info gathering | 55 |

| 3 — urgency | 75 |

| 4 — credential / remote access | 36 |

| 5 — transfer | 75 |



\## Rules applied

\- Each Whisper segment mapped to the reference turn with highest timestamp overlap

\- \*\*Victim turns inherit the last scammer stage\*\* — prevents false stage-0 labels inside scam calls

\- `max\_stage\_so\_far` field added for monotonic risk-scoring (handles non-linear sequences like sc19: 1 → 3 → 2 → 5)

\- `is\_victim\_turn` boolean + `reference\_turn\_id` for traceability



\## Sample record



```json

{

&#x20; "call\_id": "sc01\_sbi\_kyc\_block",

&#x20; "condition": "clean",

&#x20; "chunk\_id": 0,

&#x20; "start\_s": 0.02,

&#x20; "end\_s": 3.4,

&#x20; "text": "...",

&#x20; "text\_normalized": "...",

&#x20; "stage": 1,

&#x20; "max\_stage\_so\_far": 1,

&#x20; "intent": \["authority"],

&#x20; "entities": \["SBI", "KYC", "account"],

&#x20; "rationale": "overlap 0.85 with turn sc01\_sbi\_kyc\_block\_t01 (scammer, stage 1)",

&#x20; "is\_victim\_turn": false,

&#x20; "reference\_turn\_id": "sc01\_sbi\_kyc\_block\_t01"

}

