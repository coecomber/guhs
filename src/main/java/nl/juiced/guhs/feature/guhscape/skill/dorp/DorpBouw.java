package nl.juiced.guhs.feature.guhscape.skill.dorp;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.stad.GsStad;

/**
 * Places the skills-dorp things in the world with its own code (never in the town's NBT, CONTRACT_GOLF3): the farming corner,
 * the stalls with their guh owners, the louche Mika's, the chests and the Hooibalenbaan, in Knabbelstede ({@link DorpPlekken.Plaats#KS})
 * and on the dorpsveld next to the test area ({@link DorpPlekken.Plaats#TEST}). Built once per place ({@link #VERSIE} in
 * {@link DorpWereldData}); {@link #tick} keeps it up every 2 s while players are in Guhscape: it rebuilds KS when the town was rebuilt
 * over it, refills stalls / chests / nettles / frogspawn whose time has come, and puts the NPCs back (they are never saved).
 * {@code /guhs guhscape dorp bouw} builds both anew.
 */
public final class DorpBouw {
    public static final int VERSIE = 2;   // (2: the invisible walls two high: one high you could step up onto them)
    static final String TAG = "gs_dorp";
    private static final int VLAG = Block.UPDATE_CLIENTS;

    private DorpBouw() {
    }

    // =====================================================================================================================
    // keeping it up
    // =====================================================================================================================

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 40 != 23) {
            return;
        }
        ServerLevel level = GsKern.level(server);
        if (level == null || level.players().isEmpty()) {
            return;
        }
        DorpWereldData d = DorpWereldData.van(level);
        for (DorpPlekken.Plaats p : DorpPlekken.Plaats.values()) {
            if (p == DorpPlekken.Plaats.KS && GsStad.Data.van(level).gebouwd < 1) {
                continue;   // (the town first: GsStad builds it on its own tick)
            }
            if (p == DorpPlekken.Plaats.KS && (nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.heeft("moestuin") || nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.heeft("parcours"))) {
                continue;   // (golf 4 lader: the world package has its own patches/course; dorp does not build them from the csv yet)
            }
            if (p == DorpPlekken.Plaats.GS) {
                continue;   // (golf 3 tutorial: built together with the Guhschool island, GsTutorialPlekken.zet)
            }
            if (d.versie(p) < VERSIE || (p == DorpPlekken.Plaats.KS && weg(level))) {
                bouw(level, p);
                d.zetVersie(p, VERSIE);
            }
        }
        for (DorpPlekken.Plek pl : DorpPlekken.alle()) {
            if (!level.isLoaded(pl.anker)) {
                continue;
            }
            switch (pl.soort) {
                case KRAAM -> {
                    if (d.terugNu(level, pl.id)) {
                        kraamWaren(level, pl, true);
                    }
                }
                case KIST -> {
                    if (d.terugNu(level, pl.id)) {
                        kistOpen(level, pl, false);
                    }
                }
                case BRANDNETEL -> {
                    for (BlockPos b : blokken(pl)) {
                        if (d.terugNu(level, sleutel(b)) || !d.leeg(level, sleutel(b)) && !level.getBlockState(b).is(Blocks.FERN)) {
                            level.setBlock(b, Blocks.FERN.defaultBlockState(), VLAG);
                        }
                    }
                }
                case KIKKERDRIL -> {
                    for (BlockPos b : drilPlekken(pl)) {
                        if (d.terugNu(level, sleutel(b)) || !d.leeg(level, sleutel(b)) && !level.getBlockState(b).is(Blocks.FROGSPAWN)) {
                            level.setBlock(b, Blocks.FROGSPAWN.defaultBlockState(), VLAG);
                        }
                    }
                }
                default -> {
                }
            }
        }
        npcs(level);
    }

    /** Was KS's work wiped (the town rebuilt over the stalls)? Only checked where loaded. */
    private static boolean weg(ServerLevel level) {
        for (Dieverij.KraamPlek k : Dieverij.kraamPlekken()) {
            if (k.plaats() == DorpPlekken.Plaats.KS && level.isLoaded(k.counter())) {
                return !level.getBlockState(k.counter()).is(Blocks.SPRUCE_PLANKS);
            }
        }
        return false;
    }

    /** Every Mika and stall owner whose spot is loaded stands there once. */
    static void npcs(ServerLevel level) {
        for (Dieverij.MikaPlek m : Dieverij.mikaPlekken()) {
            String id = m.plaats().name().toLowerCase() + "_mika_" + m.soort().id;
            if (!level.isPositionEntityTicking(m.pos())) {
                continue;
            }
            List<DorpMika> daar = level.getEntitiesOfClass(DorpMika.class, new AABB(m.pos()).inflate(8), e -> id.equals(e.plek) && !e.isRemoved());
            if (daar.isEmpty()) {
                DorpMika e = DorpFeature.MIKA.get().create(level, EntitySpawnReason.EVENT);
                if (e != null) {
                    e.plek = id;
                    e.thuis = m.pos();
                    e.zetSoort(m.soort());
                    zetNeer(level, e, m.pos(), m.yaw());
                }
            } else {
                for (int i = 1; i < daar.size(); i++) {
                    daar.get(i).discard();
                }
            }
        }
        for (DorpPlekken.Plek pl : DorpPlekken.alle()) {
            if (pl.soort != DorpPlekken.Soort.KRAAM || pl.kant == null || pl.plaats == DorpPlekken.Plaats.GS) {
                continue;   // (GS: Kramer Achterdocht, a Guhschool guide, "looks the other way": no owner, never caught)
            }
            BlockPos plek = pl.anker.relative(pl.kant.getOpposite());
            if (!level.isPositionEntityTicking(plek)) {
                continue;
            }
            List<DorpKraamGuh> daar = level.getEntitiesOfClass(DorpKraamGuh.class, new AABB(plek).inflate(6), e -> pl.id.equals(e.plek) && !e.isRemoved());
            if (daar.isEmpty()) {
                DorpKraamGuh e = DorpFeature.KRAAM_GUH.get().create(level, EntitySpawnReason.EVENT);
                Dieverij.Kraam k = Dieverij.kraam(pl);
                if (e != null && k != null) {
                    e.plek = pl.id;
                    e.thuis = plek;
                    e.kant = pl.kant;
                    e.wear(nl.juiced.guhs.entity.GuhClothes.TUINSCHORTJE);
                    e.setCustomName(net.minecraft.network.chat.Component.translatable(k.eigenaarSleutel()));
                    e.setCustomNameVisible(true);
                    zetNeer(level, e, plek, pl.kant.toYRot());
                }
            } else {
                for (int i = 1; i < daar.size(); i++) {
                    daar.get(i).discard();
                }
            }
        }
    }

    private static void zetNeer(ServerLevel level, Entity e, BlockPos p, float yaw) {
        e.addTag(TAG);
        e.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw, 0f);
        e.setYHeadRot(yaw);
        level.addFreshEntity(e);
    }

    @Nullable
    static DorpKraamGuh eigenaar(ServerLevel level, DorpPlekken.Plek pl) {
        List<DorpKraamGuh> l = level.getEntitiesOfClass(DorpKraamGuh.class, pl.doos().inflate(4), e -> pl.id.equals(e.plek) && !e.isRemoved());
        return l.isEmpty() ? null : l.get(0);
    }

    // =====================================================================================================================
    // shared depletion helpers (stalls, chests, nettles, frogspawn)
    // =====================================================================================================================

    static String sleutel(BlockPos b) {
        return b.getX() + "," + b.getY() + "," + b.getZ();
    }

    static List<BlockPos> blokken(DorpPlekken.Plek pl) {
        return BlockPos.betweenClosedStream(pl.min, pl.max).map(BlockPos::immutable).toList();
    }

    static List<BlockPos> drilPlekken(DorpPlekken.Plek pl) {
        return List.of(pl.min.offset(1, 0, 0), pl.min.offset(4, 0, 0));
    }

    @Nullable
    static BlockPos eenNetel(ServerLevel level, DorpPlekken.Plek pl) {
        for (BlockPos b : blokken(pl)) {
            if (level.getBlockState(b).is(Blocks.FERN)) {
                return b;
            }
        }
        return null;
    }

    static void plukNetel(ServerLevel level, BlockPos b) {
        level.setBlock(b, Blocks.SHORT_GRASS.defaultBlockState(), VLAG);
        DorpWereldData.van(level).maakLeeg(level, sleutel(b), 30);
    }

    @Nullable
    static BlockPos eenDril(ServerLevel level, DorpPlekken.Plek pl) {
        for (BlockPos b : drilPlekken(pl)) {
            if (level.getBlockState(b).is(Blocks.FROGSPAWN)) {
                return b;
            }
        }
        return null;
    }

    static void schepDril(ServerLevel level, BlockPos b) {
        level.setBlock(b, Blocks.AIR.defaultBlockState(), VLAG);
        DorpWereldData.van(level).maakLeeg(level, sleutel(b), 25);
    }

    /** The goods on a stall's counter (shared: an emptied stall is bare for everybody). */
    static void kraamWaren(ServerLevel level, DorpPlekken.Plek pl, boolean aan) {
        Dieverij.Kraam k = Dieverij.kraam(pl);
        if (k == null || pl.kant == null) {
            return;
        }
        Direction.Axis langs = pl.kant.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        BlockState[] w = waren(k);
        for (int i = -1; i <= 1; i++) {
            BlockPos b = pl.anker.relative(langs, i).above();
            level.setBlock(b, aan ? w[i + 1] : Blocks.AIR.defaultBlockState(), VLAG);
        }
    }

    private static BlockState[] waren(Dieverij.Kraam k) {
        return switch (k) {
            case KOEK -> new BlockState[] {Blocks.CAKE.defaultBlockState(), Blocks.PINK_CANDLE_CAKE.defaultBlockState(), Blocks.CAKE.defaultBlockState()};
            case GROENTE -> new BlockState[] {Blocks.MELON.defaultBlockState(), Blocks.PUMPKIN.defaultBlockState(), Blocks.MELON.defaultBlockState()};
            case STOFFEN -> new BlockState[] {Blocks.PINK_WOOL.defaultBlockState(), Blocks.WHITE_WOOL.defaultBlockState(), Blocks.LIGHT_BLUE_WOOL.defaultBlockState()};
            case VIS -> new BlockState[] {Blocks.PACKED_ICE.defaultBlockState(), Blocks.DRIED_KELP_BLOCK.defaultBlockState(), Blocks.PACKED_ICE.defaultBlockState()};
            case KRUIDEN -> new BlockState[] {Blocks.POTTED_FERN.defaultBlockState(), Blocks.POTTED_BLUE_ORCHID.defaultBlockState(), Blocks.POTTED_DANDELION.defaultBlockState()};
            case OEFEN -> new BlockState[] {Blocks.CAKE.defaultBlockState(), Blocks.PINK_CANDLE_CAKE.defaultBlockState(), Blocks.CAKE.defaultBlockState()};
        };
    }

    /** A chest's lid (open = robbed, for a while). */
    static void kistOpen(ServerLevel level, DorpPlekken.Plek pl, boolean open) {
        level.blockEvent(pl.anker, Blocks.CHEST, 1, open ? 1 : 0);
    }

    // =====================================================================================================================
    // building
    // =====================================================================================================================

    /** Builds one place from scratch (its blocks; the NPCs come with the next tick). */
    public static void bouw(ServerLevel level, DorpPlekken.Plaats p) {
        if (p == DorpPlekken.Plaats.GS) {
            bouwGs(level);
            return;
        }
        if (p == DorpPlekken.Plaats.TEST) {
            veld(level);
        }
        tuin(level, DorpPlekken.tuin(p));
        baan(level, DorpPlekken.baan(p), p);
        for (DorpPlekken.Plek pl : DorpPlekken.alle()) {
            if (pl.plaats != p) {
                continue;
            }
            if (pl.soort == DorpPlekken.Soort.KRAAM) {
                kraam(level, pl);
            } else if (pl.soort == DorpPlekken.Soort.KIST) {
                Direction kijk = Direction.SOUTH;
                zet(level, pl.anker.below(), Blocks.COBBLESTONE.defaultBlockState());
                zet(level, pl.anker, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, kijk));
            }
        }
        if (p == DorpPlekken.Plaats.KS) {
            ksPaden(level);
        }
        // the shared state starts full
        DorpWereldData d = DorpWereldData.van(level);
        d.terug.keySet().removeIf(k -> true);
        d.setDirty();
        for (Entity e : level.getEntitiesOfClass(Entity.class, new AABB(DorpPlekken.tuin(p)).inflate(200),
                e -> e.entityTags().contains(TAG) && (e instanceof DorpMika m && m.plek.startsWith(p.name().toLowerCase())
                        || e instanceof DorpKraamGuh g && g.plek.startsWith(p.name().toLowerCase())))) {
            e.discard();
        }
    }

    /**
     * GS (golf 3 tutorial, the Guhschool island): only what its exercises need, on the island's own props: the patches' soil + the
     * invisible walls, the practice stall's counter and goods, the practice chest. The mini course is the island's own ground.
     */
    static void bouwGs(ServerLevel level) {
        for (DorpPlekken.Plek pl : DorpPlekken.alle()) {
            if (pl.plaats != DorpPlekken.Plaats.GS) {
                continue;
            }
            if (pl.soort.isVak()) {
                for (BlockPos g : pl.grond()) {
                    zet(level, g, Blocks.COARSE_DIRT.defaultBlockState());
                    zet(level, g.above(), Blocks.BARRIER.defaultBlockState());
                    zet(level, g.above(2), Blocks.BARRIER.defaultBlockState());
                }
            } else if (pl.soort == DorpPlekken.Soort.KRAAM) {
                kraam(level, pl);
            } else if (pl.soort == DorpPlekken.Soort.KIST && !level.getBlockState(pl.anker).is(Blocks.CHEST)) {
                zet(level, pl.anker, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
            }
        }
    }

    static void zet(ServerLevel level, BlockPos b, BlockState s) {
        level.setBlock(b, s, VLAG);
    }

    /** Ground (grass on dirt on stone) where the empty dimension has nothing yet; {@code y} = feet level. */
    static void grond(ServerLevel level, int x0, int x1, int z0, int z1, int y) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                m.set(x, y - 1, z);
                if (!level.getBlockState(m).isAir()) {
                    continue;
                }
                for (int dy = 1; dy <= 6; dy++) {
                    m.setY(y - dy);
                    level.setBlock(m, dy == 1 ? Blocks.GRASS_BLOCK.defaultBlockState() : dy <= 4 ? Blocks.DIRT.defaultBlockState()
                            : Blocks.STONE.defaultBlockState(), VLAG);
                }
            }
        }
    }

    /** Clears plants (grass, flowers) at feet level in a box. */
    static void wied(ServerLevel level, BlockPos van, BlockPos tot) {
        for (BlockPos b : BlockPos.betweenClosed(van, tot)) {
            BlockState s = level.getBlockState(b);
            if (!s.isAir() && s.canBeReplaced()) {
                level.setBlock(b, Blocks.AIR.defaultBlockState(), VLAG);
            }
        }
    }

    static void pad(ServerLevel level, BlockPos voet) {
        BlockPos g = voet.below();
        BlockState s = level.getBlockState(g);
        if (s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT) || s.is(Blocks.COARSE_DIRT)) {
            zet(level, g, Blocks.DIRT_PATH.defaultBlockState());
        }
        BlockState boven = level.getBlockState(voet);
        if (!boven.isAir() && boven.canBeReplaced()) {
            zet(level, voet, Blocks.AIR.defaultBlockState());
        }
    }

    /** The dorpsveld next to the POC test area: ground and a path from the test area's east-west path. */
    static void veld(ServerLevel level) {
        int y = DorpPlekken.TEST_Y;
        grond(level, 36, DorpPlekken.TEST_X1, DorpPlekken.TEST_Z0, DorpPlekken.TEST_Z1, y);
        for (int x = 31; x <= 100; x++) {
            for (int z = 0; z <= 1; z++) {
                pad(level, new BlockPos(x, y, z));
            }
        }
        for (int z = -18; z <= 0; z++) {
            pad(level, new BlockPos(44, y, z));
            pad(level, new BlockPos(45, y, z));
        }
        for (int z = 1; z <= 21; z++) {
            pad(level, new BlockPos(40, y, z));
        }
        for (int x = 70; x <= 96; x++) {
            pad(level, new BlockPos(x, y, -11));
            pad(level, new BlockPos(x, y, -17));
            pad(level, new BlockPos(x, y, -23));
        }
        for (int z = -23; z <= 0; z++) {
            pad(level, new BlockPos(88, y, z));
        }
    }

    /** Knabbelstede: a path from the end of the east road to the Hooibalenbaan's return path. */
    static void ksPaden(ServerLevel level) {
        for (int x = 150; x <= 163; x++) {
            pad(level, DorpPlekken.ks(x, 7, 69));
            pad(level, DorpPlekken.ks(x, 7, 70));
        }
        for (int z = 65; z <= 70; z++) {
            pad(level, DorpPlekken.ks(162, 7, z));
            pad(level, DorpPlekken.ks(163, 7, z));
        }
    }

    /** The farming corner at {@code f} (feet level). */
    static void tuin(ServerLevel level, BlockPos f) {
        wied(level, f.offset(-3, 0, -1), f.offset(18, 1, 10));
        for (int x = -3; x <= 18; x++) {
            for (int z = -1; z <= 10; z++) {
                BlockPos g = f.offset(x, -1, z);
                if (level.getBlockState(g).is(Blocks.DIRT_PATH) || level.getBlockState(g).is(Blocks.COARSE_DIRT)) {
                    zet(level, g, Blocks.GRASS_BLOCK.defaultBlockState());
                }
            }
        }
        for (DorpPlekken.Plek pl : DorpPlekken.alle()) {
            if (!pl.anker.closerThan(f, 30) || !pl.soort.isVak()) {
                continue;
            }
            // the soil (the client draws farmland + your own crop over it) and an invisible wall: you stand next to a patch, not on it
            for (BlockPos g : pl.grond()) {
                zet(level, g, Blocks.COARSE_DIRT.defaultBlockState());
                zet(level, g.above(), Blocks.BARRIER.defaultBlockState());
                zet(level, g.above(2), Blocks.BARRIER.defaultBlockState());
            }
            // paths round it
            for (int x = pl.min.getX() - 1; x <= pl.max.getX() + 1; x++) {
                for (int z = pl.min.getZ() - 1; z <= pl.max.getZ() + 1; z++) {
                    BlockPos v = new BlockPos(x, pl.min.getY() + 1, z);
                    if (!pl.bevat(v.below())) {
                        pad(level, v);
                    }
                }
            }
        }
        // the water channel (flasks, frogspawn) with dirt under it
        for (int x = 0; x <= 5; x++) {
            zet(level, f.offset(x, -2, 4), Blocks.DIRT.defaultBlockState());
            zet(level, f.offset(x, -1, 4), Blocks.WATER.defaultBlockState());
            zet(level, f.offset(x, 0, 4), Blocks.AIR.defaultBlockState());
        }
        zet(level, f.offset(1, 0, 4), Blocks.FROGSPAWN.defaultBlockState());
        zet(level, f.offset(4, 0, 4), Blocks.FROGSPAWN.defaultBlockState());
        zet(level, f.offset(10, 0, 8), Blocks.COMPOSTER.defaultBlockState());
        zet(level, f.offset(-2, 0, 4), Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        zet(level, f.offset(15, 0, 1), Blocks.BREWING_STAND.defaultBlockState());
        zet(level, f.offset(15, -1, 1), Blocks.SPRUCE_PLANKS.defaultBlockState());
        for (int x = 15; x <= 16; x++) {
            for (int z = 6; z <= 7; z++) {
                zet(level, f.offset(x, 0, z), Blocks.FERN.defaultBlockState());
            }
        }
        // a low hedge behind the herbs, a lantern by the barrel
        for (int x = 11; x <= 14; x++) {
            zet(level, f.offset(x, 0, 1), Blocks.AZALEA_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true));
        }
        zet(level, f.offset(-2, 1, 4), Blocks.LANTERN.defaultBlockState());
    }

    /** One stall: counter, goods, back posts, a striped canopy (pink / white). */
    static void kraam(ServerLevel level, DorpPlekken.Plek pl) {
        if (pl.kant == null) {
            return;
        }
        Direction terug = pl.kant.getOpposite();
        Direction.Axis langs = pl.kant.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        BlockPos c = pl.anker;
        wied(level, c.relative(terug).relative(langs, -2), c.relative(pl.kant).relative(langs, 2).above(3));
        for (int i = -1; i <= 1; i++) {
            BlockPos b = c.relative(langs, i);
            zet(level, b, Blocks.SPRUCE_PLANKS.defaultBlockState());
            BlockPos achter = b.relative(terug);
            if (i != 0) {
                for (int dy = 0; dy <= 2; dy++) {
                    zet(level, achter.above(dy), Blocks.SPRUCE_FENCE.defaultBlockState());
                }
            }
            for (int d = -1; d <= 1; d++) {
                BlockPos dak = b.relative(pl.kant, d).above(3);
                zet(level, dak, ((i + 1) % 2 == 0 ? Blocks.PINK_WOOL : Blocks.WHITE_WOOL).defaultBlockState());
            }
        }
        kraamWaren(level, pl, true);
        verbind(level, c.relative(terug).relative(langs, -1), c.relative(terug).relative(langs, 1).above(2));
    }

    /** Fences and the like get their shapes from their neighbours. */
    static void verbind(ServerLevel level, BlockPos a, BlockPos b) {
        for (BlockPos p : BlockPos.betweenClosed(a, b)) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof CrossCollisionBlock) {
                level.setBlock(p, Block.updateFromNeighbourShapes(s, level, p), VLAG);
            }
        }
    }

    /** The Hooibalenbaan at {@code a} (feet level, x along the course). Geometry: Behendigheid.OBSTAKELS. */
    static void baan(ServerLevel level, BlockPos a, DorpPlekken.Plaats plaats) {
        grond(level, a.getX() - 8, a.getX() + 52, a.getZ() - 9, a.getZ() + 10, a.getY());
        wied(level, a.offset(-6, 0, -8), a.offset(50, 6, 9));
        // clear whatever stood there (a rebuild) up to the roof height
        for (BlockPos b : BlockPos.betweenClosed(a.offset(-2, 0, -6), a.offset(49, 6, 6))) {
            if (!level.getBlockState(b).isAir()) {
                level.setBlock(b, Blocks.AIR.defaultBlockState(), VLAG);
            }
        }
        for (BlockPos b : BlockPos.betweenClosed(a.offset(-2, -3, -6), a.offset(49, -1, 6))) {
            BlockState s = level.getBlockState(b);
            if (s.is(Blocks.WATER) || s.is(Blocks.SAND) || s.is(Blocks.STRIPPED_OAK_LOG) || s.is(Blocks.OAK_FENCE) || s.isAir()) {
                level.setBlock(b, b.getY() == a.getY() - 1 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.DIRT.defaultBlockState(), VLAG);
            }
        }
        BlockState hooi = Blocks.HAY_BLOCK.defaultBlockState();
        // 1 hooibalen: a wall of hay, two high
        for (int z = -3; z <= 3; z++) {
            zet(level, a.offset(4, 0, z), hooi);
            zet(level, a.offset(4, 1, z), hooi);
        }
        zet(level, a.offset(5, 0, -3), hooi);
        zet(level, a.offset(3, 0, 3), hooi);
        // 2 hekjes: three hurdles
        for (int x : new int[] {10, 12, 14}) {
            for (int z = -1; z <= 1; z++) {
                zet(level, a.offset(x, 0, z), Blocks.OAK_FENCE.defaultBlockState());
            }
            verbind(level, a.offset(x, 0, -1), a.offset(x, 0, 1));
        }
        // 3 molenbalk: a ditch with a beam over it (barriers on the beam: you only cross it as the obstacle)
        sloot(level, a, 19, 25, -4, 4);
        for (int x = 18; x <= 26; x++) {
            zet(level, a.offset(x, -1, 0), Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            zet(level, a.offset(x, 0, 0), Blocks.BARRIER.defaultBlockState());
            zet(level, a.offset(x, 1, 0), Blocks.BARRIER.defaultBlockState());
        }
        for (int[] lelie : new int[][] {{20, -3}, {23, 2}, {24, -2}, {21, 3}}) {
            zet(level, a.offset(lelie[0], 0, lelie[1]), Blocks.LILY_PAD.defaultBlockState());
        }
        // 4 touw: the second ditch, a frame with a chain to swing on
        sloot(level, a, 30, 34, -5, 5);
        for (int z : new int[] {-3, 3}) {
            for (int y = -2; y <= 3; y++) {
                zet(level, a.offset(32, y, z), Blocks.OAK_FENCE.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, y < 0));
            }
        }
        for (int z = -3; z <= 3; z++) {
            zet(level, a.offset(32, 4, z), Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        }
        for (int y = 1; y <= 3; y++) {
            zet(level, a.offset(32, y, 0), Blocks.IRON_CHAIN.defaultBlockState());
        }
        // 5-6 the barn: solid, a ladder on the west wall, a flat roof with only its ridge to walk on, a chimney in the way
        for (int x = 38; x <= 43; x++) {
            for (int z = -3; z <= 3; z++) {
                boolean rand = x == 38 || x == 43 || z == -3 || z == 3;
                for (int y = 0; y <= 2; y++) {
                    zet(level, a.offset(x, y, z), rand ? Blocks.SPRUCE_PLANKS.defaultBlockState() : hooi);
                }
                zet(level, a.offset(x, 3, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
                if (z != 0) {
                    zet(level, a.offset(x, 4, z), Blocks.BARRIER.defaultBlockState());
                    zet(level, a.offset(x, 5, z), Blocks.BARRIER.defaultBlockState());
                }
            }
        }
        for (int y = 0; y <= 2; y++) {
            zet(level, a.offset(37, y, 0), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
        }
        zet(level, a.offset(40, 4, 0), Blocks.BRICKS.defaultBlockState());
        zet(level, a.offset(40, 5, 0), Blocks.BRICKS.defaultBlockState());
        zet(level, a.offset(38, 4, -3), GsStad.DAKOORTJE.get().defaultBlockState());
        zet(level, a.offset(43, 4, 3), GsStad.DAKOORTJE.get().defaultBlockState());
        // 7 the haystack to jump into
        for (int x = 45; x <= 46; x++) {
            for (int z = -1; z <= 1; z++) {
                zet(level, a.offset(x, 0, z), hooi);
            }
        }
        zet(level, a.offset(45, 1, -1), hooi);
        zet(level, a.offset(45, 1, 1), hooi);
        // paths: between the obstacles, back along the south side, and to the start
        for (int[] r : new int[][] {{-1, 2}, {6, 8}, {16, 17}, {27, 29}, {35, 36}, {47, 48}}) {
            for (int x = r[0]; x <= r[1]; x++) {
                pad(level, a.offset(x, 0, 0));
            }
        }
        for (int x = -6; x <= 50; x++) {
            pad(level, a.offset(x, 0, 7));
        }
        for (int z = 0; z <= 7; z++) {
            pad(level, a.offset(-1, 0, z));
            pad(level, a.offset(48, 0, z));
        }
        zet(level, a.offset(-2, 0, -1), Blocks.PINK_BANNER.defaultBlockState());
    }

    /** A ditch: water two deep on sand, from x0..x1 (course x) and z0..z1. */
    private static void sloot(ServerLevel level, BlockPos a, int x0, int x1, int z0, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                zet(level, a.offset(x, -3, z), Blocks.SAND.defaultBlockState());
                zet(level, a.offset(x, -2, z), Blocks.WATER.defaultBlockState());
                zet(level, a.offset(x, -1, z), Blocks.WATER.defaultBlockState());
            }
        }
    }
}
