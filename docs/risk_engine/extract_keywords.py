"""
extract_keywords.py - mine discriminative keywords per stage from muril_train.json
so the risk engine lexicon is learned from YOUR data instead of hand-written.

Usage:  python extract_keywords.py muril_train.json risk_config.json
Then:   python risk_engine.py muril_test.json risk_config.json
"""
import json, re, sys, math
from collections import Counter, defaultdict
from pathlib import Path

STOP = set("""the a an and or of to in on for with is are was were be been i you he she
it we they me him her us them my your his its our their this that these those
am do does did done have has had having will would can could should may might
so but if then than too very just also now here there what when where which who
whom how why yes no ok okay enna ippo pa""" .split())

def tokenize(text):
    text = text.lower()
    text = re.sub(r"[^a-z\u0b80-\u0bff\s]", " ", text)  # keep Latin + Tamil
    return [t for t in text.split() if t not in STOP and len(t) > 1]

def main(train_path, out_path):
    data = json.loads(Path(train_path).read_text(encoding="utf-8"))
    stage_docs = defaultdict(Counter)
    stage_tot = Counter()
    for ch in data:
        st = str(ch.get("stage", 0))
        stage_docs[st].update(tokenize(ch.get("text", "")))
        stage_tot[st] += 1

    n_stages = len(stage_docs)
    result = {}
    for st, counts in stage_docs.items():
        others = sum(c for s, cnt in stage_docs.items() if s != st
                     for c in cnt.values())
        scored = []
        for w, c in counts.items():
            if c < 2:
                continue
            other_c = sum(stage_docs[s].get(w, 0) for s in stage_docs if s != st)
            # simple log-odds: frequent here, rare elsewhere
            lift = math.log((c + 1) / (other_c + 1))
            scored.append((lift * math.log1p(c), w, c, other_c))
        scored.sort(reverse=True)
        result[st] = [w for _, w, _, _ in scored[:25]]

    config = {"keywords": {st: result.get(st, []) for st in
                           ["1", "2", "3", "4", "5"]}}
    Path(out_path).write_text(json.dumps(config, indent=1, ensure_ascii=False),
                              encoding="utf-8")
    print(f"Wrote {out_path}")
    for st in ["1", "2", "3", "4", "5"]:
        print(f"stage {st}: {', '.join(result.get(st, [])[:12])}")

if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
