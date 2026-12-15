package nl.juiced.guhs.feature.guhscape.skill.berg;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.GsXp;
import nl.juiced.guhs.feature.guhscape.skill.berg.GsRecept.Station;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Game tests of skills-berg (batch gs_berg; run with {@code -Pgt=GsBergGameTests}): one per skill cycle.
 * <ul>
 *   <li>{@link #mijnenEnTerug}: a copper rock gives one ore, is then empty for everybody, and is full again exactly on its time;</li>
 *   <li>{@link #smedenCyclus}: smelt bronze at the oven, the anvil screen (green / red), smith arrow tips and a (stub) dagger,
 *   iron fails about half the time;</li>
 *   <li>{@link #runenCyclus}: all krabbelsteen at once becomes runes, two per stone from Runenmaken 11;</li>
 *   <li>{@link #ambachtCyclus}: clay wet, a pot on the wheel, fired in the kiln; a gem cut with the chisel.</li>
 * </ul>
 * The actions are ticked directly with a rising game tick (as the kern's game tick does), the player standing next to the blocks.
 * Layout: stone floor y 0 (feet y 1), x and z 0..6.
 */
public class GsBergGameTests {
    private static final String BATCH = "gs_berg";

    private static void vloer(GameTestHelper h) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                h.setBlock(new BlockPos(x, 0, z), Blocks.STONE.defaultBlockState());
                for (int y = 1; y < 4; y++) {
                    h.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    private static ServerPlayer speler(GameTestHelper h, BlockPos tile) {
        ServerPlayer p = GuhMockPlayer.of(h);
        GsInventaris.leeg(p);
        GsSkills.reset(p);
        BlockPos t = h.absolutePos(tile);
        p.teleportTo(t.getX() + 0.5, t.getY(), t.getZ() + 0.5);
        GsBeweging.zet(p, t);
        return p;
    }

    private static long tick = 100_000;

    /** Ticks an action until it is done (or {@code max} ticks); returns the ticks used. */
    private static int draai(ServerPlayer p, GsActie a, int max) {
        for (int i = 1; i <= max; i++) {
            if (a.tick(p, ++tick) != GsActie.Stand.BEZIG) {
                return i;
            }
        }
        return max + 1;
    }

    private static int heb(ServerPlayer p, String id) {
        return GsBergActies.aantal(p, id);
    }

    private static void geef(ServerPlayer p, String id, int n) {
        GsInventaris.voegToe(p, GsBergItems.stapel(id, n));
    }

    private static void level(ServerPlayer p, GsSkill s, int lv) {
        GsSkills.zetXp(p, s, GsXp.xpVoor(lv));
    }

    private static void klaar(ServerPlayer p) {
        GsTick.vergeet(p.getUUID());
        p.discard();
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void mijnenEnTerug(GameTestHelper h) {
        vloer(h);
        ServerLevel level = h.getLevel();
        BlockPos rots = h.absolutePos(new BlockPos(3, 1, 3));
        GsBergPlekken.zetRots(level, rots, GsRots.KOPER);
        ServerPlayer p = speler(h, new BlockPos(2, 1, 3));
        try {
            int n = draai(p, new GsBergActies.Mijn(rots), 50);
            h.assertTrue(heb(p, "gs_erts_koper") == 0 && n == 1, "no pickaxe: stops at once, no ore (" + n + ")");
            geef(p, "gs_brons_houweel", 1);
            n = draai(p, new GsBergActies.Mijn(rots), 2000);
            h.assertTrue(heb(p, "gs_erts_koper") == 1, "one copper ore after " + n + " ticks");
            h.assertTrue(GsSkills.xp(p, GsSkill.MIJNBOUW) > 0, "Mijnbouw XP");
            BlockState st = level.getBlockState(rots);
            h.assertTrue(!st.getValue(GsBergBlokken.Rots.VOL), "the rock is empty (for everybody: it is the world itself)");
            Long terug = GsBergData.van(level).leeg.get(rots.asLong());
            h.assertTrue(terug != null && terug == level.getGameTime() + GsRots.KOPER.terugTicks(), "it comes back on " + terug);
            int m = draai(p, new GsBergActies.Mijn(rots), 50);
            h.assertTrue(m == 1 && heb(p, "gs_erts_koper") == 1, "an empty rock: nothing more");
            GsBerg.vulRotsen(level, terug - 1);
            h.assertTrue(!level.getBlockState(rots).getValue(GsBergBlokken.Rots.VOL), "one tick early: still empty");
            GsBerg.vulRotsen(level, terug);
            h.assertTrue(level.getBlockState(rots).getValue(GsBergBlokken.Rots.VOL), "on time: full again");
            h.assertTrue(!GsBergData.van(level).leeg.containsKey(rots.asLong()), "and forgotten");
            // a clay rock needs no level; iron needs 15
            GsBergPlekken.zetRots(level, rots, GsRots.IJZER);
            m = draai(p, new GsBergActies.Mijn(rots), 50);
            h.assertTrue(m == 1 && heb(p, "gs_erts_ijzer") == 0, "iron at level 1: not allowed");
        } finally {
            GsBergData.van(level).leeg.remove(rots.asLong());
            klaar(p);
        }
        h.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void smedenCyclus(GameTestHelper h) {
        vloer(h);
        ServerLevel level = h.getLevel();
        BlockPos oven = h.absolutePos(new BlockPos(2, 1, 3)), aambeeld = h.absolutePos(new BlockPos(4, 1, 3));
        GsBergPlekken.zetStation(level, oven, Station.OVEN, Direction.EAST);
        GsBergPlekken.zetStation(level, aambeeld, Station.AAMBEELD, Direction.WEST);
        ServerPlayer p = speler(h, new BlockPos(3, 1, 3));
        try {
            geef(p, "gs_erts_koper", 2);
            geef(p, "gs_erts_tin", 3);
            draai(p, new GsBergActies.Maak(GsRecepten.van("smelt_brons"), oven, Integer.MAX_VALUE), 100);
            h.assertTrue(heb(p, "gs_staaf_brons") == 2 && heb(p, "gs_erts_tin") == 1 && heb(p, "gs_erts_koper") == 0,
                    "two bronze bars from 2 copper + 2 tin: " + heb(p, "gs_staaf_brons"));
            h.assertTrue(GsSkills.xp(p, GsSkill.SMEDEN) > 0, "Smeden XP");
            // the anvil screen: without a hammer every cell is red; with one, the tips can be made, the full helm (lv 10) not
            GsBergPayloads.Optie punt = optie(GsBergActies.scherm(p, Station.AAMBEELD, aambeeld), "smeed_brons_pijlpunt");
            h.assertTrue(punt.kan() == 0 && !punt.eisen().get(1).ok(), "no hammer: red");
            geef(p, "gs_hamer", 1);
            h.assertTrue(!optie(GsBergActies.scherm(p, Station.AAMBEELD, aambeeld), "smeed_brons_pijlpunt").levelOk(), "tips need Smeden 6");
            level(p, GsSkill.SMEDEN, 6);
            GsBergPayloads.Scherm s = GsBergActies.scherm(p, Station.AAMBEELD, aambeeld);
            h.assertTrue("brons".equals(s.eerste()), "the anvil opens on bronze: " + s.eerste());
            h.assertTrue(optie(s, "smeed_brons_pijlpunt").kan() == 2, "tips: 2 bars, so 2 times");
            h.assertTrue(!optie(s, "smeed_brons_volhelm").levelOk(), "full helm needs Smeden 10");
            draai(p, new GsBergActies.Maak(GsRecepten.van("smeed_brons_pijlpunt"), aambeeld, 1), 50);
            h.assertTrue(heb(p, "gs_brons_pijlpunt") == 15 && heb(p, "gs_staaf_brons") == 1, "15 tips from one bar");
            h.assertTrue(GsInventaris.vrijeVakken(p) == GsInventaris.VAKKEN - 4, "tips stack in one slot (tin, bar, hammer, tips)");
            if (GsBergItems.item("gs_brons_dolk").isPresent()) {   // (agent gevecht's item, or the stub)
                draai(p, new GsBergActies.Maak(GsRecepten.van("smeed_brons_dolk"), aambeeld, 1), 50);
                h.assertTrue(heb(p, "gs_brons_dolk") == 1 && heb(p, "gs_staaf_brons") == 0, "a bronze dagger");
            }
            // iron: 50 % fails without the Smeltring
            level(p, GsSkill.SMEDEN, 15);
            geef(p, "gs_erts_ijzer", 20);
            draai(p, new GsBergActies.Maak(GsRecepten.van("smelt_ijzer"), oven, Integer.MAX_VALUE), 200);
            int staven = heb(p, "gs_staaf_ijzer");
            h.assertTrue(heb(p, "gs_erts_ijzer") == 0 && staven > 0 && staven < 20, "20 iron ore -> some bars, not all: " + staven);
        } finally {
            klaar(p);
        }
        h.succeed();
    }

    private static GsBergPayloads.Optie optie(GsBergPayloads.Scherm s, String recept) {
        for (GsBergPayloads.Optie o : s.opties()) {
            if (o.recept().equals(recept)) {
                return o;
            }
        }
        throw new IllegalStateException("no " + recept);
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void runenCyclus(GameTestHelper h) {
        vloer(h);
        ServerLevel level = h.getLevel();
        BlockPos altaar = h.absolutePos(new BlockPos(3, 1, 3));
        GsBergPlekken.zetAltaar(level, altaar, GsRune.ZUCHT);
        ServerPlayer p = speler(h, new BlockPos(2, 1, 3));
        try {
            geef(p, "gs_krabbelsteen", 10);
            int n = draai(p, new GsBergActies.Runen(altaar), 20);
            h.assertTrue(heb(p, "gs_zucht_rune") == 10 && heb(p, "gs_krabbelsteen") == 0, "10 stones -> 10 runes at once");
            h.assertTrue(n == 5, "1 tick + 4 busy: " + n);
            h.assertTrue(GsSkills.xp(p, GsSkill.RUNENMAKEN) > 0, "Runenmaken XP");
            level(p, GsSkill.RUNENMAKEN, 11);
            geef(p, "gs_krabbelsteen", 5);
            draai(p, new GsBergActies.Runen(altaar), 20);
            h.assertTrue(heb(p, "gs_zucht_rune") == 20, "from level 11: two per stone: " + heb(p, "gs_zucht_rune"));
            // the Bronaltaar (Plensrune) needs level 5: fine at 11; at 1 not
            GsBergPlekken.zetAltaar(level, altaar, GsRune.PLENS);
            GsSkills.reset(p);
            geef(p, "gs_krabbelsteen", 3);
            draai(p, new GsBergActies.Runen(altaar), 20);
            h.assertTrue(heb(p, "gs_plens_rune") == 0 && heb(p, "gs_krabbelsteen") == 3, "Plensrune at level 1: no");
        } finally {
            klaar(p);
        }
        h.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH)
    public static void ambachtCyclus(GameTestHelper h) {
        vloer(h);
        ServerLevel level = h.getLevel();
        BlockPos ton = h.absolutePos(new BlockPos(2, 1, 3)), wiel = h.absolutePos(new BlockPos(4, 1, 3)), oven = h.absolutePos(new BlockPos(3, 1, 2));
        GsBergPlekken.zetStation(level, ton, Station.WATERTON, Direction.EAST);
        GsBergPlekken.zetStation(level, wiel, Station.WIEL, Direction.WEST);
        GsBergPlekken.zetStation(level, oven, Station.POTTENOVEN, Direction.SOUTH);
        ServerPlayer p = speler(h, new BlockPos(3, 1, 3));
        try {
            geef(p, "gs_klei", 3);
            draai(p, new GsBergActies.Maak(GsRecepten.van("nat_klei"), ton, Integer.MAX_VALUE), 50);
            h.assertTrue(heb(p, "gs_zachte_klei") == 3 && heb(p, "gs_klei") == 0, "3 clay -> 3 soft clay");
            draai(p, new GsBergActies.Maak(GsRecepten.van("vorm_pot"), wiel, 2), 50);
            draai(p, new GsBergActies.Maak(GsRecepten.van("vorm_kom"), wiel, Integer.MAX_VALUE), 50);
            h.assertTrue(heb(p, "gs_ongebakken_pot") == 2 && heb(p, "gs_ongebakken_kom") == 1, "2 pots and a bowl on the wheel");
            draai(p, new GsBergActies.Maak(GsRecepten.van("bak_pot"), oven, Integer.MAX_VALUE), 50);
            h.assertTrue(heb(p, "gs_pot") == 2 && heb(p, "gs_ongebakken_pot") == 0 && heb(p, "gs_ongebakken_kom") == 1, "the pots fired");
            h.assertTrue(GsSkills.xp(p, GsSkill.AMBACHT) > 0, "Ambacht XP");
            // a gem: chisel on rough sapphire (level 20 needed; at 35+ it never cracks)
            geef(p, "gs_beitel", 1);
            geef(p, "gs_ruw_saffier", 3);
            int beitel = -1, saffier = -1;
            for (int i = 0; i < GsInventaris.VAKKEN; i++) {
                String id = GsBergItems.id(GsInventaris.vak(p, i));
                if ("gs_beitel".equals(id)) {
                    beitel = i;
                } else if ("gs_ruw_saffier".equals(id) && saffier < 0) {
                    saffier = i;
                }
            }
            h.assertTrue(GsBergActies.gebruikOp(p, beitel, saffier), "chisel on a rough gem is ours");
            GsTick.stop(p);
            GsRecept slijp = GsRecepten.slijpVoor("gs_ruw_saffier");
            draai(p, new GsBergActies.Maak(slijp, null, Integer.MAX_VALUE), 50);
            h.assertTrue(heb(p, "gs_saffier") == 0 && heb(p, "gs_ruw_saffier") == 3, "Ambacht too low: nothing cut");
            level(p, GsSkill.AMBACHT, 35);
            draai(p, new GsBergActies.Maak(slijp, null, Integer.MAX_VALUE), 50);
            h.assertTrue(heb(p, "gs_saffier") == 3 && heb(p, "gs_ruw_saffier") == 0, "at 35: three cut sapphires");
        } finally {
            klaar(p);
        }
        h.succeed();
    }
}
