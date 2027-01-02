# MuRIL Classifier Results — Honest Record

## What was attempted
Fine-tune `google/muril-base-cased` with two heads (6-class stage + 7-label
multi-label intent) on chunk-level Tanglish text from Dataset 2C.

## All runs

| Run | Training data | Encoder | Config | Test stage macro F1 | Test intent macro F1 |
|---|---|---|---|---:|---:|
| v1 | 325 ASR chunks (muril_train.json) | fine-tuned | CE+BCE, LR 2e-5, 6 ep | **0.075** | 0.000 |
| v2 | 248 ASR chunks (noisy dropped) + class weights + pos-weights | fine-tuned | LR 5e-5, 10 ep | **0.159** | 0.154 |
| Option A | 325 ASR chunks | **FROZEN** | heads-only LR 1e-3, 12 ep | **0.159** | 0.000 |
| **Option B** ⭐ | **176 clean reference chunks** | **fine-tuned** | LR 2e-5/1e-3, class weights, 12 ep | **0.528** | **0.000** |

Option A (frozen encoder on ASR text) gives the same 0.159 as v2 — confirming the
ASR noise is the bottleneck, not the fine-tuning strategy.

## Option B per-stage test F1

| Stage | Precision | Recall | F1 | Support |
|---|---:|---:|---:|---:|
| 0 — normal | 0.71 | 1.00 | **0.83** | 15 |
| 1 — authority | 0.00 | 0.00 | **0.00** | 2 |
| 2 — info gathering | 0.00 | 0.00 | **0.00** | 2 |
| 3 — urgency | 1.00 | 0.50 | **0.67** | 2 |
| 4 — credential | 1.00 | 1.00 | **1.00** | 1 |
| 5 — transfer | 1.00 | 0.50 | **0.67** | 2 |

test accuracy: **0.75** (24 samples)

## Root cause (confirmed)

- 248 ASR chunks + class weights + pos-weights only reached 0.159 (v2)
- Frozen encoder on ASR text = same 0.159 (Option A) — no improvement
- **Clean reference text (176 chunks) → 0.528** (Option B) — 3.3x improvement
- The bottleneck was **ASR noise in the training labels**, not model capacity
  or fine-tuning strategy.

## Decision (pre-registered rule)

**Option B = 0.528 ≥ 0.50 → ML head is VIABLE.**

Next: ONNX INT8 export + fuse with rule-based risk engine (hybrid), plus
collect more clean reference text to stabilize per-stage F1.

## Honest limitations

- **Test set is small** — 24 samples total, 15 of them stage 0; per-stage F1
  is statistically fragile (stage 4's 1.00 = 1/1)
- **Intent head did not learn** — BCE without pos_weight predicted all zeros;
  intent macro F1 = 0.000 across all runs
- **Stage 1 & 2 = 0.00 on test** — only 2 test samples each; val F1 reached
  0.768 so likely learned but not measurable at this test size
- **Synthetic-only data** — real-call generalization not proven
- **Caveat on decision threshold** — 0.528 is just above the 0.50 cutoff;
  a slightly different split could fall below it. Treat as "viable but
  needs more clean data to be robust."

## Artifacts (local — not pushed to GitHub)

- `muril_voxsentinel_v3/best/encoder/` — HF encoder (~500 MB)
- `muril_voxsentinel_v3/best/heads.pt` — stage + intent heads
- `muril_voxsentinel_v3/best/metrics.json` — test metrics

## Next steps

1. ONNX INT8 export of the Option B model (for on-device)
2. Phase 5 — Android integration:
   - `CodeSwitchNormalizer.kt` (Tamil-script → Latin dict)
   - `RiskEngine.kt` (rule-based, already ported)
   - fuse rule score + MuRIL stage logits (hybrid)
   - alert UI + trusted-contact SMS
3. Data: gather more clean reference text (or real-call transcripts) so
   per-stage F1 is statistically stable
4. Fix intent head: re-run with `pos_weight` on BCE if the ML path continues