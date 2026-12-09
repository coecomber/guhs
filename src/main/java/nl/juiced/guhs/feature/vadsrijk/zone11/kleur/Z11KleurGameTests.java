package nl.juiced.guhs.feature.vadsrijk.zone11.kleur;

import java.util.ArrayList;
import java.util.List;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11StandPayload;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11DecorBlok.Soort;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11TintBlok;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 11 kleur: tint per flag (the palette and the per-spot freedom behind a wave), decor per viewer, npc sets per viewer (two players), the
 * bitset and its sync, the Oog's size per zone, the ring geometry. The drawing itself is client side (judged in the test client).
 * Run: {@code runGameTestServer -Pgt=Z11Kleur}.
 */
public class Z11KleurGameTests {
    private static final String B = "zone11_kleur";

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    private static void af(GameTestHelper helper, List<String> fout) {
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        Questlog.wisAlles(p);
        Spelers.data(p).extra.remove(Z11Kleur.DATA);
        Spelers.data(p).gezien.remove("vahoegje:keizer");
        return p;
    }

    private static int alfa(int argb) {
        return argb >>> 24;
    }

    /** Tint per flag: grey and freed differ for every kind and layer, overlays are cut away while grey, the wave frees by distance. */
    @GuhTest(template = "empty", batch = B)
    public static void tintPerVlag(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        for (Z11TintBlok.Soort s : Z11TintBlok.Soort.values()) {
            for (int ring = 1; ring <= 5; ring++) {
                for (int laag = 0; laag < Z11Palet.lagen(s); laag++) {
                    int grijs = Z11Palet.kleur(s, ring, 3, laag, false), vrij = Z11Palet.kleur(s, ring, 3, laag, true);
                    eis(fout, s + " ring " + ring + " layer " + laag + " differs", grijs != vrij);
                    eis(fout, s + " freed layer " + laag + " is drawn", alfa(vrij) == 255);
                }
            }
        }
        eis(fout, "grass flower specks gone while grey", alfa(Z11Palet.kleur(Z11TintBlok.Soort.GRAS, 1, 0, 2, false)) == 0);
        eis(fout, "leaves gone while grey (bare twigs)", alfa(Z11Palet.kleur(Z11TintBlok.Soort.BLAD, 1, 0, 1, false)) == 0
                && alfa(Z11Palet.kleur(Z11TintBlok.Soort.BLAD, 1, 0, 0, false)) == 255);
        eis(fout, "pipe blossom gone while grey", alfa(Z11Palet.kleur(Z11TintBlok.Soort.LEIDING, 2, 0, 1, false)) == 0);
        eis(fout, "grey buds stay (petals grey, not cut)", alfa(Z11Palet.kleur(Z11TintBlok.Soort.BLOEM, 1, 0, 1, false)) == 255);
        eis(fout, "every house its own colour", Z11Palet.kleur(Z11TintBlok.Soort.VERF, 1, 0, 0, true) != Z11Palet.kleur(Z11TintBlok.Soort.VERF, 1, 2, 0, true)
                && Z11Palet.kleur(Z11TintBlok.Soort.VERF, 1, 0, 0, false) == Z11Palet.kleur(Z11TintBlok.Soort.VERF, 1, 2, 0, false));
        // the client's view: bits, and a wave running for ring 1 from (0, 0)
        Z11Kleur.Client.wis();
        Z11Kleur.Client.zet(Z11Kleur.ringBit(2), true);
        eis(fout, "client: ring 2 freed, ring 1 not", Z11Kleur.Client.vrij(2) && !Z11Kleur.Client.vrij(1) && Z11Kleur.Client.vrijOp(2, 999, 999));
        Z11Golf g = new Z11Golf(1, 0, 0, 10, 110);
        Z11Kleur.Client.golf(g, 0);
        eis(fout, "wave at 0: nothing freed yet", !Z11Kleur.Client.vrijOp(1, 1, 1));
        Z11Kleur.Client.golfT(Z11Golf.B);
        double r = g.straal(Z11Golf.B);
        eis(fout, "wave half way: freed behind the front, grey ahead (r " + r + ")", r > 20 && r < 110 && Z11Kleur.Client.vrijOp(1, r - 5, 0) && !Z11Kleur.Client.vrijOp(1, r + 5, 0));
        eis(fout, "the wave only touches its own ring", Z11Kleur.Client.vrijOp(2, r + 50, 0));
        eis(fout, "after the wave everything of the ring", g.straal(Z11Golf.DUUR) > 110 && g.voorbij(100, 40, Z11Golf.DUUR));
        double vorig = -1;
        boolean stijgt = true;
        for (int t = 0; t <= Z11Golf.DUUR; t += 5) {
            double rr = g.straal(t);
            stijgt &= rr >= vorig - 1e-6;
            vorig = rr;
        }
        eis(fout, "the front never goes back", stijgt);
        Z11Golf groot = Z11Golf.van(1, 5918, -3224, 5600, -2900, 0);
        eis(fout, "a real ring: reaches the far side of land I", groot.rMax() > 1000 && groot.straal(Z11Golf.DUUR - 1) > 900);
        Z11Kleur.Client.wis();
        // the blocks: ring property, no random ticks (nothing grows, spreads or decays)
        for (var d : Z11KleurRegistry.TINT) {
            BlockState st = d.get().defaultBlockState();
            eis(fout, d.getId() + " has ring", st.hasProperty(Z11TintBlok.RING) && Z11TintBlok.ring(st) == 1);
            eis(fout, d.getId() + " does not tick", !st.isRandomlyTicking());
        }
        af(helper, fout);
    }

    /** Decor per viewer: the same block shows grey to one player and freed to another; wall parts follow the gate flags. */
    @GuhTest(template = "empty", batch = B)
    public static void decorPerKijker(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        ServerPlayer a = speler(helper), b = speler(helper);
        try {
            Z11Kleur.zetRing(a, 1, true);
            Z11Kleur.zetPoort(a, 2, true);
            int ba = Z11Kleur.bits(a), bb = Z11Kleur.bits(b);
            eis(fout, "poster: A freed, B grey", Z11DecorBlok.vrijVoor(Soort.POSTER, 1, ba) && !Z11DecorBlok.vrijVoor(Soort.POSTER, 1, bb));
            eis(fout, "pump of ring 2 grey for both", !Z11DecorBlok.vrijVoor(Soort.POMP, 2, ba) && !Z11DecorBlok.vrijVoor(Soort.POMP, 2, bb));
            eis(fout, "gate 2 open for A only (doors, setting)", Z11DecorBlok.vrijVoor(Soort.POORTDEUR_2, 1, ba) && !Z11DecorBlok.vrijVoor(Soort.POORTDEUR_2, 1, bb)
                    && Z11DecorBlok.vrijVoor(Soort.VATTING_2, 1, ba) && !Z11DecorBlok.vrijVoor(Soort.VATTING_1, 1, ba));
            eis(fout, "tower band: its ring = its wall", Z11DecorBlok.vrijVoor(Soort.TORENBAAN, 2, ba) && !Z11DecorBlok.vrijVoor(Soort.TORENBAAN, 1, ba));
            eis(fout, "Schaal empty and the back there before the finale", !Z11DecorBlok.zichtbaar(Soort.SCHAAL_VOL, 5, ba)
                    && Z11DecorBlok.zichtbaar(Soort.KEIZERRUG, 5, ba));
            Z11Kleur.zetRing(a, 5, true);
            nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand.zet(a, nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids.VLAG_SCHAAL_VOL, true);
            ba = Z11Kleur.bits(a);
            eis(fout, "after the finale for A: Schaal full, back gone; B still the old", Z11DecorBlok.zichtbaar(Soort.SCHAAL_VOL, 5, ba)
                    && !Z11DecorBlok.zichtbaar(Soort.KEIZERRUG, 5, ba) && Z11DecorBlok.zichtbaar(Soort.KEIZERRUG, 5, bb));
            // the block itself: placed, its anchor knows soort / ring / facing, and nothing collides
            ServerLevel sl = helper.getLevel();
            BlockPos p = helper.absolutePos(new BlockPos(2, 2, 2));
            sl.setBlock(p, Z11KleurRegistry.DECOR.get().defaultBlockState().setValue(Z11DecorBlok.SOORT, Soort.JAKNIKKER).setValue(Z11TintBlok.RING, 2)
                    .setValue(Z11DecorBlok.FACING, Direction.EAST), Block.UPDATE_ALL);
            eis(fout, "anchor", sl.getBlockEntity(p) instanceof Z11DecorBlok.Anker k && k.soort() == Soort.JAKNIKKER && k.ring() == 2 && k.facing() == Direction.EAST);
            eis(fout, "no collision", sl.getBlockState(p).getCollisionShape(sl, p).isEmpty());
            eis(fout, "gate numbers", Soort.POORTDEUR_4.poort() == 4 && Soort.VATTING_1.poort() == 1 && Soort.POMP.poort() == 0 && Soort.TORENBAAN.muur());
            // the gate parts face the gate's real angle (outward), not a compass direction
            for (int n = 1; n <= 4; n++) {
                double h = Math.toRadians(Z11Ring.POORT_HOEK[n - 1]);
                double yaw = Math.toRadians(Z11DecorBlok.poortYaw(n));
                double fx = -Math.sin(yaw), fz = Math.cos(yaw);   // Minecraft yaw -> the direction its front looks
                eis(fout, "gate " + n + " faces outward", Math.abs(fx - Math.cos(h)) < 1e-6 && Math.abs(fz + Math.sin(h)) < 1e-6
                        && Math.abs(Z11DecorBlok.poortYaw(n) % 90) > 1);
            }
            eis(fout, "garden switches", Z11DecorBlok.moestuin(2).equals("zone11_moestuin_2") && Z11Stand.SCHAKELAARS.contains(Z11DecorBlok.moestuin(3))
                    && !Z11DecorBlok.vrijVoor(Soort.MOESTUIN, 1, -1));
            eis(fout, "wave of ring II from the main tap", Z11Kleur.BRON.get(1).equals("zone11_hoofdkraan"));
        } finally {
            a.discard();
            b.discard();
        }
        af(helper, fout);
    }

    /** Npc sets per viewer: two players side by side each get their own set; the tracker asks (the mixin is in); the swap waits for the wave. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 200)
    public static void npcSetPerKijker(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        ServerPlayer a = speler(helper), b = speler(helper);
        ServerLevel sl = helper.getLevel();
        Pig voor = EntityType.PIG.create(sl, EntitySpawnReason.COMMAND), na = EntityType.PIG.create(sl, EntitySpawnReason.COMMAND),
                los = EntityType.PIG.create(sl, EntitySpawnReason.COMMAND);
        try {
            BlockPos o = helper.absolutePos(new BlockPos(3, 2, 3));
            for (Pig v : List.of(voor, na, los)) {
                v.snapTo(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 0);
                v.setNoAi(true);
                sl.addFreshEntity(v);
            }
            voor.addTag(Z11NpcSets.tag(1, false));
            na.addTag(Z11NpcSets.tag(1, true));
            eis(fout, "tags", Z11NpcSets.tag(1, false).equals("zone11_set:1:voor") && Z11NpcSets.tag(3, true).equals("zone11_set:3:na"));
            Z11Kleur.controleer(a, true);
            Z11Kleur.controleer(b, true);
            eis(fout, "both grey: both see the before set", Z11NpcSets.magZien(a, voor) && !Z11NpcSets.magZien(a, na) && Z11NpcSets.magZien(b, voor)
                    && !Z11NpcSets.magZien(b, na));
            Z11Kleur.zetRing(a, 1, true);
            eis(fout, "A freed: a wave runs", Z11Kleur.golf(a) != null && Z11Kleur.golf(a).golf().ring() == 1);
            boolean ver = Z11Kleur.golf(a).golf().straal(0) < Z11Kleur.golf(a).golf().rMax();
            eis(fout, "while the wave has not reached them, A still sees the before set", !ver || Z11NpcSets.magZien(a, voor) && !Z11NpcSets.magZien(a, na));
            Z11Kleur.klaarGolf(a);
            eis(fout, "after the wave A sees the after set, B still the before set", !Z11NpcSets.magZien(a, voor) && Z11NpcSets.magZien(a, na)
                    && Z11NpcSets.magZien(b, voor) && !Z11NpcSets.magZien(b, na));
            eis(fout, "entities without a set: everybody", Z11NpcSets.magZien(a, los) && Z11NpcSets.magZien(b, los));
            eis(fout, "the tracker asks (the mixin is in)", !voor.broadcastToPlayer(a) && na.broadcastToPlayer(a) && voor.broadcastToPlayer(b)
                    && !na.broadcastToPlayer(b));
            Z11Kleur.zetRing(a, 1, false);
            eis(fout, "grey again: back to before", Z11NpcSets.magZien(a, voor) && !Z11NpcSets.magZien(a, na));
        } finally {
            voor.discard();
            na.discard();
            los.discard();
            a.discard();
            b.discard();
        }
        af(helper, fout);
    }

    /** One source of truth: the bits come from the contract's Z11Stand (Z11Ids names); a ring flip starts the wave; the client listeners hear the old bits. */
    @GuhTest(template = "empty", batch = B)
    public static void bitsUitZ11Stand(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        ServerPlayer p = speler(helper);
        try {
            eis(fout, "fresh: nothing", Z11Kleur.bits(p) == 0);
            Z11Kleur.controleer(p, true);
            eis(fout, "joining: no wave", Z11Kleur.golf(p) == null);
            Z11Stand.zet(p, Z11Ids.poortVlag(4), true);
            Z11Stand.zet(p, Z11Ids.VLAG_VLEUGELS_VASTELAND, true);
            eis(fout, "flag names of the contract", Z11Kleur.vlagRing(3).equals(Z11Ids.ringVrij(3)) && Z11Kleur.vlagRing(5).equals(Z11Ids.VLAG_KEIZER)
                    && Z11Ids.poortVlag(2).equals("zone11_poort2"));
            Z11Stand.zet(p, Z11Ids.ringVrij(3), true);   // (verhaal at the start of grauw_weg_3: the hook starts the wave)
            int b = Z11Kleur.bits(p);
            eis(fout, "bits from Z11Stand", Z11Kleur.vrij(b, 3) && !Z11Kleur.vrij(b, 1) && Z11Kleur.poortOpen(b, 4) && !Z11Kleur.poortOpen(b, 3)
                    && (b & Z11Kleur.VLEUGELS_VASTELAND) != 0 && (b & Z11Kleur.VLEUGELS_EILANDEN) == 0 && (b & Z11Kleur.SCHAAL_VOL) == 0);
            eis(fout, "the flip of ring 3 started its wave (via Z11Stand.BIJ_VLAG)", Z11Kleur.golf(p) != null && Z11Kleur.golf(p).golf().ring() == 3);
            Z11Kleur.klaarGolf(p);
            Z11Kleur.controleer(p, false);
            eis(fout, "no second wave without a new flip", Z11Kleur.golf(p) == null);
            Z11Stand.zet(p, Z11Ids.VLAG_KEIZER, true);
            Z11Stand.zet(p, Z11Ids.VLAG_SCHAAL_VOL, true);
            int k = Z11Kleur.bits(p);
            eis(fout, "keizer_verslagen = ring 5 = the Oog's bit; the full Schaal its own", Z11Kleur.vrij(k, 5) && (k & Z11Kleur.KEIZER) != 0
                    && (k & Z11Kleur.SCHAAL_VOL) != 0);
            eis(fout, "the wave starts at the contract's place or the gate", Z11Kleur.bron(1, 0, 0, null).length == 3
                    && Z11Kleur.bron(1, 10, 10, new double[] {0, 0})[2] == Z11Proef.BEREIK);
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            Z11KleurPayloads.Proef pr = new Z11KleurPayloads.Proef(true, 6380, -3640);
            Z11KleurPayloads.Proef.STREAM_CODEC.encode(buf, pr);
            eis(fout, "the proof payload over the line", Z11KleurPayloads.Proef.STREAM_CODEC.decode(buf).equals(pr));
            int[] gehoord = {-2};
            java.util.function.IntConsumer h = oud -> gehoord[0] = oud;
            Z11Kleur.Client.wis();
            Z11Kleur.Client.BIJ.add(h);
            try {
                Z11Kleur.Client.zet(Z11Kleur.bits(new Z11StandPayload(1 << Z11Stand.VLAGGEN.indexOf(Z11Ids.ringVrij(2)), 0, 0)), true);
                eis(fout, "client: a fresh start says -1 (draw everything)", gehoord[0] == -1 && Z11Kleur.Client.vrij(2));
                Z11Kleur.Client.zet(Z11Kleur.ringBit(2) | Z11Kleur.ringBit(3), false);
                eis(fout, "client: told the old bits", gehoord[0] == Z11Kleur.ringBit(2) && Z11Kleur.Client.vrij(3));
                gehoord[0] = -2;
                Z11Kleur.Client.zet(Z11Kleur.ringBit(2) | Z11Kleur.ringBit(3), false);
                eis(fout, "client: the same bits again are quiet", gehoord[0] == -2);
            } finally {
                Z11Kleur.Client.BIJ.remove(h);
                Z11Kleur.Client.wis();
            }
        } finally {
            p.discard();
        }
        af(helper, fout);
    }

    /** Het Oog: its size per zone (grey before the finale, pink and small after), smooth between zones; the far Burcht; the ring geometry. */
    @GuhTest(template = "empty", batch = B)
    public static void oogMaatPerZone(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        int[][] verwacht = {{1, 11}, {2, 11}, {3, 11}, {4, 13}, {5, 13}, {6, 16}, {7, 16}, {8, 20}, {9, 20}, {10, 26}, {11, 60}};
        for (int[] v : verwacht) {
            eis(fout, "grey Oog in zone " + v[0] + " = " + v[1], Z11OogMaat.maat(v[0], false) == v[1]);
            eis(fout, "pink after the finale in zone " + v[0], Z11OogMaat.maat(v[0], true) == (v[0] == 11 ? 20 : 11));
        }
        eis(fout, "zone at the Schaal = 11", Z11OogMaat.zone(6380, 150, -3640) == 11);
        eis(fout, "zone in the middle of the berg = 10", Z11OogMaat.zone(5100, 120, -3000) == 10);
        eis(fout, "zone 1 at the start", Z11OogMaat.zone(0, 100, 0) == 1);
        eis(fout, "zone 9", Z11OogMaat.zone(5900, 100, -1200) == 9);
        float[] mid = Z11OogMaat.grootte(6300, 120, -3500, false);
        eis(fout, "deep in zone 11: a quarter of the sky (" + mid[0] + ")", Math.abs(mid[0] - 60) < 0.01 && mid[1] > 0.99);
        float[] een = Z11OogMaat.grootte(0, 100, 0, false);
        eis(fout, "on the islands: small", Math.abs(een[0] - 11) < 0.01 && een[1] == 0);
        // smooth: walking from zone 10 into 11 the size never jumps more than a little per 25 blocks
        float vorig = Z11OogMaat.grootte(5400, 110, -3000, false)[0], sprong = 0;
        for (int x = 5425; x <= 6000; x += 25) {
            float g = Z11OogMaat.grootte(x, 110, -3000 - (x - 5400) * 0.4, false)[0];
            sprong = Math.max(sprong, Math.abs(g - vorig));
            vorig = g;
        }
        eis(fout, "no jump between zones (max " + sprong + " per 25 blocks)", sprong <= 34 * 3 / 10f + 0.01f);
        eis(fout, "the Burcht from far in the west", Z11OogMaat.burcht(5000, 100, -3000) != null && Z11OogMaat.burcht(4000, 100, -2500) != null);
        eis(fout, "not from close by (the real build) nor from the east nor from the islands", Z11OogMaat.burcht(6400, 150, -3650) == null
                && Z11OogMaat.burcht(6700, 100, -3700) == null && Z11OogMaat.burcht(0, 100, 0) == null);
        int knippers = 0;
        for (long t = 0; t < 24000; t++) {
            if (Z11OogMaat.knipper(3, t) > 0.5f) {
                knippers++;
            }
        }
        eis(fout, "after the finale it blinks once a night (" + knippers + " ticks shut)", knippers > 0 && knippers < 8);
        // the rings
        eis(fout, "ring at the Schaal = 5", Z11Ring.ring(6380, -3640) == 5);
        double[] g1 = Z11Ring.poort(1);
        eis(fout, "gate 1 where the table has it (5918, -3224)", Math.abs(g1[0] - 5918) < 6 && Math.abs(g1[1] + 3224) < 6);
        eis(fout, "rings outward", Z11Ring.ring(6380 - 200, -3640) == 4 && Z11Ring.ring(6380 - 360, -3640) == 3 && Z11Ring.ring(6380 - 530, -3640) == 2
                && Z11Ring.ring(6380 - 720, -3640) == 1);
        float[] w = Z11Ring.mengsel(6380 - Z11Ring.muur(180, 2), -3640, 24);
        float som = 0;
        for (int n = 1; n <= 5; n++) {
            som += w[n];
        }
        eis(fout, "on wall 2 the looks of ring 2 and 3 blend", Math.abs(som - 1) < 1e-4 && w[2] > 0.2 && w[3] > 0.2);
        af(helper, fout);
    }
}
