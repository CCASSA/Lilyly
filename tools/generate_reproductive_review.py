"""Export the shipped reproductive vocabulary for independent review; never reads user records."""
import argparse
import csv
import hashlib
import io
import json
from pathlib import Path
import re


ROOT = Path(__file__).resolve().parents[1]
CODE = ROOT / "android/app/src/main/java/com/lilyly/app"
OUT = ROOT / "docs/review/reproductive-labels.csv"
TOKEN = r'"(?:[^"\\]|\\.)*"'
GROUP = re.compile(
    rf'^\s*(?:group|TrackingGroup)\(\s*({TOKEN})\s*,\s*({TOKEN})\s*,\s*'
    rf'({TOKEN})\s*,\s*({TOKEN})(?:\.split\("\|"\))?\s*(?:,\s*({TOKEN}))?\s*\)',
    re.MULTILINE,
)
ALIAS = re.compile(rf'^\s*({TOKEN}) to ({TOKEN}),?\s*$', re.MULTILINE)


def read_groups():
    base = (CODE / "SymptomCatalog.kt").read_text(encoding="utf-8")
    base = base.split("internal val cycleTrackingGroups = listOf(", 1)[1].split(") + reproductiveTrackingGroups", 1)[0]
    later = (CODE / "ReproductiveObservations.kt").read_text(encoding="utf-8")
    for block in (base, later):
        groups = list(GROUP.finditer(block))
        expected = len(re.findall(r"^\s*(?:group|TrackingGroup)\(", block, re.MULTILINE))
        if not groups or len(groups) != expected:
            raise ValueError("Catalog declaration changed; update review extraction before publishing")
        for match in groups:
            gid, title, note, choices, source = (json.loads(v) if v else "" for v in match.groups())
            labels = choices.split("|")
            if not all(labels) or len(labels) != len(set(labels)):
                raise ValueError(f"Missing or duplicate choice within {gid}")
            yield gid, title, note, labels, source


def review_csv():
    aliases = dict(
        (json.loads(label), json.loads(alias))
        for label, alias in ALIAS.findall((CODE / "ObservationTerms.kt").read_text(encoding="utf-8"))
    )
    care = (CODE / "ReproductiveCareNote.kt").read_text(encoding="utf-8")
    safety_groups = {}
    for name, body in re.findall(r"private val (\w+) = setOf\((.*?)\)", care, re.DOTALL):
        labels = [json.loads(value) for value in re.findall(TOKEN, body)]
        for label in labels:
            safety_groups.setdefault(label, []).append(name)
    output = io.StringIO()
    writer = csv.writer(output, lineterminator="\n")
    writer.writerow([
        "review_key", "label_as_saved", "group_id", "group_title", "group_context",
        "group_reference_url", "search_aliases", "care_message_paths", "review_status",
    ])
    seen_groups = set()
    labels_seen = set()
    rows = 0
    for gid, title, note, labels, source in read_groups():
        if gid in seen_groups:
            raise ValueError(f"Duplicate Cycle group: {gid}")
        seen_groups.add(gid)
        for label in labels:
            key = hashlib.sha256(label.encode("utf-8")).hexdigest()[:16]
            writer.writerow([key, label, gid, title, note, source, aliases.get(label, ""),
                             "; ".join(safety_groups.get(label, [])), "Pending independent review"])
            rows += 1
            labels_seen.add(label)
    if aliases.keys() - labels_seen or safety_groups.keys() - labels_seen:
        raise ValueError("Some search aliases or care-message paths refer to an unavailable Cycle label")
    return output.getvalue(), (len(seen_groups), len(labels_seen), rows)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true", help="verify checked-in output matches the Kotlin catalog")
    args = parser.parse_args()
    data, totals = review_csv()
    if args.check:
        if not OUT.exists() or OUT.read_text(encoding="utf-8") != data:
            raise SystemExit("Review CSV is stale. Run tools/generate_reproductive_review.py.")
    else:
        OUT.parent.mkdir(parents=True, exist_ok=True)
        OUT.write_text(data, encoding="utf-8")
    print("Groups: %d; unique Cycle labels: %d; label–group pairs: %d" % totals)


if __name__ == "__main__":
    main()
