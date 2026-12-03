package nl.juiced.guhs.feature.vadsrijk.zone9;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.MapColor;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPlekken;
import nl.juiced.guhs.feature.vadsrijk.ambacht.PiepHaken;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Zone7Haken;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidPlan;
import nl.juiced.guhs.feature.vadsrijk.indeling.Barrieres;
import nl.juiced.guhs.feature.vadsrijk.indeling.Continent;
import nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.kern.Gebieden;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.npc.Reiskaart;
import nl.juiced.guhs.feature.vadsrijk.party.Wachtrijen;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.NiemandslandBoek;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken;
import nl.juiced.guhs.feature.vadsrijk.wereld.Terugkeer;
import nl.juiced.guhs.feature.vadsrijk.zone9.verhaal.Z9Reizen;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9Blokken;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortConfig;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * z9-contract: zone 9 in the tables where it differs from zone 8 (the general loop is {@code Z8ContractGameTests.zonetabellen}, which
 * reads {@link #WACHT} for zone 9), zone 9 shut as long as the server has not opened it, its places, the per-player state, the paper
 * blocks and the shared strings. Run: {@code runGameTestServer -Pgt=Z9Contract}.
 */
public class Z9ContractGameTests {
    private static final String B = "z9_contract";
    /** Nothing of zone 9 is still to come. */
    public static final Set<String> WACHT = Set.of();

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

    /** The rows of zone 9 that no loop checks. */
    @GuhTest(template = "empty", batch = B)
    public static void tabellen(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        Language taal = Language.getInstance();
        List<String> fout = new ArrayList<>();
        try {
            poort(9);
            eis(fout, "gate", ZonePoort.MAX_ZONE >= 9 && ZonePoort.zoneTop(9) == 86 && ZonePoort.plekZone("opengeslagen_boek") == 9 && ZonePoort.zoneId("z9") == 9);
            eis(fout, "hub", Z9WereldPlekken.BOEKENLEGGER.equals(Terugkeer.hubVan(9)));
            eis(fout, "continent", Continent.op(5994, 69, -984));
            p.snapTo(5994.5, 69, -983.5);
            eis(fout, "raid queue: the nearest raid, not silently z6", "z8".equals(Wachtrijen.welk(p, "")));
            eis(fout, "pool falls back to a lower zone", ZonePools.ZONES >= 9 && ZonePools.voorZone(9, null).size() >= 10);
            eis(fout, "craft spots", Z9WereldPlekken.BOEKENLEGGER.equals(AmbachtPlekken.plek(9, "z9_boekenlegger")) && AmbachtPlekken.plek(9, "z8_driesprong") == null);
            eis(fout, "craft page", taal.has("vadsrijk.ambacht.boek.cat.plekken.9"));
            eis(fout, "cores + teachers", Zone7Haken.zone7Baas("vr_z9_baas_wolf") && Zone7Haken.werkplaats("z9_leermeester_naaien"));
            Set<Integer> vakken = new java.util.HashSet<>();
            for (int z = 1; z <= 9; z++) {
                eis(fout, "craft screen block " + z, PiepHaken.vak(z, true) == z - 1 && vakken.add(PiepHaken.vak(z, true)));
            }
            eis(fout, "craft screen: the Paradise never on a zone's block", vakken.add(PiepHaken.vak(PiepHaken.ZONE, true)) && PiepHaken.vak(PiepHaken.ZONE, true) == 9
                    && PiepHaken.vak(PiepHaken.ZONE, false) == 7);
            eis(fout, "music", "z9_bigguhs".equals(id(GeluidPlan.streekOp(5787, 102, -1258))) && "z9_boek".equals(id(GeluidPlan.streekOp(5600, 70, -1600))));   // (z9-leven: every area has its own streek)
            eis(fout, "boss theme (the general one until the leven slice adds it)", List.of("wolf", "algemeen").contains(GeluidPlan.baasThema("vr_z9_baas_wolf")));
            eis(fout, "no no-man's-land page 9", !NiemandslandBoek.paginas().contains(9));
            eis(fout, "quest numbers", ZoneBoeken.zoneVan("z9_vl1_gered") == 9);
            for (int i = 1; i <= 4; i++) {
                eis(fout, "sign line " + i, taal.has("vadsrijk.vasteland.bord.s." + i) && !taal.getOrDefault("vadsrijk.vasteland.bord.s." + i).matches(".*(Kleine zone|Boek|sprook).*"));
            }
        } finally {
            herstel(p);
        }
        af(helper, fout);
    }

    private static String id(GeluidPlan.Streek s) {
        return s == null ? null : s.id();
    }

    /** openZones 7 and 8: the book does not exist for anyone, nothing that was playable changes; openZones 9: all of it is open land. */
    @GuhTest(template = "empty", batch = B)
    public static void dichtEnOpen(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        ServerLevel sl = helper.getLevel();
        List<String> fout = new ArrayList<>();
        int[][] rand = {{5640, -1250}, {6240, -1250}, {5940, -1480}, {5940, -1020}, {5994, -984}, {5812, -868}, {5952, -1492}, {6330, -1000}};
        try {
            for (int open : new int[] {7, 8}) {
                poort(open);
                for (Z9WereldPlekken.Sprookje s : Z9WereldPlekken.SPROOKJES) {
                    eis(fout, open + ": closed: " + s.sleutel(), !Barrieres.vrij(s.x(), s.y(), s.z()) && GrauweNevel.diepte(s.x(), s.z()) < 0);
                }
                eis(fout, open + ": closed by the server", ZonePoort.zoneOp(5994.5, 69, -983.5) == 9 && ZonePoort.serverDicht(p, 9) && !ZonePoort.alleOpen());
                Questlog.zetVlag(p, Z9Ids.VLAG_BOEKENLEGGER, true);
                eis(fout, open + ": nothing on the travel map", Reiskaart.bouw(p).plekken().stream().noneMatch(x -> x.id().equals("opengeslagen_boek"))
                        && Reiskaart.namen(p).stream().noneMatch(x -> x.zone() == 9) && !QuestMotor.reisDoelen(p, "kapitein").contains("opengeslagen_boek"));
                eis(fout, open + ": the travel line is shut", QuestMotor.reisSlot(p, "opengeslagen_boek") != null);
                eis(fout, open + ": no book page", !zichtbaar(p, "zone9"));
                // the bits of the box that are playable now (zone 8's margin): no name of the book, and free ground
                for (int x = 5568; x <= 6335; x += 8) {
                    for (int z = -1664; z <= -833; z += 8) {
                        if (GrauweNevel.diepte(x, z) >= 0) {
                            Gebieden.Gebied g = Gebieden.op(x, 70, z);
                            eis(fout, open + ": name shown at " + x + "," + z + ": " + g, g == null || !g.id().startsWith("z9_"));
                            eis(fout, open + ": gate pushes at " + x + "," + z, ZonePoort.zoneOp(x + 0.5, 70, z + 0.5) == 0);
                        }
                    }
                }
                eis(fout, open + ": music", GeluidPlan.streekOp(5700, 70, -850) == null || !id(GeluidPlan.streekOp(5700, 70, -850)).startsWith("z9"));
            }
            int paal8 = NiemandslandBoek.dichtsteZone(5859, -1665), vuur8 = NiemandslandBoek.dichtsteZone(5788, -1786);
            poort(9);
            for (Z9WereldPlekken.Sprookje s : Z9WereldPlekken.SPROOKJES) {
                eis(fout, "open: " + s.sleutel(), Barrieres.vrij(s.x(), s.y(), s.z()) && GrauweNevel.diepte(s.x(), s.z()) > 0);
            }
            for (int[] r : rand) {
                eis(fout, "open: " + r[0] + "," + r[1] + " (" + Barrieres.soort(r[0], 70, r[1], false) + ")", Barrieres.vrij(r[0], 70, r[1]));
            }
            for (int x = 5568; x <= 5823; x += 5) {   // no mist on the border with zone 8
                for (int z = -860; z <= -800; z += 5) {
                    eis(fout, "mist on the border at " + x + "," + z, GrauweNevel.diepte(x, z) >= 20);
                }
            }
            eis(fout, "the ring and the land to the north stay closed", !Barrieres.vrij(4950, 224, -1774) && !Barrieres.vrij(5788, 77, -1786));
            eis(fout, "the Kleinweg's things stay on their page", NiemandslandBoek.dichtsteZone(5859, -1665) == paal8 && NiemandslandBoek.dichtsteZone(5788, -1786) == vuur8);
            eis(fout, "all open (up to 9; z10: zone 10 stays closed)", !ZonePoort.serverDicht(p, 9) && ZonePoort.alleOpen() == (ZonePoort.MAX_ZONE == 9));
            klaar(p, Z9Ids.NA);
            ZonePoort.zetHoogste(p, 6);
            Questlog.zetVlag(p, Z9Ids.VLAG_BOEKENLEGGER, false);
            eis(fout, "its door is the continent's", !ZonePoort.dicht(p, 9));
            eis(fout, "shown, not travelled to", zichtbaar(p, "zone9") && Reiskaart.bouw(p).plekken().stream().anyMatch(x -> x.id().equals("opengeslagen_boek"))
                    && !Z9Reizen.magZien(p) && "vadsrijk.npc.reis.slot.opengeslagen_boek".equals(Z9Reizen.slot(p)));
            Questlog.zetVlag(p, Z9Ids.VLAG_BOEKENLEGGER, true);
            eis(fout, "travel: only that", Z9Reizen.magZien(p) && QuestMotor.reisSlot(p, "opengeslagen_boek") == null);
            p.snapTo(5994.5, 69, -983.5);
            ZonePoort.zetLaatstOpen(p, null);
            eis(fout, "pushed back", !ZonePoort.controleer(sl, p, 2));
        } finally {
            herstel(p);
        }
        af(helper, fout);
    }

    /** Areas and spots: in the box, named, every tale its own, the circles apart, the hunting ground wild, one town. */
    @GuhTest(template = "empty", batch = B)
    public static void plekken(GameTestHelper helper) {
        Language taal = Language.getInstance();
        List<String> fout = new ArrayList<>();
        for (Map.Entry<String, BlockPos> e : Z9WereldPlekken.ALLE.entrySet()) {
            BlockPos b = e.getValue();
            eis(fout, e.getKey() + " in the box: " + b.toShortString(), e.getKey().startsWith("z9_")
                    && VadsrijkZones.zoneVan(b.getX(), b.getY(), b.getZ()) == VadsrijkZones.Zone.Z9);
        }
        for (Z9WereldPlekken.Gebied g : Z9WereldPlekken.GEBIEDEN) {
            eis(fout, g.id() + ": a named area in the box", Gebieden.van(g.id()) != null && taal.has(g.naamKey()) && g.kern().minLevel() >= 79 && g.kern().maxLevel() <= 86
                    && VadsrijkZones.Zone.Z9.inVak(g.kern().minX(), g.kern().minZ()) && VadsrijkZones.Zone.Z9.inVak(g.kern().maxX(), g.kern().maxZ()));
            eis(fout, g.id() + ": town", g.stad() == g.id().equals("z9_boekenlegger"));
        }
        List<Z9WereldPlekken.Sprookje> t = Z9WereldPlekken.SPROOKJES;
        eis(fout, "thirteen, in Z9Ids order", t.stream().map(Z9WereldPlekken.Sprookje::sleutel).toList().equals(Z9Ids.SPROOKJES));
        for (int i = 0; i < t.size(); i++) {
            Z9WereldPlekken.Sprookje s = t.get(i);
            eis(fout, s.sleutel() + ": number", s.nr() == i + 1);
            Z9WereldPlekken.Gebied g = Z9WereldPlekken.gebied(s.x(), s.z());
            eis(fout, s.sleutel() + ": its own area in the middle: " + (g == null ? "-" : g.id()), g != null && g.id().equals(s.gebied()) && g.veilig());
            eis(fout, s.sleutel() + ": safe", Z9WereldPlekken.veilig(s.x(), s.z()));
            for (int j = 0; j < i; j++) {
                Z9WereldPlekken.Sprookje o = t.get(j);
                if (s.straal() > 0 && o.straal() > 0) {
                    eis(fout, s.sleutel() + " and " + o.sleutel() + " overlap", Math.hypot(s.x() - o.x(), s.z() - o.z()) > s.straal() + o.straal() + 8);
                }
            }
            for (String a : List.of("slotbord", "decor")) {
                eis(fout, s.sleutel() + ": anchor " + a, Z9WereldPlekken.plek(String.format("z9_%02d_%s", s.nr(), a)) != null);
            }
        }
        // what the creatures need: these areas exist, are wild and have room outside the circles
        for (String id : List.of("z9_haag", "z9_links", "z9_rechts", "z9_linkerrand", "z9_rechterrand", "z9_vouw", "z9_inkt")) {
            int n = 0;
            for (int x = 5568; x <= 6335; x += 4) {
                for (int z = -1664; z <= -833; z += 4) {
                    Z9WereldPlekken.Gebied g = Z9WereldPlekken.gebied(x, z);
                    if (g != null && g.id().equals(id) && Z9WereldPlekken.sprookje(x, z, 8) == null) {
                        eis(fout, id + " is wild", !g.veilig() && !g.stad());
                        n++;
                    }
                }
            }
            eis(fout, id + ": room to hunt: " + n, n >= 100);
        }
        for (String id : Z9Ids.TELLERS.keySet()) {
            eis(fout, "teller " + id, id.startsWith("z9_"));
        }
        af(helper, fout);
    }

    /** The per-player state follows the flags, in two ints, the same after logging out and in; other characters start empty. */
    @GuhTest(template = "empty", batch = B)
    public static void stand(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        List<String> fout = new ArrayList<>();
        try {
            Questlog.wisAlles(p);
            eis(fout, "empty", Z9Stand.van(p).equals(new Z9StandPayload(0, 0)) && Z9Stand.aantal(p) == 0 && !Z9Stand.alle(p));
            int[] gehoord = {0};
            Z9Stand.SlotHaak haak = (wie, i) -> gehoord[0] += wie == p ? 1 << i : 0;
            Z9Stand.BIJ_SLOT.add(haak);
            try {
                Z9Stand.zetSlot(p, "toren", true);
                Z9Stand.zetSlot(p, "repel", true);
                Z9Stand.zetSlot(p, "repel", true);
            } finally {
                Z9Stand.BIJ_SLOT.remove(haak);
            }
            eis(fout, "told once per line: " + gehoord[0], gehoord[0] == (1 | 1 << 12));
            eis(fout, "two lines", Z9Stand.slot(p, 0) && Z9Stand.slot(p, "repel") && !Z9Stand.slot(p, 5) && Z9Stand.aantal(p) == 2 && Questlog.vlag(p, "z9_slot_toren"));
            Z9Stand.zetStrook(p, 1, true);
            Z9Stand.zetStrook(p, 32, true);
            eis(fout, "strips 1 and 32", Z9Stand.strook(p, 1) && Z9Stand.strook(p, 32) && !Z9Stand.strook(p, 31) && Z9Stand.strookjes(p) == 2);
            eis(fout, "sent only when changed", !Z9Stand.stuur(p, false) && Z9Stand.stuur(p, true));
            klaar(p, "z9_bi3_vierde");
            Questlog.zetVlag(p, Z9Ids.VLAG_DOORN, true);
            eis(fout, "a changed flag is noticed", Z9Stand.stuur(p, false));
            for (String s : Z9Ids.SPROOKJES) {
                Z9Stand.zetSlot(p, s, true);
            }
            Z9Stand.zetEzelsoor(p, true);
            eis(fout, "all", Z9Stand.alle(p) && Z9Stand.ezelsoor(p));
            Z9StandPayload s = Z9Stand.van(p);
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            Z9StandPayload.STREAM_CODEC.encode(buf, s);
            eis(fout, "two ints over the line", buf.readableBytes() == 8 && Z9StandPayload.STREAM_CODEC.decode(buf).equals(s));
            CompoundTag npc = Spelers.data(p).extra.get(Questlog.SLICE).copy();   // (what is saved)
            Questlog.wisAlles(p);
            eis(fout, "another character: empty", Z9Stand.van(p).equals(new Z9StandPayload(0, 0)));
            Spelers.data(p).extra.put(Questlog.SLICE, npc);
            eis(fout, "logged in again: the same picture", Z9Stand.van(p).equals(s));
            Z9Stand.Client.zet(s);
            eis(fout, "client", Z9Stand.Client.slot(12) && Z9Stand.Client.alle() && Z9Stand.Client.ezelsoor() && Z9Stand.Client.strook(32) && !Z9Stand.Client.strook(2)
                    && Z9Stand.Client.doornGevonden() && Z9Stand.Client.vierdeHuis());
            Z9Stand.Client.zet(new Z9StandPayload(0, 0));
        } finally {
            herstel(p);
        }
        af(helper, fout);
    }

    /** The paper blocks: states, shapes, plants on the full blocks only, drops, map colours, names. */
    @GuhTest(template = "empty", batch = B)
    public static void papierblokken(GameTestHelper helper) {
        Language taal = Language.getInstance();
        List<String> fout = new ArrayList<>();
        ServerLevel sl = helper.getLevel();
        int kleuren = Z9Blokken.Kleur.values().length;
        eis(fout, "eight colours", kleuren == 8);
        Map<Block, Integer> staten = Map.of(Z9Blokken.PAPIERGRAS.get(), 8, Z9Blokken.PAPIERGRAS_PLAAT.get(), 48, Z9Blokken.INKTLETTER.get(), 2, Z9Blokken.INKTLETTER_PLAAT.get(), 12,
                Z9Blokken.PAPIER.get(), 3, Z9Blokken.PAPIER_PLAAT.get(), 6, Z9Blokken.SPRIETPLAAT.get(), 16, Z9Blokken.SPRIET.get(), 8, Z9Blokken.LINT.get(), 1, Z9Blokken.LINT_PLAAT.get(), 6);
        eis(fout, "ten blocks", staten.size() == Z9Blokken.ALLE.size());
        for (var h : Z9Blokken.ALLE) {
            Block b = h.get();
            String id = BuiltInRegistries.BLOCK.getKey(b).getPath();
            eis(fout, id + ": id", id.startsWith("vr_z9_"));
            eis(fout, id + ": states " + b.getStateDefinition().getPossibleStates().size(), b.getStateDefinition().getPossibleStates().size() == staten.get(b));
            eis(fout, id + ": item + name", b.asItem() != Items.AIR && taal.has("block.guhs." + id));
            eis(fout, id + ": loot", sl.getServer().reloadableRegistries().getLootTable(b.getLootTable().orElseThrow()) != net.minecraft.world.level.storage.loot.LootTable.EMPTY);
        }
        BlockPos grond = helper.absolutePos(new BlockPos(1, 1, 1)), boven = grond.above();
        BlockState bloem = Blocks.POPPY.defaultBlockState(), spriet = Z9Blokken.SPRIET.get().defaultBlockState();
        for (var h : List.of(Z9Blokken.PAPIERGRAS, Z9Blokken.INKTLETTER, Z9Blokken.PAPIER)) {
            sl.setBlockAndUpdate(grond, h.get().defaultBlockState());
            eis(fout, h.getId() + ": a flower stands", bloem.canSurvive(sl, boven) && h.get().defaultBlockState().is(BlockTags.DIRT) && spriet.canSurvive(sl, boven));
        }
        for (var h : List.of(Z9Blokken.PAPIERGRAS_PLAAT, Z9Blokken.INKTLETTER_PLAAT, Z9Blokken.PAPIER_PLAAT, Z9Blokken.SPRIETPLAAT)) {
            sl.setBlockAndUpdate(grond, h.get().defaultBlockState());
            BlockState s = sl.getBlockState(grond);
            eis(fout, h.getId() + ": nothing grows on a slab", !bloem.canSurvive(sl, boven) && !spriet.canSurvive(sl, boven));
            eis(fout, h.getId() + ": half a block to walk on", s.getCollisionShape(sl, grond).max(net.minecraft.core.Direction.Axis.Y) == 0.5);
        }
        sl.setBlockAndUpdate(grond, Z9Blokken.PAPIERGRAS.get().defaultBlockState());
        eis(fout, "blades: no collision", spriet.getCollisionShape(sl, boven).isEmpty());
        eis(fout, "map colours", Z9Blokken.plaat(Z9Blokken.Kleur.ROZE).getMapColor(sl, grond) == MapColor.COLOR_PINK
                && Z9Blokken.PAPIERGRAS.get().defaultBlockState().getMapColor(sl, grond) == MapColor.QUARTZ
                && Z9Blokken.INKTLETTER.get().defaultBlockState().getMapColor(sl, grond) == MapColor.COLOR_BLUE
                && Z9Blokken.LINT_PLAAT.get().defaultBlockState().getMapColor(sl, grond) == MapColor.COLOR_RED);
        eis(fout, "default = creme", Z9Blokken.PAPIERGRAS_PLAAT.get().defaultBlockState().getValue(Z9Blokken.KLEUR) == Z9Blokken.Kleur.CREME
                && Z9Blokken.PAPIERGRAS_PLAAT.get().defaultBlockState().getValue(SlabBlock.TYPE) == SlabType.BOTTOM);
        List<ItemStack> d = Block.getDrops(Z9Blokken.SPRIETPLAAT.get().defaultBlockState(), sl, grond, null);
        eis(fout, "the blade slab drops the slab: " + d, d.size() == 1 && d.get(0).is(Z9Blokken.PAPIERGRAS_PLAAT.get().asItem()));
        d = Block.getDrops(Z9Blokken.plaat(Z9Blokken.Kleur.LILA).setValue(SlabBlock.TYPE, SlabType.DOUBLE), sl, grond, null);
        eis(fout, "a double slab drops two: " + d, d.size() == 1 && d.get(0).getCount() == 2);
        d = Block.getDrops(Z9Blokken.INKTLETTER.get().defaultBlockState(), sl, grond, null);
        eis(fout, "a letter drops itself: " + d, d.size() == 1 && d.get(0).is(Z9Blokken.INKTLETTER.get().asItem()));
        boolean alleenPapier = true;
        for (int i = 0; i < 60; i++) {
            for (ItemStack s : Block.getDrops(spriet, sl, grond, null)) {
                alleenPapier &= s.is(Items.PAPER);
            }
        }
        eis(fout, "a blade drops only paper", alleenPapier);
        sl.setBlockAndUpdate(grond, Blocks.AIR.defaultBlockState());
        af(helper, fout);
    }

    /** The shared strings agree with each other and with every zone-9 quest there is. */
    @GuhTest(template = "empty", batch = B)
    public static void ids(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        eis(fout, "13 tales, 32 quests, 13 games", Z9Ids.SPROOKJES.size() == 13 && Z9Ids.QUESTS.size() == 32 && Z9Ids.QUESTS.stream().distinct().count() == 32
                && Z9Ids.SPELEN.size() == 13 && Z9Ids.MELDINGEN.stream().distinct().count() == Z9Ids.MELDINGEN.size() && Z9Ids.WEZENS.size() == 7);
        eis(fout, "a last quest per tale", Z9Ids.LAATSTE.keySet().equals(Set.copyOf(Z9Ids.SPROOKJES)) && Z9Ids.QUESTS.containsAll(Z9Ids.LAATSTE.values()));
        eis(fout, "a closing scene per tale", Z9Ids.SPROOKJES.stream().allMatch(s -> Z9Ids.SCENES.contains("slot_" + s)));
        eis(fout, "games melded", Z9Ids.SPELEN.stream().allMatch(s -> Z9Ids.SPELMELDINGEN.contains(s + ":gespeeld")));
        for (Quest q : Quests.alle().values()) {
            if (ZoneBoeken.zoneVan(q.id()) != 9) {
                continue;
            }
            eis(fout, q.id() + " is in Z9Ids", Z9Ids.QUESTS.contains(q.id()));
            eis(fout, q.id() + ": no main line", !q.hoofd());
            eis(fout, q.id() + ": asks only its own zone: " + q.na(), q.na().stream().allMatch(x -> ZoneBoeken.zoneVan(x) == 9 || x.equals(Z9Ids.NA)));
            for (Quest.Doel d : q.doelen()) {
                eis(fout, q.id() + ": asks a level", d.type() != Quest.Doel.Type.LEVEL);
                if (d.type() == Quest.Doel.Type.MELD) {
                    String m = d.doel();
                    eis(fout, q.id() + ": meld " + m, m.startsWith(Z9Ids.MELD + ":") && Z9Ids.MELDINGEN.contains(m.substring(3))
                            || m.startsWith(Z9Ids.MELD_SPEL + ":") && Z9Ids.SPELMELDINGEN.contains(m.substring(7)));
                }
            }
        }
        Language.getInstance().getLanguageData().forEach((k, v) -> {
            if (k.contains("z9") || k.contains("opengeslagen_boek")) {
                eis(fout, k + ": a long dash", v.indexOf('\u2014') < 0 && v.indexOf('\u2013') < 0);
            }
        });
        af(helper, fout);
    }
}
