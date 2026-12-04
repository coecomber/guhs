package nl.juiced.guhs.feature.vadsrijk.zone10.decor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10StandPayload;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 10 decor, the finishing slice: the story's world changes ({@link Z10Wereldstand}): flags -> what is drawn, the places (each in its
 * hall), the thumbs' motion, hall 6's warm swap (same light and shape), the strike bit on the server, the texts. The drawing itself is client
 * side. Run: {@code runGameTestServer -Pgt=Z10AfwerkDecor,Z10Decor,Z10Contract}.
 */
public class Z10AfwerkDecorGameTests {
    private static final String B = "z10_afwerk_decor";

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    private static void af(GameTestHelper helper, List<String> fout) {
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    private static Z10StandPayload met(int extra, String... vlaggen) {
        int a = extra;
        for (String v : vlaggen) {
            a |= 1 << Z10Stand.VLAGGEN.indexOf(v);
        }
        return new Z10StandPayload(a, 0, 0);
    }

    private static int hal(Vec3 v) {
        return Z10WereldPlekken.hal(v.x, v.y + 0.5, v.z);
    }

    private static int hal(BlockPos b) {
        return Z10WereldPlekken.hal(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5);
    }

    /** Flags -> what a viewer sees: each change waits for its own story step and goes when the story says so. */
    @GuhTest(template = "empty", batch = B)
    public static void plan(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        Z10StandPayload leeg = Z10StandPayload.LEEG;
        eis(fout, "fresh: no smoke, the thumbs press, the drills run, no candy, hall 6 cold",
                !Z10Wereldstand.rook(leeg) && Z10Wereldstand.duimenBewegen(leeg) && Z10Wereldstand.borenDraaien(leeg) && !Z10Wereldstand.snoepkoppen(leeg)
                        && !Z10Wereldstand.pers6Warm(leeg));
        eis(fout, "fresh: no refugees, no stalls, no signs, no boats", Z10Wereldstand.vluchtelingen(leeg) == 0 && !Z10Wereldstand.kraampjes(leeg)
                && !Z10Wereldstand.stakingsborden(leeg, 0) && !Z10Wereldstand.bootjes(leeg, true));
        Z10StandPayload raid = met(0, Z10Ids.VLAG_DUIM_OM);
        eis(fout, "after the raid: smoke, still thumbs, hall 6 warm", Z10Wereldstand.rook(raid) && !Z10Wereldstand.duimenBewegen(raid)
                && Z10Wereldstand.pers6Warm(raid));
        Z10StandPayload hart = met(0, Z10Ids.VLAG_HART);
        eis(fout, "after the heart: drills still with candy heads", !Z10Wereldstand.borenDraaien(hart) && Z10Wereldstand.snoepkoppen(hart));
        eis(fout, "refugees: 2 after hq01, 4 after the heart, 7 after hq08",
                Z10Wereldstand.vluchtelingen(met(1 << Z10Stand.BIT_HAL1)) == 2 && Z10Wereldstand.vluchtelingen(met(1 << Z10Stand.BIT_HAL1, Z10Ids.VLAG_HART)) == 4
                        && Z10Wereldstand.vluchtelingen(met(1 << Z10Stand.BIT_HAL1, Z10Ids.VLAG_HART, Z10Ids.VLAG_KLAAR)) == 7
                        && Z10Wereldstand.VLUCHTHOEK.size() == 7);
        eis(fout, "stalls after hq08 only", Z10Wereldstand.kraampjes(met(0, Z10Ids.VLAG_KLAAR)) && !Z10Wereldstand.kraampjes(raid));
        eis(fout, "strike signs: hq03 done, until the heart", Z10Wereldstand.stakingsborden(leeg, Z10Decor.STAKING)
                && !Z10Wereldstand.stakingsborden(hart, Z10Decor.STAKING) && !Z10Wereldstand.stakingsborden(leeg, Z10Decor.BEL | Z10Decor.KETEL));
        Z10StandPayload smokkel = met(0, Z10Ids.VLAG_SMOKKELROUTE);
        eis(fout, "boats: at night after hq02", Z10Wereldstand.bootjes(smokkel, true) && !Z10Wereldstand.bootjes(smokkel, false));
        af(helper, fout);
    }

    /** The places: each thing in its own hall (or on top), the boats over the lake's round, the signs and stalls where the halls built room. */
    @GuhTest(template = "empty", batch = B)
    public static void plekken(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        for (Z10Wereldstand.Figuur f : Z10Wereldstand.VLUCHTHOEK) {
            eis(fout, "refugee in hall 1: " + f.waar(), hal(f.waar()) == 1 && f.waar().distanceTo(Vec3.atCenterOf(Z10WereldPlekken.plek("zone10_vluchthoek"))) < 24);
        }
        for (Z10Wereldstand.Figuur f : Z10Wereldstand.verkopers()) {
            eis(fout, "seller in hall 7: " + f.waar(), hal(f.waar()) == 7);
        }
        for (Map.Entry<BlockPos, BlockState> e : Z10Wereldstand.kraamWaren().entrySet()) {
            eis(fout, "stall thing in hall 7: " + e.getKey(), hal(e.getKey()) == 7);
        }
        for (BlockPos b : Z10Wereldstand.stakingsBorden()) {
            eis(fout, "strike sign in Dieptal's town: " + b, hal(b) == 3 && b.distSqr(Z10WereldPlekken.plek("zone10_staking")) < 12 * 12);
        }
        for (Map.Entry<BlockPos, BlockState> e : Z10Wereldstand.pers6Blokken().entrySet()) {
            eis(fout, "hall 6 warm thing in hall 6: " + e.getKey(), hal(e.getKey()) == 6);
        }
        for (int k = 0; k < Z10Wereldstand.BOOTJES; k++) {
            for (int t = 0; t < 6000; t += 250) {
                double[] b = Z10Wereldstand.boot(k, t);
                eis(fout, "boat " + k + " at " + t + " on the lake of hall 2", Z10WereldPlekken.hal(b[0], Z10Wereldstand.MEER_Y, b[1]) == 2);
            }
        }
        eis(fout, "the round is a round", Z10Wereldstand.RONDE > 300 && Z10Wereldstand.RONDE < 400);
        BlockPos top = Z10WereldPlekken.plek("zone10_platte_top");
        for (BlockPos sp : Z10Wereldstand.spleten()) {
            eis(fout, "crack on De Platte Top: " + sp, top != null && sp.distSqr(top) < 20 * 20 && Z10Wereldstand.opPlatteTop(sp.getX(), sp.getY(), sp.getZ()));
        }
        for (BlockPos t : Z10Wereldstand.TOPPEN) {
            eis(fout, "peak high in the zone: " + t, t.getY() > 300 && nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.zoneVan(t.getX(), 100, t.getZ())
                    == nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones.Zone.Z10);
        }
        for (int n = 0; n < 3; n++) {
            eis(fout, "thumb " + n + " over hall 6", Z10WereldPlekken.hal(Z10Wereldstand.DUIM_X, 80, Z10Wereldstand.DUIM_Z[n]) == 6);
        }
        for (int n = 1; n <= 3; n++) {
            Z10Wereldstand.Boor b = Z10Wereldstand.boor(n);
            eis(fout, "drill " + n + ": head at its foot, the bit at the heart, in hall 5", hal(b.kop()) == 5 && b.kop().distanceTo(b.anker()) < 4
                    && Math.abs(Math.hypot(b.instap().x - Z10Wereldstand.HART_X, b.instap().z - Z10Wereldstand.HART_Z) - Z10Wereldstand.HART_R) < 0.01);
        }
        af(helper, fout);
    }

    /** The thumbs: rest, rise to the top, press down in a few ticks, one BOEM per round each, never all three at once; the built cells. */
    @GuhTest(template = "empty", batch = B)
    public static void duimen(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        for (int n = 0; n < 3; n++) {
            float max = 0;
            int boem = 0;
            for (long t = 0; t < 200; t++) {
                float h = Z10Wereldstand.duimHoogte(n, t);
                eis(fout, "height in range", h >= 0 && h <= Z10Wereldstand.DUIM_HOOG + 1e-4f);
                max = Math.max(max, h);
                if (Z10Wereldstand.duimBoem(n, t)) {
                    boem++;
                    eis(fout, "BOEM at the bottom", h == 0 && Z10Wereldstand.duimHoogte(n, t - 2) > 0.5f);
                }
            }
            eis(fout, "thumb " + n + " goes up to the top", max > Z10Wereldstand.DUIM_HOOG - 0.05f);
            eis(fout, "thumb " + n + ": one BOEM per round", boem == 1);
        }
        boolean samen = false;
        for (long t = 0; t < 200; t++) {
            samen |= Z10Wereldstand.duimBoem(0, t) && Z10Wereldstand.duimBoem(1, t) && Z10Wereldstand.duimBoem(2, t);
        }
        eis(fout, "never all three at once", !samen);
        int cz = Z10Wereldstand.DUIM_Z[1];
        eis(fout, "a thumb cell: iron in the capsule", Z10Wereldstand.duimCel(1, Z10Wereldstand.DUIM_X - 7, 140, cz, Blocks.IRON_BLOCK.defaultBlockState()));
        eis(fout, "not the slot wall, not the beam, not air", !Z10Wereldstand.duimCel(1, Z10Wereldstand.DUIM_X - 4, 120, cz + 5, Blocks.POLISHED_ANDESITE.defaultBlockState())
                && !Z10Wereldstand.duimCel(1, Z10Wereldstand.DUIM_X, 166, cz, Blocks.IRON_BLOCK.defaultBlockState())
                && !Z10Wereldstand.duimCel(1, Z10Wereldstand.DUIM_X - 7, 140, cz, Blocks.AIR.defaultBlockState()));
        eis(fout, "the rods are the thumb's", Z10Wereldstand.duimCel(1, Z10Wereldstand.DUIM_X - 4, 164, cz - 2, Blocks.POLISHED_BASALT.defaultBlockState()));
        af(helper, fout);
    }

    /** Hall 6 warm and the candy: one to one, the same light and the same shape (no light update, nothing that ticks), never a grey of hall 5. */
    @GuhTest(template = "empty", batch = B)
    public static void blokken(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        java.util.Set<BlockState> doel = new java.util.HashSet<>();
        for (Map.Entry<BlockState, BlockState> e : Z10Wereldstand.WARM.entrySet()) {
            BlockState a = e.getKey(), b = e.getValue();
            eis(fout, a + " -> " + b + ": same light and shape", a.getLightEmission() == b.getLightEmission() && a.canOcclude() == b.canOcclude()
                    && a.isSolidRender() == b.isSolidRender() && !b.isRandomlyTicking());
            eis(fout, b + ": once", doel.add(b));
        }
        eis(fout, "lamps and all pane states", Z10Wereldstand.WARM.containsKey(Blocks.SEA_LANTERN.defaultBlockState())
                && Z10Wereldstand.WARM.size() == 1 + Blocks.LIGHT_GRAY_STAINED_GLASS_PANE.getStateDefinition().getPossibleStates().size());
        BlockState wit = Z10Wereldstand.snoep(Blocks.IRON_BLOCK.defaultBlockState()), roze = Z10Wereldstand.snoep(Blocks.POLISHED_BLACKSTONE.defaultBlockState());
        eis(fout, "candy: white and pink, never a block hall 5's grey swaps", wit != null && roze != null && !Z10Decor.GRIJS.containsKey(wit.getBlock())
                && !Z10Decor.GRIJS.containsKey(roze.getBlock()) && Z10Wereldstand.snoep(Blocks.STONE.defaultBlockState()) == null);
        for (net.minecraft.world.level.block.Block b : Z10Wereldstand.blokken()) {
            eis(fout, b + " does not tick by itself", !b.defaultBlockState().isRandomlyTicking());
        }
        af(helper, fout);
    }

    /** The strike bit on the server (hq03 or the dev switch), and the texts of the signs and of De Platte Top. */
    @GuhTest(template = "empty", batch = B)
    public static void stakingEnTeksten(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        Questlog.wisAlles(p);
        Spelers.data(p).extra.remove(Z10Decor.DATA);
        List<String> fout = new ArrayList<>();
        try {
            eis(fout, "fresh: no strike", (Z10Decor.bits(p) & Z10Decor.STAKING) == 0);
            CompoundTag k = new CompoundTag();
            k.putInt("s", Questlog.KLAAR);
            CompoundTag q = Questlog.data(p).getCompoundOrEmpty("q").copy();
            q.put(Z10Decor.QUEST_STAKING, k);
            Questlog.data(p).put("q", q);
            eis(fout, "hq03 done: the strike bit", Z10Decor.bits(p) == Z10Decor.STAKING);
            Questlog.wisAlles(p);
            Spelers.data(p).extra(Z10Decor.DATA).putBoolean("staking", true);
            eis(fout, "dev: the strike without hq03", Z10Decor.bits(p) == Z10Decor.STAKING);
        } finally {
            Questlog.wisAlles(p);
            Spelers.data(p).extra.remove(Z10Decor.DATA);
        }
        Language taal = Language.getInstance();
        List<String> keys = new ArrayList<>(List.of("vadsrijk.zone10afwerking.platte_top.warm"));
        for (int i = 0; i < Z10Wereldstand.stakingsBorden().size(); i++) {
            for (int r = 0; r < 4; r++) {
                keys.add(Z10Wereldstand.stakingTekst(i, r));
            }
        }
        for (int i = 0; i < Z10Wereldstand.KRAAMPJES.length; i++) {
            for (int r = 0; r < 4; r++) {
                keys.add(Z10Wereldstand.kraamTekst(i, r));
            }
        }
        for (String key : keys) {
            eis(fout, key + ": a Dutch text without a long dash", taal.has(key) && !taal.getOrDefault(key, "").contains("—"));
        }
        af(helper, fout);
    }
}
