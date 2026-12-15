"""
1.14 Guhscape golf 4, agent monsters: every non-boss model of the models session in the mod.
- copies geo + animation + textures (no previews, no boss variants Roetsnoet / Prutsel) to
  assets/guhs/geckolib/{models,animations}/entity/guhscape/<model>.* and assets/guhs/textures/entity/guhscape/<png>
- copies gevechtsdata.json and verborgen_botten.json to data/guhs/guhscape/ (read by mob/model/GsModelData, both sides)
- writes the Dutch texts (nl_nl and en_us the same): entity names and examine texts per spawn id, command/zoo messages

The spawn ids follow the same rule as GsModelData.java:
  base model                      -> <model>               (not for the zwermrat helper and the outfit-less mika_schurk)
  variant whose key is its name   -> <variant>             (reuzenspin, rode_spin, rat, mosreus, ...)
  other variants                  -> <model>_<variant>     (koe_kalf, golem_blauw, ...)
  mika_schurk's outfits           -> mika_schurk_<outfit>  (always)

Standalone (from the project root): python tools/features/guhscape_monsters.py
"""
import json
import os
import re
import shutil

BRON = r"C:\Users\Juiced\Documents\GuhScape boss models\GuhScape_modellen"
A = os.path.join("src", "main", "resources", "assets", "guhs")
D = os.path.join("src", "main", "resources", "data", "guhs", "guhscape")

BAZEN = {"rattenkoning", "hatsjoerak", "ritme_mika", "takkenkroon", "mosmoeke", "spierbal", "baron_bloedworst", "reuzenmol",
         "zeevads", "reuzendutkrab", "snotje", "ritmesifon", "kaasbrok", "stekje"}
# the base of these is not a monster of its own (the swarm rat is the Rattenkoning's helper; mika_schurk needs an outfit)
GEEN_BASIS = {"rattenzwerm_ratje", "mika_schurk"}

TEKSTEN = {
    "gui.guhs.guhscape.monster.onbekend": "Dat monster ken ik niet: %s",
    "gui.guhs.guhscape.monster.geen_variant": "Die variant heeft %s niet. Kies uit: %s",
    "gui.guhs.guhscape.monster.gezet": "Daar staat hij: %s.",
    "gui.guhs.guhscape.monster.niet_in": "Ga eerst naar Guhscape (/guhs guhscape in).",
    "gui.guhs.guhscape.monster.dierentuin": "Welkom in de dierentuin: %s beesten op een rij. Niet voeren, njeg.",
    "gui.guhs.guhscape.monster.dierentuin.rij": "Rij %s van %s.",
    "gui.guhs.guhscape.monster.dierentuin.weg": "De dierentuin is leeg geveegd (%s beesten).",
    "gui.guhs.guhscape.monster.vredig": "Dat beestje doet niemand kwaad. Laat het maar lekker scharrelen.",
    "entity.guhs.gs_stad_koe": "Koe",
    "entity.guhs.gs_stad_schaap": "Schaap",
}


def slug(s):
    return re.sub(r"[^a-z0-9]+", "_", s.lower()).strip("_")


def naam(s):
    return s[:1].upper() + s[1:] if s else s


def spawn_ids(data):
    """[(spawn id, model, variant key or '', entry)] in the data's order."""
    uit = []
    for m, v in data.items():
        if m.startswith("_") or m in BAZEN:
            continue
        if m not in GEEN_BASIS:
            uit.append((m, m, "", v))
        for k, var in (v.get("varianten") or {}).items():
            if var.get("rol") == "baas":
                continue
            entry = dict(v)
            entry.update(var)
            sid = k if k == slug(var.get("naam_nl", "")) and m != "mika_schurk" else m + "_" + k
            uit.append((sid, m, k, entry))
    return uit


def kopieer(data):
    modellen = [m for m in data if not m.startswith("_") and m not in BAZEN]
    for sub in ("models", "animations"):
        os.makedirs(os.path.join(A, "geckolib", sub, "entity", "guhscape"), exist_ok=True)
    tex = os.path.join(A, "textures", "entity", "guhscape")
    os.makedirs(tex, exist_ok=True)
    n = 0
    for m in modellen:
        src = os.path.join(BRON, m)
        shutil.copyfile(os.path.join(src, m + ".geo.json"), os.path.join(A, "geckolib", "models", "entity", "guhscape", m + ".geo.json"))
        shutil.copyfile(os.path.join(src, m + ".animation.json"),
                        os.path.join(A, "geckolib", "animations", "entity", "guhscape", m + ".animation.json"))
        baas = [k for k, var in (data[m].get("varianten") or {}).items() if var.get("rol") == "baas"]
        for f in os.listdir(src):
            if not f.endswith(".png") or f.endswith("_preview.png"):
                continue
            if any(f.startswith(m + "_" + b) for b in baas):
                continue   # (Roetsnoet, Prutsel: not in golf 4)
            shutil.copyfile(os.path.join(src, f), os.path.join(tex, f))
            n += 1
    os.makedirs(D, exist_ok=True)
    for f in ("gevechtsdata.json", "verborgen_botten.json"):
        shutil.copyfile(os.path.join(BRON, f), os.path.join(D, f))
    return modellen, n


def teksten(data, ids):
    t = dict(TEKSTEN)
    for m, v in data.items():
        if m.startswith("_") or m in BAZEN:
            continue
        t["entity.guhs.gs_" + m] = "Mika-schurk" if m == "mika_schurk" else "Zwermrat" if m == "rattenzwerm_ratje" else naam(v["naam_nl"])
    for sid, m, k, e in ids:
        t["entity.guhs.gs_" + sid] = naam(e["naam_nl"])
        t["gui.guhs.guhscape.monster.onderzoek." + sid] = e.get("examine") or "Een " + e["naam_nl"] + "."
    return t


def build():
    with open(os.path.join(BRON, "gevechtsdata.json"), encoding="utf-8") as f:
        data = json.load(f)
    modellen, n = kopieer(data)
    ids = spawn_ids(data)
    t = teksten(data, ids)
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", taal + ".json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        d.update(t)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=2, ensure_ascii=False)
            f.write("\n")
    return modellen, n, ids, t


if __name__ == "__main__":
    modellen, n, ids, t = build()
    print(f"guhscape_monsters: {len(modellen)} models, {n} textures, {len(ids)} spawn ids, {len(t)} texts")
    print(" ".join(s for s, _, _, _ in ids))
