"""Vadswatt, ronde "fantasy": de stadsmuur, de torens, de Zuidpoort en de ophaalbrug opnieuw.

Inspiratie (fantasy-/steampunk-conceptkunst): eerst het silhouet, dan het detail; mechaniek die je ziet werken;
orde met een vleug vreemdheid; sfeer (lantaarns, vaandels, gloed) voor schaal.

- muur_lijn: muur langs een lijnstuk dat licht naar buiten bolt (geen strakke rechthoek meer), gevectoriseerd per
  kolom: schuin talud, steunberen met trapkap, blinde bogen met gloeiende schietgaten, een overkragende weergang
  op consoles (machicoulis) met kantelen, een overdekte weergang met koperen dakje en hanglantaarns, een gloeiende
  vadsleiding onder de weergang, vaandels en hangende erkertorentjes. Over water wordt de muur een boogbrug (arcade).
- toren: getrapte wachttoren (talud, schacht, consolering, omloop, bovenste trommel) met uivormige koepel,
  naaldspits of lantaarnkoepel, koperen ribben, vlaggetje.
- bastion: lage ronde uitbouw met kantelen en een teslabol.
- zuidpoort: monumentaal poortgebouw met spitsboog, messing valhek, vadsklok met tandwiel erachter,
  trapgevel met guh-kop, twee trommeltorens met uikoepels en lange vaandels, lieren met kettingen naar de brug.
- ophaalbrug: boogbrug (messing boogspanten met kettinghangers), dubbele sierlantaarns, gloeileiding langs de
  leuning, brughoofd met poortboog en twee koperen guh-beelden.
"""
import math
import numpy as np
import vpalet as VP
from vpalet import b, trap, plaat, staaf, ketting
import vbouw as VB
from vbouw import doos, zet, stoom, vonk, tandwiel, ring, schijf, guhgezicht, kabel, Y0


def _facing(dx, dz):
    if abs(dx) >= abs(dz):
        return "east" if dx > 0 else "west"
    return "south" if dz > 0 else "north"


# ============================================================================================ kleine sierstukken
def vaandel(W, x, y, z, ux, uz, L=10, w=3, kleur="roze_wol", embleem="magenta"):
    """Hangend vaandel (plat tegen een gevel): messing roede bovenaan, onderaan een V-punt, embleem in het midden.
    (x, y, z) = midden van de roede; (ux, uz) = richting langs de gevel."""
    if VP.DECO:   # [zone 7 kaart] guhs:vw_muurvaandel (boven / midden / punt), looking away from the city centre
        nx, nz = -uz, ux
        if nx * x + nz * z < 0:
            nx, nz = -nx, -nz
        f = VP.richting(nx, nz)
        kl = "magenta" if "magenta" in str(kleur) else "roze"
        for i in range(max(3, L)):
            deel = "boven" if i == 0 else ("punt" if i == max(3, L) - 1 else "midden")
            zet(W, math.floor(x), y - i, math.floor(z), f"guhs:vw_muurvaandel[deel={deel},facing={f},kleur={kl}]")
        return
    h = (w - 1) / 2.0
    for j in range(-1, w + 1):
        jj = j - h
        zet(W, math.floor(x + ux * jj), y + 1, math.floor(z + uz * jj), "messing")
    for i in range(L):
        for j in range(w):
            jj = j - h
            if i >= L - 2 and abs(jj) < 0.6 and i == L - 1:
                continue
            if i == L - 1 and abs(jj) >= 0.6:
                pass
            k = kleur
            if i in (2, 3) and abs(jj) < 0.6:
                k = embleem
            if i == 0:
                k = "messing" if abs(jj) < 0.6 else kleur
            zet(W, math.floor(x + ux * jj), y - i, math.floor(z + uz * jj), k)


def sierlantaarn(W, x, y, z, h=5, as_="x"):
    """Dubbele sierlantaarn: stenen voet, koperen paal, twee armen met hanglantaarns en een lampje erop."""
    if VP.DECO:   # [zone 7 kaart] guhs:vw_sierlantaarn on a post
        zet(W, x, y, z, "steen")
        for i in range(1, h):
            zet(W, x, y + i, z, "minecraft:dark_oak_fence")
        zet(W, x, y + h, z, f"guhs:vw_sierlantaarn[aan={VP.aan()},axis={as_}]")
        return
    zet(W, x, y, z, "steen")
    for i in range(1, h):
        zet(W, x, y + i, z, "minecraft:waxed_copper_bars" if i < h - 1 else "messing")
    ux, uz = (1, 0) if as_ == "x" else (0, 1)
    for s in (-1, 1):
        zet(W, x + ux * s, y + h - 1, z + uz * s, "minecraft:waxed_copper_bars")
        zet(W, x + ux * s, y + h - 2, z + uz * s, "lantaarn_h")
    zet(W, x, y + h, z, "lamp")


def guhbeeld(W, x, z, y0, kant=(0, 1), k="koper3", sokkel="steen", lamp=True, s=1.0):
    """Koperen (groen verweerd) guh-beeld op een sokkel: zittende guh met snuitje, oortjes en een lantaarn."""
    if not W.raakt(x - 4, y0, z - 4, x + 4, y0 + 14, z + 4):
        return
    dx, dz = kant
    if VP.DECO:   # [zone 7 kaart] guhs:vw_guhbeeld (verdigris guh with lantern) on a plinth
        doos(W, x - 1, y0, z - 1, x + 1, y0 + 1, z + 1, sokkel)
        zet(W, x, y0 + 2, z, f"guhs:vw_guhbeeld[aan={VP.aan()},facing={VP.richting(dx, dz)}]")
        return
    doos(W, x - 2, y0, z - 2, x + 2, y0 + 2, z + 2, sokkel)
    doos(W, x - 2, y0 + 3, z - 2, x + 2, y0 + 3, z + 2, plaat("steen", "bottom") if sokkel == "steen" else "messing")
    doos(W, x - 1, y0 + 1, z + 2 * dz + dx * 0, x + 1, y0 + 1, z + 2 * dz, "messing") if dz else \
        doos(W, x + 2 * dx, y0 + 1, z - 1, x + 2 * dx, y0 + 1, z + 1, "messing")
    cx, cz = x + 0.5, z + 0.5
    W.bol((cx, y0 + 5.6 * s, cz), 2.3 * s, b(k), ry=2.4 * s)
    W.bol((cx + dx * 0.6, y0 + 8.8 * s, cz + dz * 0.6), 2.0 * s, b(k), ry=1.8 * s)
    W.bol((cx + dx * 2.4 * s, y0 + 8.4 * s, cz + dz * 2.4 * s), 0.95 * s, b(k), ry=0.75 * s)
    zet(W, math.floor(cx + dx * 3.2 * s), math.floor(y0 + 8.4 * s), math.floor(cz + dz * 3.2 * s), "magenta")
    px, pz = -dz, dx
    for sx in (-1, 1):
        zet(W, math.floor(cx + px * sx * 1.5 * s), math.floor(y0 + 10.8 * s), math.floor(cz + pz * sx * 1.5 * s), k)
        zet(W, math.floor(cx + px * sx * 1.8 * s), math.floor(y0 + 11.6 * s), math.floor(cz + pz * sx * 1.8 * s), k)
        zet(W, math.floor(cx + px * sx * 0.9 * s + dx * 1.8 * s), math.floor(y0 + 9.2 * s),
            math.floor(cz + pz * sx * 0.9 * s + dz * 1.8 * s), "messing")
    if lamp:
        zet(W, math.floor(cx + dx * 2.6 * s + px * 1.6), math.floor(y0 + 6 * s), math.floor(cz + dz * 2.6 * s + pz * 1.6),
            "lantaarn")


def koepel(W, cx, cz, y, r, stijl="ui", k="uikoepel", rib="messing", spits=True):   # [zone 7 kaart] k: vw_uikoepel
    """Koepel op een ronde trommel: 'ui' (uivormig), 'spits' (hoge naald), 'lantaarn' (glazen lantaarnkoepel)."""
    if stijl == "ui":
        H = int(r * 2.4) + 2
        prof = [r * (0.9 + 0.55 * math.sin(math.pi * min(1.0, t * 1.5))) * (1 - t) ** 0.8 for t in np.linspace(0, 1, H)]
    elif stijl == "spits":
        H = int(r * 3.4) + 2
        prof = [r * (1 - t) ** 1.15 + 0.3 for t in np.linspace(0, 1, H)]
    else:
        H = int(r * 1.3) + 1
        prof = [r * math.cos(t * math.pi / 2) + 0.3 for t in np.linspace(0, 1, H)]
    if stijl == "lantaarn":
        # glazen lantaarn op palen, dan het koepeltje
        for i in range(4):
            W.cilinder(cx, cz, r * 0.75, y + i, y + i, b("glas"), hollow=1.0)
        for a in range(6):
            t = a * math.pi / 3
            for i in range(4):
                zet(W, math.floor(cx + math.cos(t) * (r * 0.75 - 0.5)), y + i, math.floor(cz + math.sin(t) * (r * 0.75 - 0.5)), "messing")
        W.cilinder(cx, cz, r * 0.75 - 1, y, y + 3, b("gloed"))
        y += 4
    for i, R in enumerate(prof):
        W.cilinder(cx, cz, max(0.4, R), y + i, y + i, b(k))
        if R > 2.2:
            for a in range(6):
                t = a * math.pi / 3
                zet(W, math.floor(cx + math.cos(t) * (R - 0.3)), y + i, math.floor(cz + math.sin(t) * (R - 0.3)), rib)
    top = y + len(prof)
    if spits:
        for i in range(3):
            zet(W, math.floor(cx), top + i, math.floor(cz), staaf("y"))
        zet(W, math.floor(cx), top + 3, math.floor(cz), "lamp")
        zet(W, math.floor(cx) + 1, top + 2, math.floor(cz), "roze_wol")
        zet(W, math.floor(cx) + 2, top + 2, math.floor(cz), "roze_wol")
        zet(W, math.floor(cx) + 1, top + 1, math.floor(cz), "roze_wol")
    return top


# ============================================================================================ muur
def muur_lijn(W, p0, p1, h=16, boog=3.0, nat=None, seed=0, dak=True):
    """Stadsmuur langs p0 -> p1 (x, z), bollend naar buiten (weg van het midden). nat(X, Z) -> bool-array: daar
    wordt de muur een arcade (bogen over het water)."""
    p0, p1 = np.array(p0, float), np.array(p1, float)
    d = p1 - p0
    L = float(np.hypot(*d))
    dx, dz = d / L
    nx, nz = dz, -dx
    mid = (p0 + p1) / 2
    if nx * mid[0] + nz * mid[1] < 0:
        nx, nz = -nx, -nz
    lo = np.minimum(p0, p1) - 16
    hi = np.maximum(p0, p1) + 16
    if not W.raakt(lo[0], Y0 - 10, lo[1], hi[0], Y0 + h + 14, hi[1]):
        return
    X, Z = W.XX, W.ZZ
    u = (X - p0[0]) * dx + (Z - p0[1]) * dz
    vr = (X - p0[0]) * nx + (Z - p0[1]) * nz
    tt = np.clip(u / L, 0, 1)
    v = vr - boog * np.sin(math.pi * tt)
    langs = (u >= -1) & (u <= L + 1)
    water = nat(X, Z) if nat is not None else np.zeros(X.shape, bool)
    def P(uu, vv):
        bw = boog * math.sin(math.pi * min(1, max(0, uu / L)))
        return p0[0] + dx * uu + nx * (vv + bw), p0[1] + dz * uu + nz * (vv + bw)
    um = np.mod(u, 9.0)
    yt = Y0 + h
    nul = np.zeros(X.shape)

    def K(bot, top, blok, m):
        W.kolom(nul + bot if np.ndim(bot) == 0 else bot, nul + top if np.ndim(top) == 0 else top, blok, mask=langs & m)

    kern = np.abs(v) <= 2.5
    # kern: baksteen met stenen sokkelband en koperen band onder de weergang; over water een arcade
    a = (np.mod(u, 14.0) - 7.0) / 5.6
    pijler = np.abs(a) > 1
    boog_bot = np.where(pijler, Y0 - 8, Y0 - 3 + 1 + 6.5 * np.sqrt(np.clip(1 - a * a, 0, 1)))
    bot = np.where(water, boog_bot, Y0 - 4)
    mixk = W.kies([b("baksteen"), b("baksteen_bruin"), b("baksteen_donker")], [0.82, 0.12, 0.06], X, 0, Z, seed=seed + 3)
    K(bot, yt - 3, mixk, kern)
    K(bot, bot + 0.0, b("messing"), kern & water & ~pijler)
    K(Y0 + 1, Y0 + 1, b("steen"), kern & ~water)
    K(yt - 2, yt - 2, b("kkoper2"), kern)
    K(yt - 1, yt, b("baksteen"), kern)
    # blinde bogen: 1 blok verdiept tussen de steunberen, met een gloeiend schietgat
    bu = np.mod(u, 9.0) - 5.5
    boogtop = Y0 + 9 + 2.6 * np.sqrt(np.clip(1 - (bu / 2.6) ** 2, 0, 1))
    nis = (v > 1.5) & (v <= 2.5) & (np.abs(bu) <= 2.6) & ~water
    K(Y0 + 2, boogtop, "minecraft:air", nis)
    K(Y0 + 2, Y0 + 2, b("baksteen_donker"), nis)
    gat = (v > 0.5) & (v <= 1.5) & (np.abs(bu) < 0.6) & ~water
    K(Y0 + 6, Y0 + 9, b("raamlicht"), gat)
    K(boogtop + 0.5, boogtop + 0.5, b("steen"), (v > 1.5) & (v <= 2.5) & (np.abs(bu) <= 2.9) & (np.abs(bu) > 1.2) & ~water)
    # talud (schuine voet) buiten en binnen
    for (va, vb, top) in ((2.5, 3.5, Y0 + 2), (3.5, 4.5, Y0), (4.5, 5.5, Y0 - 1)):
        K(Y0 - 4, top, b("steen"), (v > va) & (v <= vb) & ~water)
    K(Y0 - 4, Y0 + 1, b("steen"), (v < -2.5) & (v >= -3.5) & ~water)
    # steunberen met getrapte kap
    beer = (um < 2.0) & ~water
    K(Y0 - 4, Y0 + 11, b("baksteen"), beer & (v > 2.5) & (v <= 3.5))
    K(Y0 - 4, Y0 + 7, b("baksteen"), beer & (v > 3.5) & (v <= 4.5))
    K(Y0 + 12, Y0 + 12, b("steen"), beer & (v > 2.5) & (v <= 3.5))
    K(Y0 + 8, Y0 + 8, b("steen"), beer & (v > 3.5) & (v <= 4.5))
    # overkragende weergang (machicoulis) op consoles, met kantelen
    over = (v > 2.5) & (v <= 3.5)
    K(yt - 1, yt + 1, b("baksteen"), over)
    K(yt + 2, yt + 2, b("baksteen"), over & (np.mod(u, 3.0) < 1.5))
    K(yt + 2, yt + 2, b("baksteen"), (v < -2.5) & (v >= -3.5) & (np.mod(u, 3.0) < 1.5) & False)
    # vadsleiding onder de weergang: gloeiend glas met koperen flenzen
    leid = (v > 2.5) & (v <= 3.2) & (um >= 2.0)
    K(yt - 4, yt - 4, b("glas"), leid & (np.mod(u, 6.0) >= 1))
    K(yt - 4, yt - 4, b("kkoper"), leid & (np.mod(u, 6.0) < 1))
    # binnenkant: leuning en een overdekte weergang (koperen dakje op paaltjes)
    K(yt + 1, yt + 1, "minecraft:dark_oak_fence", (v >= -2.5) & (v < -1.5))
    if dak:
        paal = (np.mod(u, 6.0) < 1) & ((np.abs(v + 2.0) < 0.5) | (np.abs(v - 2.0) < 0.5))
        K(yt + 1, yt + 3, "minecraft:dark_oak_fence", paal)
        K(yt + 4, yt + 4, "guhs:vw_weergangdak_plaat[type=bottom,waterlogged=false]" if VP.DECO else plaat("kkoper2", "bottom"),
          (np.abs(v) <= 3.0) & (np.abs(v) > 1.0))
        K(yt + 4, yt + 4, b("kkoper3"), np.abs(v) <= 1.0)
        K(yt + 5, yt + 5, plaat("kkoper3", "bottom"), np.abs(v) <= 0.5)
    # losse details langs de lijn
    fac_in = _facing(-nx, -nz)
    n_u = int(L)
    for ui in range(0, n_u + 1):
        x, z = P(ui + 0.5, 3.0)
        if nat is not None and bool(np.asarray(nat(np.array([x]), np.array([z])))[0]):
            continue
        r9 = ui % 9
        if r9 in (2, 3, 4, 5, 6, 7, 8):
            # consoles onder de weergang
            zet(W, math.floor(x), yt - 2, math.floor(z), f"guhs:vw_machicoulis[facing={_facing(nx, nz)}]" if VP.DECO
                else trap("baksteen", fac_in, "top"))
        if dak and ui % 6 == 3:
            xm, zm = P(ui + 0.5, 0.0)
            zet(W, math.floor(xm), yt + 3, math.floor(zm), "lantaarn_h")
        if r9 == 1:
            xb, zb = P(ui + 0.5, 4.0)
            zet(W, math.floor(xb), Y0 + 9, math.floor(zb), "lantaarn")
        if ui % 27 == 14 and 6 < ui < n_u - 6:
            xv, zv = P(ui + 0.5, 3.6)
            vaandel(W, xv, yt - 5, zv, dx, dz, L=9, w=3, kleur="roze_wol" if (ui // 27) % 2 else "minecraft:magenta_wool",
                    embleem="messing")
        if ui % 54 == 41 and 8 < ui < n_u - 8:
            xe, ze = P(ui + 0.5, 5.0)
            erkertorentje(W, xe, ze, yt)


def erkertorentje(W, x, z, yt):
    """Hangend erkertorentje (bartizan) op een kraag van consoles, met puntdakje en lampje."""
    for i, r in enumerate((0.9, 1.5, 2.0)):
        W.cilinder(x, z, r, yt - 5 + i, yt - 5 + i, b("steen"))
    W.cilinder(x, z, 2.2, yt - 2, yt + 2, b("baksteen"))
    W.cilinder(x, z, 2.2, yt, yt + 1, b("glas"), hollow=0.8)
    W.cilinder(x, z, 1.4, yt, yt + 1, b("gloed"))
    for i in range(5):
        W.cilinder(x, z, max(0.4, 2.8 - i * 0.6), yt + 3 + i, yt + 3 + i, b("kkoper3"))
    zet(W, math.floor(x), yt + 8, math.floor(z), staaf("y"))
    zet(W, math.floor(x), yt + 9, math.floor(z), "lamp")


def toren(W, cx, cz, h=32, r=5.5, stijl="ui", seed=0, buiten=None):
    """Getrapte wachttoren: talud, schacht met banden en ramen, consolering + omloop met kantelen, smallere
    bovenste trommel met boogramen en een koepel (ui/spits/lantaarn)."""
    if not W.raakt(cx - r - 4, Y0 - 6, cz - r - 4, cx + r + 4, Y0 + h + 40, cz + r + 4):
        return
    y = Y0
    W.cilinder(cx, cz, r + 2.2, y - 6, y + 1, b("steen"))
    W.cilinder(cx, cz, r + 1.3, y + 2, y + 3, b("steen"))
    mixk = lambda X, Y, Z, m: W.kies([b("baksteen"), b("baksteen_bruin")], [0.88, 0.12], X, Y, Z, seed=seed)
    W.cilinder(cx, cz, r, y + 4, y + h, None, mixfn=mixk)
    for yy in range(y + 10, y + h - 2, 9):
        W.cilinder(cx, cz, r + 0.5, yy, yy, b("kkoper2"))
    # spleetramen op vier zijden, versprongen
    for k_, yy in enumerate(range(y + 7, y + h - 4, 7)):
        for a in range(4):
            t = a * math.pi / 2 + (k_ % 2) * math.pi / 4
            px, pz = cx + math.cos(t) * (r - 0.3), cz + math.sin(t) * (r - 0.3)
            for i in range(3):
                zet(W, math.floor(px), yy + i, math.floor(pz), "raamlicht" if i < 2 else "steen")
    # consolering en omloop
    W.cilinder(cx, cz, r + 0.9, y + h + 1, y + h + 1, b("steen"))
    W.cilinder(cx, cz, r + 1.8, y + h + 2, y + h + 3, b("baksteen"))
    W.cilinder(cx, cz, r + 1.8, y + h + 4, y + h + 4, b("steen"))
    for a in range(int(2 * math.pi * (r + 1.6) / 2)):
        t = a * 2 * math.pi / int(2 * math.pi * (r + 1.6) / 2)
        if a % 2 == 0:
            zet(W, math.floor(cx + math.cos(t) * (r + 1.3)), y + h + 5, math.floor(cz + math.sin(t) * (r + 1.3)), "baksteen")
    # lampjes onder de consoles
    for a in range(6):
        t = a * math.pi / 3 + 0.3
        zet(W, math.floor(cx + math.cos(t) * (r + 1.6)), y + h + 1, math.floor(cz + math.sin(t) * (r + 1.6)), "lantaarn_h")
    # bovenste trommel
    r2 = max(2.5, r - 1.6)
    ht = 7
    W.cilinder(cx, cz, r2, y + h + 5, y + h + 5 + ht, b("kkoper1"))
    W.cilinder(cx, cz, r2 + 0.4, y + h + 5 + ht, y + h + 5 + ht, b("messing"))
    n_r = 8
    for a in range(n_r):
        t = a * 2 * math.pi / n_r
        px, pz = cx + math.cos(t) * (r2 - 0.2), cz + math.sin(t) * (r2 - 0.2)
        for i in range(2, 6):
            zet(W, math.floor(px), y + h + 5 + i, math.floor(pz), "glas" if i < 5 else "messing")
    W.cilinder(cx, cz, r2 - 1, y + h + 6, y + h + 9, b("gloed"))
    top = koepel(W, cx, cz, y + h + 6 + ht, r2 + 0.6 if stijl != "lantaarn" else r2 + 0.3, stijl)
    # gloeiende vadsleiding langs de buitenkant omhoog naar de koepel (zichtbare stroom)
    if buiten is not None:
        bx, bz = buiten
        px, pz = cx + bx * (r + 0.4), cz + bz * (r + 0.4)
        for yy in range(y + 4, y + h + 1):
            zet(W, math.floor(px), yy, math.floor(pz), "glas" if yy % 5 else "kkoper")
    return top


def bastion(W, cx, cz, h=18, r=7.0, seed=0):
    """Lage, ronde bastion-uitbouw: talud, kantelen op consoles, wachthuisje met lantaarnkoepel en een teslabol."""
    if not W.raakt(cx - r - 4, Y0 - 6, cz - r - 4, cx + r + 4, Y0 + h + 20, cz + r + 4):
        return
    W.cilinder(cx, cz, r + 2.0, Y0 - 6, Y0 + 2, b("steen"))
    W.cilinder(cx, cz, r, Y0 + 3, Y0 + h, b("baksteen"))
    W.cilinder(cx, cz, r + 0.5, Y0 + 9, Y0 + 9, b("kkoper2"))
    W.cilinder(cx, cz, r + 0.8, Y0 + h + 1, Y0 + h + 1, b("steen"))
    W.cilinder(cx, cz, r + 1.5, Y0 + h + 2, Y0 + h + 3, b("baksteen"))
    n = int(2 * math.pi * (r + 1.2) / 2)
    for a in range(n):
        t = a * 2 * math.pi / n
        if a % 2 == 0:
            zet(W, math.floor(cx + math.cos(t) * (r + 1.1)), Y0 + h + 4, math.floor(cz + math.sin(t) * (r + 1.1)), "baksteen")
        if a % 4 == 1:
            zet(W, math.floor(cx + math.cos(t) * (r + 1.4)), Y0 + h + 1, math.floor(cz + math.sin(t) * (r + 1.4)), "lantaarn_h")
        if a % 3 == 0:
            for i in range(2):
                zet(W, math.floor(cx + math.cos(t) * (r - 0.3)), Y0 + 12 + i, math.floor(cz + math.sin(t) * (r - 0.3)), "raamlicht")
    # wachthuisje
    W.cilinder(cx, cz, 2.6, Y0 + h + 4, Y0 + h + 7, b("hout"))
    koepel(W, cx, cz, Y0 + h + 8, 2.4, "lantaarn", spits=False)
    zet(W, math.floor(cx), Y0 + h + 15, math.floor(cz), staaf("y"))
    W.bol((cx, Y0 + h + 17.5, cz), 1.6, b("kkoper1"))
    zet(W, math.floor(cx), Y0 + h + 17, math.floor(cz), "gloed")
    vonk(W, math.floor(cx), Y0 + h + 17, math.floor(cz), n=8, seed=seed)


# ============================================================================================ Zuidpoort
def zuidpoort(W, cx=0, z=225):
    """Monumentaal poortgebouw aan het kanaal. Zuidgevel op z + 8."""
    if not W.raakt(cx - 26, Y0 - 6, z - 14, cx + 26, Y0 + 70, z + 16):
        return
    zf = z + 8               # voorgevel
    x1, x2 = cx - 8, cx + 8
    # sokkel + talud
    doos(W, x1 - 1, Y0 - 6, z - 7, x2 + 1, Y0 + 1, zf + 1, "steen")
    doos(W, x1, Y0 + 2, z - 7, x2, Y0 + 30, zf, "baksteen")
    for yy in (Y0 + 2, Y0 + 16):
        doos(W, x1, yy, zf, x2, yy, zf, "steen")
    doos(W, x1, Y0 + 29, zf + 1, x2, Y0 + 29, zf + 1, trap("steen", "north", "top"))
    # spitsboog door het gebouw, twee verspringende archivolten
    def top_(i):
        return Y0 + 14 - int(abs(i) ** 1.6 * 0.42)
    for i in range(-4, 5):
        doos(W, cx + i, Y0, z - 7, cx + i, top_(i), zf + 1, "minecraft:air")   # [zone 7 kaart] from the street level
    doos(W, cx - 4, Y0 - 1, z - 7, cx + 4, Y0 - 1, zf + 1, "steen2")   # [zone 7 kaart] gate floor flush with the street
    for i in range(-5, 6):
        zet(W, cx + i, top_(i * 0.85) + 1, zf, "messing")
        zet(W, cx + i, top_(i * 0.85) + 1, zf + 1, "messing")
    for i in range(-6, 7):
        zet(W, cx + i, top_(i * 0.72) + 2, zf + 1, "kkoper")
    for s in (-1, 1):
        doos(W, cx + s * 5, Y0 + 1, zf + 1, cx + s * 6, Y0 + 9, zf + 1, "steen")
        doos(W, cx + s * 5, Y0 + 10, zf + 1, cx + s * 6, Y0 + 10, zf + 2, "messing")
        zet(W, cx + s * 6, Y0 + 9, zf + 2, "lantaarn_h")
    # messing valhek, half opgehaald
    for i in range(-4, 5):
        for yy in range(Y0 + 6, top_(i) + 1):
            zet(W, cx + i, yy, zf - 3, "guhs:vw_valhek[axis=x]" if VP.DECO else ("minecraft:waxed_copper_bars" if i % 2 else "messing"))
    for yy in range(Y0 + 2, Y0 + 12, 3):
        zet(W, cx, yy + 2, z - 2, "lantaarn_h")
    doos(W, cx - 3, Y0 + 1, z - 6, cx + 3, Y0 + 1, z - 6, "minecraft:air")
    # vadsklok met tandwiel erachter
    yc = Y0 + 22
    if VP.DECO:   # [zone 7 kaart] the real vadsklok (5x5, stopped while the city is silent: aan=false until main step 4)
        tandwiel(W, (cx + 0.5, yc, zf + 0.5), 7.0, "z", 1, "kkoper", "messing", spaken=8, fase=0.15)
        doos(W, cx - 2, yc - 2, zf + 1, cx + 2, yc + 2, zf + 1, "minecraft:air")
        zet(W, cx, yc, zf + 1, "guhs:vw_vadsklok[aan=false,facing=south,maat=3]")
    else:
        tandwiel(W, (cx + 0.5, yc, zf + 1), 7.0, "z", 1, "kkoper", "messing", spaken=8, fase=0.15)
    if not VP.DECO:
        schijf(W, (cx + 0.5, yc, zf + 2), 5.0, "z", 1, "papier")
        ring(W, (cx + 0.5, yc, zf + 3), 5.6, "z", 1, "messing", 1.3)
    for a in (range(12) if not VP.DECO else ()):
        t = a * math.pi / 6
        zet(W, math.floor(cx + 0.5 + math.cos(t) * 4.1), math.floor(yc + math.sin(t) * 4.1), zf + 2,
            "magenta" if a % 3 == 0 else "zwart")
    for i in (range(4) if not VP.DECO else ()):
        zet(W, cx, yc + i, zf + 3, "zwart")
    for i in (range(3) if not VP.DECO else ()):
        zet(W, cx + i, yc - i, zf + 3, "zwart")
    if not VP.DECO:
        zet(W, cx, yc, zf + 3, "messing")
    # trapgevel met guh-kop en pinakels
    for k_ in range(6):
        w = 8 - k_ * 1.4
        y1, y2 = Y0 + 31 + k_ * 2, Y0 + 32 + k_ * 2
        doos(W, int(cx - w), y1, z - 7, int(cx + w), y2, zf, "baksteen")
        doos(W, int(cx - w), y2 + 1, zf, int(cx + w), y2 + 1, zf, plaat("steen", "bottom"))
        for s in (-1, 1):
            zet(W, int(cx + s * w), y2 + 1, zf, "messing")
            if k_ % 2 == 0:
                zet(W, int(cx + s * w), y2 + 2, zf, "lamp")
    # koperen dak achter de gevel
    for k_ in range(9):
        doos(W, x1 + k_, Y0 + 31 + k_, z - 7, x2 - k_, Y0 + 31 + k_, zf - 1, "kkoper3")
    guhgezicht(W, cx, Y0 + 37, zf + 1, (0, 1), s=1.5, huid="roze_wol")
    for i in range(6):
        zet(W, cx, Y0 + 44 + i, zf - 3, staaf("y") if i < 5 else "lamp")
    # glazen schuifraampjes en balkonnetje onder de klok
    doos(W, cx - 4, Y0 + 15, zf + 1, cx + 4, Y0 + 15, zf + 2, plaat("kkoper2", "top"))
    for x in range(cx - 4, cx + 5):
        zet(W, x, Y0 + 16, zf + 2, "minecraft:waxed_copper_bars")
    W.wguh(cx + 2.5, Y0 + 16, zf + 1.5, 0, skin="guh_golden")
    # lieren met kettingen naar de ophaalbrug
    for s in (-1, 1):
        tandwiel(W, (cx + s * 6.5, Y0 + 12.5, zf + 2), 2.6, "z", 1, "messing", "koper", tanden=9, spaken=4, fase=0.4 * s)
        tandwiel(W, (cx + s * 9.5, Y0 + 15.5, zf + 2), 1.6, "z", 1, "kkoper1", "messing", tanden=7, spaken=3)
    # trommeltorens met uikoepel, vaandels en gloeileiding
    for s in (-1, 1):
        tx = cx + s * 14
        toren(W, tx, z + 2, h=34, r=6.5, stijl="ui", seed=7 + s, buiten=(0, 1))
        vaandel(W, tx + 0.5, Y0 + 30, z + 2 + 7.6, 1, 0, L=14, w=3, kleur="roze_wol", embleem="messing")
        guhgezicht(W, tx, Y0 + 22, z + 2 + 7, (0, 1), s=0.8, huid="roze_wol", oor=False) if False else None
    # sierlantaarns voor de poort
    for s in (-1, 1):
        sierlantaarn(W, cx + s * 7, Y0, zf + 3, h=6, as_="x")
    W.label(cx, Y0 + 52, zf, "De Zuidpoort (poortgebouw met vadsklok)")


# ============================================================================================ ophaalbrug
def ophaalbrug(W, cx, z1, z2, yw):
    """Boogbrug met ophaalbaar middendek: messing boogspanten met kettinghangers, sierlantaarns, gloeileiding,
    brughoofd met poortboog en twee guh-beelden op de Zijdeland-oever."""
    if not W.raakt(cx - 24, yw - 8, z1 - 12, cx + 24, Y0 + 40, z2 + 22):
        return
    zm = (z1 + z2) / 2.0
    half = (z2 - z1) / 2.0
    for z in range(z1, z2 + 1):
        # [zone 7 kaart] run-over rule: the deck rises in HALF steps (slabs), from the street level at both ends
        l2 = int(round(3 * (1 - ((z - zm) / half) ** 2)))
        y = Y0 - 1 + l2 // 2
        doos(W, cx - 5, y, z, cx + 5, y, z, "kkoper1" if z % 4 else "messing")
        doos(W, cx - 5, y + 1, z, cx + 5, y + 4, z, "minecraft:air")
        if l2 % 2:
            doos(W, cx - 5, y + 1, z, cx + 5, y + 1, z, plaat("kkoper1", "bottom"))
        doos(W, cx - 5, y - 1, z, cx + 5, y - 1, z, "hout")
        doos(W, cx - 6, y - 2, z, cx + 6, y - 2, z, trap("steen", "south", "top") if False else "steen")
        for s in (-1, 1):
            zet(W, cx + s * 6, y + 1, z, "messing")
            zet(W, cx + s * 6, y + 2, z, "minecraft:waxed_copper_bars")
            zet(W, cx + s * 7, y - 1, z, "glas" if z % 5 else "kkoper")
        # boogspanten
        for s in (-1, 1):
            hb = int(round(9 * (1 - ((z - zm) / (half + 1)) ** 2)))
            zet(W, cx + s * 6, Y0 + 2 + hb, z, "guhs:vw_brugspant[axis=z]" if VP.DECO else "messing")
            zet(W, cx + s * 6, Y0 + 1 + hb, z, "guhs:vw_brugspant[axis=z]" if VP.DECO else "kkoper")
            if z % 3 == 0 and hb > 2:
                for yy in range(y + 2, Y0 + 1 + hb):
                    zet(W, cx + s * 6, yy, z, ketting("y", "copper_chain"))
    # naad van het ophaalbare middendeel
    doos(W, cx - 5, Y0, int(zm), cx + 5, Y0, int(zm), plaat("messing", "bottom"))
    # pijlers met ijsbrekers
    for zz in (int(zm) - 5, int(zm) + 5):
        doos(W, cx - 7, yw - 6, zz - 1, cx + 7, Y0 - 2, zz + 1, "steen")
        for s in (-1, 1):
            W.cilinder(cx + s * 8 + 0.5, zz + 0.5, 1.6, yw - 6, Y0 - 1, b("steen"))
            zet(W, cx + s * 8, Y0, zz, "lantaarn")
    # sierlantaarns op de bogen
    for z in (z1 + 2, int(zm) - 6, int(zm) + 6, z2 - 2):
        for s in (-1, 1):
            zet(W, cx + s * 6, Y0 + 2, z, "minecraft:waxed_copper_bars")
            zet(W, cx + s * 6, Y0 + 3, z, "lantaarn")
    # kettingen van de lieren in het poortgebouw naar het middendek
    for s in (-1, 1):
        kabel(W, (cx + s * 6.5, Y0 + 12, z1 - 4), (cx + s * 5, Y0 + 2, int(zm)), doorzak=1.5)
    # brughoofd op de Zijdeland-oever: lage poortboog met twee spitstorentjes en guh-beelden
    zb = z2 + 9
    doos(W, cx - 9, Y0 - 3, z2 + 1, cx + 9, Y0 - 2, zb + 5, "steen")
    doos(W, cx - 9, Y0 - 1, z2 + 1, cx + 9, Y0 - 1, zb + 5, "steen2")   # [zone 7 kaart] bridgehead flush with the road
    doos(W, cx - 9, Y0, z2 + 1, cx + 9, Y0 + 2, zb + 5, "minecraft:air")
    for s in (-1, 1):
        px = cx + s * 7
        doos(W, px - 1, Y0, zb, px + 1, Y0 + 9, zb + 2, "baksteen")
        doos(W, px - 2, Y0, zb - 1, px + 2, Y0 + 1, zb + 3, "steen")
        doos(W, px - 2, Y0 + 10, zb - 1, px + 2, Y0 + 10, zb + 3, "messing")
        koepel(W, px + 0.5, zb + 1.5, Y0 + 11, 2.2, "spits")
        zet(W, px, Y0 + 7, zb + 3, "lantaarn_h")
        guhbeeld(W, cx + s * 14, zb + 1, Y0, kant=(0, 1))
        for z in (z2 + 3, zb - 2):
            sierlantaarn(W, cx + s * 9, Y0, z, h=5, as_="z")
    for i in range(-6, 7):
        top = Y0 + 7 + int(math.sqrt(max(0, 36 - i * i)) * 0.4)
        doos(W, cx + i, top, zb, cx + i, Y0 + 9, zb + 2, "baksteen")
        zet(W, cx + i, top, zb + 3, "messing")
    doos(W, cx - 6, Y0 + 10, zb, cx + 6, Y0 + 10, zb + 2, "kkoper2")
    zet(W, cx, Y0 + 8, zb + 1, "lantaarn_h")
    W.label(cx, Y0 + 26, z2 + 5, "De Koperen Ophaalbrug")
