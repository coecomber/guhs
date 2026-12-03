"""Zone 10, slice kerker: the game models of De Diepe Mijn (geo + texture + glowmask into the resources).

    python tools/vadsrijk/zone10/kerker/modellen.py

There are no concept models for the mine's bosses (renders-holleberg has none): they are built here from plain cubes with zone 8's model
kit (tools/vadsrijk/zone8/bazenmodellen.py: Art, the face packing, geckodraai for the turn order). Kiezelbaard is the concept guh Opa Gruis
(renders-holleberg/_bron/wezens/modellen/npc10_opa_gruis) turned to stone, with a crown of a bent mine lamp and a pickaxe as long as he
is. tools/features/vadsrijk_zone10_kerker.py makes the animations on these bones (and checks every bone it moves exists).
"""
import math
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.abspath(os.path.join(HIER, "..", ".."))
sys.path.insert(0, os.path.join(VR, "zone8"))
sys.path.insert(0, VR)
import bazenmodellen as BM  # noqa: E402

ROOT = os.path.abspath(os.path.join(VR, "..", ".."))
BM.TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "guhs", "textures", "vadsrijk", "zone10", "kerker")
HOLLEBERG = os.environ.get("GUHS_HOLLEBERG") or os.path.abspath(os.path.join(ROOT, "..", "renders-holleberg", "_bron", "wezens", "modellen"))

GRAUW_KOPER, KOPER, WARM_KOPER = (128, 118, 108), (186, 112, 66), (214, 132, 72)
GRAUW_GLAS, WARM_GLAS = (150, 158, 168), (250, 226, 150)
VLAM, VLAM_WARM = (255, 214, 120), (255, 236, 170)
HOUT, GRAUW_HOUT, IJZER, TOUW = (138, 98, 62), (118, 112, 106), (92, 92, 98), (176, 150, 104)
ZWART, GRAUW_KRISTAL, PAARS = (14, 12, 18), (176, 178, 190), (150, 110, 210)
STEEN, STEEN_D, BRUIN = (132, 130, 134), (100, 98, 104), (150, 104, 70)
GLOED = [VLAM, VLAM_WARM, (255, 150, 60), PAARS, (255, 120, 190), (140, 220, 255)]


def gloed_van(kleuren):
    return BM.masker(kleuren, 40)


def mid(x, y, z):
    return (x, y, z)


# ==================================================================================================================== Knipperlicht
def knipperlicht(blij=False):
    a = BM.Art("vr_zone10_kerker_baas_knipperlicht" + ("_blij" if blij else ""))
    kop, glas, vlam = (WARM_KOPER, WARM_GLAS, VLAM_WARM) if blij else (GRAUW_KOPER, GRAUW_GLAS, VLAM)
    a.bone("root")
    a.bone("body", "root", (0, 16, 0))
    a.bone("voet", "body", (0, 4, 0))
    a.bone("glas", "body", (0, 14, 0))
    a.bone("vlam", "glas", (0, 16, 0))
    a.bone("kap", "body", (0, 32, 0))
    a.bone("ring", "kap", (0, 38, 0))
    a.bone("oog_l", "glas", (-4, 20, -9))
    a.bone("oog_r", "glas", (4, 20, -9))
    a.cube("voet", (0, 3, 0), (20, 6, 20), kop)
    a.cube("voet", (0, 7, 0), (16, 2, 16), kop)
    for x, z in ((-8, -8), (8, -8), (-8, 8), (8, 8)):                    # the cage bars round the glass
        a.cube("glas", (x, 20, z), (2, 22, 2), kop)
    a.cube("glas", (0, 20, 0), (15, 22, 15), glas, schilder=None if blij else barst)
    a.cube("vlam", (0, 17, 0), (6, 9, 6), vlam)
    a.cube("vlam", (0, 22, 0), (4, 5, 4), (255, 250, 220))
    a.cube("kap", (0, 33, 0), (20, 3, 20), kop)
    a.cube("kap", (0, 36, 0), (14, 3, 14), kop)
    a.cube("ring", (0, 41, 0), (10, 2, 2), kop)
    a.cube("ring", (-5, 39.5, 0), (2, 5, 2), kop)
    a.cube("ring", (5, 39.5, 0), (2, 5, 2), kop)
    for b, x in (("oog_l", -4), ("oog_r", 4)):                           # two sad eyes in the glass (happy: curved)
        a.cube(b, (x, 24, -8.2), (3, 2 if blij else 3, 0.6), (40, 34, 30) if not blij else (90, 50, 30))
    a.cube("glas", (0, 18, -8.2), (5, 1, 0.6), (40, 34, 30) if not blij else (90, 50, 30))
    a.schrijf(gloed=gloed_van([vlam, (255, 250, 220)]), hoogte=3.4, breedte=2.4)


def barst(arr, face):
    """A crack over the glass."""
    h, w = arr.shape[:2]
    if face in ("north", "south", "east", "west") and h > 8 and w > 8:
        x = w // 3
        for y in range(h // 5, h - h // 5):
            x += (1 if (y * 7) % 5 < 2 else -1 if (y * 3) % 7 < 2 else 0)
            x = max(1, min(w - 2, x))
            arr[y, x, :3] = (70, 72, 80)


# ==================================================================================================================== De Stutreus
def stutreus(blij=False):
    a = BM.Art("vr_zone10_kerker_baas_stutreus" + ("_blij" if blij else ""))
    hout = HOUT if blij else GRAUW_HOUT
    rails = (150, 150, 160) if blij else IJZER
    oog = (255, 210, 120) if blij else (200, 210, 230)
    a.bone("root")
    a.bone("been_l", "root", (7, 30, 0))
    a.bone("been_r", "root", (-7, 30, 0))
    a.bone("body", "root", (0, 30, 0))
    a.bone("romp", "body", (0, 40, 0))
    a.bone("hoofd", "romp", (0, 62, 0))
    a.bone("arm_l", "romp", (16, 58, 0))
    a.bone("arm_r", "romp", (-16, 58, 0))
    a.bone("onderarm_l", "arm_l", (17, 74, 0))
    a.bone("onderarm_r", "arm_r", (-17, 74, 0))
    a.bone("balk", "romp", (0, 90, 0))
    if blij:                                                             # sitting: legs forward
        a.get("been_l")["rotation"] = [-80, 0, 0]
        a.get("been_r")["rotation"] = [-80, 0, 0]
    for b, x in (("been_l", 7), ("been_r", -7)):
        a.cube(b, (x, 15, 0), (7, 30, 7), hout, schilder=nerf)
        a.cube(b, (x, 2, -1), (9, 4, 11), rails)
        a.cube(b, (x, 24, 0), (8, 2, 8), TOUW)
    a.cube("body", (0, 35, 0), (24, 10, 12), hout, schilder=nerf)
    a.cube("romp", (0, 51, 0), (28, 22, 14), hout, schilder=plank)
    for y in (44, 50, 56):                                               # rails as ribs
        a.cube("romp", (0, y, -7.4), (30, 1.5, 1), rails)
    a.cube("romp", (0, 51, 7.3), (20, 18, 1), hout)
    a.cube("hoofd", (0, 68, 0), (12, 12, 12), hout, schilder=plank)
    a.cube("hoofd", (-3, 69, -6.3), (2.4, 2.4, 0.6), oog)
    a.cube("hoofd", (3, 69, -6.3), (2.4, 2.4, 0.6), oog)
    a.cube("hoofd", (0, 65, -6.3), (4, 1, 0.6), (60, 50, 40))
    a.cube("hoofd", (0, 75, 0), (14, 2, 14), rails)                      # a helmet of a rail plate
    if blij:                                                             # arms down, resting
        a.get("arm_l")["rotation"] = [0, 0, -160]
        a.get("arm_r")["rotation"] = [0, 0, 160]
    for b, o, x in (("arm_l", "onderarm_l", 17), ("arm_r", "onderarm_r", -17)):
        a.cube(b, (x, 66, 0), (6, 18, 6), hout, schilder=nerf)
        a.cube(b, (x, 74, 0), (7, 2, 7), TOUW)
        a.cube(o, (x, 81, 0), (5, 14, 5), hout, schilder=nerf)
        a.cube(o, (x, 88.5, 0), (7, 3, 7), rails)
    if not blij:
        a.cube("balk", (0, 92, 0), (44, 4, 6), hout, schilder=nerf)       # the ceiling beam he holds up
    else:
        a.cube("balk", (0, 0.5, -16), (2, 1, 2), hout)
    a.schrijf(gloed=gloed_van([oog]), hoogte=6.5, breedte=4.5, fijn=lambda b: False)


def nerf(arr, face):
    h, w = arr.shape[:2]
    for y in range(0, h, 3):
        arr[y, :, :3] *= 0.9


def plank(arr, face):
    h, w = arr.shape[:2]
    for y in range(0, h, 8):
        arr[y, :, :3] *= 0.75
    for x in range(0, w, 12):
        arr[:, x, :3] *= 0.85


# ==================================================================================================================== Het Diepste Gat
def diepste_gat(blij=False):
    a = BM.Art("vr_zone10_kerker_baas_diepste_gat" + ("_blij" if blij else ""))
    a.bone("root")
    a.bone("body", "root", (0, 0, 0))
    a.bone("mond", "body", (0, 0, 0))
    a.bone("tanden", "body", (0, 0, 0))
    if not blij:
        a.cube("mond", (0, 0.6, 0), (96, 1, 96), ZWART, schilder=rond_gat)
        for k in range(20):
            h = 2 * math.pi * k / 20
            r = 44 + (k % 3) * 2
            hoog = 10 + (k * 7) % 9
            a.cube("tanden", (r * math.cos(h), hoog / 2, r * math.sin(h)), (6, hoog, 6), GRAUW_KRISTAL, rot=(0, -math.degrees(h), 18 if k % 2 else -12),
                   schilder=kristal)
        for k in range(8):
            h = 2 * math.pi * (k + .5) / 8
            a.cube("mond", (30 * math.cos(h), 1.4, 30 * math.sin(h)), (4, 1, 4), PAARS)
    else:                                                                # a flat stone with a sleeping little face
        a.cube("mond", (0, 2, 0), (80, 4, 80), STEEN, schilder=rond_steen)
        a.cube("tanden", (-10, 4.2, -6), (10, 0.6, 2), STEEN_D)
        a.cube("tanden", (10, 4.2, -6), (10, 0.6, 2), STEEN_D)
        a.cube("tanden", (0, 4.2, 10), (14, 0.6, 2), (180, 130, 140))
    a.schrijf(gloed=gloed_van([PAARS]), hoogte=2, breedte=7, fijn=lambda b: False)


def rond_gat(arr, face):
    if face != "up":
        return
    h, w = arr.shape[:2]
    yy, xx = np.mgrid[0:h, 0:w]
    d = np.hypot(xx - w / 2, yy - h / 2) / (w / 2)
    arr[..., 3] = np.where(d <= 1.0, 255, 0)
    arr[..., :3] = np.where((d > 0.86)[..., None], np.array([70, 64, 84]), arr[..., :3])


def rond_steen(arr, face):
    h, w = arr.shape[:2]
    if face in ("up", "down"):
        yy, xx = np.mgrid[0:h, 0:w]
        d = np.hypot(xx - w / 2, yy - h / 2) / (w / 2)
        arr[..., 3] = np.where(d <= 1.0, 255, 0)


def kristal(arr, face):
    h, w = arr.shape[:2]
    arr[: max(1, h // 4), :, :3] = np.minimum(255, arr[: max(1, h // 4), :, :3] * 1.15)


# ==================================================================================================================== objects
def dwaallicht(aan):
    a = BM.Art("vr_zone10_kerker_dwaallicht" + ("_aan" if aan else ""))
    kl = (255, 236, 150) if aan else (150, 140, 110)
    a.bone("root")
    a.bone("body", "root", (0, 6, 0))
    a.cube("body", (0, 6, 0), (6, 6, 6), kl)
    a.cube("body", (0, 6, 0), (8, 2, 2), kl)
    a.cube("body", (0, 6, 0), (2, 8, 2), kl)
    a.cube("body", (0, 6, 0), (2, 2, 8), kl)
    a.schrijf(gloed=(lambda b, f, arr: arr) if aan else None, hoogte=1, breedte=1)


def lamphaak():
    a = BM.Art("vr_zone10_kerker_lamphaak")
    a.bone("root")
    a.bone("body", "root", (0, 0, 0))
    a.cube("body", (0, 30, 0), (1.5, 6, 1.5), IJZER)
    a.cube("body", (0, 26.5, 0), (6, 1.5, 1.5), IJZER)
    a.cube("body", (2.6, 24.5, 0), (1.5, 4, 1.5), IJZER)
    a.cube("body", (0, 2, 0), (10, 1, 10), (255, 214, 120))               # a glowing ring on the floor: hang here
    a.schrijf(gloed=gloed_van([(255, 214, 120)]), hoogte=2.4, breedte=1)


def scheur():
    a = BM.Art("vr_zone10_kerker_scheur")
    a.bone("root")
    a.bone("body", "root", (0, 0, 0))
    a.cube("body", (0, 0.3, 0), (22, 0.5, 22), (255, 140, 60), schilder=scheurtje)
    a.schrijf(gloed=lambda b, f, arr: arr if f == "up" else None, hoogte=0.5, breedte=1.6)


def scheurtje(arr, face):
    if face != "up":
        return
    h, w = arr.shape[:2]
    arr[..., 3] = 0
    x = w // 2
    for y in range(h):
        x += (1 if (y * 5) % 7 < 3 else -1)
        x = max(1, min(w - 2, x))
        for dx in (-1, 0, 1):
            arr[y, x + dx, :3] = (255, 150, 60)
            arr[y, x + dx, 3] = 255
        if y % 6 == 3:
            for q in range(1, w // 4):
                xx = max(0, min(w - 1, x + q))
                arr[min(h - 1, y + q // 2), xx, :3] = (255, 120, 40)
                arr[min(h - 1, y + q // 2), xx, 3] = 255


def ader():
    a = BM.Art("vr_zone10_kerker_ader")
    a.bone("root")
    a.bone("body", "root", (0, 8, 0))
    for i, (x, y, z, s) in enumerate([(0, 8, 0, 9), (4, 12, 2, 5), (-4, 5, 1, 5), (0, 14, -2, 4), (3, 3, -2, 4)]):
        a.cube("body", (x, y, z), (s, s, s), GRAUW_KRISTAL if i else (110, 108, 120), schilder=kristal)
    a.cube("body", (0, 8, -4.8), (3, 3, 1), PAARS)
    a.schrijf(gloed=gloed_van([PAARS]), hoogte=1.2, breedte=1)


def kar():
    a = BM.Art("vr_zone10_kerker_kar")
    a.bone("root")
    a.bone("body", "root", (0, 4, 0))
    a.cube("body", (0, 9, 0), (14, 10, 20), IJZER)
    a.cube("body", (0, 14.5, 0), (16, 1, 22), (70, 70, 76))
    for x in (-7.5, 7.5):
        for z in (-6, 6):
            a.cube("body", (x, 3, z), (1, 6, 6), (50, 50, 54))
    for i, (x, z) in enumerate([(-3, -4), (3, 3), (0, 0), (-4, 5), (4, -5)]):
        a.cube("body", (x, 16 + (i % 2), z), (6, 5, 6), (120 + 10 * i, 118 + 8 * i, 122 + 6 * i))
    a.schrijf(hoogte=1.4, breedte=1.6)


def pomp():
    a = BM.Art("vr_zone10_kerker_pomp")
    a.bone("root")
    a.bone("body", "root", (0, 0, 0))
    a.bone("hendel", "body", (0, 24, 0))
    a.cube("body", (0, 12, 0), (6, 24, 6), (70, 92, 86))
    a.cube("body", (0, 2, 0), (10, 4, 10), (60, 60, 66))
    a.cube("body", (0, 18, -5), (2, 2, 6), (70, 92, 86))
    a.cube("body", (0, 26, 0), (8, 4, 8), (90, 110, 104))
    a.cube("hendel", (0, 27, 6), (2, 2, 14), IJZER)
    a.cube("hendel", (0, 27, 13), (3, 3, 3), HOUT)
    a.schrijf(hoogte=2, breedte=1)


def wortels(roze):
    a = BM.Art("vr_zone10_kerker_wortels" + ("_roze" if roze else ""))
    kl = (255, 130, 200) if roze else (170, 170, 182)
    a.bone("root")
    a.bone("body", "root", (0, 0, 0))
    for k in range(14):
        h = 2 * math.pi * k / 14
        r = 20 + (k * 13) % 60
        lang = 30 + (k * 17) % 50
        a.cube("body", (r * math.cos(h), 80 - lang / 2, r * math.sin(h)), (3, lang, 3), kl, rot=(8 * math.sin(h), 0, 8 * math.cos(h)), schilder=kristal)
    a.schrijf(gloed=gloed_van([kl]) if roze else None, hoogte=6, breedte=10)


# ==================================================================================================================== Kiezelbaard
def kiezelbaard(stand):
    """stand: 'knielt' (grey), '' (grey, standing), 'warm' (brown, after the soup)."""
    naam = "vr_zone10_kerker_kiezelbaard" + ("_" + stand if stand else "")
    a = laad_opa(naam)
    warm = stand == "warm"
    for b in a.bones:
        for c in b["cubes"]:
            for f, arr in c["faces"].items():
                rgb = arr[..., :3].astype(float)
                grijs = rgb.mean(axis=2, keepdims=True)
                if warm:
                    t = np.array(BRUIN, float) / 160.0
                    arr[..., :3] = np.clip(grijs * t * 1.1 + rgb * 0.25, 0, 255).astype(np.uint8)
                else:
                    arr[..., :3] = np.clip(grijs * 0.85 + 18, 0, 255).astype(np.uint8)
    hoofd = "hoofd"
    a.bone("kroon", hoofd, (0, 38, 0))
    kop = KOPER if warm else GRAUW_KOPER
    a.cube("kroon", (0, 38.5, 0), (12, 2, 12), kop)
    for x, z in ((-5, -5), (5, -5), (-5, 5), (5, 5)):
        a.cube("kroon", (x, 41, z), (2, 3, 2), kop)
    a.cube("kroon", (0, 41, -6.5), (4, 4, 3), (255, 214, 120) if warm else (150, 150, 140), rot=(20, 0, 0))   # the bent mine lamp
    a.bone("houweel", "hand_r", (-10, 6, 0))
    a.cube("houweel", (-10, 10, 0), (2, 30, 2), HOUT if warm else GRAUW_HOUT)
    a.cube("houweel", (-10, 25, 0), (16, 3, 3), (150, 150, 160) if warm else IJZER)
    if stand == "knielt":
        for b in ("leg_l", "leg_r"):
            a.get(b)["rotation"] = [-80, 0, 0]
        verschuif(a, "body", -5)
    a.schrijf(gloed=gloed_van([(255, 214, 120)]), hoogte=3, breedte=2)


def laad_opa(naam):
    BM.BRON = os.path.abspath(os.path.join(HOLLEBERG, ".."))
    return BM.laad("npc10_opa_gruis", nieuw=naam)


def verschuif(a, bone, dy):
    """Moves a bone and everything under it down (a kneeling pose in the geometry)."""
    onder = {bone}
    groeit = True
    while groeit:
        groeit = False
        for b in a.bones:
            if b["parent"] in onder and b["name"] not in onder:
                onder.add(b["name"])
                groeit = True
    for b in a.bones:
        if b["name"] in onder:
            b["pivot"] = [b["pivot"][0], b["pivot"][1] + dy, b["pivot"][2]]
            for c in b["cubes"]:
                c["origin"] = [c["origin"][0], c["origin"][1] + dy, c["origin"][2]]
                if "pivot" in c:
                    c["pivot"] = [c["pivot"][0], c["pivot"][1] + dy, c["pivot"][2]]


# ==================================================================================================================== rides
def lorrie():
    a = BM.Art("vr_zone10_kerker_lorrie")
    a.bone("root")
    a.bone("body", "root", (0, 0, 0))
    a.cube("body", (0, 7, 0), (40, 12, 24), HOUT, schilder=plank)
    a.cube("body", (0, 1.5, 0), (42, 1, 26), IJZER)
    a.cube("body", (0, 13.5, 0), (42, 1.5, 26), IJZER)
    for x in (-15, 15):
        for z in (-12.5, 12.5):
            a.cube("body", (x, 2, z), (8, 8, 1), (50, 50, 54))
    a.cube("body", (0, 7, -12.6), (6, 6, 0.6), KOPER)
    a.schrijf(hoogte=1, breedte=3)


def emmer():
    a = BM.Art("vr_zone10_kerker_emmer")
    a.bone("root")
    a.bone("body", "root", (0, 0, 0))
    a.cube("body", (0, 8, 0), (30, 16, 30), HOUT, schilder=plank)
    a.cube("body", (0, 3, 0), (32, 2, 32), IJZER)
    a.cube("body", (0, 13, 0), (32, 2, 32), IJZER)
    a.cube("body", (-15, 24, 0), (1.5, 16, 1.5), IJZER)
    a.cube("body", (15, 24, 0), (1.5, 16, 1.5), IJZER)
    a.cube("body", (0, 32, 0), (32, 1.5, 1.5), IJZER)
    a.cube("body", (0, 60, 0), (1, 56, 1), (90, 90, 96))
    a.schrijf(hoogte=4, breedte=2)


def kooi():
    a = BM.Art("vr_zone10_kerker_kooi")
    a.bone("root")
    a.bone("body", "root", (0, 0, 0))
    a.cube("body", (0, 0.5, 0), (40, 1, 40), (150, 96, 66))
    a.cube("body", (0, 40.5, 0), (40, 1, 40), (150, 96, 66))
    for i in range(-19, 20, 6):
        for x, z in ((i, -19.5), (i, 19.5), (-19.5, i), (19.5, i)):
            a.cube("body", (x, 20.5, z), (1, 39, 1), (176, 112, 78))
    a.cube("body", (0, 60, 0), (1, 38, 1), (90, 90, 96))
    a.schrijf(hoogte=4, breedte=3)


def alles():
    os.makedirs(BM.TEX, exist_ok=True)
    knipperlicht(False)
    knipperlicht(True)
    stutreus(False)
    stutreus(True)
    diepste_gat(False)
    diepste_gat(True)
    dwaallicht(False)
    dwaallicht(True)
    lamphaak()
    scheur()
    ader()
    kar()
    pomp()
    wortels(False)
    wortels(True)
    for s in ("knielt", "", "warm"):
        kiezelbaard(s)
    lorrie()
    emmer()
    kooi()


if __name__ == "__main__":
    alles()
