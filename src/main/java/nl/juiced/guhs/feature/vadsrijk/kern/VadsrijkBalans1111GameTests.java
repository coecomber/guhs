package nl.juiced.guhs.feature.vadsrijk.kern;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import nl.juiced.guhs.feature.vadsrijk.grotkerker.GrotBaas;
import nl.juiced.guhs.feature.vadsrijk.grotkerker.GrotBazen;
import nl.juiced.guhs.feature.vadsrijk.grotkerker.GrotKerker;
import nl.juiced.guhs.feature.vadsrijk.kern.baas.VadsrijkBaas;
import nl.juiced.guhs.feature.vadsrijk.kern.klasse.Klasse;
import nl.juiced.guhs.feature.vadsrijk.kern.klasse.Klassen;
import nl.juiced.guhs.feature.vadsrijk.kern.klasse.Vaardigheid;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.MobBalans;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.klassen.Balans;
import nl.juiced.guhs.feature.vadsrijk.klassen.KlasseBalans;
import nl.juiced.guhs.feature.vadsrijk.klassen.magier.Vadsmagier;
import nl.juiced.guhs.feature.vadsrijk.npc.Beloningen;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken;
import nl.juiced.guhs.feature.vadsrijk.zone2.wezens.Z2WezensRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone3.wezens.Z3WezensRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6WezensRegistry;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * 1.11.1 balansronde (XP_BALANS_111.md): the xp curve's one-time conversion of saves ({@link XpCurve}), the main-quest xp per zone,
 * the creatures' HP of zones 3-7, the caves, the pause between two kills of one boss, the ults (45 s / 20 s), the cooldown cap of 35 %
 * and Drievuur. The brake: VadsrijkXpRem; boss xp: VadsrijkBalans1101; the bank: VadsrijkZonePoort. Run:
 * {@code runGameTestServer -Pgt=VadsrijkBalans1111}.
 */
public class VadsrijkBalans1111GameTests {
    private static final String BATCH = "vadsrijk_balans_1111";

    private static int oudLevel(long xp) {
        int l = 1;
        while (l < Levels.MAX && xp >= XpCurve.oudeStap(l, Levels.SCHAAL_KLASSE)) {
            xp -= XpCurve.oudeStap(l, Levels.SCHAAL_KLASSE);
            l++;
        }
        return l;
    }

    private static CompoundTag schrijf(GameTestHelper helper, SpelerData d) {
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        d.serialize(out);
        return out.buildResult();
    }

    private static SpelerData lees(GameTestHelper helper, CompoundTag t) {
        SpelerData d = new SpelerData();
        d.deserialize(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), t));
        return d;
    }

    /** A save as 1.11.0 wrote it: these totals, no xpcurve, no xp_oud. */
    private static CompoundTag oudeSave(GameTestHelper helper, long gxp, Map<String, Long> xp, int hoogste, Map<String, Long> bank) {
        SpelerData d = new SpelerData();
        d.generiekXp = gxp;
        d.xp.putAll(xp);
        CompoundTag poort = d.extra("zonepoort");
        poort.putInt("hoogste", hoogste);
        bank.forEach(poort::putLong);
        CompoundTag t = schrijf(helper, d);
        t.remove("xpcurve");
        return t;
    }

    /** Every level and bar position: the same level, the same share of the bar (within 1 xp), rising with the old total. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void curveZelfdeLevelEnBalk(GameTestHelper helper) {
        long vorige = -1;
        for (int l = 1; l < Levels.MAX; l++) {
            int stap = XpCurve.oudeStap(l, Levels.SCHAAL_KLASSE);
            helper.assertTrue(Levels.xpVoor(l) >= stap, "lv " + l + ": never cheaper than before");
            for (int deel : new int[] {0, 1, stap / 3, stap / 2, stap - 1}) {
                long oud = XpCurve.oudTotaal(l, Levels.SCHAAL_KLASSE) + deel, nieuw = XpCurve.nieuw(oud, false);
                helper.assertTrue(Levels.levelVan(nieuw) == l && oudLevel(oud) == l, "lv " + l + " + " + deel + ": level " + Levels.levelVan(nieuw));
                double f = Levels.restXp(nieuw) / (double) Levels.xpVoor(l), was = deel / (double) stap;
                helper.assertTrue(f <= was + 1e-9 && was - f <= 1.0 / Levels.xpVoor(l) + 1e-9, "lv " + l + ": bar " + was + " -> " + f);
                helper.assertTrue(nieuw >= vorige && XpCurve.nieuw(oud, true) == nieuw, "rising, and the generic level the same");
                vorige = nieuw;
            }
        }
        helper.assertTrue(XpCurve.nieuw(XpCurve.oudTotaal(Levels.MAX, 1), false) == Levels.totaalVoor(Levels.MAX), "lv 100 stays exactly 100");
        helper.assertTrue(XpCurve.nieuw(Long.MAX_VALUE / 4, false) == Levels.totaalVoor(Levels.MAX) && XpCurve.nieuw(0, false) == 0 && XpCurve.nieuw(137_724, true) == 137_724,
                "above the cap clamps, 0 stays 0, up to lv 40 nothing moves");
        helper.succeed();
    }

    /** The live saves of 2026-11-29 (owner lv 54, Luc lv 70, a lv-25 player) through the real save format; once, and only once. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void saveOmgerekend(GameTestHelper helper) {
        CompoundTag t = oudeSave(helper, 309_004, Map.of("knuffelridder", 22_477L, "pluisjager", 302_448L), 4,
                Map.of("g", 20_295L, "k_pluisjager", 20_295L, "k_knuffelridder", 9_913L));
        SpelerData d = lees(helper, t);
        helper.assertTrue(d.generiekXp == 318955 && d.xp("pluisjager") == 311504, "owner: " + d.generiekXp + " / " + d.xp("pluisjager"));
        helper.assertTrue(d.level() == 54 && d.level("pluisjager") == 54 && d.level("knuffelridder") == oudLevel(22_477), "the same levels: " + d.level());
        helper.assertTrue(d.xp("knuffelridder") == 22_477, "below lv 40 nothing moves");
        CompoundTag poort = d.extra("zonepoort"), oud = d.extra(XpCurve.OUD);
        // the bank: the same levels' worth above the cap of zone 4 (58)
        long pot = poort.getLongOr("g", 0);
        double was = niveaus(20_295, 58, true), nu = niveaus(pot, 58, false);
        helper.assertTrue(pot > 20_295 && Math.abs(was - nu) < 0.001, "the bank: " + was + " levels, now " + nu + " (" + pot + ")");
        helper.assertTrue(oud.getLongOr("gxp", 0) == 309_004 && oud.getLongOr("k_pluisjager", 0) == 302_448 && oud.getLongOr("bank_g", 0) == 20_295
                && oud.getLongOr("bank_k_knuffelridder", 0) == 9_913, "the old numbers are kept for a roll-back: " + oud);
        // a second and third load (a relog, a crash before the next save: the same file again)
        SpelerData d2 = lees(helper, schrijf(helper, d)), d3 = lees(helper, t);
        helper.assertTrue(d2.generiekXp == d.generiekXp && d2.xp.equals(d.xp) && d2.extra("zonepoort").equals(poort), "converted only once");
        helper.assertTrue(d3.generiekXp == d.generiekXp && d3.xp.equals(d.xp), "the same old file gives the same result");
        // an older jar wrote this save in between (it drops xpcurve): never a second time
        CompoundTag terug = schrijf(helper, d);
        terug.remove("xpcurve");
        helper.assertTrue(lees(helper, terug).generiekXp == d.generiekXp, "after an older jar: not converted twice");
        // Luc: zone 6 entered, the bank empty
        SpelerData luc = lees(helper, oudeSave(helper, 613_557, Map.of("knuffelridder", 60L, "vadsmagier", 613_009L), 6, Map.of("g", 0L, "k_vadsmagier", 0L)));
        helper.assertTrue(luc.level() == 70 && luc.level("vadsmagier") == 70 && luc.xp("vadsmagier") == 706394 && luc.extra("zonepoort").getLongOr("g", -1) == 0,
                "Luc: " + luc.generiekXp + " / " + luc.xp);
        // a player at the soft cap with a full bank (zone 5: cap 62, 3 levels)
        long bij62 = XpCurve.oudTotaal(62, 1), vol = XpCurve.oudTotaal(65, 1) - bij62;
        SpelerData cap = lees(helper, oudeSave(helper, bij62, Map.of("pluisjager", bij62), 5, Map.of("g", vol, "k_pluisjager", vol)));
        helper.assertTrue(cap.generiekXp == Levels.totaalVoorGeneriek(62) && cap.extra("zonepoort").getLongOr("g", 0) == Levels.totaalVoorGeneriek(65) - Levels.totaalVoorGeneriek(62),
                "at the cap with a full bank: exactly the cap and a full bank");
        // a new character: nothing to do, and nothing is kept
        SpelerData leeg = lees(helper, new CompoundTag());
        helper.assertTrue(leeg.generiekXp == 0 && leeg.extra.isEmpty(), "an empty save stays empty");
        helper.succeed();
    }

    private static double niveaus(long pot, int vanaf, boolean oud) {
        int l = vanaf;
        double n = 0;
        while (true) {
            int stap = oud ? XpCurve.oudeStap(l, 1) : Levels.xpVoorGeneriek(l);
            if (pot < stap) {
                return n + pot / (double) stap;
            }
            pot -= stap;
            n++;
            l++;
        }
    }

    /** Main-quest xp per zone: z2 0.75, z3 0.5, z4 1.10, z5 0.65, z6 0.5, z7 1.35; other quests x1. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void hoofdquestXp(GameTestHelper helper) {
        double[] v = {0, 1, 0.75, 0.5, 1.10, 0.65, 0.5, 1.35, 1.35};
        Set<Integer> gezien = new HashSet<>();
        for (Quest q : Quests.alle().values()) {
            int z = ZoneBoeken.zoneVan(q.id());
            double f = Beloningen.xpFactor(q);
            if (!q.hoofd()) {
                helper.assertTrue(f == 1, q.id() + ": not a main quest: x1, got " + f);
            } else if (z >= 1 && z <= 8) {
                gezien.add(z);
                helper.assertTrue(f == v[z], q.id() + " (zone " + z + "): x" + v[z] + ", got " + f);
            }
        }
        helper.assertTrue(gezien.size() >= 7, "every zone has main quests: " + gezien);
        helper.succeed();
    }

    private static <T extends VadsrijkMob> T mob(GameTestHelper helper, EntityType<T> type, int lv, boolean elite) {
        T m = type.create(helper.getLevel(), EntitySpawnReason.COMMAND);
        BlockPos p = helper.absolutePos(new BlockPos(1, 1, 1));
        m.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
        m.stelIn(lv, null, elite, Set.of());
        return m;
    }

    /** Zones 3-7: x(1 + 0.03 per level above 30) on creatures and elites; zones 1-2 and levels up to 30 untouched; the knob is live. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void wezensLeven(GameTestHelper helper) {
        KlasseBalans.standaardAlles();
        try {
            helper.assertTrue(MobBalans.hoog(30) == 1 && MobBalans.hoog(1) == 1 && Math.abs(MobBalans.hoog(45) - 1.45) < 1e-9 && Math.abs(MobBalans.hoog(66) - 2.08) < 1e-9, "the factor");
            VadsrijkMob z3 = mob(helper, Z3WezensRegistry.WORTELSCHIM.get(), 45, false), z3e = mob(helper, Z3WezensRegistry.WORTELSCHIM.get(), 45, true),
                    z3l = mob(helper, Z3WezensRegistry.WORTELSCHIM.get(), 30, false), z6 = mob(helper, Z6WezensRegistry.SPIEGELSLANG.get(), 66, false),
                    z2 = mob(helper, Z2WezensRegistry.VERSTEENDE_WACHT.get(), 35, false);
            double met45 = z3.maxVads(), met30 = z3l.maxVads(), met66 = z6.maxVads(), met35 = z2.maxVads(), met45e = z3e.maxVads();
            KlasseBalans.zet(KlasseBalans.MOBS, "leven_hoog", 0, false);
            for (VadsrijkMob m : new VadsrijkMob[] {z3, z3l, z6, z2}) {
                m.stelIn(m.mobLevel(), null, false, Set.of());
            }
            z3e.stelIn(45, null, true, Set.of());
            helper.assertTrue(Math.abs(met45 / z3.maxVads() - 1.45) < 1e-3 && Math.abs(met45e / z3e.maxVads() - 1.45) < 1e-3, "zone 3 lv 45: x1.45, also the elite");
            helper.assertTrue(Math.abs(met66 / z6.maxVads() - 2.08) < 1e-3 && met30 == z3l.maxVads(), "zone 6 lv 66: x2.08; lv 30: unchanged");
            helper.assertTrue(met35 == z2.maxVads(), "zone 2 (lv 35): unchanged");
            for (VadsrijkMob m : new VadsrijkMob[] {z3, z3e, z3l, z6, z2}) {
                m.discard();
            }
            helper.succeed();
        } finally {
            KlasseBalans.standaardAlles();
        }
    }

    /** Caves: x1.5 on pack creatures and elites (kept when saved), the cave bosses of zones 2 and 3 x2, zone 1 and 4+ not. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void grotten(GameTestHelper helper) {
        KlasseBalans.standaardAlles();
        ServerLevel sl = helper.getLevel();
        VadsrijkMob m = mob(helper, Z3WezensRegistry.WORTELSCHIM.get(), 45, true);
        double gewoon = m.maxVads();
        m.zetLevenExtra(GrotKerker.LEVEN_PAK);
        helper.assertTrue(Math.abs(m.maxVads() / gewoon - 1.5) < 1e-4 && m.vads() == m.maxVads(), "x1.5 and full: " + m.maxVads());
        m.krijgSchade(m.maxVads() * 0.25, null);
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, sl.registryAccess());
        m.saveWithoutId(out);
        VadsrijkMob k = Z3WezensRegistry.WORTELSCHIM.get().create(sl, EntitySpawnReason.LOAD);
        k.load(TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), out.buildResult()));
        helper.assertTrue(Math.abs(k.maxVads() - m.maxVads()) < 0.5 && Math.abs(k.vads() / k.maxVads() - 0.75) < 1e-3, "saved and loaded: " + k.vads() + " / " + k.maxVads());
        Object[][] bazen = {{GrotBazen.ZWAMGROT.get(), 14, 1.0}, {GrotBazen.KRISTALGROT.get(), 25, 2.0}, {GrotBazen.WORTELGROT.get(), 48, 2.0}, {GrotBazen.KORAALGROT.get(), 56, 5.0},
                {GrotBazen.ZOUTGROT.get(), 67, 5.0}};
        for (Object[] r : bazen) {
            @SuppressWarnings("unchecked")
            GrotBaas b = mob(helper, (EntityType<GrotBaas>) r[0], (int) r[1], false);
            int lv = (int) r[1];
            double basis = 40 * (1 + 0.3 * (lv - 1)) * 14 * MobBalans.baas(lv);
            helper.assertTrue(Math.abs(b.maxVads() / basis - (double) r[2]) < 1e-3, b.grot() + ": x" + r[2] + ", got x" + b.maxVads() / basis);
            b.schaal(2);
            helper.assertTrue(Math.abs(b.maxVads() / basis - (double) r[2] * 1.75) < 1e-3, b.grot() + ": two players +75 % on top");
            b.discard();
        }
        m.discard();
        k.discard();
        helper.succeed();
    }

    /** A later kill of the same boss within 10 minutes: no xp (kept on a relog), another boss or after the pause: xp. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void baasXpPauze(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        SpelerData d = Spelers.data(p);
        try {
            Spelers.zetLevel(p, 48);
            VadsrijkBaas b = mob(helper, GrotBazen.WORTELGROT.get(), 48, false), c = mob(helper, GrotBazen.KORAALGROT.get(), 56, false);
            helper.assertTrue(b.geefBaasXp(p, true) == b.baasXp(true), "the first kill pays");
            helper.assertTrue(b.geefBaasXp(p, false) == 0, "right after: no xp");
            helper.assertTrue(c.geefBaasXp(p, false) == c.baasXp(false), "another boss: xp");
            // a relog: the pause is in the save
            SpelerData na = lees(helper, schrijf(helper, d));
            helper.assertTrue(na.extra(VadsrijkBaas.XP_WACHT).getLongOr("grotbaas:wortelgrot", 0) > 0, "kept in the save");
            d.extra(VadsrijkBaas.XP_WACHT).putLong("grotbaas:wortelgrot", System.currentTimeMillis() - VadsrijkBaas.XP_WACHT_MS - 1000);
            helper.assertTrue(b.geefBaasXp(p, false) == b.baasXp(false) && b.geefBaasXp(p, false) == 0, "10 minutes later: xp again, and the pause starts over");
            helper.assertTrue(b.geefBaasXp(p, true) == b.baasXp(true), "a first kill always pays");
            b.discard();
            c.discard();
            helper.succeed();
        } finally {
            d.extra.remove(VadsrijkBaas.XP_WACHT);
            Spelers.zetLevel(p, 1);
        }
    }

    /** Ults: 45 s (Pluisjager, Vadsmagier) / 20 s (Knuffelridder) whatever the cooldown reduction, also after a relog; the cap is 35 %. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void ultEnCooldowns(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        SpelerData d = Spelers.data(p);
        UUID id = p.getUUID();
        java.util.function.Function<ServerPlayer, Stats> f = s -> s.getUUID().equals(id) ? Stats.van(Stat.COOLDOWNREDUCTIE, 80) : null;
        Spelers.EXTRA_STATS.add(f);
        try {
            helper.assertTrue(Spelers.stats(p).get(Stat.COOLDOWNREDUCTIE) == nl.juiced.guhs.feature.vadsrijk.kern.Balans.CDR_MAX
                    && nl.juiced.guhs.feature.vadsrijk.kern.Balans.CDR_MAX == 35, "the cap: " + Spelers.stats(p).get(Stat.COOLDOWNREDUCTIE));
            for (String kl : new String[] {Klassen.RIDDER, Klassen.JAGER, Klassen.MAGIER}) {
                Klasse k = Klassen.van(kl);
                d.klasse = kl;
                for (Vaardigheid v : k.vaardigheden()) {
                    int cd = Vaardigheden.cooldown(p, v);
                    if (v.ult()) {
                        helper.assertTrue(cd == (kl.equals(Klassen.RIDDER) ? 400 : 900), kl + " ult: " + cd);
                        d.klaarOp.clear();
                        d.extra("ult_klaar").putLong(v.id(), System.currentTimeMillis() + 15_000);   // (a relog: klaarOp is not saved)
                        long rest = Vaardigheden.rest(p, v);
                        helper.assertTrue(rest > 280 && rest <= 300, kl + " ult after a relog: " + rest);
                        Vaardigheden.wisCooldowns(p);
                        helper.assertTrue(Vaardigheden.rest(p, v) == 0, "cooldowns away");
                    } else {
                        helper.assertTrue(Math.abs(cd - v.cooldownTicks() * 0.65) <= 1, kl + " " + v.id() + ": -35 %: " + cd + " of " + v.cooldownTicks());
                    }
                }
            }
            helper.succeed();
        } finally {
            Spelers.EXTRA_STATS.remove(f);
            d.klasse = Klassen.RIDDER;
            Vaardigheden.wisCooldowns(p);
        }
    }

    /** Drievuur: the first ball on a target in full, the 2nd and 3rd 35 %; another target again in full; a plain Vuurbal always full. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void drievuur(GameTestHelper helper) {
        VadsrijkMob a = mob(helper, Z3WezensRegistry.WORTELSCHIM.get(), 45, false), b = mob(helper, Z3WezensRegistry.WORTELSCHIM.get(), 45, false);
        Set<UUID> worp = new HashSet<>();
        helper.assertTrue(Vadsmagier.drievuurDeel(worp, a) == 1 && Vadsmagier.drievuurDeel(worp, a) == 0.35 && Vadsmagier.drievuurDeel(worp, a) == 0.35, "100 / 35 / 35");
        helper.assertTrue(Vadsmagier.drievuurDeel(worp, b) == 1 && Vadsmagier.drievuurDeel(new HashSet<>(), a) == 1 && Vadsmagier.drievuurDeel(null, a) == 1,
                "another target, the next cast and a plain Vuurbal: in full");
        double enkel = Balans.DRIEVUUR * (1 + 2 * Balans.DRIEVUUR_ZELFDE);
        helper.assertTrue(enkel > 1.6 && enkel < 1.83, "one target: less than Reuzenbal with its puddle (1.83), was 1.95: " + enkel);
        a.discard();
        b.discard();
        helper.succeed();
    }
}
