package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPlekken.Groep;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPlekken.Zoek;
import nl.juiced.guhs.feature.vadsrijk.ambacht.PlekWereld.Spot;
import nl.juiced.guhs.feature.vadsrijk.kern.wereld.TegelBlokken;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcDef;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Ronde 19 audit (user: "checken of de resources wel echt spawnen"): every zone-7 and no-man's-land gathering / fishing / bee group
 * is scanned on the REAL map tiles (copied far away in the test world, like {@code hoogvadsVisplekkenHebbenWater}): it must find its
 * spots, fishing spots in still water with a shore, ore on real rock, herbs on real soil, wood beside a real trunk, hives near
 * flowers. Plus the Vadswatt teachers (exist, stand on real floor, one workshop option each) and the T7 xp pace.
 * Run: {@code runGameTestServer -Pgt=VadsrijkAmbachtTegel}.
 */
public class VadsrijkAmbachtTegelGameTests {
    private static final String BATCH = "vadsrijk_ambacht_tegel";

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

    /** Is a found position "the real thing" for its group kind? */
    private static boolean echt(ServerLevel sl, Groep g, BlockPos q) {
        BlockState onder = sl.getBlockState(q.below());
        return switch (g.zoek()) {
            case WATER -> Grondstoffen.magHier(sl, NodeSoort.VIS, q);
            case STEEN -> PlekWereld.steen(onder) || g.zone() == Zone9Haken.ZONE && onder.is(Blocks.GOLD_BLOCK);   // (z9: gold leaf on the cover)
            case KOPER -> PlekWereld.koperGrond(onder);
            case GROND -> PlekWereld.grond(onder);
            case BOOM -> PlekWereld.stamBij(sl, q);
            case BLOEM -> !PlekWereld.bloemenBij(sl, q, 6).isEmpty();
            default -> true;
        };
    }

    private static void controleer(GameTestHelper helper, java.util.function.Predicate<Groep> welke, int startNr, String wat) {
        controleer(helper, welke, startNr, wat, (g, b) -> true);
    }

    /** {@code mag}: may this group have a spot at this position of the real map (z8: never in a town, never on the swans' round)? */
    private static void controleer(GameTestHelper helper, java.util.function.Predicate<Groep> welke, int startNr, String wat,
            java.util.function.BiPredicate<Groep, BlockPos> mag) {
        ServerLevel sl = helper.getLevel();
        TegelBlokken tegels = new TegelBlokken(sl);
        List<String> fout = new ArrayList<>();
        StringBuilder log = new StringBuilder(wat + ":");
        int nr = startNr, n = 0;
        for (Groep g : List.copyOf(AmbachtPlekken.GROEPEN)) {
            if (!welke.test(g)) {
                continue;
            }
            n++;
            BlockPos a = g.anker();
            if (a == null || !tegels.heeftTegel(a)) {
                fout.add(g.id() + ": anchor " + a + " not on the map tiles");
                continue;
            }
            BlockPos naar = new BlockPos(61016 + 220 * nr++, a.getY(), 61016);
            List<BlockPos> gezet = kopieer(sl, tegels, a, naar, g.straal() + 4);
            List<Spot> l = PlekWereld.scan(sl, naar, g);
            int pos = 0, echt = 0;
            boolean binnen = true;
            for (Spot s : l) {
                for (BlockPos q : s.posities()) {
                    pos++;
                    if (!mag.test(g, q.offset(a.subtract(naar)))) {
                        fout.add(g.id() + ": a spot at " + q.offset(a.subtract(naar)).toShortString() + " where it may not be");
                    }
                    echt += echt(sl, g, q) ? 1 : 0;
                    double dx = q.getX() - naar.getX(), dz = q.getZ() - naar.getZ();   // (horizontal: spots may lie 30 below / 20 above)
                    binnen &= dx * dx + dz * dz <= (g.straal() + 1.5) * (g.straal() + 1.5);
                }
            }
            for (BlockPos q : gezet) {
                sl.setBlock(q, Blocks.AIR.defaultBlockState(), 2 | 16);
            }
            int minSpots = g.soort() == NodeSoort.KORF ? 1 : Math.max(1, (g.aantal() + 1) / 2);
            boolean ok = l.size() >= minSpots && binnen && (g.zoek() == Zoek.WATER ? echt == pos : echt * 2 >= pos);
            log.append(String.format(java.util.Locale.ROOT, " %s %d/%d spots %d/%d real;", g.id(), l.size(), g.aantal(), echt, pos));
            if (!ok) {
                fout.add(g.id() + " at " + a.toShortString() + " r" + g.straal() + ": " + l.size() + "/" + g.aantal() + " spots, " + echt + "/" + pos
                        + " positions on the real thing" + (binnen ? "" : ", outside the radius"));
            }
        }
        org.slf4j.LoggerFactory.getLogger("guhs").info("[ambacht-tegel] {}", log);
        helper.assertTrue(n > 0, wat + ": no groups");
        helper.assertTrue(fout.isEmpty(), wat + ": " + fout);
    }

    /** Every zone-7 group finds its spots on the real Vadswatt tiles. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 1200)
    public static void zone7PlekkenOpEchteTegels(GameTestHelper helper) {
        controleer(helper, g -> g.zone() == 7 && g.id().startsWith("z7_"), 0, "zone 7");
        helper.succeed();
    }

    /** Every no-man's-land group (between zones 6 and 7) finds its spots on the real tiles and counts for zone 6 or 7. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 1200)
    public static void niemandslandPlekkenOpEchteTegels(GameTestHelper helper) {
        for (NiemandslandHaken.Plek p : NiemandslandHaken.GROEPEN) {
            Groep g = AmbachtPlekken.groep(p.id());
            helper.assertTrue(g != null && (g.zone() == 6 || g.zone() == 7) && g.tier() == g.zone() && g.anker() != null, p.id() + ": registered for zone 6/7");
        }
        for (String k : NiemandslandHaken.KORVEN.keySet()) {
            Groep g = AmbachtPlekken.groep(k);
            helper.assertTrue(g != null && g.soort() == NodeSoort.KORF && Materialen.ALLE.get(g.honing()).tier() == g.zone(), k + ": the zone's honey");
        }
        controleer(helper, g -> g.id().startsWith("nl_"), 40, "niemandsland");
        helper.succeed();
    }

    /** Every group of Het Piep Paradijs finds its spots on the real tiles (nothing to check before wereld's tiles are there). */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 2400)
    public static void piepPlekkenOpEchteTegels(GameTestHelper helper) {
        BlockPos plein = nl.juiced.guhs.feature.vadsrijk.piep.sfeer.PiepGebied.wereldPlek("pp_muisjesplein");
        if (plein == null || !new TegelBlokken(helper.getLevel()).heeftTegel(plein)) {
            org.slf4j.LoggerFactory.getLogger("guhs").info("[ambacht-tegel] piep paradijs: no tiles/PpPlekken yet, skipped");
            helper.succeed();
            return;
        }
        controleer(helper, PiepHaken::is, 80, "piep paradijs");
        helper.succeed();
    }

    /** Zone 8: every group of Het Ridderrijk finds its spots on the real tiles, never in a town and never where the swans swim. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 2400)
    public static void zone8PlekkenOpEchteTegels(GameTestHelper helper) {
        var zwanen = nl.juiced.guhs.feature.vadsrijk.zone8.beweging.Banen.ALLE.get("rondvaart");
        controleer(helper, g -> g.zone() == 8, 120, "zone 8", (g, b) -> {
            var k = nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken.gebied(b.getX() + 0.5, b.getZ() + 0.5);
            if (k == null || k.stad()) {
                return false;
            }
            for (var v : zwanen.punten) {
                double dx = v.x - b.getX(), dz = v.z - b.getZ();
                if (dx * dx + dz * dz < 100) {
                    return false;
                }
            }
            return true;
        });
        helper.succeed();
    }

    /** Zone 9: every group of Het Opengeslagen Boek finds its spots on the real tiles, never in a tale's circle, De Boekenlegger or on a letter. */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 2400)
    public static void zone9PlekkenOpEchteTegels(GameTestHelper helper) {
        TegelBlokken tegels = new TegelBlokken(helper.getLevel());
        controleer(helper, g -> g.zone() == 9, 160, "zone 9", (g, b) -> {
            BlockState onder = tegels.staat(b.below());
            return Zone9Haken.mag(b.getX() + 0.5, b.getZ() + 0.5) && Zone9Haken.vloer(g.soort(), onder)
                    && nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken.sprookje(b.getX() + 0.5, b.getZ() + 0.5, 0) == null;
        });
        helper.succeed();
    }

    /** The Vadswatt teachers exist, stand on real floor in the town tiles, and each has exactly one workshop/book option. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void vadswattLeermeesters(GameTestHelper helper) {
        TegelBlokken tegels = new TegelBlokken(helper.getLevel());
        for (String npc : List.of("z7_leermeester_smeden", "z7_leermeester_naaien", "z7_leermeester_koken", "z7_leermeester_brouwen", "z7_leermeester_imkeren")) {
            NpcDef d = Npcs.van(npc);
            helper.assertTrue(d != null, npc + " exists");
            BlockPos p = d.plek();
            helper.assertTrue(tegels.heeftTegel(p), npc + " on the map tiles");
            boolean vloer = false;
            for (int dy = -2; dy <= 2 && !vloer; dy++) {   // (the guh is placed on the floor near its spot)
                BlockPos q = p.above(dy);
                vloer = !tegels.staat(q.below()).isAir() && tegels.staat(q).getCollisionShape(helper.getLevel(), q).isEmpty()
                        && tegels.staat(q.above()).getCollisionShape(helper.getLevel(), q.above()).isEmpty();
            }
            helper.assertTrue(vloer, npc + " at " + p.toShortString() + " stands on a floor with head room");
            helper.assertTrue(QuestMotor.EXTRA.getOrDefault(npc, List.of()).size() == 1, npc + ": exactly one workshop/book option");
        }
        helper.succeed();
    }

    /** T7 xp pace: a mid-T7 level takes about as many harvests as a mid-T6 level (within 15 %), and T7 crafting pays more than T6. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void t7XpTempo(GameTestHelper helper) {
        double t6 = AmbachtXp.xpVoor(52) / (double) AmbachtXp.VERZAMEL[6], t7 = AmbachtXp.xpVoor(63) / (double) AmbachtXp.VERZAMEL[7];
        helper.assertTrue(Math.abs(t7 / t6 - 1) < 0.15, "harvests per level: T6 " + t6 + ", T7 " + t7);
        // 1.11: at spots of your own level a level keeps taking about as many harvests all the way to the cap 80
        for (int lv = 46; lv < 80; lv++) {
            double n = AmbachtXp.xpVoor(lv) / (double) AmbachtXp.plekXp(lv);
            helper.assertTrue(n >= 35 && n <= 47, "harvests for level " + lv + ": " + n + " (mid-T6 on the tier amount: " + t6 + ")");
        }
        helper.succeed();
    }
}
