package nl.juiced.guhs.feature.vadsrijk.zone8;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.bazenboek.Bazenboek;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidPlan;
import nl.juiced.guhs.feature.vadsrijk.indeling.Barrieres;
import nl.juiced.guhs.feature.vadsrijk.indeling.Continent;
import nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.kern.Gebieden;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools;
import nl.juiced.guhs.feature.vadsrijk.niemandsland.NlPlekken;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.npc.Reiskaart;
import nl.juiced.guhs.feature.vadsrijk.npc.ReiskaartIndeling;
import nl.juiced.guhs.feature.vadsrijk.party.Wachtrijen;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Vahoegje;
import nl.juiced.guhs.feature.vadsrijk.stadsleven.Steden;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.NiemandslandBoek;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken;
import nl.juiced.guhs.feature.vadsrijk.zone8.raid.Z8RaidPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.feature.vadsrijk.zone8.verhaal.Z8Reizen;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortConfig;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * z8-contract: the tables every zone needs ({@link #zonetabellen}: they failed silently for a new zone), the free continent
 * ({@link #vrijContinent}), zone 8 shut as long as the server has not opened it, and no spoiler in any text before the reveal.
 * Run: {@code runGameTestServer -Pgt=Z8Contract}. Some checks need a slice that is not there yet ({@link #WACHT}): whoever delivers it
 * takes its name off that list.
 */
public class Z8ContractGameTests {
    private static final String B = "z8_contract";

    /** Nothing of zone 8 is still to come. */
    private static final java.util.Set<String> WACHT = java.util.Set.of();

    private static void poort(int open) {
        ZonePoortConfig.TEST = open;
        ZonePoortConfig.TEST_BOEK = 0;
        ZonePoort.TEST_STRENG = true;
        Voltooiing.ververs();
    }

    private static void herstel() {
        ZonePoortConfig.TEST = null;
        ZonePoortConfig.TEST_BOEK = null;
        ZonePoort.TEST_STRENG = false;
        Voltooiing.ververs();
    }

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        Questlog.wisAlles(p);
        return p;
    }

    private static void klaar(ServerPlayer p, String quest) {
        CompoundTag k = new CompoundTag();
        k.putInt("s", Questlog.KLAAR);
        CompoundTag q = Questlog.data(p).getCompoundOrEmpty("q").copy();
        q.put(quest, k);
        Questlog.data(p).put("q", q);
    }

    /** Every zone 1..MAX_ZONE is in every table (a missing row failed silently: full tables or a red test). */
    @GuhTest(template = "empty", batch = B)
    public static void zonetabellen(GameTestHelper helper) {
        Language taal = Language.getInstance();
        ServerPlayer p = speler(helper);
        List<String> fout = new ArrayList<>();
        try {
            poort(ZonePoort.MAX_ZONE);
            for (int n = 1; n <= ZonePoort.MAX_ZONE; n++) {
                int zone = n;
                VadsrijkZones.Zone zo = VadsrijkZones.Zone.valueOf("Z" + n);
                BlockPos hub = nl.juiced.guhs.feature.vadsrijk.wereld.Terugkeer.hubVan(n);
                ReiskaartIndeling.Plek plek = ReiskaartIndeling.PLEKKEN.stream().filter(x -> x.zone() == zone).findFirst().orElse(null);
                eis(fout, n + ": id", ZonePoort.zoneId(zo.id) == n);
                eis(fout, n + ": top", n < 6 || ZonePoort.zoneTop(n) >= 70 && ZonePoort.zoneTop(n) >= ZonePoort.zoneTop(n - 1));
                eis(fout, n + ": hub in the zone: " + hub, hub != null && ZonePoort.zoneOp(hub.getX() + 0.5, hub.getY(), hub.getZ() + 0.5) == n);
                eis(fout, n + ": travel map spot", plek != null && ZonePoort.plekZone(plek.id()) == n && Reiskaart.PLEKKEN.contains(plek.id()));
                eis(fout, n + ": travel map text", plek != null && taal.has("vadsrijk.npc.reiskaart.plek." + plek.id()));
                eis(fout, n + ": gate texts", taal.has("vadsrijk.zonepoort.zone." + n) && taal.has("vadsrijk.zonepoort.lijn." + n)
                        && (n == 1 || taal.has("vadsrijk.zonepoort.reis." + plek.id())));
                eis(fout, n + ": free area", Barrieres.VRIJ.stream().anyMatch(v -> v.zone().equals(zo.id)));
                eis(fout, n + ": continent", hub != null && Continent.op(hub.getX(), hub.getY(), hub.getZ()) == (n >= ZonePoort.CONTINENT));
                eis(fout, n + ": the hub is free ground", hub != null && Barrieres.vrij(hub.getX() + 0.5, hub.getY(), hub.getZ() + 0.5));
                eis(fout, n + ": loot pool number", n <= ZonePools.ZONES && ZonePools.voorZone(n, null).size() >= 10);
                eis(fout, n + ": craft page", !AMBACHT(n) || taal.has("vadsrijk.ambacht.boek.cat.plekken." + n));
                eis(fout, n + ": map labels shown", n == 0 || Reiskaart.namen(hoogste(p, n)).stream().anyMatch(x -> x.zone() == zone)
                        || ReiskaartIndeling.NAMEN.stream().noneMatch(x -> x.zone() == zone));
                eis(fout, n + ": music in the zone", hub != null && (GeluidPlan.streekOp(hub.getX(), hub.getY(), hub.getZ()) != null
                        || Gebieden.op(hub.getX(), hub.getY(), hub.getZ()) != null && Gebieden.op(hub.getX(), hub.getY(), hub.getZ()).stad()));
                eis(fout, n + ": town gossip pool", Steden.ALLE.values().stream().anyMatch(s -> s.zone() == zone) || n >= 8);   // (leven)
                if (af(n, "boek")) {
                    eis(fout, n + ": book page", Voltooiing.zone("zone" + n) != null && taal.has("vadsrijk.voltooiing.zone.zone" + n));
                }
                if (af(n, "ftb")) {
                    eis(fout, n + ": FTB", nl.juiced.guhs.feature.vadsrijk.ftb.VrFtb.ZONES >= n);
                }
                if (af(n, "loot")) {
                    eis(fout, n + ": own loot pool", ZonePools.ids(n).size() >= 10);
                }
                if (af(n, "biomen")) {
                    eis(fout, n + ": biome", hub != null && !nl.juiced.guhs.feature.vadsrijk.biomen.VadsrijkBiomen.id(hub.getX(), hub.getY(), hub.getZ()).startsWith("vl_"));
                }
                if (n != 9 && af(n, "quests")) {   // (zone 9 has no main line)
                    eis(fout, n + ": main quests", Quests.alle().values().stream().anyMatch(q -> q.hoofd() && ZoneBoeken.zoneVan(q.id()) == zone));
                }
                if (af(n, "bazen")) {
                    eis(fout, n + ": boss book", Bazenboek.alle().stream().anyMatch(b -> b.zone == zone));
                }
            }
            for (String r : Wachtrijen.RAIDS) {
                if (r.equals("zone11")) {
                    continue;   // z11: the last raid is not one of Vahoegje's growth steps (BOUWPLAN11 7: he grows in hq17/hq18)
                }
                eis(fout, r + ": grows Vahoegje", Vahoegje.RAIDS.stream().anyMatch(x -> x.sleutel().equals(r + "raid")));
            }
            eis(fout, "raid queue by place", "z8".equals(Wachtrijen.welk(op(p, 5190, 68, -248), "")) && "z7".equals(Wachtrijen.welk(op(p, 3840, 64, -1866), ""))
                    && "z6".equals(Wachtrijen.welk(op(p, 3762, 70, -800), "")) && "z8".equals(Wachtrijen.welk(op(p, Z8RaidPlekken.X, Z8RaidPlekken.Y, Z8RaidPlekken.Z), "")));
            eis(fout, "the raid pocket is continent, hidden, outside the sea", Continent.op(Z8RaidPlekken.X, 100, Z8RaidPlekken.Z) && !Barrieres.inZeegebied(Z8RaidPlekken.X, Z8RaidPlekken.Z));
            eis(fout, "the quest xp of zone 8", nl.juiced.guhs.feature.vadsrijk.npc.Beloningen.HOOFD_XP_ZONE8 == 1.35 && ZonePoort.zoneTop(8) == 82);
        } finally {
            herstel();
            Spelers.data(p).extra.remove("zonepoort");
        }
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    /** Does zone n have this already? (zones 8, 9, 10 and 11 each have their own list of what is still to come) */
    private static boolean af(int n, String wat) {
        return n < 8 || !(switch (n) {
            case 8 -> WACHT;
            case 9 -> nl.juiced.guhs.feature.vadsrijk.zone9.Z9ContractGameTests.WACHT;
            case 10 -> nl.juiced.guhs.feature.vadsrijk.zone10.Z10ContractGameTests.WACHT;   // z10
            default -> nl.juiced.guhs.feature.vadsrijk.zone11.Z11ContractGameTests.WACHT;   // z11 (the last zone)
        }).contains(wat);
    }

    private static boolean AMBACHT(int n) {
        return nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPlekken.zones().contains(n) || n >= 8;
    }

    private static ServerPlayer hoogste(ServerPlayer p, int n) {
        ZonePoort.zetHoogste(p, n);
        return p;
    }

    private static ServerPlayer op(ServerPlayer p, double x, double y, double z) {
        p.snapTo(x + 0.5, y, z + 0.5);
        return p;
    }

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    /** The zone readers are ready for two digits (zone 10), and zone 1's own "z10_".."z20_" quests stay zone 1. */
    @GuhTest(template = "empty", batch = B)
    public static void tweeCijfers(GameTestHelper helper) {
        helper.assertTrue(ZonePoort.zoneId("z10") == 10 && ZonePoort.zoneId("z1_zw") == 1 && ZonePoort.zoneId("z8") == 8 && ZonePoort.zoneId("kamp") == 0
                && ZonePoort.zoneId("proeftuin") == 0, "zone ids");
        helper.assertTrue(ZoneBoeken.zoneVan("zone10_hq01_x") == 10 && ZoneBoeken.zoneVan("z17_koning") == 1 && ZoneBoeken.zoneVan("z8_hq01_inschrijving") == 8
                && ZoneBoeken.zoneVan("z8_nl_schild1") == 8 && ZoneBoeken.zoneVan("z9_a") == 9 && ZoneBoeken.zoneVan("zone_x") == 1, "quest ids");
        helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.voltooiing.KampvuurReizen.zoneNr(new Voltooiing.ZoneBoek("zone10", "a", "", 0, List::of)) == 10
                && nl.juiced.guhs.feature.vadsrijk.voltooiing.KampvuurReizen.zoneNr(new Voltooiing.ZoneBoek("zone8_niemandsland", "a", "", 0, List::of)) == 0, "book pages");
        helper.assertTrue(GrauweNevel.vanaf("z8_zuidkust") == 8 && GrauweNevel.vanaf("gang_tunnel_z") == 8 && GrauweNevel.vanaf("z6_zuidkust") == 0
                && GrauweNevel.vanaf("z7_vak") == 0 && GrauweNevel.vanaf("weg_saffraan_a") == 0 && GrauweNevel.vanaf("zone") == 0, "parts of the playable land");
        helper.succeed();
    }

    /** A level-60 player who only finished Hoogvads: every first quest of every continent zone is offered, he is never sent away. */
    @GuhTest(template = "empty", batch = B)
    public static void vrijContinent(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        ServerLevel sl = helper.getLevel();
        List<String> fout = new ArrayList<>();
        try {
            poort(ZonePoort.MAX_ZONE);
            Spelers.zetLevel(p, 60);
            klaar(p, Z8Ids.NA);
            ZonePoort.zetHoogste(p, 6);   // (he set foot on it)
            int n = 0;
            for (Quest q : Quests.alle().values()) {
                int z = ZoneBoeken.zoneVan(q.id());
                if (z < ZonePoort.CONTINENT || ZoneBoeken.paradijs(q.id()) || q.klasse() != null || !q.na().stream().allMatch(Z8Ids.NA::equals)) {
                    continue;
                }
                n++;
                eis(fout, q.id() + " (lv " + q.lv() + ")", Questlog.beschikbaar(p, q));
                eis(fout, q.id() + " asks a level", q.doelen().stream().noneMatch(d -> d.type() == Quest.Doel.Type.LEVEL));
            }
            helper.assertTrue(n >= 5, "quests checked: " + n);
            for (int z = ZonePoort.CONTINENT; z <= ZonePoort.MAX_ZONE; z++) {
                eis(fout, "zone " + z + " closed for him", !ZonePoort.dicht(p, z));
            }
            for (int[] b : new int[][] {{3762, 70, -800}, {3840, 64, -1866}, {5190, 68, -248}, {4420, 68, -694}, {4850, 64, -12}}) {
                ZonePoort.zetLaatstOpen(p, null);
                op(p, b[0], b[1], b[2]);
                eis(fout, "pushed back at " + b[0] + "," + b[2], !ZonePoort.controleer(sl, p, 2));
                eis(fout, "barrier at " + b[0] + "," + b[2], Barrieres.vrij(b[0], b[1], b[2]));
            }
            // zone 8 itself never asks for another zone than Hoogvads (its own chains may)
            for (Quest q : Quests.alle().values()) {
                if (ZoneBoeken.zoneVan(q.id()) == 8) {
                    eis(fout, q.id() + ": " + q.na(), q.na().stream().allMatch(x -> ZoneBoeken.zoneVan(x) == 8 || x.equals(Z8Ids.NA)));
                }
            }
        } finally {
            herstel();
            Questlog.wisAlles(p);
            Spelers.data(p).extra.remove("zonepoort");
            Spelers.zetLevel(p, 1);
            ZonePoort.vergeetCache(p.getUUID());
        }
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    /** openZones 7 (live before the release): zone 8 does not exist for anyone; openZones 8: the whole of it is open land. */
    @GuhTest(template = "empty", batch = B)
    public static void dichtEnOpen(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        ServerLevel sl = helper.getLevel();
        int[][] land = {{4740, -600}, {5560, -670}, {4850, -70}, {5650, -270}, {5180, -405}, {5190, -248}, {5330, -300}, {5060, -650}, {5722, -556}, {5180, 40},
                {4850, 60}, {4460, -400}, {4954, -840}};
        try {
            poort(7);
            for (int[] l : land) {
                helper.assertTrue(!Barrieres.vrij(l[0], 70, l[1]) && GrauweNevel.diepte(l[0], l[1]) < 0, "closed: nevel at " + l[0] + "," + l[1]);
            }
            // what was playable stays playable: the end of the Saffraanweg lies in the zone's box
            for (int[] l : new int[][] {{4566, -622}, {4568, -622}, {4650, -600}, {4415, -683}, {4322, -725}}) {
                helper.assertTrue(Barrieres.vrij(l[0], 69, l[1]) && ZonePoort.zoneOp(l[0] + 0.5, 69, l[1] + 0.5) == 0, "the Saffraanweg at " + l[0] + "," + l[1] + " is free");
            }
            helper.assertTrue(ZonePoort.zoneOp(5190.5, 68, -247.5) == 8 && ZonePoort.serverDicht(p, 8) && !ZonePoort.alleOpen(), "zone 8 is closed by the server");
            helper.assertTrue(Reiskaart.bouw(p).plekken().stream().noneMatch(x -> x.id().equals("ridderrijk")) && Reiskaart.namen(p).stream().noneMatch(x -> x.zone() == 8),
                    "nothing of it on the travel map");
            helper.assertTrue(!QuestMotor.reisDoelen(p, "kapitein").contains("ridderrijk"), "no captain sails there");
            helper.assertTrue(!zichtbaar(p, "zone8") && !zichtbaar(p, "zone8_niemandsland"), "its book pages are hidden");
            helper.assertTrue(NiemandslandBoek.dichtsteZone(4566, -622) == 6 && Continent.op(5190, 68, -248), "the strip still belongs to the Zijdeland's page");
            for (String q : List.of("zone8_klaar", Z8Ids.VLAG_ONTHULD)) {
                helper.assertTrue(!Questlog.vlag(p, q), q);
            }
            // the safety net: pushed out of zone 8, also without a remembered spot never to De Haven
            ZonePoort.zetHoogste(p, 7);
            Vec3 thuis = new Vec3(4540.5, 70, -637.5);
            ZonePoort.zetLaatstOpen(p, thuis);
            op(p, 5190, 68, -248);
            helper.assertTrue(ZonePoort.controleer(sl, p, 2) && p.position().distanceTo(thuis) < 0.1, "put back on his last open spot: " + p.position());
            double[] t = GrauweNevel.terugPunt(4700, -560, 10);
            helper.assertTrue(GrauweNevel.diepte(t[0], t[1]) > 4 && t[0] > 4000, "without one: the nearest playable ground on the mainland: " + t[0] + "," + t[1]);

            poort(8);
            for (int[] l : land) {
                helper.assertTrue(Barrieres.vrij(l[0], 70, l[1]), "open: free at " + l[0] + "," + l[1] + " (" + Barrieres.soort(l[0], 70, l[1], false) + ", diepte "
                        + (int) GrauweNevel.diepte(l[0], l[1]) + ")");
            }
            helper.assertTrue(!Barrieres.vrij(4950, 224, -1774) && !Barrieres.vrij(5900, 70, -1200), "the ring's crest and zone 9 stay closed");
            helper.assertTrue(ZonePoort.zoneOp(4566.5, 69, -621.5) == 8 && !ZonePoort.serverDicht(p, 8), "the campfire is zone 8's now");
            helper.assertTrue(NiemandslandBoek.dichtsteZone(4566, -622) == 8 && NiemandslandBoek.dichtsteZone(4415, -683) == 6, "the split of the strip");
            helper.assertTrue(!"oostgrens".equals(Barrieres.soort(4400, 70, -500, false)), "no 'the Oostroute ends here' on the strip");
            klaar(p, Z8Ids.NA);
            helper.assertTrue(zichtbaar(p, "zone8_niemandsland") && Reiskaart.bouw(p).plekken().stream().anyMatch(x -> x.id().equals("ridderrijk")), "shown");
            helper.assertTrue(!Z8Reizen.magZien(p) && "vadsrijk.npc.reis.slot.ridderrijk".equals(Z8Reizen.slot(p)), "travel: not before you walked there");
            Questlog.zetVlag(p, Z8Ids.VLAG_DRIESPRONG, true);
            helper.assertTrue(Z8Reizen.magZien(p) && Z8Reizen.slot(p) == null, "travel: only that");
        } finally {
            herstel();
            Questlog.wisAlles(p);
            Spelers.data(p).extra.remove("zonepoort");
            ZonePoort.vergeetCache(p.getUUID());
        }
        helper.succeed();
    }

    private static boolean zichtbaar(ServerPlayer p, String id) {
        var f = Voltooiing.VERBORGEN.get(id);
        return f == null || f.test(p);
    }

    /** openZones 7 = live: the walked-in zone is remembered, the per-player gate pushes nobody (as before), only closed zones do. */
    @GuhTest(template = "empty", batch = B)
    public static void betredenLoopt(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            for (int open : new int[] {7, 8}) {
                poort(open);
                ZonePoort.zetHoogste(p, 5);
                op(p, 3762, 70, -800);
                ZonePoort.netVoorTest(helper.getLevel(), p, 20);
                helper.assertTrue(ZonePoort.hoogste(p) == 6, "openZones " + open + ": standing in the Zijdeland counts: " + ZonePoort.hoogste(p));
                ZonePoort.zetHoogste(p, 1);
                op(p, 704, 100, -1100);
                Vec3 voor = p.position();
                ZonePoort.netVoorTest(helper.getLevel(), p, 40);
                helper.assertTrue(p.position().equals(voor) && p.getDeltaMovement().lengthSqr() < 1, "openZones " + open + ": nobody is sent away from an open zone");
            }
        } finally {
            herstel();
            Spelers.data(p).extra.remove("zonepoort");
            ZonePoort.vergeetCache(p.getUUID());
        }
        helper.succeed();
    }

    /** Areas, spots and provisional boxes: everything in the box, every id once, every area named, the towns safe. */
    @GuhTest(template = "empty", batch = B)
    public static void plekkenInHetVak(GameTestHelper helper) {
        Language taal = Language.getInstance();
        for (Map.Entry<String, BlockPos> e : Z8WereldPlekken.ALLE.entrySet()) {
            BlockPos b = e.getValue();
            boolean nl = e.getKey().startsWith("z8_nl_");
            helper.assertTrue(e.getKey().startsWith("z8_") && VadsrijkZones.inZone8(b.getX(), b.getZ()) != nl, e.getKey() + " in the zone box: " + b.toShortString());
        }
        for (Z8WereldPlekken.Gebied g : Z8WereldPlekken.GEBIEDEN) {
            helper.assertTrue(Gebieden.van(g.id()) != null && taal.has(g.naamKey()) && VadsrijkZones.Zone.Z8.inVak(g.x1(), g.z1()) && VadsrijkZones.Zone.Z8.inVak(g.x2(), g.z2()),
                    g.id() + ": a named area in the box");
        }
        for (String s : List.of("z8_hert", "z8_zwaan", "z8_beer", "z8_das", "z8_taart_midden", "z8_lijst", "z8_schietbaan_5", "z8_driesprong", "z8_opstelplaats", "z8_kettingbrug")) {
            BlockPos b = Z8WereldPlekken.plek(s);
            Z8WereldPlekken.Gebied g = Z8WereldPlekken.gebied(b.getX(), b.getZ());
            helper.assertTrue(g != null && g.stad(), s + " is safe: " + g);
        }
        for (String s : List.of("z8_akker_1", "z8_akker_7", "z8_strand", "z8_jachtbos", "z8_reus", "z8_kroonruine", "z8_tolbrug")) {   // (hunting ground)
            BlockPos b = Z8WereldPlekken.plek(s);
            Z8WereldPlekken.Gebied g = Z8WereldPlekken.gebied(b.getX(), b.getZ());
            helper.assertTrue(g != null && !g.stad(), s + " is wild: " + g);
        }
        helper.assertTrue(NlPlekken.KAMPVUREN.get("nl_kampvuur_saffraanweg").equals(new BlockPos(4566, 69, -622)), "the Saffraanweg's campfire keeps its id and spot");
        helper.succeed();
    }

    /** A game blocks attacks, the Knuffelsprong, gliding and the mount key through one question; the shared strings are consistent. */
    @GuhTest(template = "empty", batch = B)
    public static void spelEnIds(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        helper.assertTrue(!Z8SpelKern.bezig(p) && Spelers.voorAanval(p), "free");
        helper.assertTrue(Z8SpelKern.begin(p, "steek") && !Z8SpelKern.begin(p, "taart") && "steek".equals(Z8SpelKern.spel(p)), "one game at a time");
        helper.assertTrue(!Spelers.voorAanval(p) && !nl.juiced.guhs.feature.vadsrijk.kern.Knuffelsprong.gebruik(p), "no attack, no leap");
        Z8SpelKern.einde(p.getUUID());
        helper.assertTrue(!Z8SpelKern.bezig(p) && Spelers.voorAanval(p), "free again");
        helper.assertTrue(Z8Ids.MELDINGEN.stream().distinct().count() == Z8Ids.MELDINGEN.size() && Z8Ids.SPELMELDINGEN.stream().distinct().count() == Z8Ids.SPELMELDINGEN.size()
                && Z8Ids.HOOFD.size() == 7, "ids");
        for (Quest q : Quests.alle().values()) {   // (every meld a zone-8 quest waits for is in the contract)
            if (ZoneBoeken.zoneVan(q.id()) == 8) {
                for (Quest.Doel d : q.doelen()) {
                    if (d.type() == Quest.Doel.Type.MELD) {
                        String m = d.doel();
                        boolean ok = m.startsWith(Z8Ids.MELD + ":") && Z8Ids.MELDINGEN.contains(m.substring(3)) || m.startsWith(Z8Ids.MELD_SPEL + ":")
                                && Z8Ids.SPELMELDINGEN.contains(m.substring(7));
                        helper.assertTrue(ok, q.id() + ": meld " + m + " is not in Z8Ids");
                    }
                }
            }
        }
        helper.succeed();
    }

    /** The reveal: no text a player can see before main step 4 names him (VERHAAL 14); the Ringdrager of zone 6 is someone else. */
    @GuhTest(template = "empty", batch = B)
    public static void geenSpoiler(GameTestHelper helper) {
        Language taal = Language.getInstance();
        for (int i = 1; i <= 4; i++) {
            helper.assertTrue(!taal.getOrDefault("vadsrijk.vasteland.bord.a." + i).matches(".*(Brie|Bluf|Vinger|Kieszone).*"), "sign line " + i);
        }
        List<String> fout = new ArrayList<>();
        taal.getLanguageData().forEach((k, v) -> {
            boolean later = k.contains("onthuld") || k.contains("z8raid") || k.contains("z8verhaal.na.") || k.contains("z8verhaal.scene.")
                    // zone 11 comes long after the zone 8 reveal (needs zone 10 done): its texts may name Brie
                    || k.contains("zone11");
            if (k.contains("vadsrijk") && !later && v.matches("(?s).*(Brie van Bluf|Generaal Brie|Lange Vinger).*")) {
                fout.add(k + " = " + v);
            }
        });
        helper.assertTrue(fout.isEmpty(), "texts that give it away: " + fout);
        helper.succeed();
    }
}
