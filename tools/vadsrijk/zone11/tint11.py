"""Zone 11 Het Keizerrijk (slice kleur): turn the vanilla ground / plants / plaster / roofs / pipes of the zone-11 tiles into the tint blocks
of layer A (BOUWPLAN11 4.2), each with the right `ring` (1-4 by position, 5 = the Burcht and the Schaal), so they are grey for a viewer until
his ring is freed. Run it as the LAST step of a land generator (after its tiles are written); a rerun is harmless (tint blocks stay tint
blocks; the ring is set again from the position).

    python tools/vadsrijk/zone11/tint11.py                 # every zone-11 tile (tx 85..106, tz -63..-40)
    python tools/vadsrijk/zone11/tint11.py --tegels 95_-50 96_-50 [--droog]
    from tools: import tint11; tint11.tint(tegels=[(95, -50)], droog=False)

What becomes what (only zone 11's OWN columns: the land plan's `mine` mask, plan11.laad() = tools/vadsrijk/_cache/z11_plan.npz, which
already leaves out the mountain, the river bank, the sea and every column the zone-10 slices built on; no plan = nothing is written;
tiles with entities are skipped and reported):
  grass_block                                    -> vr_zone11_gras
  dirt, coarse_dirt, rooted_dirt, farmland, mud, podzol (only where it is seen: a side touches air or a non-full block)
                                                 -> vr_zone11_aarde
  every *_leaves (not azalea)                    -> vr_zone11_blad
  poppy, *_tulip, torchflower -> vorm 0 (pink tulip); dandelion, oxeye_daisy, azure_bluet, sunflower -> 1 (yellow daisy);
  allium, lilac, peony -> 2 (white ball); lily_of_the_valley, blue_orchid, cornflower -> 3 (blue bells); the top half of a tall flower goes
                                                 -> vr_zone11_bloem[vorm]
  wheat -> 0, carrots -> 1, potatoes -> 2, beetroots -> 3     -> vr_zone11_gewas[vorm]   (no more growing: crops tick, these do not)
  <colour>_concrete except light_gray / gray      -> vr_zone11_verf[kleur]: build a house in its FREED colour, it is grey until freed
                                                    (white 13, pink 0, red 1, yellow 2, blue 3, lime 4, green 4, purple 5, orange 6,
                                                    light_blue 9, cyan 8, magenta 11, brown 12, black 14)
  roof stairs / slabs of brick -> kleur 0 (red), cherry 1 (pink), nether_brick / red_nether_brick 2 (dark red), acacia 3 (orange),
  bamboo 4 (yellow), prismarine 5 (blue), mossy_cobblestone 6 (green), deepslate_tile 7 (brown; the black roofs of Grauwhoven)
                                                 -> vr_zone11_dak / vr_zone11_dak_plaat[kleur] (facing/half/shape or type kept)
  light_gray_concrete outside the bowl (r >= 121; the bowl's floor is light grey concrete too)
                                                 -> vr_zone11_leiding (the Vadsleidingen; the gray_concrete bands stay vanilla)
The ring is the plan's ring = vorm11.ring_van (read only): walls 1-3 with their wobble, 5 = r <= 156 or the throne castle's box.
"""
import argparse
import gzip
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
VR = os.path.dirname(HIER)
ROOT = os.path.abspath(os.path.join(VR, "..", ".."))
for _p in (HIER, VR, os.path.join(VR, "audit"), os.path.join(VR, "wereld"), os.path.join(VR, "zone10")):
    if _p not in sys.path:
        sys.path.insert(0, _p)
import tegellezer as TL  # noqa: E402
import nbtsnel  # noqa: E402

TEGELS = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "tegels")
TX0, TX1, TZ0, TZ1 = 85, 106, -63, -40
C = (6380, -3640)
R_KOM = 121

BLOEM = {"poppy": 0, "red_tulip": 0, "pink_tulip": 0, "orange_tulip": 0, "white_tulip": 0, "torchflower": 0,
         "dandelion": 1, "oxeye_daisy": 1, "azure_bluet": 1, "sunflower": 1,
         "allium": 2, "lilac": 2, "peony": 2,
         "lily_of_the_valley": 3, "blue_orchid": 3, "cornflower": 3}
GEWAS = {"wheat": 0, "carrots": 1, "potatoes": 2, "beetroots": 3}
VERF = {"white": 13, "pink": 0, "red": 1, "yellow": 2, "blue": 3, "lime": 4, "green": 4, "purple": 5, "orange": 6, "light_blue": 9,
        "cyan": 8, "magenta": 11, "brown": 12, "black": 14}
DAK = {"brick": 0, "cherry": 1, "nether_brick": 2, "red_nether_brick": 2, "acacia": 3, "bamboo": 4, "prismarine": 5, "mossy_cobblestone": 6,
       "deepslate_tile": 7}
AARDE = ("dirt", "coarse_dirt", "rooted_dirt", "farmland", "mud", "podzol")
VOL_NIET = ("air", "_stairs", "_slab", "_wall", "_fence", "glass", "pane", "bars", "chain", "lantern", "campfire", "leaves", "water", "lava",
            "flower", "grass", "fern", "_tulip", "poppy", "dandelion", "door", "trapdoor", "carpet", "torch", "sign", "rail", "wheat", "carrots",
            "potatoes", "beetroots", "vr_zone11_bloem", "vr_zone11_gewas", "vr_zone11_blad", "button", "plate", "petals")


# ------------------------------------------------------------------------------------------------ the land plan (read only)
def plan():
    """(ring per column 0..5, x0, z0) from the land slice's plan: 0 = not zone 11's own column. None when the plan cannot be loaded."""
    try:
        import plan11 as PL
        p = PL.laad()
        return np.where(p["mine"], p["ring"], 0).astype(np.int8), int(p["x0"]), int(p["z0"])
    except Exception as e:   # (no cache and no zone-10 plan to build it from)
        print(f"tint11: no land plan ({e})")
        return None


def ring_op(pl, gx, gz):
    """ring 0..5 of world columns gx/gz (arrays) from the plan; 0 outside it."""
    ring, x0, z0 = pl
    i, k = gx - x0, gz - z0
    ok = (i >= 0) & (i < ring.shape[0]) & (k >= 0) & (k < ring.shape[1])
    out = np.zeros(len(gx), np.int8)
    out[ok] = ring[i[ok], k[ok]]
    return out


def r_van(gx, gz):
    return np.hypot(gx + .5 - C[0], gz + .5 - C[1])


# ------------------------------------------------------------------------------------------------ state mapping
def splits(s):
    naam, _, rest = s.partition("[")
    props = {}
    if rest:
        for kv in rest.rstrip("]").split(","):
            k, v = kv.split("=")
            props[k] = v
    return naam, props


def doel(s):
    """(kind, props without ring, needs exposure, pipe) for a vanilla state, or None."""
    naam, props = splits(s)
    if not naam.startswith("minecraft:"):
        if naam.startswith("guhs:vr_zone11_") and "ring" in props:
            soort = naam[len("guhs:vr_zone11_"):]
            if soort == "decor":
                return None
            rest = {k: v for k, v in props.items() if k != "ring"}
            return soort, rest, False, False
        return None
    n = naam[10:]
    if n == "grass_block":
        return "gras", {}, False, False
    if n in AARDE:
        return "aarde", {}, True, False
    if n.endswith("_leaves") and "azalea" not in n:
        return "blad", {}, False, False
    if n in BLOEM:
        return ("bloem", {"vorm": str(BLOEM[n])}, False, False) if props.get("half", "lower") == "lower" else ("weg", {}, False, False)
    if n in GEWAS:
        return "gewas", {"vorm": str(GEWAS[n])}, False, False
    if n == "light_gray_concrete":
        return "leiding", {}, False, True
    if n.endswith("_concrete") and n[:-9] in VERF:
        return "verf", {"kleur": str(VERF[n[:-9]])}, False, False
    for mat, k in DAK.items():
        if n == mat + "_stairs":
            keep = {kk: props[kk] for kk in ("facing", "half", "shape", "waterlogged") if kk in props}
            keep["waterlogged"] = "false"
            return "dak", dict(keep, kleur=str(k)), False, False
        if n == mat + "_slab":
            return "dak_plaat", {"type": props.get("type", "bottom"), "waterlogged": "false", "kleur": str(k)}, False, False
    return None


def _entities(pad):
    data = gzip.decompress(open(pad, "rb").read())
    P = TL._P(data)
    P.rd(">B")
    P.rstr()
    while True:
        t = P.rd(">B")
        if t == 0:
            return 0
        k = P.rstr()
        if k == "entities" and t == 9:
            P.rd(">B")
            return P.rd(">i")
        P.payload(t)


def _nbt(pad):
    import verbind as VB
    return VB._Tegels(os.path.dirname(pad)).nbt(tuple(int(v) for v in os.path.basename(pad)[2:-4].split("_")))


# ------------------------------------------------------------------------------------------------ the pass
def tint_tegel(tx, tz, pl, droog=False, log=print):
    pad = os.path.join(TEGELS, f"t_{tx}_{tz}.nbt")
    if not os.path.exists(pad):
        return 0
    palette, (xs, ys, zs, st) = TL.lees(pad)
    plan = [doel(s) for s in palette]
    if not any(plan):
        return 0
    if _entities(pad):
        log(f"  t_{tx}_{tz}: has entities, skipped (nbtsnel would drop them)")
        return 0
    gx, gz = xs + tx * 64, zs + tz * 64
    # zone 11's own columns only, with the plan's ring
    rg = ring_op(pl, gx, gz)
    kol = rg > 0
    # what is seen (for dirt): a side touching air / a non-full block
    vol = np.zeros((64, 320, 64), bool)
    nietvol = np.array([any(w in s for w in VOL_NIET) for s in palette], bool)
    ok = (ys >= 0) & (ys < 320)
    vol[xs[ok], ys[ok], zs[ok]] = ~nietvol[st[ok]]
    pv = np.pad(vol, 1, constant_values=True)
    gezien = ~(pv[:-2, 1:-1, 1:-1] & pv[2:, 1:-1, 1:-1] & pv[1:-1, :-2, 1:-1] & pv[1:-1, 2:, 1:-1] & pv[1:-1, 1:-1, :-2] & pv[1:-1, 1:-1, 2:])
    r = r_van(gx, gz)
    nieuw_pal = list(palette)
    pidx = {s: i for i, s in enumerate(nieuw_pal)}
    nst = st.copy()
    n = 0
    weg = np.zeros(len(xs), bool)
    for i, p in enumerate(plan):
        if not p:
            continue
        sel = (st == i) & kol
        if not sel.any():
            continue
        soort, props, bloot, buis = p
        if soort == "weg":   # the top half of a tall flower: gone (the lower half becomes the flower)
            weg |= sel
            n += int(sel.sum())
            continue
        if bloot:
            sel &= gezien[np.clip(xs, 0, 63), np.clip(ys, 0, 319), np.clip(zs, 0, 63)]
        if buis:
            sel &= r >= R_KOM
        for rr in (1, 2, 3, 4, 5):
            s2 = sel & (rg == rr)
            if not s2.any():
                continue
            pr = dict(props, ring=str(rr))
            state = f"guhs:vr_zone11_{soort}[" + ",".join(f"{k}={pr[k]}" for k in sorted(pr)) + "]"
            j = pidx.get(state)
            if j is None:
                j = pidx[state] = len(nieuw_pal)
                nieuw_pal.append(state)
            ch = s2 & (nst != j)
            n += int(ch.sum())
            nst[s2] = j
    if n == 0:
        return 0
    if not droog:
        keep = ~weg
        xs2, ys2, zs2, st2 = xs[keep], ys[keep], zs[keep], nst[keep]
        gebruikt, inv = np.unique(st2, return_inverse=True)
        pal = [splits(nieuw_pal[g]) for g in gebruikt]
        nbtsnel.schrijf(pad, (64, 320, 64), pal, xs2.astype(np.int32), ys2.astype(np.int32), zs2.astype(np.int32), inv.astype(np.int32),
                        _nbt(pad) or None)
    log(f"  t_{tx}_{tz}: {n} blocks{' (dry run)' if droog else ''}")
    return n


def tint(tegels=None, droog=False, log=print):
    """Converts the given tiles [(tx, tz)] (None = every zone-11 tile). Returns the number of blocks changed (-1: no land plan)."""
    pl = plan()
    if pl is None:
        log("tint11: without the land plan (tools/vadsrijk/zone11/plan11.py) nothing is tinted")
        return -1
    if tegels is None:
        tegels = [(tx, tz) for tx in range(TX0, TX1 + 1) for tz in range(TZ0, TZ1 + 1)]
    som = 0
    for tx, tz in tegels:
        som += tint_tegel(tx, tz, pl, droog, log)
    log(f"tint11: {som} blocks in {len(tegels)} tiles{' (dry run)' if droog else ''}")
    return som


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--tegels", nargs="*", help="tiles as tx_tz (default: every zone-11 tile)")
    ap.add_argument("--droog", action="store_true", help="count only, write nothing")
    a = ap.parse_args()
    t = None
    if a.tegels:
        t = [tuple(int(v) for v in s.split("_", 1)) for s in a.tegels]
    tint(t, a.droog)


if __name__ == "__main__":
    main()
