"""Score human relevance labels against the captured rules, including missed cases."""
import json
from collections import Counter
from pathlib import Path
import sys


def classify(prediction, relevant):
    if relevant is None:
        return "pending"
    if relevant:
        return "TP" if prediction else "FN"
    return "FP" if prediction else "TN"


directory = Path(sys.argv[1])
snapshot = json.loads((directory / "snapshot.json").read_text())
labels = json.loads((directory / "labels.json").read_text())
counts = {guide: Counter() for guide in snapshot["guides"]}
regex_counts = {guide: Counter() for guide in counts}
remaining = {(path, guide) for path in snapshot["files"] for guide in counts}
cases = []
for label in labels:
    path, guide = label["file"], label["guide"]
    if (path, guide) not in remaining:
        raise SystemExit(f"중복되거나 알 수 없는 항목입니다. {path} / {guide}")
    remaining.remove((path, guide))
    rule = snapshot["files"][path]["rules"][guide]
    matched = bool(rule["matches"])
    relevant = label["relevant"]
    if relevant is not None and type(relevant) is not bool:
        raise SystemExit("relevant에는 true, false, null만 사용할 수 있습니다.")

    regex_result = classify(matched, relevant)
    result = classify(rule["applicable"] and matched, relevant)
    regex_counts[guide][regex_result] += 1
    counts[guide][result] += 1
    cases.append(dict(label, result=result, regex_result=regex_result, applicable=rule["applicable"]))

if remaining:
    raise SystemExit("판정 목록에 누락된 파일과 지침이 있습니다.")


def metrics(counter):
    tp, fn, fp = counter["TP"], counter["FN"], counter["FP"]
    return {
        **{key: counter[key] for key in ("FN", "TP", "FP", "TN", "pending")},
        "recall": tp / (tp + fn) if tp + fn else None,
        "precision": tp / (tp + fp) if tp + fp else None,
        "f1": 2 * tp / (2 * tp + fp + fn) if 2 * tp + fp + fn else None,
    }


print(json.dumps({
    "total": metrics(sum(counts.values(), Counter())),
    "guides": {guide: metrics(values) for guide, values in counts.items()},
    "regex_only": {guide: metrics(values) for guide, values in regex_counts.items()},
    "cases": sorted(cases, key=lambda case: case["result"] != "FN"),
}, ensure_ascii=False, indent=2))
