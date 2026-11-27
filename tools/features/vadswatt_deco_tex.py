"""
Vadswatt deco (zone 7): the textures (16x16 Guhs pixel art, some animated) for tools/features/vadswatt_deco.py.

Copper/verdigris are read from the vanilla 26.1.2 client jar and reworked (rivets, bands, shingles); brass is the vanilla
gold block mapped onto a warmer, darker brass ramp; the pink vadsglow parts get an "_uit" twin (in stilte: dull, no glow).
Writes to assets/guhs/textures/block/vadswatt/. Called by vadswatt_deco.py (run that one, from the project root).
"""
import io
import math
import os
import random
import zipfile

from PIL import Image

RES = os.path.join("src", "main", "resources")
TEX = os.path.join(RES, "assets", "guhs", "textures", "block", "vadswatt")
JARS = [os.path.join(os.path.expanduser("~"), ".gradle", "caches", "neoformruntime", "artifacts", "minecraft_26.1.2_client.jar"),
        os.path.join(os.environ.get("APPDATA", ""), "PrismLauncher/libraries/com/mojang/minecraft/26.1.2/minecraft-26.1.2-client.jar")]

# the textures that glow (they get light_emission in the "aan" models and an _uit twin)
GLOEI = set()
_ZIP = None


def _jar():
    global _ZIP
    if _ZIP is None:
        for j in JARS:
            if os.path.exists(j):
                _ZIP = zipfile.ZipFile(j)
                break
    return _ZIP


def van(n):
    """A vanilla block texture (first frame)."""
    im = Image.open(io.BytesIO(_jar().read(f"assets/minecraft/textures/block/{n}.png"))).convert("RGBA")
    return im.crop((0, 0, 16, 16))


def leeg(w=16, h=16):
    return Image.new("RGBA", (w, h), (0, 0, 0, 0))


def vol(c, w=16, h=16):
    return Image.new("RGBA", (w, h), tuple(c[:3]) + (255,))


def jit(c, d, r):
    k = r.randint(-d, d)
    return tuple(max(0, min(255, v + k)) for v in c[:3]) + ((c[3] if len(c) > 3 else 255),)


def lum(c):
    return (c[0] * 0.3 + c[1] * 0.59 + c[2] * 0.11) / 255.0


def ramp(stops, t):
    t = max(0.0, min(1.0, t))
    n = len(stops) - 1
    i = min(n - 1, int(t * n))
    f = t * n - i
    a, b = stops[i], stops[i + 1]
    return tuple(int(a[k] + (b[k] - a[k]) * f) for k in range(3)) + (255,)


MESSING = [(86, 58, 26), (142, 102, 42), (192, 150, 64), (226, 188, 96), (248, 224, 150)]
KOPER = [(120, 58, 38), (160, 84, 58), (200, 116, 86), (227, 140, 108), (240, 172, 140)]
GROEN = [(40, 84, 70), (59, 110, 89), (79, 160, 132), (108, 196, 160), (150, 220, 190)]
ROZE = [(150, 50, 110), (220, 90, 170), (255, 140, 205), (255, 190, 232), (255, 236, 248)]
DONKER = (46, 34, 40, 255)


def herkleur(im, stops, schaal=1.0, plus=0.0):
    out = im.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            c = px[x, y]
            if c[3] == 0:
                continue
            px[x, y] = ramp(stops, lum(c) * schaal + plus)[:3] + (c[3],)
    return out


def rand(im, licht, donker, w=1):
    px = im.load()
    W, H = im.size
    for i in range(W):
        for k in range(w):
            px[i, k] = licht
            px[i, H - 1 - k] = donker
    for i in range(H):
        for k in range(w):
            px[k, i] = licht
            px[W - 1 - k, i] = donker
    return im


def klinknagel(im, x, y, kl=(250, 214, 170, 255), sch=(110, 56, 38, 255)):
    px = im.load()
    px[x, y] = kl
    if x + 1 < im.width and y + 1 < im.height:
        px[x + 1, y + 1] = sch


def uit(im):
    """In stilte: pink glow becomes a dull dark mauve, the rest a bit darker."""
    out = im.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            roze = r > 170 and b > 120 and r - g > 50
            if roze:
                v = int(40 + lum((r, g, b)) * 40)
                px[x, y] = (v + 14, v, v + 8, a)
            else:
                px[x, y] = (int(r * 0.72), int(g * 0.72), int(b * 0.74), a)
    return out


def save(im, n, gloei=False, anim=None):
    os.makedirs(TEX, exist_ok=True)
    im.save(os.path.join(TEX, n + ".png"))
    meta = os.path.join(TEX, n + ".png.mcmeta")
    if anim:
        import json
        with open(meta, "w", encoding="utf-8", newline="\n") as f:
            json.dump({"animation": {"frametime": anim, "interpolate": False}}, f)
            f.write("\n")
    elif os.path.exists(meta):
        os.remove(meta)
    if gloei:
        GLOEI.add(n)
        save(uit(im), n + "_uit", anim=anim)


def frames(lst):
    out = Image.new("RGBA", (16, 16 * len(lst)))
    for i, f in enumerate(lst):
        out.paste(f, (0, 16 * i))
    return out


# ================================================================================================ the painters
def maak():
    R = random.Random(77)
    GLOEI.clear()

    # --- brass: the vanilla gold block on a warmer, darker brass ramp; a smooth one for small parts
    goud = van("gold_block")
    messing = herkleur(goud, MESSING, 0.95)
    save(messing, "messing")
    gl = vol((0, 0, 0))
    px = gl.load()
    for y in range(16):
        for x in range(16):
            t = 0.55 + 0.18 * math.sin((x + y) * 0.45) + R.uniform(-0.04, 0.04)
            px[x, y] = ramp(MESSING, t)
    rand(gl, ramp(MESSING, 0.95), ramp(MESSING, 0.3))
    save(gl, "messing_glad")
    donkermessing = herkleur(goud, MESSING, 0.7)
    save(donkermessing, "messing_donker")

    # --- copper smooth (small parts) and verdigris smooth
    for naam, stops in (("koper_glad", KOPER), ("groen_glad", GROEN)):
        im = vol((0, 0, 0))
        px = im.load()
        for y in range(16):
            for x in range(16):
                px[x, y] = ramp(stops, 0.5 + 0.12 * math.sin(x * 0.7 + y * 0.3) + R.uniform(-0.05, 0.05))
        rand(im, ramp(stops, 0.85), ramp(stops, 0.25))
        save(im, naam)

    # --- vads glow: bright pink with soft light spots
    im = vol((0, 0, 0))
    px = im.load()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5) / 10.6
            px[x, y] = ramp(ROZE, 0.85 - d * 0.35 + R.uniform(-0.05, 0.05))
    for _ in range(7):
        x, y = R.randrange(1, 15), R.randrange(1, 15)
        px[x, y] = (255, 246, 252, 255)
    save(im, "gloed", gloei=True)

    # --- window light: warm pink-amber with a soft centre and a darker rim (behind glass)
    im = vol((0, 0, 0))
    px = im.load()
    for y in range(16):
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5)) / 8.0
            c = ramp([(170, 70, 110), (240, 130, 150), (255, 190, 170), (255, 226, 200)], 1.0 - d * 0.8 + R.uniform(-0.04, 0.04))
            px[x, y] = c
    save(im, "raamlicht", gloei=True)

    # --- plain pink cloth (guh ears, vane, rocket nose) and magenta
    roze = herkleur(van("pink_wool"), [(200, 80, 140), (240, 130, 185), (255, 175, 215), (255, 215, 236)], 1.1)
    save(roze, "roze")
    magenta = herkleur(van("pink_wool"), [(110, 30, 90), (170, 50, 140), (210, 80, 175), (236, 130, 205)], 1.1)
    save(magenta, "magenta")
    glans = roze.copy()
    p = glans.load()
    for i in range(3, 9):
        p[i, 3] = (255, 236, 246, 255)
    save(glans, "roze_glans")

    # --- riveted plates
    for naam, bron in (("klinkplaat", "cut_copper"), ("klinkplaat_verweerd", "oxidized_cut_copper")):
        im = van(bron)
        for (x, y) in ((1, 1), (13, 1), (1, 13), (13, 13), (7, 1), (7, 13), (1, 7), (13, 7)):
            if "verweerd" in naam:
                klinknagel(im, x, y, (150, 220, 190, 255), (40, 84, 70, 255))
            else:
                klinknagel(im, x, y)
        save(im, naam)

    # --- glass: pink tinted (vads pipes) and pale blue (buizenpost), with a highlight streak and a rim
    for naam, kl, a in (("glas_roze", (255, 170, 220), 110), ("glas_blauw", (190, 230, 255), 90)):
        im = leeg()
        px = im.load()
        for y in range(16):
            for x in range(16):
                px[x, y] = kl + (a,)
        for i in range(16):
            px[i, 0] = px[i, 15] = (255, 255, 255, 170)
        for i in range(2, 12):
            px[i, 13 - i] = (255, 255, 255, 190)
            px[i + 1, 13 - i] = (255, 255, 255, 120)
        save(im, naam)

    # --- glowing core of the gloeibuis (a band texture for small cores)
    im = vol((0, 0, 0))
    px = im.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = ramp(ROZE, 0.75 + 0.2 * math.sin(y * 0.8 + x * 0.2) + R.uniform(-0.04, 0.04))
    save(im, "kern", gloei=True)

    # --- vadswater: pink glowing water, 8 animation frames of drifting ripples
    fr = []
    for f in range(8):
        im = vol((0, 0, 0))
        px = im.load()
        for y in range(16):
            for x in range(16):
                t = 0.55 + 0.16 * math.sin((x + f * 2) * 0.785) * math.cos((y - f) * 0.785) + 0.05 * math.sin((x + y + f * 3) * 1.6)
                px[x, y] = ramp(ROZE, t)[:3] + (215,)
        fr.append(im)
    save(frames(fr), "vadswater", anim=3)

    # --- vadsvat: swirling vads inside glass (side), 8 frames
    fr = []
    for f in range(8):
        im = leeg()
        px = im.load()
        for y in range(16):
            for x in range(16):
                s = math.sin((x * 0.9 + y * 0.5 + f * 0.785 * 2))
                t = 0.62 + 0.22 * s
                c = ramp(ROZE, t)
                px[x, y] = c[:3] + (235,)
        for y in range(16):
            px[1, y] = (255, 245, 252, 200)
            px[2, y] = (255, 220, 240, 160)
        fr.append(im)
    save(frames(fr), "vadsvat_kolk", gloei=True, anim=3)

    # --- neon sign: a brass frame, dark board, a pink guh face that turns (8 frames: the face squashes like a spinning coin)
    fr = []
    for f in range(8):
        im = vol((40, 26, 40))
        rand(im, ramp(MESSING, 0.9), ramp(MESSING, 0.35))
        px = im.load()
        for y in range(1, 15):
            px[1, y] = ramp(MESSING, 0.6)
            px[14, y] = ramp(MESSING, 0.5)
        hoek = f * math.pi / 4
        sx = max(0.15, abs(math.cos(hoek)))
        voor = math.cos(hoek) >= 0
        for y in range(3, 14):
            for x in range(2, 14):
                dx = (x + 0.5 - 8) / (4.6 * sx)
                dy = (y + 0.5 - 9) / 4.2
                if dx * dx + dy * dy <= 1:
                    px[x, y] = (255, 150, 214, 255)
                    if dx * dx + dy * dy > 0.7:
                        px[x, y] = (255, 210, 238, 255)
        for ex in (-1, 1):   # ears
            x = int(round(8 + ex * 3.4 * sx - 0.5))
            if 2 <= x <= 13:
                px[x, 3] = (255, 210, 238, 255)
                px[x, 4] = (255, 150, 214, 255)
        if voor and sx > 0.5:
            for ex in (-1, 1):
                x = int(round(8 + ex * 1.8 * sx - 0.5))
                px[x, 8] = (40, 26, 40, 255)
            px[7, 11] = px[8, 11] = (200, 60, 140, 255)
        fr.append(im)
    save(frames(fr), "lichtreclame", gloei=True, anim=3)

    # --- clockwork window: gears turning behind glass (8 frames)
    def tandwiel(px, cx, cy, R0, tanden, fase, kl, as_kl):
        for y in range(16):
            for x in range(16):
                dx, dy = x + 0.5 - cx, y + 0.5 - cy
                r = math.hypot(dx, dy)
                a = math.atan2(dy, dx) + fase
                tand = (math.cos(a * tanden) > 0.2)
                if r <= R0 - 1 or (r <= R0 + 0.6 and tand):
                    if r < 1.2:
                        px[x, y] = as_kl
                    elif R0 - 2.6 < r <= R0 - 1.4 and math.cos(a * 3) < 0.6:
                        px[x, y] = (60, 40, 30, 255)
                    else:
                        px[x, y] = kl
    fr = []
    for f in range(8):
        im = vol((60, 42, 36))
        px = im.load()
        for y in range(16):
            for x in range(16):
                px[x, y] = (54 + (x + y) % 3 * 4, 38, 34, 255)
        tandwiel(px, 5.5, 6, 4.6, 8, f * math.pi / 16, ramp(MESSING, 0.7), (40, 30, 30, 255))
        tandwiel(px, 11.5, 11, 3.6, 6, -f * math.pi / 12 + 0.3, ramp(KOPER, 0.65), (40, 30, 30, 255))
        rand(im, ramp(MESSING, 0.9), ramp(MESSING, 0.35))
        for i in range(3, 9):
            px[i + 2, i] = (230, 240, 255, 255)
        fr.append(im)
    save(frames(fr), "uurwerk", anim=2)

    # --- pressure gauge dial (cream face, pink red zone, a wobbling needle: 4 frames)
    fr = []
    for f, hoek in enumerate((-40, -30, -36, -24)):
        im = leeg()
        px = im.load()
        for y in range(16):
            for x in range(16):
                r = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
                if r <= 7.6:
                    px[x, y] = ramp(MESSING, 0.75) if r > 6.3 else (246, 236, 218, 255)
        for a in range(200, 341, 20):
            x = int(8 + math.cos(math.radians(a)) * 5.2)
            y = int(8 + math.sin(math.radians(a)) * 5.2)
            px[x, y] = (230, 90, 160, 255) if a > 290 else (80, 60, 60, 255)
        a = math.radians(-90 + hoek)
        for k in range(0, 6):
            px[int(8 + math.cos(a) * k), int(8 + math.sin(a) * k)] = (40, 30, 30, 255)
        px[7, 7] = px[8, 8] = ramp(MESSING, 0.4)
        fr.append(im)
    save(frames(fr), "drukmeter", anim=5)

    # --- discharge beam: zigzag pink lightning on transparent (4 frames)
    fr = []
    for f in range(4):
        im = leeg()
        px = im.load()
        rr = random.Random(100 + f)
        x = 8
        for y in range(16):
            x = max(3, min(12, x + rr.choice((-2, -1, 1, 2))))
            for dx in (-1, 0, 1):
                px[x + dx, y] = (255, 120, 200, 200) if dx else (255, 240, 250, 255)
        fr.append(im)
    save(frames(fr), "ontlading", gloei=True, anim=2)

    # --- house numbers: a 3x5 font at 2x on a dark plate
    FONT = {"0": ["###", "#.#", "#.#", "#.#", "###"], "1": [".#.", "##.", ".#.", ".#.", "###"], "2": ["###", "..#", "###", "#..", "###"],
            "3": ["###", "..#", "###", "..#", "###"], "4": ["#.#", "#.#", "###", "..#", "..#"], "5": ["###", "#..", "###", "..#", "###"],
            "6": ["###", "#..", "###", "#.#", "###"], "7": ["###", "..#", ".#.", ".#.", ".#."], "8": ["###", "#.#", "###", "#.#", "###"],
            "9": ["###", "#.#", "###", "..#", "###"]}
    for c, rijen in FONT.items():
        im = vol((34, 26, 34))
        px = im.load()
        for y in range(16):
            for x in range(16):
                px[x, y] = (34 + (x * 7 + y * 3) % 5, 26, 34, 255)
        for r_, rij in enumerate(rijen):
            for k, t in enumerate(rij):
                if t == "#":
                    for dy in (0, 1):
                        for dx in (0, 1):
                            px[5 + k * 2 + dx, 3 + r_ * 2 + dy] = (255, 150, 214, 255) if (dx + dy) else (255, 220, 240, 255)
        save(im, f"huisnummer_{c}", gloei=True)

    # --- the clock dial (64x64): cream face, brass rim, pink hour marks, a guh at 12
    D = 64
    im = Image.new("RGBA", (D, D), (0, 0, 0, 0))
    px = im.load()
    for y in range(D):
        for x in range(D):
            r = math.hypot(x + 0.5 - 32, y + 0.5 - 32)
            if r <= 31.5:
                if r > 28.5:
                    px[x, y] = ramp(MESSING, 0.85 - (r - 28.5) * 0.15)
                elif r > 27.5:
                    px[x, y] = ramp(MESSING, 0.35)
                else:
                    px[x, y] = (248, 238, 222, 255) if (x + y) % 7 else (240, 228, 212, 255)
    for u in range(12):
        a = math.radians(u * 30 - 90)
        for k in range(21, 26 if u % 3 else 27):
            for w in ((0, 0), (1, 0), (0, 1), (1, 1)) if u % 3 == 0 else ((0, 0), (1, 0)):
                xx = int(32 + math.cos(a) * k) + w[0]
                yy = int(32 + math.sin(a) * k) + w[1]
                px[xx, yy] = (236, 80, 160, 255)
    for m in range(60):
        if m % 5:
            a = math.radians(m * 6 - 90)
            px[int(32 + math.cos(a) * 25.5), int(32 + math.sin(a) * 25.5)] = (150, 110, 110, 255)
    # little guh face under 12
    for y in range(10, 18):
        for x in range(27, 37):
            if ((x + 0.5 - 32) / 4.6) ** 2 + ((y + 0.5 - 14) / 3.6) ** 2 <= 1:
                px[x, y] = (255, 170, 220, 255)
    px[28, 10] = px[35, 10] = (255, 170, 220, 255)
    px[30, 13] = px[33, 13] = (60, 40, 50, 255)
    save(im, "vadsklok_plaat")

    # --- balloon cloth: pink panels with seams and a copper band (axis y: the band runs horizontally)
    for naam, gat in (("zeppelinstof", False), ("zeppelinstof_gescheurd", True)):
        im = vol((0, 0, 0))
        px = im.load()
        for y in range(16):
            for x in range(16):
                px[x, y] = ramp([(220, 110, 170), (246, 160, 205), (255, 196, 226)], 0.55 + 0.25 * math.cos((x % 8 - 3.5) / 4) + R.uniform(-0.04, 0.04))
            px[0, y] = px[8, y] = (200, 96, 150, 255)
        for x in range(16):
            px[x, 7] = ramp(KOPER, 0.75)
            px[x, 8] = ramp(KOPER, 0.45)
        if gat:
            rr = random.Random(5)
            for (cx, cy, rad) in ((4, 3, 2.6), (11, 12, 3.3), (13, 2, 1.6)):
                for y in range(16):
                    for x in range(16):
                        d = math.hypot(x - cx, y - cy) + rr.uniform(-0.6, 0.6)
                        if d < rad:
                            px[x, y] = (0, 0, 0, 0)
                        elif d < rad + 0.9 and px[x, y][3]:
                            px[x, y] = (170, 80, 120, 255)
        save(im, naam)

    # --- gondola wall: copper plate with a glowing porthole
    im = van("cut_copper")
    px = im.load()
    for y in range(16):
        for x in range(16):
            r = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
            if r <= 5.6:
                px[x, y] = ramp(MESSING, 0.8 - (r - 4.6) * 0.3) if r > 4.4 else ramp(ROZE, 0.9 - r * 0.05)
    px[6, 6] = px[7, 6] = (255, 246, 252, 255)
    for (x, y) in ((1, 1), (14, 1), (1, 14), (14, 14)):
        klinknagel(im, x, y)
    save(im, "gondelwand", gloei=True)

    # --- silo wall: copper with two brass bands and rivets on them
    im = van("copper_block")
    px = im.load()
    for x in range(16):
        for y, t in ((3, 0.85), (4, 0.5), (11, 0.85), (12, 0.5)):
            px[x, y] = ramp(MESSING, t)
        if x % 4 == 1:
            px[x, 3] = px[x, 11] = (252, 236, 170, 255)
    save(im, "silowand")

    # --- onion dome plates: verdigris scales with a brass rib down the middle
    im = vol((0, 0, 0))
    px = im.load()
    for y in range(16):
        for x in range(16):
            sx = (x + (4 if (y // 4) % 2 else 0)) % 8
            sy = y % 4
            rand_ = (sx - 3.5) ** 2 / 16 + (sy) ** 2 / 9
            px[x, y] = ramp(GROEN, 0.62 - rand_ * 0.35 + R.uniform(-0.04, 0.04))
            if sy == 3:
                px[x, y] = ramp(GROEN, 0.22)
    for y in range(16):
        px[7, y] = ramp(MESSING, 0.85)
        px[8, y] = ramp(MESSING, 0.5)
    save(im, "uikoepel")

    # --- roof shingles (weergang, taarttoren-rok): copper fish scales
    im = vol((0, 0, 0))
    px = im.load()
    for y in range(16):
        for x in range(16):
            sx = (x + (2 if (y // 4) % 2 else 0)) % 4
            sy = y % 4
            px[x, y] = ramp(KOPER, 0.64 - ((sx - 1.5) ** 2 / 4 + sy * sy / 9) * 0.35 + R.uniform(-0.04, 0.04))
            if sy == 3:
                px[x, y] = ramp(KOPER, 0.18)
    save(im, "dakschubben")

    # --- lattice (mast, girder): copper frame with an X, transparent between
    for naam, stops in (("vakwerk", KOPER), ("brugspant", MESSING)):
        im = leeg()
        px = im.load()
        for i in range(16):
            for k in (0, 1):
                px[i, k] = ramp(stops, 0.8 if k == 0 else 0.45)
                px[i, 15 - k] = ramp(stops, 0.4)
                px[k, i] = ramp(stops, 0.75 if k == 0 else 0.45)
                px[15 - k, i] = ramp(stops, 0.4)
            px[i, i] = ramp(stops, 0.7)
            px[i, 15 - i] = ramp(stops, 0.6)
            if 0 < i < 15:
                px[i, i - 1] = ramp(stops, 0.45)
                px[i, 16 - i] = ramp(stops, 0.4)
        for (x, y) in ((1, 1), (14, 1), (1, 14), (14, 14), (7, 7)):
            px[x, y] = ramp(stops, 0.95)
        save(im, naam)

    # --- wall banners: cloth with darker side stripes; the top with the guh emblem; the V point
    for naam, stops in (("roze", [(190, 70, 130), (240, 120, 180), (255, 170, 215)]), ("magenta", [(110, 24, 90), (170, 46, 140), (214, 86, 180)])):
        mid = vol((0, 0, 0))
        px = mid.load()
        for y in range(16):
            for x in range(16):
                px[x, y] = ramp(stops, 0.55 + 0.15 * math.cos(x * 0.6) + R.uniform(-0.04, 0.04))
            for x in (1, 14):
                px[x, y] = ramp(MESSING, 0.75)
        save(mid, f"vaandel_{naam}")
        top = mid.copy()
        px = top.load()
        for y in range(4, 13):
            for x in range(4, 12):
                if ((x + 0.5 - 8) / 3.6) ** 2 + ((y + 0.5 - 9) / 3.2) ** 2 <= 1:
                    px[x, y] = ramp(MESSING, 0.85)
        px[5, 5] = px[10, 5] = ramp(MESSING, 0.85)
        px[6, 8] = px[9, 8] = (60, 30, 50, 255)
        save(top, f"vaandel_{naam}_boven")
        punt = mid.copy()
        px = punt.load()
        for y in range(16):
            for x in range(16):
                if y > 4 + abs(x - 7.5) * 1.4:
                    px[x, y] = (0, 0, 0, 0)
        save(punt, f"vaandel_{naam}_punt")

    # --- guh face for the locomotive front (copper disc, eyes, blush, rivets)
    im = van("copper_block")
    px = im.load()
    for y in range(16):
        for x in range(16):
            r = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
            if 6.4 < r <= 7.6:
                px[x, y] = ramp(MESSING, 0.7)
    for (x, y) in ((5, 6), (10, 6)):
        px[x, y] = px[x, y + 1] = (40, 26, 30, 255)
        px[x, y - 1] = (250, 240, 240, 255) if False else px[x, y - 1]
    px[4, 9] = px[11, 9] = (240, 120, 170, 255)
    px[7, 10] = px[8, 10] = (90, 40, 40, 255)
    for (x, y) in ((8, 1), (1, 8), (14, 8), (8, 14)):
        klinknagel(im, x, y)
    save(im, "locketel_voor")

    # --- the guh statue's face (verdigris, engraved eyes)
    im = van("oxidized_copper")
    px = im.load()
    for (x, y) in ((5, 7), (10, 7)):
        px[x, y] = px[x, y + 1] = (30, 60, 50, 255)
    px[7, 10] = px[8, 10] = (40, 80, 66, 255)
    save(im, "guhbeeld_gezicht")

    # --- knabbel vending machine front: brass frame, pink display with cookies, coin slot
    im = vol((0, 0, 0))
    px = im.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = ramp(KOPER, 0.55 + R.uniform(-0.03, 0.03))
    for y in range(2, 10):
        for x in range(2, 14):
            px[x, y] = ramp(ROZE, 0.8 if (x + y) % 5 else 0.9)
    for (x, y) in ((4, 4), (8, 4), (11, 5), (5, 7), (9, 7)):
        px[x, y] = px[x + 1, y] = (196, 140, 80, 255)
        px[x, y + 1] = px[x + 1, y + 1] = (150, 100, 56, 255)
    rand(im, ramp(MESSING, 0.9), ramp(MESSING, 0.35))
    for x in range(2, 14):
        px[x, 10] = ramp(MESSING, 0.6)
    px[11, 12] = px[11, 13] = (30, 20, 20, 255)
    for x in range(3, 8):
        px[x, 13] = ramp(MESSING, 0.85)
    save(im, "automaat_voor", gloei=True)

    # --- mail pillar front: copper, brass band, glowing letter slot
    im = van("cut_copper")
    px = im.load()
    for x in range(16):
        px[x, 2] = ramp(MESSING, 0.85)
        px[x, 3] = ramp(MESSING, 0.5)
    for x in range(4, 12):
        px[x, 6] = (40, 24, 30, 255)
        px[x, 7] = (255, 150, 214, 255)
    for x in range(5, 11):
        for y in (10, 11):
            px[x, y] = ramp(MESSING, 0.8 if y == 10 else 0.55)
    save(im, "postzuil_voor", gloei=True)

    # --- semaphore arm: pink and white stripes
    im = vol((0, 0, 0))
    px = im.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = (245, 240, 236, 255) if (x // 4) % 2 else (236, 96, 170, 255)
    save(im, "seinpaal")

    # --- narrow-gauge rails: wooden sleepers and copper rails (straight along z, and a bend north-east)
    def rails(bocht):
        im = leeg()
        px = im.load()
        hout = van("spruce_planks").load()
        for k in range(16):
            for (a, b) in ((2, 13),):
                pass
        if not bocht:
            for y in (1, 5, 9, 13):
                for x in range(2, 14):
                    px[x, y] = hout[x, y]
                    px[x, y + 1] = hout[x, (y + 1) % 16]
            for y in range(16):
                for x in (4, 11):
                    px[x, y] = ramp(KOPER, 0.8)
                    px[x + 1, y] = ramp(KOPER, 0.45)
        else:
            for a in range(0, 91, 18):
                ar = math.radians(a)
                for rr in range(2, 15):
                    x = int(16 - math.cos(ar) * rr)
                    y = int(math.sin(ar) * rr)
                    if 0 <= x < 16 and 0 <= y < 16 and 2 <= rr <= 13:
                        px[x, y] = hout[x % 16, y % 16]
            for rr, t in ((4.5, 0.8), (5.5, 0.45), (11.0, 0.8), (12.0, 0.45)):
                for a in range(0, 91, 2):
                    ar = math.radians(a)
                    x = int(16 - math.cos(ar) * rr)
                    y = int(math.sin(ar) * rr)
                    if 0 <= x < 16 and 0 <= y < 16:
                        px[x, y] = ramp(KOPER, t)
        return im
    save(rails(False), "smalspoor")
    save(rails(True), "smalspoor_bocht")

    # --- washing line: a thin line with laundry (a sheet, socks, a pink guh shirt)
    im = leeg()
    px = im.load()
    for x in range(16):
        px[x, 2] = (230, 226, 214, 255)
    for x in range(1, 6):       # sheet
        for y in range(3, 12):
            px[x, y] = (246, 246, 250, 255) if x % 2 else (232, 236, 246, 255)
    for (x0, kl) in ((7, (120, 180, 230)), (9, (250, 214, 90))):     # socks
        for y in range(3, 8):
            px[x0, y] = kl + (255,)
        px[x0 + 1, 7] = kl + (255,)
    for x in range(11, 16):     # guh shirt
        for y in range(3, 10):
            if not (y > 4 and x in (11, 15)):
                px[x, y] = (255, 160, 210, 255)
    px[12, 3] = px[14, 3] = (255, 200, 230, 255)
    px[1, 2] = px[6, 2] = px[11, 2] = (120, 90, 60, 255)
    save(im, "waslijn")

    # --- hanging vines with glowing berries
    im = leeg()
    px = im.load()
    rr = random.Random(9)
    for x0 in (2, 6, 10, 13):
        x = x0
        lang = rr.randint(10, 16)
        for y in range(lang):
            px[x, y] = (70, 130, 70, 255) if y % 3 else (90, 160, 80, 255)
            if rr.random() < 0.35:
                x = max(0, min(15, x + rr.choice((-1, 1))))
            if rr.random() < 0.18 and y > 2:
                bx = max(0, min(15, x + rr.choice((-1, 1))))
                px[bx, y] = (255, 150, 214, 255)
                if y + 1 < 16:
                    px[bx, y + 1] = (255, 210, 238, 255)
    save(im, "gloeiranken", gloei=True)

    # --- flight-suit dummy fabric
    im = vol((0, 0, 0))
    px = im.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = (236, 140, 190, 255) if (x + y // 4) % 6 else (196, 100, 150, 255)
    for x in range(16):
        px[x, 7] = ramp(MESSING, 0.8)
    save(im, "vliegpak")

    # --- water surface (regenton): plain blue, a light glint
    im = vol((0, 0, 0))
    px = im.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = (60 + (x + y) % 3 * 6, 110, 200, 255)
    px[4, 4] = px[5, 4] = px[10, 9] = (200, 230, 255, 255)
    save(im, "waterspiegel")

    # --- insulator glass discs (glowing a little)
    im = vol((0, 0, 0))
    px = im.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = ramp(ROZE, 0.7 + (0.18 if y % 4 == 0 else 0) + R.uniform(-0.03, 0.03))[:3] + (255,)
    save(im, "isolator", gloei=True)

    # --- fan blades and the guh-ear blades (small parts use these)
    im = vol((0, 0, 0))
    px = im.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = ramp(MESSING, 0.5 + 0.2 * math.sin(x * 0.5))
    save(im, "schoep")

    # --- dark iron (pans, hooks, wheels)
    im = vol((0, 0, 0))
    px = im.load()
    for y in range(16):
        for x in range(16):
            v = 52 + R.randint(-5, 5)
            px[x, y] = (v, v - 4, v, 255)
    rand(im, (84, 80, 86, 255), (30, 28, 32, 255))
    save(im, "ijzer")

    # --- the tesla sphere's surface (copper with pink glow cracks)
    im = van("copper_block")
    px = im.load()
    rr = random.Random(12)
    for _ in range(3):
        x, y = rr.randrange(16), rr.randrange(16)
        for k in range(8):
            px[x % 16, y % 16] = (255, 150, 214, 255)
            x += rr.choice((-1, 0, 1))
            y += 1
    save(im, "teslabol", gloei=True)

    # --- flowers (the sprayer box): tiny coloured dots on green
    im = vol((0, 0, 0))
    px = im.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = (70 + (x * y) % 20, 140, 70, 255)
    for (x, y, kl) in ((3, 3, (255, 150, 214)), (9, 2, (255, 230, 120)), (13, 7, (255, 150, 214)), (5, 10, (240, 240, 255)),
                       (11, 12, (220, 120, 230)), (1, 13, (255, 230, 120))):
        px[x, y] = kl + (255,)
        px[x + 1, y] = kl + (255,)
        px[x, y + 1] = kl + (255,)
    save(im, "bloemetjes")
    return sorted(GLOEI)


if __name__ == "__main__":
    print(maak())
