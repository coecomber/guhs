"""
Zone 9 Het Opengeslagen Boek, the contract slice: the texts of the SHARED tables (zone gate, travel map, areas, book page, craft page, the
signs of the closed land) and the paper blocks guhs:vr_z9_* (Java: feature/vadsrijk/zone9/wereld/Z9Blokken): textures, models, block states,
items, loot, tags. Dutch; en_us gets the same Dutch. Every slice has its own module for its own texts.
FROZEN: only the integrator changes this file (guhs_vw_tools/Z9_CONTRACT.md).

  vr_z9_papiergras[kleur] + _plaat      the meadow: creme creme2 lila roze geel mint perzik blauw (own texture per colour, no biome tint)
  vr_z9_papiergras_sprietplaat[kleur]   a bottom slab with blades in one block
  vr_z9_papierspriet[kleur]             a blade on a full block
  vr_z9_inktletter[licht] + _plaat      the letters (ink grass)
  vr_z9_papier[as] + _plaat             bare paper: plain on the stack's ends, page edges (lines) round it
  vr_z9_lint + _plaat                   the red ribbon

Standalone (from the project root): python tools/features/vadsrijk_z9contract.py
"""
import json
import os

from PIL import Image

RES = os.path.join("src", "main", "resources")
A = os.path.join(RES, "assets", "guhs")
D = os.path.join(RES, "data")
TEX = os.path.join(A, "textures", "block", "z9")

NAMEN = {
    "vr_z9_papiergras": "Papiergras",
    "vr_z9_papiergras_plaat": "Papiergrasplaat",
    "vr_z9_papiergras_sprietplaat": "Papiergrasplaat met sprieten",
    "vr_z9_papierspriet": "Papierspriet",
    "vr_z9_inktletter": "Inktletterblok",
    "vr_z9_inktletter_plaat": "Inktletterplaat",
    "vr_z9_papier": "Stapel papier",
    "vr_z9_papier_plaat": "Plaat van papier",
    "vr_z9_lint": "Rood leeslint",
    "vr_z9_lint_plaat": "Plaat van rood leeslint",
}

TEKSTEN = {
    # the zone gate (ZonePoort)
    "vadsrijk.zonepoort.zone.9": "Het Opengeslagen Boek",
    "vadsrijk.zonepoort.lijn.9": "De weg naar Het Opengeslagen Boek is nog dicht! Houd Discord in de gaten.",
    "vadsrijk.zonepoort.reis.opengeslagen_boek": "De weg naar Het Opengeslagen Boek is nog dicht! Houd Discord in de gaten.",
    # travel (Reiskaart)
    "vadsrijk.npc.reiskaart.plek.opengeslagen_boek": "Het Opengeslagen Boek",
    "vadsrijk.npc.optie.vlieg.opengeslagen_boek": "Naar Het Opengeslagen Boek (De Boekenlegger)",
    "vadsrijk.npc.optie.vlieg.opengeslagen_boek.slot": "Naar Het Opengeslagen Boek (nog niet)",
    "vadsrijk.npc.reis.slot.opengeslagen_boek": "Het Opengeslagen Boek ligt voorbij de Grensheuvel. Loop er eerst zelf een keer heen, tot De Boekenlegger. Daarna slaan we je overal open.",
    "vadsrijk.npc.reis.slot.opengeslagen_boek.kort": "Loop er eerst zelf heen",
    # areas (Z9WereldPlekken.GEBIEDEN)
    "vadsrijk.kern.gebied.z9_boekenlegger": "De Boekenlegger",
    "vadsrijk.kern.gebied.z9_toren_kamer": "De torenkamer van Vlechtje",
    "vadsrijk.kern.gebied.z9_doorn_kamer": "De torenkamer van Doornguhsje",
    "vadsrijk.kern.gebied.z9_klok": "De klok van vijf voor twaalf",
    "vadsrijk.kern.gebied.z9_ballenkelder": "De ballenkelder",
    "vadsrijk.kern.gebied.z9_spiegelwater": "Het Spiegelwater",
    "vadsrijk.kern.gebied.z9_winkel": "De Onzichtbare Kledingwinkel",
    "vadsrijk.kern.gebied.z9_hol": "NIET VALLEN",
    "vadsrijk.kern.gebied.z9_vuur": "Het geheime kampvuur",
    "vadsrijk.kern.gebied.z9_schaak": "Het reuzenschaakbord",
    "vadsrijk.kern.gebied.z9_toren": "De Toren met de Vlecht",
    "vadsrijk.kern.gebied.z9_doorn": "Het Doornslot",
    "vadsrijk.kern.gebied.z9_bigguhs": "De Drie Bigguhs",
    "vadsrijk.kern.gebied.z9_guhbin": "Het kamp van Guhbin Hood",
    "vadsrijk.kern.gebied.z9_balzaal": "Het bal van Guhcinderella",
    "vadsrijk.kern.gebied.z9_oma": "Het omahuisje",
    "vadsrijk.kern.gebied.z9_blubs": "Het Zevengeveltje",
    "vadsrijk.kern.gebied.z9_kikker": "De put van de Kikkerblub",
    "vadsrijk.kern.gebied.z9_lelijk": "Het Lelijke Guhje",
    "vadsrijk.kern.gebied.z9_kast": "De Kledingkast van de Guheizer",
    "vadsrijk.kern.gebied.z9_alice": "Guhland",
    "vadsrijk.kern.gebied.z9_laars": "Het Laarzenkasteel",
    "vadsrijk.kern.gebied.z9_klos": "De Klos",
    "vadsrijk.kern.gebied.z9_haag": "De doornhaag",
    "vadsrijk.kern.gebied.z9_inkt": "De inktstroom",
    "vadsrijk.kern.gebied.z9_vouw": "De vouw",
    "vadsrijk.kern.gebied.z9_links": "De linkerbladzijde",
    "vadsrijk.kern.gebied.z9_rechts": "De rechterbladzijde",
    "vadsrijk.kern.gebied.z9_linkerrand": "De linkerkantlijn",
    "vadsrijk.kern.gebied.z9_rechterrand": "De rechterkantlijn",
    "vadsrijk.kern.gebied.z9_boek": "Het Opengeslagen Boek",
    # the Verkenningsboek, the crafts book
    "vadsrijk.voltooiing.zone.zone9": "Het Opengeslagen Boek",
    "vadsrijk.ambacht.boek.cat.plekken.9": "Plekken zone 9",
    # the signs round the land that is not open yet
    "vadsrijk.vasteland.bord.s.1": "Achter de heuvels",
    "vadsrijk.vasteland.bord.s.2": "ritselt iets.",
    "vadsrijk.vasteland.bord.s.3": "Sla zachtjes om.",
    "vadsrijk.vasteland.bord.s.4": "(nog in aanbouw)",
}
TEKSTEN.update({"block.guhs." + k: v for k, v in NAMEN.items()})

KLEUR = {"creme": (236, 228, 190), "creme2": (222, 222, 170), "lila": (210, 194, 230), "roze": (240, 196, 200), "geel": (242, 222, 136),
         "mint": (176, 222, 186), "perzik": (243, 206, 164), "blauw": (180, 212, 230)}
PAPIER = (240, 232, 208)
INKT = {"false": (52, 54, 104), "true": (84, 88, 150)}
ROOD = (198, 48, 58)


# ---------------------------------------------------------------------------------------------------------------- textures
def _r(x, y, s=0):
    h = (x * 374761393 + y * 668265263 + s * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65536.0


def _kl(c, f):
    return tuple(max(0, min(255, int(round(q * f)))) for q in c)


def _tex(naam, fn):
    os.makedirs(TEX, exist_ok=True)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            c = fn(x, y)
            im.putpixel((x, y), tuple(c) if len(c) == 4 else (*c, 255))
    im.save(os.path.join(TEX, naam + ".png"))


def _vel(x, y):
    """Plain paper, a little fibre."""
    return _kl(PAPIER, 0.975 + 0.04 * _r(x // 2, y, 3) + (0.02 if _r(x, y, 4) > 0.93 else 0))


def _zij(x, y):
    """Page edges: thin lying lines, now and then a page that sticks out a little."""
    f = (1.0, 0.93, 0.985, 0.90)[y % 4]
    return _kl(PAPIER, f * (0.975 + 0.04 * _r(x // 5, y, 5)) * (0.95 if y % 4 == 3 and _r(x // 3, y, 6) > 0.8 else 1))


def _gras(c, s):
    """Short paper grass from above: the colour with little clipped strips."""
    def f(x, y):
        v = 0.93 + 0.07 * _r(x // 2, y // 2, s) + 0.06 * _r(x, y, s + 1)
        if _r(x, y // 2, s + 2) > 0.86:
            v += 0.05
        if _r(x, y // 2, s + 3) > 0.90:
            v -= 0.08
        return _kl(c, v)
    return f


def _graszij(c, s, plaat=False):
    """Page edges with a rim of grass; plaat: the rim in both halves (a slab shows the half it fills)."""
    top = _gras(c, s)
    rand = [2 + int(_r(x, 0, s + 7) * 3) for x in range(16)]

    def f(x, y):
        h = y % 8 if plaat else y
        if h < rand[x]:
            return _kl(top(x, h), 0.97 if h < rand[x] - 1 else 0.88)
        return _zij(x, y)
    return f


def texturen():
    bron = Image.open(os.path.join(A, "textures", "block", "roze_gras.png")).convert("RGBA")
    helder = [sum(bron.getpixel((x, y))[:3]) / 3 for y in range(16) for x in range(16) if bron.getpixel((x, y))[3]]
    lo, hi = min(helder), max(helder)
    for i, (k, c) in enumerate(KLEUR.items()):
        _tex("papiergras_" + k, _gras(c, 40 + 10 * i))
        _tex("papiergras_" + k + "_zij", _graszij(c, 40 + 10 * i))
        _tex("papiergras_" + k + "_plaatzij", _graszij(c, 40 + 10 * i, True))

        def spriet(x, y, c=c):
            p = bron.getpixel((x, y))
            if not p[3]:
                return (*c, 0)
            return _kl(c, 0.84 + 0.22 * (sum(p[:3]) / 3 - lo) / (hi - lo))
        _tex("papierspriet_" + k, spriet)
    for licht, c in INKT.items():
        n = "inktletter" + ("_licht" if licht == "true" else "")
        _tex(n, _gras(c, 140 if licht == "true" else 150))
        _tex(n + "_zij", _graszij(c, 140 if licht == "true" else 150))
        _tex(n + "_plaatzij", _graszij(c, 140 if licht == "true" else 150, True))
    _tex("papier", _vel)
    _tex("papier_zij", _zij)
    _tex("lint", lambda x, y: _kl(ROOD, (0.93 if (x + y) % 2 else 1.0) * (0.96 + 0.07 * _r(x, y // 3, 9)) * (0.86 if x in (0, 15) and y % 4 == 0 else 1)))


# ---------------------------------------------------------------------------------------------------------------- json
def _w(pad, obj):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def _model(naam, obj):
    _w(os.path.join(A, "models", "block", "z9", naam + ".json"), obj)


def _ref(naam, **kw):
    return dict(model="guhs:block/z9/" + naam, **kw)


def _draai(naam):
    """Four turns: the pages never tile visibly."""
    return [_ref(naam)] + [_ref(naam, y=q) for q in (90, 180, 270)]


def _drie(naam, zij, boven, onder, plaatzij=None):
    """Full block, bottom slab, top slab."""
    t = {"bottom": "guhs:block/z9/" + onder, "side": "guhs:block/z9/" + zij, "top": "guhs:block/z9/" + boven}
    _model(naam, {"parent": "minecraft:block/cube_bottom_top", "textures": t})
    t = dict(t, side="guhs:block/z9/" + (plaatzij or zij))
    _model(naam + "_plaat", {"parent": "minecraft:block/slab", "textures": t})
    _model(naam + "_plaat_top", {"parent": "minecraft:block/slab_top", "textures": t})


def _item(blok, model=None, plat=None):
    _w(os.path.join(A, "items", blok + ".json"), {"model": {"type": "minecraft:model", "model": "guhs:item/" + blok}})
    _w(os.path.join(A, "models", "item", blok + ".json"),
       {"parent": "minecraft:item/generated", "textures": {"layer0": "guhs:block/z9/" + plat}} if plat else {"parent": "guhs:block/z9/" + model})


def _loot(blok, item=None, plaat=False, kans=None):
    e = {"type": "minecraft:item", "name": item or "guhs:" + blok}
    if plaat:
        e["functions"] = [{"function": "minecraft:set_count", "add": False, "count": 2.0, "conditions": [
            {"condition": "minecraft:block_state_property", "block": "guhs:" + blok, "properties": {"type": "double"}}]},
            {"function": "minecraft:explosion_decay"}]
    pool = {"rolls": 1, "entries": [e]}
    if kans:
        pool["conditions"] = [{"condition": "minecraft:random_chance", "chance": kans}]
    elif not plaat:
        pool["conditions"] = [{"condition": "minecraft:survives_explosion"}]
    _w(os.path.join(D, "guhs", "loot_table", "blocks", blok + ".json"), {"type": "minecraft:block", "pools": [pool]})


def _bs(blok, varianten):
    _w(os.path.join(A, "blockstates", blok + ".json"), {"variants": varianten})


def _tag(pad, waarden):
    p = os.path.join(D, pad + ".json")
    d = {"replace": False, "values": []}
    if os.path.isfile(p):
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
    nieuw = [v for v in waarden if v not in d["values"]]
    if nieuw:
        d["values"] += nieuw
        _w(p, d)


def blokken():
    gras, plaat, sprietplaat, spriet = {}, {}, {}, {}
    for k in KLEUR:
        n = "papiergras_" + k
        _drie(n, n + "_zij", n, "papier", n + "_plaatzij")
        gras["kleur=" + k] = _draai(n)
        plaat[f"kleur={k},type=bottom"] = _draai(n + "_plaat")
        plaat[f"kleur={k},type=top"] = _draai(n + "_plaat_top")
        plaat[f"kleur={k},type=double"] = _draai(n)
        _model("papierspriet_" + k, {"parent": "minecraft:block/cross", "textures": {"cross": "guhs:block/z9/papierspriet_" + k}})
        spriet["kleur=" + k] = _ref("papierspriet_" + k)
        kruis = [{"from": f, "to": t, "shade": False, "rotation": {"origin": [8, 16, 8], "axis": "y", "angle": 45, "rescale": True},
                  "faces": {q: {"uv": [0, 0, 16, 16], "texture": "#cross"} for q in zijden}}
                 for f, t, zijden in (([0.8, 8, 8], [15.2, 24, 8], ("north", "south")), ([8, 8, 0.8], [8, 24, 15.2], ("west", "east")))]
        _model(n + "_sprietplaat", {
            "parent": "minecraft:block/block", "ambientocclusion": True,
            "textures": {"particle": "guhs:block/z9/" + n, "top": "guhs:block/z9/" + n, "side": f"guhs:block/z9/{n}_plaatzij", "bottom": "guhs:block/z9/papier",
                         "cross": "guhs:block/z9/papierspriet_" + k},
            "elements": [{"from": [0, 0, 0], "to": [16, 8, 16], "faces": {
                "down": {"uv": [0, 0, 16, 16], "texture": "#bottom", "cullface": "down"}, "up": {"uv": [0, 0, 16, 16], "texture": "#top"},
                **{q: {"uv": [0, 8, 16, 16], "texture": "#side", "cullface": q} for q in ("north", "south", "west", "east")}}}] + kruis})
        sprietplaat["kleur=" + k] = _draai(n + "_sprietplaat")
    _bs("vr_z9_papiergras", gras)
    _bs("vr_z9_papiergras_plaat", plaat)
    _bs("vr_z9_papiergras_sprietplaat", sprietplaat)
    _bs("vr_z9_papierspriet", spriet)
    letter, letterplaat = {}, {}
    for licht in INKT:
        n = "inktletter" + ("_licht" if licht == "true" else "")
        _drie(n, n + "_zij", n, "papier", n + "_plaatzij")
        letter["licht=" + licht] = _draai(n)
        letterplaat[f"licht={licht},type=bottom"] = _draai(n + "_plaat")
        letterplaat[f"licht={licht},type=top"] = _draai(n + "_plaat_top")
        letterplaat[f"licht={licht},type=double"] = _draai(n)
    _bs("vr_z9_inktletter", letter)
    _bs("vr_z9_inktletter_plaat", letterplaat)
    _drie("papier", "papier_zij", "papier", "papier")
    _model("papier_liggend", {"parent": "minecraft:block/cube_column_horizontal", "textures": {"end": "guhs:block/z9/papier", "side": "guhs:block/z9/papier_zij"}})
    _bs("vr_z9_papier", {"as=y": _ref("papier"), "as=z": _ref("papier_liggend", x=90), "as=x": _ref("papier_liggend", x=90, y=90)})
    _bs("vr_z9_papier_plaat", {"type=bottom": _ref("papier_plaat"), "type=top": _ref("papier_plaat_top"), "type=double": _ref("papier")})
    _drie("lint", "lint", "lint", "lint")
    _bs("vr_z9_lint", {"": _ref("lint")})
    _bs("vr_z9_lint_plaat", {"type=bottom": _ref("lint_plaat"), "type=top": _ref("lint_plaat_top"), "type=double": _ref("lint")})
    for b, m in (("vr_z9_papiergras", "papiergras_creme"), ("vr_z9_papiergras_plaat", "papiergras_creme_plaat"), ("vr_z9_papiergras_sprietplaat", "papiergras_creme_sprietplaat"),
                 ("vr_z9_inktletter", "inktletter"), ("vr_z9_inktletter_plaat", "inktletter_plaat"), ("vr_z9_papier", "papier"), ("vr_z9_papier_plaat", "papier_plaat"),
                 ("vr_z9_lint", "lint"), ("vr_z9_lint_plaat", "lint_plaat")):
        _item(b, model=m)
    _item("vr_z9_papierspriet", plat="papierspriet_creme")
    for b in ("vr_z9_papiergras", "vr_z9_inktletter", "vr_z9_papier", "vr_z9_lint"):
        _loot(b)
        _loot(b + "_plaat", plaat=True)
    _loot("vr_z9_papiergras_sprietplaat", item="guhs:vr_z9_papiergras_plaat")
    _loot("vr_z9_papierspriet", item="minecraft:paper", kans=0.1)
    # plants hold on the full blocks (never on a slab); the shovel; slabs
    mc = os.path.join("minecraft", "tags")
    vol = ["guhs:vr_z9_papiergras", "guhs:vr_z9_inktletter", "guhs:vr_z9_papier"]
    platen = [f"guhs:vr_z9_{q}_plaat" for q in ("papiergras", "inktletter", "papier", "lint")]
    _tag(os.path.join(mc, "block", "dirt"), vol)
    _tag(os.path.join(mc, "block", "mineable", "shovel"), vol + platen[:3] + ["guhs:vr_z9_papiergras_sprietplaat"])
    _tag(os.path.join(mc, "block", "slabs"), platen)
    _tag(os.path.join(mc, "item", "slabs"), platen)
    _tag(os.path.join(mc, "block", "replaceable"), ["guhs:vr_z9_papierspriet"])


def build(h):
    texturen()
    blokken()
    for k, v in TEKSTEN.items():
        h.lang(k, v, v)


def _direct():
    texturen()
    blokken()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join("src", "main", "resources", "assets", "guhs", "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(TEKSTEN)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write("\n")
    print(f"vadsrijk_z9contract: {len(TEKSTEN)} texts, {len(NAMEN)} blocks")


if __name__ == "__main__":
    _direct()
