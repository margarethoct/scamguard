#!/usr/bin/env python3
"""Train a compact, deterministic logistic model on project-authored synthetic text."""
import collections
import math
from pathlib import Path
import re
import unicodedata

ROOT = Path(__file__).resolve().parent
OUT = ROOT.parents[1] / "android/app/src/main/assets/message-solicitation-v1.tsv"

def read(name):
    return [(int(line[0]), line[2:]) for line in (ROOT / name).read_text(encoding="utf8").splitlines()]

def features(text):
    words = re.findall(r"[a-z0-9]+", unicodedata.normalize("NFKC", text).lower())[:256]
    result = {"w:" + w for w in words if len(w) <= 40}
    result.update("b:" + a + "_" + b for a, b in zip(words, words[1:]) if len(a) + len(b) <= 40)
    for word in words:
        if 4 <= len(word) <= 24:
            bounded = "^" + word + "$"
            result.update("c:" + bounded[i:i+4] for i in range(len(bounded) - 3))
    return result

def main():
    train = read("training.tsv")
    calibration = read("calibration.tsv")
    assert not {text for _, text in train} & {text for _, text in calibration}
    documents = [(y, features(text)) for y, text in train]
    count = collections.Counter(f for _, row in documents for f in row)
    vocab = {f for f, n in count.items() if n >= 2}
    rows = [(y, sorted(row & vocab)) for y, row in documents]
    weights = dict.fromkeys(vocab, 0.0)
    bias = 0.0
    for epoch in range(85):
        grad = dict.fromkeys(vocab, 0.0)
        gradient_bias = 0.0
        rate = 0.25 / (1 + epoch / 70)
        for expected, row in rows:
            score = bias + sum(weights[f] for f in row)
            residual = 1 / (1 + math.exp(-max(-30, min(score, 30)))) - expected
            gradient_bias += residual
            for f in row:
                grad[f] += residual
        bias -= rate * gradient_bias / len(rows)
        for f in vocab:
            weights[f] -= rate * (grad[f] / len(rows) + 0.012 * weights[f])
    quantized = {f: round(w * 1000) for f, w in weights.items() if abs(w) >= 0.012}
    bias = round(bias * 1000)
    scored = [(y, bias + sum(quantized.get(f, 0) for f in features(text))) for y, text in calibration]
    # Require at least a neutral log-odds and prefer higher precision among equal F1 scores.
    candidates = [max(0, value) for _, value in scored] + [0]
    def quality(at):
        tp = sum(y and v >= at for y, v in scored)
        fp = sum(not y and v >= at for y, v in scored)
        fn = sum(y and v < at for y, v in scored)
        return (2 * tp / max(1, 2 * tp + fp + fn), -fp, at)
    threshold = max(candidates, key=quality)
    lines = [f"scamguard-solicitation-v1\t{bias}\t{threshold}"]
    lines.extend(f"{f}\t{quantized[f]}" for f in sorted(quantized))
    OUT.write_text("\n".join(lines) + "\n", encoding="utf8")
    print(f"{len(train)} training, {len(calibration)} calibration, {len(quantized)} weights, {OUT.stat().st_size} bytes")

if __name__ == "__main__":
    main()
