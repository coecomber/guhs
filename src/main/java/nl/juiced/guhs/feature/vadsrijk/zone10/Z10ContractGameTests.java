package nl.juiced.guhs.feature.vadsrijk.zone10;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPlekken;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Zone7Haken;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidPlan;
import nl.juiced.guhs.feature.vadsrijk.indeling.Barrieres;
import nl.juiced.guhs.feature.vadsrijk.indeling.Continent;
import nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.kern.Gebieden;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools;
import nl.juiced.guhs.feature.vadsrijk.npc.Beloningen;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.npc.Reiskaart;
import nl.juiced.guhs.feature.vadsrijk.party.Wachtrijen;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Vahoegje;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken;
import nl.juiced.guhs.feature.vadsrijk.vondst.VondstLook;
import nl.juiced.guhs.feature.vadsrijk.wereld.Terugkeer;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone10.raid.Z10RaidPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone10.verhaal.Z10Reizen;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortConfig;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * z10-contract: zone 10 in the tables where it differs from zones 8/9 (the general loop is {@code Z8ContractGameTests.zonetabellen}, which
 * reads {@link #WACHT} for zone 10), zone 10 shut as long as the server has not opened it (live: openZones 9), its places and areas, the
 * per-player state and doors, and the shared strings (every id {@code zone10_}, never {@code z10_}; no long dashes).
 * Run: {@code runGameTestServer -Pgt=Z10Contract}.
 */
public class Z10ContractGameTests {
    private static final String B = "z10_contract";
    /** What zone 10 still has to get (Z8ContractGameTests.zonetabellen skips it for 10); the slice that delivers it takes the word away. */
    public static final Set<String> WACHT = Set.of();   // all delivered: land biomen, wezens loot + bazen, verhaal boek + ftb + quests

    /** Inside the halls and on the square (open from openZones 10 only). */
    private static final int[][] BINNEN = {{5156, 76, -2245}, {5246, 76, -2371}, {5242, 62, -2643}, {5145, 40, -2931}, {4918, 14, -2871}, {5040, 70, -3180},
            {5381, 78, -3141}, {5559, 90, -2957}, {5728, 72, -2668}, {5700, 95, -2990}};

    private static void poort(int open) {
        ZonePoortConfig.TEST = open;
        ZonePoortConfig.TEST_BOEK = 0;
        ZonePoort.TEST_STRENG = true;
        Voltooiing.ververs();
    }

    private static void herstel(ServerPlayer p) {
        ZonePoortConfig.TEST = null;
        ZonePoortConfig.TEST_BOEK = null;
        ZonePoort.TEST_STRENG = false;
        Voltooiing.ververs();
        Questlog.wisAlles(p);
        Spelers.data(p).extra.remove("zonepoort");
        ZonePoort.vergeetCache(p.getUUID());
        Barrieres.zetLaatstVrij(p, null);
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

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    private static void af(GameTestHelper helper, List<String> fout) {
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    private static boolean zichtbaar(ServerPlayer p, String id) {
        var f = Voltooiing.VERBORGEN.get(id);
        return f == null || f.test(p);
    }

    private static String id(GeluidPlan.Streek s) {
        return s == null ? null : s.id();
    }

    /** The rows of zone 10 that no loop checks. */
    @GuhTest(template = "empty", batch = B)
    public static void tabellen(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        Language taal = Language.getInstance();
        List<String> fout = new ArrayList<>();
        try {
            poort(10);
            eis(fout, "gate", ZonePoort.MAX_ZONE >= 10 && ZonePoort.zoneTop(10) == 92 && ZonePoort.zoneTop(9) == 86 && ZonePoort.plekZone(Z10Ids.REISPLEK) == 10
                    && ZonePoort.zoneId("z10") == 10 && ZonePoort.zoneId("z1_zw") == 1);
            eis(fout, "box", VadsrijkZones.zoneVan(5246, 76, -2371) == VadsrijkZones.Zone.Z10 && VadsrijkZones.inZone10(4672, -3712) && !VadsrijkZones.inZone10(4671, -2500)
                    && !VadsrijkZones.inZone10(5000, -2112) && VadsrijkZones.zoneVan(5994, 69, -984) == VadsrijkZones.Zone.Z9);
            eis(fout, "hub", Z10WereldPlekken.ONDERDAK.equals(Terugkeer.hubVan(10)) && ZonePoort.zoneOp(5246.5, 76, -2370.5) == 10);
            eis(fout, "continent (also the raid pocket, hidden outside the sea)", Continent.op(5246, 76, -2371) && Continent.op(Z10RaidPlekken.X, Z10RaidPlekken.Y, Z10RaidPlekken.Z)
                    && !Barrieres.inZeegebied(Z10RaidPlekken.X, Z10RaidPlekken.Z) && !Continent.op(Z10RaidPlekken.X + 2000, 100, Z10RaidPlekken.Z));
            p.snapTo(5246.5, 76, -2370.5);
            eis(fout, "raid queue in the mountain: its own", "zone10".equals(Wachtrijen.welk(p, "")) && Wachtrijen.RAIDS.contains("zone10"));
            p.snapTo(Z10RaidPlekken.X + 0.5, Z10RaidPlekken.Y, Z10RaidPlekken.Z + 0.5);
            eis(fout, "raid queue in the pocket", "zone10".equals(Wachtrijen.welk(p, "")));
            p.snapTo(5994.5, 69, -983.5);
            eis(fout, "zone 9 keeps the nearest raid", "z8".equals(Wachtrijen.welk(p, "")));
            eis(fout, "Vahoegje grows with the fourth raid", Vahoegje.RAIDS.stream().anyMatch(r -> r.sleutel().equals(Z10Ids.RAID_DATA)) && Vahoegje.RAIDS.size() <= Vahoegje.GEPLANDE_RAIDS);
            eis(fout, "pool falls back to a lower zone", ZonePools.ZONES >= 10 && ZonePools.voorZone(10, null).size() >= 10 && ZonePools.prefix(10).equals("z10wezens:")
                    && ZonePools.benoemd("zone10_raid_vilt") && ZonePools.benoemd("z10raid_vilt") && !ZonePools.benoemd("zone10_mob_rotsrol"));
            eis(fout, "main quest xp", Beloningen.HOOFD_XP_ZONE10 == 1.35);
            eis(fout, "craft spots", Z10WereldPlekken.ONDERDAK.equals(AmbachtPlekken.plek(10, "zone10_onderdak")) && AmbachtPlekken.plek(10, "z9_boekenlegger") == null);
            eis(fout, "craft page", taal.has("vadsrijk.ambacht.boek.cat.plekken.10"));
            eis(fout, "cores + teachers", Zone7Haken.zone7Baas("vr_zone10_baas_boorworm") && Zone7Haken.zone7Baas("vr_zone10_raid_baas_drukduim")
                    && Zone7Haken.werkplaats("zone10_leermeester_smeden"));
            eis(fout, "music in a wild hall", "zone10".equals(id(GeluidPlan.streekOp(5145, 50, -2931))) || id(GeluidPlan.streekOp(5145, 50, -2931)) != null
                    && id(GeluidPlan.streekOp(5145, 50, -2931)).startsWith("zone10"));
            eis(fout, "boss theme (the general one until the leven slice adds it)", GeluidPlan.baasThema("vr_zone10_baas_boorworm") != null);
            eis(fout, "vondsten file", VondstLook.BESTANDEN.contains("zone10"));
            eis(fout, "quest numbers", ZoneBoeken.zoneVan("zone10_hq01_onderdak") == 10 && ZoneBoeken.zoneVan("z10_rammel") == 1 && ZoneBoeken.zoneVan("vr_zone10_mob_x".substring(3)) == 10);
            for (String k : List.of("vadsrijk.zonepoort.zone.10", "vadsrijk.zonepoort.lijn.10", "vadsrijk.zonepoort.reis.holle_berg", "vadsrijk.npc.reiskaart.plek.holle_berg",
                    "vadsrijk.npc.reis.slot.holle_berg", "vadsrijk.voltooiing.zone.zone10")) {
                eis(fout, "text " + k, taal.has(k));
            }
        } finally {
            herstel(p);
        }
        af(helper, fout);
    }

    /** openZones 8 and 9 (live): the mountain does not exist for anyone; openZones 10: all of it is open land, the Keizerzone stays shut. */
    @GuhTest(template = "empty", batch = B)
    public static void dichtEnOpen(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        ServerLevel sl = helper.getLevel();
        List<String> fout = new ArrayList<>();
        try {
            for (int open : new int[] {8, 9}) {
                poort(open);
                for (int[] b : BINNEN) {
                    eis(fout, open + ": closed at " + b[0] + "," + b[2], !Barrieres.vrij(b[0] + 0.5, b[1], b[2] + 0.5) && GrauweNevel.diepte(b[0], b[2]) < 0);
                }
                eis(fout, open + ": closed by the server", ZonePoort.zoneOp(5246.5, 76, -2370.5) == 10 && ZonePoort.serverDicht(p, 10));
                Questlog.zetVlag(p, Z10Ids.VLAG_ONDERDAK, true);
                eis(fout, open + ": nothing on the travel map", Reiskaart.bouw(p).plekken().stream().noneMatch(x -> x.id().equals(Z10Ids.REISPLEK))
                        && Reiskaart.namen(p).stream().noneMatch(x -> x.zone() == 10) && !QuestMotor.reisDoelen(p, "kapitein").contains(Z10Ids.REISPLEK));
                eis(fout, open + ": the travel line is shut", QuestMotor.reisSlot(p, Z10Ids.REISPLEK) != null && !Z10Reizen.magZien(p));
                eis(fout, open + ": no book page", !zichtbaar(p, Z10Ids.BOEK));
                Questlog.zetVlag(p, Z10Ids.VLAG_ONDERDAK, false);
                // what is playable now never lies in the mountain's box (so no name of it, nothing pushed)
                for (int x = 4672; x <= 5823; x += 8) {
                    for (int z = -3712; z <= -2113; z += 8) {
                        if (GrauweNevel.diepte(x, z) >= 0) {
                            fout.add(open + ": playable inside the box at " + x + "," + z);
                        }
                    }
                }
                eis(fout, open + ": music", GeluidPlan.streekOp(5145, 50, -2931) == null || !id(GeluidPlan.streekOp(5145, 50, -2931)).startsWith("zone10"));
            }
            poort(9);
            eis(fout, "zone 9 still open at openZones 9", Barrieres.vrij(5994.5, 69, -983.5) && !ZonePoort.serverDicht(p, 9));
            poort(10);
            for (int[] b : BINNEN) {
                eis(fout, "open at " + b[0] + "," + b[2] + " (" + Barrieres.soort(b[0], b[1], b[2], false) + ")", Barrieres.vrij(b[0] + 0.5, b[1], b[2] + 0.5)
                        && GrauweNevel.diepte(b[0], b[2]) > 0);
            }
            for (int[] w : new int[][] {{4720, -2015}, {4900, -2135}, {5760, -1810}, {5560, -2100}}) {   // the two roads to the square
                eis(fout, "road open at " + w[0] + "," + w[1], Barrieres.vrij(w[0] + 0.5, 70, w[1] + 0.5));
            }
            eis(fout, "the Keizerzone stays closed", !Barrieres.vrij(6250.5, 90, -3149.5) && !Barrieres.vrij(6000.5, 90, -3000.5));
            eis(fout, "the ring stays closed", !Barrieres.vrij(4950, 224, -1774));
            eis(fout, "open (up to 10; z11: zone 11 stays closed)", !ZonePoort.serverDicht(p, 10) && ZonePoort.alleOpen() == (ZonePoort.MAX_ZONE == 10)
                    && ZonePoort.serverDicht(p, 11));
            klaar(p, Z10Ids.NA);
            ZonePoort.zetHoogste(p, 6);
            eis(fout, "its door is the continent's", !ZonePoort.dicht(p, 10));
            eis(fout, "shown, not travelled to", zichtbaar(p, Z10Ids.BOEK) && Reiskaart.bouw(p).plekken().stream().anyMatch(x -> x.id().equals(Z10Ids.REISPLEK))
                    && !Z10Reizen.magZien(p) && ("vadsrijk.npc.reis.slot." + Z10Ids.REISPLEK).equals(Z10Reizen.slot(p)));
            Questlog.zetVlag(p, Z10Ids.VLAG_ONDERDAK, true);
            eis(fout, "travel: only that", Z10Reizen.magZien(p) && QuestMotor.reisSlot(p, Z10Ids.REISPLEK) == null);
            poort(9);
            p.snapTo(5246.5, 76, -2370.5);
            ZonePoort.zetLaatstOpen(p, null);
            eis(fout, "pushed back while closed", ZonePoort.controleer(sl, p, 2));
        } finally {
            herstel(p);
        }
        af(helper, fout);
    }

    /** Places and areas: in the box, ids zone10_, named, every hall its own, towns and rest areas safe, the anchors every slice needs. */
    @GuhTest(template = "empty", batch = B)
    public static void plekken(GameTestHelper helper) {
        Language taal = Language.getInstance();
        List<String> fout = new ArrayList<>();
        for (Map.Entry<String, BlockPos> e : Z10WereldPlekken.ALLE.entrySet()) {
            BlockPos b = e.getValue();
            eis(fout, e.getKey() + " in the box: " + b.toShortString(), e.getKey().startsWith("zone10_") && VadsrijkZones.zoneVan(b.getX(), b.getY(), b.getZ()) == VadsrijkZones.Zone.Z10
                    && b.getY() >= -40 && b.getY() < 320);
        }
        Set<String> ids = new HashSet<>();
        for (Z10WereldPlekken.Gebied g : Z10WereldPlekken.GEBIEDEN) {
            Gebieden.Gebied k = g.kern();
            eis(fout, g.id() + ": once", ids.add(g.id()));
            eis(fout, g.id() + ": a named area in the box", g.id().startsWith("zone10_") && Gebieden.van(g.id()) != null && taal.has(g.naamKey())
                    && k.minLevel() >= Z10WereldPlekken.MIN_LEVEL && k.maxLevel() <= Z10WereldPlekken.MAX_LEVEL
                    && VadsrijkZones.Zone.Z10.inVak(k.minX(), k.minZ()) && VadsrijkZones.Zone.Z10.inVak(k.maxX(), k.maxZ()));
        }
        eis(fout, "the last area is the whole mountain", Z10WereldPlekken.GEBIEDEN.get(Z10WereldPlekken.GEBIEDEN.size() - 1).id().equals("zone10_berg"));
        for (String id : List.of("zone10_voet", "zone10_onderdak", "zone10_gal_12", "zone10_glimgrot", "zone10_steiger", "zone10_gal_23", "zone10_dieptal", "zone10_dorp_dieptal",
                "zone10_put", "zone10_diepe_mijn", "zone10_smokkelgeul", "zone10_uitmond", "zone10_vergeten_rijk", "zone10_koningslaan", "zone10_gal_35", "zone10_kathedraal",
                "zone10_reuzenbed", "zone10_hartbrug", "zone10_gal_56", "zone10_pers_buiten", "zone10_pers_kade", "zone10_gal_67", "zone10_grenspoort", "zone10_flank_oost",
                "zone10_berg", "zone10_poortmond", "zone10_vergeten_trap", "zone10_keukentje", "zone10_meterzaal", "zone10_wachthuisje", "zone10_laatste_vuur")) {
            eis(fout, "area " + id + " (BOUWPLAN10 1.4, quest goals)", Z10WereldPlekken.gebied(id) != null);
        }
        // every hall: its middle (on its floor) is its own area; the towns are towns, the rest areas safe, the wild halls wild
        for (int i = 0; i < Z10Ids.HALLEN.size(); i++) {
            Z10WereldPlekken.Gebied g = Z10WereldPlekken.gebied(Z10Ids.HALLEN.get(i));
            eis(fout, "hall " + (i + 1) + " is " + Z10Ids.HALLEN.get(i), g != null && g.hal() == i + 1);
        }
        for (String[] t : new String[][] {{"zone10_onderdak", "zone10_onderdak"}, {"zone10_steiger", "zone10_steiger"}, {"zone10_ploeghuis", "zone10_dorp_dieptal"},
                {"zone10_glimgrot", "zone10_glimgrot"}, {"zone10_lorrietoren", "zone10_dieptal"}, {"zone10_lege_sokkel", "zone10_wachthuisje"},
                {"zone10_eerste_koning", "zone10_koningslaan"}, {"zone10_kathedraal", "zone10_kathedraal"}, {"zone10_reuzenbed", "zone10_reuzenbed"},
                {"zone10_pers_kade", "zone10_pers_kade"}, {"zone10_pers", "zone10_pers_buiten"}, {"zone10_meterzaal", "zone10_meterzaal"},
                {"zone10_grenspoort", "zone10_grenspoort"}, {"zone10_uitmond", "zone10_uitmond"}, {"zone10_poortmond", "zone10_poortmond"}}) {
            BlockPos b = Z10WereldPlekken.plek(t[0]);
            Z10WereldPlekken.Gebied g = b == null ? null : Z10WereldPlekken.gebied(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5);
            eis(fout, t[0] + " lies in " + t[1] + ": " + (g == null ? "-" : g.id()), g != null && g.id().equals(t[1]));
        }
        for (Z10WereldPlekken.Gebied g : Z10WereldPlekken.GEBIEDEN) {
            boolean rustig = List.of(Z10WereldPlekken.Soort.STAD, Z10WereldPlekken.Soort.RUST, Z10WereldPlekken.Soort.LEEG, Z10WereldPlekken.Soort.BAAS).contains(g.soort());
            eis(fout, g.id() + ": safe = no creatures", g.veilig() == rustig && g.stad() == (g.soort() == Z10WereldPlekken.Soort.STAD));
        }
        BlockPos hub = Z10WereldPlekken.ONDERDAK;
        Gebieden.Gebied k = Gebieden.op(hub.getX() + 0.5, hub.getY(), hub.getZ() + 0.5);
        eis(fout, "the hub is a town in kern Gebieden: " + (k == null ? "-" : k.id()), k != null && k.id().equals("zone10_onderdak") && k.stad());
        eis(fout, "the turned ovals reach kern Gebieden", Gebieden.VORMEN.containsKey("zone10_dieptal") && Gebieden.op(5145.5, 60, -2931.5) != null
                && "zone10_dieptal".equals(Gebieden.op(5145.5, 60, -2931.5).id()));
        // the anchors the slices need
        for (String kv : Z10Ids.KAMPVUREN) {
            eis(fout, "campfire " + kv, Z10WereldPlekken.plek("zone10_kampvuur_" + kv.substring(7)) != null);
        }
        for (List<String> l : List.of(Z10Ids.UITKIJK, Z10Ids.SCHATTEN, List.of("zone10_rooster", "zone10_uitmond", "zone10_smokkelboot_rooster", "zone10_smokkelboot_uitmond",
                "zone10_kattenluik", "zone10_schacht13", "zone10_hiel", "zone10_schacht_nul", "zone10_gelukswand", "zone10_raid_ingang", "zone10_bergeshart", "zone10_terugportaal"))) {
            for (String id : l) {
                eis(fout, "anchor " + id, Z10WereldPlekken.plek(id) != null);
            }
        }
        for (int n = 1; n <= Z10Ids.STEENTJES; n++) {
            BlockPos b = Z10WereldPlekken.plek(Z10Ids.steentjeVlag(n));
            int hal = b == null ? -1 : Z10WereldPlekken.hal(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5);
            eis(fout, "steentje " + n + " in hall " + Z10Ids.halVanSteentje(n) + ": " + hal, b != null && (n == Z10Ids.STEENTJES || hal == Z10Ids.halVanSteentje(n)));
        }
        // the dungeon lies under Dieptal, in no hall; the raid pocket far away
        for (int x = Z10KerkerPlekken.MIN_X; x <= Z10KerkerPlekken.MAX_X; x += 6) {
            for (int z = Z10KerkerPlekken.MIN_Z; z <= Z10KerkerPlekken.MAX_Z; z += 6) {
                for (int y = Z10KerkerPlekken.MIN_Y; y < Z10KerkerPlekken.MAX_Y; y += 7) {
                    Z10WereldPlekken.Gebied g = Z10WereldPlekken.gebied(x + 0.5, y, z + 0.5);
                    if (g == null || !g.id().equals("zone10_diepe_mijn")) {
                        fout.add("the dungeon box at " + x + "," + y + "," + z + " is " + (g == null ? "-" : g.id()));
                    }
                }
            }
        }
        for (String id : Z10Ids.TELLERS.keySet()) {
            eis(fout, "teller " + id, id.startsWith("zone10_"));
        }
        af(helper, fout);
    }

    /** The per-player state follows the flags, in three ints, the same after logging out and in; other characters start empty. */
    @GuhTest(template = "empty", batch = B)
    public static void stand(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        List<String> fout = new ArrayList<>();
        try {
            eis(fout, "empty", Z10Stand.van(p).equals(Z10StandPayload.LEEG) && Z10Stand.steentjes(p) == 0 && Z10Stand.grauw(p, 7) == 4 && Z10Stand.grauw(p, 1) == 0);
            List<String> gehoord = new ArrayList<>();
            Z10Stand.VlagHaak haak = (wie, vlag) -> {
                if (wie == p) {
                    gehoord.add(vlag);
                }
            };
            Z10Stand.BIJ_VLAG.add(haak);
            try {
                Z10Stand.zet(p, Z10Ids.VLAG_PUIN, true);
                Z10Stand.zet(p, Z10Ids.VLAG_PUIN, true);
                Z10Stand.zet(p, Z10Ids.VLAG_HART, true);
                Z10Stand.zetSteentje(p, 1, true);
                Z10Stand.zetSteentje(p, 21, true);
                Z10Stand.zetWand(p, 21, true);
            } finally {
                Z10Stand.BIJ_VLAG.remove(haak);
            }
            eis(fout, "told once per flag: " + gehoord, gehoord.equals(List.of(Z10Ids.VLAG_PUIN, Z10Ids.VLAG_HART, Z10Ids.steentjeVlag(1), Z10Ids.steentjeVlag(21),
                    Z10Ids.wandVlag(21))));
            eis(fout, "flags", Z10Stand.vlag(p, Z10Ids.VLAG_PUIN) && Z10Stand.vlag(p, Z10Ids.VLAG_HART) && !Z10Stand.vlag(p, Z10Ids.VLAG_LUIK) && Questlog.vlag(p, "zone10_puin_weg"));
            eis(fout, "hall 5 coloured back, 6 not", Z10Stand.grauw(p, 5) == 0 && Z10Stand.grauw(p, 6) == 3);
            eis(fout, "steentjes", Z10Stand.steentje(p, 1) && Z10Stand.steentje(p, 21) && !Z10Stand.steentje(p, 2) && Z10Stand.steentjes(p) == 2 && Z10Stand.inWand(p, 21)
                    && !Z10Stand.inWand(p, 1));
            boolean fout21 = false;
            try {
                Z10Stand.zetSteentje(p, 22, true);
            } catch (IllegalArgumentException e) {
                fout21 = true;
            }
            eis(fout, "no 22nd steentje", fout21);
            eis(fout, "sent only when changed", !Z10Stand.stuur(p, false) && Z10Stand.stuur(p, true));
            klaar(p, Z10Ids.HOOFD.get(0));
            eis(fout, "hq01 done colours hall 1 (noticed)", Z10Stand.stuur(p, false) && (Z10Stand.van(p).vlaggen() >> Z10Stand.BIT_HAL1 & 1) == 1);
            Z10StandPayload s = Z10Stand.van(p);
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            Z10StandPayload.STREAM_CODEC.encode(buf, s);
            eis(fout, "three ints over the line", buf.readableBytes() == 12 && Z10StandPayload.STREAM_CODEC.decode(buf).equals(s));
            CompoundTag npc = Spelers.data(p).extra.get(Questlog.SLICE).copy();   // (what is saved)
            Questlog.wisAlles(p);
            eis(fout, "another character: empty", Z10Stand.van(p).equals(Z10StandPayload.LEEG));
            Spelers.data(p).extra.put(Questlog.SLICE, npc);
            eis(fout, "logged in again: the same picture", Z10Stand.van(p).equals(s));
            Z10Stand.Client.zet(s);
            eis(fout, "client", Z10Stand.Client.vlag(Z10Ids.VLAG_HART) && Z10Stand.Client.steentje(21) && !Z10Stand.Client.steentje(2) && Z10Stand.Client.inWand(21)
                    && Z10Stand.Client.grauw(5) == 0 && Z10Stand.Client.grauw(1) == 0 && Z10Stand.Client.grauw(4) == 2);
            Z10Stand.Client.zet(Z10StandPayload.LEEG);
        } finally {
            herstel(p);
        }
        af(helper, fout);
    }

    /** The five per-player doors: in the box, shut for a fresh player (put back), open with their flag (or in the boat), never for others. */
    @GuhTest(template = "empty", batch = B)
    public static void deuren(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        ServerLevel sl = helper.getLevel();
        List<String> fout = new ArrayList<>();
        java.util.function.Predicate<ServerPlayer> boot = q -> q == p && Spelers.data(q).extra("zone10test").getBooleanOr("boot", false);
        Z10Barrieres.IN_BOOT.add(boot);
        try {
            poort(10);
            Map<String, String> vlag = Map.of("zone10_kattenluik", Z10Ids.VLAG_LUIK, "zone10_puin", Z10Ids.VLAG_PUIN, "zone10_hiel", Z10Ids.VLAG_HIEL,
                    "zone10_schacht_nul", Z10Ids.VLAG_SCHACHT_NUL);
            for (String id : List.of("zone10_geul", "zone10_kattenluik", "zone10_puin", "zone10_hiel", "zone10_schacht_nul")) {
                Z10Deuren.Deur d = Z10Deuren.van(id);
                if (d == null) {
                    fout.add("door " + id);
                    continue;
                }
                eis(fout, id + ": per player, in the box", d.perSpeler() && !d.uit().isEmpty() && VadsrijkZones.inZone10(d.van().getX(), d.van().getZ())
                        && VadsrijkZones.inZone10(d.tot().getX(), d.tot().getZ()));
                for (BlockPos u : d.uit()) {
                    eis(fout, id + ": its way out is outside it", !d.bevat(u.getX() + 0.5, u.getY(), u.getZ() + 0.5));
                }
                double x = (d.van().getX() + d.tot().getX()) / 2.0 + 0.5, y = d.van().getY(), z = (d.van().getZ() + d.tot().getZ()) / 2.0 + 0.5;
                Barrieres.zetLaatstVrij(p, null);
                p.snapTo(x, y, z);
                eis(fout, id + ": shut for a fresh player", Barrieres.controleer(sl, p, 4) && !d.bevat(p.getX(), p.getY(), p.getZ()));
                if (id.equals("zone10_geul")) {
                    Spelers.data(p).extra("zone10test").putBoolean("boot", true);
                } else {
                    Questlog.zetVlag(p, vlag.get(id), true);
                }
                p.snapTo(x, y, z);
                eis(fout, id + ": open for him now", Z10Deuren.dichtVoor(p, x, y, z) == null);
            }
            Vec3 terug = new Vec3(5262.5, 76, -2380.5);
            Questlog.wisAlles(p);
            Barrieres.zetLaatstVrij(p, terug);
            BlockPos l = Z10WereldPlekken.plek("zone10_kattenluik");
            p.snapTo(l.getX() + 0.5, l.getY(), l.getZ() + 0.5);
            eis(fout, "back to where he was", Barrieres.controleer(sl, p, 4) && p.position().distanceTo(terug) < 0.1);
        } finally {
            Z10Barrieres.IN_BOOT.remove(boot);
            Spelers.data(p).extra.remove("zone10test");
            herstel(p);
        }
        af(helper, fout);
    }

    /** The shared strings agree with each other and with every zone-10 quest there is; nothing is called z10_; no long dashes. */
    @GuhTest(template = "empty", batch = B)
    public static void ids(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        eis(fout, "8 main, 35 side, 43 distinct", Z10Ids.HOOFD.size() == 8 && Z10Ids.ZIJ.size() == 35 && Z10Ids.QUESTS.stream().distinct().count() == 43);
        eis(fout, "8 campfires, 7 lookouts, 4 treasures, 4 secrets, 5 letters, 12 scenes, 4 games", Z10Ids.KAMPVUREN.size() == 8 && Z10Ids.UITKIJK.size() == 7
                && Z10Ids.SCHATTEN.size() == 4 && Z10Ids.GEHEIMEN.size() == 4 && Z10Ids.BRIEVEN.size() == 5 && Z10Ids.SCENES.size() == 12 && Z10Ids.SPELEN.size() == 4);
        eis(fout, "5 pets, 3 + 3 mounts, 2 field bosses, 3 dungeon bosses, 4 raid parts", Z10Ids.HUISDIEREN.size() == 5 && Z10Ids.RIJDIEREN.size() == 3
                && Z10Ids.RIJDIEREN_B.size() == 3 && Z10Ids.VELDBAZEN.size() == 2 && Z10Ids.KERKER_BAZEN.size() == 3 && Z10Ids.RAID_DELEN.size() == 4);
        eis(fout, "melds distinct", Z10Ids.MELDINGEN.stream().distinct().count() == Z10Ids.MELDINGEN.size()
                && Z10Ids.SPELMELDINGEN.stream().distinct().count() == Z10Ids.SPELMELDINGEN.size()
                && Z10Ids.SPELEN.stream().allMatch(s -> Z10Ids.SPELMELDINGEN.contains(s + ":gespeeld") && Z10Ids.SPELMELDINGEN.contains(s + ":ster")));
        eis(fout, "21 steentjes, 3 per hall", Z10Ids.STEENTJES == 21 && Z10Ids.halVanSteentje(1) == 1 && Z10Ids.halVanSteentje(3) == 1 && Z10Ids.halVanSteentje(4) == 2
                && Z10Ids.halVanSteentje(21) == 7);
        eis(fout, "grauw per hall: 0 at the front, 4 at the gate, never 5", Z10Ids.GRAUW.length == 8 && Z10Ids.GRAUW[1] == 0 && Z10Ids.GRAUW[7] == 4
                && java.util.Arrays.stream(Z10Ids.GRAUW).max().getAsInt() < 5);
        List<String> alle = new ArrayList<>(Z10Ids.alleIds());
        alle.addAll(Z10WereldPlekken.ALLE.keySet());
        Z10WereldPlekken.GEBIEDEN.forEach(g -> alle.add(g.id()));
        Z10Deuren.alle().forEach(d -> alle.add(d.id()));
        for (String id : alle) {
            eis(fout, id + ": zone10_ and zone 10", id.startsWith("zone10_") && ZoneBoeken.zoneVan(id) == 10);
        }
        for (String id : Z10Ids.QUESTS) {
            eis(fout, id + ": its own number", id.matches("zone10_(hq0[1-8]|on[1-6]|gl[1-6]|di[1-6]|vr[1-5]|kk[1-3]|gp[12]|gs1|ga[1-3]|rq)_[a-z0-9_]+"));
        }
        for (Quest q : Quests.alle().values()) {
            if (ZoneBoeken.zoneVan(q.id()) != 10) {
                continue;
            }
            eis(fout, q.id() + " is in Z10Ids", Z10Ids.QUESTS.contains(q.id()));
            eis(fout, q.id() + ": main line iff HOOFD", q.hoofd() == Z10Ids.HOOFD.contains(q.id()));
            eis(fout, q.id() + ": asks only its own zone: " + q.na(), q.na().stream().allMatch(x -> ZoneBoeken.zoneVan(x) == 10 || x.equals(Z10Ids.NA) || x.startsWith("@")));
            for (Quest.Doel d : q.doelen()) {
                eis(fout, q.id() + ": asks a level", d.type() != Quest.Doel.Type.LEVEL);
                if (d.type() == Quest.Doel.Type.MELD) {
                    String m = d.doel();
                    eis(fout, q.id() + ": meld " + m, m.startsWith(Z10Ids.MELD + ":") && Z10Ids.MELDINGEN.contains(m.substring(Z10Ids.MELD.length() + 1))
                            || m.startsWith(Z10Ids.MELD_SPEL + ":") && Z10Ids.SPELMELDINGEN.contains(m.substring(Z10Ids.MELD_SPEL.length() + 1)));
                }
            }
        }
        Language.getInstance().getLanguageData().forEach((k, v) -> {
            if (k.contains("zone10") || k.contains("holle_berg") || k.contains("holleberg")) {
                eis(fout, k + ": a long dash", v.indexOf(0x2014) < 0 && v.indexOf(0x2013) < 0);
            }
        });
        af(helper, fout);
    }
}
