package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPlekken.Groep;
import nl.juiced.guhs.feature.vadsrijk.ambacht.PlekWereld.Spot;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.zone7.wereld.Z7WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Z7-ambacht "T7 in Vadswatt": the zone-7 gathering groups and T7 materials ({@link Zone7Haken}), the open tier + cap that follow the
 * zone gate (live, zone 7 closed: exactly 1.10.4's T6 rules), the T7 recipes made only at the Vadswatt teachers, the zone-7 craft
 * steps and the Raderkern. Run: {@code runGameTestServer -Pgt=VadsrijkAmbachtT7}.
 */
public class VadsrijkAmbachtT7GameTests {
    private static final String BATCH = "vadsrijk_ambacht_t7";

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        Questlog.wisAlles(p);
        AmbachtData.reset(p);
        p.getInventory().clearContent();
        return p;
    }

    private static Spot spot(GameTestHelper helper, Groep g, int n) {
        Spot s = new Spot(g.id() + "_t" + n, g, List.of(helper.absolutePos(new BlockPos(1 + n, 2, 2))), List.of());
        Grondstoffen.get(helper.getLevel().getServer()).wis(s.id());
        return s;
    }

    /** Back to whatever the server's zone gate says. */
    private static void herstel() {
        AmbachtXp.zones(ZonePoort.open());
    }

    /** Zone 7 closed (live): every tier rule is 1.10.4's (T6 runs to cap 60); open: T7 from 56 and cap 80 (1.11). */
    @GuhTest(template = "empty", batch = BATCH)
    public static void tierVolgtDeZonepoort(GameTestHelper helper) {
        try {
            AmbachtXp.zones(6);
            helper.assertTrue(AmbachtXp.OPEN_TIER == 6 && AmbachtXp.CAP == 60, "closed: T6 + cap 60");
            helper.assertTrue(AmbachtXp.tierVoor(60) == 6 && AmbachtXp.tierVoor(56) == 6 && AmbachtXp.tierTop(6) == 60, "closed: T6 runs to 60 (live today)");
            helper.assertTrue(AmbachtXp.verzamel(6, 60) == AmbachtXp.VERZAMEL[6] && AmbachtXp.levelVan(Long.MAX_VALUE / 4) == 60, "closed: full xp on T6, capped at 60");
            AmbachtXp.zones(7);
            helper.assertTrue(AmbachtXp.OPEN_TIER == 7 && AmbachtXp.CAP == 80 && Zone7Haken.CAP == 80, "open: T7 + cap 80");
            helper.assertTrue(AmbachtXp.MAX_TIER == 7 && AmbachtXp.TIER_MIN[7] == 56 && AmbachtXp.tierVoor(56) == 7 && AmbachtXp.tierVoor(55) == 6,
                    "T7 from 56");
            helper.assertTrue(AmbachtXp.tierTop(6) == 55 && AmbachtXp.tierTop(7) == 80 && AmbachtXp.levelVan(Long.MAX_VALUE / 4) == 80, "open: bands");
            helper.assertTrue(AmbachtXp.VERZAMEL[7] > AmbachtXp.VERZAMEL[6], "T7 gives more xp a harvest");
        } finally {
            herstel();
        }
        helper.succeed();
    }

    /** Every zone-7 group sits at a real zone-7 POI, every kind has T7 materials, the honeys and the core exist. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void groepenT7(GameTestHelper helper) {
        helper.assertTrue(AmbachtPlekken.zones().containsAll(List.of(1, 2, 3, 4, 5, 6, 7, PiepHaken.ZONE)), "the book pages: zones 1-7 and Het Piep Paradijs (99): " + AmbachtPlekken.zones());
        int erts = 0, hout = 0, kruid = 0, vis = 0, korf = 0;
        for (Zone7Haken.Plek z : Zone7Haken.PLEKKEN) {
            Groep g = AmbachtPlekken.groep(z.id());
            helper.assertTrue(g != null && g.zone() == 7 && g.tier() == 7 && g.soort() == z.soort() && g.poi().equals(z.poi()), z.id() + " registered");
            BlockPos a = g.anker();
            helper.assertTrue(a != null && a.equals(Z7WereldPlekken.plek(z.poi())) && Z7WereldPlekken.inTegels(a.getX(), a.getZ()), z.id() + ": POI in zone 7");
            helper.assertTrue(g.leegMin() == AmbachtPlekken.LEEG_MIN && g.leegMax() == AmbachtPlekken.LEEG_MAX, z.id() + ": the normal respawn");
            helper.assertTrue(!Materialen.van(g.soort(), 7).isEmpty(), z.id() + ": T7 materials of its kind");
            switch (g.soort()) {
                case ERTS -> erts++;
                case HOUT -> hout++;
                case KRUID -> kruid++;
                case VIS -> vis++;
                default -> {
                }
            }
        }
        for (Map.Entry<String, String[]> e : Zone7Haken.KORVEN.entrySet()) {
            Groep k = AmbachtPlekken.groep(e.getKey());
            if (k != null && k.zone() == 7 && k.soort() == NodeSoort.KORF && k.honing().equals(e.getValue()[1]) && k.anker() != null) {
                korf++;
            }
        }
        helper.assertTrue(erts >= 3 && hout >= 3 && kruid >= 3 && vis >= 3 && korf == 2, "ore/wood/herbs/fish/hives: " + erts + hout + kruid + vis + korf);
        for (String m : Zone7Haken.MATERIALEN) {
            Materialen.Materiaal x = Materialen.ALLE.get(m);
            helper.assertTrue(x != null && x.tier() == 7 && Materialen.ITEM.get(m) != null, m + ": a T7 material");
        }
        for (String h : Zone7Haken.HONING) {
            helper.assertTrue(Materialen.ALLE.get(h).tier() == 7 && AmbachtPlekken.honingSoorten().contains(h), h + ": a T7 honey, listed");
        }
        helper.assertTrue(Materialen.KERNEN.get(6).equals(Zone7Haken.KERN) && Materialen.KERN.containsKey(Zone7Haken.KERN), "the Raderkern is core 7");
        BlockPos c = Z7WereldPlekken.plek("centrale_plein");
        helper.assertTrue(AmbachtRegistry.kernVoor(68, c.getX(), 64, c.getZ()).equals(Zone7Haken.KERN), "zone-7 bosses drop the Raderkern");
        helper.assertTrue(AmbachtRegistry.kernVoor(65, 3760, 71, -850).equals(Zone6Haken.KERN), "zone 6 keeps the Sterrenkern");
        helper.assertTrue(Zone7Haken.zone7Baas("vr_z7_baas_stoomwals") && Zone7Haken.zone7Baas("vr_z7raid_omroep") && !Zone7Haken.zone7Baas("vr_z6_baas_zoutkolos"),
                "zone-7 bosses by type (the raid pocket too)");
        helper.assertTrue(Grondstoffen.staat(NodeSoort.ERTS, 7, true).getValue(GrondstofBlok.TIER) == 7, "tier 7 block state");
        helper.succeed();
    }

    /** At a group's own level (1.11) a player gathers T7 ore, wood, herbs and fish; a level below not; the roof hive gives dakhoning. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void materialenTeHalen(GameTestHelper helper) {
        try {
            AmbachtXp.zones(7);
            materialen(helper);
        } finally {
            herstel();
        }
        helper.succeed();
    }

    private static void materialen(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = speler(helper);
        int n = 0;
        for (String id : List.of("z7_mijn_kopermijn", "z7_hout_wortelhoeve", "z7_pluk_hoogkas", "z7_vis_binnenhaven")) {
            Groep g = AmbachtPlekken.groep(id);
            Ambacht a = g.ambacht();
            Spot s = spot(helper, g, n++);
            AmbachtData.zetLevel(p, a, g.level() - 1);
            helper.assertTrue(Verzamelen.doeOogst(p, sl, s, 1).equals("vadsrijk.ambacht.oogst.te_laag"), id + ": needs " + g.level());
            AmbachtData.zetLevel(p, a, g.level());
            Verzamelen.LAATSTE.remove(p.getUUID());
            int voor = MateriaalTas.tel(p, x -> Materialen.van(x) != null && Materialen.van(x).tier() == 7 && Materialen.van(x).soort() == g.soort());
            String m = Verzamelen.doeOogst(p, sl, s, 2);
            int na = MateriaalTas.tel(p, x -> Materialen.van(x) != null && Materialen.van(x).tier() == 7 && Materialen.van(x).soort() == g.soort());
            helper.assertTrue(m.isEmpty() && na > voor, id + ": a T7 material (" + m + ", " + voor + " -> " + na + ")");
        }
        Groep kg = AmbachtPlekken.groep("z7_korf_daktuinen");
        Spot k = spot(helper, kg, n);
        AmbachtData.zetLevel(p, Ambacht.VERZAMELEN, kg.level());
        helper.assertTrue(Verzamelen.doeOogst(p, sl, k, 1).isEmpty() && Imkeren.eigen(p, k), "hive placed on the roof garden");
        Imkeren.vul(p, k);
        Verzamelen.doeOogst(p, sl, k, 2);
        helper.assertTrue(MateriaalTas.tel(p, x -> Materialen.van(x) != null && Materialen.van(x).id().equals("dakhoning")) == Imkeren.MAX_RATEN,
                "dakhoning harvested");
    }

    /** T7 recipes: jewellery, Meesterwerk, Koken; made only at the Vadswatt teachers (who make T1-T6 too); zone 6 stays at T6. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void receptenT7(GameTestHelper helper) {
        for (String s : Recepten.SIERADEN) {
            Recepten.Recept r = Recepten.van(s + "_t7"), mw = Recepten.van("meester_" + s + "_t7");
            helper.assertTrue(r != null && r.tier() == 7 && r.level() >= 56 && r.in().get(0).opties().contains("vadskoper"), s + " T7");
            helper.assertTrue(mw != null && mw.level() == Recepten.MEESTER_LEVEL[7] && mw.in().stream().anyMatch(i -> i.opties().contains("raderkern")),
                    s + " T7 Meesterwerk");
        }
        long koken = Recepten.van(Ambacht.KOKEN).stream().filter(r -> r.tier() == 7).count();
        helper.assertTrue(koken >= 4, "a T7 Koken row: " + koken);
        Recepten.Recept ring = Recepten.van("ring_t7"), t6 = Recepten.van("ring_t6");
        helper.assertTrue(Werkplaats.magHier("z7_leermeester_smeden", ring) && Werkplaats.magHier("z7_leermeester_koken", Recepten.van("dakmuntsoep"))
                && Werkplaats.magHier("z7_leermeester_smeden", t6) && Werkplaats.magHier(null, ring), "T7 (and T6) at the Vadswatt teachers");
        helper.assertTrue(!Werkplaats.magHier("z6_leermeester_smeden", ring) && !Werkplaats.magHier("z5_leermeester_smeden", ring)
                && !Werkplaats.magHier("amb_smid_z1", ring), "T7 nowhere else");
        helper.assertTrue(Werkplaats.magHier("z6_leermeester_smeden", t6), "Saffraanpoort keeps T6");
        helper.assertTrue(Werkplaats.nietHier(7).equals("vadsrijk.ambacht.werk.vadswatt") && Werkplaats.nietHier(6).equals("vadsrijk.ambacht.werk.zijdeland"),
                "the 'only in Vadswatt' line");
        // the teachers' talk options: exactly one each (verhaal's Z7VerhaalRegistry hooks them; ambacht no longer does, no doubles)
        for (String npc : List.of("z7_leermeester_smeden", "z7_leermeester_naaien", "z7_leermeester_koken", "z7_leermeester_brouwen", "z7_leermeester_imkeren")) {
            helper.assertTrue(QuestMotor.EXTRA.getOrDefault(npc, List.of()).size() == 1, npc + ": one workshop/book option");
        }
        ServerPlayer p = speler(helper);
        AmbachtData.zetLevel(p, Ambacht.SMEDEN, 56);
        AmbachtData.zetLevel(p, Ambacht.KOKEN, 56);
        MateriaalTas.geef(p, Materialen.stack("vadskoper", 1, 10));
        MateriaalTas.geef(p, Materialen.stack("stoomeikhout", 1, 4));
        MateriaalTas.geef(p, Materialen.stack("dakmunt", 1, 6));
        MateriaalTas.geef(p, Materialen.stack("koperbaars", 1, 2));
        String m = Werkplaats.maak(p, "ring_t7", List.of(Stat.KRITIEK, Stat.VADS), null, null, 2, 1);
        helper.assertTrue(m.equals("vadsrijk.ambacht.werk.klaar") || m.equals("vadsrijk.ambacht.werk.vadsig"), "T7 ring made: " + m);
        m = Werkplaats.maak(p, "dakmuntsoep", List.of(), null, null, 2, 1);
        helper.assertTrue(m.equals("vadsrijk.ambacht.werk.klaar") || m.equals("vadsrijk.ambacht.werk.vadsig"), "dakmuntsoep made: " + m);
        helper.succeed();
    }

    /** The zone-7 craft steps: Kopermijn copper + grease resin (kept), the gear coupling forged at the Vadswatt smith, handed in. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void zone7Stappen(GameTestHelper helper) {
        Quest a = Quests.van("z7_hq02a_vadskoper"), b = Quests.van("z7_hq02b_raderkoppeling");
        helper.assertTrue(a != null && b != null && a.hoofd() && b.hoofd(), "the zone-7 steps exist (main line)");
        helper.assertTrue(a.na().equals(List.of("z7_hq02_stille_bevel")) && b.na().equals(List.of("z7_hq02a_vadskoper")), "after Het Stille Bevel");
        Quest hq03 = Quests.van("z7_hq03_raderstation");
        helper.assertTrue(hq03 == null || hq03.na().equals(List.of("z7_hq02b_raderkoppeling")), "Het Raderstation waits for the coupling");
        for (Quest.Doel d : a.doelen()) {
            Materialen.Materiaal m = Materialen.van(new ItemStack(Questlog.item(d.doel())));
            helper.assertTrue(m != null && m.tier() == 7 && Questlog.HOUD.equals(d.bron()), d.doel() + ": a T7 material, kept");
            helper.assertTrue(AmbachtPlekken.GROEPEN.stream().anyMatch(g -> g.zone() == 7 && g.soort() == m.soort() && g.tier() == 7), m.id() + ": gathered in zone 7");
            helper.assertTrue(d.plek().startsWith("poi:amb_z7_"), d.doel() + ": the tracker points into zone 7: " + d.plek());
        }
        Recepten.Recept koppeling = Recepten.van("raderkoppeling");
        helper.assertTrue(koppeling.tier() == 7 && koppeling.level() == 48 && koppeling.ambacht() == Ambacht.SMEDEN, "the coupling: Smeden 48 (1.11), T7");
        helper.assertTrue(Werkplaats.magHier("z7_leermeester_smeden", koppeling) && !Werkplaats.magHier("z6_leermeester_smeden", koppeling), "made in Vadswatt");
        helper.assertTrue(b.doelen().get(0).plek().equals("npc:z7_leermeester_smeden"), "the tracker points at the Vadswatt smith teacher");
        ServerPlayer p = speler(helper);
        try {
            CompoundTag klaar = new CompoundTag();
            klaar.putInt("s", Questlog.KLAAR);
            for (String na : a.na()) {   // (the main quest itself is the verhaal slice's: just its "done" state)
                if (!(Questlog.data(p).get("q") instanceof CompoundTag)) {
                    Questlog.data(p).put("q", new CompoundTag());
                }
                ((CompoundTag) Questlog.data(p).get("q")).put(na, klaar.copy());
            }
            Questlog.neemAan(p, a);
            MateriaalTas.geef(p, Materialen.stack("vadskoper", 0, 3));
            MateriaalTas.geef(p, Materialen.stack("smeerhars", 0, 2));
            helper.assertTrue(Questlog.allesKlaar(p, a), "gathered");
            Questlog.voltooi(p, a);
            QuestMotor.doeActie(p, a.actieKlaar(), null);
            helper.assertTrue(Questlog.actief(p, b.id()), "the making step starts");
            AmbachtData.zetLevel(p, Ambacht.SMEDEN, 56);
            String m = Werkplaats.maak(p, "raderkoppeling", List.of(), null, null, 0, 1);
            helper.assertTrue(m.equals("vadsrijk.ambacht.werk.klaar") || m.equals("vadsrijk.ambacht.werk.vadsig"), "the coupling made: " + m);
            helper.assertTrue(Questlog.allesKlaar(p, b), "the step asks for nothing more");
        } finally {
            Questlog.wisAlles(p);
            AmbachtData.reset(p);
        }
        helper.succeed();
    }

    /** Zone 7 is not spoiled: T7 orders and spots only while zone 7 is open AND for players who have been there. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void zone7NietVerklapt(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            AmbachtData.zetLevel(p, Ambacht.VERZAMELEN, 58);
            AmbachtXp.zones(6);
            ZonePoort.zetHoogste(p, 7);
            helper.assertTrue(Bestelbord.mogelijk(p).stream().noneMatch(b -> Bestelbord.tier(b) >= 7), "zone 7 closed: no T7 orders at all");
            AmbachtXp.zones(7);
            ZonePoort.zetHoogste(p, 6);
            helper.assertTrue(Bestelbord.mogelijk(p).stream().noneMatch(b -> Bestelbord.tier(b) >= 7), "no T7 orders before zone 7");
            helper.assertTrue(!AmbachtNpcs.zoneBekend(p, 7) && AmbachtNpcs.zoneBekend(p, 6), "zone-7 spots not pointed out");
            ZonePoort.zetHoogste(p, 7);
            helper.assertTrue(Bestelbord.mogelijk(p).stream().anyMatch(b -> Bestelbord.tier(b) == 7), "T7 orders once you were there");
            helper.assertTrue(AmbachtNpcs.zoneBekend(p, 7), "and the spots");
            helper.assertTrue(Bestelbord.tier(Bestelbord.POOL.get("verzamel_verzamelen_6")) == 6 && Bestelbord.tier(Bestelbord.POOL.get("verzamel_verzamelen_7")) == 7,
                    "gather orders name their tier");
        } finally {
            ZonePoort.zetHoogste(p, 1);
            herstel();
        }
        helper.succeed();
    }
}
