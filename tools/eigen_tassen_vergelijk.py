"""Compares the inventories written down by tools/autocheck/eigen_tassen.txt: usage python eigen_tassen_vergelijk.py <client log>"""
import re, sys

foto, nu = {}, None
for r in open(sys.argv[1], encoding="utf8", errors="replace"):
    m = re.search(r"KLUISFOTO (\S+)", r)
    if m:
        nu = foto.setdefault(m.group(1), {})
    m = re.search(r"/data get entity @s (\S+) -> (.*)", r)
    if m and nu is not None:
        v = re.sub(r"^.*?has the following entity data: ", "", m.group(2)).strip()
        nu[m.group(1)] = re.sub(r"duration: \d+", "duration: *", v)
fout = 0
for n in foto:
    if not n.endswith("_voor") or n.startswith("einde"):
        continue
    a, b = foto[n], foto.get(n[:-5] + "_na")
    if b is None:
        print("ONTBREEKT", n); fout += 1; continue
    anders = [k for k in a if k != "Dimension" and a[k] != b.get(k)]
    print(("GELIJK  " if not anders else "ANDERS  "), n[:-5], "vakken:", a.get("Inventory", "").count("Slot:"))
    for k in anders:
        fout += 1
        print("   voor", k, a[k][:1500]); print("   na  ", k, str(b.get(k))[:1500])
for n in foto:
    if "_stop" in n:
        print("  onderweg", n, "vakken:", foto[n].get("Inventory", "").count("Slot:"), "uitrusting:", foto[n].get("equipment", "-")[:90])
# a trip that was swallowed (a story scene holds the player): then the stop says nothing about that place
for n in foto:
    w = foto[n].get("Dimension", "")
    m2 = re.search(r"_stop\d+_(.+)$", n)
    if m2 and w and m2.group(1) != "guhpixel" and "guhs:" + m2.group(1) not in w:
        fout += 1
        print("NIET AANGEKOMEN", n, "staat in", w)
# a bag that is still the one from home proves nothing
for n in foto:
    m = re.match(r"(.+)_stop\d+_(.+)", n)
    v = foto.get(m.group(1) + "_voor", {}) if m else {}
    if m and v.get("Inventory", "").count("Slot:") > 5 and v["Inventory"] == foto[n].get("Inventory") and not re.search("thuis|herlog|na_start|terug|wakker", m.group(2)):
        fout += 1
        print("NIET GEWISSELD", n, "(route telt niet)")
n = sum(1 for k in foto if k.endswith("_voor") and k[:-5] + "_na" in foto)
print("VERGELEKEN:", n, "" if n else "(dus niets bewezen)")
print("FOUTEN:", fout)
