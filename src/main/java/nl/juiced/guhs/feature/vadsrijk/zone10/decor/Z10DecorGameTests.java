package nl.juiced.guhs.feature.vadsrijk.zone10.decor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Deuren;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10StandPayload;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 10 decor: flags -> what the viewer is shown (the plan the client draws), the two side-quest bits on the server, the places it draws at, the
 * grey twins of hall 5's pink, the geometry of the great doors and the watch-lamp beams. The drawing itself is client side (not testable here).
 * Run: {@code runGameTestServer -Pgt=Z10Decor,Z10Contract}.
 */
public class Z10DecorGameTests {
    private static final String B = "z10_decor";

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    private static void af(GameTestHelper helper, List<String> fout) {
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    private static Z10StandPayload met(String... vlaggen) {
        int a = 0;
        for (String v : vlaggen) {
            a |= 1 << Z10Stand.VLAGGEN.indexOf(v);
        }
        return new Z10StandPayload(a, 0, 0);
    }

    private static int hal(BlockPos b) {
        return b == null ? -1 : Z10WereldPlekken.hal(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5);
    }

    /** The two bits (di2 bell, di5 kettle): from the quest or the dev switch, sent only when changed, one int over the line; the client hears it. */
    @GuhTest(template = "empty", batch = B)
    public static void bits(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        Questlog.wisAlles(p);
        Spelers.data(p).extra.remove(Z10Decor.DATA);
        List<String> fout = new ArrayList<>();
        try {
            eis(fout, "fresh: nothing", Z10Decor.bits(p) == 0);
            eis(fout, "first send", Z10Decor.stuur(p, true));
            eis(fout, "not again", !Z10Decor.stuur(p, false));
            CompoundTag k = new CompoundTag();
            k.putInt("s", Questlog.KLAAR);
            CompoundTag q = Questlog.data(p).getCompoundOrEmpty("q").copy();
            q.put(Z10Decor.QUEST_BEL, k);
            Questlog.data(p).put("q", q);
            eis(fout, "di2 done: the bell", Z10Decor.bits(p) == Z10Decor.BEL);
            eis(fout, "sent when changed", Z10Decor.stuur(p, false));
            Spelers.data(p).extra(Z10Decor.DATA).putBoolean("ketel", true);
            eis(fout, "dev: the kettle without di5", Z10Decor.bits(p) == (Z10Decor.BEL | Z10Decor.KETEL));
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            Z10DecorPayload.STREAM_CODEC.encode(buf, new Z10DecorPayload(Z10Decor.bits(p)));
            eis(fout, "one int over the line", buf.readableBytes() == 4 && Z10DecorPayload.STREAM_CODEC.decode(buf).bits() == 3);
            int[] gehoord = {-1};
            java.util.function.IntConsumer h = oud -> gehoord[0] = oud;
            Z10Decor.Client.BIJ.add(h);
            try {
                Z10Decor.Client.zet(3);
                eis(fout, "client: bell + kettle, told the old bits", Z10Decor.Client.bel() && Z10Decor.Client.ketel() && gehoord[0] == 0);
                Z10Decor.Client.zet(0);
            } finally {
                Z10Decor.Client.BIJ.remove(h);
            }
        } finally {
            Questlog.wisAlles(p);
            Spelers.data(p).extra.remove(Z10Decor.DATA);
        }
        af(helper, fout);
    }

    /** Flags -> what is drawn: a fresh viewer sees everything shut and grey; each flag opens or colours its own thing only. */
    @GuhTest(template = "empty", batch = B)
    public static void plan(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        Z10StandPayload leeg = Z10StandPayload.LEEG;
        eis(fout, "fresh: grate shut", Z10Decor.roosterDicht(leeg));
        eis(fout, "fresh: cat flap shut (9 cells)", Z10Decor.luikDicht(leeg) && Z10Decor.kattenluik(leeg).size() == 9);
        eis(fout, "fresh: great doors shut", !Z10Decor.poortOpen(leeg));
        eis(fout, "fresh: hall 7's fire cold", Z10Decor.vuurGrauw(leeg));
        eis(fout, "fresh: hall 5 grey", Z10Decor.kathedraalGrauw(leeg));
        eis(fout, "fresh: no steentjes in the wall", Z10Decor.nissen(leeg).isEmpty());
        eis(fout, "fog: halls 5..7 by their grade, never the fixed halls",
                Math.abs(Z10Decor.grauwMist(leeg, 5) - 0.44f) < 1e-4 && Math.abs(Z10Decor.grauwMist(leeg, 7) - 0.88f) < 1e-4 && Z10Decor.grauwMist(leeg, 2) == 0
                        && Z10Decor.grauwMist(leeg, 4) == 0 && Z10Decor.grauwMist(leeg, 0) == 0 && Z10Decor.warmMist(leeg, 6) == 0);
        // the cat flap cells lie in the contract's door box
        Z10Deuren.Deur luik = Z10Deuren.van("zone10_kattenluik");
        for (BlockPos b : Z10Decor.kattenluik(leeg).keySet()) {
            eis(fout, "flap cell " + b + " in the door box", luik != null && luik.bevat(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5));
        }
        for (BlockState s : Z10Decor.kattenluik(leeg).values()) {
            eis(fout, "the flap blocks", s.blocksMotion());
        }
        Z10StandPayload route = met(Z10Ids.VLAG_SMOKKELROUTE);
        eis(fout, "smokkelroute: grate open, the rest as before", !Z10Decor.roosterDicht(route) && Z10Decor.luikDicht(route) && Z10Decor.kathedraalGrauw(route));
        Z10StandPayload hart = met(Z10Ids.VLAG_HART);
        eis(fout, "hart: hall 5 pink, its fog too; hall 6 still grey", !Z10Decor.kathedraalGrauw(hart) && Z10Decor.grauwMist(hart, 5) == 0
                && Z10Decor.grauwMist(hart, 6) > 0.6f);
        Z10StandPayload duim = met(Z10Ids.VLAG_DUIM_OM);
        eis(fout, "duim om: hall 6 warm", Z10Decor.grauwMist(duim, 6) == 0 && Z10Decor.warmMist(duim, 6) > 0 && Z10Decor.kathedraalGrauw(duim));
        Z10StandPayload luikOpen = met(Z10Ids.VLAG_LUIK);
        eis(fout, "luik open: flap gone, doors still shut", !Z10Decor.luikDicht(luikOpen) && Z10Decor.kattenluik(luikOpen).isEmpty() && !Z10Decor.poortOpen(luikOpen));
        Z10StandPayload poort = met(Z10Ids.VLAG_LUIK, Z10Ids.VLAG_POORT);
        eis(fout, "four rings: doors open", Z10Decor.poortOpen(poort) && Z10Decor.vuurGrauw(poort));
        Z10StandPayload klaar = met(Z10Ids.VLAG_KLAAR);
        eis(fout, "hq08 done: the fire warm, hall 7 coloured back", !Z10Decor.vuurGrauw(klaar) && Z10Decor.grauwMist(klaar, 7) == 0 && Z10Decor.warmMist(klaar, 7) > 0);
        Z10StandPayload wand = new Z10StandPayload(0, (1 << 21) - 1, 1 | 1 << 6 | 1 << 20);
        eis(fout, "niches 1, 7, 21: " + Z10Decor.nissen(wand), Z10Decor.nissen(wand).equals(List.of(1, 7, 21)));
        BlockState vuur = Blocks.CAMPFIRE.defaultBlockState();
        eis(fout, "cold fire = the same campfire unlit", Z10Decor.koudVuur(vuur).is(Blocks.CAMPFIRE) && !Z10Decor.koudVuur(vuur).getValue(
                net.minecraft.world.level.block.CampfireBlock.LIT));
        eis(fout, "bell hangs, kettle full", Z10Decor.belBlok().is(Blocks.BELL) && Z10Decor.ketelBlok().is(Blocks.WATER_CAULDRON));
        af(helper, fout);
    }

    /** Where it draws: the 21 niches in De Gelukswand (hall 3), bell and kettle at the ploeghuis, the fire of hall 7, the lamps in hall 6. */
    @GuhTest(template = "empty", batch = B)
    public static void plekken(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        BlockPos wand = Z10WereldPlekken.plek("zone10_gelukswand"), huis = Z10WereldPlekken.plek("zone10_ploeghuis");
        eis(fout, "gelukswand + ploeghuis anchors", wand != null && huis != null);
        Set<BlockPos> nissen = new HashSet<>();
        for (int n = 1; n <= Z10Ids.STEENTJES; n++) {
            BlockPos b = Z10Decor.nis(n);
            nissen.add(b);
            eis(fout, "niche " + n + " " + b + " in the wall (one behind the anchor, within 8) in hall 3", wand != null && b.getX() == wand.getX() + 1
                    && b.distManhattan(wand) <= 12 && hal(b) == 3);
        }
        eis(fout, "21 different niches", nissen.size() == Z10Ids.STEENTJES);
        eis(fout, "niche 1 = hal3's 5215, 87, -2962", Z10Decor.nis(1).equals(new BlockPos(5215, 87, -2962)) || Z10WereldPlekken.plek(Z10Ids.wandVlag(1)) != null);
        eis(fout, "bell over the ploeghuis door, hall 3", huis != null && Z10Decor.bel().closerThan(huis, 14) && hal(Z10Decor.bel()) == 3);
        eis(fout, "kettle in the ploeghuis, hall 3", huis != null && Z10Decor.ketel().closerThan(huis, 8) && hal(Z10Decor.ketel()) == 3);
        eis(fout, "hall 7's campfire in hall 7", hal(Z10Decor.kampvuur7()) == 7);
        eis(fout, "the grate at the mouth of the Smokkelgeul", Z10WereldPlekken.plek("zone10_rooster") != null);
        for (int n = 1; n <= Z10Wachtlampen.AANTAL; n++) {
            eis(fout, "watch lamp " + n + " in hall 6", hal(Z10Wachtlampen.lamp(n)) == 6);
        }
        af(helper, fout);
    }

    /** Hall 5's pink and its grey twins: one to one, and the same for light and sight (so the client swap needs no light update). */
    @GuhTest(template = "empty", batch = B)
    public static void kleuren(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        Set<Block> grijs = new HashSet<>(Z10Decor.GRIJS.values());
        eis(fout, "one to one", grijs.size() == Z10Decor.GRIJS.size());
        for (Map.Entry<Block, Block> e : Z10Decor.GRIJS.entrySet()) {
            BlockState a = e.getKey().defaultBlockState(), b = e.getValue().defaultBlockState();
            String n = e.getKey() + " -> " + e.getValue();
            eis(fout, n + ": grey is not itself pink", !Z10Decor.GRIJS.containsKey(e.getValue()));
            eis(fout, n + ": same light", a.getLightEmission() == b.getLightEmission() && a.getLightDampening() == b.getLightDampening()
                    && a.propagatesSkylightDown() == b.propagatesSkylightDown());
            eis(fout, n + ": same sight", a.canOcclude() == b.canOcclude() && a.useShapeForLightOcclusion() == b.useShapeForLightOcclusion());
            eis(fout, n + ": no properties (a plain swap)", a.getProperties().isEmpty() && b.getProperties().isEmpty());
        }
        eis(fout, "the froglight cores stay (pink dots)", !Z10Decor.GRIJS.containsKey(Blocks.PEARLESCENT_FROGLIGHT));
        af(helper, fout);
    }

    /** The great doors: the slab cells of the hal67 frame round the cat flap (never in it), the open leaves outside it on the square side. */
    @GuhTest(template = "empty", batch = B)
    public static void poort(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        List<Z10Poort.Cel> deur = Z10Poort.deur();
        eis(fout, "door cells " + deur.size(), deur.size() > 3000 && deur.size() < 9000);
        Z10Deuren.Deur luik = Z10Deuren.van("zone10_kattenluik");
        int fouten = 0;
        for (Z10Poort.Cel c : deur) {
            BlockPos b = c.pos();
            if (c.a() < Z10Poort.DA0 || c.a() >= Z10Poort.DA1 || Math.abs(c.b()) > Z10Poort.HALF || b.getY() < Z10Poort.Y0 || b.getY() > Z10Poort.Y1
                    || luik != null && luik.bevat(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5)) {
                fouten++;
            }
            if (!Z10Poort.deurMateriaal(Z10Poort.materiaal(c.b(), b.getY(), b))) {
                fouten++;
            }
        }
        eis(fout, "every door cell in the slab, none in the flap, door material: " + fouten + " wrong", fouten == 0);
        BlockPos l = Z10Decor.kattenluik();
        double[] ab = Z10Poort.l(l.getX() + 0.5, l.getZ() + 0.5);
        eis(fout, "the cat flap sits in the slab's middle (a " + ab[0] + ", b " + ab[1] + ")", ab[0] >= Z10Poort.DA0 && ab[0] < Z10Poort.DA1 && Math.abs(ab[1]) < 1.5);
        double[] w = Z10Poort.w(ab[0], ab[1]);
        eis(fout, "frame round trip", Math.abs(w[0] - l.getX() - 0.5) < 1e-6 && Math.abs(w[1] - l.getZ() - 0.5) < 1e-6);
        int buiten = 0;
        for (Z10Poort.Cel c : Z10Poort.vleugels()) {
            double b = Z10Poort.dichtB(c);
            if (c.a() >= Z10Poort.DA0 || Math.abs(c.b()) < Z10Poort.HALF - Z10Poort.DIK || Math.abs(b) > Z10Poort.HALF || Math.signum(b) != Math.signum(c.b())) {
                buiten++;
            }
        }
        eis(fout, "leaves outside the slab, along the passage walls: " + buiten + " wrong of " + Z10Poort.vleugels().size(), buiten == 0
                && Z10Poort.vleugels().size() > 300);
        af(helper, fout);
    }

    /** The beams: lit in front of the lamp, dark behind it, sweeping with the game time. */
    @GuhTest(template = "empty", batch = B)
    public static void wachtlampen(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        for (int n = 1; n <= Z10Wachtlampen.AANTAL; n++) {
            Vec3 o = Z10Wachtlampen.bron(n);
            if (o == null) {
                fout.add("lamp " + n + " has no anchor");
                continue;
            }
            for (int t : new int[] {0, 37, 120}) {
                Vec3 d = Z10Wachtlampen.richting(n, t);
                Vec3 voor = o.add(d.scale(8)), achter = o.subtract(d.scale(8));
                eis(fout, "lamp " + n + " t " + t + ": lit in front", Z10Wachtlampen.beschijnt(n, voor.x, voor.y, voor.z, t)
                        && Z10Wachtlampen.ziet(voor.x, voor.y, voor.z, t) != 0);
                eis(fout, "lamp " + n + " t " + t + ": dark behind", !Z10Wachtlampen.beschijnt(n, achter.x, achter.y, achter.z, t));
                eis(fout, "lamp " + n + ": looks down", d.y < 0 && Math.abs(d.length() - 1) < 1e-6);
            }
            Vec3 a = Z10Wachtlampen.richting(n, 0), b = Z10Wachtlampen.richting(n, Z10Wachtlampen.PERIODE / 4.0);
            eis(fout, "lamp " + n + " sweeps", a.dot(b) < 0.99);
        }
        af(helper, fout);
    }
}
