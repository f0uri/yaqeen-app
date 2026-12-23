#!/usr/bin/env python3
"""Fetch + validate + bundle offline data for Yaqeen.

Sources (never hand-type religious text):
- Quran Uthmani: AlQuran Cloud https://api.alquran.cloud/v1/quran/quran-uthmani
  (Tanzil Uthmani text). Validated: exactly 114 surahs, 6236 ayahs,
  per-surah ayah counts match the canonical counts below.
- Athkar: Hisn al-Muslim official API https://www.hisnmuslim.com/api/ar/
  index husn_ar.json + one JSON per chapter. Text/repeat stored verbatim.
Outputs plain UTF-8 JSON assets in app/src/main/assets/.
"""
import json, sys, urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "app/src/main/assets"
CANONICAL = [7,286,200,176,120,165,206,75,129,109,123,111,43,52,99,128,111,110,98,135,112,78,118,64,77,227,93,88,69,60,34,30,73,54,45,83,182,88,75,85,54,53,89,59,37,35,38,29,18,45,60,49,62,55,78,96,29,22,24,13,14,11,11,18,12,12,30,52,52,44,28,28,20,56,40,31,50,40,46,42,29,19,36,25,22,17,19,26,30,20,15,21,11,8,8,19,5,8,8,11,11,8,3,9,5,4,7,3,6,3,5,4,5,6]

def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": "yaqeen-app-data-fetch"})
    with urllib.request.urlopen(req, timeout=60) as r:
        return json.loads(r.read().decode("utf-8-sig"))

def write_json(name, obj):
    ASSETS.mkdir(parents=True, exist_ok=True)
    raw = json.dumps(obj, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
    path = ASSETS / name
    path.write_bytes(raw)
    print(f"{name}: bytes={len(raw)}")
    return path

def quran():
    data = get("https://api.alquran.cloud/v1/quran/quran-uthmani")["data"]
    surahs = data["surahs"]
    assert len(surahs) == 114, len(surahs)
    total = 0
    out = []
    for i, s in enumerate(surahs):
        assert s["number"] == i + 1
        ayahs = [a["text"] for a in s["ayahs"]]
        assert len(ayahs) == CANONICAL[i], (s["number"], len(ayahs), CANONICAL[i])
        assert all(t.strip() for t in ayahs)
        total += len(ayahs)
        out.append({"n": s["number"], "name": s["name"], "en": s["englishName"],
                    "rev": s["revelationType"], "ayahs": ayahs})
    assert total == 6236, total
    print(f"Quran validated: 114 surahs, {total} ayahs, counts match canonical")
    write_json("quran.json", {"source": "AlQuran Cloud quran-uthmani (Tanzil)", "surahs": out})

def athkar():
    index = get("https://www.hisnmuslim.com/api/ar/husn_ar.json")["العربية"]
    cats = []
    items_total = 0
    for entry in index:
        chapter = get(entry["TEXT"])
        # chapter shape: {title: [ {ID, ARABIC_TEXT, LANGUAGE_ARABIC_TRANSLATED_TEXT, REPEAT, AUDIO}, ... ]}
        items = []
        for _title, arr in chapter.items():
            for it in arr:
                text = (it.get("ARABIC_TEXT") or "").strip()
                if not text:
                    continue
                items.append({"text": text, "repeat": int(it.get("REPEAT") or 1)})
        assert items, entry["TITLE"]
        items_total += len(items)
        cats.append({"id": entry["ID"], "title": entry["TITLE"], "items": items})
    print(f"Athkar validated: {len(cats)} categories, {items_total} items")
    write_json("athkar.json", {"source": "Hisn al-Muslim official API hisnmuslim.com", "categories": cats})

if __name__ == "__main__":
    quran(); athkar(); print("OK")
