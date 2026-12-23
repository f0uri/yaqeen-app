#!/usr/bin/env python3
"""Validate bundled assets without network (CI-safe)."""
import json
from pathlib import Path

ASSETS = Path(__file__).resolve().parent.parent / "app/src/main/assets"
CANONICAL = [7,286,200,176,120,165,206,75,129,109,123,111,43,52,99,128,111,110,98,135,112,78,118,64,77,227,93,88,69,60,34,30,73,54,45,83,182,88,75,85,54,53,89,59,37,35,38,29,18,45,60,49,62,55,78,96,29,22,24,13,14,11,11,18,12,12,30,52,52,44,28,28,20,56,40,31,50,40,46,42,29,19,36,25,22,17,19,26,30,20,15,21,11,8,8,19,5,8,8,11,11,8,3,9,5,4,7,3,6,3,5,4,5,6]

def load(name):
    with open(ASSETS / name, encoding="utf-8") as f:
        return json.load(f)

quran = load("quran.json")["surahs"]
assert len(quran) == 114, len(quran)
total = 0
for i, s in enumerate(quran):
    assert s["n"] == i + 1
    assert len(s["ayahs"]) == CANONICAL[i], (s["n"], len(s["ayahs"]))
    assert all(t.strip() for t in s["ayahs"])
    total += len(s["ayahs"])
assert total == 6236, total
print(f"Quran OK: 114 surahs, {total} ayahs")

athkar = load("athkar.json")["categories"]
items = sum(len(c["items"]) for c in athkar)
assert len(athkar) == 132 and items > 0
assert all(it["text"].strip() and it["repeat"] >= 1
           for c in athkar for it in c["items"])
print(f"Athkar OK: {len(athkar)} categories, {items} items")
