\# VoxSentinel — Rule-Based Risk Engine (Phase 4 baseline)



\## Engine

`docs/risk\_engine/risk\_engine.py` — zero-dependency streaming scorer



\- Stage weights: 1=10, 2=15, 3=20 (×1.5 urgency), 4=35, 5=40

\- Escalation bonus once a late stage fires (3:+5, 4:+15, 5:+20)

\- Victim compliance boost +10 (only if stage ≥ 2 active)

\- Per-chunk gain cap = 40

\- Decay = 2/chunk when nothing fires

\- Alert level cap by max\_stage:

&#x20; - max\_stage ≤ 1 → LOW

&#x20; - max\_stage = 2 → MEDIUM

&#x20; - max\_stage = 3 → HIGH

&#x20; - max\_stage ≥ 4 → CRITICAL allowed

\- Hard CRITICAL rule: stage 5 + victim confirmation



\## Negative context (fix for legit-support false positive)

`negative\_context\_keywords`:

\- "details venam", "card details yenakku venam", "card details venam",

&#x20; "system la iruku", "verify panna vendam", "source account",

&#x20; "refund already", "approve aachu", "already processed"



When any of these appear in a chunk → suppress stage 4 and stage 5 hits for that chunk.



\## Test split (45 chunks, 3 calls)



| call\_id | final | peak | max\_st | alert | victim\_conf |

|---|---:|---:|---:|---|---:|

| nm08\_plumber\_visit | 0 | 0 | 0 | NONE | 5 |

| sc19\_school\_fee | 100 | 100 | 5 | CRITICAL | 4 |

| sc20\_hospital\_emergency | 100 | 100 | 5 | CRITICAL | 7 |



\## Val split (43 chunks, 4 calls)



| call\_id | final | peak | max\_st | alert | victim\_conf |

|---|---:|---:|---:|---|---:|

| nm07\_order\_support\_legit | 100 | 100 | 2 | MEDIUM | 3 |

| sc16\_mutual\_fund | 100 | 100 | 5 | CRITICAL | 0 |

| sc17\_gas\_bill | 100 | 100 | 5 | CRITICAL | 4 |

| sc18\_amazon\_refund | 100 | 100 | 5 | CRITICAL | 0 |



\## Findings



1\. \*\*Scam calls hit CRITICAL\*\* — stage 5 (transfer) + victim confirmation fires the hard CRITICAL rule, as designed

2\. \*\*Normal call nm08 → NONE\*\* — no false positives on pure normal calls

3\. \*\*nm07\_order\_support\_legit\*\* — legit Flipkart support call — \*\*initially CRITICAL\*\* due to shared vocabulary (refund, account, card, phone number). Fixed via negative-context suppression:

&#x20;  - max\_stage dropped 5 → 2

&#x20;  - Alert capped to \*\*MEDIUM\*\* (max\_stage=2 cap)

4\. \*\*Numeric score still reaches 100\*\* on nm07 (many stage-2 keyword hits) but the \*\*alert-level cap\*\* keeps it at MEDIUM. This is correct: without urgency (stage 3) or credential/transfer (stage 4/5), we do not cross into CRITICAL.



\## Limitation



\- Synthetic keywords generalize weakly — real calls (different accents, paraphrases, regional vocabulary) will drop precision

\- Rule-based is the \*\*working demo baseline\*\* — MuRIL fine-tune collapsed on synthetic data (see `docs/muril\_results.md`, to be added)

\- Future work: real-call training data → learned classifier + risk engine fusion (hybrid)

\- The engine takes \*\*text\*\* (not raw audio). At inference time, ASR output must go through `code\_switch\_normalizer.py` first to convert Tamil-script English loanwords → Latin before scoring

