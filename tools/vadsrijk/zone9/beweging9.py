"""Zone 9, slice figuren: the animations of the figures (idle / walk / blij / praat), written as small functions of time and sampled to
keyframes. Signs as in the geometry: arm x negative = forward, arm_l z negative / arm_r z positive = outward, head x positive = down.
Only bones the model has are written. idle holds the figure's quirk (a wheel that turns, hats that totter, a hammer that shakes).
"""
import math

PI2 = 2 * math.pi


def s(t, T, ph=0.0):
    return math.sin(PI2 * (t / T + ph))


def p(t, t0, d):
    """A soft bump between t0 and t0 + d (0 outside)."""
    return math.sin(math.pi * (t - t0) / d) ** 2 if t0 < t < t0 + d else 0.0


def h(t, t0, d, op=.25):
    """Up, hold, down between t0 and t0 + d (op = time to get there)."""
    if t <= t0 or t >= t0 + d:
        return 0.0
    x = min(1.0, (t - t0) / op, (t0 + d - t) / op)
    return x * x * (3 - 2 * x)


def tril(t, t0, d, T=.12):
    """A shiver between t0 and t0 + d."""
    return h(t, t0, d, .15) * math.sin(PI2 * t / T)


class A:
    """One animation: bone -> channel -> function(t) -> (x, y, z); what is added to the same bone twice is summed (scale: multiplied)."""

    def __init__(self, lengte, loop=True, dt=.1):
        self.l, self.loop, self.dt = lengte, loop, dt
        self.k = {}

    def zet(self, bone, kanaal, f):
        self.k.setdefault(bone, {}).setdefault(kanaal, []).append(f)
        return self

    def rot(self, bone, f):
        return self.zet(bone, "rotation", f)

    def pos(self, bone, f):
        return self.zet(bone, "position", f)

    def sch(self, bone, f):
        return self.zet(bone, "scale", f)

    def leeg(self, *bones):
        for b in bones:
            self.k.pop(b, None)
        return self

    def json(self, bones):
        n = int(round(self.l / self.dt))
        uit = {}
        for b, kan in self.k.items():
            if b not in bones:
                continue
            for naam, fs in kan.items():
                rij = []
                for i in range(n + 1):
                    t = i * self.dt
                    v = [1.0, 1.0, 1.0] if naam == "scale" else [0.0, 0.0, 0.0]
                    for f in fs:
                        w = f(t)
                        v = [v[j] * w[j] for j in range(3)] if naam == "scale" else [v[j] + w[j] for j in range(3)]
                    rij.append((t, v))
                tol = .004 if naam == "scale" else .12 if naam == "rotation" else .03
                rij = dun(rij, tol)
                if len(rij) == 2 and all(abs(rij[0][1][j] - (1 if naam == "scale" else 0)) < tol and abs(rij[1][1][j] - rij[0][1][j]) < tol for j in range(3)):
                    continue
                uit.setdefault(b, {})[naam] = {fmt(t): [round(x, 3) for x in v] for t, v in rij}
        return {"loop": self.loop, "animation_length": round(self.l, 3), "bones": uit}


def fmt(t):
    return f"{t:.3f}".rstrip("0").rstrip(".") if t else "0.0"


def dun(rij, tol):
    """Drop the keyframes a straight line between its neighbours already gives."""
    if len(rij) < 3:
        return rij
    houd = [0]
    i = 0
    while i < len(rij) - 1:
        j = i + 2
        while j < len(rij):
            t0, v0 = rij[i]
            t1, v1 = rij[j]
            if any(abs(v0[a] + (v1[a] - v0[a]) * (rij[m][0] - t0) / (t1 - t0) - rij[m][1][a]) > tol for m in range(i + 1, j) for a in range(3)):
                break
            j += 1
        i = j - 1
        houd.append(i)
    return [rij[i] for i in houd]


# ---------------------------------------------------------------------------------------------------------------- what most of them do
def staan(L=6.0, adem=.012, hoofd=3.0, arm=2.0, T=3.0):
    a = A(L)
    a.sch("body", lambda t: (1 + adem * s(t, T), 1 - adem * s(t, T), 1 + adem * s(t, T)))
    a.rot("hoofd", lambda t: (hoofd * .4 * s(t, T, .25), hoofd * s(t, L), 0))
    a.rot("arm_l", lambda t: (0, 0, -arm * s(t, T)))
    a.rot("arm_r", lambda t: (0, 0, arm * s(t, T)))
    a.rot("tail", lambda t: (0, 9 * s(t, T / 1.5 if L % (T / 1.5) < 1e-6 else T), 0))
    a.rot("cape", lambda t: (2.5 * s(t, T, .1), 0, 1.2 * s(t, L)))
    return a


def lopen():
    a = A(.8, dt=.05)
    a.rot("leg_l", lambda t: (30 * s(t, .8), 0, 0)).rot("leg_r", lambda t: (-30 * s(t, .8), 0, 0))
    a.rot("arm_l", lambda t: (-14 * s(t, .8), 0, 0)).rot("arm_r", lambda t: (14 * s(t, .8), 0, 0))
    a.rot("body", lambda t: (0, 0, 2.4 * s(t, .8))).pos("body", lambda t: (0, .5 * abs(s(t, .8)), 0))
    a.rot("tail", lambda t: (0, 14 * s(t, .8), 0)).rot("cape", lambda t: (9 + 3 * s(t, .4), 0, 0))
    return a


def blij():
    a = A(1.2, False, .05)
    sprong = lambda t: 3.6 * abs(math.sin(math.pi * t / .6)) * (1 if t < .6 else .7)
    a.pos("body", lambda t: (0, sprong(t), 0)).pos("leg_l", lambda t: (0, sprong(t), 0)).pos("leg_r", lambda t: (0, sprong(t), 0))
    a.rot("hoofd", lambda t: (-4 * p(t, 0, 1.2), 0, 8 * s(t, 1.2)))
    a.rot("arm_l", lambda t: (0, 0, -26 * p(t, 0, 1.2) - 10 * s(t, .3) * p(t, 0, 1.2)))
    a.rot("arm_r", lambda t: (0, 0, 26 * p(t, 0, 1.2) + 10 * s(t, .3) * p(t, 0, 1.2)))
    a.rot("tail", lambda t: (0, 22 * s(t, .3), 0))
    return a


def praat():
    a = A(1.6, False, .1)
    k = lambda t: h(t, 0, 1.6, .25)
    a.rot("hoofd", lambda t: (4.5 * s(t, .4) * k(t), 4 * s(t, 1.6) * k(t), 2 * s(t, .8) * k(t)))
    a.rot("arm_r", lambda t: (-14 * k(t) + 7 * s(t, .8) * k(t), 0, 6 * k(t)))
    a.rot("arm_l", lambda t: (-6 * k(t), 0, -4 * k(t) - 5 * s(t, .8, .3) * k(t)))
    a.rot("body", lambda t: (2 * k(t), 0, 1.2 * s(t, .8) * k(t)))
    return a


def hupje(*bones, hoog=3.0):
    """Happy for who has no legs to jump with: the whole thing hops."""
    a = A(1.2, False, .05)
    for b in bones:
        a.pos(b, lambda t: (0, hoog * abs(math.sin(math.pi * t / .6)) * (1 if t < .6 else .6), 0))
        a.sch(b, lambda t: (1 - .05 * s(t, .6), 1 + .06 * s(t, .6), 1 - .05 * s(t, .6)))
    return a


def babbel(*bones):
    """Talking for who has no arms or neck: small nods."""
    a = A(1.6, False, .1)
    for b in bones:
        a.rot(b, lambda t: (3 * s(t, .4) * h(t, 0, 1.6), 0, 2.4 * s(t, .8) * h(t, 0, 1.6)))
    return a


def knor():
    """Happy for a sleeper: one big snore, nothing more."""
    a = A(1.6, False, .1)
    for b in ("body", "deken"):
        a.sch(b, lambda t: (1 + .05 * p(t, 0, 1.6), 1 + .05 * p(t, 0, 1.6), 1 + .05 * p(t, 0, 1.6)))
    a.rot("hoofd", lambda t: (-7 * p(t, 0, 1.2), 0, 4 * p(t, .4, 1.2)))
    return a


# ---------------------------------------------------------------------------------------------------------------- one by one
def maak(fid):
    """The four animations of this figure before the bones it lacks are dropped."""
    i, w, b, q = staan(), lopen(), blij(), praat()

    if fid == "kantlijn":             # curious: peeps over the edge of the page
        i.rot("hoofd", lambda t: (7 * h(t, 2.5, 2.0), -16 * h(t, 2.5, 2.0), -5 * h(t, 2.5, 2.0))).rot("body", lambda t: (5 * h(t, 2.5, 2.0), -5 * h(t, 2.5, 2.0), 0))
    elif fid == "voetnoot":           # always running after it
        i = staan(4.0, T=2.0)
        i.rot("leg_l", lambda t: (34 * s(t, .5), 0, 0)).rot("leg_r", lambda t: (-34 * s(t, .5), 0, 0))
        i.pos("root", lambda t: (0, .7 * abs(s(t, .5)), 0)).rot("tas", lambda t: (0, 0, 5 * s(t, .5, .2)))
        i.rot("arm_r", lambda t: (12 * s(t, .5), 0, 0))
        q = babbel("hoofd")
    elif fid == "zetfout":            # holds his bill up, sees the mistake
        i.rot("arm_r", lambda t: (-10 * h(t, 1, 2.6), 0, 0)).rot("hoofd", lambda t: (9 * h(t, 1.2, 1.6), 0, 0)).rot("hoofd", lambda t: (0, 9 * tril(t, 3.2, .8, .3), 0))
    elif fid == "garen":              # a stitch: needle in, needle out
        i.rot("arm_r", lambda t: (-16 * p(t, .4, 1.4) - 16 * p(t, 2.4, 1.4) - 16 * p(t, 4.2, 1.4), 0, 8 * p(t, .4, 1.4) + 8 * p(t, 2.4, 1.4) + 8 * p(t, 4.2, 1.4)))
        i.rot("hoofd", lambda t: (6, 0, 0))
    elif fid == "leeslamp":           # reads on, nods off, one more chapter
        i.rot("hoofd", lambda t: (12 * h(t, 2.2, 2.2, .9) - 5 * p(t, 4.5, .6), 0, 3 * h(t, 2.2, 2.2, .9)))
    elif fid == "kolom":              # points round the corner
        i.rot("arm_l", lambda t: (-8 * h(t, 1, 2.4), 0, -9 * s(t, .8) * h(t, 1, 2.4)))
    elif fid == "hoofdletter":        # weighs the bag, polishes his eyeglass
        i.rot("arm_l", lambda t: (-9 * p(t, 1, .9) - 9 * p(t, 2, .9), 0, 0)).rot("hoofd", lambda t: (0, 10 * h(t, 1, 2, .4), 0))

    elif fid == "vlechtje":           # combs, sips
        i.rot("arm_r", lambda t: (9 * s(t, 1.5) * h(t, .2, 3.4, .5), 0, -8 * h(t, .2, 3.4, .5)))
        i.rot("arm_l", lambda t: (-20 * h(t, 4.0, 1.6, .5), 0, 0)).rot("hoofd", lambda t: (-5 * h(t, 4.2, 1.2, .4), 0, 0))
        i.rot("vlecht", lambda t: (0, 0, .6 * s(t, 3)))
    elif fid == "optijd":             # runs on the spot
        i = staan(4.0, T=2.0)
        i.rot("leg_l", lambda t: (26 * s(t, .6667), 0, 0)).rot("leg_r", lambda t: (-26 * s(t, .6667), 0, 0)).pos("root", lambda t: (0, 1.0 * abs(s(t, .6667)), 0))
        i.rot("arm_l", lambda t: (14 * s(t, .6667), 0, 0)).rot("hand_r", lambda t: (0, 0, 7 * s(t, .3333))).rot("cape", lambda t: (7 * s(t, .6667), 0, 0))
    elif fid == "huurder":            # drinks tea; the sparrow hops
        i.pos("mus", lambda t: (0, 1.6 * abs(s(t, .8)) * h(t, 1, 1.6, .01) + 1.6 * abs(s(t, .8)) * h(t, 4.2, .8, .01), 0)).rot("mus", lambda t: (0, 24 * h(t, 2.6, 1.6), 0))
        i.rot("arm_r", lambda t: (-18 * h(t, 3.2, 1.6, .4), 0, 0))
        b, q = hupje("body"), babbel("hoofd")

    elif fid == "geeuw":              # asleep on his feet, nearly over, not quite
        i = staan(8.0, .02, 0, 1.2, 4.0)
        i.rot("body", lambda t: (1.5 * s(t, 4), 0, 4 * s(t, 8))).rot("hoofd", lambda t: (6 * s(t, 4, .25), 0, 6 * s(t, 8))).rot("hand_l", lambda t: (0, 0, -3 * s(t, 8)))
        b, q = knor(), knor()
    elif fid == "wekker":             # tick, tock; rings a little, nobody comes
        i.rot("body", lambda t: (0, 0, 5 * s(t, 2) + 5 * tril(t, 4.4, 1.0, .1))).pos("body", lambda t: (0, .5 * abs(tril(t, 4.4, 1.0, .1)), 0))
        i.rot("arm_l", lambda t: (0, 0, -20 * h(t, 4.4, 1.0))).rot("arm_r", lambda t: (0, 0, 20 * h(t, 4.4, 1.0)))
        q = babbel("body")
    elif fid == "doornguhsje":        # breathes under the quilt; lifts the pillow and lets it sink again
        i = A(8.0)
        i.sch("deken", lambda t: (1 + .02 * s(t, 4), 1 + .05 * s(t, 4), 1)).rot("hoofd", lambda t: (2 * s(t, 4), 0, 3 * s(t, 8)))
        i.rot("arm_r", lambda t: (-9 * h(t, 5, 2, .5), 0, 0)).rot("arm_l", lambda t: (0, 0, 3 * s(t, 8)))
        b = knor()
        b.rot("arm_r", lambda t: (-46 * p(t, .1, 1.1), 0, 0))
        q = knor()

    elif fid == "wafel":              # keeps an eye on the sky
        i.rot("hoofd", lambda t: (-16 * h(t, 1, 2.4) - 10 * h(t, 4.2, 1.2), 14 * h(t, 1, 2.4), 0)).rot("body", lambda t: (0, 0, 1.4 * tril(t, 3.4, .8, .14)))
    elif fid == "peperkoek":          # licks at a wall that is not there
        i.rot("hoofd", lambda t: (10 * p(t, 1, .8) + 10 * p(t, 1.9, .8) + 10 * p(t, 2.8, .8), -14 * h(t, .8, 3.0), 0)).rot("body", lambda t: (4 * h(t, .8, 3.0), -5 * h(t, .8, 3.0), 0))
    elif fid == "kaas":               # cold: it comes through the holes
        i.rot("body", lambda t: (0, 0, 2.2 * tril(t, 1.2, 1.4, .16) + 2.2 * tril(t, 4, 1.0, .16))).rot("arm_l", lambda t: (-12 * h(t, 1, 1.8), 0, 10 * h(t, 1, 1.8))).rot("arm_r", lambda t: (-12 * h(t, 1, 1.8), 0, -10 * h(t, 1, 1.8)))
    elif fid == "wolf":               # sniffs, blows his soup cool
        i.rot("hoofd", lambda t: (-5 * p(t, 1, .4) - 5 * p(t, 1.5, .4) + 12 * h(t, 3, 1.8, .5), 0, 0)).rot("body", lambda t: (3 * h(t, 3, 1.8, .5), 0, 0))
        i.rot("tail", lambda t: (0, 8 * s(t, 1.5), 0))

    elif fid == "guhbin":             # takes the cookie out, offers it, offers it again
        i.rot("arm_l", lambda t: (-12 * h(t, 1, 1.2) - 18 * h(t, 2.8, 1.6), 0, 0)).rot("hoofd", lambda t: (0, 0, -6 * h(t, 2.8, 1.6)))
    elif fid == "kleinejan":          # the tree sways along
        i.rot("hand_l", lambda t: (2 * s(t, 6), 0, 3 * s(t, 3))).rot("body", lambda t: (0, 0, 1.2 * s(t, 6)))
    elif fid == "tukje":
        i = staan(8.0, .022, 0, 1, 4.0)
        i.rot("hoofd", lambda t: (4 * s(t, 4, .25), 0, 3 * s(t, 8)))
        b, q = knor(), knor()

    elif fid == "guhcinderella":      # the slipper stretches and snaps back
        i.sch("muiltje", lambda t: (1 - .08 * h(t, 1.5, 1.5, .6), 1 + .22 * h(t, 1.5, 1.5, .6) - .10 * p(t, 3.0, .35), 1 + .05 * h(t, 1.5, 1.5, .6)))
        i.rot("arm_r", lambda t: (-14 * h(t, 1.5, 1.5, .6), 0, 0)).rot("leg_r", lambda t: (-5 * h(t, 1.5, 1.5, .6), 0, 0)).rot("hand_l", lambda t: (0, 0, 3 * s(t, 3)))
    elif fid == "schoenlepel":        # bows
        i.rot("body", lambda t: (20 * h(t, 2.4, 1.8, .6), 0, 0)).rot("hoofd", lambda t: (8 * h(t, 2.4, 1.8, .6), 0, 0)).rot("hand_l", lambda t: (-20 * h(t, 2.4, 1.8, .6), 0, 0))
    elif fid == "poef":               # swings the ladle: poof
        i.rot("arm_r", lambda t: (-14 * h(t, 1.4, 2.2, .4), 0, 16 * s(t, .75) * h(t, 1.4, 1.6, .3))).pos("hoofd", lambda t: (0, .8 * p(t, 3.2, .5), 0)).rot("hand_l", lambda t: (0, 0, 4 * s(t, 3)))
    elif fid == "truffel":            # they push each other, politely
        i = A(4.0)
        i.rot("truffel", lambda t: (0, 0, 3.5 * p(t, .3, 1.2) - 2 * p(t, 2.3, 1.2))).rot("fluffel", lambda t: (0, 0, -3.5 * p(t, 2.3, 1.2) + 2 * p(t, .3, 1.2)))
        i.pos("truffel", lambda t: (0, .3 * s(t, 2), 0)).pos("fluffel", lambda t: (0, -.3 * s(t, 2), 0))
        i.sch("muil", lambda t: (1 + .10 * p(t, .3, 1.2) + .10 * p(t, 2.3, 1.2), 1 - .05 * p(t, .3, 1.2) - .05 * p(t, 2.3, 1.2), 1))
        b, q = hupje("truffel", "fluffel"), babbel("truffel", "fluffel")

    elif fid == "roodguhpje":         # one for grandmother, one for me
        i.rot("arm_r", lambda t: (-26 * h(t, 1.4, 1.2, .35) - 26 * h(t, 3.6, 1.2, .35), 0, -10 * h(t, 1.4, 1.2, .35) - 10 * h(t, 3.6, 1.2, .35)))
        i.rot("hoofd", lambda t: (5 * p(t, 1.8, .4) + 5 * p(t, 4.0, .4), 0, 0)).rot("hand_l", lambda t: (0, 0, 5 * s(t, 2)))
    elif fid == "wolfbed":            # coughs; holds up the bowl
        i = A(8.0)
        i.sch("deken", lambda t: (1, 1 + .03 * s(t, 4), 1)).rot("hoofd", lambda t: (2 * s(t, 4), 4 * s(t, 8), 0))
        i.rot("hoofd", lambda t: (9 * p(t, 3, .35) + 9 * p(t, 3.4, .35) + 6 * p(t, 3.8, .35), 0, 0)).pos("hoofd", lambda t: (0, .5 * p(t, 3, .35) + .5 * p(t, 3.4, .35), 0))
        i.pos("kom", lambda t: (0, 1.2 * h(t, 5.4, 1.8, .5), 0)).rot("arm_r", lambda t: (-7 * h(t, 5.4, 1.8, .5), 0, 0)).rot("arm_l", lambda t: (-7 * h(t, 5.4, 1.8, .5), 0, 0))
        i.rot("tail", lambda t: (0, 0, 7 * s(t, 2)))
        b, q = knor(), babbel("hoofd")
    elif fid == "stamppot":           # tastes, shakes the ladle
        i.rot("arm_r", lambda t: (-22 * h(t, 1.2, 1.6, .5), 0, -6 * h(t, 1.2, 1.6, .5) + 12 * s(t, .4) * h(t, 3.8, 1.0, .2))).rot("hoofd", lambda t: (6 * h(t, 1.6, .8), 0, 0))
    elif fid == "kiek":               # lifts his camera: click
        i.pos("camera", lambda t: (0, 4.0 * h(t, 2, 1.4, .3), -.8 * h(t, 2, 1.4, .3))).rot("arm_l", lambda t: (-22 * h(t, 2, 1.4, .3), 0, 0)).rot("arm_r", lambda t: (-22 * h(t, 2, 1.4, .3), 0, 0))
        i.rot("hoofd", lambda t: (4 * h(t, 2, 1.4, .3), 0, 6 * h(t, 2, 1.4, .3)))

    elif fid == "sneeuwguhtje":       # shivers
        i.rot("body", lambda t: (0, 0, 1.8 * tril(t, .8, 1.4, .15) + 1.8 * tril(t, 4, 1.2, .15))).rot("hand_l", lambda t: (0, 0, 2 * s(t, 3)))
    elif fid == "spiegel":            # tilts, as if to see you better
        i.rot("body", lambda t: (3 * h(t, 2, 2.4, .6), 8 * s(t, 6), 4 * h(t, 2, 2.4, .6))).rot("arm_r", lambda t: (-16 * h(t, 2, 2.4, .6), 0, 0))
        i.pos("body", lambda t: (0, .4 * s(t, 3), 0))
        q = babbel("body")
    elif fid == "kijkmij":            # the mirror, another look, once more
        i.rot("arm_r", lambda t: (-12 * h(t, .8, 3.2, .5), 0, 0)).rot("hoofd", lambda t: (0, -18 * h(t, .8, 1.2, .4) - 18 * h(t, 2.4, 1.8, .4), -4 * h(t, 2.4, 1.8, .4)))
    elif fid == "kikkerblub":         # puffs up; the paper crown slides
        i = A(6.0)
        i.sch("blub", lambda t: (1 + .035 * s(t, 2), 1 - .025 * s(t, 2), 1 + .035 * s(t, 2))).rot("kroon", lambda t: (0, 0, 7 * h(t, 3, 1.4, .3))).rot("blad", lambda t: (0, 0, .7 * s(t, 6)))
        b = hupje("blub", hoog=5)
        q = babbel("blub")
    elif fid == "stuiter":            # boing
        i = A(2.4, dt=.1)
        hop = lambda t: 5.5 * abs(math.sin(math.pi * t / 1.2)) ** 1.0
        i.pos("root", lambda t: (0, hop(t), 0)).sch("bal", lambda t: (1 + .10 * (1 - hop(t) / 5.5) ** 3, 1 - .14 * (1 - hop(t) / 5.5) ** 3, 1 + .10 * (1 - hop(t) / 5.5) ** 3))
        i.rot("hoofd", lambda t: (-4 * s(t, 1.2), 0, 0)).rot("arm_l", lambda t: (0, 0, -9 * s(t, 1.2, .1))).rot("arm_r", lambda t: (0, 0, 9 * s(t, 1.2, .1)))
        b, w = blij().leeg("leg_l", "leg_r"), i
        q.leeg("body")
    elif fid == "hein":               # sobs; the hoops round his heart strain and spring
        i.rot("body", lambda t: (2 * p(t, .6, .4) + 2 * p(t, 1.1, .4) + 2 * p(t, 1.6, .4), 0, 0)).pos("hoofd", lambda t: (0, -.4 * p(t, .6, .4) - .4 * p(t, 1.1, .4), 0))
        i.sch("banden", lambda t: (1 + .06 * h(t, 3.4, 1.2, .9) + .02 * tril(t, 4.6, .6, .1), 1, 1 + .06 * h(t, 3.4, 1.2, .9)))

    elif fid == "lelijk":             # l_ = before: makes himself small; m_ = after: proud
        i = A(6.0)
        for r in ("l_", "m_"):
            i.sch(r + "body", lambda t: (1 + .012 * s(t, 3), 1 - .012 * s(t, 3), 1 + .012 * s(t, 3)))
        i.rot("l_hoofd", lambda t: (9 * h(t, 1.5, 2.4, .6), 10 * s(t, 6), 0)).rot("l_arm_l", lambda t: (0, 0, 10 * s(t, 1.5) * h(t, 4.2, 1.2))).rot("l_arm_r", lambda t: (0, 0, -10 * s(t, 1.5) * h(t, 4.2, 1.2)))
        i.rot("m_hoofd", lambda t: (-4, 5 * s(t, 6), 0)).rot("m_arm_l", lambda t: (0, 0, -12 * p(t, 2, 1.4) + 3 * s(t, 3))).rot("m_arm_r", lambda t: (0, 0, 12 * p(t, 2, 1.4) - 3 * s(t, 3))).rot("m_cape", lambda t: (3 * s(t, 3), 0, 0)).rot("m_tail", lambda t: (0, 10 * s(t, 2), 0))
        w = A(.8, dt=.05)
        b = hupje("l_root", "m_root")
        q = babbel("l_hoofd", "m_hoofd")
    elif fid == "koor":               # three beaks, never together
        i = A(4.0)
        for n, f in ((0, 0.0), (1, .33), (2, .7)):
            i.pos(f"eend{n}", lambda t, f=f: (0, 1.0 * abs(s(t, 1.3333, f)), 0)).rot(f"eend{n}", lambda t, f=f: (-6 * p((t + f * 1.3) % 2, .2, 1.2), 0, 4 * s(t, 2, f)))
        b = hupje("eend0", "eend1", "eend2")
        q = babbel("eend0", "eend1", "eend2")
    elif fid == "kwaak":              # counts: one, two, three, four, and one too many
        i = A(6.0)
        i.rot("body", lambda t: (2 * p(t, .5, .5) + 2 * p(t, 1.2, .5) + 2 * p(t, 1.9, .5) + 2 * p(t, 2.6, .5), 12 * s(t, 6), 3 * s(t, 3))).rot("body", lambda t: (0, 0, 5 * h(t, 4, 1.2)))
        b, q = hupje("body"), babbel("body")
    elif fid == "reiger":             # beats time, forgets where he was
        i.rot("arm_r", lambda t: (-16 * s(t, 1) * h(t, .1, 4.2, .4), 0, 14 * s(t, 1, .25) * h(t, .1, 4.2, .4))).rot("nek", lambda t: (4 * s(t, 2), 0, 0))
        i.rot("hoofd", lambda t: (0, 20 * s(t, .9) * h(t, 4.6, 1.2, .3), 0))

    elif fid == "guheizer":           # shows his suit
        i.rot("arm_l", lambda t: (-10 * h(t, 1, 2.4, .5), 0, -12 * h(t, 1, 2.4, .5))).rot("body", lambda t: (-3 * h(t, 1, 2.4, .5), 10 * s(t, 6), 0))
    elif fid == "sleep":              # heavy, that train of nothing
        i.rot("arm_l", lambda t: (-5 * s(t, 1.5), 0, 0)).rot("arm_r", lambda t: (-5 * s(t, 1.5, .5), 0, 0)).rot("body", lambda t: (2.5 * h(t, 2, 1.6), 0, 0)).pos("body", lambda t: (0, -.5 * h(t, 2, 1.6), 0))
    elif fid in ("niks", "noppes"):   # empty hangers, turned for the light
        ph = 0 if fid == "niks" else .5
        i.rot("hand_l", lambda t: (0, 14 * s(t, 2, ph), 4 * s(t, 1.5))).rot("hand_r", lambda t: (0, -14 * s(t, 2, ph), -4 * s(t, 1.5)))
        i.rot("brei", lambda t: (3 * s(t, .6667), 0, 2 * s(t, 1))).rot("hoofd", lambda t: (0, -10 * h(t, 3.6, 1.6), 0))
    elif fid == "zegthet":            # shouts through his horn
        i.rot("arm_l", lambda t: (-20 * h(t, 2, 1.8, .3), 0, 0)).rot("hoofd", lambda t: (-9 * h(t, 2, 1.8, .3) - 2 * tril(t, 2.2, 1.4, .2), 0, 0))
        q = babbel("hoofd")

    elif fid == "alice":              # a bite bigger, a sip smaller, never right
        i = staan(8.0, T=4.0)
        i.sch("root", lambda t: (1 + .10 * h(t, 1.4, 2.0, .5) - .10 * h(t, 4.6, 2.0, .5),) * 3)
        i.rot("arm_r", lambda t: (-24 * h(t, .6, 1.1, .3), 0, 0)).rot("arm_l", lambda t: (-24 * h(t, 3.8, 1.1, .3), 0, 0))
    elif fid == "haas":               # looks at his diary, his watch, his diary
        i.rot("oor_l", lambda t: (14 * p(t, 1, .4) + 14 * p(t, 1.5, .4), 0, 3 * s(t, 3))).rot("oor_r", lambda t: (12 * p(t, 4.2, .4), 0, -3 * s(t, 3)))
        i.rot("horloge", lambda t: (0, 0, 10 * s(t, 1))).rot("arm_l", lambda t: (-14 * h(t, 2.4, 1.6, .3), 0, 0)).rot("hoofd", lambda t: (10 * h(t, 2.6, 1.2, .3), 0, 0)).rot("leg_r", lambda t: (-10 * abs(s(t, .5)) * h(t, 4.4, 1.4, .1), 0, 0))
    elif fid == "hoedenguh":          # five hats, all tottering; pours
        for n in range(5):
            i.rot(f"hoed{n}", lambda t, n=n: (1.2 * s(t, 3, .12 * n), 0, (2.0 + .5 * n) * s(t, 2, -.10 * n)))
        i.rot("arm_r", lambda t: (-8 * h(t, 2, 2.2, .5), 0, 0)).rot("hand_r", lambda t: (14 * h(t, 2.3, 1.6, .5), 0, 0)).rot("arm_l", lambda t: (-5 * h(t, 2, 2.2, .5), 0, 0))
    elif fid == "grijnsguh":          # goes: tail, body; the grin stays longest, then comes back the other way
        i = A(12.0)
        k = lambda t, a, e: max(.001, 1 - h(t, a, e - a, .8))
        i.sch("tail", lambda t: (k(t, 4, 11),) * 3).sch("leg_f", lambda t: (k(t, 5, 10.4),) * 3).sch("body", lambda t: (k(t, 5.4, 10),) * 3)
        i.rot("tail", lambda t: (0, 0, 8 * s(t, 3))).rot("hoofd", lambda t: (0, 0, 5 * s(t, 4))).pos("hoofd", lambda t: (0, .7 * s(t, 4), 0))
        i.sch("root", lambda t: (1, 1, 1))
        b, q, w = hupje("hoofd"), babbel("hoofd"), i
    elif fid == "hartenguhgin":       # KOP...!
        i.rot("arm_l", lambda t: (-30 * h(t, 2.0, .9, .2), 0, 0)).rot("hand_l", lambda t: (0, 0, 2 * s(t, 3))).rot("hoofd", lambda t: (-6 * h(t, 1.8, 1.0, .2) + 9 * p(t, 2.8, .4), 0, 0)).pos("body", lambda t: (0, .7 * p(t, 2.8, .35), 0))
    elif fid == "remise":             # thinks; offers the sign
        i = staan(8.0, T=4.0)
        i.rot("arm_l", lambda t: (-12 * h(t, 5, 2.2, .5), 0, 0)).rot("hoofd", lambda t: (6 * h(t, 1, 3.4, .8) - 4 * h(t, 5, 2.2, .5), 0, 0))
    elif fid == "pietje":             # step. wait. step.
        i.pos("root", lambda t: (0, 1.6 * p(t, 1, .4) + 1.6 * p(t, 4, .4), 0)).rot("body", lambda t: (0, 10 * h(t, 1.2, 2.6, .2), 0)).rot("hoedje", lambda t: (0, 0, 5 * p(t, 1.1, .6) + 5 * p(t, 4.1, .6)))
        b, q = hupje("root"), babbel("hoofd")

    elif fid == "gelaarsd":           # a lordly tail, the third boot held up
        i.rot("tail", lambda t: (0, 0, 10 * s(t, 3))).rot("arm_l", lambda t: (-9 * h(t, 1.6, 2, .4), 0, 0)).rot("hoofd", lambda t: (0, 0, 5 * h(t, 1.6, 2, .4)))
    elif fid == "markies":            # looks over his shoulder; may not
        i.rot("hoofd", lambda t: (0, 26 * h(t, 1.6, .7, .2), 0)).rot("hoofd", lambda t: (6 * h(t, 2.5, 1.2, .3), 0, 0)).rot("hand_r", lambda t: (0, 0, 3 * s(t, 2)))
    elif fid == "grootspraak":        # beats his chest; the mouse tail gives him away
        i.rot("arm_r", lambda t: (-18 * h(t, 1.4, 1.6, .2) - 8 * s(t, .4) * h(t, 1.5, 1.3, .1), 0, -12 * h(t, 1.4, 1.6, .2))).rot("hoofd", lambda t: (-6 * h(t, 1.4, 1.6, .3), 0, 0)).rot("hand_l", lambda t: (0, 0, 2 * s(t, 3)))
    elif fid == "links":              # the stack totters to the left
        i.rot("stapel", lambda t: (0, 0, -3 * h(t, 2, 1.6, .5) + .8 * s(t, 1.5))).rot("hoofd", lambda t: (0, -18 * h(t, 2, 1.6, .5), 0)).rot("arm_r", lambda t: (-8 * s(t, 1), 0, 0))

    elif fid == "repelguhtje":        # dances
        i = A(2.4, dt=.1)
        hop = lambda t: 2.6 * abs(s(t, 2.4)) if False else 2.6 * abs(math.sin(math.pi * t / .6))
        i.pos("root", lambda t: (0, hop(t), 0)).rot("root", lambda t: (0, 0, 5 * s(t, 1.2)))
        i.rot("leg_l", lambda t: (-22 * max(0, s(t, 1.2)), 0, 0)).rot("leg_r", lambda t: (-22 * max(0, -s(t, 1.2)), 0, 0))
        i.rot("arm_l", lambda t: (0, 0, -16 * s(t, 1.2))).rot("arm_r", lambda t: (0, 0, -16 * s(t, 1.2))).rot("muts", lambda t: (6 * s(t, .6), 0, 12 * s(t, 1.2, .2)))
        i.rot("hoofd", lambda t: (0, 8 * s(t, 2.4), -5 * s(t, 1.2))).rot("tail", lambda t: (0, 14 * s(t, .6), 0))
        w = lopen()
    elif fid == "vlasje":             # the wheel turns; she nods off over it
        i = staan(6.0, .015, 0, 1)
        i.rot("wiel", lambda t: (120.0 * t, 0, 0)).rot("hoofd", lambda t: (13 * h(t, 1.5, 3.2, 1.2) - 6 * p(t, 4.7, .5), 0, 4 * h(t, 1.5, 3.2, 1.2))).rot("arm_r", lambda t: (-8 * s(t, 1.5), 0, 0)).rot("arm_l", lambda t: (-8 * s(t, 1.5, .5), 0, 0))
        b, w = blij(), A(.8, dt=.05)
        for a in (b, q):
            a.rot("wiel", lambda t: (120.0 * t, 0, 0))
    elif fid == "nogmeer":            # more
        i.rot("stapel", lambda t: (0, 0, 2 * s(t, 2))).rot("arm_l", lambda t: (-10 * h(t, 2, 2, .4), 0, 0)).rot("arm_r", lambda t: (-10 * h(t, 2, 2, .4), 0, 0)).rot("hoofd", lambda t: (7 * h(t, 2, 2, .4), 0, 0))

    elif fid == "blub":               # all seven in one model: each its own thing
        i = A(4.0)
        i.sch("blub", lambda t: (1 + .03 * s(t, 2), 1 - .035 * s(t, 2), 1 + .03 * s(t, 2))).pos("wolkje", lambda t: (.9 * s(t, 4), .5 * s(t, 2), 0)).rot("blub", lambda t: (0, 0, 2 * s(t, 4)))
        i.rot("v_handdoek", lambda t: (0, 0, 0))
        w = A(.6, dt=.05)
        w.pos("blub", lambda t: (0, 1.8 * abs(math.sin(math.pi * t / .6)), 0))
        b, q = hupje("blub"), babbel("blub")
    return i, w, b, q


def animaties(fid, geo):
    bones = {x["name"] for x in geo["bones"]}
    i, w, b, q = maak(fid)
    return {"idle": i.json(bones), "walk": w.json(bones), "blij": b.json(bones), "praat": q.json(bones)}
