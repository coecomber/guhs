package nl.juiced.guhs.feature.vadsrijk.zone11;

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
import nl.juiced.guhs.feature.vadsrijk.voltooiing.BoekIndeling;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken;
import nl.juiced.guhs.feature.vadsrijk.vondst.VondstLook;
import nl.juiced.guhs.feature.vadsrijk.wereld.Terugkeer;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.decor.Z10Poort;
import nl.juiced.guhs.feature.vadsrijk.zone10.raid.Z10RaidPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone11.finale.Z11FinalePlekken;
import nl.juiced.guhs.feature.vadsrijk.zone11.raid.Z11RaidPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone11.verhaal.Z11Reizen;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone7.raid.Keizersringen;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortConfig;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * z11-contract: zone 11 in the tables where it differs from zones 8-10 (the general loop is {@code Z8ContractGameTests.zonetabellen}, which
 * reads {@link #WACHT} for zone 11), zone 11 shut as long as the server has not opened it (live: openZones 9, zone 10 and 11 go live
 * together), its places, areas and walls, the per-player state and barriers (gates, the land behind the walls, ceilings, coast ends, the
 * Kammen, the Schaal, the great doors of De Grenspoort), and the shared strings (every id {@code zone11_}, never {@code z11_}; no long dashes).
 * Run: {@code runGameTestServer -Pgt=Z11Contract}.
 */
public class Z11ContractGameTests {
    private static final String B = "zone11_contract";
    /** What zone 11 still has to get (Z8ContractGameTests.zonetabellen skips it for 11); the slice that delivers it takes the word away. */
    public static final Set<String> WACHT = Set.of("boek", "ftb", "quests", "loot", "bazen");   // z11-land: "biomen" delivered (Z11Wereld.BIOMEN)

    /** In the Keizerrijk, one spot per land (open from openZones 11 only): Zuchtdorp, Kamp Lekke Buis, the Wachtrijplein, Kamp Laatste Tree. */
    private static final String[] BINNEN = {"zone11_zuchtdorp", "zone11_stilleveen", "zone11_kudde", "zone11_lekke_buis", "zone11_wachtrijplein", "zone11_laatste_tree"};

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

    private static BlockPos a(String id) {
        BlockPos b = Z11WereldPlekken.plek(id);
        return b == null ? BlockPos.ZERO : b;
    }

    /** The rows of zone 11 that no loop checks. */
    @GuhTest(template = "empty", batch = B)
    public static void tabellen(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        Language taal = Language.getInstance();
        List<String> fout = new ArrayList<>();
        try {
            poort(11);
            eis(fout, "gate", ZonePoort.MAX_ZONE == 11 && ZonePoort.zoneTop(11) == 100 && ZonePoort.zoneTop(10) == 92 && ZonePoort.plekZone(Z11Ids.REISPLEK) == 11
                    && ZonePoort.zoneId("z11") == 11);
            BlockPos zucht = a("zone11_zuchtdorp"), hoeve = a("zone11_holle_hoeve");
            eis(fout, "box: zone 11 in its own tiles and in zone 10's columns only the Keizerrijk", VadsrijkZones.zoneVan(zucht.getX(), zucht.getY(), zucht.getZ()) == VadsrijkZones.Zone.Z11
                    && VadsrijkZones.zoneVan(Z11Ids.MIDDEN_X, 70, Z11Ids.MIDDEN_Z) == VadsrijkZones.Zone.Z11
                    && VadsrijkZones.zoneVan(hoeve.getX(), hoeve.getY(), hoeve.getZ()) == VadsrijkZones.Zone.Z11 && VadsrijkZones.inZone11(hoeve.getX(), hoeve.getZ())
                    && VadsrijkZones.zoneVan(5736, 65, -2649) == VadsrijkZones.Zone.Z10 && VadsrijkZones.zoneVan(5752, 89, -2706) == VadsrijkZones.Zone.Z10
                    && VadsrijkZones.zoneVan(5691, 90, -2914) == VadsrijkZones.Zone.Z10 && VadsrijkZones.zoneVan(5246, 76, -2371) == VadsrijkZones.Zone.Z10
                    && VadsrijkZones.zoneVan(5994, 69, -984) == VadsrijkZones.Zone.Z9 && !VadsrijkZones.inZone11(5246, -2371));
            eis(fout, "hub", Z11WereldPlekken.AANKOMST.equals(Terugkeer.hubVan(11)) && ZonePoort.zoneOp(zucht.getX() + 0.5, zucht.getY(), zucht.getZ() + 0.5) == 11);
            eis(fout, "continent (also the raid and finale pockets, hidden outside the sea)", Continent.op(zucht.getX(), zucht.getY(), zucht.getZ())
                    && Continent.op(Z11RaidPlekken.X, Z11RaidPlekken.Y, Z11RaidPlekken.Z) && Continent.op(Z11FinalePlekken.X, Z11FinalePlekken.Y, Z11FinalePlekken.Z)
                    && !Barrieres.inZeegebied(Z11RaidPlekken.X, Z11RaidPlekken.Z) && !Barrieres.inZeegebied(Z11FinalePlekken.X, Z11FinalePlekken.Z));
            eis(fout, "logging out in a copy: Kamp Laatste Tree", Z11WereldPlekken.LAATSTE_TREE.equals(Terugkeer.uitgangVoor(Z11RaidPlekken.X, 100, Z11RaidPlekken.Z, false))
                    && Z11WereldPlekken.LAATSTE_TREE.equals(Terugkeer.uitgangVoor(Z11FinalePlekken.X, 100, Z11FinalePlekken.Z, false)));
            p.snapTo(zucht.getX() + 0.5, zucht.getY(), zucht.getZ() + 0.5);
            eis(fout, "raid queue in the Keizerrijk: its own", "zone11".equals(Wachtrijen.welk(p, "")) && Wachtrijen.RAIDS.contains("zone11"));
            p.snapTo(Z11RaidPlekken.X + 0.5, Z11RaidPlekken.Y, Z11RaidPlekken.Z + 0.5);
            eis(fout, "raid queue in the pocket", "zone11".equals(Wachtrijen.welk(p, "")));
            p.snapTo(5246.5, 76, -2370.5);
            eis(fout, "zone 10 keeps its own raid", "zone10".equals(Wachtrijen.welk(p, "")));
            eis(fout, "Vahoegje does NOT grow with the last raid", Vahoegje.RAIDS.stream().noneMatch(r -> r.sleutel().equals(Z11Ids.RAID_DATA))
                    && Vahoegje.RAIDS.size() <= Vahoegje.GEPLANDE_RAIDS && Vahoegje.VLAG_KEIZER.equals(Z11Ids.VLAG_KEIZER));
            eis(fout, "pool falls back to a lower zone", ZonePools.ZONES == 11 && ZonePools.voorZone(11, null).size() >= 10 && ZonePools.prefix(11).equals("z11wezens:")
                    && ZonePools.benoemd("zone11_raid_welgenoeg_helm") && !ZonePools.benoemd("zone11_mob_holschaap"));
            eis(fout, "main quest xp", Beloningen.HOOFD_XP_ZONE11 == 1.35);
            eis(fout, "craft spots", zucht.equals(AmbachtPlekken.plek(11, "zone11_zuchtdorp")) && AmbachtPlekken.plek(11, "zone10_onderdak") == null);
            eis(fout, "craft page", taal.has("vadsrijk.ambacht.boek.cat.plekken.11"));
            eis(fout, "cores + teachers", Zone7Haken.zone7Baas("vr_zone11_baas_kudde") && Zone7Haken.zone7Baas("vr_zone11_raid_baas_pecorino")
                    && Zone7Haken.werkplaats("zone11_leermeester_smeden"));
            eis(fout, "vondsten file", VondstLook.BESTANDEN.contains("zone11"));
            eis(fout, "quest numbers", ZoneBoeken.zoneVan("zone11_hq01_lampje") == 11 && ZoneBoeken.zoneVan("z11_rammel") == 1
                    && ZoneBoeken.zoneVan("vr_zone11_mob_holschaap".substring(3)) == 11);
            eis(fout, "the book: the mainland is 6-11, the Paradise never counts for the wings", BoekIndeling.MAX_ZONE == 11 && BoekIndeling.nr(Z11Ids.BOEK) == 11
                    && BoekIndeling.vleugelZone(6) && BoekIndeling.vleugelZone(11) && !BoekIndeling.vleugelZone(5) && !BoekIndeling.vleugelZone(12)
                    && BoekIndeling.nr("zone_piep") == 0);
            for (String k : List.of("vadsrijk.zonepoort.zone.11", "vadsrijk.zonepoort.lijn.11", "vadsrijk.zonepoort.reis.keizerrijk", "vadsrijk.npc.reiskaart.plek.keizerrijk",
                    "vadsrijk.npc.reis.slot.keizerrijk", "vadsrijk.voltooiing.zone.zone11", "vadsrijk.indeling.barriere.zone11_muur1", "vadsrijk.indeling.barriere.zone11_muur4",
                    "vadsrijk.indeling.barriere.zone11_plafond", "vadsrijk.indeling.barriere.zone11_kammen", "vadsrijk.indeling.barriere.zone11_schaal",
                    "vadsrijk.indeling.barriere.zone11_balkon", "vadsrijk.indeling.barriere.zone10_poort")) {
                eis(fout, "text " + k, taal.has(k));
            }
        } finally {
            herstel(p);
        }
        af(helper, fout);
    }

    /** openZones 9 and 10 (live: 9; zone 10 and 11 go live together): the Keizerrijk does not exist for anyone; openZones 11: land I is open land. */
    @GuhTest(template = "empty", batch = B)
    public static void dichtEnOpen(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        ServerLevel sl = helper.getLevel();
        List<String> fout = new ArrayList<>();
        try {
            for (int open : new int[] {9, 10}) {
                poort(open);
                for (String id : BINNEN) {
                    BlockPos b = a(id);
                    eis(fout, open + ": closed at " + id, !Barrieres.vrij(b.getX() + 0.5, b.getY(), b.getZ() + 0.5));
                }
                BlockPos z = a("zone11_zuchtdorp");
                eis(fout, open + ": closed by the server", ZonePoort.zoneOp(z.getX() + 0.5, z.getY(), z.getZ() + 0.5) == 11 && ZonePoort.serverDicht(p, 11));
                Questlog.zetVlag(p, Z11Ids.VLAG_BINNEN, true);
                eis(fout, open + ": nothing on the travel map", Reiskaart.bouw(p).plekken().stream().noneMatch(x -> x.id().equals(Z11Ids.REISPLEK))
                        && Reiskaart.namen(p).stream().noneMatch(x -> x.zone() == 11) && !QuestMotor.reisDoelen(p, "kapitein").contains(Z11Ids.REISPLEK));
                eis(fout, open + ": the travel line is shut", QuestMotor.reisSlot(p, Z11Ids.REISPLEK) != null && !Z11Reizen.magZien(p));
                eis(fout, open + ": no book page", !zichtbaar(p, Z11Ids.BOEK));
                Questlog.zetVlag(p, Z11Ids.VLAG_BINNEN, false);
                // nothing of the Keizerrijk is free ground now (zone 10's own margin may reach in at 10: there the Keizerzone forbids it)
                for (int x = 5440; x <= 6847; x += 16) {
                    for (int zz = -4032; zz <= -2497; zz += 16) {
                        if (VadsrijkZones.inZone11(x, zz) && VadsrijkZones.Zone.Z11.inVak(x, zz) && Barrieres.vrij(x + 0.5, 95, zz + 0.5)
                                && nl.juiced.guhs.feature.vadsrijk.indeling.VastelandVorm.inKeizer(x, zz)) {
                            fout.add(open + ": free in the Keizerrijk at " + x + "," + zz);
                        }
                    }
                }
            }
            poort(10);
            eis(fout, "zone 10 open at openZones 10, the Keizerrijk not", Barrieres.vrij(5246.5, 76, -2370.5) && !ZonePoort.serverDicht(p, 10)
                    && !Barrieres.vrij(6250.5, 90, -3149.5));
            p.snapTo(a("zone11_zuchtdorp").getX() + 0.5, a("zone11_zuchtdorp").getY(), a("zone11_zuchtdorp").getZ() + 0.5);
            ZonePoort.zetLaatstOpen(p, null);
            eis(fout, "pushed back while closed", ZonePoort.controleer(sl, p, 2));
            poort(11);
            for (String id : new String[] {"zone11_zuchtdorp", "zone11_stilleveen", "zone11_kudde", "zone11_mageroord"}) {
                BlockPos b = a(id);
                eis(fout, "land I open at " + id + " (" + Barrieres.soort(b.getX(), b.getY(), b.getZ(), false) + ")", Barrieres.vrij(b.getX() + 0.5, b.getY(), b.getZ() + 0.5)
                        && GrauweNevel.diepte(b.getX(), b.getZ()) > 0);
            }
            eis(fout, "the ring stays closed", !Barrieres.vrij(4950, 224, -1774));
            eis(fout, "open", !ZonePoort.serverDicht(p, 11) && ZonePoort.alleOpen());
            klaar(p, Z10Ids.NA);
            ZonePoort.zetHoogste(p, 6);
            eis(fout, "its door is the continent's", !ZonePoort.dicht(p, 11));
            eis(fout, "shown, not travelled to", zichtbaar(p, Z11Ids.BOEK) && Reiskaart.bouw(p).plekken().stream().anyMatch(x -> x.id().equals(Z11Ids.REISPLEK))
                    && !Z11Reizen.magZien(p) && ("vadsrijk.npc.reis.slot." + Z11Ids.REISPLEK).equals(Z11Reizen.slot(p)));
            Questlog.zetVlag(p, Z11Ids.VLAG_BINNEN, true);
            eis(fout, "travel: only that", Z11Reizen.magZien(p) && QuestMotor.reisSlot(p, Z11Ids.REISPLEK) == null);
        } finally {
            herstel(p);
        }
        af(helper, fout);
    }

    /** Places, areas and walls: in the zone (or on its rand), ids zone11_, named, in order, safe where they must be, the anchors every slice needs. */
    @GuhTest(template = "empty", batch = B)
    public static void plekken(GameTestHelper helper) {
        Language taal = Language.getInstance();
        List<String> fout = new ArrayList<>();
        for (Map.Entry<String, BlockPos> e : Z11WereldPlekken.ALLE.entrySet()) {
            BlockPos b = e.getValue();
            VadsrijkZones.Zone zo = VadsrijkZones.zoneVan(b.getX(), b.getY(), b.getZ());
            eis(fout, e.getKey() + " in the zone: " + b.toShortString(), e.getKey().startsWith("zone11_") && b.getY() >= -40 && b.getY() < 320
                    && (zo == VadsrijkZones.Zone.Z11 || Z11Ids.RAND.contains(e.getKey()) && zo == VadsrijkZones.Zone.Z10));
        }
        Set<String> ids = new HashSet<>();
        for (Z11WereldPlekken.Gebied g : Z11WereldPlekken.GEBIEDEN) {
            Gebieden.Gebied k = g.kern();
            eis(fout, g.id() + ": once", ids.add(g.id()));
            eis(fout, g.id() + ": a named area in the levels", g.id().startsWith("zone11_") && Gebieden.van(g.id()) != null && taal.has(g.naamKey())
                    && k.minLevel() >= Z11WereldPlekken.MIN_LEVEL && k.maxLevel() <= Z11WereldPlekken.MAX_LEVEL);
            boolean rustig = List.of(Z11WereldPlekken.Soort.STAD, Z11WereldPlekken.Soort.RUST, Z11WereldPlekken.Soort.LEEG, Z11WereldPlekken.Soort.BAAS).contains(g.soort());
            eis(fout, g.id() + ": safe = no creatures", g.veilig() == rustig && g.stad() == (g.soort() == Z11WereldPlekken.Soort.STAD));
        }
        eis(fout, "the last area is the whole zone", Z11WereldPlekken.GEBIEDEN.get(Z11WereldPlekken.GEBIEDEN.size() - 1).id().equals("zone11_keizerrijk"));
        List<String> nodig = new ArrayList<>(List.of("zone11_kaarskelder", "zone11_uitmond", "zone11_poortvuur", "zone11_land1", "zone11_kudde", "zone11_kammen",
                "zone11_lekke_buis", "zone11_land2", "zone11_grote_pomp", "zone11_kleurkelder", "zone11_stad", "zone11_wachtrijplein", "zone11_stempelpaleis",
                "zone11_stempelkolos", "zone11_laatste_tree", "zone11_trappen", "zone11_kazerne", "zone11_vingerwacht", "zone11_poortkamer", "zone11_burcht",
                "zone11_schaal", "zone11_grauwhoven", "zone11_hongertrappen", "zone11_pluismolen", "zone11_stempelfabriek", "zone11_loket", "zone11_omroeptoren"));
        nodig.addAll(Z11Ids.DORPEN);
        nodig.addAll(Z11Ids.RESTGRAUW);
        nodig.addAll(Z11Ids.POORTEN);
        nodig.addAll(Z11Ids.DOEL_GEBIEDEN);
        for (String id : nodig) {
            eis(fout, "area " + id + " (BOUWPLAN11 1.3, quest goals)", Z11WereldPlekken.gebied(id) != null);
        }
        // the important spots lie in their own area; towns are towns, camps are rest
        for (String id : List.of("zone11_zuchtdorp", "zone11_stilleveen", "zone11_lekke_buis", "zone11_kleurkelder", "zone11_laatste_tree", "zone11_poortkamer",
                "zone11_stempelkolos", "zone11_kaarskelder", "zone11_kudde", "zone11_wachtrijplein", "zone11_huisje_moos", "zone11_laatste_trede")) {
            BlockPos b = a(id);
            Z11WereldPlekken.Gebied g = Z11WereldPlekken.gebied(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5);
            eis(fout, id + " lies in its area: " + (g == null ? "-" : g.id()), g != null && g.id().equals(id));
        }
        for (String id : Z11Ids.KAMPEN) {
            Z11WereldPlekken.Gebied g = Z11WereldPlekken.gebied(id);
            eis(fout, id + ": a rest area", g != null && g.soort() == Z11WereldPlekken.Soort.RUST);
        }
        for (int i = 1; i < Z11Ids.KAMPEN.size(); i++) {
            BlockPos b = a(Z11Ids.KAMPEN.get(i));
            eis(fout, Z11Ids.KAMPEN.get(i) + " in ring " + (i + 1), Z11WereldPlekken.ring(b.getX(), b.getZ()) == i + 1);
        }
        // kern Gebieden: zone 11's areas in front of zone 10's where they overlap, the big rings only in zone 11
        BlockPos z = a("zone11_zuchtdorp"), kk = a("zone11_kaarskelder");
        Gebieden.Gebied k = Gebieden.op(z.getX() + 0.5, z.getY(), z.getZ() + 0.5), kel = Gebieden.op(kk.getX() + 0.5, kk.getY(), kk.getZ() + 0.5);
        eis(fout, "Zuchtdorp is a town in kern Gebieden: " + (k == null ? "-" : k.id()), k != null && k.id().equals("zone11_zuchtdorp") && k.stad());
        eis(fout, "De Kaarskelder before zone 10's areas: " + (kel == null ? "-" : kel.id()), kel != null && kel.id().equals("zone11_kaarskelder"));
        Gebieden.Gebied on = Gebieden.op(5246.5, 76, -2370.5), fl = Gebieden.op(5730.5, 90, -2990.5), l1 = Gebieden.op(6150.5, 92, -2780.5);
        eis(fout, "zone 10 keeps its own areas: " + (on == null ? "-" : on.id()) + " / " + (fl == null ? "-" : fl.id()),
                on != null && on.id().startsWith("zone10_") && fl != null && fl.id().startsWith("zone10_"));
        eis(fout, "land I in kern Gebieden: " + (l1 == null ? "-" : l1.id()), l1 != null && l1.id().equals("zone11_land1") && Gebieden.VORMEN.containsKey("zone11_land1"));
        // the anchors the slices need
        for (String kv : Z11Ids.KAMPVUREN) {
            eis(fout, "campfire " + kv, Z11WereldPlekken.plek("zone11_kampvuur_" + kv.substring(7)) != null);
        }
        List<String> ankers = new ArrayList<>(List.of("zone11_poortkamer", "zone11_raid_ingang", "zone11_finale_ingang", "zone11_burcht", "zone11_schaal", "zone11_grauwhoven",
                "zone11_hongertrappen", "zone11_kazerne", "zone11_vingerwacht", "zone11_grote_pomp", "zone11_stempelkolos", "zone11_pomp_zuid", "zone11_pomp_noord",
                "zone11_pomp_oost", "zone11_kaasgasketels", "zone11_pluismolen", "zone11_stempelfabriek", "zone11_loket", "zone11_omroeptoren", "zone11_uitmond",
                "zone11_grenspoort_buiten"));
        ankers.addAll(Z11Ids.UITKIJK);
        ankers.addAll(Z11Ids.SCHATTEN);
        ankers.addAll(Z11Ids.TERUGPORTALEN);
        ankers.addAll(Z11Ids.POORTEN);
        ankers.addAll(Z11Ids.MUREN);
        ankers.addAll(Z11Stand.SCHAKELAARS.stream().filter(s -> s.startsWith("zone11_moestuin_") || s.startsWith("zone11_offerschaal_")).toList());
        for (String d : Z11Ids.DORPEN) {
            ankers.add("zone11_kelder_" + d.substring(7));
        }
        for (int n = 1; n <= 4; n++) {
            ankers.add("zone11_poort" + n + "_buiten");
        }
        for (String id : ankers) {
            eis(fout, "anchor " + id, Z11WereldPlekken.plek(id) != null);
        }
        for (int n = 1; n <= Z11Ids.BRIEFJES; n++) {
            BlockPos b = Z11WereldPlekken.plek(Z11Ids.briefjeVlag(n));
            int ring = b == null ? -1 : Z11WereldPlekken.ring(b.getX(), b.getZ());
            eis(fout, "briefje " + n + " in ring " + Z11Ids.ringVanBriefje(n) + ": " + ring, b != null && ring == Z11Ids.ringVanBriefje(n));
        }
        // the walls (data) and the Kammen
        eis(fout, "four walls 1..4 with their gates", Z11WereldPlekken.MUREN.size() == 4 && Z11WereldPlekken.MUREN.stream().allMatch(m -> m.poort().equals(Z11Ids.POORTEN.get(m.n() - 1))
                && Math.abs(m.straal() - Z11Ids.MUUR_STRAAL[m.n()]) <= 8 && Z11WereldPlekken.plek(m.poort()) != null && m.top() > m.bodem()));
        for (Z11WereldPlekken.Muur m : Z11WereldPlekken.MUREN) {
            BlockPos g = a(m.poort());
            eis(fout, m.id() + ": its gate on the wall line", Math.abs(Z11WereldPlekken.straal(g.getX(), g.getZ()) - m.straal()) <= m.dik() / 2.0 + m.wiebel() + 4);
        }
        eis(fout, "the Kammen: an outline", Z11WereldPlekken.KAMMEN_X.length >= 3 && Z11WereldPlekken.KAMMEN_VANAF_Y > 100);
        // the copies: far apart, none on another (zone 10's raid and dungeon copy, each other)
        eis(fout, "raid pocket clear of zone 10's", Math.abs(Z11RaidPlekken.X - Z10RaidPlekken.X) > Z11RaidPlekken.RX + Z10RaidPlekken.RX
                || Math.abs(Z11RaidPlekken.Z - Z10RaidPlekken.Z) > Z11RaidPlekken.RZ + Z10RaidPlekken.RZ);
        eis(fout, "finale clear of the raids", (Math.abs(Z11FinalePlekken.Z - Z11RaidPlekken.Z) > Z11FinalePlekken.RZ + Z11RaidPlekken.RZ)
                && (Math.abs(Z11FinalePlekken.Z - Z10RaidPlekken.Z) > Z11FinalePlekken.RZ + Z10RaidPlekken.RZ
                || Math.abs(Z11FinalePlekken.X - Z10RaidPlekken.X) > Z11FinalePlekken.RX + Z10RaidPlekken.RX));
        eis(fout, "finale clear of zone 10's dungeon copy (x 11957..12043)", Z11FinalePlekken.X - Z11FinalePlekken.RX > 12043 && Z11RaidPlekken.X - Z11RaidPlekken.RX > 12043);
        for (int n = 0; n < Z11FinalePlekken.SLOTS; n++) {
            int[] s = Z11FinalePlekken.slot(n);
            eis(fout, "finale slot " + n + " inside the pocket", Z11FinalePlekken.in(s[0] - 160, 100, s[1] - 160) && Z11FinalePlekken.in(s[0] + 160, 100, s[1] + 160));
        }
        for (String id : Z11Ids.TELLERS.keySet()) {
            eis(fout, "teller " + id, id.startsWith("zone11_"));
        }
        af(helper, fout);
    }

    /** The per-player state follows the flags, in three ints, the same after logging out and in; other characters start empty. */
    @GuhTest(template = "empty", batch = B)
    public static void stand(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        List<String> fout = new ArrayList<>();
        try {
            eis(fout, "empty", Z11Stand.van(p).equals(Z11StandPayload.LEEG) && Z11Stand.briefjes(p) == 0 && Z11Stand.land(p) == 1 && !Z11Stand.vrij(p, 1));
            eis(fout, "32 switches at most", Z11Stand.VLAGGEN.size() <= Z11Stand.BIT_BRIEFJES && Z11Stand.SCHAKELAARS.size() <= 32 && Z11Ids.BRIEFJES <= 32);
            eis(fout, "camp of land I", a("zone11_kaarskelder").equals(Z11Stand.kamp(p)));
            List<String> gehoord = new ArrayList<>();
            Z11Stand.VlagHaak haak = (wie, vlag) -> {
                if (wie == p) {
                    gehoord.add(vlag);
                }
            };
            Z11Stand.BIJ_VLAG.add(haak);
            try {
                Z11Stand.zet(p, Z11Ids.ringVrij(1), true);
                Z11Stand.zet(p, Z11Ids.ringVrij(1), true);
                Z11Stand.zet(p, Z11Ids.poortVlag(1), true);
                Z11Stand.zet(p, Z11Ids.VLAG_KEIZER, true);
                Z11Stand.zetBriefje(p, 1, true);
                Z11Stand.zetBriefje(p, 28, true);
                Z11Stand.zetSchakelaar(p, "zone11_offerschaal_10", true);
            } finally {
                Z11Stand.BIJ_VLAG.remove(haak);
            }
            eis(fout, "told once per flag: " + gehoord, gehoord.equals(List.of(Z11Ids.ringVrij(1), Z11Ids.poortVlag(1), Z11Ids.VLAG_KEIZER, Z11Ids.briefjeVlag(1),
                    Z11Ids.briefjeVlag(28), "zone11_offerschaal_10")));
            eis(fout, "flags", Z11Stand.vrij(p, 1) && !Z11Stand.vrij(p, 2) && Z11Stand.poortOpen(p, 1) && Z11Stand.vlag(p, Z11Ids.VLAG_KEIZER)
                    && Questlog.vlag(p, "zone11_ring1_vrij") && Questlog.vlag(p, Vahoegje.VLAG_KEIZER));
            eis(fout, "land II open: its camp", Z11Stand.land(p) == 2 && a("zone11_lekke_buis").equals(Z11Stand.kamp(p)));
            eis(fout, "briefjes", Z11Stand.briefje(p, 1) && Z11Stand.briefje(p, 28) && !Z11Stand.briefje(p, 2) && Z11Stand.briefjes(p) == 2);
            eis(fout, "switches", Z11Stand.schakelaar(p, "zone11_offerschaal_10") && !Z11Stand.schakelaar(p, "zone11_offerschaal_1"));
            boolean fout29 = false;
            try {
                Z11Stand.zetBriefje(p, 29, true);
            } catch (IllegalArgumentException e) {
                fout29 = true;
            }
            boolean foutVlag = false;
            try {
                Z11Stand.zet(p, "zone11_bestaat_niet", true);
            } catch (IllegalArgumentException e) {
                foutVlag = true;
            }
            eis(fout, "no 29th briefje, no unknown flag", fout29 && foutVlag);
            eis(fout, "sent only when changed", !Z11Stand.stuur(p, false) && Z11Stand.stuur(p, true));
            klaar(p, Z11Ids.HOOFD.get(10));
            eis(fout, "hq11 done shows the briefjes (noticed)", Z11Stand.stuur(p, false) && (Z11Stand.van(p).vlaggen() >> Z11Stand.BIT_BRIEFJES & 1) == 1);
            Z11Stand.zet(p, Z11Ids.poortVlag(2), true);
            Z11Stand.zet(p, Z11Ids.poortVlag(3), true);
            eis(fout, "land IV open: its camp", Z11Stand.land(p) == 4 && a("zone11_laatste_tree").equals(Z11Stand.kamp(p)));
            Z11StandPayload s = Z11Stand.van(p);
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            Z11StandPayload.STREAM_CODEC.encode(buf, s);
            eis(fout, "three ints over the line", buf.readableBytes() == 12 && Z11StandPayload.STREAM_CODEC.decode(buf).equals(s));
            CompoundTag npc = Spelers.data(p).extra.get(Questlog.SLICE).copy();   // (what is saved)
            Questlog.wisAlles(p);
            eis(fout, "another character: empty", Z11Stand.van(p).equals(Z11StandPayload.LEEG));
            Spelers.data(p).extra.put(Questlog.SLICE, npc);
            eis(fout, "logged in again: the same picture", Z11Stand.van(p).equals(s));
            Z11Stand.Client.zet(s);
            eis(fout, "client", Z11Stand.Client.vrij(1) && !Z11Stand.Client.vrij(2) && Z11Stand.Client.keizerVerslagen() && Z11Stand.Client.briefje(28)
                    && Z11Stand.Client.briefjesZichtbaar() && Z11Stand.Client.schakelaar("zone11_offerschaal_10") && Z11Stand.Client.land() == 4);
            Z11Stand.Client.zet(Z11StandPayload.LEEG);
        } finally {
            herstel(p);
        }
        af(helper, fout);
    }

    /** The walls per player: every gate shut until its own flag (in order), the land behind it too, the ceiling until the wings, never for others. */
    @GuhTest(template = "empty", batch = B)
    public static void muren(GameTestHelper helper) {
        ServerPlayer p = speler(helper), ander = speler(helper);
        ServerLevel sl = helper.getLevel();
        List<String> fout = new ArrayList<>();
        try {
            poort(11);
            for (String id : List.of("zone11_poort1", "zone11_poort2", "zone11_poort3", "zone11_poort4", "zone11_achter_muur1", "zone11_achter_muur2", "zone11_achter_muur3",
                    "zone11_achter_muur4", "zone11_schaal", "zone11_balkon", "zone11_plafond1", "zone11_plafond2", "zone11_plafond3", "zone11_kust1", "zone11_kust2",
                    "zone11_kust3", "zone11_kammen", "zone11_grenspoort")) {
                Z11Deuren.Deur d = Z11Deuren.van(id);
                eis(fout, "row " + id, d != null && d.perSpeler() && !d.uit().isEmpty() && Language.getInstance().has("vadsrijk.indeling.barriere." + d.tekst()));
                if (d != null) {
                    for (BlockPos u : d.uit()) {
                        eis(fout, id + ": its way out is outside it", !d.bevat(u.getX() + 0.5, u.getY() + 0.5, u.getZ() + 0.5));
                    }
                }
            }
            String[] achter = {"", "zone11_lekke_buis", "zone11_wachtrijplein", "zone11_laatste_tree", "zone11_poortkamer"};
            for (int n = 1; n <= 4; n++) {
                BlockPos g = a(Z11Ids.poortVlag(n)), b = a(achter[n]);
                double gx = g.getX() + 0.5, gy = g.getY() + 1, gz = g.getZ() + 0.5;
                Z11Deuren.Deur d = Z11Deuren.dichtVoor(p, gx, gy, gz);
                eis(fout, "gate " + n + ": shut for him (" + (d == null ? "-" : d.id()) + ")", d != null && d.id().equals(Z11Ids.poortVlag(n)));
                eis(fout, "behind wall " + n + ": shut for him", Z11Deuren.dichtVoor(p, b.getX() + 0.5, b.getY() + 1, b.getZ() + 0.5) != null);
                Barrieres.zetLaatstVrij(p, null);
                p.snapTo(gx, gy, gz);
                eis(fout, "gate " + n + ": put out", Barrieres.controleer(sl, p, 4) && Z11Deuren.dichtVoor(p, p.getX(), p.getY(), p.getZ()) == null);
                Questlog.zetVlag(p, Z11Ids.poortVlag(n), true);
                eis(fout, "gate " + n + ": open for him now", Z11Deuren.dichtVoor(p, gx, gy, gz) == null && (n == 4
                        || Z11Deuren.dichtVoor(p, b.getX() + 0.5, b.getY() + 1, b.getZ() + 0.5) == null));
                eis(fout, "gate " + n + ": still shut for another", Z11Deuren.dichtVoor(ander, gx, gy, gz) != null);
            }
            BlockPos poort4 = a("zone11_poortkamer");
            eis(fout, "De Poortkamer open with the Duim", Z11Deuren.dichtVoor(p, poort4.getX() + 0.5, poort4.getY() + 1, poort4.getZ() + 0.5) == null);
            // the Schaal and the balcony: only after the own finale
            BlockPos balkon = a("zone11_troonbalkon");
            eis(fout, "the Schaal and the balcony shut", Z11Deuren.dichtVoor(p, Z11Ids.MIDDEN_X + 0.5, 100, Z11Ids.MIDDEN_Z + 0.5) != null
                    && Z11Deuren.dichtVoor(p, balkon.getX() + 0.5, balkon.getY() + 1, balkon.getZ() + 0.5) != null);
            Questlog.zetVlag(p, Z11Ids.VLAG_SCHAAL_VOL, true);
            eis(fout, "after the finale open", Z11Deuren.dichtVoor(p, Z11Ids.MIDDEN_X + 0.5, 100, Z11Ids.MIDDEN_Z + 0.5) == null
                    && Z11Deuren.dichtVoor(p, balkon.getX() + 0.5, balkon.getY() + 1, balkon.getZ() + 0.5) == null);
            // the ceiling over wall 1: shut even with every gate, open with the wings
            BlockPos g1 = a("zone11_poort1");
            Z11WereldPlekken.Muur m1 = Z11WereldPlekken.muur(1);
            double cy = m1.top() + 6;
            eis(fout, "the ceiling: shut with every gate open", Z11Deuren.dichtVoor(p, g1.getX() + 0.5, cy, g1.getZ() + 0.5) != null);
            Questlog.zetVlag(p, Z11Ids.VLAG_VLEUGELS_VASTELAND, true);
            eis(fout, "the ceiling: gone with the wings", Z11Deuren.dichtVoor(p, g1.getX() + 0.5, cy, g1.getZ() + 0.5) == null);
            eis(fout, "the ceiling: still there for another", Z11Deuren.dichtVoor(ander, g1.getX() + 0.5, cy, g1.getZ() + 0.5) != null);
            // the water round a wall end
            for (Z11WereldPlekken.Muur m : Z11WereldPlekken.MUREN) {
                for (int[] k : m.koppen()) {
                    Z11Deuren.Deur d = Z11Deuren.dichtVoor(ander, k[0] + 0.5, 63, k[1] + 0.5);
                    eis(fout, m.id() + ": the water at its end " + k[0] + "," + k[1] + " shut (" + (d == null ? "-" : d.id()) + ")", d != null);
                    eis(fout, m.id() + ": open with its gate", Z11Deuren.dichtVoor(p, k[0] + 0.5, 63, k[1] + 0.5) == null);
                }
            }
            // De Grauwe Kammen: for nobody, not even with everything
            int kx = (Z11WereldPlekken.KAMMEN_X[0] + Z11WereldPlekken.KAMMEN_X[1]) / 2 + 20, kz = Z11WereldPlekken.KAMMEN_Z[0] + 120;
            eis(fout, "the Kammen: shut above " + Z11WereldPlekken.KAMMEN_VANAF_Y + " for everyone", Z11WereldPlekken.inKammen(kx, kz)
                    && Z11Deuren.dichtVoor(p, kx + 0.5, Z11WereldPlekken.KAMMEN_VANAF_Y + 10, kz + 0.5) != null
                    && Z11Deuren.dichtVoor(p, kx + 0.5, Z11WereldPlekken.KAMMEN_VANAF_Y - 10, kz + 0.5) == null);
            // the great doors of De Grenspoort: their slab with zone10_poort_open, the cat flap stays zone 10's own door
            double[] deur = Z10Poort.w((Z10Poort.DA0 + Z10Poort.DA1) / 2, 15);
            eis(fout, "the great doors shut without the four rings", Z11Deuren.dichtVoor(ander, deur[0], Z10Poort.Y0 + 2, deur[1]) != null);
            Questlog.zetVlag(ander, Z10Ids.VLAG_POORT, true);
            eis(fout, "the great doors open with zone10_poort_open", Z11Deuren.dichtVoor(ander, deur[0], Z10Poort.Y0 + 2, deur[1]) == null);
            BlockPos luik = Z11WereldPlekken.plek("zone11_grenspoort_buiten") == null ? null : nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken.plek("zone10_kattenluik");
            Z11Deuren.Deur gp = Z11Deuren.van("zone11_grenspoort");
            eis(fout, "the cat flap is not in the slab row", luik == null || gp == null || !gp.bevat(luik.getX() + 0.5, luik.getY() + 1, luik.getZ() + 0.5));
            // back to where he was
            Vec3 terug = new Vec3(a("zone11_poort1_buiten").getX() + 0.5, a("zone11_poort1_buiten").getY(), a("zone11_poort1_buiten").getZ() + 0.5);
            Questlog.wisAlles(ander);
            Barrieres.zetLaatstVrij(ander, terug);
            BlockPos lb = a("zone11_lekke_buis");
            ander.snapTo(lb.getX() + 0.5, lb.getY() + 1, lb.getZ() + 0.5);
            eis(fout, "back to where he was", Barrieres.controleer(sl, ander, 4) && ander.position().distanceTo(terug) < 0.1);
        } finally {
            herstel(ander);
            herstel(p);
        }
        af(helper, fout);
    }

    /** The shared strings agree with each other and with every zone-11 quest there is; nothing is called z11_; no long dashes. */
    @GuhTest(template = "empty", batch = B)
    public static void ids(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        eis(fout, "18 main, 41 side, 59 distinct", Z11Ids.HOOFD.size() == 18 && Z11Ids.ZIJ.size() == 41 && Z11Ids.QUESTS.stream().distinct().count() == 59);
        eis(fout, "side quests per ring 10/10/11/6 + 4", Z11Ids.ZIJ.stream().filter(q -> q.startsWith("zone11_na_")).count() == 4
                && Z11Ids.ZIJ.stream().filter(q -> Z11Ids.ringVanZij(q) == 4).count() == 6 && Z11Ids.ZIJ.stream().filter(q -> Z11Ids.ringVanZij(q) == 3).count() == 10
                && Z11Ids.ZIJ.stream().filter(q -> q.startsWith("zone11_rq_")).count() == 3);
        eis(fout, "9 campfires, 8 lookouts, 5 treasures, 4 secrets, 5 letters, 4 games, 4 camps, 4 back portals", Z11Ids.KAMPVUREN.size() == 9 && Z11Ids.UITKIJK.size() == 8
                && Z11Ids.SCHATTEN.size() == 5 && Z11Ids.GEHEIMEN.size() == 4 && Z11Ids.BRIEVEN.size() == 5 && Z11Ids.SPELEN.size() == 4 && Z11Ids.KAMPEN.size() == 4
                && Z11Ids.TERUGPORTALEN.size() == 4);
        eis(fout, "7 Uitgeholden, 5 Mika's, 4 field bosses, 3 raid bosses, 4 raid parts, 4 finale phases, 5 pets, 3 + 3 mounts", Z11Ids.WEZENS.size() == 7
                && Z11Ids.MIKAS.size() == 5 && Z11Ids.VELDBAZEN.size() == 4 && Z11Ids.RAID_BAZEN.size() == 3 && Z11Ids.RAID_DELEN.size() == 4
                && Z11Ids.FINALE_FASEN.size() == 4 && Z11Ids.HUISDIEREN.size() == 5 && Z11Ids.RIJDIEREN.size() == 3 && Z11Ids.RIJDIEREN_B.size() == 3);
        eis(fout, "20 titles, distinct", Z11Ids.TITELS.size() == 20 && Z11Ids.TITELS.stream().distinct().count() == 20);
        eis(fout, "melds distinct", Z11Ids.MELDINGEN.stream().distinct().count() == Z11Ids.MELDINGEN.size()
                && Z11Ids.SPELMELDINGEN.stream().distinct().count() == Z11Ids.SPELMELDINGEN.size()
                && Z11Ids.SPELEN.stream().allMatch(s -> Z11Ids.SPELMELDINGEN.contains(s + ":gespeeld") && Z11Ids.SPELMELDINGEN.contains(s + ":ster")));
        eis(fout, "the melds of VERHAAL11 15", Z11Ids.MELDINGEN.containsAll(List.of("kelderlampje", "holle_guh", "ring1", "ring4", "koek", "wie_wil_er_nog", "vleugels", "bloeiwegen")));
        eis(fout, "28 briefjes, 7 per ring", Z11Ids.BRIEFJES == 28 && Z11Ids.ringVanBriefje(1) == 1 && Z11Ids.ringVanBriefje(7) == 1 && Z11Ids.ringVanBriefje(8) == 2
                && Z11Ids.ringVanBriefje(28) == 4);
        eis(fout, "the four rings are the Keizersringen", Keizersringen.VINGERS.containsAll(Z11Ids.RINGEN) && Z11Ids.RINGEN.size() == 4);
        eis(fout, "walls 620/440/290/150", Z11Ids.MUUR_STRAAL[1] == 620 && Z11Ids.MUUR_STRAAL[2] == 440 && Z11Ids.MUUR_STRAAL[3] == 290 && Z11Ids.MUUR_STRAAL[4] == 150);
        eis(fout, "scenes distinct, with the rings and the waves", Z11Ids.SCENES.stream().distinct().count() == Z11Ids.SCENES.size()
                && Z11Ids.SCENES.containsAll(List.of("ringpoort1", "ringpoort4", "grauw_weg_1", "grauw_weg_4", "troonzaal11_1", "troonzaal11_4", "vleugels", "aftiteling")));
        List<String> alle = new ArrayList<>(Z11Ids.alleIds());
        alle.addAll(Z11WereldPlekken.ALLE.keySet());
        Z11WereldPlekken.GEBIEDEN.forEach(g -> alle.add(g.id()));
        Z11Deuren.alle().forEach(d -> alle.add(d.id()));
        alle.addAll(Z11Stand.SCHAKELAARS);
        for (String id : alle) {
            eis(fout, id + ": zone11_ and zone 11", id.startsWith("zone11_") && ZoneBoeken.zoneVan(id) == 11);
        }
        for (String s : List.of(Z11Ids.GEEFMANDJE, Z11Ids.PLUISKOEK)) {
            eis(fout, s + ": vr_zone11_", s.startsWith("vr_zone11_") && ZoneBoeken.zoneVan(s.substring(3)) == 11);
        }
        for (String id : Z11Ids.QUESTS) {
            eis(fout, id + ": its own number", id.matches("zone11_(hq(0[1-9]|1[0-8])|r[1-4]_([1-9]|10)|rq|na_[1-4])_[a-z0-9_]+"));
        }
        for (Quest q : Quests.alle().values()) {
            if (ZoneBoeken.zoneVan(q.id()) != 11) {
                continue;
            }
            eis(fout, q.id() + " is in Z11Ids", Z11Ids.QUESTS.contains(q.id()));
            eis(fout, q.id() + ": main line iff HOOFD", q.hoofd() == Z11Ids.HOOFD.contains(q.id()));
            eis(fout, q.id() + ": asks only zones 10 and 11: " + q.na(), q.na().stream().allMatch(x -> ZoneBoeken.zoneVan(x) == 11 || ZoneBoeken.zoneVan(x) == 10
                    || x.startsWith("@")));
            for (Quest.Doel d : q.doelen()) {
                eis(fout, q.id() + ": asks a level", d.type() != Quest.Doel.Type.LEVEL);
                if (d.type() == Quest.Doel.Type.MELD) {
                    String m = d.doel();
                    eis(fout, q.id() + ": meld " + m, m.startsWith(Z11Ids.MELD + ":") && Z11Ids.MELDINGEN.contains(m.substring(Z11Ids.MELD.length() + 1))
                            || m.startsWith(Z11Ids.MELD_SPEL + ":") && Z11Ids.SPELMELDINGEN.contains(m.substring(Z11Ids.MELD_SPEL.length() + 1))
                            || !m.startsWith("zone11"));
                }
            }
        }
        Language.getInstance().getLanguageData().forEach((k, v) -> {
            if (k.contains("z11_") && !k.contains("z11_slijmgel") || k.contains("vr_z11") || k.startsWith("vadsrijk.z11") || k.contains("z11raid")) {
                fout.add(k + ": a z11 key (zone 1 owns z11_slijmgel; zone 11 writes zone11_)");
            }
            if (k.contains("zone11") || k.contains("keizerrijk")) {
                eis(fout, k + ": a long dash", v.indexOf(0x2014) < 0 && v.indexOf(0x2013) < 0);
            }
        });
        af(helper, fout);
    }
}
