"""
1.11 Vadswatt (zone 7), slice "deco": the Vadswatt deco blocks (guhs:vw_*), see guhs_vw_tools/DECO_IDS.md for the ids and
their block states. Deco only: not craftable, they drop themselves, creative tab "Guhs: Vadswatt".

One table (BLOKKEN) drives everything:
  * models (models/block/vadswatt/, authored facing north: front at z=0, wall at z=16; 6-dir ones authored pointing up),
    an "_uit" twin of every model that uses a glowing texture (aan=false, in stilte: dull, no light_emission);
  * the moving parts of the animated blocks (standalone models, drawn by the Java renderer VwDraaiRenderer);
  * blockstates, item models + 26.1 client items, loot tables, the mineable tag, nl + en_us lang (en_us = the same Dutch);
  * src/main/java/.../zone7/deco/VwDefs.java (GENERATED: ids, rotation kind, aan, light, material, shape, particles).
Textures: vadswatt_deco_tex.py.

Standalone (from the project root): python tools/features/vadswatt_deco.py
"""
import copy
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import vadswatt_deco_tex as TX  # noqa: E402

RES = os.path.join("src", "main", "resources")
A = os.path.join(RES, "assets", "guhs")
D = os.path.join(RES, "data", "guhs")
MD = os.path.join(A, "models", "block", "vadswatt")
JAVA = os.path.join("src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone7", "deco", "VwDefs.java")

# textures that make an element glow (light_emission 15) in the "aan" model; the other GLOEI textures only get an _uit twin
NIET_EMISSIEF = {"gloeiranken", "postzuil_voor", "teslabol", "gondelwand"}
# textures with half-transparent pixels (glass, vads, discharge): forced translucent in a "translucent" model
HALFDOORZICHTIG = {"glas_roze", "glas_blauw", "vadsvat_kolk", "vadswater", "ontlading"}


def _w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def _tex(n):
    if n.startswith("mc:"):
        return "minecraft:block/" + n[3:]
    return "guhs:block/vadswatt/" + n


# ================================================================================================ model DSL
FACES = {"n": "north", "e": "east", "s": "south", "w": "west", "u": "up", "d": "down"}


def _uv(face, f, t):
    x1, y1, z1 = f
    x2, y2, z2 = t
    uv = {"north": [16 - x2, 16 - y2, 16 - x1, 16 - y1], "south": [x1, 16 - y2, x2, 16 - y1],
          "west": [z1, 16 - y2, z2, 16 - y1], "east": [16 - z2, 16 - y2, 16 - z1, 16 - y1],
          "up": [x1, z1, x2, z2], "down": [x1, 16 - z2, x2, 16 - z1]}[face]
    out = []
    for (a, b) in ((uv[0], uv[2]), (uv[1], uv[3])):
        if b - a > 16:
            a, b = 0, 16
        while a < 0:
            a, b = a + 16, b + 16
        while b > 16:
            a, b = a - 16, b - 16
        out += [a, b]
    return [round(out[0], 3), round(out[2], 3), round(out[1], 3), round(out[3], 3)]


def box(f, t, tx, faces="neswud", rot=None, uv=None, emis=None):
    """An element. tx: texture name (see _tex) or {face letter: name}. rot: (angle, axis, origin)."""
    e = {"from": list(f), "to": list(t), "faces": {}}
    for k in faces:
        n = tx.get(k, tx.get("*")) if isinstance(tx, dict) else tx
        if n is None:
            continue
        face = FACES[k]
        fd = {"uv": uv.get(k) if isinstance(uv, dict) and k in uv else (uv if isinstance(uv, list) else _uv(face, f, t)), "texture": "#" + n.replace(":", "_")}
        # cull a face that lies on the block boundary
        ax = {"north": (2, 0), "south": (2, 16), "west": (0, 0), "east": (0, 16), "down": (1, 0), "up": (1, 16)}[face]
        v = (f if ax[1] == 0 else t)[ax[0]]
        if v == ax[1] and rot is None:
            fd["cullface"] = face
        e["faces"][face] = fd
    if rot:
        e["rotation"] = {"angle": rot[0], "axis": rot[1], "origin": list(rot[2])}
    if emis is not None:
        e["light_emission"] = emis
    return e


MODELLEN = {}     # name -> dict(elements, rt, particle, ao)


def model(naam, els, rt=None, particle=None, ao=True):
    MODELLEN[naam] = dict(els=els, rt=rt, particle=particle, ao=ao)
    return naam


def _textures_van(els):
    out = []
    for e in els:
        for fd in e["faces"].values():
            n = fd["texture"][1:]
            if n not in out:
                out.append(n)
    return out


def _naam_van(var):
    return "mc:" + var[3:] if var.startswith("mc_") else var


def heeft_gloed(naam):
    return any(_naam_van(v) in TX.GLOEI for v in _textures_van(MODELLEN[naam]["els"]))


def schrijf_modellen():
    for naam, m in MODELLEN.items():
        for uit in (False, True):
            if uit and not heeft_gloed(naam):
                continue
            els = copy.deepcopy(m["els"])
            for e in els:
                gloeit = False
                for fd in e["faces"].values():
                    n = _naam_van(fd["texture"][1:])
                    if n in TX.GLOEI:
                        if uit:
                            fd["texture"] = "#" + n + "_uit"
                        elif n not in NIET_EMISSIEF:
                            gloeit = True
                if gloeit and "light_emission" not in e:
                    e["light_emission"] = 15
                if uit:
                    e.pop("light_emission", None)
            tex = {}
            for v in _textures_van(els):
                tex[v] = _tex(_naam_van(v))
            tex["particle"] = _tex(m["particle"]) if m["particle"] else next(iter(tex.values()), "minecraft:block/copper_block")
            if m["rt"] == "translucent":
                # 26.1 has no render_type: the layer comes from the texture; see-through glass is forced translucent
                for k_, v in list(tex.items()):
                    if k_ != "particle" and _naam_van(k_).replace("_uit", "") in HALFDOORZICHTIG:
                        tex[k_] = {"sprite": v, "force_translucent": True}
            obj = {"parent": "minecraft:block/block", "textures": tex, "elements": els}
            if not m["ao"]:
                obj["ambientocclusion"] = False
            _w(os.path.join(MD, naam + ("_uit" if uit else "") + ".json"), obj)


def mref(naam, uit=False):
    return f"guhs:block/vadswatt/{naam}{'_uit' if uit and heeft_gloed(naam) else ''}"


def samen(*namen, extra=()):
    """Elements of several models together (for item models)."""
    els = []
    for n in namen:
        els += copy.deepcopy(MODELLEN[n]["els"])
    return els + list(extra)


def draai180z(els, c):
    """Mirror elements 180 degrees around the z axis through point c (x, y) (boxes stay axis aligned)."""
    out = []
    for e in copy.deepcopy(els):
        f, t = e["from"], e["to"]
        e["from"] = [2 * c[0] - t[0], 2 * c[1] - t[1], f[2]]
        e["to"] = [2 * c[0] - f[0], 2 * c[1] - f[1], t[2]]
        out.append(e)
    return out


def met_rot(els, angle, axis, origin):
    out = []
    for e in copy.deepcopy(els):
        if "rotation" not in e:
            e["rotation"] = {"angle": angle, "axis": axis, "origin": list(origin)}
            for fd in e["faces"].values():
                fd.pop("cullface", None)
        out.append(e)
    return out


def verschuif(els, d):
    out = []
    for e in copy.deepcopy(els):
        e["from"] = [e["from"][i] + d[i] for i in range(3)]
        e["to"] = [e["to"][i] + d[i] for i in range(3)]
        if "rotation" in e:
            e["rotation"]["origin"] = [e["rotation"]["origin"][i] + d[i] for i in range(3)]
        for fd in e["faces"].values():
            fd.pop("cullface", None)
        out.append(e)
    return out


def kubus(tx, emis=None):
    return [box((0, 0, 0), (16, 16, 16), tx, emis=emis)]


# ================================================================================================ the blocks
# id -> dict(nl, rot, aan, licht, mat, vorm (boxes north-authored, px; "vol" = full), botst, deeltjes, dpos, be, extra)
# rot: geen | facing | facing6 | axis | axis_xz | buis | lijn | spoor | trap | plaat
BLOKKEN = {}


def blok(id_, nl, rot="geen", aan=False, licht=0, mat="metaal", vorm="vol", botst=True, deeltjes="", dpos=(8, 16, 8), be=False,
         extra="", klik=False):
    BLOKKEN[id_] = dict(nl=nl, rot=rot, aan=aan, licht=licht, mat=mat, vorm=vorm, botst=botst, deeltjes=deeltjes, dpos=dpos, be=be,
                        extra=extra, klik=klik)


blok("vw_messing", "Messingblok", mat="messing")
blok("vw_messing_trap", "Messing trap", rot="trap", mat="messing")
blok("vw_messing_plaat", "Messing plaat", rot="plaat", mat="messing")
blok("vw_vadsgloed", "Vadsgloed", aan=True, licht=15, mat="glas")
blok("vw_raamlicht", "Raamlicht", aan=True, licht=12, mat="glas")
blok("vw_klinkplaat", "Klinkplaat")
blok("vw_klinkplaat_verweerd", "Verweerde klinkplaat")
blok("vw_vadswater", "Vadswater", licht=10, mat="water", botst=False)
blok("vw_gloeibuis", "Gloeibuis", rot="buis", aan=True, licht=9, mat="glas", vorm=[(3, 3, 3, 13, 13, 13)])
blok("vw_aquaductpijler", "Aquaductpijler", vorm=[(2, 0, 2, 14, 16, 14)])
blok("vw_aquaductpijler_kop", "Aquaductpijlerkop", aan=True, licht=10)
blok("vw_klephuisje", "Klephuisje", rot="facing", aan=True, licht=4, vorm=[(3, 2, 2, 13, 14, 13)])
blok("vw_vadsvat", "Vadsvat", aan=True, licht=11, mat="glas", vorm=[(1, 0, 1, 15, 16, 15)], extra="vat", deeltjes="bubbel", dpos=(8, 10, 8))
blok("vw_drukmeter", "Drukmeter", rot="facing", vorm=[(4, 0, 13, 12, 12, 16)], botst=False)
blok("vw_gevelconsole", "Gevelconsole", rot="facing", mat="steen", vorm=[(3, 10, 4, 13, 16, 16), (3, 0, 10, 13, 10, 16)])
blok("vw_gevelconsole_hout", "Houten gevelconsole", rot="facing", mat="hout", vorm=[(3, 10, 4, 13, 16, 16), (3, 0, 10, 13, 10, 16)])
blok("vw_kroonlijst", "Kroonlijst", rot="facing", mat="steen", vorm=[(0, 10, 7, 16, 16, 16)])
blok("vw_lichtreclame", "Lichtreclame", rot="facing", aan=True, licht=8, vorm=[(1, 2, 13, 15, 14, 16)], botst=False)
blok("vw_uurwerkraam", "Uurwerkraam", rot="facing", mat="glas")
blok("vw_gevelketel", "Gevelketel", rot="facing", aan=True, licht=4, vorm=[(3, 0, 4, 13, 15, 16)], deeltjes="stoom", dpos=(8, 15.5, 10))
blok("vw_uitlaatje", "Uitlaatje", rot="facing6", aan=True, vorm=[(5, 0, 5, 11, 11, 11)], deeltjes="roze_stoom", dpos=(8, 11.5, 8), botst=False)
blok("vw_knabbelautomaat", "Knabbel-automaat", rot="facing", aan=True, licht=9, vorm=[(1, 0, 1, 15, 16, 16)])
blok("vw_stoomorgelpijp", "Stoomorgelpijp", aan=True, mat="messing", vorm=[(5, 0, 5, 11, 16, 11)], deeltjes="roze_stoom", dpos=(8, 16.2, 8))
blok("vw_groeilamp", "Groeilamp", aan=True, licht=13, vorm=[(3, 12, 3, 13, 16, 13)], botst=False)
blok("vw_sproeiarm", "Sproeiarm", rot="facing", aan=True, vorm=[(6, 7, 1, 10, 12, 16)], botst=False, deeltjes="nevel", dpos=(8, 8, 1.5))
blok("vw_koperrib", "Koperen rib", rot="axis", vorm=[(6, 0, 6, 10, 16, 10)])
blok("vw_zweefplatform_rand", "Zweefplatformrand", aan=True, licht=7)
blok("vw_isolator", "Isolator", rot="facing6", aan=True, licht=5, mat="glas", vorm=[(3, 0, 3, 13, 14, 13)])
blok("vw_vakwerkmast", "Vakwerkmast")
blok("vw_zeppelinstof", "Zeppelinstof", rot="axis", mat="stof")
blok("vw_zeppelinstof_gescheurd", "Gescheurde zeppelinstof", rot="axis", mat="stof")
blok("vw_gondelwand", "Gondelwand", aan=True, licht=6)
blok("vw_seinpaalarm", "Seinpaalarm", rot="facing", aan=True, licht=6, vorm=[(0, 5, 12, 16, 12, 16)], extra="veilig", botst=False, klik=True)
blok("vw_smalspoor", "Smalspoor", rot="spoor", vorm=[(0, 0, 0, 16, 1, 16)])
blok("vw_ertskar", "Ertskarretje", rot="facing", vorm=[(2, 0, 1, 14, 13, 15)])
blok("vw_locketel", "Locketel", rot="facing", vorm=[(1, 0, 1, 15, 15, 16)])
blok("vw_teslabol", "Teslabol", aan=True, licht=10, vorm=[(3, 0, 3, 13, 13, 13)], deeltjes="vonk", dpos=(8, 8, 8))
blok("vw_raketromp", "Raketromp", rot="axis")
blok("vw_raketneus", "Raketneus", rot="facing6", vorm=[(1, 0, 1, 15, 16, 15)])
blok("vw_testpop", "Vliegpak-testpop", rot="facing", mat="stof", vorm=[(4, 0, 5, 12, 16, 11)], botst=False)
blok("vw_watertank", "Watertank", mat="hout", vorm=[(1, 0, 1, 15, 15, 15)])
blok("vw_buizenverdeler", "Buizenverdeler", rot="facing", vorm=[(0, 2, 8, 16, 16, 16)])
blok("vw_ventkap", "Ventkap", vorm=[(2, 0, 2, 14, 13, 14)])
blok("vw_schoorsteenpot", "Schoorsteenpot", aan=True, mat="steen", vorm=[(3, 0, 3, 13, 12, 13)], deeltjes="rook", dpos=(8, 12.5, 8))
blok("vw_dakventilator", "Dakventilator", aan=True, vorm=[(0, 0, 0, 16, 12, 16)], be=True)
blok("vw_hijskraantje", "Hijskraantje", rot="facing", vorm=[(6, 0, 12, 10, 16, 16), (7, 13, 0, 9, 15, 12)], botst=False)
blok("vw_uikoepel", "Uikoepeltegels")
blok("vw_uikoepel_trap", "Uikoepeltrap", rot="trap")
blok("vw_uikoepel_plaat", "Uikoepelplaat", rot="plaat")
blok("vw_muurvaandel", "Muurvaandel", rot="facing", mat="stof", vorm=[(1, 0, 13, 15, 16, 16)], botst=False, extra="vaandel", klik=True)
blok("vw_weergangdak", "Weergangdak", rot="trap")
blok("vw_weergangdak_plaat", "Weergangdakplaat", rot="plaat")
blok("vw_machicoulis", "Machicoulis-console", rot="facing", mat="steen", vorm=[(0, 8, 0, 16, 16, 16), (0, 0, 8, 16, 8, 16)])
blok("vw_vadsklok", "Vadsklok", rot="facing", aan=True, vorm=[(2, 2, 13, 14, 14, 16)], botst=False, be=True, extra="klok", mat="messing")
blok("vw_valhek", "Valhek", rot="axis_xz", vorm=[(0, 0, 7, 16, 16, 9)])
blok("vw_brugspant", "Brugspant", rot="axis", mat="messing", vorm=[(2, 0, 2, 14, 16, 14)])
blok("vw_guhbeeld", "Guh-beeld", rot="facing", aan=True, licht=12, vorm=[(1, 0, 1, 15, 14, 15)])
blok("vw_sierlantaarn", "Sierlantaarn", rot="axis_xz", aan=True, licht=14, vorm=[(6, 0, 6, 10, 14, 10)])
blok("vw_spoelring", "Spoelring", aan=True, licht=9, vorm=[(0, 6, 0, 16, 10, 16)])
blok("vw_ontladingsboog", "Ontladingsboog", rot="axis", aan=True, licht=10, mat="glas", vorm=[(5, 0, 5, 11, 16, 11)], botst=False,
     deeltjes="ontlading", dpos=(8, 8, 8))
blok("vw_silowand", "Silowand")
blok("vw_kastorenbalkon", "Kastorenbalkon", rot="facing", vorm=[(0, 0, 0, 16, 2, 16), (0, 2, 0, 16, 10, 1)])
blok("vw_dakrok", "Taarttorenrok", rot="facing", aan=True, licht=11, vorm=[(0, 12, 11, 16, 16, 16), (0, 8, 6, 16, 12, 11), (0, 4, 1, 16, 8, 6)])
blok("vw_gloeiranken", "Gloeiranken", aan=True, licht=7, mat="plant", vorm=[(2, 0, 2, 14, 16, 14)], botst=False, deeltjes="glinster", dpos=(8, 6, 8))
blok("vw_zonnebloempaneel", "Zonnebloempaneel", aan=True, licht=8, vorm=[(5, 0, 5, 11, 16, 11)], be=True)
blok("vw_dakwindroos", "Dakwindroos", rot="facing", aan=True, vorm=[(5, 0, 2, 11, 12, 16)], be=True)
blok("vw_propellerbloem", "Propellerbloem", rot="facing", aan=True, vorm=[(5, 0, 4, 11, 13, 9)], be=True)
blok("vw_schoorsteenkap", "Draaiende schoorsteenkap", aan=True, vorm=[(3, 0, 3, 13, 14, 13)], be=True, deeltjes="stoom", dpos=(8, 15, 8))
blok("vw_windwijzer", "Guh-windwijzer", aan=True, vorm=[(6, 0, 6, 10, 16, 10)], be=True)
blok("vw_regenpijpturbine", "Regenpijpturbientje", aan=True, mat="glas", vorm=[(3, 0, 3, 13, 16, 13)], be=True)
blok("vw_regenton", "Regenton met raderen", rot="facing", aan=True, licht=6, mat="hout", vorm=[(2, 0, 0, 14, 15, 14)], be=True,
     deeltjes="spat", dpos=(8, 3, 0.5))
blok("vw_automaatvogeltje", "Automaatvogeltje", rot="facing", aan=True, vorm=[(5, 0, 3, 11, 11, 14)], botst=False, be=True,
     deeltjes="vogel", dpos=(8, 10, 4))
blok("vw_deurbelorgeltje", "Deurbel-orgeltje", rot="facing", mat="messing", vorm=[(3, 1, 10, 13, 15, 16)], botst=False, extra="noot",
     klik=True, dpos=(8, 15, 13))
blok("vw_huisnummer", "Gloeiend huisnummer", rot="facing", aan=True, licht=7, vorm=[(0, 2, 14, 16, 15, 16)], botst=False, extra="cijfer",
     klik=True)
blok("vw_kookstel", "Balkon-stoomkookstel", rot="facing", aan=True, licht=5, vorm=[(3, 0, 3, 13, 9, 16)], deeltjes="stoom", dpos=(7.5, 9.5, 8.5))
blok("vw_sproeibloembak", "Sproeibloembak", rot="facing", aan=True, mat="hout", vorm=[(1, 0, 4, 15, 8, 12)], be=True, deeltjes="sproei",
     dpos=(8, 11, 8))
blok("vw_waslijnkatrol", "Waslijnkatrol", rot="facing", aan=True, vorm=[(3, 3, 8, 13, 13, 16)], botst=False, be=True)
blok("vw_waslijn", "Waslijn", rot="lijn", mat="stof", vorm=[(0, 3, 7, 16, 16, 9)], botst=False)
blok("vw_buizenpost", "Glazen buizenpost", rot="buis", aan=True, licht=6, mat="glas", vorm=[(2, 2, 2, 14, 14, 14)], be=True)
blok("vw_postzuil", "Postzuil", rot="facing", aan=True, licht=6, vorm=[(2, 0, 2, 14, 16, 14)])

# the parts the renderer draws (VwDraaiRenderer): standalone models, authored at rest in block coordinates
DELEN = []

# ================================================================================================ the models
GL = "gloed"
MS = "messing_glad"
KG = "koper_glad"
GG = "groen_glad"


def maak_modellen():
    MODELLEN.clear()
    DELEN.clear()
    m = {}

    def full(n, tex, rt=None, emis=None):
        m[n] = model(n, kubus(tex, emis), rt)

    full("vw_messing", "messing")
    full("vw_vadsgloed", "gloed")
    full("vw_raamlicht", "raamlicht")
    full("vw_klinkplaat", "klinkplaat")
    full("vw_klinkplaat_verweerd", "klinkplaat_verweerd")
    full("vw_vadswater", "vadswater", "translucent", emis=12)
    full("vw_vakwerkmast", "vakwerk", "cutout")
    full("vw_gondelwand", "gondelwand")
    full("vw_uikoepel", "uikoepel")
    full("vw_silowand", "silowand")
    model("vw_leeg", [], particle="gloed")

    # --- gloeibuis: core + arms (north arm, rotated by the multipart)
    model("vw_gloeibuis_kern", [box((6, 6, 6), (10, 10, 10), "kern")], "translucent")
    model("vw_gloeibuis_arm", [box((3, 3, 0), (13, 13, 3), "glas_roze", "ewud"), box((6, 6, 0), (10, 10, 6), "kern", "ewud"),
                               box((2, 2, 0), (14, 14, 1), MS, "ewud")], "translucent")
    model("vw_gloeibuis_dop", [box((3, 3, 3), (13, 13, 3), "glas_roze", "n")], "translucent")

    # --- aquaduct
    model("vw_aquaductpijler", [box((2, 0, 2), (14, 16, 14), "mc:cut_copper"), box((1.5, 7, 1.5), (14.5, 8, 14.5), MS, "neswud")])
    model("vw_aquaductpijler_kop", [
        box((2, 0, 2), (14, 11, 14), "mc:cut_copper"),
        box((0, 12, 0), (16, 16, 16), "messing"),
        box((1, 11, 1), (15, 12, 15), "messing_donker"),
        box((6, 8, -1), (10, 11, 2), MS), box((6, 8, 14), (10, 11, 17), MS), box((-1, 8, 6), (2, 11, 10), MS), box((14, 8, 6), (17, 11, 10), MS),
        box((6.5, 4, 0.5), (9.5, 7, 1.5), GL), box((7, 7, 1), (9, 8, 2), MS)])

    # --- klephuisje: riveted box, a handwheel on the front, a gauge on the side, a lamp on top
    model("vw_klephuisje", [
        box((3, 2, 3), (13, 14, 13), "klinkplaat"),
        box((4, 4, 2), (12, 5, 3), MS), box((4, 11, 2), (12, 12, 3), MS), box((4, 5, 2), (5, 11, 3), MS), box((11, 5, 2), (12, 11, 3), MS),
        box((7.5, 5, 2.2), (8.5, 11, 2.8), MS), box((5, 7.5, 2.2), (11, 8.5, 2.8), MS), box((7, 7, 1.5), (9, 9, 3), "messing_donker"),
        box((13, 6, 6), (14, 10, 10), {"e": "drukmeter", "*": MS}),
        box((7, 14, 7), (9, 15, 9), GL), box((3, 0, 3), (13, 2, 13), "messing_donker")], "cutout")

    # --- vadsvat: voet / midden / kap
    def vat(deel):
        els = []
        y0 = 3 if deel == "voet" else 0
        y1 = 9 if deel == "kap" else 16
        fz = "nesw" + ("" if deel != "kap" else "") + ("d" if deel == "voet" else "") + ("u" if deel == "kap" else "")
        els.append(box((1, y0, 1), (15, y1, 15), "glas_roze", "nesw" + ("u" if deel == "kap" else "") + ("d" if deel == "voet" else "")))
        els.append(box((2.5, y0, 2.5), (13.5, y1, 13.5), "vadsvat_kolk", fz))
        if deel == "voet":
            els.append(box((0, 0, 0), (16, 3, 16), "messing"))
        else:
            els.append(box((0.5, 7, 0.5), (15.5, 9, 15.5), MS, "nesw" + ("ud" if deel == "kap" else "")))
        if deel == "kap":
            els += [box((1, 9, 1), (15, 12, 15), "mc:cut_copper"), box((3, 12, 3), (13, 14, 13), "mc:cut_copper"),
                    box((5, 14, 5), (11, 15.5, 11), "mc:copper_block"), box((7, 15.5, 7), (9, 16, 9), MS)]
        return model(f"vw_vadsvat_{deel}", els, "translucent")
    for d_ in ("voet", "midden", "kap"):
        vat(d_)

    model("vw_drukmeter", [box((4, 4, 14), (12, 12, 15.5), {"n": "drukmeter", "*": MS}), box((7, 0, 14.5), (9, 4, 16), KG),
                           box((3.5, 3.5, 15.5), (12.5, 12.5, 16), "messing_donker")], "cutout")

    # --- facade
    for n, t in (("vw_gevelconsole", "mc:stone_bricks"), ("vw_gevelconsole_hout", "mc:dark_oak_planks")):
        model(n, [box((3, 12, 4), (13, 16, 16), t), box((4, 7, 9), (12, 12, 16), t), box((5, 2, 13), (11, 7, 16), t),
                  box((3, 11, 4), (13, 12, 6), t)])
    model("vw_kroonlijst", [box((0, 10, 12), (16, 16, 16), "mc:smooth_stone"), box((0, 12, 9), (16, 16, 12), "mc:smooth_stone"),
                            box((0, 14, 7), (16, 16, 9), "mc:smooth_stone"), box((0, 11, 11), (16, 12, 12), "mc:smooth_stone")])
    model("vw_machicoulis", [box((0, 12, 0), (16, 16, 16), "mc:stone_bricks"), box((1, 8, 3), (6, 12, 16), "mc:stone_bricks"),
                             box((10, 8, 3), (15, 12, 16), "mc:stone_bricks"), box((1, 3, 9), (6, 8, 16), "mc:stone_bricks"),
                             box((10, 3, 9), (15, 8, 16), "mc:stone_bricks"), box((2, 0, 13), (5, 3, 16), "mc:stone_bricks"),
                             box((11, 0, 13), (14, 3, 16), "mc:stone_bricks"), box((0, 11, 0), (16, 12, 2), "mc:chiseled_stone_bricks")])
    model("vw_lichtreclame", [box((1, 2, 13), (15, 14, 15), {"n": "lichtreclame", "*": MS}), box((3, 6, 15), (5, 10, 16), "messing_donker"),
                              box((11, 6, 15), (13, 10, 16), "messing_donker")])
    model("vw_uurwerkraam", [box((0, 0, 0), (16, 16, 16), {"n": "uurwerk", "s": "uurwerk", "*": "messing_donker"})])
    model("vw_gevelketel", [
        box((3, 1, 5), (13, 13, 15), "klinkplaat"), box((4, 13, 6), (12, 14.5, 14), KG), box((6, 14.5, 8), (10, 15.5, 12), MS),
        box((2.5, 3, 4.5), (13.5, 4, 15.5), MS, "nesw"), box((2.5, 10, 4.5), (13.5, 11, 15.5), MS, "nesw"),
        box((6, 6, 4), (10, 10, 5), {"n": "drukmeter", "*": MS}), box((7, 13, 14), (9, 15, 16), KG),
        box((4, 0, 6), (6, 1, 8), "ijzer"), box((10, 0, 6), (12, 1, 8), "ijzer"), box((4, 0, 12), (6, 1, 14), "ijzer"),
        box((10, 0, 12), (12, 1, 14), "ijzer"), box((12, 5, 7), (14, 6, 9), GL)], "cutout")
    model("vw_uitlaatje", [box((4, 0, 4), (12, 1.5, 12), MS), box((6, 1.5, 6), (10, 9, 10), KG), box((5, 9, 5), (11, 11, 11), MS, "neswd"),
                           box((6, 10.9, 6), (10, 11, 10), "ijzer", "u"), box((7, 4, 5.9), (9, 6, 6), GL, "n")])
    model("vw_knabbelautomaat", [
        box((1, 0, 2), (15, 14, 16), {"n": "automaat_voor", "*": "mc:cut_copper"}),
        box((0, 14, 1), (16, 16, 16), "messing"), box((2, 16, 4), (5, 19, 7), "roze"), box((11, 16, 4), (14, 19, 7), "roze"),
        box((3, 16.5, 4.5), (4, 18.5, 5), GL), box((12, 16.5, 4.5), (13, 18.5, 5), GL), box((6.5, 16, 6.5), (9.5, 17.5, 9.5), GL)])
    model("vw_stoomorgelpijp", [box((5, 0, 5), (11, 16, 11), "messing"), box((6, 4, 4.9), (10, 6, 5), "ijzer", "n"),
                                box((4.5, 0, 4.5), (11.5, 1, 11.5), "messing_donker"), box((4.5, 15, 4.5), (11.5, 16, 11.5), MS, "nesw"),
                                box((5.5, 15.9, 5.5), (10.5, 16, 10.5), "ijzer", "u")])
    model("vw_groeilamp", [box((4, 15, 4), (12, 16, 12), "messing_donker"), box((7.5, 13, 7.5), (8.5, 15, 8.5), MS),
                           box((3, 11, 3), (13, 13, 13), {"d": GL, "*": MS}), box((4, 10.5, 4), (12, 11, 12), GL, "d")])
    model("vw_sproeiarm", [box((6, 7, 14), (10, 12, 16), "messing_donker"), box((7, 9, 3), (9, 11, 14), KG),
                           box((6, 7, 1), (10, 11, 3), MS), box((7, 7.5, 0.5), (9, 8.5, 1), "ijzer", "n")])

    # --- countryside / tech
    model("vw_koperrib", [box((6, 0, 6), (10, 16, 10), KG), box((5.5, 7, 5.5), (10.5, 9, 10.5), MS, "nesw")])
    model("vw_zweefplatform_rand", [box((0, 2, 0), (16, 16, 16), "mc:cut_copper"), box((0, 0, 0), (16, 2, 16), GL)])
    model("vw_isolator", [box((7, 0, 7), (9, 3, 9), KG), box((3, 3, 3), (13, 5, 13), "isolator"), box((6, 5, 6), (10, 6, 10), "isolator"),
                          box((4, 6, 4), (12, 8, 12), "isolator"), box((6, 8, 6), (10, 9, 10), "isolator"),
                          box((5, 9, 5), (11, 11, 11), "isolator"), box((6.5, 11, 6.5), (9.5, 14, 9.5), MS)], "translucent")
    model("vw_zeppelinstof", [box((0, 0, 0), (16, 16, 16), {"u": "roze", "d": "roze", "*": "zeppelinstof"})])
    model("vw_zeppelinstof_gescheurd", [box((0, 0, 0), (16, 16, 16), {"u": "roze", "d": "roze", "*": "zeppelinstof_gescheurd"})], "cutout")
    model("vw_seinpaalarm", [box((6, 6, 14), (10, 10, 16), MS), box((0, 7, 13), (12, 10, 14), "seinpaal"),
                             box((11, 10, 12.5), (13, 12, 14), GL), box((12, 5, 12), (16, 7, 14), "ijzer")])
    model("vw_seinpaalarm_veilig", [box((6, 6, 14), (10, 10, 16), MS),
                                    box((0, 7, 13), (12, 10, 14), "seinpaal", rot=(-45, "z", (12, 8.5, 13.5))),
                                    box((11, 10, 12.5), (13, 12, 14), GL), box((12, 5, 12), (16, 7, 14), "ijzer")])
    model("vw_smalspoor", [box((0, 0.5, 0), (16, 0.5, 16), "smalspoor", "ud")], "cutout", ao=False)
    model("vw_smalspoor_bocht", [box((0, 0.5, 0), (16, 0.5, 16), "smalspoor_bocht", "ud")], "cutout", ao=False)
    model("vw_ertskar", [box((2, 3, 1), (14, 11, 15), KG), box((3, 10, 2), (13, 12.5, 14), "mc:raw_copper_block"),
                         box((1.5, 10, 0.5), (14.5, 11, 15.5), MS, "nesw"),
                         box((1, 1, 2), (2, 5, 6), "ijzer"), box((14, 1, 2), (15, 5, 6), "ijzer"), box((1, 1, 10), (2, 5, 14), "ijzer"),
                         box((14, 1, 10), (15, 5, 14), "ijzer"), box((2, 2.5, 3.5), (14, 3.5, 4.5), "ijzer"), box((2, 2.5, 11.5), (14, 3.5, 12.5), "ijzer")])
    model("vw_locketel", [box((1, 1, 2), (15, 15, 16), "mc:copper_block"), box((1, 1, 1), (15, 15, 2), {"n": "locketel_voor", "*": KG}),
                          box((0.5, 3, 4), (15.5, 4, 14), MS, "nesw"), box((0.5, 12, 4), (15.5, 13, 14), MS, "nesw"),
                          box((2, 0, 3), (14, 1, 15), "ijzer")])
    model("vw_teslabol", [box((7, 0, 7), (9, 3, 9), MS), box((5.5, 2, 5.5), (10.5, 3, 10.5), "messing_donker"),
                          box((4, 3, 4), (12, 13, 12), "teslabol"), box((3, 5, 3), (13, 11, 13), "teslabol"),
                          box((5, 2.9, 5), (11, 13.1, 11), "teslabol"), box((6.5, 6.5, 2.8), (9.5, 9.5, 3), GL, "n"),
                          box((6.5, 6.5, 13), (9.5, 9.5, 13.2), GL, "s")])
    model("vw_raketromp", [box((0, 0, 0), (16, 16, 16), {"u": "mc:cut_copper", "d": "mc:cut_copper", "*": "silowand"})])
    model("vw_raketneus", [box((1, 0, 1), (15, 4, 15), "roze_glans"), box((2, 4, 2), (14, 8, 14), "roze_glans"),
                           box((4, 8, 4), (12, 12, 12), "roze_glans"), box((6, 12, 6), (10, 15, 10), "roze_glans"),
                           box((7, 15, 7), (9, 16, 9), MS), box((0.5, 0, 0.5), (15.5, 1, 15.5), MS, "nesw")])
    model("vw_testpop", [box((7.5, 12, 7.5), (8.5, 16, 8.5), "ijzer"), box((6, 10, 6), (10, 13, 10), {"n": "roze", "*": "vliegpak"}),
                         box((5, 4, 6), (11, 10, 10), "vliegpak"), box((4, 5, 7), (5, 9, 9), "vliegpak"), box((11, 5, 7), (12, 9, 9), "vliegpak"),
                         box((5, 0, 7), (7, 4, 9), "vliegpak"), box((9, 0, 7), (11, 4, 9), "vliegpak"),
                         box((6, 11, 5.5), (10, 12, 6), "glas_blauw", "n"), box((5, 6, 10), (11, 9, 11.5), MS)], "cutout")

    # --- rooftop things
    model("vw_watertank", [box((1, 1, 1), (15, 14, 15), {"u": "mc:spruce_planks", "d": "mc:spruce_planks", "*": "mc:spruce_planks"}),
                           box((0.5, 3, 0.5), (15.5, 4, 15.5), KG, "nesw"), box((0.5, 10, 0.5), (15.5, 11, 15.5), KG, "nesw"),
                           box((3, 14, 3), (13, 15, 13), KG), box((7, 15, 7), (9, 16, 9), MS),
                           box((1, 0, 1), (3, 1, 3), "ijzer"), box((13, 0, 1), (15, 1, 3), "ijzer"), box((1, 0, 13), (3, 1, 15), "ijzer"),
                           box((13, 0, 13), (15, 1, 15), "ijzer")])
    model("vw_buizenverdeler", [box((0, 6, 9), (16, 10, 13), KG), box((2, 10, 10), (4, 16, 12), KG), box((7, 10, 10), (9, 16, 12), KG),
                                box((12, 10, 10), (14, 16, 12), KG), box((1.5, 12, 9.5), (4.5, 13, 12.5), MS), box((6.5, 12, 9.5), (9.5, 13, 12.5), MS),
                                box((11.5, 12, 9.5), (14.5, 13, 12.5), MS), box((5, 2, 8), (11, 7, 9), {"n": "drukmeter", "*": MS}),
                                box((7, 5, 9), (9, 6, 10), KG), box((1, 7, 13), (3, 9, 16), "messing_donker"), box((13, 7, 13), (15, 9, 16), "messing_donker")],
          "cutout")
    model("vw_ventkap", [box((5, 0, 5), (11, 8, 11), KG), box((2, 8, 2), (14, 10, 14), "mc:copper_block"), box((4, 10, 4), (12, 12, 12), "mc:copper_block"),
                         box((6, 12, 6), (10, 13, 10), MS), box((4.5, 7, 4.5), (11.5, 8, 11.5), "ijzer", "nesw")])
    model("vw_schoorsteenpot", [box((4, 0, 4), (12, 10, 12), "mc:terracotta"), box((3, 10, 3), (13, 12, 13), "mc:terracotta", "neswd"),
                                box((5, 11.9, 5), (11, 12, 11), "ijzer", "u"), box((3, 10, 3), (13, 12, 5), "mc:terracotta", "u"),
                                box((3, 10, 11), (13, 12, 13), "mc:terracotta", "u"), box((3, 10, 5), (5, 12, 11), "mc:terracotta", "u"),
                                box((11, 10, 5), (13, 12, 11), "mc:terracotta", "u")])
    model("vw_dakventilator", [box((1, 0, 1), (15, 10, 15), {"u": "mc:copper_grate", "*": "mc:copper_grate"}),
                               box((0, 10, 0), (16, 12, 2), MS), box((0, 10, 14), (16, 12, 16), MS), box((0, 10, 2), (2, 12, 14), MS),
                               box((14, 10, 2), (16, 12, 14), MS), box((7, 10, 7), (9, 11, 9), "messing_donker")], "cutout")
    model("vw_dakventilator_schoepen", [box((7, 11, 2), (9, 11.5, 14), "schoep"), box((2, 11, 7), (14, 11.5, 9), "schoep"),
                                        box((6.5, 11, 6.5), (9.5, 12, 9.5), MS)])
    DELEN.append("vw_dakventilator_schoepen")
    model("vw_hijskraantje", [box((6, 0, 12), (10, 16, 16), "messing_donker"), box((7, 13, 0), (9, 15, 12), MS),
                              box((7.5, 12, 4), (8.5, 13, 12), MS, rot=(22.5, "x", (8, 12.5, 12))), box((7.5, 6, 1), (8.5, 13, 2), "ijzer"),
                              box((6.5, 4, 0.5), (9.5, 6, 2.5), "ijzer"), box((6.5, 12, 0), (9.5, 15.5, 2), MS)])

    # --- fantasy
    def vaandel(deel, kleur):
        t = f"vaandel_{kleur}" + ("_boven" if deel == "boven" else ("_punt" if deel == "punt" else ""))
        els = [box((2, 0, 14), (14, 13 if deel == "boven" else 16, 15), {"n": t, "s": t, "*": "magenta" if kleur == "magenta" else "roze"})]
        if deel == "boven":
            els += [box((0, 13, 13.5), (16, 14.5, 15), MS), box((0, 12.5, 15), (1.5, 15, 16), "messing_donker"),
                    box((14.5, 12.5, 15), (16, 15, 16), "messing_donker"), box((-0.5, 12.5, 13), (0.5, 15, 15.5), MS),
                    box((15.5, 12.5, 13), (16.5, 15, 15.5), MS)]
        return model(f"vw_muurvaandel_{deel}_{kleur}", els, "cutout")
    for d_ in ("boven", "midden", "punt"):
        for k_ in ("roze", "magenta"):
            vaandel(d_, k_)

    # --- vadsklok: a little brass mount; the dial and hands are drawn by the renderer
    model("vw_vadsklok", [box((6, 6, 14), (10, 10, 16), "messing_donker"), box((7, 7, 13.5), (9, 9, 14), MS)])
    model("vw_vadsklok_plaat", [box((0, 0, 15), (16, 16, 15.5), {"n": "vadsklok_plaat", "s": "messing_donker"}, "ns", uv=[0, 0, 16, 16])], "cutout")
    model("vw_vadsklok_uur", [box((7.4, 7.5, 14.4), (8.6, 12.2, 14.8), MS, "neswud"), box((7.0, 7.0, 14.2), (9.0, 9.0, 14.9), "messing_donker")])
    model("vw_vadsklok_minuut", [box((7.6, 7.5, 14.0), (8.4, 14.6, 14.4), MS, "neswud"), box((7.6, 13.6, 13.9), (8.4, 14.4, 14.0), GL, "n")])
    DELEN.extend(["vw_vadsklok_plaat", "vw_vadsklok_uur", "vw_vadsklok_minuut"])

    model("vw_valhek", [box((x, 0, 7), (x + 2, 16, 9), MS) for x in (1, 5, 9, 13)]
          + [box((0, y, 7.25), (16, y + 2, 8.75), "mc:cut_copper") for y in (2, 8, 14)]
          + [box((x + 0.5, -0.0, 6.9), (x + 1.5, 1, 9.1), "messing_donker") for x in (1, 5, 9, 13)])
    model("vw_brugspant", [box((2, 0, 2), (14, 16, 14), "brugspant", "nesw"), box((2, 0, 2), (4, 16, 4), MS), box((12, 0, 2), (14, 16, 4), MS),
                           box((2, 0, 12), (4, 16, 14), MS), box((12, 0, 12), (14, 16, 14), MS)], "cutout")
    model("vw_guhbeeld", [
        box((1, 0, 1), (15, 3, 15), "mc:stone_bricks"), box((2, 3, 2), (14, 4, 14), "mc:polished_andesite"),
        box((3, 4, 4), (13, 12, 12), {"n": "guhbeeld_gezicht", "*": "mc:oxidized_copper"}),
        box((4, 12, 7), (6, 14, 9), "mc:oxidized_copper"), box((10, 12, 7), (12, 14, 9), "mc:oxidized_copper"),
        box((4, 4, 3), (6, 6, 5), "mc:oxidized_copper"), box((10, 4, 3), (12, 6, 5), "mc:oxidized_copper"),
        box((12, 7, 4), (14, 9, 7), "mc:oxidized_copper"),
        box((12.5, 9, 2), (15.5, 13, 5), GL), box((12, 13, 1.5), (16, 14, 5.5), "mc:oxidized_copper"), box((13.5, 14, 3), (14.5, 15, 4), "ijzer")])
    model("vw_sierlantaarn", [
        box((6, 0, 6), (10, 9, 10), KG), box((5.5, 8, 5.5), (10.5, 9, 10.5), MS), box((0, 9, 7), (16, 11, 9), MS),
        box((7, 11, 7), (9, 13, 9), MS), box((7.5, 13, 7.5), (8.5, 14, 8.5), GL),
        box((0.5, 3, 6.5), (3.5, 7, 9.5), GL), box((0, 7, 6), (4, 8, 10), "messing_donker"), box((1.5, 8, 7.5), (2.5, 9, 8.5), "ijzer"),
        box((0.5, 2, 6.5), (3.5, 3, 9.5), "messing_donker"),
        box((12.5, 3, 6.5), (15.5, 7, 9.5), GL), box((12, 7, 6), (16, 8, 10), "messing_donker"), box((13.5, 8, 7.5), (14.5, 9, 8.5), "ijzer"),
        box((12.5, 2, 6.5), (15.5, 3, 9.5), "messing_donker")])
    model("vw_spoelring", [box((0, 6, 0), (16, 10, 4), KG), box((0, 6, 12), (16, 10, 16), KG), box((0, 6, 4), (4, 10, 12), KG),
                           box((12, 6, 4), (16, 10, 12), KG),
                           box((-0.5, 7, -0.5), (16.5, 9, 0.5), GL, "nesw"), box((-0.5, 7, 15.5), (16.5, 9, 16.5), GL, "nesw"),
                           box((-0.5, 7, 0.5), (0.5, 9, 15.5), GL, "nesw"), box((15.5, 7, 0.5), (16.5, 9, 15.5), GL, "nesw")])
    model("vw_ontladingsboog", [box((8, 0, 0), (8, 16, 16), "ontlading", "ew", rot=(45, "y", (8, 8, 8))),
                                box((0, 0, 8), (16, 16, 8), "ontlading", "ns", rot=(45, "y", (8, 8, 8)))], "translucent", ao=False)
    model("vw_kastorenbalkon", [box((0, 0, 0), (16, 2, 16), "mc:cut_copper"), box((0, 9, 0), (16, 10, 1), MS),
                                box((0, 5, 0.25), (16, 6, 0.75), MS)]
          + [box((x, 2, 0), (x + 1, 9, 1), MS) for x in (0, 5, 10, 15)])
    model("vw_dakrok", [box((0, 12, 11), (16, 16, 16), "dakschubben"), box((0, 8, 6), (16, 12, 11), "dakschubben"),
                        box((0, 4, 1), (16, 8, 6), "dakschubben"), box((0, 3, 0), (16, 4, 2), MS),
                        box((7.5, 2, 2.5), (8.5, 4, 3.5), "ijzer"), box((6.5, 0, 1.5), (9.5, 2.5, 4.5), GL), box((6, 2.5, 1), (10, 3, 5), "messing_donker")])
    model("vw_gloeiranken", [box((0.8, 0, 8), (15.2, 16, 8), "gloeiranken", "ns", rot=(45, "y", (8, 8, 8))),
                             box((8, 0, 0.8), (8, 16, 15.2), "gloeiranken", "ew", rot=(45, "y", (8, 8, 8)))], "cutout", ao=False)

    # --- small contraptions
    # zonnebloempaneel: gear plate, curved stem, two leaves; the head (open / bud) and its glowing heart are parts
    model("vw_zonnebloempaneel", [
        box((2, 0, 2), (14, 1.5, 14), MS), box((1, 0.5, 7), (15, 1.5, 9), "messing_donker"), box((7, 0.5, 1), (9, 1.5, 15), "messing_donker"),
        box((7, 1.5, 7), (9, 13, 9), GG), box((7.2, 13, 6.5), (8.8, 16, 8.2), GG),
        box((2, 6, 7.5), (7, 7, 8.5), GG, rot=(22.5, "z", (7, 6.5, 8))), box((9, 8, 7.5), (14, 9, 8.5), GG, rot=(-22.5, "z", (9, 8.5, 8)))])
    C = (8, 19, 8)
    rechte = [((6.5, 22, 7.2), (9.5, 29, 8.4)), ((6.5, 9, 7.2), (9.5, 16, 8.4)), ((-3, 17.5, 7.2), (5, 20.5, 8.4)), ((11, 17.5, 7.2), (19, 20.5, 8.4))]
    open_ = [box(f, t, "messing", "neswud") for (f, t) in rechte]
    open_ += [box(f, t, "mc:cut_copper", "neswud", rot=(45, "z", C)) for (f, t) in rechte]
    open_ += [box((4.5, 15.5, 8.2), (11.5, 22.5, 10), "mc:cut_copper"), box((4, 15, 6.6), (12, 23, 7.4), MS)]
    model("vw_zonnebloempaneel_kop_open", open_)
    model("vw_zonnebloempaneel_kop_dicht", [box((5, 15, 3), (11, 23, 9), "mc:cut_copper"), box((6, 16, 1), (10, 22, 3), "messing"),
                                            box((7, 17.5, 0), (9, 20.5, 1), "messing"), box((4.5, 16, 5), (11.5, 22, 8), "messing", "neswu"),
                                            box((6, 16, 9), (10, 22, 10.5), GG)])
    model("vw_zonnebloempaneel_hart", [box((5.5, 16.5, 6.0), (10.5, 21.5, 7.0), GL)])
    DELEN.extend(["vw_zonnebloempaneel_kop_open", "vw_zonnebloempaneel_kop_dicht", "vw_zonnebloempaneel_hart"])

    # dakwindroos: mast + nacelle + tail; a guh-ear blade drawn 3 times
    model("vw_dakwindroos", [box((7, 0, 9), (9, 8, 11), KG), box((5.5, 0, 7.5), (10.5, 1, 12.5), "messing_donker"),
                             box((6, 7, 4), (10, 11, 14), "messing"), box((7.5, 8, 14), (8.5, 14, 16), "roze"),
                             box((6.5, 7.5, 2), (9.5, 10.5, 4), MS), box((7, 8, 1.5), (9, 10, 2), GL)])
    model("vw_dakwindroos_blad", [box((7, 10, 2.5), (9, 12, 3.5), KG), box((6, 12, 2.4), (10, 17, 3.4), "roze"),
                                  box((6.5, 17, 2.4), (9.5, 19, 3.4), "roze"), box((7, 13, 2.2), (9, 17, 2.4), "magenta", "n")])
    DELEN.append("vw_dakwindroos_blad")
    model("vw_propellerbloem", [box((7, 0, 6), (9, 10, 8), GG), box((5, 0, 4.5), (11, 1, 9.5), "messing_donker"),
                                box((2, 3, 6.5), (7, 4, 7.5), GG, rot=(22.5, "z", (7, 3.5, 7))),
                                box((6.5, 9.5, 4), (9.5, 12.5, 7), MS), box((7, 10, 3.5), (9, 12, 4), GL, "n")])
    model("vw_propellerbloem_blad_a", [box((7, 12.5, 4.2), (9, 17, 5.2), "roze"), box((6.5, 14, 4.2), (9.5, 16.5, 5.2), "roze")])
    model("vw_propellerbloem_blad_b", [box((7, 12.5, 4.3), (9, 17, 5.3), "messing"), box((6.5, 14, 4.3), (9.5, 16.5, 5.3), "messing")])
    DELEN.extend(["vw_propellerbloem_blad_a", "vw_propellerbloem_blad_b"])

    model("vw_schoorsteenkap", [box((3, 0, 3), (13, 3, 13), KG), box((5, 3, 5), (11, 5, 11), "messing_donker")])
    model("vw_schoorsteenkap_kap", [box((4, 6, 4), (12, 12, 12), "mc:oxidized_cut_copper"), box((5, 12, 5), (11, 13.5, 11), "mc:oxidized_cut_copper"),
                                    box((7, 13.5, 7), (9, 15.5, 9), MS), box((7.5, 3, 7.5), (8.5, 6, 8.5), MS),
                                    box((6, 4, 1.5), (10, 11, 2.5), MS, rot=(22.5, "y", (8, 7, 2))),
                                    box((6, 4, 13.5), (10, 11, 14.5), MS, rot=(22.5, "y", (8, 7, 14))),
                                    box((1.5, 4, 6), (2.5, 11, 10), MS, rot=(22.5, "y", (2, 7, 8))),
                                    box((13.5, 4, 6), (14.5, 11, 10), MS, rot=(22.5, "y", (14, 7, 8)))])
    DELEN.append("vw_schoorsteenkap_kap")

    model("vw_windwijzer", [box((7, 0, 7), (9, 13, 9), "messing_donker"), box((6, 0, 6), (10, 1, 10), "messing_donker"),
                            box((1, 6, 7.5), (15, 7, 8.5), MS), box((7.5, 6, 1), (8.5, 7, 15), MS),
                            box((0, 5.5, 7), (1.5, 7.5, 9), MS), box((14.5, 5.5, 7), (16, 7.5, 9), MS),
                            box((7, 5.5, 0), (9, 7.5, 1.5), "roze"), box((7, 5.5, 14.5), (9, 7.5, 16), MS)])
    model("vw_windwijzer_vaan", [box((1, 13, 7.5), (15, 14, 8.5), MS), box((-1, 12, 7.5), (1, 15, 8.5), MS),
                                 box((9, 14, 7.6), (16, 19, 8.4), "roze"), box((10, 19, 7.6), (11.5, 21, 8.4), "roze"),
                                 box((13.5, 19, 7.6), (15, 21, 8.4), "roze"), box((11, 16.5, 7.4), (12, 17.5, 8.6), "ijzer"),
                                 box((13, 16.5, 7.4), (14, 17.5, 8.6), "ijzer"), box((7, 14, 7), (9, 15, 9), "messing_donker")])
    DELEN.append("vw_windwijzer_vaan")

    model("vw_regenpijpturbine", [box((6, 0, 6), (10, 3, 10), KG, "neswd"), box((6, 13, 6), (10, 16, 10), KG, "neswu"),
                                  box((2.5, 2, 2.5), (13.5, 3, 13.5), MS), box((2.5, 13, 2.5), (13.5, 14, 13.5), MS),
                                  box((3, 3, 3), (13, 13, 13), "glas_blauw", "nesw")], "translucent")
    model("vw_regenpijpturbine_rotor", [box((7.5, 3, 7.5), (8.5, 13, 8.5), "messing_donker"),
                                        box((8.5, 5, 7.6), (12, 11, 8.4), MS, rot=(22.5, "x", (10, 8, 8))),
                                        box((4, 5, 7.6), (7.5, 11, 8.4), MS, rot=(-22.5, "x", (6, 8, 8))),
                                        box((7.6, 5, 8.5), (8.4, 11, 12), KG, rot=(22.5, "z", (8, 8, 10))),
                                        box((7.6, 5, 4), (8.4, 11, 7.5), KG, rot=(-22.5, "z", (8, 8, 6))),
                                        box((7, 7, 7), (9, 9, 9), GL)])
    DELEN.append("vw_regenpijpturbine_rotor")

    model("vw_regenton", [box((2, 0, 2), (14, 13, 14), {"u": "mc:spruce_planks", "*": "mc:spruce_planks"}, "neswd"),
                          box((3, 12.5, 3), (13, 12.5, 13), "waterspiegel", "u"),
                          box((2, 12, 2), (14, 13, 3), "mc:spruce_planks", "u"), box((2, 12, 13), (14, 13, 14), "mc:spruce_planks", "u"),
                          box((2, 12, 3), (3, 13, 13), "mc:spruce_planks", "u"), box((13, 12, 3), (14, 13, 13), "mc:spruce_planks", "u"),
                          box((1.5, 2, 1.5), (14.5, 3, 14.5), KG, "nesw"), box((1.5, 9, 1.5), (14.5, 10, 14.5), KG, "nesw"),
                          box((7, 11, 0.5), (9, 12, 3), KG), box((7.5, 7.5, 1), (8.5, 8.5, 2), "messing_donker"),
                          box((11, 13, 11), (14, 14, 14), "messing_donker"), box((11.5, 14, 11.5), (13.5, 16, 13.5), GL)])
    rad = [box((3, 3, -0.5), (13, 4, 0.5), MS), box((3, 12, -0.5), (13, 13, 0.5), MS), box((3, 4, -0.5), (4, 12, 0.5), MS),
           box((12, 4, -0.5), (13, 12, 0.5), MS), box((7.5, 1.5, -1), (8.5, 14.5, 1), "mc:spruce_planks"),
           box((1.5, 7.5, -1), (14.5, 8.5, 1), "mc:spruce_planks"), box((7, 7, -0.8), (9, 9, 0.8), "messing_donker")]
    rad += met_rot([box((7.5, 1.5, -1), (8.5, 14.5, 1), "mc:spruce_planks"), box((1.5, 7.5, -1), (14.5, 8.5, 1), "mc:spruce_planks")],
                   45, "z", (8, 8, 0))
    model("vw_regenton_rad", rad)
    DELEN.append("vw_regenton_rad")

    model("vw_automaatvogeltje", [box((6, 0, 7), (10, 1, 9), "ijzer"), box((7, 1, 7.5), (7.6, 3, 8.5), "ijzer"), box((8.4, 1, 7.5), (9, 3, 8.5), "ijzer"),
                                  box((5.5, 3, 5), (10.5, 7.5, 11), "messing"), box((7, 5, 11), (9, 6.5, 14), KG),
                                  box((5, 4, 6), (5.5, 7, 10), KG), box((10.5, 4, 6), (11, 7, 10), KG),
                                  box((7.5, 7.5, 8), (8.5, 9, 9), MS), box((6.5, 9, 8.2), (9.5, 10, 8.8), MS)])
    model("vw_automaatvogeltje_kop", [box((6, 7, 3), (10, 11, 7), "messing"), box((7.5, 8, 1.5), (8.5, 9, 3), KG),
                                      box((5.9, 9, 4), (10.1, 10, 5), "ijzer"), box((7.5, 11, 4), (8.5, 12, 6), "roze")])
    DELEN.append("vw_automaatvogeltje_kop")

    model("vw_deurbelorgeltje", [box((3, 1, 11), (13, 5, 16), "klinkplaat"), box((2.5, 0.5, 15), (13.5, 5.5, 16), "messing_donker"),
                                 box((4, 5, 13), (6, 11, 15), "messing"), box((7, 5, 13), (9, 13, 15), "messing"), box((10, 5, 13), (12, 15, 15), "messing"),
                                 box((4.5, 6.5, 12.9), (5.5, 7.5, 13), "ijzer", "n"), box((7.5, 7.5, 12.9), (8.5, 8.5, 13), "ijzer", "n"),
                                 box((10.5, 8.5, 12.9), (11.5, 9.5, 13), "ijzer", "n"), box((7, 2, 10.5), (9, 4, 11), "roze")])

    for c in "0123456789":
        model(f"vw_huisnummer_{c}", [box((0, 2, 15), (16, 14, 16), {"n": f"huisnummer_{c}", "*": "messing_donker"}),
                                     box((0, 14, 14.5), (16, 15, 16), MS)])

    model("vw_kookstel", [box((3, 1, 4), (13, 6, 14), "klinkplaat"), box((4, 0, 5), (5, 1, 6), "ijzer"), box((11, 0, 5), (12, 1, 6), "ijzer"),
                          box((4, 0, 12), (5, 1, 13), "ijzer"), box((11, 0, 12), (12, 1, 13), "ijzer"),
                          box((6, 2, 3.5), (10, 4, 4), GL, "n"), box((4, 6, 5), (12, 6.5, 13), "ijzer"),
                          box((5, 6.5, 6), (10, 8.5, 11), "ijzer"), box((10, 7.5, 8), (14, 8, 9), "messing_donker"),
                          box((7, 3, 14), (9, 5, 16), KG), box((5.5, 8.4, 6.5), (9.5, 8.5, 10.5), "waterspiegel", "u")])

    model("vw_sproeibloembak", [box((1, 0, 4), (15, 6, 12), "mc:dark_oak_planks"), box((2, 6, 5), (14, 6.5, 11), "bloemetjes", "u"),
                                box((3, 6, 6), (4, 8, 7), "roze"), box((6, 6, 8), (7, 8.5, 9), "messing"), box((9, 6, 6.5), (10, 7.5, 7.5), "roze"),
                                box((12, 6, 9), (13, 8, 10), "mc:white_wool"), box((5, 6, 5.5), (6, 7.5, 6.5), "magenta"),
                                box((3, 6, 7.5), (4, 11, 8.5), KG), box((12, 6, 7.5), (13, 11, 8.5), KG),
                                box((0.5, 5, 3.5), (15.5, 6, 12.5), "messing_donker", "nesw")])
    model("vw_sproeibloembak_arm", [box((8, 11, 7.5), (12.5, 12, 8.5), KG), box((12, 10.5, 7), (13.5, 12.5, 9), MS),
                                    box((7.5, 10.8, 7.5), (8.5, 12.2, 8.5), "messing_donker")])
    DELEN.append("vw_sproeibloembak_arm")

    model("vw_waslijnkatrol", [box((5, 4, 14), (11, 12, 16), "messing_donker"), box((4, 3, 10), (8, 7, 14), "klinkplaat"),
                               box((7.5, 7.5, 9), (8.5, 8.5, 14), "ijzer"), box((8, 3.5, 10.5), (9, 4.5, 11.5), GL)])
    model("vw_waslijnkatrol_wiel", [box((4, 4, 8.5), (12, 5, 9.5), MS), box((4, 11, 8.5), (12, 12, 9.5), MS), box((4, 5, 8.5), (5, 11, 9.5), MS),
                                    box((11, 5, 8.5), (12, 11, 9.5), MS), box((7.5, 5, 8.7), (8.5, 11, 9.3), "messing_donker"),
                                    box((5, 7.5, 8.7), (11, 8.5, 9.3), "messing_donker"), box((3.5, 3.5, 8.8), (12.5, 12.5, 9.2), "ijzer", "nesw")])
    DELEN.append("vw_waslijnkatrol_wiel")
    model("vw_waslijn", [box((0, 0, 8), (16, 16, 8), "waslijn", "ns")], "cutout", ao=False)

    # buizenpost: a 12 px glass tube; per side an arm (connected) or a cap (not connected)
    model("vw_buizenpost_arm", [box((2, 2, 0), (14, 14, 2), "glas_blauw", "ewud"), box((1, 1, 0.25), (15, 15, 1.25), MS, "ewud")], "translucent")
    model("vw_buizenpost_dop", [box((2, 2, 2), (14, 14, 2), "glas_blauw", "n")], "translucent")
    model("vw_buizenpost_capsule", [box((6, 6, 4.5), (10, 10, 11.5), GL), box((5.5, 5.5, 3.5), (10.5, 10.5, 4.5), MS),
                                    box((5.5, 5.5, 11.5), (10.5, 10.5, 12.5), MS)])
    DELEN.append("vw_buizenpost_capsule")
    model("vw_postzuil", [box((2, 0, 2), (14, 2, 14), "messing_donker"), box((3, 2, 3), (13, 14, 13), {"n": "postzuil_voor", "*": "mc:cut_copper"}),
                          box((1, 14, 1), (15, 16, 15), "messing"), box((3, 16, 3), (13, 16.2, 13), "ijzer", "u")])


# ================================================================================================ blockstates
HOR = {"north": 0, "east": 90, "south": 180, "west": 270}
ZES = {"up": (0, 0), "down": (180, 0), "north": (90, 0), "east": (90, 90), "south": (90, 180), "west": (90, 270)}
AS = {"y": (0, 0), "x": (90, 90), "z": (90, 0)}


def _v(model_, x=0, y=0):
    d = {"model": model_}
    if x:
        d["x"] = x
    if y:
        d["y"] = y
    return d


def _combis(props):
    keys = list(props)
    out = [{}]
    for k in keys:
        out = [dict(o, **{k: v}) for o in out for v in props[k]]
    return out


def _key(st):
    return ",".join(f"{k}={st[k]}" for k in sorted(st)) if st else ""


def blockstates():
    BS = os.path.join(A, "blockstates")
    jar = TX._jar()

    def vanilla(n):
        return json.loads(jar.read(f"assets/minecraft/blockstates/{n}.json"))

    for id_, b in BLOKKEN.items():
        rot = b["rot"]
        if rot in ("trap", "plaat"):
            continue        # (written in trap_plaat())
        props = {}
        if rot == "facing":
            props["facing"] = list(HOR)
        elif rot == "facing6":
            props["facing"] = list(ZES)
        elif rot == "axis":
            props["axis"] = list(AS)
        elif rot in ("axis_xz", "lijn"):
            props["axis"] = ["x", "z"]
        elif rot == "spoor":
            props["vorm"] = ["x", "z", "bocht_ne", "bocht_nw", "bocht_se", "bocht_sw"]
        if b["aan"]:
            props["aan"] = ["true", "false"]
        ex = b["extra"]
        if ex == "vat":
            props["deel"] = ["voet", "midden", "kap"]
        elif ex == "vaandel":
            props["deel"] = ["boven", "midden", "punt"]
            props["kleur"] = ["roze", "magenta"]
        elif ex == "klok":
            props["maat"] = ["1", "2", "3"]
        elif ex == "cijfer":
            props["cijfer"] = [str(i) for i in range(10)]
        elif ex == "noot":
            props["noot"] = [str(i) for i in range(6)]
        elif ex == "veilig":
            props["veilig"] = ["false", "true"]
        if rot == "buis":
            _w(os.path.join(BS, id_ + ".json"), buis_multipart(id_))
            continue
        var = {}
        for st in _combis(props):
            uit = st.get("aan") == "false"
            if id_ == "vw_vadsvat":
                mn = f"vw_vadsvat_{st['deel']}"
            elif id_ == "vw_muurvaandel":
                mn = f"vw_muurvaandel_{st['deel']}_{st['kleur']}"
            elif id_ == "vw_huisnummer":
                mn = f"vw_huisnummer_{st['cijfer']}"
            elif id_ == "vw_seinpaalarm":
                mn = "vw_seinpaalarm_veilig" if st["veilig"] == "true" else "vw_seinpaalarm"
            elif id_ == "vw_smalspoor":
                mn = "vw_smalspoor" if st["vorm"] in ("x", "z") else "vw_smalspoor_bocht"
            elif id_ == "vw_ontladingsboog" and uit:
                mn = "vw_leeg"
            else:
                mn = id_
            ref = mref(mn, uit)
            x = y = 0
            if rot == "facing":
                y = HOR[st["facing"]]
            elif rot == "facing6":
                x, y = ZES[st["facing"]]
            elif rot == "axis":
                x, y = AS[st["axis"]]
            elif rot in ("axis_xz", "lijn"):
                y = 90 if st["axis"] == "z" else 0
            elif rot == "spoor":
                y = {"z": 0, "x": 90, "bocht_ne": 0, "bocht_se": 90, "bocht_sw": 180, "bocht_nw": 270}[st["vorm"]]
            var[_key(st)] = _v(ref, x, y)
        _w(os.path.join(BS, id_ + ".json"), {"variants": var})


def buis_multipart(id_):
    arm = "vw_gloeibuis_arm" if id_ == "vw_gloeibuis" else "vw_buizenpost_arm"
    parts = []
    rot = {"north": (0, 0), "east": (0, 90), "south": (0, 180), "west": (0, 270), "up": (270, 0), "down": (90, 0)}
    for aan in ("true", "false"):
        uit = aan == "false"
        if id_ == "vw_gloeibuis":
            parts.append({"when": {"aan": aan}, "apply": _v(mref("vw_gloeibuis_kern", uit))})
        for d_, (x, y) in rot.items():
            parts.append({"when": {d_: "true", "aan": aan}, "apply": _v(mref(arm, uit), x, y)})
    dop = "vw_gloeibuis_dop" if id_ == "vw_gloeibuis" else "vw_buizenpost_dop"
    for d_, (x, y) in rot.items():
        parts.append({"when": {d_: "false"}, "apply": _v(mref(dop), x, y)})
    return {"multipart": parts}


def trap_plaat():
    """Stairs and slabs on the vanilla templates."""
    jar = TX._jar()
    BS = os.path.join(A, "blockstates")
    VORM = {"vw_messing_trap": "messing", "vw_messing_plaat": "messing", "vw_uikoepel_trap": "uikoepel",
            "vw_uikoepel_plaat": "uikoepel", "vw_weergangdak": "dakschubben", "vw_weergangdak_plaat": "dakschubben"}
    VOL = {"messing": "vw_messing", "uikoepel": "vw_uikoepel", "dakschubben": None}
    for k, t in VORM.items():
        tex = _tex(t)
        if BLOKKEN[k]["rot"] == "trap":
            for suf, par in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
                _w(os.path.join(MD, k + suf + ".json"), {"parent": f"minecraft:block/{par}", "textures": {"bottom": tex, "top": tex, "side": tex}})
            bs = json.dumps(json.loads(jar.read("assets/minecraft/blockstates/oak_stairs.json")))
            bs = bs.replace('"minecraft:block/oak_stairs', f'"guhs:block/vadswatt/{k}')
            _w(os.path.join(BS, k + ".json"), json.loads(bs))
        else:
            for suf, par in (("", "slab"), ("_top", "slab_top")):
                _w(os.path.join(MD, k + suf + ".json"), {"parent": f"minecraft:block/{par}", "textures": {"bottom": tex, "top": tex, "side": tex}})
            dub = f"guhs:block/vadswatt/{VOL[t]}" if VOL[t] else f"guhs:block/vadswatt/{k}_dubbel"
            if not VOL[t]:
                _w(os.path.join(MD, k + "_dubbel.json"), {"parent": "minecraft:block/cube_all", "textures": {"all": tex}})
            _w(os.path.join(BS, k + ".json"), {"variants": {"type=bottom": {"model": f"guhs:block/vadswatt/{k}"},
                                                            "type=double": {"model": dub},
                                                            "type=top": {"model": f"guhs:block/vadswatt/{k}_top"}}})


# ================================================================================================ items, loot, tags, lang
ITEM_MODEL = {
    "vw_gloeibuis": lambda: samen("vw_gloeibuis_kern", "vw_gloeibuis_arm") + draai_z_arm("vw_gloeibuis_arm")
    + [box((3, 3, 3), (13, 13, 13), "glas_roze", "ewud"), box((6, 6, 6), (10, 10, 10), "kern")],
    "vw_buizenpost": lambda: samen("vw_buizenpost_arm") + draai_z_arm("vw_buizenpost_arm")
    + [box((2, 2, 2), (14, 14, 14), "glas_blauw", "ewud")] + samen("vw_buizenpost_capsule"),
    "vw_vadsvat": lambda: samen("vw_vadsvat_kap"),
    "vw_muurvaandel": lambda: samen("vw_muurvaandel_boven_roze"),
    "vw_huisnummer": lambda: samen("vw_huisnummer_7"),
    "vw_vadsklok": lambda: samen("vw_vadsklok", "vw_vadsklok_plaat", "vw_vadsklok_uur") + verschuif(
        met_rot(MODELLEN["vw_vadsklok_minuut"]["els"], -45, "z", (8, 8, 14)), (0, 0, 0)),
    "vw_zonnebloempaneel": lambda: samen("vw_zonnebloempaneel", "vw_zonnebloempaneel_kop_open", "vw_zonnebloempaneel_hart"),
    "vw_dakwindroos": lambda: samen("vw_dakwindroos", "vw_dakwindroos_blad") + met_rot(draai180z(MODELLEN["vw_dakwindroos_blad"]["els"], (8, 9)), 45, "z", (8, 9, 3))
    + met_rot(draai180z(MODELLEN["vw_dakwindroos_blad"]["els"], (8, 9)), -45, "z", (8, 9, 3)),
    "vw_propellerbloem": lambda: samen("vw_propellerbloem", "vw_propellerbloem_blad_a") + draai180z(MODELLEN["vw_propellerbloem_blad_a"]["els"], (8, 11))
    + met_rot(samen("vw_propellerbloem_blad_b"), 45, "z", (8, 11, 5)) + met_rot(samen("vw_propellerbloem_blad_b"), -45, "z", (8, 11, 5)),
    "vw_schoorsteenkap": lambda: samen("vw_schoorsteenkap", "vw_schoorsteenkap_kap"),
    "vw_windwijzer": lambda: samen("vw_windwijzer", "vw_windwijzer_vaan"),
    "vw_regenpijpturbine": lambda: samen("vw_regenpijpturbine", "vw_regenpijpturbine_rotor"),
    "vw_regenton": lambda: samen("vw_regenton", "vw_regenton_rad"),
    "vw_automaatvogeltje": lambda: samen("vw_automaatvogeltje", "vw_automaatvogeltje_kop"),
    "vw_sproeibloembak": lambda: samen("vw_sproeibloembak") + verschuif(MODELLEN["vw_sproeibloembak_arm"]["els"], (-4.5, 0, 0))
    + verschuif(MODELLEN["vw_sproeibloembak_arm"]["els"], (4.5, 0, 0)),
    "vw_waslijnkatrol": lambda: samen("vw_waslijnkatrol", "vw_waslijnkatrol_wiel"),
    "vw_dakventilator": lambda: samen("vw_dakventilator", "vw_dakventilator_schoepen"),
    "vw_seinpaalarm": lambda: samen("vw_seinpaalarm"),
    "vw_smalspoor": lambda: samen("vw_smalspoor"),
}


def draai_z_arm(arm):
    """The south arm of a tube (the north arm mirrored along z)."""
    out = []
    for e in copy.deepcopy(MODELLEN[arm]["els"]):
        f, t = e["from"], e["to"]
        e["from"] = [f[0], f[1], 16 - t[2]]
        e["to"] = [t[0], t[1], 16 - f[2]]
        for fd in e["faces"].values():
            fd.pop("cullface", None)
        out.append(e)
    return out


def items():
    for id_, b in BLOKKEN.items():
        if id_ in ITEM_MODEL:
            els = ITEM_MODEL[id_]()
            rt = "translucent" if id_ in ("vw_gloeibuis", "vw_buizenpost", "vw_vadsvat", "vw_regenpijpturbine") else "cutout"
            naam = id_ + "_item"
            model(naam, els, rt)
            ouder = f"guhs:block/vadswatt/{naam}"
        else:
            ouder = f"guhs:block/vadswatt/{id_}"
        _w(os.path.join(A, "models", "item", id_ + ".json"), {"parent": ouder})
        _w(os.path.join(A, "items", id_ + ".json"), {"model": {"type": "minecraft:model", "model": f"guhs:item/{id_}"}})
        entry = {"type": "minecraft:item", "name": f"guhs:{id_}"}
        if b["rot"] == "plaat":
            entry["functions"] = [{"function": "minecraft:set_count", "count": 2, "add": False,
                                   "conditions": [{"condition": "minecraft:block_state_property", "block": f"guhs:{id_}",
                                                   "properties": {"type": "double"}}]},
                                  {"function": "minecraft:explosion_decay"}]
        pool = {"rolls": 1, "bonus_rolls": 0, "entries": [entry], "conditions": [{"condition": "minecraft:survives_explosion"}]}
        _w(os.path.join(D, "loot_table", "blocks", id_ + ".json"), {"type": "minecraft:block", "pools": [pool]})


def _tag(pad, namen, item=False):
    full = os.path.join(RES, "data", "minecraft", "tags", "item" if item else "block", *pad.split("/")) + ".json"
    d = json.load(open(full, encoding="utf-8")) if os.path.exists(full) else {"replace": False, "values": []}
    for n in namen:
        if f"guhs:{n}" not in d["values"]:
            d["values"].append(f"guhs:{n}")
    _w(full, d)


def tags():
    trap = [k for k, b in BLOKKEN.items() if b["rot"] == "trap"]
    plaat = [k for k, b in BLOKKEN.items() if b["rot"] == "plaat"]
    for item in (False, True):
        _tag("stairs", trap, item)
        _tag("slabs", plaat, item)
    _tag("mineable/pickaxe", [k for k, b in BLOKKEN.items() if b["mat"] in ("metaal", "messing", "steen", "glas")])
    _tag("mineable/axe", [k for k, b in BLOKKEN.items() if b["mat"] == "hout"])


def teksten():
    out = {f"block.guhs.{k}": b["nl"] for k, b in BLOKKEN.items()}
    out["itemGroup.guhs.vadswatt"] = "Guhs: Vadswatt"
    out["block.guhs.vw_deurbelorgeltje.speelt"] = "Ding-dong-guh!"
    return out


# ================================================================================================ the generated Java table
def java():
    rij = []
    for k, b in BLOKKEN.items():
        vorm = "null" if b["vorm"] == "vol" else "new double[][]{" + ", ".join(
            "{" + ", ".join(f"{v:g}" for v in bx) + "}" for bx in b["vorm"]) + "}"
        dp = ", ".join(f"{v:g}" for v in b["dpos"])
        rij.append(f'        d("{k}", "{b["rot"]}", {str(b["aan"]).lower()}, {b["licht"]}, "{b["mat"]}", {vorm}, {str(b["botst"]).lower()}, '
                   f'"{b["deeltjes"]}", new double[]{{{dp}}}, {str(b["be"]).lower()}, "{b["extra"]}", {str(b["klik"]).lower()});')
    src = f"""package nl.juiced.guhs.feature.vadsrijk.zone7.deco;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * GENERATED by tools/features/vadswatt_deco.py (the BLOKKEN table): do not edit by hand, change the table and run it again.
 * Every Vadswatt deco block (guhs_vw_tools/DECO_IDS.md) with its rotation kind, aan (ontwaakt / in stilte), light, material,
 * shape (boxes in px, authored facing north / pointing up; null = a full cube), collision, particles (+ their spot, px), block
 * entity (animated), extra state and whether a right-click does something.
 */
public final class VwDefs {{
    public record Def(String id, String rot, boolean aan, int licht, String mat, double[][] vorm, boolean botst, String deeltjes,
                      double[] dpos, boolean be, String extra, boolean klik) {{
    }}

    public static final Map<String, Def> ALLE = new LinkedHashMap<>();

    private static void d(String id, String rot, boolean aan, int licht, String mat, double[][] vorm, boolean botst, String deeltjes,
                          double[] dpos, boolean be, String extra, boolean klik) {{
        ALLE.put(id, new Def(id, rot, aan, licht, mat, vorm, botst, deeltjes, dpos, be, extra, klik));
    }}

    static {{
{chr(10).join(rij)}
    }}

    /** The moving parts the renderer loads (standalone models, guhs:block/vadswatt/...). */
    public static final String[] DELEN = {{{", ".join(f'"{n}"' for n in DELEN)}}};

    private VwDefs() {{
    }}
}}
"""
    os.makedirs(os.path.dirname(JAVA), exist_ok=True)
    with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
        f.write(src)


# ================================================================================================ run
def bouw():
    TX.maak()
    maak_modellen()
    blockstates()
    trap_plaat()
    items()
    schrijf_modellen()
    tags()
    java()


def build(h):
    bouw()
    for k, v in teksten().items():
        h.lang(k, v, v)    # make_v2.lang(key, en, nl): en_us gets the same Dutch


def _direct():
    bouw()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(teksten())
        _w(p, data)
    print(f"vadswatt_deco: {len(BLOKKEN)} blocks, {len(MODELLEN)} models, {len(DELEN)} moving parts, {len(TX.GLOEI)} glowing textures")


if __name__ == "__main__":
    _direct()
