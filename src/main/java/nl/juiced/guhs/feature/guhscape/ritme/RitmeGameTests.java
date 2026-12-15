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
 *   <li>{@link #winnenGeeftScore}: a killing blow before the enrage starts it instead; after it, the Mika at 0: won, the time on the
 *   scoreboard (a record), the phase KLAAR.</li>
 *   <li>{@link #animatieOpDeTel}: the model's slam (hit at 2.4 s, speed 7 / beat) lands on the beat for every level.</li>
 *   <li>{@link #sifonsGelukt} / {@link #sifonsMislukt}: the siphon phase (80/60/40/20 %), turned in time or the shockwave.</li>
 *   <li>{@link #woedeBliksemEnVloer}: the enrage at 5 % (+20 % once), lightning on your tile, the floor crumbling only far from the
 *   cones (so "always dodgeable" stays true).</li>
 *   <li>{@link #verwegBliksem}: far away you get a lightning shadow on every slam; one step dodges it.</li>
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
            for (Kant k : Kant.ENKEL) {
                aantal += RitmeKegel.in(k, x, z) ? 1 : 0;
            }
            h.assertTrue(RitmeKegel.in(Kant.BEIDE, x, z) == (RitmeKegel.in(Kant.LINKS, x, z) || RitmeKegel.in(Kant.RECHTS, x, z)),
                    "beide = links + rechts at " + x + "," + z);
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
        for (int x = -1; x <= 1; x++) {
            h.assertTrue(!RitmeKegel.in(Kant.BEIDE, x, RitmeKegel.LIJF_Z1 + 1), "beide: the middle three columns in front are safe");
        }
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
            h.assertTrue(s.kant == Kant.RECHTS, "the song starts on the right (bar RLBM)");
            // stand in the coming cone, still
            int[] tegel = RitmeKegel.tegels(s.kant).get(0);
            RitmeArena.zetSpeler(p, vloerTegel(s.kant));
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
            h.assertTrue(lied.toString().equals("RLBMLRMB"), "the song starts with its two fixed bars: " + lied);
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

    /** Each level: the model's slam (hit 2.4 s in, at speed 7 / beat) started voorsprong server ticks early lands on the beat. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void animatieOpDeTel(GameTestHelper h) {
        for (RitmeNiveau n : RitmeNiveau.values()) {
            double snel = RitmeMika.snelheid(n.interval);
            double raakNa = RitmeMika.SLAG_RAAK / snel;   // (seconds after the start)
            double start = RitmeMika.voorsprong(n.interval) / 20.0;
            h.assertTrue(Math.abs(start - raakNa) <= 0.025 + 1e-9, n + ": the hit lands " + (start - raakNa) + " s off the beat");
            h.assertTrue(Math.abs(RitmeMika.SLAG_LENGTE / snel - n.interval * 0.6) < 1e-9, n + ": one slam fills exactly one beat");
            h.assertTrue(raakNa >= n.waarschuwing * 0.6, n + ": the red warning falls inside the wind-up");
        }
        h.succeed();
    }

    /** Drives a fresh fight through its count-down; returns the first fight tick. */
    private static long totVecht(ServerLevel level, RitmeArena.Sessie s, ServerPlayer p) {
        long t = s.faseTick;
        ticks(level, s, p, t, t + RitmeArena.AFTEL);
        return t + RitmeArena.AFTEL;
    }

    /** Siphons: at 80 % the slams stop and 3 siphons rise (medium); all turned in time = he takes 5 %; then the song goes on. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void sifonsGelukt(GameTestHelper h) {
        opzet(h);
        ServerLevel level = h.getLevel();
        ServerPlayer p = GuhMockPlayer.of(h);
        RitmeArena.Sessie s = RitmeArena.proefSessie(level, p, RitmeNiveau.MEDIUM, ZAAD);
        try {
            long t = totVecht(level, s, p);
            int max = RitmeNiveau.MEDIUM.hp;
            s.mika.hp = (int) (max * 0.8);
            ticks(level, s, p, t + 1, t + 1);
            h.assertTrue(s.fase == RitmeArena.Fase.SIFON && s.sifons.size() == RitmeFasen.sifonAantal(RitmeNiveau.MEDIUM), "siphons: " + s.sifons.size());
            h.assertTrue(!s.mika.gsAanvalbaar(p), "he can't be hit while the siphons stand");
            for (BlockPos b : s.sifons) {
                h.assertTrue(level.getBlockState(b).is(net.minecraft.world.level.block.Blocks.RESPAWN_ANCHOR), "a siphon stands at " + b.toShortString());
            }
            int hp = s.mika.hp;
            for (BlockPos b : List.copyOf(s.sifons)) {
                h.assertTrue(RitmeFasen.draaiOm(level, s, p, b), "turned");
            }
            ticks(level, s, p, t + 2, t + 2);
            int verwacht = Math.max(1, (int) Math.round(max * RitmeFasen.SIFON_SCHADE));
            h.assertTrue(s.mika.hp == hp - verwacht, "the siphons drain him: " + s.mika.hp + " was " + hp);
            ticks(level, s, p, t + 3, t + 2 + RitmeFasen.TREFFER_TICKS);
            h.assertTrue(s.fase == RitmeArena.Fase.VECHT && s.mika.gsAanvalbaar(p) && s.sifons.isEmpty(), "the song goes on, the siphons are gone");
            h.assertTrue(s.drempel == 1, "the 80 % threshold is used up");
        } finally {
            RitmeArena.proefEinde(p, s);
        }
        h.succeed();
    }

    /** Siphons missed (easy): the shockwave hits you, wherever you stand, 3 ticks into the clap; then the song goes on. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void sifonsMislukt(GameTestHelper h) {
        opzet(h);
        ServerLevel level = h.getLevel();
        ServerPlayer p = GuhMockPlayer.of(h);
        RitmeArena.Sessie s = RitmeArena.proefSessie(level, p, RitmeNiveau.MAKKELIJK, ZAAD);
        try {
            long t = totVecht(level, s, p);
            s.mika.hp = (int) (RitmeNiveau.MAKKELIJK.hp * 0.6);   // (two thresholds at once: one siphon phase)
            ticks(level, s, p, t + 1, t + 1);
            h.assertTrue(s.fase == RitmeArena.Fase.SIFON && s.drempel == 2, "one siphon phase for 80 and 60 %");
            int hp = GsGevecht.hp(p);
            long einde = t + 1 + RitmeFasen.sifonTijd(RitmeNiveau.MAKKELIJK);
            ticks(level, s, p, t + 2, einde + RitmeFasen.SCHOKGOLF_RAAK - 1);
            h.assertTrue(s.schokgolfGeraakt == 0 && GsGevecht.hp(p) == hp, "no shockwave before the clap lands");
            ticks(level, s, p, einde + RitmeFasen.SCHOKGOLF_RAAK, einde + RitmeFasen.SCHOKGOLF_RAAK);
            h.assertTrue(s.schokgolfGeraakt == 1 && GsGevecht.hp(p) == hp - RitmeNiveau.MAKKELIJK.schade(GsGevecht.maxHp(p)), "the shockwave hits");
            ticks(level, s, p, einde + RitmeFasen.SCHOKGOLF_RAAK + 1, einde + RitmeFasen.SCHOKGOLF_TICKS);
            h.assertTrue(s.fase == RitmeArena.Fase.VECHT && s.sifons.isEmpty(), "the song goes on");
        } finally {
            RitmeArena.proefEinde(p, s);
        }
        h.succeed();
    }

    /** Enrage at 5 %: +20 %, 4 ticks of shaking, then lightning on your tile (shadow 2 ticks) and the floor crumbling far from the cones. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void woedeBliksemEnVloer(GameTestHelper h) {
        opzet(h);
        ServerLevel level = h.getLevel();
        ServerPlayer p = GuhMockPlayer.of(h);
        RitmeArena.Sessie s = RitmeArena.proefSessie(level, p, RitmeNiveau.MEDIUM, ZAAD);
        try {
            long t = totVecht(level, s, p);
            int max = RitmeNiveau.MEDIUM.hp;
            s.drempel = RitmeFasen.DREMPELS.length;   // (the siphons are done)
            s.mika.hp = 2;
            ticks(level, s, p, t + 1, t + 1);
            h.assertTrue(s.fase == RitmeArena.Fase.WOEDE && s.woest, "enraged");
            h.assertTrue(s.mika.hp == 2 + (int) Math.round(max * RitmeFasen.WOEDE_HEAL), "healed once by 20 %: " + s.mika.hp);
            long eind = t + 1 + RitmeFasen.WOEDE_TICKS;
            ticks(level, s, p, t + 2, eind);
            h.assertTrue(s.fase == RitmeArena.Fase.VECHT, "the song goes on, enraged");
            // standing still (on the start, out of the cones' reach): the first lightning finds you
            BlockPos start = RitmeArena.start(0);
            h.assertTrue(GsTick.loper(p).tile.getX() == start.getX() && GsTick.loper(p).tile.getZ() == start.getZ(), "on the start");
            // (first lightning: it starts BLIKSEM_VOORAF ticks after the enrage, strikes BLIKSEM_VOORAF ticks later)
            ticks(level, s, p, eind + 1, eind + 2 * RitmeFasen.BLIKSEM_VOORAF - 1);
            h.assertTrue(s.bliksemGeraakt == 0 && !s.inslagen.isEmpty(), "a shadow grows first");
            ticks(level, s, p, eind + 2 * RitmeFasen.BLIKSEM_VOORAF, eind + 2 * RitmeFasen.BLIKSEM_VOORAF);
            h.assertTrue(s.bliksemGeraakt >= 1, "the lightning struck the tile you stood still on");
            ticks(level, s, p, eind + 2 * RitmeFasen.BLIKSEM_VOORAF + 1, eind + 8);
            h.assertTrue(!s.ingestort.isEmpty(), "the floor crumbles");
            for (BlockPos b : s.ingestort) {
                h.assertTrue(RitmeFasen.magInstorten(0, b), "only far from the cones: " + b.toShortString());
                h.assertTrue(!GsPad.staanbaar(level, b), "a hole you can't stand in: " + b.toShortString());
            }
        } finally {
            RitmeArena.proefEinde(p, s);
        }
        h.succeed();
    }

    /** Far away (out of every cone's reach): a lightning shadow grows on your own tile on every slam; one step dodges it. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void verwegBliksem(GameTestHelper h) {
        for (boolean stap : new boolean[] {false, true}) {
            opzet(h);
            ServerLevel level = h.getLevel();
            ServerPlayer p = GuhMockPlayer.of(h);
            RitmeArena.Sessie s = RitmeArena.proefSessie(level, p, RitmeNiveau.MOEILIJK, ZAAD);
            try {
                long t = totVecht(level, s, p);
                long slag = s.volgende;
                ticks(level, s, p, t + 1, slag);
                h.assertTrue(s.inslagen.size() == 1, "a shadow on the far player's tile");
                if (stap) {
                    BlockPos hier = GsTick.loper(p).tile;
                    GsTick.vervang(p, new GsActies.Loop(hier.offset(1, 0, 0)));
                }
                ticks(level, s, p, slag + 1, slag + RitmeNiveau.MOEILIJK.waarschuwing);
                h.assertTrue(s.bliksemGeraakt == (stap ? 0 : 1), stap ? "one step dodges it (walking, even on hard)" : "standing still: struck");
            } finally {
                RitmeArena.proefEinde(p, s);
            }
        }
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
            // a killing blow before the enrage starts the enrage instead
            s.drempel = RitmeFasen.DREMPELS.length;   // (the siphon phases are not what this test is about)
            s.mika.gsZetHp(0);
            s.mika.gsDood(p);
            h.assertTrue(!s.gewonnen && s.fase == RitmeArena.Fase.WOEDE && s.woest && s.mika.levend(), "no dying before the enrage");
            long t2 = GsTick.nu() + 100;
            ticks(level, s, p, t2, t2 + RitmeFasen.WOEDE_TICKS);
            h.assertTrue(s.fase == RitmeArena.Fase.VECHT, "the enrage is over");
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

    /**
     * Golf 3 afronding, the practice kit: in = level 70 + the set, XP gained in the arena is thrown away, and the own things come back
     * exactly; also after a "crash" (the saved backup read back into a fresh attachment, then the login hook).
     */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void oefensetHeenEnTerug(GameTestHelper h) {
        ServerPlayer p = GuhMockPlayer.of(h);
        nl.juiced.guhs.feature.guhscape.skill.GsSkills.zetXp(p, nl.juiced.guhs.feature.guhscape.skill.GsSkill.AANVALLEN, 5000);
        long kracht = nl.juiced.guhs.feature.guhscape.skill.GsSkills.xp(p, nl.juiced.guhs.feature.guhscape.skill.GsSkill.KRACHT);
        nl.juiced.guhs.feature.guhscape.inv.GsInventaris.leeg(p);
        net.minecraft.world.item.Item dolk = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.Identifier.parse("guhs:gs_brons_dolk")).orElseThrow();
        net.minecraft.world.item.Item helm = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.Identifier.parse("guhs:gs_brons_helm")).orElseThrow();
        net.minecraft.world.item.Item pijl = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.Identifier.parse("guhs:gs_brons_pijl")).orElseThrow();
        nl.juiced.guhs.feature.guhscape.inv.GsInventaris.zet(p, 3, new net.minecraft.world.item.ItemStack(dolk));
        nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtData d = nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtData.van(p);
        d.zet(nl.juiced.guhs.feature.guhscape.gevecht.GsVak.HOOFD, new net.minecraft.world.item.ItemStack(helm));
        d.zet(nl.juiced.guhs.feature.guhscape.gevecht.GsVak.MUNITIE, new net.minecraft.world.item.ItemStack(pijl, 140));
        d.gebedPunten = 5;
        // in
        RitmeOefenset.aan(p);
        h.assertTrue(RitmeOefenset.actief(p), "kit on");
        h.assertTrue(nl.juiced.guhs.feature.guhscape.skill.GsSkills.level(p, nl.juiced.guhs.feature.guhscape.skill.GsSkill.AANVALLEN) == RitmeOefenset.LEVEL, "Aanvallen 70");
        h.assertTrue(nl.juiced.guhs.feature.guhscape.skill.GsSkills.level(p, nl.juiced.guhs.feature.guhscape.skill.GsSkill.GEBED) == RitmeOefenset.LEVEL, "Gebed 70");
        h.assertTrue(!d.vak(nl.juiced.guhs.feature.guhscape.gevecht.GsVak.WAPEN).isEmpty(), "a weapon in the hand");
        h.assertTrue(d.vak(nl.juiced.guhs.feature.guhscape.gevecht.GsVak.MUNITIE).getCount() == 300, "300 steel arrows");
        h.assertTrue(nl.juiced.guhs.feature.guhscape.inv.GsInventaris.vrijeVakken(p) == 2, "a full bag but 2 slots");
        nl.juiced.guhs.feature.guhscape.skill.GsSkills.geefXp(p, nl.juiced.guhs.feature.guhscape.skill.GsSkill.KRACHT, 1000);
        // "crash": the saved backup read back into a fresh attachment, then the login hook
        net.minecraft.world.level.storage.TagValueOutput out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
                net.minecraft.util.ProblemReporter.DISCARDING, h.getLevel().registryAccess());
        RitmeOefenset.van(p).serialize(out);
        RitmeOefenset.Bewaard kopie = new RitmeOefenset.Bewaard();
        kopie.deserialize(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,
                h.getLevel().registryAccess(), out.buildResult()));
        p.setData(RitmeOefenset.BEWAARD, kopie);
        RitmeArena.naLogin(p);
        h.assertTrue(!RitmeOefenset.actief(p), "kit off after login");
        h.assertTrue(nl.juiced.guhs.feature.guhscape.skill.GsSkills.xp(p, nl.juiced.guhs.feature.guhscape.skill.GsSkill.AANVALLEN) == 5000, "own Aanvallen XP back");
        h.assertTrue(nl.juiced.guhs.feature.guhscape.skill.GsSkills.xp(p, nl.juiced.guhs.feature.guhscape.skill.GsSkill.KRACHT) == kracht, "no XP from the arena");
        h.assertTrue(nl.juiced.guhs.feature.guhscape.inv.GsInventaris.vak(p, 3).is(dolk), "own dagger back in slot 3");
        h.assertTrue(nl.juiced.guhs.feature.guhscape.inv.GsInventaris.vrijeVakken(p) == 27, "only the own things in the bag");
        h.assertTrue(d.vak(nl.juiced.guhs.feature.guhscape.gevecht.GsVak.HOOFD).is(helm), "own helmet back");
        h.assertTrue(d.vak(nl.juiced.guhs.feature.guhscape.gevecht.GsVak.MUNITIE).getCount() == 140, "own 140 arrows back");
        h.assertTrue(d.vak(nl.juiced.guhs.feature.guhscape.gevecht.GsVak.WAPEN).isEmpty(), "no practice weapon left");
        h.assertTrue(d.gebedPunten == 5, "own prayer points back");
        h.succeed();
    }
}
