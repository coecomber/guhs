package nl.juiced.guhs.feature.guhscape.skill.bos;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.GsXp;
import nl.juiced.guhs.feature.guhscape.wereld.GsBoom;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Game tests of skills-bos (batch gs_bos; run with {@code -Pgt=GsBosGameTests}): one per skill cycle. The actions are driven tick by
 * tick with their own counter (the Guhscape game tick only runs in the dimension).
 */
public class GsBosGameTests {
    private static final String BATCH = "gs_bos";

    /** A stone floor (relative y 0, x/z 0..6) and air above it. */
    private static void vloer(GameTestHelper h) {
        for (int x = 0; x <= 6; x++) {
            for (int z = 0; z <= 6; z++) {
                h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                for (int y = 1; y <= 3; y++) {
                    h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }
    }

    /** A mock player standing on relative tile (x, 1, z), with an empty bag. */
    private static ServerPlayer speler(GameTestHelper h, int x, int z) {
        ServerPlayer p = GuhMockPlayer.of(h);
        BlockPos at = h.absolutePos(new BlockPos(x, 1, z));
        p.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        GsTick.vergeet(p.getUUID());
        GsTick.loper(p);
        GsInventaris.leeg(p);
        return p;
    }

    /** Runs an action from tick {@code van} until it is done (at most {@code max} ticks); returns the tick it finished on. */
    private static long draai(GsActie a, ServerPlayer p, long van, int max) {
        for (long t = van; t < van + max; t++) {
            if (a.tick(p, t) != GsActie.Stand.BEZIG) {
                return t;
            }
        }
        return -1;
    }

    private static void weg(ServerPlayer p) {
        GsTick.vergeet(p.getUUID());
        p.discard();
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void visCyclus(GameTestHelper h) {
        vloer(h);
        // a pool: water at relative x 3..5, z 1..5 (y 0), the bank at x 2
        for (int x = 3; x <= 5; x++) {
            for (int z = 1; z <= 5; z++) {
                h.setBlock(new BlockPos(x, 0, z), Blocks.WATER);
            }
        }
        ServerLevel level = h.getLevel();
        BlockPos a = h.absolutePos(new BlockPos(0, 0, 0)), b = h.absolutePos(new BlockPos(6, 0, 6));
        List<BlockPos> tegels = GsBosWereld.scan(level, new GsBosWereld.GroepDef("test", Math.min(a.getX(), b.getX()), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()), Math.max(a.getZ(), b.getZ()), false, List.of(GsVissen.PlekSoort.NET_AAS)), a.getY() - 2, a.getY() + 3);
        BlockPos tile = h.absolutePos(new BlockPos(3, 1, 3));
        h.assertTrue(tegels.contains(tile), "the pool's edge tile beside the bank is a fishing tile: " + tegels);
        h.assertTrue(!tegels.contains(h.absolutePos(new BlockPos(4, 1, 3))), "the middle of the pool has no bank");
        ServerPlayer p = speler(h, 2, 3);
        GsVisplek plek = GsBosItems.VISPLEK.get().create(level, EntitySpawnReason.LOAD);
        try {
            plek.zetSoort(GsVissen.PlekSoort.NET_AAS);
            plek.zetOp(tile);
            level.addFreshEntity(plek);
            h.assertTrue(plek.tile().equals(tile), "the spot stands on its tile: " + plek.tile());
            // no net: nothing
            GsVissen.VisActie zonder = new GsVissen.VisActie(plek, GsVissen.Methode.NETTEN);
            h.assertTrue(draai(zonder, p, 1, 5) >= 0 && GsInventaris.vrijeVakken(p) == 28, "without a net you can't fish");
            GsInventaris.voegToe(p, new ItemStack(GsBosItems.KLEIN_NET.get()));
            GsVissen.VisActie vis = new GsVissen.VisActie(plek, GsVissen.Methode.NETTEN);
            draai(vis, p, 10, 3000);
            int garnalen = GsInventaris.aantal(p, GsVissen.Vis.GARNALEN.rauw());
            h.assertTrue(garnalen > 0, "fishing gives raw garnalen");
            h.assertTrue(GsSkills.xp(p, GsSkill.VISSEN) > 0, "and Vissen XP");
            h.assertTrue(GsInventaris.vrijeVakken(p) == 0, "until the bag is full: " + GsInventaris.vrijeVakken(p));
            // bait is used up: aasvissen with 2 bait gives at most 2 fish
            GsInventaris.leeg(p);
            GsSkills.zetXp(p, GsSkill.VISSEN, GsXp.xpVoor(10));
            GsInventaris.voegToe(p, new ItemStack(GsBosItems.HENGEL.get()));
            GsInventaris.voegToe(p, new ItemStack(GsBosItems.AAS.get(), 2));
            draai(new GsVissen.VisActie(plek, GsVissen.Methode.AASVISSEN), p, 5000, 600);
            int gevangen = GsInventaris.aantal(p, GsVissen.Vis.GRONDEL.rauw()) + GsInventaris.aantal(p, GsVissen.Vis.VOORN.rauw());
            h.assertTrue(gevangen == 2 && GsInventaris.aantal(p, GsBosItems.AAS.get()) == 0, "two bait, two fish: " + gevangen);
        } finally {
            plek.discard();
            weg(p);
        }
        h.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void kookCyclus(GameTestHelper h) {
        vloer(h);
        h.setBlock(new BlockPos(3, 1, 3), Blocks.SMOKER);
        BlockPos fornuis = h.absolutePos(new BlockPos(3, 1, 3));
        // the burn chance: ~55 % at the dish's level, never at its stop level, a fornuis burns less
        GsKoken.Gerecht g = GsKoken.Gerecht.GARNALEN;
        h.assertTrue(Math.abs(g.kans(1, false) - 0.55) < 0.03, "about half at level 1: " + g.kans(1, false));
        h.assertTrue(g.kans(g.stop, false) >= 1.0 && g.kans(g.stop - 1, false) < 1.0, "never burns from the stop level on");
        h.assertTrue(g.kans(10, true) > g.kans(10, false), "a fornuis burns less");
        ServerPlayer p = speler(h, 2, 3);
        try {
            Item rauw = GsVissen.Vis.GARNALEN.rauw();
            GsInventaris.voegToe(p, new ItemStack(rauw, 10));
            GsKoken.Kook k = new GsKoken.Kook(fornuis, g, rauw);
            long klaar = draai(k, p, 1, 200);
            int gaar = GsInventaris.aantal(p, g.gaar()), verbrand = GsInventaris.aantal(p, g.verbrand());
            h.assertTrue(klaar > 0 && GsInventaris.aantal(p, rauw) == 0, "everything cooked, then the action stops");
            h.assertTrue(gaar + verbrand == 10, "10 raw -> 10 cooked or burnt: " + gaar + " + " + verbrand);
            h.assertTrue(klaar >= 1 + 4 * 9, "one per 4 ticks: done on " + klaar);
            h.assertTrue((gaar > 0) == (GsSkills.xp(p, GsSkill.KOKEN) > 0), "XP only for what didn't burn");
            // bread bakes on a fornuis only
            GsInventaris.leeg(p);
            h.setBlock(new BlockPos(3, 1, 3), Blocks.CAMPFIRE);
            GsInventaris.voegToe(p, new ItemStack(GsBosItems.BROODDEEG.get()));
            draai(new GsKoken.Kook(fornuis, GsKoken.Gerecht.BROOD, GsBosItems.BROODDEEG.get()), p, 500, 20);
            h.assertTrue(GsInventaris.aantal(p, GsBosItems.BROODDEEG.get()) == 1, "dough on a fire: not baked");
            // combining: dough + a cooked voorn = a raw vispasteitje (Koken 20)
            GsSkills.zetXp(p, GsSkill.KOKEN, GsXp.xpVoor(20));
            GsInventaris.voegToe(p, new ItemStack(GsKoken.Gerecht.VOORN.gaar()));
            h.assertTrue(GsKoken.combineer(p, GsBosItems.BROODDEEG.get(), GsKoken.Gerecht.VOORN.gaar()), "dough + voorn combine");
            h.assertTrue(GsInventaris.aantal(p, GsBosItems.GERECHTEN.get("vispasteitje").rauw().get()) == 1, "into a raw vispasteitje");
        } finally {
            weg(p);
        }
        h.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void vuurCyclus(GameTestHelper h) {
        vloer(h);
        ServerLevel level = h.getLevel();
        ServerPlayer p = speler(h, 3, 3);
        BlockPos tile = h.absolutePos(new BlockPos(3, 1, 3));
        GsBosData d = GsBosData.van(level);
        try {
            Item log = GsBoom.Soort.BOOM.hout;
            GsInventaris.voegToe(p, new ItemStack(GsBosItems.TONDELDOOS.get()));
            GsInventaris.voegToe(p, new ItemStack(log, 2));
            // an oak log needs Vuurmaken 15
            GsVuurmaken.Aansteek eik = new GsVuurmaken.Aansteek(GsVuurmaken.Blok.EIKEN, GsBoom.Soort.EIK.hout);
            h.assertTrue(draai(eik, p, 1, 3) == 1 && level.getBlockState(tile).isAir(), "level 1 can't light oak");
            GsTick.vervang(p, new GsVuurmaken.Aansteek(GsVuurmaken.Blok.GEWOON, log));
            GsActie a = GsTick.loper(p).rij.peekFirst();
            long klaar = draai(a, p, 10, 300);
            h.assertTrue(klaar > 0, "the fire is lit in time");
            h.assertTrue(level.getBlockState(tile).getBlock() instanceof CampfireBlock, "a campfire burns on the tile");
            h.assertTrue(GsInventaris.aantal(p, log) == 1 && GsSkills.xp(p, GsSkill.VUURMAKEN) > 0, "one log used, Vuurmaken XP");
            GsBosData.Vuur v = d.vuurOp(tile);
            h.assertTrue(v != null && v.uitOp > level.getGameTime(), "the fire is remembered (it goes out later)");
            BlockPos nu = GsTick.loper(p).tile;
            h.assertTrue(nu.equals(tile.west()), "the guh stepped aside, west first: " + nu.toShortString());
            h.assertTrue(GsVuurmaken.magVuur(level, tile) != null, "no second fire on the same tile");
            // it goes out: ashes stay
            GsVuurmaken.doof(level, v);
            d.vuren.remove(v);
            h.assertTrue(level.getBlockState(tile).isAir(), "out: the campfire is gone");
            List<ItemEntity> as = level.getEntitiesOfClass(ItemEntity.class, new AABB(tile).inflate(0.5), e -> e.getItem().is(GsBosItems.AS.get()));
            h.assertTrue(as.size() == 1, "ashes on the tile");
            as.forEach(ItemEntity::discard);
        } finally {
            d.vuren.removeIf(v -> v.pos.equals(tile));
            weg(p);
        }
        h.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void pijlCyclus(GameTestHelper h) {
        vloer(h);
        ServerPlayer p = speler(h, 3, 3);
        try {
            Item log = GsBoom.Soort.BOOM.hout;
            GsInventaris.voegToe(p, new ItemStack(GsBosItems.MES.get()));
            GsInventaris.voegToe(p, new ItemStack(log, 2));
            draai(GsPijlmaken.snij(GsPijlmaken.Snij.SCHACHTEN_GEWOON, log), p, 1, 50);
            Item schacht = GsBosItems.PIJLSCHACHT.get();
            h.assertTrue(GsInventaris.aantal(p, schacht) == 30 && GsInventaris.aantal(p, log) == 0, "2 logs -> 30 pijlschachten");
            h.assertTrue(GsInventaris.vrijeVakken(p) == 26, "shafts stack in one slot: " + GsInventaris.vrijeVakken(p));
            // feathers: via "use item on item" (slot of the shafts on the feathers)
            GsInventaris.voegToe(p, new ItemStack(GsBosItems.VEER.get(), 20));
            h.assertTrue(GsBosKlik.gebruikOp(p, 1, 2), "veer on schacht is a Pijlmaken line");
            draai(GsTick.loper(p).rij.peekFirst(), p, 100, 50);
            h.assertTrue(GsInventaris.aantal(p, GsBosItems.GEVEDERDE_SCHACHT.get()) == 20 && GsInventaris.aantal(p, schacht) == 10,
                    "20 feathers -> 20 gevederde schachten (15 + 5)");
            // heads (agent berg's item, by id) -> arrows (agent gevecht's item, by id)
            Item punt = GsBosItems.item("guhs:gs_brons_pijlpunt"), pijl = GsBosItems.item("guhs:gs_brons_pijl");
            h.assertTrue(punt != null && pijl != null, "the stub items exist");
            GsInventaris.voegToe(p, new ItemStack(punt, 15));
            Item gevederd = GsBosItems.GEVEDERDE_SCHACHT.get();
            h.assertTrue(GsPijlmaken.combineer(p, punt, gevederd), "punt on gevederde schacht");
            draai(GsTick.loper(p).rij.peekFirst(), p, 200, 50);
            h.assertTrue(GsInventaris.aantal(p, pijl) == 15 && GsInventaris.aantal(p, gevederd) == 5, "15 bronze arrows");
            // a bow: carve (lv 5), then string with a boogpees (agent quests' item)
            GsSkills.zetXp(p, GsSkill.PIJLMAKEN, GsXp.xpVoor(5));
            GsInventaris.voegToe(p, new ItemStack(log));
            draai(GsPijlmaken.snij(GsPijlmaken.Snij.KORTBOOG_GEWOON, log), p, 300, 20);
            Item ongespannen = GsPijlmaken.Snij.KORTBOOG_GEWOON.product();
            h.assertTrue(GsInventaris.aantal(p, ongespannen) == 1, "an unstrung kortboog");
            Item pees = GsBosItems.item(GsPijlmaken.PEES);
            GsInventaris.voegToe(p, new ItemStack(pees));
            long xp = GsSkills.xp(p, GsSkill.PIJLMAKEN);
            h.assertTrue(GsPijlmaken.combineer(p, pees, ongespannen), "pees on the bow");
            draai(GsTick.loper(p).rij.peekFirst(), p, 400, 20);
            h.assertTrue(GsInventaris.aantal(p, GsBosItems.item("guhs:gs_gewoon_kortboog")) == 1 && GsSkills.xp(p, GsSkill.PIJLMAKEN) > xp,
                    "a strung kortboog, XP again");
        } finally {
            weg(p);
        }
        h.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void jaagCyclus(GameTestHelper h) {
        vloer(h);
        ServerLevel level = h.getLevel();
        BlockPos a = h.absolutePos(new BlockPos(0, 0, 0)), b = h.absolutePos(new BlockPos(6, 3, 6));
        GsJagen.Jaagveld veld = new GsJagen.Jaagveld("test", new AABB(Vec3.atLowerCornerOf(a), Vec3.atLowerCornerOf(b)).inflate(0.5),
                List.of(GsJagen.Beest.KWETTERPIEPER));
        GsJagen.VELDEN.add(veld);
        ServerPlayer p = speler(h, 3, 3);
        BlockPos tile = h.absolutePos(new BlockPos(3, 1, 3));
        GsBosData d = GsBosData.van(level);
        try {
            GsInventaris.voegToe(p, new ItemStack(GsBosItems.STRIK.get(), 2));
            h.assertTrue(GsJagen.maxVallen(1) == 1 && GsJagen.maxVallen(40) == 3 && GsJagen.maxVallen(99) == 5, "1 + Jagen/20 traps, max 5");
            long klaar = draai(new GsJagen.Zet(GsJagen.ValSoort.STRIK), p, 1, 10);
            h.assertTrue(klaar == 1 + GsJagen.ZET_TICKS, "laying takes 2 ticks: " + klaar);
            h.assertTrue(level.getBlockState(tile).is(GsBosItems.VOGELSTRIK_GEZET.get()), "the snare lies on the tile");
            GsBosData.Val v = d.valOp(tile);
            h.assertTrue(v != null && v.eigenaar.equals(p.getUUID()), "and is remembered as ours");
            h.assertTrue(GsInventaris.aantal(p, GsBosItems.STRIK.get()) == 1, "one snare out of the bag");
            // a second one: only 1 at Jagen 1 (from the tile beside it)
            GsTick.vergeet(p.getUUID());
            BlockPos naast = h.absolutePos(new BlockPos(2, 1, 3));
            p.snapTo(naast.getX() + 0.5, naast.getY(), naast.getZ() + 0.5);
            GsTick.loper(p);
            draai(new GsJagen.Zet(GsJagen.ValSoort.STRIK), p, 20, 10);
            h.assertTrue(level.getBlockState(naast).isAir() && d.vallenVan(p.getUUID()) == 1, "Jagen 1: only one trap");
            // something is caught, then "Controleren": feathers, XP, the snare back
            GsJagen.vang(level, d, v, GsJagen.Beest.KWETTERPIEPER);
            h.assertTrue(level.getBlockState(tile).getValue(GsValBlok.VOL), "the snare shows its catch");
            draai(new GsJagen.Haal(tile, false), p, 40, 10);
            h.assertTrue(d.valOp(tile) == null && level.getBlockState(tile).isAir(), "checked: the trap is gone from the tile");
            h.assertTrue(GsInventaris.aantal(p, GsBosItems.VEER.get()) >= 3 && GsInventaris.aantal(p, GsBosItems.STRIK.get()) == 2,
                    "feathers and both snares in the bag");
            h.assertTrue(GsSkills.xp(p, GsSkill.JAGEN) > 0, "Jagen XP");
        } finally {
            GsJagen.VELDEN.remove(veld);
            d.vallen.removeIf(x -> x.eigenaar.equals(p.getUUID()));
            weg(p);
        }
        h.succeed();
    }
}
