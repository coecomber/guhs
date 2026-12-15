package nl.juiced.guhs.feature.guhscape.ritme;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.guhscape.actie.GsActies;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.ritme.RitmeKegel.Kant;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Game tests of the ritme arena (batch gs_ritme; run with {@code -Pgt=RitmeGameTests}). The test server has no Guhscape dimension,
 * so the arena is built in the test level ({@link RitmeArena#proefOorsprong}) and the tests drive the game ticks themselves, in the
 * server's order: first the player's queue ({@link GsTick#tickSpeler}: walking), then the fight ({@link RitmeArena#spelTick}).
 * <ul>
 *   <li>{@link #kegelsDekkenAlles}: every tile within reach belongs to exactly one cone, every melee spot too; pillars, start and
 *   board are out of reach.</li>
 *   <li>{@link #altijdOntwijkbaar}: on the BUILT arena (the kern's own path finding, GsPad): from every tile of every cone a tile
 *   outside it is at most {@link RitmeKegel#MAX_UITWEG} steps away.</li>
 *   <li>{@link #ritmeEnSchade}: medium: count down 3 ticks, a slam every 6 ticks, red exactly 2 ticks before; standing still in the
 *   cone costs 25 % of the max Levenspunten; the song starts with its fixed bars.</li>
 *   <li>{@link #ontwijkenLopen} / {@link #ontwijkenRennen}: from the deepest tile of the cone, reacting on the first red tick:
 *   medium walking = no hit; hard running = no hit, hard walking from there = hit (hard asks you to run).</li>
 *   <li>{@link #flauwVallenIsOefenen}: hard, two slams = fainted: back at the start, full Levenspunten, the Mika healed, counting
 *   down again, nothing else lost.</li>
 *   <li>{@link #winnenGeeftScore}: the Mika at 0: won, the time on the scoreboard (a record), the phase KLAAR.</li>
 * </ul>
 */
public class RitmeGameTests {
    private static final String BATCH = "gs_ritme";
    private static final long ZAAD = 1234L;

    /** The arena's middle-relative floor tiles where you can stand (sand, not the body, not a pillar or the board). */
    private static List<int[]> vloerTegels() {
        List<int[]> uit = new ArrayList<>();
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                if (!RitmeArena.vloer(dx, dz) || RitmeKegel.lijf(dx, dz - RitmeArena.ANKER_Z) || bezet(dx, dz)) {
                    continue;
                }
                uit.add(new int[] {dx, dz});
            }
        }
        return uit;
    }

    private static boolean bezet(int dx, int dz) {
        for (int[] z : RitmeArena.ZUILEN) {
            if (z[0] == dx && z[1] == dz) {
                return true;
            }
        }
        return RitmeArena.BORD[0] == dx && RitmeArena.BORD[1] == dz;
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void kegelsDekkenAlles(GameTestHelper h) {
        int inBereik = 0;
        for (int[] t : vloerTegels()) {
            int x = t[0], z = t[1] - RitmeArena.ANKER_Z;
            int aantal = 0;
            for (Kant k : Kant.values()) {
                aantal += RitmeKegel.in(k, x, z) ? 1 : 0;
            }
            h.assertTrue(aantal <= 1, "tile " + x + "," + z + " is in " + aantal + " cones");
            if (aantal == 1) {
                inBereik++;
            }
            if (RitmeKegel.melee(x, z)) {
                h.assertTrue(aantal == 1, "melee spot " + x + "," + z + " is in a cone");
            }
        }
        for (int[] z : RitmeArena.ZUILEN) {
            h.assertTrue(RitmeKegel.welke(z[0], z[1] - RitmeArena.ANKER_Z) == null, "pillar out of reach");
        }
        h.assertTrue(RitmeKegel.welke(0, RitmeArena.START_Z - RitmeArena.ANKER_Z) == null, "start out of reach");
        h.assertTrue(RitmeKegel.welke(RitmeArena.BORD[0], RitmeArena.BORD[1] - RitmeArena.ANKER_Z) == null, "board out of reach");
        h.assertTrue(inBereik > 50, "the cones cover the front: " + inBereik);
        h.succeed();
    }

    /** The steps from this tile (absolute) to the nearest tile outside cone k (null: none found). */
    private static List<BlockPos> uitweg(ServerLevel level, BlockPos van, Kant k) {
        BlockPos a = RitmeArena.anker(0);
        return GsPad.zoek(level, van, t -> !RitmeKegel.in(k, t.getX() - a.getX(), t.getZ() - a.getZ()), van);
    }

    private static void opzet(GameTestHelper h) {
        RitmeArena.proefOorsprong = h.absolutePos(new BlockPos(0, 6, 0));
        RitmeArena.bouw(h.getLevel(), 0);
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void altijdOntwijkbaar(GameTestHelper h) {
        opzet(h);
        ServerLevel level = h.getLevel();
        try {
            BlockPos m = RitmeArena.midden(0);
            for (int[] t : vloerTegels()) {
                h.assertTrue(GsPad.staanbaar(level, m.offset(t[0], 0, t[1])), "floor tile " + t[0] + "," + t[1] + " standable");
            }
            for (int x = -1; x <= 1; x++) {
                h.assertTrue(!GsPad.staanbaar(level, RitmeArena.wereld(0, x, -2)), "nobody stands under the Mika");
            }
            int tegels = 0;
            for (Kant k : Kant.values()) {
                for (int[] t : RitmeKegel.tegels(k)) {
                    BlockPos w = RitmeArena.wereld(0, t[0], t[1]);
                    if (!RitmeArena.vloer(w.getX() - m.getX(), w.getZ() - m.getZ())) {
                        continue;
                    }
                    List<BlockPos> pad = uitweg(level, w, k);
                    h.assertTrue(pad != null && !pad.isEmpty(), "a way out of " + k + " from " + t[0] + "," + t[1]);
                    h.assertTrue(pad.size() <= RitmeKegel.MAX_UITWEG, "out of " + k + " from " + t[0] + "," + t[1] + " in " + pad.size() + " steps");
                    tegels++;
                }
            }
            h.assertTrue(tegels > 50, "checked " + tegels + " cone tiles");
        } finally {
            RitmeArena.proefOorsprong = null;
        }
        h.succeed();
    }

    /** Drives the fight from game tick {@code van} up to and including {@code tot}: the player's queue first, then the fight. */
    private static void ticks(ServerLevel level, RitmeArena.Sessie s, ServerPlayer p, long van, long tot) {
        for (long t = van; t <= tot; t++) {
            GsTick.tickSpeler(p);
            RitmeArena.spelTick(level, s, p, t);
        }
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void ritmeEnSchade(GameTestHelper h) {
        opzet(h);
        ServerLevel level = h.getLevel();
        ServerPlayer p = GuhMockPlayer.of(h);
        RitmeArena.Sessie s = RitmeArena.proefSessie(level, p, RitmeNiveau.MEDIUM, ZAAD);
        try {
            long t0 = s.faseTick;
            ticks(level, s, p, t0, t0 + RitmeArena.AFTEL - 1);
            h.assertTrue(s.fase == RitmeArena.Fase.AFTELLEN, "still counting down after " + RitmeArena.AFTEL + " ticks");
            ticks(level, s, p, t0 + RitmeArena.AFTEL, t0 + RitmeArena.AFTEL);
            h.assertTrue(s.fase == RitmeArena.Fase.VECHT && s.volgende == s.begin + 6, "the fight starts, first slam 6 ticks later");
            h.assertTrue(s.kant == Kant.MIDDEN, "the song starts in the middle (bar MLMR)");
            // stand in the coming cone, still
            int[] tegel = RitmeKegel.tegels(s.kant).get(0);
            BlockPos daar = RitmeArena.wereld(0, 0, 2);
            RitmeArena.zetSpeler(p, daar);
            long slag = s.volgende;
            ticks(level, s, p, s.begin + 1, slag - 3);
            h.assertTrue(s.getoond.isEmpty(), "not red yet 3 ticks before the slam");
            ticks(level, s, p, slag - 2, slag - 2);
            h.assertTrue(!s.getoond.isEmpty(), "red exactly 2 ticks before the slam");
            int hp = GsGevecht.hp(p);
            ticks(level, s, p, slag - 1, slag - 1);
            h.assertTrue(s.geraakt == 0 && GsGevecht.hp(p) == hp, "no damage before the beat");
            ticks(level, s, p, slag, slag);
            int verwacht = RitmeNiveau.MEDIUM.schade(GsGevecht.maxHp(p));
            h.assertTrue(s.geraakt == 1 && GsGevecht.hp(p) == hp - verwacht, "hit on the beat for " + verwacht + " (25 %): hp " + GsGevecht.hp(p) + " was " + hp);
            h.assertTrue(s.volgende == slag + 6, "the next slam 6 ticks later");
            // the song: MLMR MRML
            StringBuilder lied = new StringBuilder();
            RitmePatroon pt = new RitmePatroon(ZAAD);
            for (int i = 0; i < 8; i++) {
                lied.append(pt.volgende().name().charAt(0));
            }
            h.assertTrue(lied.toString().equals("MLMRMRML"), "the song starts with its two fixed bars: " + lied);
            h.assertTrue(tegel.length == 2, "cone tiles");
        } finally {
            RitmeArena.proefEinde(p, s);
        }
        h.succeed();
    }

    /** A sand tile of this cone (absolute). */
    private static BlockPos vloerTegel(Kant k) {
        BlockPos m = RitmeArena.midden(0);
        for (int[] t : RitmeKegel.tegels(k)) {
            BlockPos w = RitmeArena.wereld(0, t[0], t[1]);
            if (RitmeArena.vloer(w.getX() - m.getX(), w.getZ() - m.getZ()) && !RitmeKegel.naast(t[0], t[1])) {
                return w;
            }
        }
        throw new IllegalStateException("no floor tile in " + k);
    }

    /** The cone tile (in the built arena) with the longest way out, and that way out. */
    private static List<BlockPos> diepste(ServerLevel level, Kant k, BlockPos[] van) {
        BlockPos m = RitmeArena.midden(0);
        List<BlockPos> best = null;
        for (int[] t : RitmeKegel.tegels(k)) {
            BlockPos w = RitmeArena.wereld(0, t[0], t[1]);
            if (!RitmeArena.vloer(w.getX() - m.getX(), w.getZ() - m.getZ())) {
                continue;
            }
            List<BlockPos> pad = uitweg(level, w, k);
            if (pad != null && (best == null || pad.size() > best.size())) {
                best = pad;
                van[0] = w;
            }
        }
        return best;
    }

    /** From the deepest tile of the first slam's cone, starting to walk/run out on the first red tick: hit or not? */
    private static boolean ontwijk(GameTestHelper h, RitmeNiveau n, boolean rennen) {
        ServerLevel level = h.getLevel();
        ServerPlayer p = GuhMockPlayer.of(h);
        RitmeArena.Sessie s = RitmeArena.proefSessie(level, p, n, ZAAD);
        try {
            long t0 = s.faseTick;
            ticks(level, s, p, t0, t0 + RitmeArena.AFTEL);
            BlockPos[] van = new BlockPos[1];
            List<BlockPos> uit = diepste(level, s.kant, van);
            h.assertTrue(uit != null && uit.size() == RitmeKegel.MAX_UITWEG, "the deepest tile needs " + RitmeKegel.MAX_UITWEG + " steps");
            RitmeArena.zetSpeler(p, van[0]);
            GsSpelerData.van(p).rennen = rennen;
            long slag = s.volgende, rood = slag - n.waarschuwing;
            ticks(level, s, p, s.begin + 1, rood);
            h.assertTrue(!s.getoond.isEmpty(), "red now");
            // the click comes in during the red tick; the next game tick it is worked off
            GsTick.vervang(p, new GsActies.Loop(uit.get(uit.size() - 1)));
            ticks(level, s, p, rood + 1, slag);
            return s.geraakt > 0;
        } finally {
            RitmeArena.proefEinde(p, s);
        }
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void ontwijkenLopen(GameTestHelper h) {
        opzet(h);
        h.assertTrue(!ontwijk(h, RitmeNiveau.MEDIUM, false), "medium: walking out in time");
        opzet(h);
        h.assertTrue(!ontwijk(h, RitmeNiveau.MAKKELIJK, false), "easy: walking out in time");
        h.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void ontwijkenRennen(GameTestHelper h) {
        opzet(h);
        h.assertTrue(!ontwijk(h, RitmeNiveau.MOEILIJK, true), "hard: running out in time");
        opzet(h);
        h.assertTrue(ontwijk(h, RitmeNiveau.MOEILIJK, false), "hard: walking from the deepest tile is too slow");
        h.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void flauwVallenIsOefenen(GameTestHelper h) {
        opzet(h);
        ServerLevel level = h.getLevel();
        ServerPlayer p = GuhMockPlayer.of(h);
        RitmeArena.Sessie s = RitmeArena.proefSessie(level, p, RitmeNiveau.MOEILIJK, ZAAD);
        try {
            long t = s.faseTick;
            ticks(level, s, p, t, t + RitmeArena.AFTEL);
            t += RitmeArena.AFTEL;
            int max = GsGevecht.maxHp(p);
            int nodig = (max + RitmeNiveau.MOEILIJK.schade(max) - 1) / RitmeNiveau.MOEILIJK.schade(max);
            for (int i = 0; i < nodig; i++) {
                RitmeArena.zetSpeler(p, vloerTegel(s.kant));
                long slag = s.volgende;
                ticks(level, s, p, t + 1, slag);
                t = slag;
            }
            h.assertTrue(s.pogingen == 2, "fainted once: attempt 2, was " + s.pogingen);
            h.assertTrue(s.fase == RitmeArena.Fase.AFTELLEN, "counting down again");
            h.assertTrue(GsGevecht.hp(p) == max, "full Levenspunten again");
            BlockPos tile = GsTick.loper(p).tile;
            BlockPos start = RitmeArena.start(0);
            h.assertTrue(tile.getX() == start.getX() && tile.getZ() == start.getZ(), "back at the start of the arena: " + tile.toShortString());
            h.assertTrue(s.mika != null && s.mika.hp == RitmeNiveau.MOEILIJK.hp, "the Mika healed");
        } finally {
            RitmeArena.proefEinde(p, s);
        }
        h.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void winnenGeeftScore(GameTestHelper h) {
        opzet(h);
        ServerLevel level = h.getLevel();
        ServerPlayer p = GuhMockPlayer.of(h);
        RitmeArena.Sessie s = RitmeArena.proefSessie(level, p, RitmeNiveau.MAKKELIJK, ZAAD);
        try {
            long t = s.faseTick;
            ticks(level, s, p, t, t + RitmeArena.AFTEL + 20);
            h.assertTrue(s.mika != null && s.mika.gsAanvalbaar(p), "the Mika can be hit during the fight");
            RitmeData d = RitmeData.van(level);
            int voor = d.beste[RitmeNiveau.MAKKELIJK.ordinal()];
            s.mika.gsZetHp(0);
            s.mika.gsDood(p);
            h.assertTrue(s.gewonnen && s.fase == RitmeArena.Fase.KLAAR, "won");
            int na = d.beste[RitmeNiveau.MAKKELIJK.ordinal()];
            h.assertTrue(na > 0 && (voor == 0 || na <= voor), "the time is on the board: " + na);
        } finally {
            RitmeArena.proefEinde(p, s);
        }
        h.succeed();
    }
}
