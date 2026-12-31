"""Build app/src/main/assets/world.json from the dr5hn countries-states-cities database (ODbL 1.0).

Usage: python tools/build_data.py countries.json states.json   (both from release v5.2.0)
Region ids are "<country>-<iso2>", exactly as an AdventureLog v0.14 server builds them,
so visited regions can be imported from an AdventureLog backup.
"""
import json, sys, unicodedata
from pathlib import Path

countries, states = (json.loads(Path(p).read_text(encoding="utf-8")) for p in sys.argv[1:3])
FIXED = {"AQ": "Antarctica", "BV": "Antarctica", "XK": "Europe", "TF": "Antarctica", "HM": "Antarctica", "GS": "Antarctica"}

def plain(name):
    """Sort key that files Ōsaka under O."""
    return "".join(ch for ch in unicodedata.normalize("NFD", name) if not unicodedata.combining(ch)).casefold()

def continent(c):
    if c["iso2"] in FIXED: return FIXED[c["iso2"]]
    if c["region"] == "Americas":
        return "South America" if c["subregion"] == "South America" else "North America"
    assert c["region"] in ("Africa", "Europe", "Asia", "Oceania"), (c["iso2"], c["region"])
    return c["region"]

by_country = {}
for s in states:
    by_country.setdefault(s["country_code"], {})[f'{s["country_code"]}-{s["iso2"]}'] = s
out = []
for c in sorted(countries, key=lambda c: plain(c["name"])):
    regions = by_country.get(c["iso2"], {})
    rows = [{"i": i, "n": s["name"], "t": (s.get("type") or "").strip().lower()} for i, s in regions.items()]
    rows = rows or [{"i": c["iso2"] + "-00", "n": c["name"], "t": ""}]
    out.append({"c": c["iso2"], "n": c["name"], "cap": c.get("capital") or "", "k": continent(c),
                "lat": round(float(c["latitude"]), 2), "lon": round(float(c["longitude"]), 2),
                "r": sorted(rows, key=lambda r: plain(r["n"]))})
dest = Path(__file__).resolve().parent.parent / "app/src/main/assets/world.json"
dest.write_text(json.dumps(out, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
print(len(out), "countries", sum(len(c["r"]) for c in out), "regions", dest.stat().st_size, "bytes")
