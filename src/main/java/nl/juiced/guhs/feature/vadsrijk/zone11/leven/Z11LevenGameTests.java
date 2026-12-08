package nl.juiced.guhs.feature.vadsrijk.zone11.leven;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPlekken;
import nl.juiced.guhs.feature.vadsrijk.ambacht.NodeSoort;
import nl.juiced.guhs.feature.vadsrijk.ambacht.PlekWereld;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Zone11Haken;
import nl.juiced.guhs.feature.vadsrijk.beestjes.BeestjesRegistry;
import nl.juiced.guhs.feature.vadsrijk.beestjes.NlBeest;
import nl.juiced.guhs.feature.vadsrijk.beestjes.NlPlekken;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidPlan;
import nl.juiced.guhs.feature.vadsrijk.kern.wereld.TegelBlokken;
import nl.juiced.guhs.feature.vadsrijk.ritme.Steden;
import nl.juiced.guhs.feature.vadsrijk.stadsmuziek.StadsMuziek;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortConfig;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 11, slice leven: music grey/freed, town life, crafts, little animals, discs and the Schaal of Het Keizerrijk. Run:
 * {@code runGameTestServer -Pgt=Z11Leven} ({@code ambachtOpEchteTegels} copies the real map tiles of every group far away and scans them).
 */
public class Z11LevenGameTests {
    private static final String B = "zone11_leven";

    private static JsonObject json(String pad) {
        try (InputStream in = Z11LevenGameTests.class.getResourceAsStream(pad)) {
            return in == null ? new JsonObject() : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            return new JsonObject();
        }
    }

    private static void ogg(List<String> fout, String pad) {
        if (Z11LevenGameTests.class.getResource("/assets/guhs/sounds/vadsrijk/" + pad + ".ogg") == null) {
            fout.add("missing " + pad);
        }
    }

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    private static boolean geregistreerd(String id) {
        return BuiltInRegistries.SOUND_EVENT.containsKey(Guhs.id(id));
    }

    /** SPELEN11 9: every theme, bed and boss has its files and sounds.json entries; the bosses and the raid map right; the finale's ids. */
    @GuhTest(template = "empty", batch = B)
    public static void muziek(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        JsonObject snd = json("/assets/guhs/sounds.json");
        for (String t : List.of(Z11Leven.AKKERS, Z11Leven.GORDEL, Z11Leven.STAD, Z11Leven.TRAP, Z11Leven.SCHAAL)) {
            eis(fout, "area theme " + t, GeluidPlan.GEBIED_THEMAS.contains(t) && snd.has(GeluidPlan.gebiedId(t)) && geregistreerd(GeluidPlan.gebiedId(t)));
            ogg(fout, "muziek/gebied/" + t);
        }
        for (String b : List.of("kudde", "grote_pomp", "stempelkolos", "vingerwacht", "camembert", "mascarpone", "pecorino", "keizer")) {
            eis(fout, "boss theme " + b, GeluidPlan.BAAS_THEMAS.contains(b) && snd.has(GeluidPlan.baasId(b)) && snd.has(GeluidPlan.faseId(b))
                    && snd.has(GeluidPlan.fanfareId(b)));
            ogg(fout, "muziek/baas/" + b);
            ogg(fout, "muziek/baas/" + b + "_fase");
            ogg(fout, "muziek/fanfare/" + b);
        }
        for (String b : List.of(GeluidPlan.CAMEMBERT_GESMOLTEN, "keizer_oog", "keizer_maag", "keizer_pootje")) {
            eis(fout, "loop " + b, snd.has(GeluidPlan.baasId(b)) && geregistreerd(GeluidPlan.baasId(b)));
            ogg(fout, "muziek/baas/" + b);
        }
        for (String b : List.of(Z11Leven.BED_GRAUW, Z11Leven.BED_POMPEN, Z11Leven.BED_OMROEP, Z11Leven.BED_SPINNEN, Z11Leven.BED_HAPERT, Z11Leven.BED_KELDER)) {
            eis(fout, "bed " + b, GeluidPlan.BEDDEN.contains(b) && snd.has(GeluidPlan.bedId(b)) && snd.has(GeluidPlan.sfeerId(b)));
            ogg(fout, "sfeer/bed_" + b);
        }
        eis(fout, "grey land: no crickets, no birds", GeluidPlan.binnenBed(Z11Leven.BED_GRAUW) && GeluidPlan.binnenBed(Z11Leven.BED_SPINNEN)
                && !GeluidPlan.binnenBed(Z11Leven.BED_HAPERT));
        for (String f : Z11LevenRegistry.FINALE) {
            eis(fout, "finale " + f, snd.has(Z11LevenRegistry.finaleId(f)) && geregistreerd(Z11LevenRegistry.finaleId(f)));
            ogg(fout, "muziek/finale/zone11_" + f);
        }
        for (String s : List.of("luik", "zucht", "soepbel", "slurp", "radio", "omroep")) {
            eis(fout, "rhythm sound " + s, snd.has("vr.zone11leven." + s) && geregistreerd("vr.zone11leven." + s));
        }
        // the bosses of the other zone-11 slices get their own theme by entity id
        String[][] bazen = {{"vr_zone11_baas_kudde", "kudde"}, {"vr_zone11_baas_grote_pomp", "grote_pomp"}, {"vr_zone11_baas_stempelkolos", "stempelkolos"},
                {"vr_zone11_baas_vingerwacht", "vingerwacht"}, {"vr_zone11_finale_keizer", "keizer"}, {"vr_zone11_raid_baas_pecorino", "pecorino"}};
        for (String[] b : bazen) {
            eis(fout, b[0] + " -> " + GeluidPlan.baasThema(b[0]), b[1].equals(GeluidPlan.baasThema(b[0])));
        }
        // the raid's ids (Z11RaidMuziek, nothing borrowed any more): Camembert 3 phases (3 = melting), Mascarpone 2, Pecorino 3
        String r = "guhs:vr.zone11raid.muziek.";
        eis(fout, "raid camembert", new GeluidPlan.Alias("camembert", false).equals(GeluidPlan.alias(r + "camembert"))
                && new GeluidPlan.Alias("camembert", true).equals(GeluidPlan.alias(r + "camembert_2"))
                && new GeluidPlan.Alias(GeluidPlan.CAMEMBERT_GESMOLTEN, false).equals(GeluidPlan.alias(r + "camembert_3"))
                && "camembert".equals(GeluidPlan.themaVanId(r + "camembert_3")));
        eis(fout, "raid mascarpone", new GeluidPlan.Alias("mascarpone", true).equals(GeluidPlan.alias(r + "mascarpone_2")));
        eis(fout, "raid pecorino", new GeluidPlan.Alias("pecorino", false).equals(GeluidPlan.alias(r + "pecorino_2"))
                && new GeluidPlan.Alias("pecorino", true).equals(GeluidPlan.alias(r + "pecorino_3")));
        eis(fout, "raid ids are its own", nl.juiced.guhs.feature.vadsrijk.zone11.raid.Z11RaidMuziek.id("camembert", 3).toString().equals(r + "camembert_3")
                && nl.juiced.guhs.feature.vadsrijk.zone11.raid.Z11RaidMuziek.id("mascarpone", 1).toString().equals(r + "mascarpone"));
        helper.assertTrue(fout.isEmpty(), "muziek: " + fout);
        helper.succeed();
    }

    /** BOUWPLAN11 4.2 E: every area has its grey streek (or is a town with tunes); the freed variants per ring, village, corner and the Schaal. */
    @GuhTest(template = "empty", batch = B)
    public static void grauwEnVrij(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        Integer oud = ZonePoortConfig.TEST;
        ZonePoortConfig.TEST = 11;
        try {
            for (Z11WereldPlekken.Gebied g : Z11WereldPlekken.GEBIEDEN) {
                GeluidPlan.Streek s = GeluidPlan.streek(g.id(), 0, -999, 0);
                if (Z11Steden.RING.containsKey(g.id())) {
                    continue;   // (a town: grey ambience via the per-player streek, tunes once freed)
                }
                eis(fout, "area without a streek: " + g.id(), s != null);
                eis(fout, "music in grey land: " + g.id(), s == null || s.themas().isEmpty());
            }
        } finally {
            ZonePoortConfig.TEST = oud;
        }
        eis(fout, "closed: nothing", oud != null && oud >= 11 || GeluidPlan.streek("zone11_land2", 0, -999, 0) == null);
        java.util.function.IntPredicate niets = n -> false, alles = n -> true;
        eis(fout, "grey land II: no variant", Z11Leven.variant("zone11_land2", 2, niets, false, niets) == null);
        GeluidPlan.Streek v2 = Z11Leven.variant("zone11_land2", 2, n -> n == 2, false, niets);
        eis(fout, "freed land II: birds + the draisine song", v2 != null && v2.themas().equals(List.of(Z11Leven.GORDEL)) && v2.bed().equals("weide"));
        GeluidPlan.Streek v4 = Z11Leven.variant("zone11_trappen", 4, alles, false, niets);
        eis(fout, "freed land IV: the choir, the purr falters", v4 != null && v4.themas().equals(List.of(Z11Leven.TRAP)) && v4.bed().equals(Z11Leven.BED_HAPERT));
        eis(fout, "land I freed does not free land III", Z11Leven.variant("zone11_stad", 3, n -> n == 1, false, niets) == null);
        GeluidPlan.Streek dorp = Z11Leven.variant("zone11_stilleveen", 1, niets, false, niets);
        eis(fout, "grey village: grey bed, no tunes", dorp != null && dorp.themas().isEmpty() && dorp.bed().equals(Z11Leven.BED_GRAUW));
        eis(fout, "freed village: its town tunes", Z11Leven.variant("zone11_stilleveen", 1, alles, false, niets) == null);
        eis(fout, "grey corner stays grey", Z11Leven.variant("zone11_restgrauw_2", 2, alles, false, niets) == null
                && Z11Leven.variant("zone11_restgrauw_2", 2, alles, false, alles) != null);
        eis(fout, "the Schaal after the finale", Z11Leven.variant("zone11_schaal", 5, alles, false, alles) == null
                && Z11Leven.variant("zone11_schaal", 5, niets, true, niets).themas().equals(List.of(Z11Leven.SCHAAL)));
        eis(fout, "cellars: always warm", Z11Leven.variant("zone11_kaarskelder", 1, alles, true, alles) == null
                && Z11Leven.BED_KELDER.equals(GeluidPlan.EXTRA.get("zone11_kaarskelder").bed()));
        helper.assertTrue(fout.isEmpty(), "grauw en vrij: " + fout);
        helper.succeed();
    }

    /** SPELEN11 10: the towns in town life (only for the freed: the set tag), their tunes, papers, gossip and the rhythm's clock. */
    @GuhTest(template = "empty", batch = B)
    public static void steden(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        JsonObject taal = json("/assets/guhs/lang/nl_nl.json"), en = json("/assets/guhs/lang/en_us.json");
        for (String id : Z11Steden.STADSLEVEN.keySet()) {
            var s = nl.juiced.guhs.feature.vadsrijk.stadsleven.Steden.van(id);
            eis(fout, "town life " + id, s != null && s.zone() == 11 && Z11WereldPlekken.gebied(id) != null && taal.has("vadsrijk.stadsleven.stad." + id));
            Z11WereldPlekken.Gebied g = Z11WereldPlekken.gebied(id);
            if (g != null) {
                BlockPos m = g.kern().midden(90);
                eis(fout, "set tag in " + id, Z11Ritme.tag(Z11Steden.RING.get(id), true).equals(Z11LevenRegistry.stadslevenTag(m.getX() + 0.5, 92, m.getZ() + 0.5)));
            }
        }
        for (String id : Z11Steden.MUZIEK.keySet()) {
            eis(fout, "two tunes " + id, StadsMuziek.muziekVan(id).size() == 2 && StadsMuziek.STEDEN.contains(id));
        }
        eis(fout, "on the server a grey village plays nothing", StadsMuziek.stadVan(Z11Steden.STILLEVEEN) == null);
        eis(fout, "Stilleveen sings after r1_8", Z11Steden.STILLEVEEN_ZINGT.equals(Z11Steden.stadVoor(Z11Steden.STILLEVEEN, true))
                && Z11Steden.STILLEVEEN.equals(Z11Steden.stadVoor(Z11Steden.STILLEVEEN, false)));
        for (String id : List.of(Z11Steden.ZUCHTDORP, Z11Steden.WACHTRIJPLEIN)) {
            Steden.Stad s = Steden.ALLE.stream().filter(k -> k.id().equals(id)).findFirst().orElse(null);
            eis(fout, "rhythm " + id, s != null && s.zone() == 11 && s.bord() != null && s.bord().get() != null);
            eis(fout, "newspaper " + id, taal.has("vadsrijk.uritme.krant.titel." + id) && taal.has("vadsrijk.uritme.krant.nieuws." + id + ".6"));
        }
        for (int i = 0; i < 10; i++) {
            String k = "vadsrijk.stadsleven.roddel.z11." + i;
            eis(fout, k, taal.has(k) && en.has(k) && taal.get(k).getAsString().equals(en.get(k).getAsString()));
        }
        for (String k : List.of("ochtend_grauw", "ochtend_vrij", "middag_grauw", "middag_vrij", "middag_vrij_stilleveen", "polonaise", "zingt", "avond_grauw",
                "avond_vrij", "radio")) {
            eis(fout, "line " + k, taal.has(Z11Ritme.L + k));
        }
        for (int d = 0; d < 15; d++) {
            eis(fout, "radio " + d, taal.has(Z11Ritme.L + "radio." + Z11Ritme.verzoekje(d)));
        }
        for (int i = 0; i < Z11Ritme.OMROEP_REGELS; i++) {
            eis(fout, "omroep " + i, taal.has(Z11Ritme.L + "omroep." + i));
        }
        eis(fout, "noon", Z11Ritme.momenten(5990, 6010).equals(List.of(Z11Ritme.MIDDAG)));
        eis(fout, "radio at eight", Z11Ritme.momenten(1990, 2010).equals(List.of(Z11Ritme.RADIO)) && Z11Ritme.momenten(2010, 2030).isEmpty());
        eis(fout, "no moments on a jump", Z11Ritme.momenten(0, 13000).isEmpty());
        eis(fout, "the Omroep on the hour", Z11Ritme.uur(3990, 4010) && !Z11Ritme.uur(4010, 4030));
        eis(fout, "the feast goes round", !Z11Ritme.feestDorp(0).equals(Z11Ritme.feestDorp(1)) && Z11Ritme.feestDorp(6).equals(Z11Ritme.feestDorp(0)));
        helper.assertTrue(fout.isEmpty(), "steden: " + fout);
        helper.succeed();
    }

    /** The queue and the dancers: their models, their set tag before they join (one set per viewer), places on the floor. */
    @GuhTest(template = "empty", batch = B)
    public static void figuren(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        for (String m : List.of(Z11Ritme.GRAUW_MODEL, Z11Ritme.VRIJ_MODEL)) {
            helper.assertTrue(Z11LevenGameTests.class.getResource("/assets/guhs/geckolib/models/entity/" + m + ".geo.json") != null, "model " + m);
            helper.assertTrue(Z11LevenGameTests.class.getResource("/assets/guhs/textures/entity/" + m + ".png") != null, "texture " + m);
        }
        BlockPos m = helper.absolutePos(new BlockPos(4, 1, 4));
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                sl.setBlockAndUpdate(m.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
            }
        }
        Vec3 v = Z11Ritme.rijPlek(m, new Vec3(1, 0, 0), 1);
        helper.assertTrue(Math.abs(v.x - (m.getX() + 0.5 + 3.3)) < 0.01, "second place of the queue: " + v);
        Double y = Z11Ritme.vloer(sl, m.getX(), m.getY(), m.getZ());
        helper.assertTrue(y != null && y == m.getY(), "a floor for the figures: " + y);
        NlBeest b = NlBeest.maak(BeestjesRegistry.FIGUUR.get(), sl, Vec3.atBottomCenterOf(m), 0, Z11Ritme.GRAUW_MODEL, "textures/entity/" + Z11Ritme.GRAUW_MODEL + ".png",
                Z11Ritme.GRAUW_MODEL, "idle", 0.95f, Z11Ritme.tag(1, false));
        helper.assertTrue(b != null && b.entityTags().contains("zone11_set:1:voor"), "a grey queue figure in the grey set");
        b.discard();
        helper.assertTrue(Z11Ritme.dansPlek("zone11_zuchtdorp", m, false, 0, 0, 5).distanceTo(Vec3.atBottomCenterOf(m)) > 3, "dancers round the pump");
        helper.succeed();
    }

    /** BOUWPLAN11 3.3 / B7: the groups (lv 60-80, T6/T7, anchors, names, a rule each), never in a town or rest area; the hives after hq04. */
    @GuhTest(template = "empty", batch = B)
    public static void ambachtGroepen(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        JsonObject taal = json("/assets/guhs/lang/nl_nl.json");
        int n = 0;
        for (AmbachtPlekken.Groep g : AmbachtPlekken.GROEPEN) {
            if (g.zone() != Z11Ids.ZONE) {
                continue;
            }
            n++;
            eis(fout, g.id() + " level/tier", g.level() >= 60 && g.level() <= 80 && (g.tier() == 6 || g.tier() == 7));
            eis(fout, g.id() + " anchor", g.anker() != null);
            eis(fout, g.id() + " name", taal.has("vadsrijk.ambacht.groep." + g.id()));
            eis(fout, g.id() + " rule", PlekWereld.REGELS.containsKey(g.id()));
        }
        eis(fout, "groups: " + n, n == Zone11Haken.PLEKKEN.size() + Zone11Haken.KORVEN.size() && n >= 13);
        for (String stad : List.of("zone11_zuchtdorp", "zone11_stilleveen", "zone11_lekke_buis", "zone11_uitmond", "zone11_kudde")) {
            BlockPos b = Z11WereldPlekken.plek(stad);
            if (b != null) {
                eis(fout, "never in " + stad, !Zone11Haken.mag(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5));
            }
        }
        ServerPlayer p = GuhMockPlayer.of(helper);
        eis(fout, "the hives wait for hq04", !Zone11Haken.voor(p, AmbachtPlekken.groep("zone11_korf_boomgaard")) && Zone11Haken.voor(p, AmbachtPlekken.groep("zone11_vis_sloot")));
        eis(fout, "the Schaal waits for the finale", (Z11LevenRegistry.L + "schaal.leeg").equals(Z11LevenRegistry.magVissen(p)));
        ItemStack vis = Z11LevenRegistry.schaalvisje();
        eis(fout, "the ornamental fish", vis.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME) && taal.has(Z11LevenRegistry.L + "schaalvisje"));
        helper.assertTrue(fout.isEmpty(), "ambacht: " + fout);
        helper.succeed();
    }

    /** Copies the map tiles round {@code a} (radius r, y -30..+20) to {@code naar}; returns the placed positions. */
    private static List<BlockPos> kopieer(ServerLevel sl, TegelBlokken tegels, BlockPos a, BlockPos naar, int r) {
        BlockPos d = naar.subtract(a);
        List<BlockPos> gezet = new ArrayList<>();
        for (int x = a.getX() - r; x <= a.getX() + r; x++) {
            for (int z = a.getZ() - r; z <= a.getZ() + r; z++) {
                sl.getChunk(new BlockPos(x, 0, z).offset(d));
                for (int y = a.getY() - 31; y <= a.getY() + 22; y++) {
                    BlockPos p = new BlockPos(x, y, z), q = p.offset(d);
                    BlockState s = tegels.staat(p);
                    if (!s.isAir()) {
                        sl.setBlock(q, s, 2 | 16);
                        gezet.add(q);
                    } else if (!sl.getBlockState(q).isAir()) {
                        sl.setBlock(q, Blocks.AIR.defaultBlockState(), 2 | 16);
                    }
                }
            }
        }
        return gezet;
    }

    /** Every group finds its spots on the REAL map tiles (copied far away): enough spots, fishing on water, never where it may not be. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 6000)
    public static void ambachtOpEchteTegels(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        TegelBlokken tegels = new TegelBlokken(sl);
        List<String> fout = new ArrayList<>();
        StringBuilder log = new StringBuilder("zone 11:");
        int nr = 0;
        for (AmbachtPlekken.Groep g : List.copyOf(AmbachtPlekken.GROEPEN)) {
            if (g.zone() != Z11Ids.ZONE) {
                continue;
            }
            BlockPos a = g.anker();
            if (a == null || !tegels.heeftTegel(a)) {
                fout.add(g.id() + ": anchor " + a + " not on the map tiles");
                continue;
            }
            BlockPos naar = new BlockPos(74016 + 240 * nr++, a.getY(), 74016);
            List<BlockPos> gezet = kopieer(sl, tegels, a, naar, g.straal() + 4);
            List<PlekWereld.Spot> l = PlekWereld.scan(sl, naar, g);
            int pos = 0, echt = 0;
            for (PlekWereld.Spot s : l) {
                for (BlockPos q : s.posities()) {
                    pos++;
                    boolean ok = g.soort() != NodeSoort.VIS || sl.getFluidState(q).is(net.minecraft.tags.FluidTags.WATER);
                    echt += ok ? 1 : 0;
                    BlockPos w = q.offset(a.subtract(naar));
                    if (g.soort() != NodeSoort.KORF && !Zone11Haken.mag(w.getX() + 0.5, w.getY() + 0.5, w.getZ() + 0.5)) {
                        fout.add(g.id() + ": a spot at " + w.toShortString() + " where it may not be");
                    }
                }
            }
            for (BlockPos q : gezet) {
                sl.setBlock(q, Blocks.AIR.defaultBlockState(), 2 | 16);
            }
            int min = g.soort() == NodeSoort.KORF ? 1 : Math.max(1, (g.aantal() + 1) / 2);
            log.append(String.format(java.util.Locale.ROOT, " %s %d/%d spots %d/%d real;", g.id(), l.size(), g.aantal(), echt, pos));
            if (l.size() < min || echt < pos) {
                fout.add(g.id() + " at " + a.toShortString() + " r" + g.straal() + ": " + l.size() + "/" + g.aantal() + " spots, " + echt + "/" + pos + " real");
            }
        }
        org.slf4j.LoggerFactory.getLogger("guhs").info("[zone11-leven ambacht-tegel] {}", log);
        helper.assertTrue(fout.isEmpty(), "zone 11 on the real tiles: " + fout);
        helper.succeed();
    }

    /** The little animals: only in lands I-IV of an open zone 11, never in a boss arena or a grey corner; the fixed spots; their set tag. */
    @GuhTest(template = "empty", batch = B)
    public static void beestjes(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        Integer oud = ZonePoortConfig.TEST;
        ZonePoortConfig.TEST = 11;
        try {
            for (Z11Leven.Vast v : Z11Leven.VAST) {
                NlPlekken.Plek p = NlPlekken.ALLE.stream().filter(k -> k.sleutel().equals("zone11_" + v.sleutel())).findFirst().orElse(null);
                if (p == null) {
                    fout.add("no spot " + v.sleutel());
                    continue;
                }
                BlockPos b = p.pos();
                eis(fout, v.sleutel() + " lives there", Z11Leven.beestjes(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5));
                eis(fout, v.sleutel() + " set tag", ("zone11_set:" + Z11Leven.ring(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5) + ":na")
                        .equals(Z11Leven.setTag(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5)));
            }
            for (String niet : List.of("zone11_kudde", "zone11_restgrauw_1", "zone11_schaal")) {
                BlockPos b = Z11WereldPlekken.plek(niet);
                eis(fout, "none in " + niet, b == null || !Z11Leven.beestjes(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5));
            }
        } finally {
            ZonePoortConfig.TEST = oud;
        }
        BlockPos k = Z11WereldPlekken.plek("zone11_pluk_wortels");
        eis(fout, "closed: none", oud != null && oud >= 11 || !Z11Leven.beestjes(k.getX() + 0.5, k.getY() + 0.5, k.getZ() + 0.5));
        eis(fout, "outside zone 11: no tag", Z11Leven.setTag(0, 64, 0) == null);
        helper.assertTrue(fout.isEmpty(), "beestjes: " + fout);
        helper.succeed();
    }

    /** The keepsakes of r1_8 and r3_8 are real music discs ("Stilleveen zingt", "Goedemorgen Grauwhoven"). */
    @GuhTest(template = "empty", batch = B)
    public static void schijven(GameTestHelper helper) {
        JsonObject taal = json("/assets/guhs/lang/nl_nl.json");
        for (var s : List.of(java.util.Map.entry(Z11LevenRegistry.SCHIJF_STILLEVEEN_ITEM, Z11LevenRegistry.LIED_STILLEVEEN),
                java.util.Map.entry(Z11LevenRegistry.SCHIJF_GRAUWHOVEN_ITEM, Z11LevenRegistry.LIED_GRAUWHOVEN))) {
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(s.getKey()), "the story slice's keepsake exists: " + s.getKey());
            var lied = JukeboxSong.fromStack(new ItemStack(BuiltInRegistries.ITEM.getValue(s.getKey())));
            helper.assertTrue(lied.isPresent() && lied.get().is(s.getValue()), "plays in a jukebox: " + s.getKey());
            String id = s.getValue().identifier().getPath();
            helper.assertTrue(taal.has("jukebox_song.guhs." + id) && json("/data/guhs/jukebox_song/" + id + ".json").has("length_in_seconds"), "song json + text " + id);
            helper.assertTrue(lied.get().value().lengthInSeconds() > 60, "the whole song: " + id);
        }
        helper.succeed();
    }
}
