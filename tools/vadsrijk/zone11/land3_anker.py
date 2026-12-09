"""Zone 11 land3: the anchors of the story in ring III (VERHAAL11 4.3, 6.3, 7, 9; the verhaal slice's VERZOEK list), on the build.

Every anchor ends on a stand cell that is reached on foot from the Plein van de Wachtrij without jumping (the window's reach graph);
groups are spread by rule (the archive's requests and dossiers between the cabinets, the trail of hearts and the pink chalk arrows
along the streets, the colours by their houses, Krabbel's report sheets on the roof route, the Kinderbriefjes 15-21 where their texts
say they lie); the rest = the story's own relative spot (snapshot below) from our anchor, snapped.
"""
import math

import numpy as np

import land3_basis as LB
from land3_basis import X0, Z0, log
import land3_check as CK

NIET_SNAPPEN = ("zone11_kampvuur_", "zone11_loketbel", "zone11_plakemmer_", "zone11_vatting_3", "zone11_kleurkelder_winkel")

VERHAAL_REL = {   # snapshot of the story's relative spots in ring III (verhaal.json, 126-z11-verhaal): id -> [anchor, dx, dy, dz]
    "zone11_aangever_3": ["zone11_kleurkelder", 4, 0, -2], "zone11_aanvraag_1": ["zone11_stempelpaleis", -8, 0, -6],
    "zone11_aanvraag_10": ["zone11_stempelpaleis", 10, 0, -2], "zone11_aanvraag_11": ["zone11_stempelpaleis", 8, 0, -6],
    "zone11_aanvraag_12": ["zone11_stempelpaleis", 4, 0, -8], "zone11_aanvraag_2": ["zone11_stempelpaleis", -10, 0, -2],
    "zone11_aanvraag_3": ["zone11_stempelpaleis", -10, 0, 2], "zone11_aanvraag_4": ["zone11_stempelpaleis", -8, 0, 6],
    "zone11_aanvraag_5": ["zone11_stempelpaleis", -4, 0, 8], "zone11_aanvraag_6": ["zone11_stempelpaleis", 0, 0, 9],
    "zone11_aanvraag_7": ["zone11_stempelpaleis", 4, 0, 8], "zone11_aanvraag_8": ["zone11_stempelpaleis", 8, 0, 6],
    "zone11_aanvraag_9": ["zone11_stempelpaleis", 10, 0, 2], "zone11_aanvraag_een": ["zone11_stempelpaleis", -6, 0, -4],
    "zone11_beeld_keizer": ["zone11_wachtrijplein", 0, 0, -6], "zone11_bloem_3": ["zone11_wachtrijplein", -14, 0, -14],
    "zone11_brievenbus_1": ["zone11_wachtrijplein", 20, 0, 4], "zone11_brievenbus_2": ["zone11_loket", -6, 0, -6],
    "zone11_brievenbus_3": ["zone11_wachtrijplein", 28, 4, -10], "zone11_dak_krabbel": ["zone11_wachtrijplein", 26, 3, -14],
    "zone11_dossier_1": ["zone11_stempelpaleis", -6, 0, 4], "zone11_dossier_2": ["zone11_stempelpaleis", -2, 0, 6],
    "zone11_dossier_3": ["zone11_stempelpaleis", 2, 0, 6], "zone11_dossier_4": ["zone11_stempelpaleis", 6, 0, 4],
    "zone11_dossier_5": ["zone11_stempelpaleis", 0, 0, -6], "zone11_grote_toeter": ["zone11_omroeptop", -1, 0, 1],
    "zone11_halloumi": ["zone11_omroeptop", 2, 0, 0], "zone11_hartje_1": ["zone11_stempelpaleis", 30, 0, 10],
    "zone11_hartje_2": ["zone11_stempelpaleis", 60, 0, 20], "zone11_hartje_3": ["zone11_loket", -20, 0, 10],
    "zone11_hartje_4": ["zone11_loket", 30, 0, 20], "zone11_hartje_5": ["zone11_wachtrijplein", -30, 0, -10],
    "zone11_hartje_6": ["zone11_wachtrijplein", 40, 0, -30], "zone11_hartje_7": ["zone11_kleurkelder", -60, 6, 20],
    "zone11_hartje_8": ["zone11_kleurkelder", -20, 6, 6], "zone11_hoekje_1": ["zone11_restgrauw_3", 0, 0, 0],
    "zone11_hoekje_2": ["zone11_restgrauw_3", 10, 0, -6], "zone11_hoekje_3": ["zone11_restgrauw_3", -8, 0, 8],
    "zone11_hoekje_4": ["zone11_wachtrijplein", -20, 0, 20], "zone11_hoekje_5": ["zone11_loket", 20, 0, -18],
    "zone11_hoekje_6": ["zone11_grauwhoven", -14, 0, 10], "zone11_hoekje_7": ["zone11_omroeptoren", -10, 0, -8],
    "zone11_kelderluik": ["zone11_kleurkelder", 2, 6, 2], "zone11_kleur_1": ["zone11_kleurkelder", 4, 6, 5],
    "zone11_kleur_2": ["zone11_loket", 14, 0, -6], "zone11_kleur_3": ["zone11_wachtrijplein", 14, 0, 2],
    "zone11_kleur_4": ["zone11_stempelpaleis", 16, 0, 4], "zone11_kleur_5": ["zone11_grauwhoven", 20, 0, 8],
    "zone11_kleur_6": ["zone11_omroeptoren", 6, 0, 4], "zone11_kluif": ["zone11_wachtrijplein", 10, 0, -6],
    "zone11_knipsel": ["zone11_paleisdak", 2, 0, 1], "zone11_kwast": ["zone11_kleurkelder", 2, 0, 1],
    "zone11_leerdammer": ["zone11_loket", 2, 0, 3], "zone11_plank": ["zone11_kleurkelder", 0, 0, 3],
    "zone11_posterplein_1": ["zone11_wachtrijplein", -6, 0, 6], "zone11_potjes": ["zone11_kleurkelder", -2, 0, 2],
    "zone11_rapportblad_1": ["zone11_wachtrijplein", 12, 0, -8], "zone11_rapportblad_2": ["zone11_wachtrijplein", 18, 0, -14],
    "zone11_rapportblad_3": ["zone11_wachtrijplein", 24, 0, -6], "zone11_rapportblad_4": ["zone11_wachtrijplein", 30, 0, -16],
    "zone11_rapportblad_5": ["zone11_wachtrijplein", 22, 0, -22], "zone11_roze_inkt": ["zone11_kleurkelder", -3, 0, -2],
    "zone11_roze_krijt_1": ["zone11_grauwhoven", 6, 0, 2], "zone11_roze_krijt_2": ["zone11_grauwhoven", 40, 0, -20],
    "zone11_roze_krijt_3": ["zone11_wachtrijplein", 30, 0, 20], "zone11_roze_krijt_4": ["zone11_kleurkelder", -70, 6, 30],
    "zone11_roze_krijt_5": ["zone11_kleurkelder", -20, 6, 10], "zone11_stempelpootje": ["zone11_kleurkelder", 3, 6, -3],
    "zone11_stempelspel": ["zone11_loket", 0, 0, 2], "zone11_stilton": ["zone11_stempelpaleis", -5, 0, 3],
    "zone11_stoffer": ["zone11_stempelpaleis", 5, 0, 4], "zone11_stokje": ["zone11_wachtrijplein", 10, 0, -4],
    "zone11_toeter_tas": ["zone11_wachtrijplein", 34, 0, -20], "zone11_volgende": ["zone11_wachtrijplein", 6, 0, 4],
    "zone11_volgende_na": ["zone11_wachtrijplein", -4, 0, -3], "zone11_wachtende_1": ["zone11_wachtrijplein", 4, 0, 8],
    "zone11_wachtende_2": ["zone11_wachtrijplein", 8, 0, 8], "zone11_wachtende_3": ["zone11_wachtrijplein", 8, 0, 12],
    "zone11_wachtende_4": ["zone11_wachtrijplein", 4, 0, 12], "zone11_wachtende_5": ["zone11_wachtrijplein", 4, 0, 16],
    "zone11_wachtende_6": ["zone11_wachtrijplein", 8, 0, 16], "zone11_wijk_1": ["zone11_wachtrijplein", -8, 0, 10],
    "zone11_wisselpost": ["zone11_grauwhoven", 3, 0, 3],
}


def lijn(pts, n):
    """n points spread evenly along a polyline (not the ends)."""
    L = [0.0]
    for a, b in zip(pts[:-1], pts[1:]):
        L.append(L[-1] + math.hypot(b[0] - a[0], b[1] - a[1]))
    uit = []
    for q in range(n):
        s = L[-1] * (q + 1) / (n + 1)
        for j in range(len(pts) - 1):
            if L[j] <= s <= L[j + 1]:
                t = (s - L[j]) / max(L[j + 1] - L[j], 1e-9)
                uit.append((pts[j][0] + t * (pts[j + 1][0] - pts[j][0]), pts[j][1] + t * (pts[j + 1][1] - pts[j][1])))
                break
    return uit


def zet_alle(B, HZ):
    import land3_plekken as PK
    N, lab, ref = CK.graaf_venster(B)
    log("reach graph", len(N[0]), "stand cells")
    A = B.ankers

    def plaats(id_, x, y, z, r=10, zelfde=False):
        q = CK.snap(N, lab, ref, (int(math.floor(x)), int(y), int(math.floor(z))), r=r, zelfde_y=zelfde)
        if q is None:
            q = CK.snap(N, lab, ref, (int(math.floor(x)), int(y), int(math.floor(z))), r=24)
        if q is None:
            log("ANKER niet bereikbaar:", id_, (x, y, z))
            A[id_] = [int(math.floor(x)), int(y), int(math.floor(z))]
            return
        A[id_] = list(q)

    def vloer(x, z):
        return B.vloer(x, z) if B.binnen(x, z) else 113

    # 1. our own anchors: on a reached stand cell (same floor)
    for k in list(A):
        if k.startswith(NIET_SNAPPEN):
            continue
        x, y, z = A[k]
        if CK.bereikt(N, lab, ref, (x, y, z), tol=0):
            continue
        plaats(k, x, y, z, r=6, zelfde=True)
    # 2. the archive: 12 rejected requests and 5 dossiers between the cabinets
    x1, z1, x2, z2 = PK.ARCH
    F = 113
    xs, ys, zs = N[0], N[1] + 1, N[2]
    sel = (lab == ref) & (ys == F) & (xs > x1 + 1) & (xs < x2 - 1) & (zs > z1 + 1) & (zs < z2 - 1)
    cel = list(zip(xs[sel].tolist(), zs[sel].tolist()))
    kast = [c for c in cel if any(B.W.get(c[0] + dx, F, c[1] + dz).endswith("bookshelf") or "chiseled" in B.W.get(c[0] + dx, F, c[1] + dz)
                                  for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
    rng = np.random.default_rng(97)
    rng.shuffle(kast)
    gekozen = []
    for c in kast:
        if all(abs(c[0] - a) + abs(c[1] - b) >= 6 for a, b in gekozen):
            gekozen.append(c)
        if len(gekozen) >= 17:
            break
    for n, c in enumerate(gekozen[:12], start=1):
        A[f"zone11_aanvraag_{n}"] = [c[0], F, c[1]]
    for n, c in enumerate(gekozen[12:17], start=1):
        A[f"zone11_dossier_{n}"] = [c[0], F, c[1]]
    # 3. trails along the streets: the hearts (palace -> tower -> counter -> queue -> bakery), the pink chalk (gate 2 -> bakery)
    kel = PK.TROEP["kelder"]
    bak = PK.TROEP.get("bakkerij_deur")
    bakker = (bak[0], bak[2]) if bak else kel["c"]
    hart = lijn([(PK.PALEIS[0] + 30, PK.PALEIS[1]), PK.OMROEP, PK.LOKET, PK.WACHT, bakker], 8)
    for n, (x, z) in enumerate(hart, start=1):
        plaats(f"zone11_hartje_{n}", x, vloer(x, z), z, r=14)
    (g2x, g2z), _ = LB.V.poort(2)
    gx, gz = LB.L.poort_binnen(2, 6)
    krijt = lijn([(gx, gz), (6330, -3300), (6560, -3370), bakker], 5)
    for n, (x, z) in enumerate(krijt, start=1):
        plaats(f"zone11_roze_krijt_{n}", x, vloer(x, z), z, r=14)
    # 4. the six colours by their houses (red bakery, yellow school, blue Pommel, the counter, the palace, the tower)
    def bij_huis(H):
        if H and "deur" in H:
            dx, dy, dz, f = H["deur"]
            return dx + LB.DIR[f][0] * 2, dy, dz + LB.DIR[f][1] * 2
        return None
    bron = [bij_huis(PK.TROEP.get("bakkerij")), A.get("zone11_loket"), bij_huis(PK.TROEP.get("school")),
            A.get("zone11_stempelpaleis"), bij_huis(PK.TROEP.get("pommel")), A.get("zone11_omroeptoren")]
    for n, p in enumerate(bron, start=1):
        if p:
            plaats(f"zone11_kleur_{n}", p[0] + 2, p[1], p[2] + 1, r=10)
    # 5. Krabbel's report sheets: one in the street by the stair, three on the roofs, one by the toeter
    route = PK.TROEP.get("route") or []
    if route:
        top = route[0]["top"]
        dak = []
        for H in route:
            I, K = H["I"], H["K"]
            for j in (len(I) // 4, 3 * len(I) // 4):
                dak.append((I[j] + X0, top, K[j] + Z0))
        tr = PK.TROEP.get("route_trap")
        pts = ([tr] if tr else []) + dak
        for n, p in enumerate(pts[:5], start=1):
            plaats(f"zone11_rapportblad_{n}", p[0], p[1], p[2], r=6)
    # 6. the rest: the story's relative spot from our anchor (or the land's), snapped
    import json
    import os
    pl_map = os.path.join(LB.ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone11", "plekken")
    land = json.load(open(os.path.join(pl_map, "contract.json"), encoding="utf-8"))["plekken"]
    land.update(json.load(open(os.path.join(pl_map, "land.json"), encoding="utf-8"))["plekken"])
    for k, (anker, dx, dy, dz) in VERHAAL_REL.items():
        if k in A:
            continue
        a = A.get(anker) or land.get(anker)
        if not a:
            continue
        x, y, z = a[0] + dx, a[1] + dy, a[2] + dz
        if B.binnen(x, z) and abs(B.vloer(x, z) - y) > 2 and dy == 0:
            y = B.vloer(x, z)
        plaats(k, x, y, z, r=10)
    # 7. the Kinderbriefjes 20 (a grey alley) and 21 (on a terrace step of a radial street)
    gangen = [(i + X0, k + Z0) for (i, k) in zip(*np.nonzero((HZ.lab == 0) & (B.kl == LB.KL["perceel"]) & B.M & ~B.vrij))]
    gangen = [c for c in gangen if 6450 < c[0] < 6620 and -3420 < c[1] < -3280]
    if gangen:
        c = gangen[len(gangen) // 2]
        plaats("zone11_briefje_20", c[0], B.vloer(*c), c[1], r=4)
    x, z = LB.V.P(330, 252)
    plaats("zone11_briefje_21", x, B.vloer(x, z), z, r=12)
    for k in ("zone11_briefje_15", "zone11_briefje_16", "zone11_briefje_17", "zone11_briefje_18", "zone11_briefje_19"):
        if k in A:
            x, y, z = A[k]
            plaats(k, x, y, z, r=6)
    return N, lab, ref
