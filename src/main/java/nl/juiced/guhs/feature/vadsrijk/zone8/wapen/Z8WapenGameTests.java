package nl.juiced.guhs.feature.vadsrijk.zone8.wapen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.guhwinter.tekenen.Doel;
import nl.juiced.guhs.feature.guhwinter.tekenen.TekenPixels;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kleding.Cosmetica;
import nl.juiced.guhs.feature.vadsrijk.kleding.Garderobe;
import nl.juiced.guhs.feature.vadsrijk.kleding.Kledingkast;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * z8-wapen (SPELEN 9 "Testen zonder client"): draw, save, load and edit on 32 x 32 (wrong size refused, tempo limited), what other players
 * get, the cloak, the banners (per viewer: gate, hall, row of honour), logging out and in gives the same picture, Trompetje is never right.
 * Run: {@code runGameTestServer -Pgt=Z8Wapen,TekenenGameTests,Z8Contract}.
 */
public class Z8WapenGameTests {
    private static final String B = "z8_wapen";
    /** What the last meld hook saw (per test player). */
    private static final List<String> MELDINGEN = new ArrayList<>();

    static {
        NpcApi.MELD.add((p, soort, waarde) -> {
            if (soort.equals(Z8Ids.MELD_SPEL)) {
                MELDINGEN.add(p.getUUID() + " " + waarde);
            }
        });
    }

    private static int[] krabbel(long seed) {
        Random r = new Random(seed);
        int[] px = new int[Wapen.N * Wapen.N];
        for (int i = 0; i < 300; i++) {
            px[r.nextInt(px.length)] = 0xFF000000 | r.nextInt(0xFFFFFF);
        }
        return px;
    }

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        Questlog.wisAlles(p);
        return p;
    }

    private static void ridder(ServerPlayer p, String... ordes) {
        for (String o : ordes) {
            Questlog.zetVlag(p, "z8_" + o, true);
        }
    }

    private static boolean teken(ServerPlayer p, WapenVorm v, int[] px) {
        Z8Wapens.open(p);
        return Z8Wapens.opslaan(p, Z8Wapens.token(p), v.ordinal(), TekenPixels.pak(px));
    }

    private static long melds(ServerPlayer p, String waarde) {
        return MELDINGEN.stream().filter(m -> m.equals(p.getUUID() + " " + waarde)).count();
    }

    @GuhTest(template = "empty", batch = B)
    public static void tekenen(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        MinecraftServer s = helper.getLevel().getServer();
        try {
            helper.assertTrue(Doel.WAPEN.maat() == 32 && Doel.LOOTJE.maat() == 64 && Doel.KERSTBOOM.maat() == 64, "sizes");
            helper.assertTrue(QuestMotor.ACTIES.containsKey(Z8Ids.ACTIE_WAPEN), "the quest action");
            helper.assertTrue(!Z8Wapens.opslaan(p, 0, 0, TekenPixels.pak(krabbel(1))), "no editor open: refused");
            QuestMotor.ACTIES.get(Z8Ids.ACTIE_WAPEN).accept(p, "teken");
            int t = Z8Wapens.token(p);
            helper.assertTrue(t != 0, "the action opens the editor");
            helper.assertTrue(!Z8Wapens.opslaan(p, t, 0, TekenPixels.pak(new int[64 * 64])), "64 x 64 refused");
            helper.assertTrue(!Z8Wapens.opslaan(p, t, 0, TekenPixels.pak(new int[31 * 32])), "too small refused");
            helper.assertTrue(!Z8Wapens.opslaan(p, t, 0, new byte[]{1, 2, 3}), "junk refused");
            helper.assertTrue(!Z8Wapens.opslaan(p, t, 9, TekenPixels.pak(krabbel(1))), "unknown cut-out refused");
            helper.assertTrue(!Z8Wapens.opslaan(p, t, 0, TekenPixels.pak(new int[32 * 32])), "an empty sheet refused");
            helper.assertTrue(Z8Wapens.van(p) == null && Z8Wapens.token(p) == t, "nothing stored, the editor still open");
            helper.assertTrue(Z8Wapens.opslaan(p, t, WapenVorm.HART.ordinal(), TekenPixels.pak(krabbel(1))), "saved");
            Wapen w = Z8Wapens.van(p);
            helper.assertTrue(w != null && w.versie() == 1 && w.vorm() == WapenVorm.HART && w.maker().equals(p.getUUID())
                    && java.util.Arrays.equals(w.pixels(), krabbel(1)), "stored as drawn, by whom");
            helper.assertTrue(melds(p, "wapen:gemaakt") == 1 && Z8Ids.SPELMELDINGEN.contains("wapen:gemaakt"), "meld");
            helper.assertTrue(!Z8Wapens.opslaan(p, t, 0, TekenPixels.pak(krabbel(2))), "the session is over");
            helper.assertTrue(!teken(p, WapenVorm.ROND, krabbel(2)), "tempo: not within two seconds");
            Z8Wapens.annuleer(p, Z8Wapens.token(p));
            helper.assertTrue(Z8Wapens.token(p) == 0, "cancelled");
            helper.assertTrue(Z8Wapens.van(p).versie() == 1, "refused = unchanged");
            // a later edit: the same arms, one version further
            Z8WapenData.van(s).zet(w.opnieuw("nieuwe naam", WapenVorm.KAAS, krabbel(3), 5L));
            helper.assertTrue(Z8Wapens.van(p).versie() == 2 && Z8Wapens.van(p).gemaakt() == w.gemaakt(), "one set of arms per account");
            helper.assertTrue(Z8WapenData.van(s).alle().stream().filter(x -> x.maker().equals(p.getUUID())).count() == 1, "only one");
            // the arm shield, from the Garderobe
            Z8Wapens.doe(p, "uit");
            helper.assertTrue(!Z8Wapens.van(p).armschild(), "arm shield off");
            Z8Wapens.doe(p, "aan");
            helper.assertTrue(Z8Wapens.van(p).armschild(), "and on");
            Z8Wapens.doe(p, "teken");
            helper.assertTrue(Z8Wapens.token(p) != 0, "draw again from the Garderobe");
            helper.assertTrue(Z8Wapens.wis(s, p.getUUID()) && Z8Wapens.van(p) == null && !Z8Wapens.wis(s, p.getUUID()), "OP: gone");
            Z8Wapens.annuleer(p, Z8Wapens.token(p));
            Z8Wapens.doe(p, "teken");
            helper.assertTrue(Z8Wapens.token(p) == 0, "without arms the Garderobe opens nothing");
        } finally {
            Z8WapenData.van(s).wis(p.getUUID());
        }
        helper.succeed();
    }

    /** Disk and wire: nothing is lost, 2 MB of arms stays small. */
    @GuhTest(template = "empty", batch = B)
    public static void opslagEnSync(GameTestHelper helper) {
        Z8WapenData d = new Z8WapenData();
        Wapen a = new Wapen(UUID.randomUUID(), "Annie", 3, 1000, 2000, WapenVorm.KAAS, krabbel(4), false, 50);
        Wapen b = new Wapen(UUID.randomUUID(), "Bert", 1, 1500, 1500, WapenVorm.SCHILD, Boterham.teken(), true, 20);
        Wapen c = new Wapen(UUID.randomUUID(), "Cor", 1, 1500, 1500, WapenVorm.SPITS, krabbel(5), true, 0);
        d.zet(a);
        d.zet(b);
        d.zet(c);
        Tag tag = Z8WapenData.CODEC.encodeStart(NbtOps.INSTANCE, d).getOrThrow();
        Z8WapenData terug = Z8WapenData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        helper.assertTrue(terug.alle().size() == 3 && terug.get(a.maker()).zelfde(a) && terug.get(b.maker()).zelfde(b) && terug.get(c.maker()).zelfde(c),
                "server restart: the same arms");
        helper.assertTrue(terug.ridders().stream().map(Wapen::naam).toList().equals(List.of("Bert", "Annie")), "row of honour: knights only, first knighted first");

        ByteBuf buf = Unpooled.buffer();
        Z8WapenPayloads.Lijst l = new Z8WapenPayloads.Lijst(true, List.of(a.rij(), b.rij()));
        Z8WapenPayloads.Lijst.STREAM_CODEC.encode(buf, l);
        helper.assertTrue(Z8WapenPayloads.Lijst.STREAM_CODEC.decode(buf).equals(l), "the list");
        Z8WapenPayloads.Data da = new Z8WapenPayloads.Data(a.maker(), a.versie(), a.vorm().ordinal(), TekenPixels.pak(a.pixels()));
        Z8WapenPayloads.Data.STREAM_CODEC.encode(buf, da);
        Z8WapenPayloads.Data db = Z8WapenPayloads.Data.STREAM_CODEC.decode(buf);
        helper.assertTrue(db.maker().equals(a.maker()) && db.versie() == 3 && WapenVorm.van(db.vorm()) == WapenVorm.KAAS
                && java.util.Arrays.equals(Wapen.pakUit(db.pixels()), a.pixels()), "a second player gets the picture");
        helper.assertTrue(da.pixels().length < 4096, "a picture is small: " + da.pixels().length);
        // Guhwinter's own pictures still only take 64 x 64
        helper.assertTrue(TekenPixels.pakUit(TekenPixels.pak(a.pixels())) == null, "a coat of arms is no Guhwinter drawing");
        helper.succeed();
    }

    /** The cut-outs: each its own shape, whole, symmetric where it should be; the sandwich fits in the shield. */
    @GuhTest(template = "empty", batch = B)
    public static void vormen(GameTestHelper helper) {
        int[] aantal = new int[WapenVorm.values().length];
        for (WapenVorm v : WapenVorm.values()) {
            for (int y = 0; y < Wapen.N; y++) {
                for (int x = 0; x < Wapen.N; x++) {
                    aantal[v.ordinal()] += v.binnen(x, y) ? 1 : 0;
                    helper.assertTrue(v == WapenVorm.KAAS || v.binnen(x, y) == v.binnen(Wapen.N - 1 - x, y), v + " symmetric at " + x + "," + y);
                }
            }
            helper.assertTrue(aantal[v.ordinal()] > 380 && aantal[v.ordinal()] < 1000, v + " pixels: " + aantal[v.ordinal()]);
            helper.assertTrue(v.binnen(16, 16), v + " holds the middle");
            helper.assertTrue(WapenVorm.van(v.id()) == v && Language.getInstance().has(Z8Wapens.K + "vorm." + v.id()), v + " id + name");
        }
        for (int i = 0; i < aantal.length; i++) {
            for (int k = 0; k < i; k++) {
                helper.assertTrue(aantal[i] != aantal[k], "two cut-outs the same size: " + i + " " + k);
            }
        }
        int[] b = Boterham.teken();
        int brood = 0;
        for (int y = 0; y < Wapen.N; y++) {
            for (int x = 0; x < Wapen.N; x++) {
                int p = b[y * Wapen.N + x];
                helper.assertTrue(p >>> 24 == 255, "the example has no holes");
                if (p == 0xFF7E4A22) {
                    brood++;
                    helper.assertTrue(WapenVorm.SCHILD.binnen(x, y), "the crust is inside the shield at " + x + "," + y);
                }
            }
        }
        helper.assertTrue(brood > 30, "a sandwich");
        helper.succeed();
    }

    /** The cloak: earned by drawing, in the wardrobe; out of sight while zone 8 is shut. */
    @GuhTest(template = "empty", batch = B)
    public static void mantel(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            helper.assertTrue(!Garderobe.zichtbaar(Z8Wapens.KAAP, false, 7) && Garderobe.zichtbaar(Z8Wapens.KAAP, false, 8), "unseen while zone 8 is shut");
            helper.assertTrue(!Kledingkast.heeft(p, Z8Wapens.KAAP.id()), "not yet");
            helper.assertTrue(teken(p, WapenVorm.SCHILD, krabbel(6)), "drawn");
            helper.assertTrue(Kledingkast.heeft(p, Z8Wapens.KAAP.id()), "the cloak");
            helper.assertTrue(Kledingkast.kies(p, Cosmetica.Soort.KAAP, Z8Wapens.KAAP.id()), "put on");
            CompoundTag u = Kledingkast.uiterlijk(p);
            helper.assertTrue(u.getStringOr("rug", "").equals("kaap:wapen"), "others see it (the existing look payload)");
            Language taal = Language.getInstance();
            helper.assertTrue(taal.has(Z8Wapens.KAAP.naamKey()) && taal.has(Z8Wapens.KAAP.bronKey()), "its texts");
            Z8Wapens.wis(p.level().getServer(), p.getUUID());
            helper.assertTrue(!Kledingkast.uiterlijk(p).contains("rug"), "arms wiped: the cloak is off");
        } finally {
            Z8WapenData.van(p.level().getServer()).wis(p.getUUID());
        }
        helper.succeed();
    }

    /** The banners: gate = the order's knight, hall = hung by yourself, per character; counted for the quest; logging in again = the same. */
    @GuhTest(template = "empty", batch = B)
    public static void vaandels(GameTestHelper helper) {
        ServerPlayer p = speler(helper), ander = speler(helper);
        MinecraftServer s = helper.getLevel().getServer();
        BlockPos[] zaal = new BlockPos[3];
        try {
            for (int i = 0; i < 3; i++) {
                zaal[i] = helper.absolutePos(new BlockPos(1 + i, 2, 1));
                Z8Wapens.TEST_ORDE.put(zaal[i], Z8Wapens.ORDES.get(i));
                helper.getLevel().setBlock(zaal[i], Z8WapenRegistry.opPlek("z8_vaandel_beer_3"), 3);
            }
            Z8Wapens.klik(p, zaal[0], WapenVaandelBlok.Soort.ZAAL, 0);
            helper.assertTrue(Z8Wapens.staat(p).zalen() == 0, "no arms: nothing hangs");
            helper.assertTrue(teken(p, WapenVorm.SCHILD, krabbel(7)), "drawn");
            Z8Wapens.klik(p, zaal[0], WapenVaandelBlok.Soort.ZAAL, 0);
            helper.assertTrue(Z8Wapens.staat(p).zalen() == 0 && Z8Wapens.van(p).ridder() == 0, "not knighted: nothing hangs");
            ridder(p, "hert");
            Z8Wapens.ridder(p);
            helper.assertTrue(Z8Wapens.staat(p).poorten() == 1 && Z8Wapens.van(p).ridder() > 0, "the stag's gate + in the row of honour");
            helper.assertTrue(Z8WapenData.van(s).ridders().stream().anyMatch(w -> w.maker().equals(p.getUUID())), "row of honour");
            Z8Wapens.klik(p, zaal[1], WapenVaandelBlok.Soort.ZAAL, 0);
            helper.assertTrue(Z8Wapens.staat(p).zalen() == 0, "not the swan's knight");
            ridder(p, "zwaan", "beer");
            Z8Wapens.klik(p, zaal[0], WapenVaandelBlok.Soort.ZAAL, 0);
            helper.assertTrue(Z8Wapens.staat(p).zalen() == 1, "it hangs");
            helper.assertTrue(melds(p, "wapen:vaandel") == 0, "not counted without the quest");
            // the quest: three halls, the one where it already hung included, never one twice
            CompoundTag k = new CompoundTag();
            k.putInt("s", Questlog.ACTIEF);
            CompoundTag q = Questlog.data(p).getCompoundOrEmpty("q").copy();
            q.put(Z8Wapens.QUEST_VAANDEL, k);
            Questlog.data(p).put("q", q);
            boolean actief = NpcApi.questActief(p, Z8Wapens.QUEST_VAANDEL);
            for (int rondje = 0; rondje < 2; rondje++) {
                for (int i = 0; i < 2; i++) {
                    Z8Wapens.klik(p, zaal[i], WapenVaandelBlok.Soort.ZAAL, 0);
                }
            }
            helper.assertTrue(melds(p, "wapen:vaandel") == (actief ? 2 : 0), "two halls = two: " + melds(p, "wapen:vaandel"));
            Z8Wapens.klik(p, zaal[2], WapenVaandelBlok.Soort.ZAAL, 0);
            helper.assertTrue(melds(p, "wapen:vaandel") == (actief ? 3 : 0) && Z8Wapens.staat(p).zalen() == 7, "three halls");
            helper.assertTrue(Z8Wapens.staat(ander).equals(new Z8WapenPayloads.Staat(0, 0)), "somebody else sees an empty rod");
            // log out, log in: the same picture
            Z8WapenPayloads.Staat voor = Z8Wapens.staat(p);
            CompoundTag bewaard = Spelers.data(p).extra(Z8Wapens.DATA).copy();
            Z8Wapens.uitgelogd(p.getUUID());
            Spelers.data(p).extra.put(Z8Wapens.DATA, bewaard);
            Z8Wapens.login(p);
            helper.assertTrue(Z8Wapens.staat(p).equals(voor), "after logging in");
            helper.assertTrue(Z8Wapens.lijst(s).rijen().contains(Z8Wapens.van(p).rij()), "the list has these arms");
            helper.assertTrue(Z8Wapens.data(s, p.getUUID()).versie() == 1 && Z8Wapens.data(s, UUID.randomUUID()).pixels().length == 0, "the picture on request");
            // a click on the others never breaks
            Z8Wapens.klik(p, zaal[0], WapenVaandelBlok.Soort.POORT, 0);
            Z8Wapens.klik(p, zaal[0], WapenVaandelBlok.Soort.EER, 11);
            Z8Wapens.klik(p, zaal[0], WapenVaandelBlok.Soort.MOL, 0);
            helper.assertTrue(helper.getLevel().getBlockEntity(zaal[0]) instanceof WapenVaandelBlok.Leeg, "the renderer's hook");
        } finally {
            for (BlockPos z : zaal) {
                if (z != null) {
                    Z8Wapens.TEST_ORDE.remove(z);
                }
            }
            Z8WapenData.van(s).wis(p.getUUID());
        }
        helper.succeed();
    }

    /** The world states the map builder has to place, and which castle a spot belongs to. */
    @GuhTest(template = "empty", batch = B)
    public static void plekken(GameTestHelper helper) {
        for (String o : Z8Wapens.ORDES) {
            for (int n = 1; n <= 4; n++) {
                BlockState b = Z8WapenRegistry.opPlek("z8_vaandel_" + o + "_" + n);
                helper.assertTrue(b != null && b.getValue(WapenVaandelBlok.SOORT) == (n < 3 ? WapenVaandelBlok.Soort.POORT : WapenVaandelBlok.Soort.ZAAL), o + n);
                BlockPos plek = nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken.plek("z8_vaandel_" + o + "_" + n);
                helper.assertTrue(plek == null || Z8Wapens.orde(plek).equals(o), "the spot of " + o + " is " + o + "'s");
            }
        }
        for (int n = 1; n <= 12; n++) {
            BlockState b = Z8WapenRegistry.opPlek("anker_z8_rij_van_eer_" + n);
            helper.assertTrue(b != null && b.getValue(WapenVaandelBlok.SOORT) == WapenVaandelBlok.Soort.EER && b.getValue(WapenVaandelBlok.NUMMER) == n - 1, "row " + n);
        }
        helper.assertTrue(Z8WapenRegistry.opPlek("z8_vijfde_vaandel").getValue(WapenVaandelBlok.SOORT) == WapenVaandelBlok.Soort.MOL, "the moles");
        helper.assertTrue(Z8WapenRegistry.opPlek("z8_rij_van_eer") == null && Z8WapenRegistry.opPlek("z8_atelier") == null && Z8WapenRegistry.opPlek("z8_vaandel_das_1") == null,
                "nothing on the rest");
        helper.succeed();
    }

    /** Trumpets: a knight of all three, once per visit, five minutes apart; twenty different wrong calls. */
    @GuhTest(template = "empty", batch = B)
    public static void trompetje(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        long t = 10_000_000L;
        helper.assertTrue(!Z8Wapens.groet(p, true, t), "nobody's knight: no trumpets");
        ridder(p, "hert", "zwaan");
        helper.assertTrue(!Z8Wapens.groet(p, true, t), "two orders: no trumpets");
        ridder(p, "beer");
        helper.assertTrue(Z8Wapens.groet(p, true, t), "all three: trumpets");
        helper.assertTrue(!Z8Wapens.groet(p, true, t + 3_600_000), "once per visit");
        Z8Wapens.groet(p, false, t);
        helper.assertTrue(!Z8Wapens.groet(p, true, t + 60_000), "not within five minutes");
        Z8Wapens.groet(p, false, t);
        helper.assertTrue(Z8Wapens.groet(p, true, t + 301_000), "a later visit");
        Language taal = Language.getInstance();
        List<String> gezien = new ArrayList<>();
        for (int i = 1; i <= Z8Wapens.ROEPEN; i++) {
            String key = Z8Wapens.K + "roep." + i;
            helper.assertTrue(taal.has(key) && !gezien.contains(taal.getOrDefault(key)), "call " + i);
            gezien.add(taal.getOrDefault(key));
        }
        Z8Wapens.uitgelogd(p.getUUID());
        helper.succeed();
    }
}
