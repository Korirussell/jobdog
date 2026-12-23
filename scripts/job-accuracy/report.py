"""Usage: python3 report.py sample.csv"""
import csv
import math
import sys

from sample import LABELS

ANSWERS = {"yes": True, "y": True, "no": False, "n": False}


def interval(correct, total, z=1.96):
    rate = correct / total
    middle = (rate + z * z / (2 * total)) / (1 + z * z / total)
    margin = z * math.sqrt(rate * (1 - rate) / total + z * z / (4 * total * total)) / (1 + z * z / total)
    return max(0.0, middle - margin), min(1.0, middle + margin)


def answers(rows, label):
    found = []
    for number, row in enumerate(rows, start=2):
        value = row[label].strip().lower()
        if value and value not in ANSWERS:
            raise SystemExit(f"Row {number}, {label}: use yes or no, not {row[label]!r}")
        if value:
            found.append(ANSWERS[value])
    return found


def report(rows):
    lines = []
    for label in LABELS:
        given = answers(rows, label)
        if not given:
            lines.append(f"{label}: no labels yet")
            continue
        low, high = interval(sum(given), len(given))
        lines.append(f"{label}: {sum(given)} of {len(given)} correct ({sum(given) / len(given):.0%}, "
                     f"95% range {low:.0%} to {high:.0%}), {len(rows) - len(given)} unlabeled")
    return lines


if __name__ == "__main__":
    with open(sys.argv[1], newline="", encoding="utf-8-sig") as sheet:
        print("\n".join(report(list(csv.DictReader(sheet)))))
