"""Vadswatt-stadshuizen, detailronde: elk huis met eigen stijl, materialen per verdieping, raamtypes, luiken,
balkonnetjes, erkers, luifels, winkelborden met guh-gezicht, gevellampen, pijpen, liftschachten, en daken
(zadel, mansarde of plat met steampunk-dakspul: watertank, buizenverdeler, ventkappen, schoorsteenpotten,
drukmeter, ventilator, duivenhok, hijskraantje, antenne, kasje, meermast met mini-zeppelin, tuintje).

Tandwielen staan alleen waar ze iets aandrijven: werkplaatsgevel met as naar binnen, liftschacht, hijskraantje.
"""
import math
import vpalet as VP
from vpalet import b, trap, plaat, staaf, ketting
import vbouw as VB
from vbouw import doos, zet, stoom, pijp, tandwiel, guhgezicht

UIT = {"n": (0, -1), "s": (0, 1), "w": (-1, 0), "o": (1, 0)}
FACING = {"n": "north", "s": "south", "w": "west", "o": "east"}
LINKS = {"n": "west", "s": "east", "w": "south", "o": "north"}

STIJLEN = {
    # naam: (begane grond, verdiepingen, band, hoekbalk, bovenste verdieping of None)
    "baksteen": ("baksteen_donker", "baksteen", "steen", "baksteen", None),
    "vakwerk": ("baksteen", "hout", "balk", "balk", None),
    "koper": ("baksteen_donker", "kkoper1", "messing", "beitel", "kkoper2"),
    "mokka": ("steen", "baksteen_mokka", "hout", "balk", "hout"),
    "werkplaats": ("baksteen", "baksteen", "kkoper2", "baksteen_donker", None),
    "groen": ("baksteen", "kkoper3", "messing", "beitel3", None),
    "rood": ("steen", "baksteen", "kkoper", "baksteen_donker", "kkoper"),
}
DAKKOPER = ["kkoper", "kkoper1", "kkoper2", "kkoper3", "kkoper3", "kkoper2"]
LUIFELS = [("pink", "white"), ("orange", "white"), ("light_blue", "white"), ("magenta", "pink"), ("lime", "white"),
           ("red", "white")]
LUIK = ["dark_oak", "spruce", "waxed_copper", "waxed_weathered_copper", "mangrove", "cherry"]


class Gevel:
    """Hulp voor één gevelvlak: u loopt langs de gevel, d = afstand naar buiten (0 = muurvlak)."""

    def __init__(self, kant, x1, z1, x2, z2):
        self.k = kant
        self.b = (x1, z1, x2, z2)
        if kant in "ns":
            self.u1, self.u2 = x1, x2
        else:
            self.u1, self.u2 = z1, z2

    def p(self, u, d):
        x1, z1, x2, z2 = self.b
        return {"n": (u, z1 - d), "s": (u, z2 + d), "w": (x1 - d, u), "o": (x2 + d, u)}[self.k]

    def zet(self, W, u, y, d, k):
        x, z = self.p(u, d)
        zet(W, x, y, z, k)


def _raam(W, g, u, y, r, soort, aan):
    """Raamtypes: 'smal' (1x2), 'breed' (2x2), 'rond' (1x2 met koperen rooster erboven), 'boog'."""
    licht = "raamlicht" if aan else "zwart"
    breed = 2 if soort == "breed" else 1
    for du in range(breed):
        for dy in (0, 1):
            g.zet(W, u + du, y + dy, 0, "glas")
            g.zet(W, u + du, y + dy, -1, licht)
        g.zet(W, u + du, y - 1, 1, plaat("steen" if soort != "rond" else "kkoper", "top"))  # vensterbank
    if soort == "rond":
        g.zet(W, u, y + 2, 0, "rooster")
    elif soort == "boog":
        g.zet(W, u, y + 2, 0, "glas")
        g.zet(W, u, y + 2, -1, licht)
        g.zet(W, u, y + 3, 1, trap("kkoper1", FACING[g.k]))


def _luiken(W, g, u, y, breed, hout):
    for (uu) in (u - 1, u + breed):
        for dy in (0, 1):
            g.zet(W, uu, y + dy, 1, f"minecraft:{hout}_trapdoor[facing={FACING[g.k]},half=bottom,open=true,"
                                    f"powered=false,waterlogged=false]")


def _balkon(W, g, u, y, r):
    """Balkonnetje: plaatvloer 1 diep, 3 breed, hekje, plantje en soms wasgoed."""
    for du in (-1, 0, 1):
        g.zet(W, u + du, y - 1, 1, plaat("hout" if r.rand() < 0.5 else "kkoper", "top"))
        g.zet(W, u + du, y, 2, "minecraft:iron_bars" if r.rand() < 0.6 else "minecraft:dark_oak_fence")
    for du in (-2, 2):
        g.zet(W, u + du, y, 1, "minecraft:iron_bars")
    g.zet(W, u, y, 0, "minecraft:air")
    g.zet(W, u, y + 1, 0, "glas")
    g.zet(W, u - 1, y, 1, r.choice(["minecraft:potted_red_tulip", "minecraft:potted_azure_bluet",
                                     "minecraft:potted_pink_tulip", "minecraft:potted_fern", "minecraft:flower_pot"]))
    if r.rand() < 0.4:
        for dy, kl in ((0, "white"), (1, "pink")):
            pass
        g.zet(W, u + 1, y + 1, 1, f"minecraft:{r.choice(['birch', 'cherry', 'pale_oak'])}_trapdoor[facing="
                                  f"{FACING[g.k]},half=top,open=true,powered=false,waterlogged=false]")


def _erker(W, g, u, y, r, mat):
    """Erker: 3 breed, 1 diep, twee verdiepingen hoog, koperen kapje."""
    for du in (-1, 0, 1):
        g.zet(W, u + du, y - 1, 1, mat)
        for dy in (0, 1, 2, 3):
            g.zet(W, u + du, y + dy, 1, "glas" if (du == 0 or dy in (1, 2)) and dy < 3 else mat)
            g.zet(W, u + du, y + dy, 0, "raamlicht" if not VP.STIL else "zwart")
        g.zet(W, u + du, y + 4, 1, plaat("kkoper2"))
    g.zet(W, u, y - 2, 1, trap("hout", FACING[g.k], "top"))


def _luifel(W, g, u1, u2, y, r):
    a, c = LUIFELS[r.randint(len(LUIFELS))] if not VP.STIL else ("gray", "light_gray")
    for i, u in enumerate(range(u1, u2 + 1)):
        kl = a if i % 2 == 0 else c
        g.zet(W, u, y, 1, f"minecraft:{kl}_carpet")



def _uithangbord(W, g, u, y, r):
    """Uithangbord: arm met kettinkje en een bordje (roze met guh-oogjes = twee zwarte knoppen)."""
    g.zet(W, u, y + 1, 1, "minecraft:dark_oak_fence")
    g.zet(W, u, y, 1, "lampion" if r.rand() < 0.5 else "lantaarn_h")


def _werkplaatsrad(W, g, u, y, r):
    """Tandwiel op de gevel met as naar binnen + kleiner rad ernaast dat ingrijpt (drijft de werkplaats aan)."""
    x, z = g.p(u, 1)
    as_ = "z" if g.k in "ns" else "x"
    tandwiel(W, (x + 0.5, y + 0.5, z + 0.5), 2.6, as_, 1, "messing", "koper", tanden=8, spaken=4)
    x2, z2 = g.p(u + 4, 1)
    tandwiel(W, (x2 + 0.5, y - 1.5, z2 + 0.5), 1.6, as_, 1, "koper1", "messing", tanden=6, spaken=3)
    for d in (0, 1, 2):
        g.zet(W, u, y, d, "messing" if d == 2 else "koper")


def _liftschacht(W, g, u, y0, top, r):
    """Liftschacht tegen de gevel: koperen rooster, kooitje halverwege, tandwiel + ketting bovenop."""
    for y in range(y0, top + 3):
        for du in (0, 1):
            g.zet(W, u + du, y, 1, "rooster" if (y - y0) % 4 else "kkoper")
    hk = y0 + int(r.randint(2, max(3, top - y0 - 2)))
    for du in (0, 1):
        g.zet(W, u + du, hk, 2, "kkoper")
        g.zet(W, u + du, hk + 1, 2, "minecraft:iron_bars")
    for y in range(hk + 2, top + 3):
        g.zet(W, u, y, 2, ketting("y", "copper_chain"))
    x, z = g.p(u, 2)
    tandwiel(W, (x + 0.5, top + 3.5, z + 0.5), 1.7, "z" if g.k in "ns" else "x", 1, "messing", "koper",
             tanden=6, spaken=3)
    g.zet(W, u + 1, y0 + 1, 2, "lamp")


# ============================================================================================ dakspul
def _watertank(W, x, y, z, r):
    for (dx, dz) in ((0, 0), (1, 0), (0, 1), (1, 1)):
        zet(W, x + dx, y, z + dz, "minecraft:dark_oak_fence")
    for yy in range(y + 1, y + 4):
        for (dx, dz) in ((0, 0), (1, 0), (0, 1), (1, 1)):
            zet(W, x + dx, yy, z + dz, "hout_licht" if yy != y + 2 else "kkoper2")
    for (dx, dz) in ((0, 0), (1, 0), (0, 1), (1, 1)):
        zet(W, x + dx, y + 4, z + dz, trap("kkoper3", "south" if dz else "north"))


def _verdeler(W, x, y, z, r, L=4):
    for i in range(L):
        zet(W, x + i, y, z, "koper1")
        if i % 2 == 0:
            zet(W, x + i, y + 1, z, staaf("y"))
            zet(W, x + i, y + 2, z, "lamp" if i == 0 else "beitel")
    zet(W, x + L, y, z, "gloed")


def _ventkappen(W, x, y, z, r):
    for i in range(2):
        zet(W, x + i * 2, y, z, staaf("y"))
        zet(W, x + i * 2, y + 1, z, plaat("kkoper2"))


def _schoorsteenpotten(W, x, y, z, r):
    for i in range(3):
        zet(W, x + i, y, z, "baksteen")
        zet(W, x + i, y + 1, z, "baksteen")
        zet(W, x + i, y + 2, z, "minecraft:flower_pot" if i == 1 else "minecraft:decorated_pot[facing=north,cracked=false,waterlogged=false]")
    stoom(W, x + 1, y + 2, z, n=3, h=6, dik=0.6, seed=x)


def _ventilator(W, x, y, z, r):
    zet(W, x, y, z, "kkoper1")
    zet(W, x, y + 1, z, "rooster")
    tandwiel(W, (x + 0.5, y + 1.5, z - 0.5), 1.5, "z", 1, "minecraft:iron_bars", "messing", tanden=4, spaken=4)


def _duivenhok(W, x, y, z, r):
    doos(W, x, y, z, x + 1, y + 1, z + 1, "hout")
    doos(W, x, y + 2, z, x + 1, y + 2, z + 1, plaat("kkoper2"))
    zet(W, x + 1, y + 1, z + 1, "minecraft:dark_oak_trapdoor[facing=south,half=top,open=true,powered=false,waterlogged=false]")
    zet(W, x, y + 1, z + 2, "minecraft:dark_oak_fence")


def _hijskraan(W, x, y, z, r, kant):
    """Hijskraantje aan de dakrand: paal, arm over de straat, tandwiel als lier, katrol + kistje."""
    dx, dz = kant
    for i in range(4):
        zet(W, x, y + i, z, "balk")
    for i in range(0, 4):
        zet(W, x + dx * i, y + 4, z + dz * i, "hout" if i < 3 else "messing")
    tandwiel(W, (x + 0.5 - dz, y + 1.5, z + 0.5 - dx), 1.3, "x" if dz else "z", 1, "messing", "koper", tanden=6, spaken=3)
    for i in range(1, 4):
        zet(W, x + dx * 3, y + 4 - i, z + dz * 3, ketting("y"))
    zet(W, x + dx * 3, y, z + dz * 3, "minecraft:barrel[facing=up,open=false]")


def _antenne(W, x, y, z, r):
    h = 4 + r.randint(4)
    for i in range(h):
        zet(W, x, y + i, z, staaf("y"))
    zet(W, x, y + h, z, "lamp")
    zet(W, x + 1, y + h - 2, z, staaf("x"))
    zet(W, x - 1, y + h - 2, z, staaf("x"))


def _kasje(W, x, y, z, r):
    doos(W, x, y, z, x + 2, y + 1, z + 2, "glas_helder")
    doos(W, x, y + 2, z, x + 2, y + 2, z + 2, "minecraft:glass")
    zet(W, x + 1, y, z + 1, "minecraft:azalea_leaves[persistent=true,distance=1,waterlogged=false]")
    doos(W, x, y + 2, z + 1, x + 2, y + 2, z + 1, "kkoper")


def _meermast(W, x, y, z, r):
    """Meermast met een mini-zeppelin eraan (roze ballon, koperen gondeltje)."""
    for i in range(7):
        zet(W, x, y + i, z, "rooster" if i % 3 == 2 else "kkoper2")
    zet(W, x, y + 7, z, "messing")
    cx, cy, cz = x + 0.5, y + 8.6, z + 6.0
    W.bol((cx, cy, cz), 1.6, b("roze_wol" if not VP.STIL else "minecraft:gray_wool"), ry=1.6, rz=4.2)
    zet(W, x, y + 6, z + 6, "kkoper")
    zet(W, x, y + 7, z + 6, ketting("y"))
    zet(W, x, y + 8, z + 3, "minecraft:white_wool")
    zet(W, x, y + 8, z + 2, ketting("z"))
    zet(W, x, y + 8, z + 1, ketting("z"))


def _tuintje(W, x, y, z, r):
    for dx in range(3):
        zet(W, x + dx, y, z, "minecraft:azalea_leaves[persistent=true,distance=1,waterlogged=false]" if dx != 1 else
            r.choice(["minecraft:pink_tulip", "minecraft:allium", "minecraft:cornflower", "minecraft:poppy"]))
    zet(W, x + 1, y, z + 1, "lantaarn")


def _turbine(W, x, y, z, r):
    """Dakwindturbine: mastje met een koperen rotor van drie bladen (as langs z)."""
    for i in range(4):
        zet(W, x, y + i, z, "kkoper2" if i < 3 else "messing")
    c = (x + 0.5, y + 3.5, z - 0.5)
    for j in range(3):
        a = r.rand() + j * 2 * math.pi / 3
        W.buis([c, (c[0] + math.cos(a) * 3, c[1] + math.sin(a) * 3, c[2])], [0.5, 0.35], b("kkoper"))


DAKSPUL = [_turbine, _watertank, _verdeler, _ventkappen, _schoorsteenpotten, _ventilator, _duivenhok, _antenne, _kasje,
           _meermast, _tuintje]


def plat_dak(W, x1, z1, x2, z2, y, r, stijl):
    doos(W, x1, y, z1, x2, y, z2, "baksteen" if stijl != "koper" else "kkoper2")
    doos(W, x1 + 1, y, z1 + 1, x2 - 1, y, z2 - 1, r.choice(["hout", "glad", "steen2"]))
    rand = r.choice(["minecraft:dark_oak_fence", "minecraft:iron_bars", "kantelen"])
    for (xa, za, xb, zb) in ((x1, z1, x2, z1), (x1, z2, x2, z2), (x1, z1, x1, z2), (x2, z1, x2, z2)):
        if rand == "kantelen":
            for x in range(xa, xb + 1):
                for z in range(za, zb + 1):
                    if (x + z) % 2 == 0:
                        zet(W, x, y + 1, z, "baksteen")
        else:
            doos(W, xa, y + 1, za, xb, y + 1, zb, rand)
    # 2-4 dakdingen op vrije plekjes
    vrij = [(x, z) for x in range(x1 + 1, x2 - 1, 3) for z in range(z1 + 1, z2 - 1, 3)]
    r.shuffle(vrij)
    n = min(len(vrij), 2 + r.randint(3))
    gekozen = list(r.choice(len(DAKSPUL), n, replace=False)) if n <= len(DAKSPUL) else []
    for (px, pz), i in zip(vrij[:n], gekozen):
        DAKSPUL[i](W, px, y + 1, pz, r)
    if r.rand() < 0.3 and (x2 - x1) >= 5:
        _hijskraan(W, x2 - 1, y + 1, z2 - 1, r, (0, 1))


# ============================================================================================ gevel-extra's
TEGEN = {"n": "south", "s": "north", "w": "east", "o": "west"}


def _kroonlijst(W, g, y, r, k="steen"):
    """Doorlopende kroonlijst: omgekeerde trapjes 1 uit de gevel."""
    for u in range(g.u1, g.u2 + 1):
        g.zet(W, u, y, 1, trap(k, TEGEN[g.k], "top"))


def _pilasters(W, g, y1, y2, r, k):
    for u in range(g.u1 + 1, g.u2, 4):
        for y in range(y1, y2 + 1):
            g.zet(W, u, y, 1, k)


def _bloembak(W, g, u, y, r):
    g.zet(W, u, y - 1, 1, "minecraft:dark_oak_trapdoor[facing=%s,half=top,open=false,powered=false,waterlogged=false]"
          % FACING[g.k])
    g.zet(W, u, y, 1, r.choice(["minecraft:potted_red_tulip", "minecraft:potted_pink_tulip",
                                "minecraft:potted_azure_bluet", "minecraft:potted_allium", "minecraft:potted_fern"]))


def _ketel(W, x, z, y, r, kant):
    """Stoomketel tegen de gevel: koperen cilinder met messing banden, pijp de muur in, drukmeter, roze stoom."""
    W.cilinder(x + 0.5, z + 0.5, 1.3, y, y + 4, b("koper1"))
    for yy in (y + 1, y + 3):
        W.cilinder(x + 0.5, z + 0.5, 1.5, yy, yy, b("messing"))
    zet(W, x, y + 5, z, staaf("y"))
    zet(W, x, y + 6, z, "rooster")
    stoom(W, x, y + 6, z, n=3, h=5, dik=0.6)
    dx, dz = kant
    zet(W, x - dx * 2, y + 2, z - dz * 2, "koper")
    zet(W, x - dx * 2, y + 3, z - dz * 2, "lamp")


def _aanbouw(W, g, u, y0, r):
    """Werkplaats-aanbouw met lessenaarsdakje tegen de gevel."""
    for du in range(4):
        for d in (1, 2, 3):
            for y in range(y0, y0 + 3):
                g.zet(W, u + du, y, d, "hout" if (du in (0, 3) or d == 3) else "minecraft:air")
            g.zet(W, u + du, y0 + 3, d, plaat("kkoper2") if d == 3 else "kkoper2")
    g.zet(W, u + 1, y0 + 1, 3, "glas")
    g.zet(W, u + 2, y0, 3, "minecraft:air")
    g.zet(W, u + 2, y0 + 1, 3, "minecraft:air")
    g.zet(W, u + 1, y0 + 2, 4, "lantaarn_h")


def _buitentrap(W, g, u, y0, y1, r):
    """Trap langs de gevel omhoog naar een deurtje op de eerste verdieping."""
    f = "east" if g.k in "ns" else "south"
    n = y1 - y0
    for i in range(n):
        g.zet(W, u + i, y0 + i, 1, trap("hout", f))
        g.zet(W, u + i, y0 + i + 1, 2, "minecraft:dark_oak_fence")
    g.zet(W, u + n, y1 - 1, 1, plaat("hout", "top"))
    g.zet(W, u + n, y1 - 1, 2, plaat("hout", "top"))
    g.zet(W, u + n, y1, 0, "hout")
    g.zet(W, u + n, y1 + 1, 0, "hout")


def _torentje(W, x, z, y1, y2, r):
    """Hoektorentje: ronde erker over de hoek met koperen puntdak."""
    W.cilinder(x + 0.5, z + 0.5, 1.7, y1, y2, b(r.choice(["baksteen", "kkoper1", "hout", "kkoper3"])))
    for yy in range(y1 + 1, y2, 3):
        for (dx, dz) in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
            zet(W, x + dx, yy, z + dz, "glas")
    for i in range(5):
        W.cilinder(x + 0.5, z + 0.5, max(0.4, 2.3 - i * 0.5), y2 + 1 + i, y2 + 1 + i, b("kkoper3" if i else "messing"))
    zet(W, x, y2 + 6, z, staaf("y"))


def _cafeetje(W, g, u, y0, r):
    for du in (0, 3):
        g.zet(W, u + du, y0, 3, "minecraft:dark_oak_fence")
        g.zet(W, u + du, y0 + 1, 3, "minecraft:light_weighted_pressure_plate[power=0]")
        g.zet(W, u + du - 1, y0, 3, trap("hout", "east" if g.k in "ns" else "south"))
        g.zet(W, u + du + 1, y0, 3, trap("hout", "west" if g.k in "ns" else "north"))
    x_, z_ = g.p(u + 1, 3)
    W.wguh(x_ + 0.5, y0, z_ + 0.5, r.choice([0, 90, 180, 270]), skin=r.choice(["guh", "guh_mint", "guh_wolk"]))


def _reclame(W, g, u, y, r):
    """Lichtreclame: koperen kader met roze guh-gezichtje (draait in het spel)."""
    for du in (-1, 0, 1):
        for dy in (-1, 0, 1):
            g.zet(W, u + du, y + dy, 2, "messing" if (du or dy) and abs(du) + abs(dy) == 2 else
                  ("roze" if not VP.STIL else "minecraft:gray_concrete"))
    g.zet(W, u - 1, y + 0, 2, "zwart" if (u % 2) else "gloed")
    g.zet(W, u + 1, y + 0, 2, "zwart" if (u % 2) else "gloed")
    g.zet(W, u, y - 1, 2, "magenta")
    g.zet(W, u, y, 1, "minecraft:iron_bars")


def _uurwerk(W, g, u, y, r):
    """Zichtbaar uurwerk achter glas in de gevel: tandwielen + wijzerplaat."""
    for du in range(-2, 3):
        for dy in range(-2, 3):
            g.zet(W, u + du, y + dy, 0, "glas_helder")
            g.zet(W, u + du, y + dy, -2, "hout")
    x, z = g.p(u, -1)
    as_ = "z" if g.k in "ns" else "x"
    tandwiel(W, (x + 0.5, y + 0.5, z + 0.5), 2.1, as_, 1, "messing", "koper", tanden=8, spaken=4)
    g.zet(W, u, y + 3, 1, trap("kkoper", TEGEN[g.k], "top"))


# ============================================================================================ het huis
def huis(W, x1, z1, x2, z2, y0, h, seed=0, dak=None, terras=None, schoorsteen=True, pijpen=True, gezicht=False,
         stijl=None, straat=("n", "s", "w", "o"), hoek=False):
    """Huis op [x1,x2]x[z1,z2]. straat = gevels aan een straat/steeg (die krijgen overkraging, puien, details).
    hoek = huis op de kop van een rij (hoektorentje, aanbouw of buitentrap)."""
    if not W.raakt(x1 - 5, y0 - 1, z1 - 5, x2 + 5, y0 + h + 20, z2 + 5):
        return
    r = VB.rng_van(x1, z1, seed, 3)
    stijl = stijl or r.choice(list(STIJLEN), p=[0.22, 0.18, 0.14, 0.12, 0.1, 0.12, 0.12])
    onder, mat, band, hoekb, boven = STIJLEN[stijl]
    if stijl == "koper":
        mat = r.choice(["kkoper", "kkoper1", "kkoper2", "kkoper3"])
    vh = 4 if r.rand() < 0.7 else 5
    nf = max(2, int(round(h / vh)))
    gh = 5 if (stijl in ("werkplaats", "mokka") or r.rand() < 0.35) else 4
    jet = stijl in ("vakwerk", "mokka") or r.rand() < 0.4
    jmax = 2 if stijl == "vakwerk" else 1
    terug = nf >= 4 and r.rand() < 0.2
    floors = []
    y = y0
    for f in range(nf):
        hh = gh if f == 0 else vh
        j = min(f, jmax) if (jet and f >= 1) else 0
        bx1, bz1, bx2, bz2 = x1, z1 - (j if "n" in straat else 0), x2, z2 + (j if "s" in straat else 0)
        if terug and f == nf - 1:
            bz1 = min(bz2 - 2, bz1 + 3)
        floors.append((y, hh, (bx1, bz1, bx2, bz2)))
        k = onder if f == 0 else (boven if (boven and f == nf - 1 and nf >= 3) else mat)
        doos(W, bx1, y, bz1, bx2, y + hh - 1, bz2, k)
        if k.startswith("kkoper"):
            for _ in range(4):
                zet(W, int(r.randint(bx1, bx2 + 1)), y + int(r.randint(0, hh)), r.choice([bz1, bz2]), "beitel")
        y += hh
    top = y
    # consoles onder overkragingen, kroonlijsten, hoekbalken, vakwerk
    for f, (yf, hh, bb) in enumerate(floors):
        for kant in ("n", "s"):
            g = Gevel(kant, *bb)
            if f >= 1:
                pj = floors[f - 1][2]
                over = (bb[1] < pj[1]) if kant == "n" else (bb[3] > pj[3])
                if over:
                    gp = Gevel(kant, *pj)
                    for u in range(gp.u1, gp.u2 + 1, 2):
                        gp.zet(W, u, yf - 1, 1, trap("hout" if stijl == "vakwerk" else "steen", TEGEN[kant], "top"))
                elif kant in straat:
                    _kroonlijst(W, g, yf - 1, r, "steen" if stijl not in ("koper", "groen") else "kkoper2")
        for (cx, cz) in ((bb[0], bb[1]), (bb[2], bb[1]), (bb[0], bb[3]), (bb[2], bb[3])):
            doos(W, cx, yf, cz, cx, yf + hh - 1, cz, hoekb)
        if stijl == "vakwerk" and f >= 1:
            for x in range(bb[0] + 3, bb[2], 4):
                doos(W, x, yf, bb[1], x, yf + hh - 1, bb[1], "balk")
                doos(W, x, yf, bb[3], x, yf + hh - 1, bb[3], "balk")
    # kroonlijst onder de dakrand
    for kant in straat:
        _kroonlijst(W, Gevel(kant, *floors[-1][2]), top - 1, r, "steen" if stijl not in ("koper", "groen") else "kkoper2")
    if stijl in ("baksteen", "rood", "groen") and nf >= 3 and (x2 - x1) >= 7:
        for kant in straat:
            if kant in "ns":
                _pilasters(W, Gevel(kant, *floors[1][2]), floors[1][0], floors[-1][0] - 2, r,
                           "steen" if stijl != "groen" else "messing")
    raamsoort = r.choice(["smal", "smal", "breed", "rond", "boog"])
    stap = 4 if raamsoort == "breed" else 3
    hout = r.choice(LUIK)
    luiken = r.rand() < 0.4 and raamsoort != "breed"
    bakken = r.rand() < 0.4
    lit = 0.55 + r.rand() * 0.35
    ns_straat = [k for k in straat if k in "ns"]
    erker_kant = r.choice(ns_straat) if (ns_straat and r.rand() < 0.35) else None
    for kant in ("n", "s", "w", "o"):
        for f, (yf, hh, bb) in enumerate(floors):
            if f == 0:
                continue
            g = Gevel(kant, *bb)
            lang = g.u2 - g.u1
            erker_u = (g.u1 + g.u2) // 2 if (kant == erker_kant and lang >= 6) else None
            yv = yf + 1
            for u in range(g.u1 + 2, g.u2 - (stap - 2), stap):
                if erker_u is not None and abs(u - erker_u) <= 2 and f in (1, 2):
                    continue
                _raam(W, g, u, yv, r, raamsoort, r.rand() < lit)
                if luiken:
                    _luiken(W, g, u, yv, 1, hout)
                elif bakken and kant in straat and r.rand() < 0.6:
                    _bloembak(W, g, u, yv, r)
            if kant in straat and lang >= 6 and r.rand() < 0.25 and f < len(floors) - 1:
                ub = (g.u1 + g.u2) // 2 + int(r.randint(-1, 2))
                _balkon(W, g, ub, yv, r)
                for du in (-1, 1):
                    g.zet(W, ub + du, yv - 2, 1, trap("steen", TEGEN[kant], "top"))
                if r.rand() < 0.4:
                    x_, z_ = g.p(ub, 1)
                    W.wguh(x_ + 0.5, yv, z_ + 0.5, {"n": 180, "s": 0, "w": 90, "o": 270}[kant],
                           skin=r.choice(["guh", "guh_mint", "guh_wolk", "guh_golden", "guh_snow"]))
        if erker_kant == kant and len(floors) >= 3:
            g = Gevel(kant, *floors[1][2])
            if g.u2 - g.u1 >= 6:
                _erker(W, g, (g.u1 + g.u2) // 2, floors[1][0] + 1, r, "kkoper1" if stijl != "koper" else "messing")
        # begane grond
        g0 = Gevel(kant, *floors[0][2])
        lang = g0.u2 - g0.u1
        if kant not in straat:
            continue
        winkel = gh == 5 and r.rand() < 0.7
        if winkel:
            for u in range(g0.u1 + 1, g0.u2):
                if (u - g0.u1) % 4 == 0:
                    continue
                for yy in range(y0 + 1, y0 + 4):
                    g0.zet(W, u, yy, 0, "glas_helder" if yy < y0 + 3 else "glas")
                    g0.zet(W, u, yy, -1, "raamlicht" if r.rand() < 0.6 else "hout")
            if r.rand() < 0.65:
                _luifel(W, g0, g0.u1 + 1, g0.u2 - 1, y0 + 4, r)
                if hoek and r.rand() < 0.5 and lang >= 5:
                    _cafeetje(W, g0, g0.u1 + 1, y0, r)
            if r.rand() < 0.5 and lang >= 4:
                _uithangbord(W, g0, g0.u1 + 1, y0 + 3, r)
        else:
            for u in range(g0.u1 + 2, g0.u2 - 1, 3):
                if r.rand() < 0.6:
                    _raam(W, g0, u, y0 + 1, r, "smal", r.rand() < lit)
        # verzonken voordeur met stoepje en latei
        du = int(r.randint(g0.u1 + 1, max(g0.u1 + 2, g0.u2)))
        for yy in (y0, y0 + 1, y0 + 2):
            g0.zet(W, du, yy, 0, "minecraft:air")
        g0.zet(W, du, y0, -1, "hout")
        g0.zet(W, du, y0 + 1, -1, "hout")
        g0.zet(W, du, y0 + 2, -1, "glas")
        g0.zet(W, du, y0 + 3, 1, trap("steen", TEGEN[kant], "top"))
        g0.zet(W, du, y0 - 1, 1, trap("steen", TEGEN[kant]))
        if r.rand() < 0.6:
            g0.zet(W, du + 1, y0 + 2, 1, "lantaarn_h")
            g0.zet(W, du + 1, y0 + 3, 1, "minecraft:dark_oak_fence")
        if r.rand() < 0.25:
            ux_, uz_ = g0.p(g0.u2 - 1, 1)
            zet(W, ux_, y0 + 2, uz_, staaf("x" if kant in "wo" else "z"))
            stoom(W, ux_, y0 + 2, uz_, n=2, h=3, dik=0.5)
        if r.rand() < 0.08 and len(floors) >= 3 and (g.u2 - g.u1) >= 6:
            gg = Gevel(kant, *floors[2][2])
            _reclame(W, gg, (gg.u1 + gg.u2) // 2, floors[2][0] + 2, r)
        if r.rand() < 0.04 and len(floors) >= 3 and (g0.u2 - g0.u1) >= 7:
            gg = Gevel(kant, *floors[1][2])
            _uurwerk(W, gg, (gg.u1 + gg.u2) // 2, floors[1][0] + 2, r)
    gb = floors[1][2]
    if stijl == "werkplaats" or (r.rand() < 0.08 and (x2 - x1) >= 7):
        kant = r.choice(ns_straat or ["s"])
        g = Gevel(kant, *gb)
        _werkplaatsrad(W, g, g.u1 + 2, floors[1][0] + 1, r)
    if r.rand() < 0.14:
        kant = r.choice(list(straat))
        g = Gevel(kant, *floors[0][2])
        x_, z_ = g.p(g.u2 - 1, 2)
        _ketel(W, x_, z_, y0, r, UIT[kant])
    if nf >= 5 and r.rand() < 0.35:
        kant = r.choice(["w", "o"])
        g = Gevel(kant, *gb)
        _liftschacht(W, g, g.u1 + 1, y0, top, r)
    if hoek:
        wo = [k for k in straat if k in "wo"] or ["o"]
        kant = r.choice(wo)
        g = Gevel(kant, *floors[0][2])
        v = r.rand()
        if v < 0.35:
            _aanbouw(W, g, g.u1 + 1, y0, r)
        elif v < 0.6:
            _buitentrap(W, g, g.u1 + 1, y0, floors[1][0], r)
        if r.rand() < 0.4:
            bb = floors[-1][2]
            cx = bb[2] if kant == "o" else bb[0]
            cz = bb[3] if "s" in straat else bb[1]
            _torentje(W, cx, cz, floors[1][0], top + 2 + int(r.randint(0, 4)), r)
    # dak
    ux1, uz1, ux2, uz2 = floors[-1][2]
    soort = dak or r.choice(["zadel", "plat", "mansarde"], p=[0.45, 0.35, 0.2])
    if terras is not None:
        soort = "plat" if terras else soort
    dk = r.choice(DAKKOPER)
    if terug:
        pb = floors[-2][2]
        plat_dak(W, pb[0], pb[1], pb[2], uz1 - 1, floors[-1][0], r, stijl)
    if soort == "plat":
        plat_dak(W, ux1, uz1, ux2, uz2, top, r, stijl)
        if terras:
            VB.dakterras(W, ux1 + 1, uz1 + 1, ux2 - 1, uz2 - 1, top + 1, r)
    else:
        if soort == "mansarde":
            doos(W, ux1, top, uz1, ux2, top + 2, uz2, dk)
            for kant in ("n", "s", "w", "o"):
                g = Gevel(kant, ux1, uz1, ux2, uz2)
                for u in range(g.u1 + 2, g.u2 - 1, 3):
                    g.zet(W, u, top + 1, 0, "glas")
                    g.zet(W, u, top + 1, -1, "raamlicht" if r.rand() < 0.6 else "zwart")
                    g.zet(W, u, top + 2, 1, plaat(dk))
            top += 3
        zadeldak(W, ux1, uz1, ux2, uz2, top, dk, mat, r)
    if schoorsteen:
        for i in range(1 + r.randint(3)):
            sx = int(r.randint(ux1 + 1, max(ux1 + 2, ux2)))
            sz = int(r.randint(uz1 + 1, max(uz1 + 2, uz2)))
            sh = top + (uz2 - uz1) // 2 + 1 + r.randint(6)
            doos(W, sx, top, sz, sx + (1 if r.rand() < 0.3 else 0), sh, sz, "baksteen")
            zet(W, sx, sh - 2, sz, "kkoper2")
            zet(W, sx, sh + 1, sz, r.choice(["rooster", "kkoper2",
                                             "minecraft:decorated_pot[facing=north,cracked=false,waterlogged=false]"]))
            if r.rand() < 0.22:
                stoom(W, sx, sh + 1, sz, n=5, h=8 + r.randint(6), seed=i, dik=0.7)
    if pijpen:
        for i in range(r.randint(1, 4)):
            kant = r.choice(list(straat))
            g = Gevel(kant, *floors[0][2])
            u = int(r.randint(g.u1, g.u2 + 1))
            yy = int(r.randint(y0 + 3, max(y0 + 4, floors[1][0] + 2)))
            x, z = g.p(u, 1)
            if r.rand() < 0.5:
                pijp(W, [(x, y0, z), (x, yy, z)], k=r.choice(["koper1", "koper2", "koper"]))
                xi, zi = g.p(u, 0)
                zet(W, xi, yy, zi, "beitel")
            else:
                x2_, z2_ = g.p(min(g.u2, u + 4), 1)
                pijp(W, [(x, y0 + 1, z), (x, yy, z), (x2_, yy, z2_)], k=r.choice(["koper1", "koper2", "koper3"]), elke=5)
    if gezicht or (r.rand() < 0.1 and (x2 - x1) >= 6):
        guhgezicht(W, (x1 + x2) // 2, top - 3, floors[-1][2][3] + 1, (0, 1), s=0.8)


def zadeldak(W, x1, z1, x2, z2, top, dk, gevel, r):
    langs_x = (x2 - x1) >= (z2 - z1)
    span = (z2 - z1) if langs_x else (x2 - x1)
    half = span // 2 + 1
    for i in range(half + 1):
        y = top + i
        if langs_x:
            za, zb = z1 - 1 + i, z2 + 1 - i
            if za > zb:
                break
            if za == zb:
                doos(W, x1 - 1, y, za, x2 + 1, y, za, plaat(dk))
                break
            doos(W, x1 - 1, y, za, x2 + 1, y, za, trap(dk, "south"))
            doos(W, x1 - 1, y, zb, x2 + 1, y, zb, trap(dk, "north"))
            if zb - za > 1:
                doos(W, x1, y, za + 1, x2, y, zb - 1, gevel)
        else:
            xa, xb = x1 - 1 + i, x2 + 1 - i
            if xa > xb:
                break
            if xa == xb:
                doos(W, xa, y, z1 - 1, xa, y, z2 + 1, plaat(dk))
                break
            doos(W, xa, y, z1 - 1, xa, y, z2 + 1, trap(dk, "east"))
            doos(W, xb, y, z1 - 1, xb, y, z2 + 1, trap(dk, "west"))
            if xb - xa > 1:
                doos(W, xa + 1, y, z1, xb - 1, y, z2, gevel)
    # dakkapellen
    if span >= 6 and r.rand() < 0.6:
        n = 1 + ((x2 - x1 if langs_x else z2 - z1) >= 9)
        for k in range(n):
            if langs_x:
                mx = x1 + 2 + k * ((x2 - x1) // 2)
                for zz, f, d in ((z2, "north", 1), (z1, "south", -1)):
                    doos(W, mx - 1, top, zz - d, mx + 1, top + 2, zz, gevel)
                    zet(W, mx, top + 1, zz, "glas")
                    zet(W, mx, top + 1, zz - d, "raamlicht")
                    doos(W, mx - 1, top + 3, zz - d, mx + 1, top + 3, zz, plaat(dk))
            else:
                mz = z1 + 2 + k * ((z2 - z1) // 2)
                for xx, d in ((x2, 1), (x1, -1)):
                    doos(W, xx - d, top, mz - 1, xx, top + 2, mz + 1, gevel)
                    zet(W, xx, top + 1, mz, "glas")
                    zet(W, xx - d, top + 1, mz, "raamlicht")
                    doos(W, xx - d, top + 3, mz - 1, xx, top + 3, mz + 1, plaat(dk))
    # nokversiering: een koperen windvaantje of bliksemafleider
    if r.rand() < 0.4:
        if langs_x:
            zet(W, (x1 + x2) // 2, top + half + 1, (z1 + z2) // 2, staaf("y"))
        else:
            zet(W, (x1 + x2) // 2, top + half + 1, (z1 + z2) // 2, staaf("y"))
