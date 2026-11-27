"""Gedeelde tekenstijl voor de Vadswatt-outlines: perkament, inkt, roze vadskracht.
Alles in blokcoördinaten (x = oost, z = zuid; noord boven). Matplotlib, geen 3D.
"""
import os, sys, math
import numpy as np
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib import font_manager as fm
from matplotlib import patheffects as pe
from matplotlib.patches import Polygon, Circle, Ellipse, Wedge, Rectangle, FancyBboxPatch, PathPatch, Arc
from matplotlib.path import Path
from scipy.interpolate import splprep, splev

HERE = os.path.dirname(os.path.abspath(__file__))
BRON = os.path.dirname(HERE)
OUTDIR = os.path.abspath(os.path.join(BRON, "..", "outlines"))
os.makedirs(OUTDIR, exist_ok=True)
if BRON not in sys.path:
    sys.path.insert(0, BRON)

FD = "C:/Windows/Fonts/"
for f in ("georgia.ttf", "georgiab.ttf", "georgiai.ttf", "georgiaz.ttf", "segoeui.ttf", "segoeuib.ttf",
          "segoeuii.ttf", "segoepr.ttf", "segoeprb.ttf"):
    try:
        fm.fontManager.addfont(FD + f)
    except Exception:
        pass
SERIF = "Georgia"
SANS = "Segoe UI"
HAND = "Segoe Print"

# ---------------------------------------------------------------------------------------------- palet
PAPIER = "#f5ecd9"
PAPIER2 = "#ede0c6"
INKT = "#3a2a22"
INKT2 = "#6b5446"
GRIJS = "#8b8079"
VADS = "#e23d8a"
VADS_L = "#ff8fc4"
VADS_D = "#a8195c"
KOPER = "#b8693a"
KOPER_L = "#dca07a"
GROENKOPER = "#4f9a86"
GROENKOPER_L = "#9fd0c0"
MESSING = "#c79a2a"
MESSING_L = "#ecd48a"
BAKSTEEN = "#a9553f"
BAKSTEEN_L = "#d9a08c"
WATER = "#9fc6d8"
WATER_D = "#5d8fa8"
GRAS = "#d3dfaa"
GRAS2 = "#bfd294"
BOS = "#7e9f66"
BOS_D = "#56774a"
AKKER = "#e6d58f"
ZAND = "#f2d3c4"
ZAND_D = "#d9a99a"
STRAAT = "#f7efdf"
BEBOUWD = "#c9a58c"
BEBOUWD_D = "#a07a64"
GRAUW = "#8a8a92"
GRAUW_L = "#c4c4ca"
STEEN = "#b9ada0"

WIJKKLEUR = {
    "Ambachtswijk": "#d9875a",
    "Uitvinderswijk": "#9b7fc4",
    "Stationswijk": "#d9a441",
    "Havenwijk": "#5f9cc4",
    "Hoedenkwartier": "#c76b8c",
    "Marktkwartier": "#8fb36a",
}


def halo(w=3, kl=PAPIER):
    return [pe.withStroke(linewidth=w, foreground=kl)]


def figuur(wpx=2400, hpx=2400, dpi=200):
    fig = plt.figure(figsize=(wpx / dpi, hpx / dpi), dpi=dpi)
    fig.patch.set_facecolor(PAPIER)
    return fig


def paneel(fig, rect, x1, z1, x2, z2, rand=True, kl=None):
    """Axes in blokcoördinaten, noord boven (z naar beneden)."""
    ax = fig.add_axes(rect)
    ax.set_xlim(x1, x2)
    ax.set_ylim(z2, z1)
    ax.set_aspect("equal", adjustable="box")
    ax.set_xticks([])
    ax.set_yticks([])
    ax.set_facecolor(kl or PAPIER)
    for s in ax.spines.values():
        s.set_visible(rand)
        s.set_color(INKT2)
        s.set_linewidth(1.2)
    return ax


def zijpaneel(fig, rect, x1, y1, x2, y2, rand=True, kl=None):
    """Axes voor vooraanzicht/doorsnede: x horizontaal, y omhoog (blokken)."""
    ax = fig.add_axes(rect)
    ax.set_xlim(x1, x2)
    ax.set_ylim(y1, y2)
    ax.set_aspect("equal", adjustable="box")
    ax.set_xticks([])
    ax.set_yticks([])
    ax.set_facecolor(kl or PAPIER)
    for s in ax.spines.values():
        s.set_visible(rand)
        s.set_color(INKT2)
        s.set_linewidth(1.2)
    return ax


def raster(ax, stap=1, sterk=5, kl="#d8c9ad"):
    x1, x2 = sorted(ax.get_xlim())
    y1, y2 = sorted(ax.get_ylim())
    for v in np.arange(math.floor(x1), math.ceil(x2) + 1, stap):
        lw = 0.55 if v % sterk == 0 else 0.22
        ax.axvline(v, color=kl, lw=lw, zorder=0)
    for v in np.arange(math.floor(y1), math.ceil(y2) + 1, stap):
        lw = 0.55 if v % sterk == 0 else 0.22
        ax.axhline(v, color=kl, lw=lw, zorder=0)


# ---------------------------------------------------------------------------------------------- vormen
def wiebel(pts, amp=0.6, stap=None, seed=0, gesloten=False):
    """Hand-getekend: herbemonster een lijn en geef hem een zachte, lage-frequentie afwijking loodrecht."""
    p = np.asarray(pts, float)
    if gesloten:
        p = np.vstack([p, p[:1]])
    d = np.hypot(*np.diff(p, axis=0).T)
    L = d.sum()
    if L == 0:
        return p
    stap = stap or max(L / 400, 0.5)
    n = max(int(L / stap), 2)
    s = np.concatenate([[0], np.cumsum(d)])
    t = np.linspace(0, L, n)
    x = np.interp(t, s, p[:, 0])
    y = np.interp(t, s, p[:, 1])
    rng = np.random.RandomState(abs(int(seed)) % (2 ** 31))
    ph = rng.rand(3) * 6.28
    fr = (2 + rng.rand(3) * 3) * 2 * math.pi / max(L, 1)
    off = amp * (np.sin(t * fr[0] * 3 + ph[0]) * 0.5 + np.sin(t * fr[1] * 7 + ph[1]) * 0.3 + np.sin(t * fr[2] * 17 + ph[2]) * 0.2)
    if gesloten:
        off = off * 1.0
        off[-1] = off[0]
    dx = np.gradient(x)
    dy = np.gradient(y)
    nl = np.hypot(dx, dy) + 1e-9
    return np.c_[x - dy / nl * off, y + dx / nl * off]


def glad(pts, n=300, gesloten=True, s=0):
    """Gladde spline door controlepunten."""
    p = np.asarray(pts, float)
    if gesloten:
        p = np.vstack([p, p[:1]])
    k = min(3, len(p) - 1)
    tck, u = splprep([p[:, 0], p[:, 1]], s=s, per=1 if gesloten else 0, k=k)
    uu = np.linspace(0, 1, n)
    x, y = splev(uu, tck)
    return np.c_[x, y]


def blob(cx, cz, r, n=9, var=0.25, seed=0, rz=None, rot=0.0):
    rng = np.random.RandomState(abs(int(seed)) % (2 ** 31))
    rz = rz or r
    a = np.linspace(0, 2 * math.pi, n, endpoint=False) + rng.rand() * 0.5
    rr = 1 + (rng.rand(n) - 0.5) * 2 * var
    x = np.cos(a) * r * rr
    z = np.sin(a) * rz * rr
    c, s_ = math.cos(rot), math.sin(rot)
    pts = np.c_[cx + x * c - z * s_, cz + x * s_ + z * c]
    return glad(pts, n=160)


def vlak(ax, pts, fc, ec=INKT, lw=1.2, z=2, alpha=1.0, hatch=None, wb=0.0, seed=0, ls="-"):
    p = wiebel(pts, wb, seed=seed, gesloten=True) if wb else np.asarray(pts)
    poly = Polygon(p, closed=True, fc=fc, ec=ec, lw=lw, zorder=z, alpha=alpha, hatch=hatch, ls=ls, joinstyle="round")
    ax.add_patch(poly)
    return poly


def lijn(ax, pts, kl=INKT, lw=1.2, z=3, wb=0.0, seed=0, ls="-", alpha=1.0, cap="round"):
    p = wiebel(pts, wb, seed=seed) if wb else np.asarray(pts, float)
    ax.plot(p[:, 0], p[:, 1], color=kl, lw=lw, zorder=z, ls=ls, alpha=alpha, solid_capstyle=cap,
            solid_joinstyle="round", dash_capstyle="round")
    return p


def cirkel(ax, x, z, r, fc, ec=INKT, lw=1.2, zo=3, alpha=1.0, ls="-", hatch=None):
    c = Circle((x, z), r, fc=fc, ec=ec, lw=lw, zorder=zo, alpha=alpha, ls=ls, hatch=hatch)
    ax.add_patch(c)
    return c


def ring_(ax, x, z, r, kl=INKT, lw=1.2, zo=3, ls="-", alpha=1.0):
    return cirkel(ax, x, z, r, "none", kl, lw, zo, alpha, ls)


def boog(ax, x, z, r, a0, a1, kl=INKT, lw=1.2, zo=3, ls="-", n=120):
    a = np.radians(np.linspace(a0, a1, n))
    return lijn(ax, np.c_[x + np.cos(a) * r, z + np.sin(a) * r], kl, lw, zo, ls=ls)


def ringvlak(ax, x, z, r1, r2, fc, ec=INKT, lw=1.0, zo=2, a0=0, a1=360, alpha=1.0, hatch=None):
    w = Wedge((x, z), r2, a0, a1, width=r2 - r1, fc=fc, ec=ec, lw=lw, zorder=zo, alpha=alpha, hatch=hatch)
    ax.add_patch(w)
    return w


def boogvlak(x, z, r1, r2, a0, a1, n=80):
    """Polygon van een ringsegment (graden, z naar beneden => hoeken met de klok mee op de kaart)."""
    a = np.radians(np.linspace(a0, a1, n))
    buiten = np.c_[x + np.cos(a) * r2, z + np.sin(a) * r2]
    binnen = np.c_[x + np.cos(a[::-1]) * r1, z + np.sin(a[::-1]) * r1]
    return np.vstack([buiten, binnen])


def tekst(ax, x, z, t, sz=9, kl=INKT, font=SANS, w="normal", st="normal", ha="center", va="center", h=2.5,
          rot=0, zo=20, hk=PAPIER, ls=1.0):
    return ax.text(x, z, t, fontsize=sz, color=kl, family=font, weight=w, style=st, ha=ha, va=va, rotation=rot,
                   zorder=zo, path_effects=halo(h, hk) if h else None, linespacing=ls)


def pijl(ax, p0, p1, kl=INKT, lw=1.2, zo=6, kop=8, ls="-"):
    ax.annotate("", xy=p1, xytext=p0, arrowprops=dict(arrowstyle="-|>", color=kl, lw=lw, mutation_scale=kop,
                                                       shrinkA=0, shrinkB=0, ls=ls), zorder=zo)


def maat(ax, p0, p1, t, off=3.0, kl="#3d5f8a", sz=7, zo=15, kant=1):
    """Maatlijn met tikjes en tekst (blokken)."""
    p0, p1 = np.array(p0, float), np.array(p1, float)
    d = p1 - p0
    L = np.hypot(*d)
    if L == 0:
        return
    n = np.array([-d[1], d[0]]) / L * off * kant
    a, b_ = p0 + n, p1 + n
    ax.plot([a[0], b_[0]], [a[1], b_[1]], color=kl, lw=0.8, zorder=zo)
    for q, pp in ((a, p0), (b_, p1)):
        ax.plot([pp[0] + n[0] * 0.15, q[0] + n[0] * 0.25], [pp[1] + n[1] * 0.15, q[1] + n[1] * 0.25], color=kl, lw=0.5, zorder=zo)
        tk = np.array([d[0] + n[0], d[1] + n[1]])
        u = (d / L + n / max(np.hypot(*n), 1e-9)) * 0.7
        ax.plot([q[0] - u[0], q[0] + u[0]], [q[1] - u[1], q[1] + u[1]], color=kl, lw=1.0, zorder=zo)
    m = (a + b_) / 2
    ang = math.degrees(math.atan2(d[1], d[0]))
    inv = ax.yaxis_inverted()
    if inv:
        ang = -ang
    if ang > 90:
        ang -= 180
    if ang < -90:
        ang += 180
    ax.text(m[0], m[1], t, fontsize=sz, color=kl, family=SANS, ha="center", va="center", rotation=ang, zorder=zo + 1,
            path_effects=halo(2.5), weight="bold")


def nummer(ax, x, z, t, r=None, fc=VADS, kl="white", sz=9, ec="white", zo=25, vorm="cirkel"):
    """Genummerde marker (in punten-grootte, schaalvrij)."""
    if vorm == "cirkel":
        ax.plot([x], [z], marker="o", ms=sz * 2.1, mfc=fc, mec=ec, mew=1.6, zorder=zo)
    elif vorm == "ruit":
        ax.plot([x], [z], marker="D", ms=sz * 1.8, mfc=fc, mec=ec, mew=1.6, zorder=zo)
    elif vorm == "vierkant":
        ax.plot([x], [z], marker="s", ms=sz * 1.9, mfc=fc, mec=ec, mew=1.6, zorder=zo)
    ax.text(x, z, t, fontsize=sz, color=kl, family=SANS, weight="bold", ha="center", va="center", zorder=zo + 1)


def ster(ax, x, z, sz=10, kl=VADS_D, zo=24):
    ax.plot([x], [z], marker=(5, 1, 0), ms=sz, mfc="none", mec=kl, mew=1.0, zorder=zo)


def kampvuur(ax, x, z, sz=11, zo=24):
    ax.plot([x], [z], marker="^", ms=sz, mfc="#f28b30", mec=INKT, mew=0.9, zorder=zo)
    ax.plot([x], [z + 0.0], marker="^", ms=sz * 0.45, mfc="#ffd35a", mec="none", zorder=zo + 1)


def kompas(ax, x, z, r, kl=INKT):
    for a, f, lab in ((-90, 1.0, "N"), (0, 0.62, "O"), (90, 0.62, "Z"), (180, 0.62, "W")):
        t = math.radians(a)
        tip = (x + math.cos(t) * r * f, z + math.sin(t) * r * f)
        l = (x + math.cos(t + 2.6) * r * 0.16, z + math.sin(t + 2.6) * r * 0.16)
        rr = (x + math.cos(t - 2.6) * r * 0.16, z + math.sin(t - 2.6) * r * 0.16)
        ax.add_patch(Polygon([tip, l, (x, z)], fc=kl, ec=kl, lw=0.8, zorder=30))
        ax.add_patch(Polygon([tip, rr, (x, z)], fc=PAPIER, ec=kl, lw=0.8, zorder=30))
        lx, lz = x + math.cos(t) * r * (f + 0.22), z + math.sin(t) * r * (f + 0.22)
        ax.text(lx, lz, lab, fontsize=11 if lab == "N" else 8, family=SERIF, weight="bold", color=kl, ha="center",
                va="center", zorder=31)
    ring_(ax, x, z, r * 0.42, kl, 0.8, 30)
    ring_(ax, x, z, r * 0.36, kl, 0.4, 30)


def schaalbalk(ax, x, z, L, n=4, eenheid="blokken", h=None, kl=INKT, sz=8):
    h = h or L * 0.035
    for i in range(n):
        ax.add_patch(Rectangle((x + i * L / n, z), L / n, h, fc=kl if i % 2 == 0 else PAPIER, ec=kl, lw=0.8, zorder=30))
    for i in range(n + 1):
        ax.text(x + i * L / n, z + h * 2.2, f"{int(round(i * L / n))}", fontsize=sz - 1, family=SANS, color=kl,
                ha="center", va="center", zorder=31, path_effects=halo(2))
    ax.text(x + L + h * 1.2, z + h / 2, eenheid, fontsize=sz, family=SANS, color=kl, ha="left", va="center", zorder=31,
            path_effects=halo(2))


def kop(fig, titel, sub=None, kl="#6e2547"):
    fig.patches.append(Rectangle((0, 0.955), 1, 0.045, transform=fig.transFigure, fc=kl, ec="none", zorder=0))
    fig.text(0.015, 0.978, titel, fontsize=20, family=SERIF, weight="bold", color="#fff2f7", va="center", ha="left")
    if sub:
        fig.text(0.985, 0.978, sub, fontsize=9.5, family=SANS, color="#f7d7e6", va="center", ha="right")


def notitie(fig, x, y, t, sz=8.5, w=None, kl=INKT, font=SANS, ha="left", va="top", box=True):
    kw = dict(fontsize=sz, family=font, color=kl, ha=ha, va=va, linespacing=1.35)
    if box:
        kw["bbox"] = dict(boxstyle="round,pad=0.5", fc="#fbf5e8", ec=INKT2, lw=0.8)
    return fig.text(x, y, t, **kw)


def paneeltitel(ax, t, sub=None, sz=11):
    ax.set_title(t + ("\n" if sub else ""), fontsize=sz, family=SERIF, weight="bold", color=INKT, loc="left", pad=4)
    if sub:
        ax.text(0.0, 1.005, sub, transform=ax.transAxes, fontsize=7.5, family=SANS, color=INKT2, ha="left", va="bottom")


def legenda(fig, x, y, items, sz=8, kol=1, dx=0.16, dy=0.018):
    """items: (soort, kleur, tekst) met soort in vlak/lijn/stip/stippel/marker."""
    from matplotlib.lines import Line2D
    for i, it in enumerate(items):
        soort, kl, t = it[0], it[1], it[2]
        cx = x + (i % kol) * dx
        cy = y - (i // kol) * dy
        ax = fig.add_axes([cx, cy - dy * 0.35, 0.02, dy * 0.7])
        ax.set_xlim(0, 1)
        ax.set_ylim(0, 1)
        ax.axis("off")
        if soort == "vlak":
            ax.add_patch(Rectangle((0.05, 0.15), 0.9, 0.7, fc=kl, ec=INKT, lw=0.6))
        elif soort == "lijn":
            ax.plot([0.05, 0.95], [0.5, 0.5], color=kl, lw=it[3] if len(it) > 3 else 2.5, solid_capstyle="butt")
        elif soort == "stippel":
            ax.plot([0.05, 0.95], [0.5, 0.5], color=kl, lw=it[3] if len(it) > 3 else 2.0, ls=(0, (2, 1.5)))
        elif soort == "marker":
            ax.plot([0.5], [0.5], marker=it[3], ms=it[4] if len(it) > 4 else 9, mfc=kl, mec=INKT, mew=0.7)
        fig.text(cx + 0.024, cy, t, fontsize=sz, family=SANS, color=INKT, va="center", ha="left")


def bewaar(fig, naam):
    pad = os.path.join(OUTDIR, naam)
    fig.savefig(pad, dpi=fig.dpi, facecolor=fig.get_facecolor())
    plt.close(fig)
    print("ok", pad)
    return pad


# ---------------------------------------------------------------------------------------------- bouwkundig
def muurring(ax, pts, dik=1.0, fc=INKT, gesloten=True, zo=6):
    """Dikke muur als dubbele lijn met vulling (plattegrond)."""
    p = np.asarray(pts, float)
    if gesloten:
        p = np.vstack([p, p[:1]])
    ax.plot(p[:, 0], p[:, 1], color=fc, lw=dik, zorder=zo, solid_joinstyle="round", solid_capstyle="round")


def ronde_muur(ax, x, z, r, dik_px=3.0, kl=INKT, zo=6, a0=0, a1=360, gaten=()):
    """Ronde muur met deuropeningen (hoeken in graden, breedte in graden)."""
    hoeken = np.linspace(a0, a1, 361)
    mask = np.ones_like(hoeken, bool)
    for (g, w) in gaten:
        d = (hoeken - g + 180) % 360 - 180
        mask &= np.abs(d) > w / 2
    a = np.radians(hoeken)
    x_ = np.where(mask, x + np.cos(a) * r, np.nan)
    z_ = np.where(mask, z + np.sin(a) * r, np.nan)
    ax.plot(x_, z_, color=kl, lw=dik_px, zorder=zo, solid_capstyle="butt")


def trap_symbool(ax, x1, z1, x2, z2, n=6, as_="x", kl=INKT, zo=7, pijl_=True):
    """Trap: treden als lijntjes, pijl omhoog."""
    ax.add_patch(Rectangle((x1, z1), x2 - x1, z2 - z1, fc="#efe3cc", ec=kl, lw=0.8, zorder=zo))
    for i in range(1, n):
        if as_ == "x":
            xx = x1 + (x2 - x1) * i / n
            ax.plot([xx, xx], [z1, z2], color=kl, lw=0.5, zorder=zo + 1)
        else:
            zz = z1 + (z2 - z1) * i / n
            ax.plot([x1, x2], [zz, zz], color=kl, lw=0.5, zorder=zo + 1)
    if pijl_:
        if as_ == "x":
            pijl(ax, (x1 + 0.3, (z1 + z2) / 2), (x2 - 0.3, (z1 + z2) / 2), kl, 0.7, zo + 2, 5)
        else:
            pijl(ax, ((x1 + x2) / 2, z2 - 0.3), ((x1 + x2) / 2, z1 + 0.3), kl, 0.7, zo + 2, 5)


def wenteltrap(ax, x, z, r, kl=INKT, zo=7):
    cirkel(ax, x, z, r, "#efe3cc", kl, 0.8, zo)
    for i in range(10):
        a = math.radians(i * 36)
        ax.plot([x, x + math.cos(a) * r], [z, z + math.sin(a) * r], color=kl, lw=0.45, zorder=zo + 1)
    cirkel(ax, x, z, r * 0.2, kl, kl, 0.5, zo + 2)


def deur(ax, x, z, b=1.0, kl=VADS_D, zo=9):
    ax.plot([x], [z], marker="s", ms=4 * b, mfc=PAPIER, mec=kl, mew=1.0, zorder=zo)


# ---------------------------------------------------------------------------------------------- shapely
def geom_patch(ax, g, fc, ec=INKT, lw=1.0, zo=4, alpha=1.0, hatch=None, ls="-"):
    """Teken een shapely (Multi)Polygon, met gaten."""
    from shapely.geometry import Polygon as SP
    if g is None or g.is_empty:
        return
    polys = [g] if isinstance(g, SP) else list(getattr(g, "geoms", []))
    for p in polys:
        if not isinstance(p, SP):
            continue
        verts, codes = [], []
        for ring in [p.exterior] + list(p.interiors):
            c = np.asarray(ring.coords)
            verts += list(c)
            codes += [Path.MOVETO] + [Path.LINETO] * (len(c) - 2) + [Path.CLOSEPOLY]
        ax.add_patch(PathPatch(Path(verts, codes), fc=fc, ec=ec, lw=lw, zorder=zo, alpha=alpha, hatch=hatch, ls=ls,
                               joinstyle="round"))


def stadion(cx, cz, lx, rz, n=48):
    """Afgeronde langwerpige vorm (lengte lx langs x, halve breedte rz) als shapely Polygon."""
    from shapely.geometry import LineString
    return LineString([(cx - lx / 2 + rz, cz), (cx + lx / 2 - rz, cz)]).buffer(rz, quad_segs=n // 4)


def sp_cirkel(x, z, r, n=64):
    from shapely.geometry import Point
    return Point(x, z).buffer(r, quad_segs=max(4, n // 4))


def sp_poly(pts):
    from shapely.geometry import Polygon as SP
    return SP(pts)


def sp_ringseg(cx, cz, r1, r2, a0, a1, n=60):
    from shapely.geometry import Polygon as SP
    return SP(boogvlak(cx, cz, r1, r2, a0, a1, n))
