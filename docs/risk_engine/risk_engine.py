"""
VoxSentinel Rule-Based Risk Engine (Phase 4 baseline) — final

Changes vs original:
- negative_context_keywords + negative_context_suppression
  (fixes nm07 false positive at stage 4/5)
- per-chunk gain cap 40  (no single chunk can push score > 40)
- alert-level cap by max_stage:
    max_stage <= 1 -> LOW
    max_stage == 2 -> MEDIUM
    max_stage == 3 -> HIGH
    max_stage >= 4 -> CRITICAL allowed
- hard CRITICAL rule (stage 5 + victim confirmation) still overrides
"""

import json
import re
from pathlib import Path

# ---------------------------------------------------------------- config

DEFAULT_CONFIG = {
    "stage_weights": {"0": 0, "1": 10, "2": 15, "3": 20, "4": 35, "5": 40},
    "escalation_bonus": {"3": 5, "4": 15, "5": 20},
    "urgency_multiplier": 1.5,
    "decay_per_chunk": 2,
    "alerts": {"LOW": 20, "MEDIUM": 45, "HIGH": 65, "CRITICAL": 80},
    "per_chunk_gain_cap": 40,
    "keywords": {
        "1": [
            "sbi", "state bank", "rbi", "reserve bank", "bank of india",
            "police", "cyber cell", "crime branch", "trai", "customs",
            "kyc department", "income tax", "it department", "bsnl", "jio",
            "airtel", "vodafone", "insurance", "irctc", "post office",
            "madras high court", "cbi", "enforcement directorate",
            "\u0b9c\u0bbf\u0b93",
        ],
        "2": [
            "verify", "verification", "confirm", "details", "account",
            "registered number", "your name", "date of birth", "aadhaar",
            "\u0b86\u0ba7\u0bbe\u0bb0\u0bcd",
            "pan card", "customer id", "atm card", "debit card",
            "which bank", "mobile number",
        ],
        "3": [
            "immediately", "urgent", "within 24 hours", "24 hours",
            "today only", "last chance", "expire", "expiry", "blocked",
            "block pannuvom", "close", "suspend", "legal action",
            "arrest warrant", "case filed", "fine", "penalty",
            "late fee", "don't delay", "do not delay", "sonner",
            "as soon as possible", "kooda kooda", "seize",
            "\u0bb5\u0bc7\u0bb1\u0bc1\u0bae\u0bc8\u0baf\u0bc1\u0bae\u0bcd",
        ],
        "4": [
            "otp", "one time password", "cvv", "pin", "password",
            "atm pin", "security code", "verification code", "6 digit",
            "four digit", "card number", "account number", "net banking",
            "upi pin", "\u0b93\u0b9f\u0bbf\u0baa\u0bbf",
        ],
        "5": [
            "transfer", "refund", "upi", "gpay", "google pay", "phonepe",
            "paytm", "wallet", "rs ", "rupees", "amount", "payment",
            "deposit", "advance", "processing fee", "activation fee",
            "custom duty", "tax payment", "send money", "pay pannanum",
            "\u0baa\u0bc8",
        ],
    },
    "victim_confirm_keywords": [
        "okay", "sari", "seri", "sollunga", "tell me", "yes", "ok ",
        "wait", "konjam wait", "ippo solren", "how much",
        "\u0b9a\u0bb0\u0bbf", "\u0b9a\u0bca\u0bb2\u0bcd\u0bb2\u0bc1\u0b99\u0bcd\u0b95",
    ],
    "victim_confirm_boost": 10,
    "critical_combo": True,
    "negative_context_keywords": [
        "details venam",
        "card details yenakku venam",
        "card details venam",
        "system la iruku",
        "verify panna vendam",
        "source account",
        "refund already",
        "approve aachu",
        "already approve",
        "already processed",
    ],
    "negative_context_suppression": ["4", "5"],
}

# --------------------------------------------------------------- engine


class RiskEngine:
    def __init__(self, config=None):
        self.cfg = json.loads(json.dumps(DEFAULT_CONFIG))
        if config:
            self._deep_update(self.cfg, config)
        self._compiled = {
            s: [re.compile(r"(?<!\w)" + re.escape(k) + r"(?!\w)", re.I) for k in ks]
            for s, ks in self.cfg["keywords"].items()
        }

    @staticmethod
    def _deep_update(base, over):
        for k, v in over.items():
            if isinstance(v, dict) and k in base and isinstance(base[k], dict):
                RiskEngine._deep_update(base[k], v)
            else:
                base[k] = v

    def _negative_context_hit(self, text_lower):
        for kw in self.cfg.get("negative_context_keywords", []):
            if kw in text_lower:
                return True
        return False

    def _stage_hits(self, text):
        hits = {}
        text_lower = (text or "").lower()
        neg = self._negative_context_hit(text_lower)
        suppress = set(self.cfg.get("negative_context_suppression", [])) if neg else set()
        for stage, patterns in self._compiled.items():
            if stage == "0" or stage in suppress:
                continue
            n = sum(1 for p in patterns if p.search(text_lower))
            if n:
                hits[stage] = n
        return hits

    @staticmethod
    def _max_stage(hits, max_so_far):
        return max([int(s) for s in hits] + [int(max_so_far or 0)])

    def score_chunk(self, text, is_victim_turn, max_stage_so_far, current_score):
        text = (text or "").lower()
        cfg = self.cfg
        hits = self._stage_hits(text)
        max_st = self._max_stage(hits, max_stage_so_far)

        gained = sum(cfg["stage_weights"][s] * min(n, 3) for s, n in hits.items())
        if "3" in hits:
            gained = int(gained * cfg["urgency_multiplier"])

        for st in ("3", "4", "5"):
            if max_st >= int(st):
                gained += cfg["escalation_bonus"][st]

        victim_confirmed = False
        if is_victim_turn:
            for kw in cfg["victim_confirm_keywords"]:
                if kw in text:
                    victim_confirmed = True
                    break
        if victim_confirmed and max_st >= 2:
            gained += cfg["victim_confirm_boost"]

        # cap per-chunk gain so single chunk can't dominate
        gained = min(gained, cfg.get("per_chunk_gain_cap", 40))

        score = max(0, current_score - cfg["decay_per_chunk"] + gained)
        score = min(100, score)

        alert = self.alert_level(score, max_st, victim_confirmed)
        return score, hits, alert, victim_confirmed, max_st

    def alert_level(self, score, max_stage, victim_confirmed):
        cfg = self.cfg

        # numeric level from score
        numeric = "NONE"
        for level in ("CRITICAL", "HIGH", "MEDIUM", "LOW"):
            if score >= cfg["alerts"][level]:
                numeric = level
                break

        # cap by max_stage — cannot be CRITICAL without stage 3+
        order = {"NONE": 0, "LOW": 1, "MEDIUM": 2, "HIGH": 3, "CRITICAL": 4}
        if max_stage <= 1:
            cap = "LOW"
        elif max_stage == 2:
            cap = "MEDIUM"
        elif max_stage == 3:
            cap = "HIGH"
        else:
            cap = "CRITICAL"

        allowed = cap if order[cap] < order[numeric] else numeric

        # hard CRITICAL override (stage 5 + victim confirm)
        if cfg["critical_combo"] and max_stage >= 5 and victim_confirmed:
            return "CRITICAL"

        return allowed

    def run_call(self, chunks):
        chunks = sorted(chunks, key=lambda c: c.get("start_s", 0))
        score, results = 0, []
        for ch in chunks:
            score, hits, alert, vconf, max_st = self.score_chunk(
                ch.get("text", ""),
                ch.get("is_victim_turn", False),
                ch.get("max_stage_so_far", 0),
                score,
            )
            results.append({
                "chunk_id": ch.get("chunk_id"),
                "start_s": ch.get("start_s"),
                "score": score,
                "stage_hits": hits,
                "max_stage": max_st,
                "victim_confirmed": vconf,
                "alert": alert,
            })
        return results


def evaluate(chunks_json_path, config_path=None):
    data = json.loads(Path(chunks_json_path).read_text(encoding="utf-8"))
    cfg = json.loads(Path(config_path).read_text(encoding="utf-8")) if config_path else None
    engine = RiskEngine(cfg)

    by_call = {}
    for ch in data:
        by_call.setdefault(ch["call_id"], []).append(ch)

    print(f"{'call_id':<30} {'final':>5} {'peak':>5} {'max_st':>6} {'alert':>8} {'victim_conf':>11}")
    for cid, chunks in sorted(by_call.items()):
        res = engine.run_call(chunks)
        final = res[-1]["score"]
        peak = max(r["score"] for r in res)
        mst = max(r["max_stage"] for r in res)
        vconf = sum(r["victim_confirmed"] for r in res)
        alert = res[-1]["alert"]
        print(f"{cid:<30} {final:>5} {peak:>5} {mst:>6} {alert:>8} {vconf:>11}")

    out = {cid: engine.run_call(ch) for cid, ch in by_call.items()}
    Path("risk_engine_results.json").write_text(
        json.dumps(out, indent=1, ensure_ascii=False), encoding="utf-8")
    print("\nWrote risk_engine_results.json")


if __name__ == "__main__":
    import sys
    evaluate(sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else None)