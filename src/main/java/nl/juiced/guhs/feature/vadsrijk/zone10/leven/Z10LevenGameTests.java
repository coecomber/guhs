package nl.juiced.guhs.feature.vadsrijk.zone10.leven;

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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPlekken;
import nl.juiced.guhs.feature.vadsrijk.ambacht.NodeSoort;
import nl.juiced.guhs.feature.vadsrijk.ambacht.PlekWereld;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Zone10Haken;
import nl.juiced.guhs.feature.vadsrijk.beestjes.BeestjesRegistry;
import nl.juiced.guhs.feature.vadsrijk.beestjes.NlBeest;
import nl.juiced.guhs.feature.vadsrijk.beestjes.NlPlekken;
import nl.juiced.guhs.feature.vadsrijk.geluid.GeluidPlan;
import nl.juiced.guhs.feature.vadsrijk.kern.wereld.TegelBlokken;
import nl.juiced.guhs.feature.vadsrijk.ritme.Steden;
import nl.juiced.guhs.feature.vadsrijk.stadsmuziek.StadsMuziek;
import nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoortConfig;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 10, slice leven: music, town life, crafts and little animals of De Holle Berg. Run: {@code runGameTestServer -Pgt=Z10Leven}
 * ({@code ambachtOpEchteTegels} copies the real map tiles of every group far away and scans them: the slow one).
 */
public class Z10LevenGameTests {
    private static final String B = "zone10_leven";

    private static JsonObject json(String pad) {
        try (InputStream in = Z10LevenGameTests.class.getResourceAsStream(pad)) {
            return in == null ? new JsonObject() : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            return new JsonObject();
        }
    }

    private static void ogg(List<String> fout, String pad) {
        String r = "/assets/guhs/sounds/vadsrijk/" + pad + ".ogg";
        if (Z10LevenGameTests.class.getResource(r) == null) {
            fout.add("missing " + r);
        }
    }

    /** SPELEN10 9 + BESLOTEN S7: every theme, bed and boss has its files and sounds.json entries; every area of the mountain has its streek; the variants and the raid's ids. */
    @GuhTest(template = "empty", batch = B)
    public static void muziek(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        JsonObject snd = json("/assets/guhs/sounds.json");
        for (String t : List.of(Z10Leven.VERGETEN, Z10Leven.VERGETEN_WIJS, Z10Leven.KATHEDRAAL, Z10Leven.KATHEDRAAL_WARM, Z10Leven.PERS, Z10Leven.DIEPE_MIJN)) {
            if (!GeluidPlan.GEBIED_THEMAS.contains(t) || !snd.has(GeluidPlan.gebiedId(t))) {
                fout.add("area theme " + t);
            }
            ogg(fout, "muziek/gebied/" + t);
        }
        for (String b : List.of("boorworm", "kristalreus", "bergeshart", "knipperlicht", "stutreus", "diepste_gat", "knarsbeen", "kwark", "drukduim")) {
            if (!GeluidPlan.BAAS_THEMAS.contains(b) || !snd.has(GeluidPlan.baasId(b)) || !snd.has(GeluidPlan.faseId(b)) || !snd.has(GeluidPlan.fanfareId(b))) {
                fout.add("boss theme " + b);
            }
            ogg(fout, "muziek/baas/" + b);
            ogg(fout, "muziek/baas/" + b + "_fase");
            ogg(fout, "muziek/fanfare/" + b);
        }
        ogg(fout, "muziek/baas/drukduim_zacht");
        ogg(fout, "muziek/schijf/slaap_maar_berg");
        for (String b : List.of("glimgrot", "mijn", "rijk", "kristal", "pers", "grauw")) {
            if (!GeluidPlan.BEDDEN.contains(b) || !GeluidPlan.binnenBed(b) || !snd.has(GeluidPlan.bedId(b)) || !snd.has(GeluidPlan.sfeerId(b))) {
                fout.add("bed " + b);
            }
            ogg(fout, "sfeer/bed_" + b);
        }
        // the bosses of the other zone-10 slices get their own theme by their entity id (no stand-in any more)
        String[][] bazen = {{"vr_zone10_baas_boorworm", "boorworm"}, {"vr_zone10_baas_kristalreus", "kristalreus"}, {"vr_zone10_baas_bergeshart", "bergeshart"},
                {"vr_zone10_kerker_baas_knipperlicht", "knipperlicht"}, {"vr_zone10_kerker_baas_stutreus", "stutreus"},
                {"vr_zone10_kerker_baas_diepste_gat", "diepste_gat"}, {"vr_zone10_raid_baas_drukduim", "drukduim"}};
        for (String[] b : bazen) {
            if (!b[1].equals(GeluidPlan.baasThema(b[0]))) {
                fout.add(b[0] + " -> " + GeluidPlan.baasThema(b[0]));
            }
        }
        // the raid's ids (Z10RaidMuziek): Knarsbeen and Kwark 2 phases, Drukduim 3 (phase 3 = the soft loop)
        String r = "guhs:vr.zone10raid.muziek.";
        eis(fout, "raid knarsbeen", new GeluidPlan.Alias("knarsbeen", false).equals(GeluidPlan.alias(r + "knarsbeen"))
                && new GeluidPlan.Alias("knarsbeen", true).equals(GeluidPlan.alias(r + "knarsbeen_2")));
        eis(fout, "raid kwark", new GeluidPlan.Alias("kwark", true).equals(GeluidPlan.alias(r + "kwark_2")));
        eis(fout, "raid drukduim", new GeluidPlan.Alias("drukduim", false).equals(GeluidPlan.alias(r + "drukduim"))
                && new GeluidPlan.Alias("drukduim", true).equals(GeluidPlan.alias(r + "drukduim_2"))
                && new GeluidPlan.Alias(GeluidPlan.DRUKDUIM_ZACHT, false).equals(GeluidPlan.alias(r + "drukduim_3"))
                && "drukduim".equals(GeluidPlan.themaVanId(r + "drukduim_3")) && snd.has(GeluidPlan.baasId(GeluidPlan.DRUKDUIM_ZACHT)));
        // every area of the mountain: a town with tunes, or a streek of its own (never the old fallback)
        Integer oud = ZonePoortConfig.TEST;
        ZonePoortConfig.TEST = 10;
        try {
            for (Z10WereldPlekken.Gebied g : Z10WereldPlekken.GEBIEDEN) {
                String stad = StadsMuziek.stadVan(g.id());
                GeluidPlan.Streek s = GeluidPlan.streek(g.id(), 0, -999, 0);
                if (stad == null && (s == null || Z10Leven.extra(g.id()) == null)) {
                    fout.add("area without a streek: " + g.id());
                }
                if (s != null && s.themas().contains("vadswatt_oever")) {
                    fout.add("zone 7's theme in " + g.id());
                }
            }
            eis(fout, "Glimgrot: no music", GeluidPlan.themas(GeluidPlan.streek("zone10_glimgrot", 0, -999, 0)).isEmpty());
            eis(fout, "Vergeten Rijk: the hum", GeluidPlan.streek("zone10_vergeten_rijk", 0, -999, 0).themas().equals(List.of(Z10Leven.VERGETEN)));
            // the dungeon's copy far outside the map
            double kx = Z10KerkerPlekken.K_MIN_X + 5, ky = Z10KerkerPlekken.K_MIN_Y + 5, kz = Z10KerkerPlekken.K_MIN_Z + 5;
            GeluidPlan.Streek kopie = GeluidPlan.plekStreek(kx, ky, kz);
            eis(fout, "dungeon copy", kopie != null && kopie.themas().equals(List.of(Z10Leven.DIEPE_MIJN)));
        } finally {
            ZonePoortConfig.TEST = oud;
        }
        // closed server: nothing of the mountain
        eis(fout, "closed: no streek", oud != null && oud >= 10 || GeluidPlan.streek("zone10_kathedraal", 0, -999, 0) == null);
        // the per-player variants
        eis(fout, "hq05: the real tune", Z10Leven.variant("zone10_koningslaan", true, false, false).themas().equals(List.of(Z10Leven.VERGETEN_WIJS)));
        eis(fout, "hq06: warm", Z10Leven.variant("zone10_kathedraal", false, true, false).themas().equals(List.of(Z10Leven.KATHEDRAAL_WARM)));
        eis(fout, "raid: the Pers stands still", Z10Leven.variant("zone10_pers_buiten", false, false, true).themas().isEmpty());
        eis(fout, "no flags: no variant", Z10Leven.variant("zone10_kathedraal", false, false, false) == null && Z10Leven.variant("zone10_glimgrot", true, true, true) == null);
        helper.assertTrue(fout.isEmpty(), "muziek: " + fout);
        helper.succeed();
    }

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    /** SPELEN10 10: three towns in town life (zone 10's gossip), two with tunes and a day/night rhythm, their texts; the rhythm's clock. */
    @GuhTest(template = "empty", batch = B)
    public static void steden(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        JsonObject taal = json("/assets/guhs/lang/nl_nl.json"), en = json("/assets/guhs/lang/en_us.json");
        for (String id : Z10Steden.STADSLEVEN.keySet()) {
            var s = nl.juiced.guhs.feature.vadsrijk.stadsleven.Steden.van(id);
            eis(fout, "town life " + id, s != null && s.zone() == 10 && Z10WereldPlekken.gebied(id) != null && taal.has("vadsrijk.stadsleven.stad." + id));
        }
        for (String id : Z10Steden.MUZIEK.keySet()) {
            eis(fout, "tunes " + id, id.equals(StadsMuziek.stadVan(id)) && StadsMuziek.muziekVan(id).size() == 2);
            Steden.Stad s = Steden.ALLE.stream().filter(k -> k.id().equals(id)).findFirst().orElse(null);
            eis(fout, "rhythm " + id, s != null && s.zone() == 10 && s.bord() != null && s.bord().get() != null && s.bevat(s.bord().get().getX(), s.bord().get().getY(),
                    s.bord().get().getZ()));
            eis(fout, "newspaper " + id, taal.has("vadsrijk.uritme.krant.titel." + id) && taal.has("vadsrijk.uritme.krant.nieuws." + id + ".6"));
        }
        eis(fout, "no tunes on the pier", StadsMuziek.stadVan(Z10Steden.STEIGER) == null);
        for (int i = 0; i < 10; i++) {
            String k = "vadsrijk.stadsleven.roddel.z10." + i;
            eis(fout, k, taal.has(k) && en.has(k) && taal.get(k).getAsString().equals(en.get(k).getAsString()));
        }
        for (String k : List.of("lampen_op", "soep", "soep_ik", "breiuur", "breiuur_niemand", "lampen_neer")) {
            eis(fout, "line " + k, taal.has(Z10Ritme.L + k));
        }
        for (int i = 0; i < Z10Ritme.PLOEG_REGELS; i++) {
            eis(fout, "shift line " + i, taal.has(Z10Ritme.L + "ploegwissel." + i));
        }
        // the clock: moments pass once, never on a jump; the shift change every two hours
        eis(fout, "soup at noon", Z10Ritme.momenten(5990, 6010).equals(List.of(Z10Ritme.SOEP_1)));
        eis(fout, "lamps up at seven", Z10Ritme.momenten(990, 1010).equals(List.of(Z10Ritme.LAMPEN_OP)) && Z10Ritme.momenten(1010, 1030).isEmpty());
        eis(fout, "no bells on a jump", Z10Ritme.momenten(0, 13000).isEmpty());
        eis(fout, "shift change", Z10Ritme.ploegwissel(3990, 4010) && !Z10Ritme.ploegwissel(4010, 4030) && Z10Ritme.ploegwissel(23990, 10));
        eis(fout, "knitting hour", Z10Ritme.breiuur(15000) && !Z10Ritme.breiuur(16000) && !Z10Ritme.breiuur(13999));
        helper.assertTrue(fout.isEmpty(), "steden: " + fout);
        helper.succeed();
    }

    /** The atmosphere figures: their prop type (seen from 8 chunks, never saved), the choir's one model, standing places on a floor. */
    @GuhTest(template = "empty", batch = B)
    public static void figuren(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        helper.assertTrue(BeestjesRegistry.FIGUUR.get().clientTrackingRange() == 8 && !BeestjesRegistry.FIGUUR.get().canSerialize(), "figure type: range 8, not saved");
        BlockPos m = helper.absolutePos(new BlockPos(4, 1, 4));
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                sl.setBlockAndUpdate(m.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
            }
        }
        List<Vec3> l = Z10Ritme.boog(sl, m, m.east(3), 6, 2.6);
        helper.assertTrue(l.size() == 6, "six choir places on the floor: " + l.size());
        for (Vec3 v : l) {
            helper.assertTrue(Math.abs(v.y - m.getY()) < 0.01 && v.x < m.getX() + 0.6, "a place on the floor, facing the conductor: " + v);
        }
        NlBeest b = NlBeest.maak(BeestjesRegistry.FIGUUR.get(), sl, l.get(0), 0, Z10Ritme.KOOR_MODEL, "textures/entity/" + Z10Ritme.KOOR_MODEL + ".png", Z10Ritme.KOOR_MODEL,
                "praat", 0.95f);
        helper.assertTrue(b != null && b.model().equals("vr_zone10_npc_mijnwerker1"), "a choir member");
        helper.assertTrue(Z10LevenGameTests.class.getResource("/assets/guhs/geckolib/models/entity/" + Z10Ritme.KOOR_MODEL + ".geo.json") != null, "the choir's model");
        for (String s : Z10Ritme.BREI_MODELLEN) {
            helper.assertTrue(Z10LevenGameTests.class.getResource("/assets/guhs/geckolib/models/entity/" + s + ".geo.json") != null, "knitter's model " + s);
        }
        b.discard();
        helper.succeed();
    }

    /** BOUWPLAN10 3.3 / B1: the groups (lv 60-80, T6/T7, anchors, names, a rule each), outside towns; never in a town or on a story find. */
    @GuhTest(template = "empty", batch = B)
    public static void ambachtGroepen(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        JsonObject taal = json("/assets/guhs/lang/nl_nl.json");
        int n = 0;
        for (AmbachtPlekken.Groep g : AmbachtPlekken.GROEPEN) {
            if (g.zone() != 10) {
                continue;
            }
            n++;
            BlockPos a = g.anker();
            eis(fout, g.id() + " level/tier", g.level() >= 60 && g.level() <= 80 && (g.tier() == 6 || g.tier() == 7));
            eis(fout, g.id() + " anchor", a != null && nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.inZone10(a.getX(), a.getZ()));
            eis(fout, g.id() + " name", taal.has("vadsrijk.ambacht.groep." + g.id()));
            eis(fout, g.id() + " rule", PlekWereld.REGELS.containsKey(g.id()));
            if (a != null && g.soort() != NodeSoort.KORF) {
                Z10WereldPlekken.Gebied k = Z10WereldPlekken.gebied(a.getX() + 0.5, a.getY() + 0.5, a.getZ() + 0.5);
                eis(fout, g.id() + " not in a town (" + (k == null ? "-" : k.id()) + ")", k != null && !k.stad());
            }
        }
        eis(fout, "groups: " + n, n == Zone10Haken.PLEKKEN.size() + Zone10Haken.KORVEN.size() && n >= 12);
        eis(fout, "the pier is a town: its fishing went to the island", AmbachtPlekken.groep("zone10_vis_steiger") == null && AmbachtPlekken.groep("zone10_vis_eiland") != null);
        eis(fout, "never on a story find", !Zone10Haken.mag(Z10WereldPlekken.plek("zone10_erts_1").getX() + 0.5, Z10WereldPlekken.plek("zone10_erts_1").getY() + 0.5,
                Z10WereldPlekken.plek("zone10_erts_1").getZ() + 0.5));
        eis(fout, "never in Onderdak", !Zone10Haken.mag(Z10WereldPlekken.ONDERDAK.getX() + 0.5, Z10WereldPlekken.ONDERDAK.getY() + 0.5, Z10WereldPlekken.ONDERDAK.getZ() + 0.5));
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

    /** Every group finds its spots on the REAL map tiles (copied far away): enough spots, inside its circle, ore on rock beside amethyst etc. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 6000)
    public static void ambachtOpEchteTegels(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        TegelBlokken tegels = new TegelBlokken(sl);
        List<String> fout = new ArrayList<>();
        StringBuilder log = new StringBuilder("zone 10:");
        int nr = 0;
        for (AmbachtPlekken.Groep g : List.copyOf(AmbachtPlekken.GROEPEN)) {
            if (g.zone() != 10) {
                continue;
            }
            BlockPos a = g.anker();
            if (a == null || !tegels.heeftTegel(a)) {
                fout.add(g.id() + ": anchor " + a + " not on the map tiles");
                continue;
            }
            BlockPos naar = new BlockPos(71016 + 240 * nr++, a.getY(), 71016);
            List<BlockPos> gezet = kopieer(sl, tegels, a, naar, g.straal() + 4);
            List<PlekWereld.Spot> l = PlekWereld.scan(sl, naar, g);
            Zone10Haken.Plek def = Zone10Haken.PLEKKEN.stream().filter(p -> p.id().equals(g.id())).findFirst().orElse(null);
            int pos = 0, echt = 0;
            for (PlekWereld.Spot s : l) {
                for (BlockPos q : s.posities()) {
                    pos++;
                    boolean ok = def == null || Zone10Haken.vloer(sl, q, def.eis());
                    if (g.soort() == NodeSoort.VIS) {
                        ok = sl.getFluidState(q).is(net.minecraft.tags.FluidTags.WATER);
                    }
                    echt += ok ? 1 : 0;
                    BlockPos w = q.offset(a.subtract(naar));
                    if (g.soort() != NodeSoort.KORF && !Zone10Haken.mag(w.getX() + 0.5, w.getY() + 0.5, w.getZ() + 0.5)) {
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
        org.slf4j.LoggerFactory.getLogger("guhs").info("[zone10-leven ambacht-tegel] {}", log);
        helper.assertTrue(fout.isEmpty(), "zone 10 on the real tiles: " + fout);
        helper.succeed();
    }

    /** The little animals: every fixed spot resolves inside the mountain (not in a boss arena or the dungeon); the closed server has none. */
    @GuhTest(template = "empty", batch = B)
    public static void beestjes(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        Integer oud = ZonePoortConfig.TEST;
        ZonePoortConfig.TEST = 10;
        try {
            for (Z10Leven.Vast v : Z10Leven.VAST) {
                NlPlekken.Plek p = NlPlekken.ALLE.stream().filter(k -> k.sleutel().equals("zone10_" + v.sleutel())).findFirst().orElse(null);
                if (p == null) {
                    fout.add("no spot " + v.sleutel());
                    continue;
                }
                BlockPos b = p.pos();
                eis(fout, v.sleutel() + " lives there", Z10Leven.beestjes(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5));
                boolean buiten = v.plek().equals("zone10_voet") || v.plek().equals("zone10_imkerplek");
                eis(fout, v.sleutel() + (buiten ? " outside" : " inside"), buiten != Z10Leven.binnen(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5));
            }
            BlockPos put = Z10WereldPlekken.plek("zone10_put");
            eis(fout, "not in De Put (boss arena)", put == null || !Z10Leven.beestjes(put.getX() + 0.5, put.getY() + 0.5, put.getZ() + 0.5));
        } finally {
            ZonePoortConfig.TEST = oud;
        }
        BlockPos k = Z10WereldPlekken.plek("zone10_kathedraal");
        eis(fout, "closed: none", oud != null && oud >= 10 || !Z10Leven.beestjes(k.getX() + 0.5, k.getY() + 0.5, k.getZ() + 0.5));
        helper.assertTrue(fout.isEmpty(), "beestjes: " + fout);
        helper.succeed();
    }

    /** The keepsake of hq06 is a real music disc: "Slaap maar, berg" in a jukebox (its song and text). */
    @GuhTest(template = "empty", batch = B)
    public static void schijf(GameTestHelper helper) {
        helper.assertTrue(BuiltInRegistries.ITEM.containsKey(Z10LevenRegistry.SCHIJF_ITEM), "the story slice's keepsake exists");
        ItemStack s = new ItemStack(BuiltInRegistries.ITEM.getValue(Z10LevenRegistry.SCHIJF_ITEM));
        var lied = JukeboxSong.fromStack(s);
        helper.assertTrue(lied.isPresent() && lied.get().is(Z10LevenRegistry.SCHIJF_LIED), "plays in a jukebox: " + lied);
        JsonObject taal = json("/assets/guhs/lang/nl_nl.json");
        helper.assertTrue(taal.has("jukebox_song.guhs.zone10_slaap_maar_berg") && json("/data/guhs/jukebox_song/zone10_slaap_maar_berg.json").has("length_in_seconds"),
                "song json + its text");
        helper.assertTrue(lied.get().value().lengthInSeconds() > 90, "the whole lullaby: " + lied.get().value().lengthInSeconds());
        helper.succeed();
    }
}
