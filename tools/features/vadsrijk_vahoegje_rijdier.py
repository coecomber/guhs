"""
Vahoegje groeit (2026-11-28): the grown-up Vahoegje as a flying MOUNT (RijdierSoort.VAHOEGJE, after the Mika Keizer).

Built from the pet model (vadsrijk_draak.py: geckolib/models/entity/vadsrijk/wezens/vahoegje.geo.json, 256x40 UV, texture
textures/vadsrijk/z3bazen/vahoegje.png at 4x): every cube, pivot and keyframe position scaled up x SCHAAL, plus a little dragon
saddle on its back (pink leather with brass trim, painted into a new strip below the pet's UV: the texture grows to 256x64).
Animations for the mount controller (RijdierEntity "beweeg"): idle, hop (walk), ren (run), sprong (in the air: a looping wing
flap). Also the saddle item icon (vr_item_zadel_vahoegje) and the texts (Dutch; en_us the same).

Standalone (from the project root): python tools/features/vadsrijk_vahoegje_rijdier.py
"""
import copy
import json
import os

from PIL import Image, ImageDraw

SCHAAL = 1.75
A = os.path.join("src", "main", "resources", "assets", "guhs")
PET_GEO = os.path.join(A, "geckolib", "models", "entity", "vadsrijk", "wezens", "vahoegje.geo.json")
PET_ANI = os.path.join(A, "geckolib", "animations", "entity", "vr_huisdier_vahoegje.animation.json")
PET_TEX = os.path.join(A, "textures", "vadsrijk", "z3bazen", "vahoegje.png")
UIT_GEO = os.path.join(A, "geckolib", "models", "entity", "vr_eco_vahoegje.geo.json")
UIT_ANI = os.path.join(A, "geckolib", "animations", "entity", "vr_eco_vahoegje.animation.json")
UIT_TEX = os.path.join(A, "textures", "entity", "vr_eco_vahoegje.png")
ZADEL_TEX = os.path.join(A, "textures", "item", "vadsrijk", "economie", "vr_item_zadel_vahoegje.png")

LEER, RAND, GOUD = (232, 104, 168), (150, 52, 110), (246, 204, 96)
# the saddle's UV strip (texture units, 256 wide): leather at (0, 44) 8x8, trim at (8, 44) 8x8, brass at (16, 44) 8x8
VLAK = {"leer": (0, 44), "rand": (8, 44), "goud": (16, 44)}

# (also the round-3 movement texts below: mounts + the C-leap on the continent)
TEKSTEN = {
    "entity.guhs.vr_eco_vahoegje": "Vahoegje (groot)",
    "vadsrijk.economie.rijdier.vahoegje": "Vahoegje",
    "vadsrijk.economie.rijdier.eigen.vahoegje": "Vahoegje is groot genoeg om op te rijden, en hij kan VLIEGEN! Spring = omhoog, kijk omlaag en rij door = duiken.",
    "vadsrijk.economie.stal.nog_niet.vahoegje": "Vahoegje is nog te klein om te berijden. Na de Mika Keizer is hij groot genoeg.",
    "item.guhs.vr_item_zadel_vahoegje": "Drakenzadel van Vahoegje",
    "vadsrijk.rijdier.bron.api.vahoegje_keizer": "Versla de Mika Keizer: dan is Vahoegje groot genoeg om te berijden (en te vliegen).",
    # the growth (VahoegjeGroei)
    "vadsrijk.vahoegje.groei.titel": "Vahoegje groeit!",
    "vadsrijk.vahoegje.groei.onder": "Stadium %s van %s",
    "vadsrijk.vahoegje.groei.chat": "Vahoegje groeit dankzij de terugwinst van vahoegheid die de Mika's gestolen hadden! Njeg, wat een flinke draak.",
    "vadsrijk.vahoegje.groei.sterker": "Drakenwarmte is nu %s%% sterker.",
    "vadsrijk.vahoegje.groei.inhaal": "Vahoegje is gegroeid terwijl je weg was: stadium %s van %s. Vahoeg!",
    "vadsrijk.vahoegje.groei.keizer.titel": "Vahoegje is volgroeid!",
    "vadsrijk.vahoegje.groei.keizer.onder": "Stadium %s van %s: groot genoeg om te berijden",
    "vadsrijk.vahoegje.groei.keizer.chat": "Alle gestolen vahoegheid is terug! Vahoegje is zo groot dat je op hem kunt rijden, en hij VLIEGT. Fluit hem met je rijfluitje. VAHOEEEG!",
    "vadsrijk.vahoegje.groei.scherm": "Vahoegje groeit: stadium %s/%s",
    # round 3 (Ronde 19): the C-leap's 2 charges on the continent (kern.SprongLes)
    "vadsrijk.kern.sprongles.titel": "Het vasteland is groot!",
    "vadsrijk.kern.sprongles.onder": "Je C-sprong kan hier 2 keer opladen",
    "vadsrijk.kern.sprongles.1": "Vahoeg, wat een land! Hier kan je Knuffelsprong (%s) 2 keer opladen: spring twee keer kort na elkaar, en elke lading komt in ~5 tellen terug.",
    "vadsrijk.kern.sprongles.2": "De twee bolletjes onder je sprongknop laten zien hoeveel sprongen klaarstaan. Op de eilanden is het weer 1, njeg.",
    "vadsrijk.kern.sprongles.probeer": "Probeer het: druk 2x kort na elkaar op %s!",
    "vadsrijk.kern.sprongles.top": "Top! Twee sprongen achter elkaar. VAHOEG!",
    # round 3: the Pluimguh training (rijdier.PluimTraining)
    "vadsrijk.rijdier.pluimtraining.klaar": "Je Pluimguh is getraind! Voortaan rent hij overal 50%% sneller, ook op de eilanden. Njeg, wat een renner!",
    "vadsrijk.rijdier.pluimtraining.scherm": "Getraind: +50%% snelheid",
}


def schaal_geo(geo):
    g = copy.deepcopy(geo)
    d = g["minecraft:geometry"][0]
    d["description"]["identifier"] = "geometry.vr_eco_vahoegje"
    d["description"]["texture_height"] = 64
    d["description"]["visible_bounds_width"] = 4
    d["description"]["visible_bounds_height"] = 4
    top = 0.0
    for b in d["bones"]:
        if "pivot" in b:
            b["pivot"] = [v * SCHAAL for v in b["pivot"]]
        for c in b.get("cubes", []):
            c["origin"] = [v * SCHAAL for v in c["origin"]]
            c["size"] = [v * SCHAAL for v in c["size"]]
            if "pivot" in c:
                c["pivot"] = [v * SCHAAL for v in c["pivot"]]
            if "inflate" in c:
                c["inflate"] = c["inflate"] * SCHAAL
            if b["name"] == "body":
                top = max(top, c["origin"][1] + c["size"][1])

    def kubus(o, s, vlak):
        u, v = VLAK[vlak]
        f = {k: {"uv": [u, v], "uv_size": [8, 8]} for k in ("north", "south", "east", "west", "up", "down")}
        return {"origin": o, "size": s, "uv": f}

    zadel = {"name": "zadel", "parent": "body", "pivot": [0, top, 0], "cubes": [
        kubus([-4.5, top, -3.5], [9, 1.6, 8], "leer"),
        kubus([-4.7, top - 0.2, -3.7], [9.4, 0.6, 8.4], "rand"),
        kubus([-1.5, top + 1.6, -3.4], [3, 2.6, 1.6], "goud"),        # the horn at the front
        kubus([-4.5, top + 1.6, 3.0], [9, 1.4, 1.2], "rand"),         # the cantle at the back
        kubus([-5.2, top - 5.5, -0.6], [0.6, 5.5, 1.2], "rand"),     # straps
        kubus([4.6, top - 5.5, -0.6], [0.6, 5.5, 1.2], "rand"),
        kubus([-5.6, top - 6.6, -1.0], [1.4, 1.2, 2.0], "goud"),     # stirrups
        kubus([4.2, top - 6.6, -1.0], [1.4, 1.2, 2.0], "goud"),
    ]}
    d["bones"].append(zadel)
    return g, top


def schaal_anim(ani):
    out = {}
    for naam, a in ani["animations"].items():
        a = copy.deepcopy(a)
        for b in a.get("bones", {}).values():
            if "position" in b and isinstance(b["position"], dict):
                b["position"] = {t: [v * SCHAAL for v in w] if isinstance(w, list) else w for t, w in b["position"].items()}
        out[naam] = a
    ren = copy.deepcopy(out["hop"])
    ren["animation_length"] = round(out["hop"]["animation_length"] * 0.7, 3)
    for b in ren["bones"].values():
        for kan, kf in list(b.items()):
            if isinstance(kf, dict):
                b[kan] = {str(round(float(t) * 0.7, 3)): w for t, w in kf.items()}
    out["ren"] = ren
    flap = lambda s: {"0.0": [0, 0, -50 * s], "0.25": [0, 0, 35 * s], "0.5": [0, 0, -50 * s]}
    out["sprong"] = {"loop": True, "animation_length": 0.5, "bones": {
        "wing_l": {"rotation": flap(1)}, "wing_r": {"rotation": flap(-1)},
        "root": {"position": {"0.0": [0, 0, 0], "0.25": [0, 1.5, 0], "0.5": [0, 0, 0]}},
        "tail": {"rotation": {"0.0": [10, 0, 0], "0.25": [-6, 0, 0], "0.5": [10, 0, 0]}},
        "leg_fl": {"rotation": {"0.0": [-40, 0, 0]}}, "leg_fr": {"rotation": {"0.0": [-40, 0, 0]}},
        "leg_bl": {"rotation": {"0.0": [40, 0, 0]}}, "leg_br": {"rotation": {"0.0": [40, 0, 0]}}}}
    return {"format_version": ani.get("format_version", "1.8.0"), "animations": out}


def textuur():
    pet = Image.open(PET_TEX).convert("RGBA")
    f = pet.width // 256
    im = Image.new("RGBA", (256 * f, 64 * f))
    im.paste(pet, (0, 0))
    d = ImageDraw.Draw(im)
    for vlak, kleur in (("leer", LEER), ("rand", RAND), ("goud", GOUD)):
        u, v = VLAK[vlak]
        d.rectangle((u * f, v * f, (u + 8) * f - 1, (v + 8) * f - 1), fill=kleur + (255,))
        for i in range(0, 8 * f, 2 * f):   # a soft stitch / shine pattern
            d.line((u * f + i, v * f, u * f + i, v * f + 8 * f - 1), fill=tuple(min(255, c + 18) for c in kleur) + (255,))
    return im


def zadel_icoon():
    im = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(im)
    d.polygon([(2, 8), (5, 5), (11, 5), (14, 8), (12, 11), (4, 11)], fill=LEER + (255,), outline=RAND + (255,))
    d.rectangle((7, 3, 9, 5), fill=GOUD + (255,))
    d.line((3, 11, 3, 14), fill=RAND + (255,))
    d.line((13, 11, 13, 14), fill=RAND + (255,))
    d.point((3, 15), fill=GOUD + (255,))
    d.point((13, 15), fill=GOUD + (255,))
    for (x, y) in ((1, 4), (2, 3), (14, 4), (13, 3)):   # little wing tips
        d.point((x, y), fill=(200, 120, 220, 255))
    return im


def schrijf_json(pad, data):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def assets():
    with open(PET_GEO, encoding="utf-8") as f:
        geo, top = schaal_geo(json.load(f))
    with open(PET_ANI, encoding="utf-8") as f:
        ani = schaal_anim(json.load(f))
    bones = {b["name"] for b in geo["minecraft:geometry"][0]["bones"]}
    for n, a in ani["animations"].items():
        for b in a["bones"]:
            assert b in bones, f"anim {n}: unknown bone {b}"
    for n in ("idle", "hop", "ren", "sprong"):
        assert n in ani["animations"], n
    schrijf_json(UIT_GEO, geo)
    schrijf_json(UIT_ANI, ani)
    os.makedirs(os.path.dirname(UIT_TEX), exist_ok=True)
    textuur().save(UIT_TEX)
    os.makedirs(os.path.dirname(ZADEL_TEX), exist_ok=True)
    zadel_icoon().save(ZADEL_TEX)
    schrijf_json(os.path.join(A, "items", "vr_item_zadel_vahoegje.json"), {"model": {"type": "minecraft:model", "model": "guhs:item/vr_item_zadel_vahoegje"}})
    schrijf_json(os.path.join(A, "models", "item", "vr_item_zadel_vahoegje.json"),
                 {"parent": "minecraft:item/generated", "textures": {"layer0": "guhs:item/vadsrijk/economie/vr_item_zadel_vahoegje"}})
    return top / 16.0


def build(h):
    assets()
    for k, v in TEKSTEN.items():
        h.lang(k, v, v)


def _direct():
    top = assets()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(TEKSTEN)
        schrijf_json(p, data)
    print(f"vadsrijk_vahoegje_rijdier: mount model x{SCHAAL}, saddle top at {top:.2f} blocks, {len(TEKSTEN)} texts")


if __name__ == "__main__":
    _direct()
