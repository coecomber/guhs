package nl.juiced.guhs.feature.guhscape.quest;

import static nl.juiced.guhs.feature.guhscape.quest.GsQuestPlekken.proef;
import static nl.juiced.guhs.feature.guhscape.quest.GsQuestPlekken.stad;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.LoomBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.TurtleEggBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.SlabBlock;
import nl.juiced.guhs.entity.GuhClothes;
import nl.juiced.guhs.feature.guhscape.stad.GsStad;
import nl.juiced.guhs.feature.guhscape.stad.GsStadNpcs;

/**
 * Puts the quests' things into the world with own code (never in the town's pieces): in Knabbelstede after the town is built (and
 * again whenever a rebuild wiped them: {@link #zorgStad} checks a key block every 2 s), and the proefveld on demand
 * ({@link #bouwProefveld}). Also registers the extra townsguhs (Molenaar Wiekewaai, Uitvinder Vergeetbout, the proefveld copies)
 * with the town's NPC keeper, and opens the two meadow gates (the animals keep to their meadow by a home radius, see GsBoerderij).
 */
public final class GsQuestBouw {
    /** Our own blocks inside the town box (the town's check skips them). */
    static final Set<Long> EIGEN = ConcurrentHashMap.newKeySet();
    private static boolean extraGeregistreerd;

    private GsQuestBouw() {
    }

    /** The extra townsguhs (once). */
    static synchronized void registreerExtra() {
        if (extraGeregistreerd) {
            return;
        }
        extraGeregistreerd = true;
        String molenaar = GsQT.VOOR + "npc.molenaar_wiekewaai", uitvinder = GsQT.VOOR + "npc.uitvinder_vergeetbout";
        List<GuhClothes> kMolenaar = List.of(GuhClothes.BAKKERSMUTSJE, GuhClothes.MEELSTRIKJE, GuhClothes.BAKKERSSCHORTJE);
        List<GuhClothes> kUitvinder = List.of(GuhClothes.BALLONBRIL, GuhClothes.KAPSEL_PLUISBOL, GuhClothes.TIMMER_GEREEDSCHAPSRIEM);
        GsStadNpcs.EXTRA.add(new GsStadNpcs.Extra("molenaar_wiekewaai", stad(GsQuestPlekken.MOLENAAR), GsQuestPlekken.MOLENAAR_YAW, kMolenaar, molenaar));
        GsStadNpcs.EXTRA.add(new GsStadNpcs.Extra("uitvinder_vergeetbout", stad(GsQuestPlekken.UITVINDER), GsQuestPlekken.UITVINDER_YAW, kUitvinder, uitvinder));
        for (int i = 0; i < GsQuestPlekken.P_NPC.length; i++) {
            String id = GsQuestPlekken.P_NPC[i];
            int[] l = GsQuestPlekken.P_NPC_PLEK[i];
            String sleutel = id.equals("molenaar_wiekewaai") ? molenaar : id.equals("uitvinder_vergeetbout") ? uitvinder : "gui.guhs.guhscape.stad.npc." + id;
            List<GuhClothes> k = id.equals("molenaar_wiekewaai") ? kMolenaar : id.equals("uitvinder_vergeetbout") ? kUitvinder : null;
            GsStadNpcs.EXTRA.add(new GsStadNpcs.Extra(id, proef(new int[] {l[0], 0, l[1]}), 0f, k == null ? List.of() : k, sleutel));
        }
    }

    // =====================================================================================================================
    // Knabbelstede
    // =====================================================================================================================

    /** Every 2 s with players inside: when the town stands but our things are gone (first time, a rebuild), place them. */
    static void zorgStad(ServerLevel level) {
        if (GsStad.Data.van(level).gebouwd < 1) {
            return;
        }
        BlockPos sleutel = stad(GsQuestPlekken.MEELBAK);
        if (!level.isLoaded(sleutel)) {
            return;
        }
        if (EIGEN.isEmpty() || !level.getBlockState(sleutel).is(Blocks.COMPOSTER) || !level.getBlockState(stad(GsQuestPlekken.SCHIJF)).is(Blocks.TARGET)) {
            bouwStad(level);   // (also once per server start: then the town's check knows our blocks again)
        }
    }

    /** Places everything in the town (idempotent). */
    public static void bouwStad(ServerLevel level) {
        for (int[] n : GsQuestPlekken.NESTEN) {
            nest(level, stad(n), true);
        }
        maalhoek(level, stad(GsQuestPlekken.MEELBAK), stad(GsQuestPlekken.TRECHTER), stad(GsQuestPlekken.HENDEL), stad(GsQuestPlekken.SPINNEWIEL), true);
        zet(level, stad(GsQuestPlekken.SPIJKER), Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.SOUTH), true);
        toren(level, stad(GsQuestPlekken.TOREN));
        schijf(level, stad(GsQuestPlekken.SCHIJF), stad(GsQuestPlekken.SCHIETPLEK), true);
        for (int[] h : GsQuestPlekken.HEKKEN) {
            BlockPos p = stad(h);
            BlockState st = level.getBlockState(p);
            if (st.getBlock() instanceof FenceGateBlock && !st.getValue(FenceGateBlock.OPEN)) {
                level.setBlock(p, st.setValue(FenceGateBlock.OPEN, true), Block.UPDATE_CLIENTS);
            }
        }
    }

    private static void zet(ServerLevel level, BlockPos p, BlockState st, boolean inStad) {
        level.setBlock(p, st, Block.UPDATE_CLIENTS);
        if (inStad) {
            EIGEN.add(p.asLong());
        }
    }

    /** A nest: a hay bale with eggs on top ({@code metEi}). */
    static void nest(ServerLevel level, BlockPos voet, boolean inStad) {
        zet(level, voet, Blocks.HAY_BLOCK.defaultBlockState(), inStad);
        zet(level, voet.above(), eieren(), inStad);
    }

    static BlockState eieren() {
        return Blocks.TURTLE_EGG.defaultBlockState().setValue(TurtleEggBlock.EGGS, 2);
    }

    /** The flour bin (composter, looking full), the hopper on it, the lever on the wall beside it, the spinning wheel (loom). */
    static void maalhoek(ServerLevel level, BlockPos bak, BlockPos trechter, BlockPos hendel, BlockPos wiel, boolean inStad) {
        zet(level, bak, Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, 7), inStad);
        zet(level, trechter, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN).setValue(HopperBlock.ENABLED, false), inStad);
        zet(level, hendel, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL).setValue(LeverBlock.FACING, Direction.EAST), inStad);
        zet(level, wiel, Blocks.LOOM.defaultBlockState().setValue(LoomBlock.FACING, Direction.EAST), inStad);
    }

    /** The practice target on a post (fence, hay, target) and the straw mat to shoot from. */
    static void schijf(ServerLevel level, BlockPos schijf, BlockPos plek, boolean inStad) {
        zet(level, schijf.below(2), Blocks.SPRUCE_FENCE.defaultBlockState(), inStad);
        zet(level, schijf.below(), Blocks.HAY_BLOCK.defaultBlockState(), inStad);
        zet(level, schijf, Blocks.TARGET.defaultBlockState(), inStad);
        zet(level, plek.below(), Blocks.HAY_BLOCK.defaultBlockState(), inStad);
    }

    /**
     * Het Scheve Torentje of Uitvinder Vergeetbout: three storeys of 5 x 5 that each lean one block further east (stone, then
     * planks, then pink), a stepped dark roof with two pink guh ears and a lightning rod, a door to the east. {@code o} = the base's
     * north-west corner at feet level.
     */
    static void toren(ServerLevel level, BlockPos o) {
        BlockState steen = Blocks.COBBLESTONE.defaultBlockState(), mos = Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        BlockState plank = Blocks.SPRUCE_PLANKS.defaultBlockState(), balk = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
        BlockState roze = Blocks.PINK_TERRACOTTA.defaultBlockState(), dak = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        BlockState lucht = Blocks.AIR.defaultBlockState(), glas = Blocks.GLASS_PANE.defaultBlockState();
        // the storeys: y from, shift east, material
        int[][] lagen = {{0, 0}, {3, 1}, {6, 2}};
        for (int i = 0; i < lagen.length; i++) {
            int y0 = lagen[i][0], dx = lagen[i][1];
            for (int y = y0; y < y0 + 3; y++) {
                for (int x = 0; x < 5; x++) {
                    for (int z = 0; z < 5; z++) {
                        boolean rand = x == 0 || x == 4 || z == 0 || z == 4;
                        boolean hoek = (x == 0 || x == 4) && (z == 0 || z == 4);
                        BlockState st = !rand ? lucht : i == 0 ? ((x + y + z) % 3 == 0 ? mos : steen) : i == 1 ? (hoek ? balk : plank) : (hoek ? balk : roze);
                        zet(level, o.offset(x + dx, y, z), st, true);
                    }
                }
            }
            // a ledge where the storey below sticks out on the west side
            if (dx > 0) {
                for (int z = 0; z < 5; z++) {
                    zet(level, o.offset(dx - 1, y0, z), Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM), true);
                }
            }
        }
        // windows
        zet(level, o.offset(0, 1, 2), glas, true);
        zet(level, o.offset(2, 1, 0), glas, true);
        zet(level, o.offset(2, 1, 4), glas, true);
        zet(level, o.offset(5, 4, 2), glas, true);
        zet(level, o.offset(3, 4, 4), glas, true);
        zet(level, o.offset(6, 7, 2), glas, true);
        zet(level, o.offset(4, 7, 0), glas, true);
        // the door (east)
        BlockState deur = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST);
        zet(level, o.offset(4, 0, 2), deur.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), true);
        zet(level, o.offset(4, 1, 2), deur.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), true);
        // the stepped roof, one more block east
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                zet(level, o.offset(3 + x, 9, z), dak, true);
            }
        }
        for (int x = 1; x < 4; x++) {
            for (int z = 1; z < 4; z++) {
                zet(level, o.offset(3 + x, 10, z), dak, true);
            }
        }
        zet(level, o.offset(5, 11, 2), dak, true);
        zet(level, o.offset(5, 12, 2), Blocks.LIGHTNING_ROD.defaultBlockState(), true);
        BlockState oor = nl.juiced.guhs.feature.guhscape.stad.GsStad.DAKOORTJE.get().defaultBlockState();
        oor = zetEigenschap(oor, "facing", "east");
        oor = zetEigenschap(oor, "kleur", "roze");
        zet(level, o.offset(4, 11, 2), oor, true);
        zet(level, o.offset(6, 11, 2), oor, true);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState zetEigenschap(BlockState st, String naam, String waarde) {
        var prop = st.getBlock().getStateDefinition().getProperty(naam);
        if (prop == null) {
            return st;
        }
        var v = prop.getValue(waarde);
        return v.isPresent() ? st.setValue((net.minecraft.world.level.block.state.properties.Property) prop, (Comparable) v.get()) : st;
    }

    // =====================================================================================================================
    // the proefveld
    // =====================================================================================================================

    /** Builds the proefveld (its own grass square, everything on it, the animals); the townsguhs come from the NPC keeper. */
    public static void bouwProefveld(ServerLevel level) {
        int n = GsQuestPlekken.PROEF_MAAT;
        BlockState gras = Blocks.GRASS_BLOCK.defaultBlockState(), aarde = Blocks.DIRT.defaultBlockState(), lucht = Blocks.AIR.defaultBlockState();
        int y0 = GsQuestPlekken.PROEF_Y;
        for (int x = 0; x < n; x++) {
            for (int z = 0; z < n; z++) {
                BlockPos p = new BlockPos(GsQuestPlekken.PROEF_X + x, y0, GsQuestPlekken.PROEF_Z + z);
                for (int y = 0; y < 8; y++) {
                    level.setBlock(p.above(y), lucht, Block.UPDATE_CLIENTS);
                }
                level.setBlock(p.below(), gras, Block.UPDATE_CLIENTS);
                level.setBlock(p.below(2), aarde, Block.UPDATE_CLIENTS);
                level.setBlock(p.below(3), aarde, Block.UPDATE_CLIENTS);
            }
        }
        for (int[] ne : GsQuestPlekken.P_NESTEN) {
            nest(level, proef(ne), false);
        }
        // a bit of mill wall with the grinding corner on its east side
        for (int z = 6; z <= 10; z++) {
            level.setBlock(proef(new int[] {6, 0, z}), Blocks.COBBLESTONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(proef(new int[] {6, 1, z}), Blocks.COBBLESTONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        maalhoek(level, proef(GsQuestPlekken.P_MEELBAK), proef(GsQuestPlekken.P_TRECHTER), proef(GsQuestPlekken.P_HENDEL), proef(GsQuestPlekken.P_SPINNEWIEL), false);
        // the shears' nail on a post
        BlockPos spijker = proef(GsQuestPlekken.P_SPIJKER);
        level.setBlock(spijker.north(), Blocks.SPRUCE_PLANKS.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(spijker.north().below(), Blocks.SPRUCE_PLANKS.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(spijker, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.SOUTH), Block.UPDATE_CLIENTS);
        // the grain patch: farmland with water in the middle
        int[] v = GsQuestPlekken.P_VELD;
        for (int x = v[0]; x <= v[2]; x++) {
            for (int z = v[1]; z <= v[3]; z++) {
                BlockPos p = new BlockPos(GsQuestPlekken.PROEF_X + x, y0, GsQuestPlekken.PROEF_Z + z);
                if (x == (v[0] + v[2]) / 2 && z == (v[1] + v[3]) / 2) {
                    level.setBlock(p.below(), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
                    continue;
                }
                level.setBlock(p.below(), Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmlandBlock.MOISTURE, 7), Block.UPDATE_CLIENTS);
                level.setBlock(p, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7), Block.UPDATE_CLIENTS);
            }
        }
        // the little meadow with an open gate
        int[] w = GsQuestPlekken.P_WEI;
        for (int x = w[0]; x <= w[2]; x++) {
            for (int z = w[1]; z <= w[3]; z++) {
                if (x != w[0] && x != w[2] && z != w[1] && z != w[3]) {
                    continue;
                }
                BlockPos p = new BlockPos(GsQuestPlekken.PROEF_X + x, y0, GsQuestPlekken.PROEF_Z + z);
                boolean poort = x == (w[0] + w[2]) / 2 && z == w[1];
                level.setBlock(p, poort ? Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.OPEN, true)
                        : Blocks.SPRUCE_FENCE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        schijf(level, proef(GsQuestPlekken.P_SCHIJF), proef(GsQuestPlekken.P_SCHIETPLEK), false);
        dieren(level);
    }

    /** The proefveld's cow and sheep (tagged as the town's: the kern lets them in, the farm treats them alike). */
    static void dieren(ServerLevel level) {
        for (Entity e : level.getEntitiesOfClass(Entity.class, GsQuestPlekken.proefDoos(), x -> x.entityTags().contains("gs_q_dier"))) {
            e.discard();
        }
        int[] w = GsQuestPlekken.P_WEI;
        double cx = GsQuestPlekken.PROEF_X + (w[0] + w[2]) / 2.0 + 0.5, cz = GsQuestPlekken.PROEF_Z + (w[1] + w[3]) / 2.0 + 0.5;
        spawnDier(level, nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonsters.STAD_KOE.get(), cx - 1.5, cz);   // (golf 4: the models' look)
        Entity schaap = spawnDier(level, nl.juiced.guhs.feature.guhscape.mob.model.GsModelMonsters.STAD_SCHAAP.get(), cx + 1.5, cz + 1);
        if (schaap instanceof net.minecraft.world.entity.animal.sheep.Sheep sh) {
            sh.setColor(DyeColor.WHITE);
        }
    }

    private static Entity spawnDier(ServerLevel level, EntityType<?> type, double x, double z) {
        Entity e = type.create(level, EntitySpawnReason.EVENT);
        if (e == null) {
            return null;
        }
        e.addTag(GsStad.TAG);
        e.addTag("gs_q_dier");
        if (e instanceof Mob m) {
            m.setPersistenceRequired();
        }
        e.snapTo(x, GsQuestPlekken.PROEF_Y, z, 0f, 0f);
        level.addFreshEntity(e);
        return e;
    }
}
