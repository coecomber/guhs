"""Zone 9 "Het Opengeslagen Boek": builds the whole land and writes tiles tx 87..98, tz -26..-14.

    python tools/vadsrijk/zone9/maak9.py [--uit map] [--npz] [--geen-tegels] [--zonder talen,legger,groen] [--opnieuw]

One window (768 x 250 x 832 cells, ~0.35 GB + the touched mask) in one process; takes guhs_vw_tools/tegels.lock.
  plan9.land()                   heights, water, letters, paths, ink      -> columns
  sprookje_01..13, boekenlegger  (geb1-4) bouw(W, middle x, y, middle z)
  decor9                         the fixed cardboard scenery of 02-07, 11-13
  land9                          bridges, inkpot + quill, E, cliffs, ear, lamps, spots; margebos; green
  ankers9.json                   -> poi9.py
After the tiles: verbind, vrijpad, verbind (stapjes.py skips zone 9: everything here is made in half steps, loopcheck9.py proves it).
"""
import argparse
import ctypes
import hashlib
import importlib
import json
import os
import pickle
import sys
import time

import numpy as np
from scipy import ndimage

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.abspath(os.path.join(VR, "..", ".."))
for _p in (os.path.join(VR, "zone8", "kit"), HIER, VR, os.path.join(VR, "vasteland"), os.path.join(VR, "stadsleven")):
    if _p not in sys.path:
        sys.path.append(_p)
import adapter as A  # noqa: E402
import plan9 as P9  # noqa: E402
import rvorm as F  # noqa: E402
import decor9 as DC  # noqa: E402
import land9 as LD  # noqa: E402
from adapter import Mix, hash3, vnoise  # noqa: E402

UIT = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "tegels")
CACHE = os.path.join(VR, "_cache")
ANKERS = os.path.join(HIER, "ankers9.json")
LIJSTEN = os.path.join(HIER, "lijsten9.json")
Y1, Y2 = 0, 250
ZANDMIX = Mix(("sand", 60), ("sandstone", 4), ("gravel", 12), ("smooth_sandstone", 3), seed=3, vlek=6)
LEER = Mix(("red_terracotta", 14), ("mangrove_planks", 2), ("red_concrete", .6), seed=6, vlek=3)
KRUL = Mix(("guhs:pastelbaksteen_framboos", 2), ("moss_block", 1), seed=2, vlek=5)
TABK = [None] + ["guhs:pleister_" + q[4] for q in P9.OPGANGEN]


def log(*a):
    print(time.strftime("%H:%M:%S"), "z9", *a, flush=True)


_vol = A.vol_blok


def vol_blok(s):
    """The paper blocks are full opaque cubes (so the inside of the pages is hollowed out)."""
    n = s.split("[")[0]
    if n.startswith("guhs:vr_z9_"):
        return n.split("vr_z9_")[1] in ("papiergras", "inktletter", "papier", "lint")
    return _vol(s)


A.vol_blok = vol_blok


def plan(opnieuw=False):
    pad = os.path.join(CACHE, "z9_plan.pkl")
    h = hashlib.sha256()
    for f in ("plan9.py", "letters9.json", "boekenlegger.py"):
        h.update(open(os.path.join(HIER, f), "rb").read())
    sleutel = h.hexdigest()
    if os.path.exists(pad) and not opnieuw:
        s, p = pickle.load(open(pad, "rb"))
        if s == sleutel:
            return p
    p = P9.land(log)
    os.makedirs(CACHE, exist_ok=True)
    pickle.dump((sleutel, p), open(pad, "wb"), protocol=4)
    return p


def gras(k):
    return "guhs:vr_z9_papiergras[kleur=%s]" % k


def vul(W, P):
    """All columns: the mainland outside, massive paper under the pages, leather under the cover."""
    import plan_vl as PL
    X, Z = P.X, P.Z
    xi, zi = np.floor(X).astype(int), np.floor(Z).astype(int)
    top, half, mt = P.top, P.half, P.mat
    yi = top - 1
    vl = np.array([W.id(q) for q in PL.OPP], np.uint16)
    on = np.array([W.id(PL.ONDER[q.split(":")[1]]) for q in PL.OPP], np.uint16)
    buiten = ~P.blad & ~P.kaft
    # the mainland's surface on the edges and where nothing of mine changed it; my own green nearer the book (dithered)
    eigen = np.where(P.basis["soort"] == 1, P.basis["opp"], P.basis["oppd"])
    meng = A.glad(0, 46, P.randd + 14 * vnoise(X, Z, 24, 31)) * (P.randd > 1)
    opp_i = np.where(hash3(X, 0 * X, Z, 32) > meng, P.basis["opp"], eigen)
    opp_i = np.where((P.rf < 34 + 18 * vnoise(X, Z, 22, 41)) & (P.basis["soort"] != 1) & (P.randd > 4), PL.O["grass_block"], opp_i)
    opp_i = np.where((opp_i == PL.O["calcite"]) & (P.randd > 14 + 12 * vnoise(X, Z, 9, 43)), PL.O["grass_block"], opp_i)
    opp = vl[opp_i]
    onder = on[opp_i]
    z_ = np.asarray(ZANDMIX.ids(W, xi, yi, zi)).astype(np.uint16)
    q = (mt == P9.ZAND) & (P.randd > 1)
    opp = np.where(q, z_, opp)
    onder = np.where(q, W.id("sand"), onder)
    padm = np.asarray(F.PAD.ids(W, xi, yi, zi)).astype(np.uint16)
    opp = np.where(mt == P9.WEG, padm, opp)
    onder = np.where(mt == P9.WEG, W.id("dirt"), onder)
    T = np.array([W.id(gras(k)) for k in P9.TINTEN], np.uint16)
    pid = W.id(LD.PAPIER)
    opp = np.where(mt == P9.GRAS, T[P.tint], opp)
    opp = np.where(mt == P9.PAPIER, pid, opp)
    opp = np.where(mt == P9.LETTER, W.id("guhs:vr_z9_inktletter[licht=false]"), opp)
    opp = np.where(mt == P9.PADM, padm, opp)
    opp = np.where(np.isin(mt, (P9.LIJST, P9.GOUD, P9.LINTR)), np.asarray(LD.GOUD.ids(W, xi, yi, zi)), opp)
    opp = np.where(mt == P9.KRUL, np.asarray(KRUL.ids(W, xi, yi, zi)), opp)
    opp = np.where((mt == P9.LINTM) | P.lintval, W.id("guhs:vr_z9_lint"), opp)
    leer = np.asarray(LEER.ids(W, xi, yi, zi)).astype(np.uint16)
    opp = np.where(mt == P9.LEER, leer, opp)
    opp = np.where(mt == P9.DUIM, W.id("guhs:vr_z9_inktletter[licht=false]"), opp)
    for n in range(1, len(TABK)):
        opp = np.where((mt == P9.TAB) & (P.tab == n), W.id(TABK[n]), opp)
    opp = np.where(P.inkrand & np.isin(mt, (P9.GRAS, P9.PAPIER)), pid, opp)
    opp = np.where(half & np.isin(mt, (P9.GRAS, P9.PAPIER, P9.LETTER, P9.DUIM)), pid, opp)      # under a slab: paper (a letter column has ONE letter block)
    opp = opp.astype(np.uint16)
    onder = onder.astype(np.uint16)
    boek = P.blad | P.kaft
    steen = W.id("stone")
    lint = W.id("guhs:vr_z9_lint")
    nd = np.maximum(0, top - np.minimum.reduce([np.roll(top, 1, 0), np.roll(top, -1, 0), np.roll(top, 1, 1), np.roll(top, -1, 1)]))
    # lines in the page edges: some leaves are a little darker (only where a cliff shows them)
    streep = [W.id("guhs:vr_z9_papier[as=z]"), W.id("guhs:vr_z9_papier[as=x]"), W.id("smooth_sandstone")]
    kops = (np.abs(P.V) - P9.PH) > (np.abs(P.U) - P9.PB)
    golf = np.floor(vnoise(X, Z, 40, 12) * 2.4 + .5).astype(int)
    for j in range(W.s[1]):
        y = W.o[1] + j
        m = y < top
        if not m.any():
            break
        laag = W.v[:, j, :]
        laag[m] = steen
        b = m & (y >= top - 4) & buiten
        laag[b] = onder[b]
        if y >= 60:
            b = m & P.blad
            laag[b] = pid
            zicht = b & (top - y <= nd) & (y < top - 1)
            laag[zicht & P.lintval] = lint
            zicht &= ~P.lintval
            if zicht.any():
                r = (y + golf) % 6
                laag[zicht & (r == 2) & (hash3(np.floor(np.where(kops, X, Z) / 13), y, 0 * X, 15) < .3)] = streep[2]
                q = zicht & (r == 5) & (hash3(np.floor(np.where(kops, X, Z) / 9), y, 0 * X, 14) < .7)
                laag[q & kops] = streep[0]
                laag[q & ~kops] = streep[1]
            k = m & P.kaft
            laag[k] = leer[k]
        elif y >= 56:
            laag[m & P.kaft] = leer[m & P.kaft]
        o = m & (y == top - 1)
        laag[o] = opp[o]
        laag[m & (mt == P9.TAB) & (y >= P9.KAFT)] = 0
        for n in range(1, len(TABK)):
            q = m & (mt == P9.TAB) & (P.tab == n) & (y >= P9.KAFT)
            laag[q] = W.id(TABK[n])
        w = (P.water > 0) & (y >= top) & (y <= 62)
        laag[w] = W.id(LD.WATER)
        ink = (P.ink > 0) & (y == P.ink)
        laag[ink] = W.id(LD.WATER)
        ink = (P.ink > 0) & (y == P.ink - 1)
        laag[ink] = W.id("black_concrete")
    # half blocks
    ii, kk = np.nonzero(half)
    pl = {P9.GRAS: None, P9.PAPIER: LD.PAPIER_P, P9.LETTER: "guhs:vr_z9_inktletter_plaat[licht=false,type=bottom,waterlogged=false]", P9.PADM: F.plaat("mud_brick"), P9.WEG: F.plaat("mud_brick"),
          P9.LINTM: "guhs:vr_z9_lint_plaat[type=bottom,waterlogged=false]", P9.LINTR: LD.GOUD_P, P9.LIJST: LD.GOUD_P, P9.GOUD: LD.GOUD_P, P9.KRUL: F.plaat("guhs:pastelbaksteen_framboos_plaat"),
          P9.LEER: F.plaat("mangrove"), P9.DUIM: "guhs:vr_z9_inktletter_plaat[licht=false,type=bottom,waterlogged=false]", P9.NATUUR: F.plaat("guhs:pastelbaksteen_pistache_plaat")}
    for i, k in zip(ii, kk):
        m = int(mt[i, k])
        j = top[i, k] - W.o[1]
        if m == P9.GRAS:
            s = "guhs:vr_z9_papiergras_plaat[kleur=%s,type=bottom,waterlogged=false]" % P9.TINTEN[P.tint[i, k]]
        elif m == P9.TAB:
            s = F.plaat(TABK[P.tab[i, k]] + "_plaat")
        elif m == P9.NATUUR:
            s = "moss_carpet"
            s = "guhs:vr_z9_papiergras_sprietplaat[kleur=mint,waterlogged=false]" if hash3(i, 0, k, 3) < .5 else "guhs:vr_z9_papiergras_plaat[kleur=mint,type=bottom,waterlogged=false]"
        elif m == P9.ZAND:
            s = "sandstone_slab[type=bottom,waterlogged=false]"
        else:
            s = pl[m]
        W.v[i, j, k] = W.id(s)


def bouw(P, zonder=()):
    t0 = time.time()

    def stap(n):
        log("%5.0f s %s" % (time.time() - t0, n))
    W = A.Venster(P9.X1, P9.Z1, P9.X2, P9.Z2, Y1, Y2)
    vul(W, P)
    stap("kolommen")
    W.spoor()
    if "talen" not in zonder:
        for (k, nr, x, y, z, r, t) in P9.TALEN:
            importlib.import_module("sprookje_%02d" % nr).bouw(W, x, y, z)
            stap("%02d %s" % (nr, k))
        DC.alles(W, P9.TALEN, P.letter, log)
        stap("decors")
    if "legger" not in zonder:
        import boekenlegger
        boekenlegger.bouw(W, P9.LEGGER[0], P9.LEGGER[1], P9.LEGGER[2])
        stap("legger")
    LD.bruggen(W, P)
    LD.letter_e(W, P)
    LD.kliffen(W, P)
    LD.rug(W, P)
    LD.ezelsoor(W, P)
    LD.inktpot(W, P)
    LD.kampvuur(W, P, P9.POTVUUR[0], P9.POTVUUR[1], "z9_kampvuur_inktpot", "campfire by the inkpot")
    LD.kampvuur(W, P, P9.NOORDVUUR[0], P9.NOORDVUUR[1], "z9_kampvuur_noordlint", "campfire at the head of the ribbon")
    LD.borden(W, P)
    LD.losse_plekken(W, P)
    n = LD.nl_lampen(W, P)
    stap("%d lampen, %d blokken van het niemandsland" % (LD.oplichten(W, P), n))
    if "legger" not in zonder:
        import margebos
        margebos.bouw(W, letters=lambda x, z: bool(P.letter[int(x) - P9.X1, int(z) - P9.Z1]))
        stap("margebos")
    kanaal(W, P)
    schoon(W, P)
    bezet = W._raak[0].any(axis=1)
    P.bezet = bezet
    if "groen" not in zonder:
        stap("%d bomen" % LD.bomen(W, P, bezet))
        stap("%d bomen buiten" % LD.buitenland(W, P, bezet))
        LD.beekgroen(W, P)
        LD.sprieten(W, P, log)
        stap("groen")
    decorblokken(W)
    andere_slices(W)
    letterproef(W, P)
    stap("klaar")
    return W


def kanaal(W, P):
    """The little canal of 09 (z -1128..-1123): from the box's east edge to the brook, water level with it."""
    for z in range(-1128, -1122):
        for x in range(5926, 5940):
            if P.Db[x - P9.X1, z - P9.Z1] <= P.beekr[x - P9.X1, z - P9.Z1]:
                break
            for y in (59, 60, 61, 62):
                W.zet(x, y, z, LD.WATER if y > 59 else "sand")
            for y in (63, 64, 65, 66):
                W.zet(x, y, z, None)
    for z in (-1129, -1122):                                              # firm banks
        for x in range(5926, 5936):
            if W.get(x, 62, z).startswith("minecraft:air"):
                W.zet(x, 62, z, "sand")


def schoon(W, P):
    """Nothing but air for 3 blocks over a letter, a path, the ribbon and a road (leaves and plants of a builder beside it); letters stay."""
    blad = np.array(["leaves" in s or "bladeren" in s or "short_grass" in s or s.endswith(":fern") or "tulip" in s for s in W.pal])
    ii, kk = np.nonzero(np.isin(P.mat, (P9.LINTM, P9.LINTR, P9.WEG, P9.PADM)))
    for dy in range(0, 4):
        j = P.top[ii, kk] + dy - W.o[1] + (P.half[ii, kk] & (dy == 0))
        v = W.v[ii, j, kk]
        q = blad[v]
        W.v[ii[q], j[q], kk[q]] = 0


KIJK = {0: "south", 90: "west", 180: "north", 270: "east"}


def decorblokken(W):
    """The empty blocks of slice decor9 that draw per viewer: decor, board, dog-ear, mirror water. No collision, no item."""
    n = 0

    def zet(p, s):
        W.zet(*p, s)
        return 1
    for nr in range(1, 14):
        a = W.ankers["z9_%02d_decor" % nr]["p"]
        if not W.leeg(*a):
            log("decoranker %02d bezet:" % nr, W.get(*a))
        n += zet(a, "guhs:vr_z9_decor[nr=%d]" % nr)
        b = W.ankers["z9_%02d_slotbord" % nr]
        x, y, z = b["p"]
        f = "east" if nr == 9 else "south"                                # (all boards read from the south; 09 is turned a quarter)
        for d in (-1, 1):                                                 # 2.5 wide: one free cell on both sides
            q = (x + d, y, z) if f == "south" else (x, y, z + d)
            for e in (0, 1):
                s = W.get(q[0], q[1] + e, q[2])
                if any(w in s for w in ("spriet", "grass", "tulip", "papiertje", "poppy", "daisy", "dandelion", "allium", "bluet", "fern", "cornflower", "lily_of", "rose")):
                    W.zet(q[0], q[1] + e, q[2], None)
                elif not s.endswith(":air"):
                    log("slotbord %02d: %s naast het bord" % (nr, s), q)
        if not W.leeg(x, y, z):
            log("slotbord %02d op:" % nr, W.get(x, y, z))
        n += zet((x, y, z), "guhs:vr_z9_slotbord[facing=%s,nr=%d]" % (f, nr))
    n += zet(W.ankers["z9_ezelsoor"]["p"], "guhs:vr_z9_ezelsoor")
    log("spiegel: onder", W.get(5906, 62, -1117), "hier", W.get(5906, 63, -1117))
    n += zet((5906, 63, -1117), "guhs:vr_z9_spiegel")
    log("decorblokken", n)


def andere_slices(W):
    """Blocks of other slices, placed by their own lists once they are merged (spelen9: spelplek9; figuren9: dingen9_plek)."""
    try:
        import spelplek9
        spelplek9.plaats(W, {k: dict(p=v["p"], yaw=v["yaw"]) for k, v in W.ankers.items()}, log)
    except ImportError:
        log("spelplek9 is er nog niet (slice spelen9)")
    try:
        import dingen9_plek
        n = weg = 0
        for (x, y, z, s) in dingen9_plek.plaatsen({k: tuple(v["p"]) + (v["yaw"],) for k, v in W.ankers.items()}, W.beweging, W.get):
            W.zet(x, y, z, None if s == "minecraft:air" else s)
            n, weg = n + (s != "minecraft:air"), weg + (s == "minecraft:air")
        log("dingen9_plek: %d dingen, %d invallers weg" % (n, weg))
    except ImportError:
        log("dingen9_plek is er nog niet (slice figuren9)")


def letterproef(W, P):
    """Every one of the 19,499 letter columns still shows its letter block, and nothing stands on it."""
    L = np.array([s.startswith("guhs:vr_z9_inktletter") for s in W.pal])
    ii, kk = np.nonzero(P.letter)
    j = P.top[ii, kk] - W.o[1] - 1 + P.half[ii, kk]
    ok = L[W.v[ii, j, kk]]
    lucht = W.v[ii, j + 1, kk] == 0
    log("letters: %d kolommen, %d met letterblok, %d vrij erboven" % (len(ii), ok.sum(), lucht.sum()))
    for q in np.nonzero(~ok | ~lucht)[0][:12]:
        log("   letter mis", ii[q] + P9.X1, int(j[q]) + W.o[1], kk[q] + P9.Z1, W.pal[W.v[ii[q], j[q], kk[q]]], W.pal[W.v[ii[q], j[q] + 1, kk[q]]])
    P.letters_goed = int((ok & lucht).sum())


def tegels():
    return [(tx, tz) for tx in range(P9.TX0, P9.TX1 + 1) for tz in range(P9.TZ0, P9.TZ1 + 1)]


SLOT = os.path.abspath(os.path.join(ROOT, "..", "guhs_vw_tools", "tegels.lock"))


def slot(pak):
    """The machine-wide lock of the heavy tile generators."""
    if not os.path.isdir(os.path.dirname(SLOT)):
        return
    if pak:
        while os.path.exists(SLOT):
            print("wacht op tegels.lock:", open(SLOT, errors="replace").read().strip(), flush=True)
            time.sleep(20)
        open(SLOT, "w").write("zone9 maak9 %d" % os.getpid())
    elif os.path.exists(SLOT) and "zone9 maak9 %d" % os.getpid() in open(SLOT, errors="replace").read():
        os.remove(SLOT)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--uit", default=UIT)
    ap.add_argument("--npz", action="store_true")
    ap.add_argument("--geen-tegels", action="store_true")
    ap.add_argument("--zonder", default="")
    ap.add_argument("--opnieuw", action="store_true")
    a = ap.parse_args()
    try:
        ctypes.windll.kernel32.SetPriorityClass(ctypes.windll.kernel32.GetCurrentProcess(), 0x4000)
    except Exception:
        pass
    slot(True)
    try:
        _main(a)
    finally:
        slot(False)


def _main(a):
    P = plan(a.opnieuw)
    W = bouw(P, set(a.zonder.split(",")))
    with open(ANKERS, "w", encoding="utf-8", newline="") as f:
        json.dump({k: [[int(q) for q in v["p"]], v["yaw"], v["wat"]] for k, v in sorted(W.ankers.items())}, f, ensure_ascii=False, indent=0)
    d = A.lijsten(W)
    d.pop("ankers")
    with open(LIJSTEN, "w", encoding="utf-8", newline="") as f:
        json.dump(d, f, ensure_ascii=False, default=lambda q: q.item() if hasattr(q, "item") else str(q))
    if a.npz:
        os.makedirs(CACHE, exist_ok=True)
        pad = os.environ.get("Z9_NPZ") or os.path.join(CACHE, "z9_wereld.npz")
        np.savez(pad + ".nieuw.npz", v=W.v, pal=np.array(W.pal), o=np.array(W.o), b=np.array(W.o))
        os.replace(pad + ".nieuw.npz", pad)                              # (another slice may be reading the old one)
        log("npz")
    if not a.geen_tegels:
        W._raak[0] = None
        A.maak_tegels(W, a.uit, tegels=tegels(), na=False)
        del W
        if a.uit == UIT:                                                  # the return portal of De Boekenlegger (same pass as every zone)
            import terugportalen
            terugportalen.main(["--stad", "z9_boekenlegger"])
        if os.environ.get("GUHS_VERBIND_LATER") != "1":
            import verbind
            import vrijpad
            verbind.naloop(tegels(), a.uit, praat=False, werkers=2)
            if a.uit == UIT:
                vrijpad.naloop(tegels())
                verbind.naloop(tegels(), a.uit, praat=False, werkers=2)


if __name__ == "__main__":
    main()
