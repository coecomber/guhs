"""Zone 11 slice land4: Burcht Nooitgenoeg (variant B) and De Lege Schaal (BOUWPLAN11 2.5-2.7, 3, 7; VERHAAL11 4.5-4.6, 9.4; SPELEN11 5,
6 (the world side)).

- the outside of the castle ring and its 8 towers: buttresses, bands, slits, a cornice; the throne castle's windows;
- De Duimpoort: the thumbprint emblem and IV in the ring setting's panel, the decor ring setting (vatting_4), the doors (poortdeur_4: per
  viewer, with the stone thumb seal), the tower bands, name plates, the board BURCHT NOOITGENOEG (na_2 nails a plank over NOOIT);
- De Poortkamer (the raid entrance behind the gate): the cushion (raid entrance), Fluister, Hendel and the basket, Drukduim in the
  door, benches, pillars, the steps down to the bars over the Schaal (the finale entrance, Krabbel);
- a round stair in the ring up to the gallery (y 176): a corridor along the inside of the ring, the Schaal seen only through bars, round
  to the throne castle; there a hall, the throne on the balcony (the treasure under its stone cushion), a round stair down to the terrace
  at the rim of the full Schaal (campfire zone11_schaalrand);
- the Schaal's rim: the spouts of the Vadsleidingen get a flared mouth and a grey drip, a sixth (dead) spout;
- per-viewer decor: the Keizer's back (keizerrug, one block in the middle: a ring on the castle ring) and the full Schaal (schaal_vol);
- the anchor for the Keizer's head (finale) on the ring's inner edge next to the throne castle.
"""
import math

import numpy as np

import land4_kit as K
import lay11 as L
import vorm11 as V

BURCHT = K.mix(("polished_blackstone_bricks", 4), ("deepslate_tiles", 3), ("cracked_polished_blackstone_bricks", 1), seed=421)
VLOER = K.mix(("polished_blackstone_bricks", 5), ("polished_blackstone", 2), ("chiseled_polished_blackstone", 1), seed=422)
PL = K.plaat("polished_blackstone_brick")
PIJPEN = (172.0, 214.0, 250.0, 275.0, 320.0)


def cel(x, z):
    return int(math.floor(x)), int(math.floor(z))


def hdiff(a, b):
    return (a - b + 180) % 360 - 180


def poort4():
    (px, pz), th = V.poort(4)
    return K.Frame(px, pz, th)


def troon():
    cx, cz = V.P(V.TROON["r"], V.TROON["hoek"])
    return K.Frame(cx, cz, V.TROON["hoek"])


def wereldhoek(cx, cz, x, z):
    """the angle ring_trap uses (atan2(dz, dx), degrees) from (cx, cz) towards (x, z)."""
    return math.degrees(math.atan2(z - cz, x - cx)) % 360


def helix_van_tot(W, cx, cz, y0, y1, hoek_in, hoek_uit, r0=2.4, r1=5.5):
    """a round stair from y0 (entered at hoek_in) to y1 (left at hoek_uit), choosing the rise per turn (5.2 .. 7.2) so both fit."""
    dy = abs(y1 - y0)
    for k in range(0, 12):
        span = (hoek_uit - hoek_in) % 360 + 360 * k
        if span < 1:
            continue
        per = dy * 360 / span
        if per <= 7.2 and per >= 5.0:
            break
    else:
        per, span = 6.0, dy * 60
    if y1 >= y0:
        return K.helix(W, cx, cz, y0, y1, hoek_in, "polished_blackstone_bricks", PL, r0=r0, r1=r1, per=per)
    # going down: build it upwards from the bottom (entered at the bottom at hoek_uit, turning the other way)
    import binnen as N
    hoek, y, rest = hoek_uit, float(y1), dy
    while rest > 1e-6:
        d = min(per, rest)
        sp = 360.0 * d / per
        N.ring_trap(W, cx, cz, r0, r1, y, y + d, hoek, hoek - sp, "polished_blackstone_bricks", PL, vrij=3)
        hoek -= sp
        y += d
        rest -= d
    return hoek % 360


def doorgang(W, x0, z0, x1, z1, y, hoog=3, breed=1.6, vloer="polished_blackstone_bricks"):
    """a flat passage along a straight line (any direction): every cell within `breed` of the segment, air y..y+hoog-1, floor at y-1."""
    L_ = math.hypot(x1 - x0, z1 - z0)
    for x in range(int(min(x0, x1) - breed - 1), int(max(x0, x1) + breed + 2)):
        for z in range(int(min(z0, z1) - breed - 1), int(max(z0, z1) + breed + 2)):
            px, pz = x + .5, z + .5
            t = 0 if L_ < 1e-6 else max(0, min(1, ((px - x0) * (x1 - x0) + (pz - z0) * (z1 - z0)) / (L_ * L_)))
            if math.hypot(px - x0 - t * (x1 - x0), pz - z0 - t * (z1 - z0)) <= breed:
                W.vul(x, y, z, x, y + hoog - 1, z, None)
                W.zet(x, y - 1, z, vloer)


# ================================================================================================ outside of the castle ring
def buiten(W, M):
    """buttresses on the outer face of the castle ring, bands and slits in the face, a cornice under the merlons; tower bands."""
    F4 = poort4()
    vrij = []

    def mag(th, marge):
        if abs(hdiff(th, 228)) < 10 + marge or 196 <= th <= 216 or abs(hdiff(th, 242)) < 5 + marge:
            return False
        if any(abs(hdiff(th, p)) < 3.5 + marge for p in PIJPEN):
            return False
        x, z = V.P(160.0, th)
        if V.in_troon(x, z, 4):
            return False
        return True
    # the face: bands, slits
    for th10 in range(0, 3600, 1):
        th = th10 / 10
        if not mag(th, 0):
            continue
        x, z = cel(*V.P(155.6, th))
        if not K.eigen_kolom(M, x, z):
            continue
        for yy in (151, 152, 186):
            if not K.pas(W.get(x, yy, z)):
                W.zet(x, yy, z, "polished_deepslate")
        if th10 % 40 < 3:
            for y0 in (160, 174, 194):
                for yy in range(y0, y0 + 3):
                    if not K.pas(W.get(x, yy, z)):
                        W.zet(x, yy, z, "blackstone")
        # cornice under the merlons: upside-down stairs one proud
        cx_, cz_ = cel(*V.P(156.6, th))
        if K.eigen_kolom(M, cx_, cz_) and K.pas(W.get(cx_, 207, cz_)):
            f = K.kardinaal(math.cos(math.radians(th)), -math.sin(math.radians(th)))
            W.zet(cx_, 207, cz_, K.trap("polished_blackstone_brick", K.tegen(f), "top"))
    # buttresses every 8 degrees
    n = 0
    for k in range(45):
        th = 4.0 + 8.0 * k
        if not mag(th, 2) or abs(((th + 6) % 12) - 6) < 2.2:
            continue
        F = K.radiaal(th)
        g = K.vloer(W, *F.w(158.0, 0), 130, 160)
        if g is None:
            continue
        for (x, z, a, b) in F.cellen(155.5, 159.5, -1.5, 1.5):
            if not K.eigen_kolom(M, x, z):
                continue
            top = 196 - int((a - 156) * 4)
            v0 = int(K.vloer(W, x, z, 120, 170) or g) - 1
            W.vul(x, v0, z, x, top, z, BURCHT)
            f = K.kardinaal(math.cos(math.radians(th)), -math.sin(math.radians(th)))
            W.zet(x, top + 1, z, K.trap("polished_blackstone_brick", K.tegen(f)))
        n += 1
    # the 8 towers: a band of corbels under the roof, slits
    for (tx, tz, rt, yt, yd) in V.burcht_torens():
        for i in range(72):
            a = 2 * math.pi * i / 72
            x, z = cel(tx + (rt + .7) * math.cos(a), tz + (rt + .7) * math.sin(a))
            if K.eigen_kolom(M, x, z) and K.pas(W.get(x, yt - 2, z)):
                W.zet(x, yt - 2, z, "polished_deepslate")
                W.zet(x, yt - 3, z, K.trap("polished_deepslate", K.kardinaal(tx - x - .5, tz - z - .5), "top"))
            if i % 9 == 0:
                sx, sz = cel(tx + (rt - .3) * math.cos(a), tz + (rt - .3) * math.sin(a))
                for y0 in (216, 228):
                    for yy in range(y0, y0 + 3):
                        if not K.pas(W.get(sx, yy, sz)):
                            W.zet(sx, yy, sz, "blackstone")
    # the throne castle: rows of dark windows on its four faces, a band
    Fc = troon()
    A0, A1 = V.TROON["a"]
    B0, B1 = V.TROON["b"]
    for (x, z, a, b) in Fc.cellen(A0 - .5, A1 + .5, B0 - .5, B1 + .5):
        rand = (a < A0 + .9) or (a > A1 - .9) or (b < B0 + .9) or (b > B1 - .9)
        if not rand:
            continue
        lang = b if (a < A0 + .9 or a > A1 - .9) else a
        for y0 in (196, 212, 228, 242):
            if int(lang + 100) % 5 == 0 and not (a < A0 + .9 and y0 == 196 and abs(b) < 17):
                for yy in range(y0, y0 + 4):
                    if not K.pas(W.get(x, yy, z)):
                        W.zet(x, yy, z, "blackstone" if yy < y0 + 3 else "polished_blackstone_bricks")
        for yy in (222, 223):
            if not K.pas(W.get(x, yy, z)):
                W.zet(x, yy, z, "polished_deepslate")
    K.log(f"burcht buiten: {n} buttresses")


# ================================================================================================ De Duimpoort
def duimpoort(W):
    import land4_kamp as KA
    F = poort4()
    KA.emblemen_poort(W, 4, F, 22.0, 214, 6.8, "duim", "DE DUIMPOORT", [("I", -3.0), ("V", 1.5)])
    W.zet(6260, 150, -3507, K.decor("poortdeur_4", 4, "south"))
    for s_ in (-1, 1):
        bx, bz = cel(*F.w(22.6, s_ * 16.0))
        W.zet(bx, 205, bz, K.decor("torenbaan", 4, F.kant("a")))
    for s_, regels in ((1, ["DE DUIMPOORT", "IV", "", "(Muur 4)"]), (-1, ["Keizersring van", "de Duim", "(Maarschalk", "Drukduim)"])):
        bx, bz = cel(*F.w(22.7, s_ * 12.5))
        if K.pas(W.get(bx, 151, bz)):
            W.bord(bx, 151, bz, regels, hout="dark_oak", muur=K.kardinaal(*_vec(F, "a")))
    # the board of the Burcht, beside the stair top (na_2: a plank over NOOIT)
    bx, bz = cel(*F.w(31.0, 14.0))
    y = K.stand(W, bx + 2, bz, 140, 160) or 150
    for q in range(5):
        W.vul(bx + q, y, bz, bx + q, y + 3, bz, None)
    W.vul(bx, y, bz, bx, y + 2, bz, "dark_oak_log[axis=y]")
    W.vul(bx + 4, y, bz, bx + 4, y + 2, bz, "dark_oak_log[axis=y]")
    W.vul(bx + 1, y + 1, bz, bx + 3, y + 2, bz, "dark_oak_planks")
    W.zet(bx + 2, y + 3, bz, "dark_oak_slab[type=bottom,waterlogged=false]")
    for q, t in ((1, ["", "BURCHT", "", ""]), (2, ["", "NOOIT", "", ""]), (3, ["", "GENOEG", "", ""])):
        W.vul(bx + q, y, bz + 1, bx + q, y + 3, bz + 1, None)
        W.bord(bx + q, y + 2, bz + 1, t, hout="dark_oak", muur="south")
    W.anker("zone11_bord", bx + 2, y, bz + 2, 0, "het bord BURCHT NOOITGENOEG bij De Duimpoort (na_2: de plank over NOOIT)")
    dx_, dz_ = cel(*F.w(20.5, -6.0))
    W.anker("zone11_drukduim", dx_, 150, dz_, 0, "Maarschalk Drukduim in de deur van De Duimpoort (houdt hem open)")
    W.anker("zone11_raid_drukduim", dx_, 150, dz_, 0, "Drukduim in de deur (raid)")
    px_, pz_ = cel(*F.w(8.0, 0.0))
    W.anker("zone11_poort4", px_, 150, pz_, 0, "De Duimpoort (de doorgang)")
    px_, pz_ = cel(*F.w(30.0, 0.0))
    W.anker("zone11_poort4_buiten", px_, K.stand(W, px_, pz_, 140, 160) or 150, pz_, 0, "voor De Duimpoort")
    vx_, vz_ = cel(*F.w(24.0, 0.0))
    W.anker("zone11_vatting_4", vx_, K.stand(W, vx_, vz_, 140, 160) or 150, vz_, 0, "onder de ringvatting van De Duimpoort")


def _vec(F, r):
    return (F.c, -F.s) if r == "a" else (-F.s, -F.c)


# ================================================================================================ De Poortkamer
def poortkamer(W):
    F = poort4()
    y = 150
    # floor: a pattern, a runner to the cushion
    for (x, z, a, b) in F.cellen(-30.0, -9.5, -14.5, 14.5):
        if K.pas(W.get(x, y, z)) and not K.pas(W.get(x, y - 1, z)):
            W.zet(x, y - 1, z, "chiseled_polished_blackstone" if (int(a) % 6 == 0 and int(b) % 6 == 0) else
                  ("polished_blackstone" if (int(a) + int(b)) % 2 else "polished_blackstone_bricks"))
    for (x, z, a, b) in F.cellen(-19.0, 9.0, -1.0, 1.0):
        if K.pas(W.get(x, y, z)) and not K.pas(W.get(x, y - 1, z)):
            W.zet(x, y, z, "gray_carpet")
    # the cushion (raid entrance): 3 x 3 pink wool sunk in the floor, free above
    cx_, cz_ = cel(*F.w(-21.0, 0.0))
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            W.zet(cx_ + dx, y - 1, cz_ + dz, "pink_wool")
            W.vul(cx_ + dx, y, cz_ + dz, cx_ + dx, y + 3, cz_ + dz, None)
    W.anker("zone11_raid_ingang", cx_, y, cz_, 0, "het kussen in De Poortkamer: de ingang van de raid (3 x 3 roze wol)")
    # Fluister and Hendel either side, the basket (the Geefmandje) by Hendel
    fx, fz = cel(*F.w(-17.0, 4.5))
    hx, hz = cel(*F.w(-17.0, -4.5))
    W.anker("zone11_fluister", fx, y, fz, 0, "Verzetsheraut Fluister, naast het kussen")
    W.anker("zone11_raid_fluister", fx, y, fz, 0, "Fluister (raid)")
    W.anker("zone11_hendel", hx, y, hz, 0, "Wachtmeester Hendel met de geefmand")
    W.anker("zone11_raid_hendel", hx, y, hz, 0, "Hendel (raid)")
    mx, mz = cel(*F.w(-15.0, -6.5))
    W.zet(mx, y, mz, "composter[level=0]")
    W.zet(mx, y + 1, mz, "pink_carpet")
    for (q, kl) in ((1, "white_wool"), (2, "pink_wool")):
        ox, oz = cel(*F.w(-15.0 + q, -7.5))
        if K.pas(W.get(ox, y, oz)):
            W.zet(ox, y, oz, kl)
    W.anker("zone11_raid_mand", cel(*F.w(-15.5, -5.0))[0], y, cel(*F.w(-15.5, -5.0))[1], 0, "de kussenmand van Hendel (gaven bijvullen)")
    ux, uz = cel(*F.w(-14.0, 0.0))
    W.anker("zone11_raid_uit", ux, y, uz, 0, "waar je staat na de raid")
    pkx, pkz = cel(*F.w(-14.0, 3.0))
    W.anker("zone11_poortkamer", pkx, y, pkz, 0, "De Poortkamer")
    # pillars, dark lamps on them (ring 5: glow after the finale), benches along the side walls
    for (pa, pb) in ((-26.5, 9.5), (-26.5, -9.5), (-13.5, 9.5), (-13.5, -9.5)):
        for (x, z, a, b) in F.cellen(pa - 1, pa + 1, pb - 1, pb + 1):
            W.vul(x, y, z, x, y + 24, z, "polished_blackstone")
            W.zet(x, y, z, "chiseled_polished_blackstone")
            W.zet(x, y + 24, z, "chiseled_polished_blackstone")
        x, z = cel(*F.w(pa, pb))
        f = K.kardinaal(*_vec(F, "a"))
        dx, dz = K.RICHT[f]
        while not K.pas(W.get(x, y + 4, z)):
            x, z = x + dx, z + dz
        W.zet(x, y + 4, z, K.decor("lampje", 5, f))
    for s_ in (-1, 1):
        f = K.kardinaal(*[s_ * q for q in _vec(F, "b")])
        for aa in range(-28, -11, 2):
            if -22 <= aa <= -19:
                continue
            x, z = cel(*F.w(aa + .5, s_ * 12.8))
            if K.pas(W.get(x, y, z)) and not K.pas(W.get(x, y - 1, z)):
                W.zet(x, y, z, K.trap("dark_oak", f))
    # the steps down to the bars over the Schaal: the finale entrance, Krabbel waits at the top
    for (x, z, a, b) in F.cellen(-32.2, -25.0, -3.0, 3.0):
        if a < -31.0:
            W.vul(x, 148, z, x, 152, z, "iron_bars")
            W.zet(x, 147, z, "polished_blackstone_bricks")
            continue
        if a < -29.2:
            lv = 148.0
        elif a < -27.8:
            lv = 148.5
        elif a < -26.4:
            lv = 149.0
        else:
            lv = 149.5
        v = int(math.floor(lv))
        W.vul(x, v, z, x, 153, z, None)
        if lv % 1:
            W.zet(x, v, z, PL)
            W.zet(x, v - 1, z, "polished_blackstone_bricks")
        else:
            W.zet(x, v - 1, z, "polished_blackstone_bricks")
    for (x, z, a, b) in F.cellen(-32.2, -25.0, -4.0, 4.0):
        if abs(b) >= 3.0:
            W.vul(x, 147, z, x, 153, z, "polished_blackstone_bricks")
    ex, ez = cel(*F.w(-30.2, 0.0))
    W.anker("zone11_finale_ingang", ex, 148, ez, 0, "de trap naar beneden: achter de tralies de Lege Schaal (de finale begint hier)")
    kx, kz = cel(*F.w(-24.0, -4.5))
    W.anker("zone11_krabbel", kx, y, kz, 0, "Hofschrijver Krabbel, bij de trap naar beneden")
    return F


# ================================================================================================ the round stair, the gallery, the throne castle
def galerij(W):
    F = poort4()
    # the stair: a round shaft beside the Poortkamer (+b side), 150 -> 176
    hx, hz = F.w(-14.0, 21.0)
    ix, iz = F.w(-14.0, 14.0)
    for (x, z, a, b) in F.cellen(-15.6, -12.4, 13.0, 17.5):
        W.vul(x, 150, z, x, 152, z, None)
        W.zet(x, 149, z, "polished_blackstone_bricks")
    hoek_in = wereldhoek(hx, hz, ix, iz)
    hoek_uit = wereldhoek(hx, hz, *V.C)
    eind = helix_van_tot(W, hx, hz, 150, 176, hoek_in, hoek_uit)
    # one light in every turn
    for yy in range(152, 177, 5):
        a = math.radians(hoek_in + (yy - 150) * 55)
        q = (hx + 4.0 * math.cos(a), yy + 2, hz + 4.0 * math.sin(a))
        if K.pas(W.get(*q)):
            W.zet(*q, K.LICHT % 11)
    ea = math.radians(eind)
    sx, sz = hx + 4.0 * math.cos(ea), hz + 4.0 * math.sin(ea)
    r_h, th_h = V.polair(hx, hz)
    ux, uz = (V.C[0] - sx), (V.C[1] - sz)
    n = math.hypot(ux, uz)
    tx, tz = sx + ux / n * (float(r_h) - 4.0 - 122.5), sz + uz / n * (float(r_h) - 4.0 - 122.5)
    doorgang(W, sx, sz, tx, tz, 176, hoog=4, breed=1.6)
    # the corridor along the inner face (r 121..125), y 176, round to the throne castle (increasing angle)
    _, th_t = V.polair(tx, tz)
    th0 = float(th_t) - 3.0
    Fc = troon()
    th = th0
    eind_th = None
    nr = 0
    while th < th0 + 200:
        F_ = K.radiaal(th)
        for (x, z, a, b) in F_.cellen(121.0, 125.3, -.6, .6):
            if V.in_troon(x + .5, z + .5, -1.0):
                eind_th = th
                break
            W.vul(x, 176, z, x, 179, z, None)
            W.zet(x, 175, z, "polished_blackstone_bricks" if nr % 7 else "chiseled_polished_blackstone")
            if K.pas(W.get(x, 180, z)):
                W.zet(x, 180, z, "polished_blackstone_bricks")
        if eind_th is not None:
            break
        # windows: every ~7 blocks of arc, and one long barred gallery right after the stair (the view over the Schaal)
        boog = (th - th0) * math.pi / 180 * 123
        venster = (boog < 40 and int(boog) % 4 != 3) or int(boog) % 7 in (0, 1, 2)
        if venster:
            for (x, z, a, b) in F_.cellen(117.6, 121.0, -.6, .6):
                for yy in range(177, 180 + (1 if boog < 40 else 0)):
                    W.zet(x, yy, z, "iron_bars" if a < 119.4 else None)
        th += 180.0 / (math.pi * 123) * .5
        nr += 1
    K.log(f"galerij: from th {th0:.1f} to {eind_th}")
    # the hallway into the throne castle (castle frame), the hall, the balcony doors, the throne
    A0 = V.TROON["a"][0]
    for (x, z, a, b) in Fc.cellen(-22.6, -16.4, -40.0, -13.0):
        W.vul(x, 176, z, x, 179, z, None)
        W.zet(x, 175, z, "polished_blackstone_bricks")
    for (x, z, a, b) in Fc.cellen(-31.0, -7.0, -14.0, 14.0):
        W.vul(x, 176, z, x, 190, z, None)
        W.zet(x, 175, z, VLOER)
        W.zet(x, 191, z, "polished_blackstone_bricks")
    for (x, z, a, b) in Fc.cellen(-31.0, -7.0, -1.2, 1.2):
        W.zet(x, 176, z, "gray_carpet")
    for (pa, pb) in ((-26.0, 9.0), (-26.0, -9.0), (-14.0, 9.0), (-14.0, -9.0)):
        for (x, z, a, b) in Fc.cellen(pa - 1, pa + 1, pb - 1, pb + 1):
            W.vul(x, 176, z, x, 190, z, "polished_blackstone")
            W.zet(x, 176, z, "chiseled_polished_blackstone")
    # balcony: shut the land's door in the middle, two doors either side of the throne
    for (x, z, a, b) in Fc.cellen(A0, A0 + 4.0, -3.5, 3.5):
        W.vul(x, 176, z, x, 182, z, BURCHT)
    for s_ in (-1, 1):
        for (x, z, a, b) in Fc.cellen(A0 - .4, -30.0, 4.5 if s_ > 0 else -7.5, 7.5 if s_ > 0 else -4.5):
            W.vul(x, 176, z, x, 179, z, None)
            W.zet(x, 175, z, "polished_blackstone_bricks")
    # the throne against the castle face, looking over the Schaal; the stone cushion with the treasure under it
    for (x, z, a, b) in Fc.cellen(A0 - 1.0, A0, -1.5, 1.5):
        W.vul(x, 176, z, x, 179, z, "polished_blackstone")
        W.zet(x, 180, z, "chiseled_polished_blackstone")
    zit = None
    for (x, z, a, b) in Fc.cellen(A0 - 2.0, A0 - 1.0, -1.5, 1.5):
        if abs(b) >= .5:
            W.zet(x, 176, z, "polished_blackstone_wall")
            W.zet(x, 177, z, "polished_blackstone_wall")
        else:
            W.zet(x, 176, z, None)
            W.zet(x, 177, z, K.plaat("smooth_stone"))
            zit = (x, z)
    if zit is None:
        zx_, zz_ = cel(*Fc.w(A0 - 1.5, 0.0))
        W.zet(zx_, 176, zz_, None)
        W.zet(zx_, 177, zz_, K.plaat("smooth_stone"))
        zit = (zx_, zz_)
    W.anker("zone11_schat_troonkussen", zit[0], 176, zit[1], 0, "schat: onder het stenen troonkussen op het balkon (na hq17)")
    bx, bz = cel(*Fc.w(A0 - 4.5, 5.0))
    W.anker("zone11_troonbalkon", bx, 176, bz, 0, "het troonbalkon: uitkijkpunt na hq17 (de volle Schaal, de zee)")
    fx, fz = cel(*Fc.w(A0 - 4.5, -5.0))
    W.anker("zone11_finale_terug", fx, 176, fz, 0, "waar je na de finale op het troonbalkon staat")
    # the round stair down to the terrace at the rim (176 -> 140)
    hx2, hz2 = Fc.w(-24.0, 21.0)
    for (x, z, a, b) in Fc.cellen(-25.6, -22.4, 13.0, 17.5):
        W.vul(x, 176, z, x, 178, z, None)
        W.zet(x, 175, z, "polished_blackstone_bricks")
    ix2, iz2 = Fc.w(-24.0, 14.0)
    ox2, oz2 = Fc.w(-34.0, 21.0)
    helix_van_tot(W, hx2, hz2, 176, 140, wereldhoek(hx2, hz2, ix2, iz2), wereldhoek(hx2, hz2, ox2, oz2))
    for yy in range(142, 176, 5):
        a = math.radians(yy * 37)
        q = (hx2 + 4.0 * math.cos(a), yy + 2, hz2 + 4.0 * math.sin(a))
        if K.pas(W.get(*q)):
            W.zet(*q, K.LICHT % 11)
    for (x, z, a, b) in Fc.cellen(-35.0, -28.5, 18.0, 24.0):
        W.vul(x, 140, z, x, 142, z, None)
        W.zet(x, 139, z, "polished_blackstone_bricks")
    terras(W, Fc)
    return Fc


def terras(W, Fc):
    """the terrace at the rim of the (full) Schaal under the balcony: campfire zone11_schaalrand, benches, planters, a balustrade."""
    y = 140
    A0 = V.TROON["a"][0]
    for (x, z, a, b) in Fc.cellen(-43.0, A0, -12.0, 24.0):
        W.vul(x, y, z, x, y + 5, z, None)
        W.zet(x, y - 1, z, VLOER)
        K.vul_onder(W, x, z, y - 2, BURCHT, 45)
    for (x, z, a, b) in Fc.cellen(-43.0, A0, -12.0, 24.0):
        if a < -42.0 or b < -11.0 or b >= 23.0:
            W.zet(x, y, z, "polished_blackstone_brick_wall")
    # planters against the castle face (tint: grey until the finale)
    for (x, z, a, b) in Fc.cellen(A0 - 1.0, A0, -11.0, 0.0):
        W.zet(x, y, z, "grass_block[snowy=false]")
        W.zet(x, y - 1, z, "dirt")
        W.zet(x, y + 1, z, ["pink_tulip", "poppy", "allium", "oxeye_daisy"][(x + z) % 4])
    vx, vz = cel(*Fc.w(-38.0, 6.0))
    W.zet(vx, y, vz, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
    W.anker("zone11_kampvuur_schaalrand", vx, y, vz, 0, "kampvuur aan de rand van de volle Schaal, onder het troonbalkon (na hq17)")
    for (dx, dz) in ((-3, 0), (3, 0), (0, -3), (0, 3)):
        f = K.kardinaal(dx, dz)
        W.zet(vx + dx, y, vz + dz, K.trap("polished_blackstone_brick", f))
    for (nm, a, b) in (("zone11_ringeling", -40.0, 2.0), ("zone11_wijsneus", -40.0, 10.0), ("zone11_brie", -36.5, 12.0), ("zone11_plaatje", -40.5, 6.0)):
        x, z = cel(*Fc.w(a, b))
        W.anker(nm, x, y, z, 0, {"zone11_plaatje": "het fotomoment van de vijf Vingers (na_3)"}.get(nm, nm[7:] + " aan de rand van de Schaal (na_3)"))


# ================================================================================================ the rim: spouts
def tuiten(W):
    ids = [i for i, s in enumerate(W.pal) if "leiding" in s or s in ("minecraft:gray_concrete", "minecraft:light_gray_concrete")]
    m = np.isin(W.v, ids)
    xs, ys, zs = np.nonzero(m)
    x = xs + W.o[0] + .5
    z = zs + W.o[2] + .5
    y = ys + W.o[1]
    r, th = V.polair(x, z)
    sel = (r < 118) & (r > 100) & (y > 135)
    n = 0
    for p in PIJPEN:
        s = sel & (np.abs(hdiff_arr(th, p)) < 6)
        if not s.any():
            continue
        rmin = r[s].min()
        e = s & (r < rmin + 1.2)
        ex, ey, ez = x[e].mean(), y[e].mean(), z[e].mean()
        _mond(W, ex, ey, ez, float(np.mean(th[e])))
        n += 1
    # the sixth spout, dead: a stub of pipe out of the ring's inner face
    th6 = 120.0
    F = K.radiaal(th6)
    yc = 150.5
    for (xx, zz, a, b) in F.cellen(111.5, 121.0, -3.0, 3.0):
        for yy in range(146, 156):
            d = math.hypot(b, yy + .5 - yc)
            if d <= 2.5:
                W.zet(xx, yy, zz, "light_gray_concrete" if int(a) % 6 else "gray_concrete")
    ex, ez = F.w(111.5, 0)
    _mond(W, ex, yc - .5, ez, th6)
    K.log(f"tuiten: {n} spouts given a mouth + the sixth")


def hdiff_arr(a, b):
    return (np.asarray(a) - b + 180) % 360 - 180


def _mond(W, ex, ey, ez, th):
    """a flared mouth at the pipe's end (one layer further in) and a frozen grey drip under it."""
    F = K.radiaal(th)
    r_e = math.hypot(ex - V.C[0], ez - V.C[1])
    for (x, z, a, b) in F.cellen(r_e - 1.6, r_e - .4, -4.0, 4.0):
        for yy in range(int(ey) - 4, int(ey) + 5):
            d = math.hypot(b, yy + .5 - ey)
            if 2.2 <= d <= 3.6:
                W.zet(x, yy, z, "gray_concrete")
    dx, dz = cel(*F.w(r_e - 1.0, 0))
    for yy in range(int(ey) - 6, int(ey) - 2):
        if K.pas(W.get(dx, yy, dz)):
            W.zet(dx, yy, dz, "gray_concrete")


# ================================================================================================ decor and anchors
def decor_en_ankers(W):
    cx, cz = V.C
    W.zet(cx, 212, cz, K.decor("keizerrug", 5, "south"))
    W.zet(cx, 136, cz, K.decor("schaal_vol", 5, "south"))
    kx, kz = cel(*V.P(116.0, 73.0))
    W.anker("zone11_keizer_kop", kx, 212, kz, 0, "de kop van de Keizer: de onderkant van zijn kin op de binnenrand van de burchtring, naast de troonburcht")
    W.anker("zone11_schaal", cx, 70, cz, 0, "De Lege Schaal (de bodem, het midden)")
    mx, mz = cel(*V.P(160.0, 228.0))
    W.anker("zone11_muur4", mx, 212, mz, 0, "Muur 4 = de burchtring, bij De Duimpoort")
    tx, tz = cel(*V.P(V.TROON["r"] + 4, V.TROON["hoek"]))
    W.anker("zone11_burcht", tx, 306, tz, 0, "Burcht Nooitgenoeg: het te kleine gouden kroontje op de hoogste toren")


def bouw(W, M):
    buiten(W, M)
    duimpoort(W)
    poortkamer(W)
    galerij(W)
    tuiten(W)
    decor_en_ankers(W)
