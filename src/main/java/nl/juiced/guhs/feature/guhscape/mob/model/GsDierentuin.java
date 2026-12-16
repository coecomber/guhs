package nl.juiced.guhs.feature.guhscape.mob.model;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.GuhscapeFeature;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtFeature;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterEntity;
import nl.juiced.guhs.feature.guhscape.stad.GsStad;

/**
 * Guhscape golf 4: the zoo ({@code /guhs guhscape monster dierentuin}), a grass field far away in {@code guhs:guhscape} with one of
 * every model and variant in rows (name tag: name, level, spawn id), plus the golf 3 placeholders in their new look (the test area's
 * rat, giant spider, wolf and Distelkobold, Knabbelstede's cow and sheep). The specimens stand still and never think
 * ({@link GsModelMonster#tentoon}); you can still attack them. Rows are numbered: {@code dierentuin <rij>} takes you to one.
 */
final class GsDierentuin {
    static final BlockPos OORSPRONG = new BlockPos(-8000, 64, -30000);
    static final String TAG = "gs_dierentuin";
    private static final int RIJ_BREED = 20;

    /** One specimen: its label, how wide / deep its cell is, how to make it (unplaced). */
    private record Stuk(String label, int breed, int diep, BiFunction<ServerLevel, BlockPos, Entity> maak) {
    }

    private record Plek(Stuk stuk, BlockPos tile) {
    }

    private static boolean gebouwd;
    @Nullable
    private static List<List<Plek>> rijen;
    private static int vulOver = -1;

    private GsDierentuin() {
    }

    // ---- the layout ---------------------------------------------------------------------------------------------------------------

    private static List<Stuk> stukken() {
        List<Stuk> l = new ArrayList<>();
        for (GsModelData.Variant v : GsModelData.alle()) {
            l.add(new Stuk(v.spawnId, cel(v.model.breedte * v.schaal, v.model.grootte), diep(v.model.lengte * v.schaal),
                    (level, t) -> label(GsModelMonsters.maak(v, level, t, true), v.soort.stats().naamSleutel(), v.soort.stats().gevechtsLevel(), v.spawnId)));
        }
        // the golf 3 placeholders in their new look
        l.add(new Stuk("gs_rat", 3, 3, (level, t) -> oud(level, t, GsGevechtFeature.RAT.get(), "testgebied: rat")));
        l.add(new Stuk("gs_reuzenspin", 4, 4, (level, t) -> oud(level, t, GsGevechtFeature.REUZENSPIN.get(), "testgebied: reuzenspin")));
        l.add(new Stuk("gs_wolf", 3, 4, (level, t) -> oud(level, t, GsGevechtFeature.WOLF.get(), "testgebied: wolf")));
        l.add(new Stuk("gs_distelkobold", 3, 3, (level, t) -> oud(level, t, GsGevechtFeature.DISTELKOBOLD.get(), "testgebied: distelkobold")));
        l.add(new Stuk("gs_kip", 3, 3, (level, t) -> oud(level, t, GuhscapeFeature.KIP.get(), "kippenhok: kip")));
        l.add(new Stuk("gs_stad_koe", 4, 4, (level, t) -> stad(level, t, GsModelMonsters.STAD_KOE.get(), null, false, "Knabbelstede: koe")));
        l.add(new Stuk("gs_stad_schaap", 3, 4, (level, t) -> stad(level, t, GsModelMonsters.STAD_SCHAAP.get(), DyeColor.WHITE, false, "Knabbelstede: schaap")));
        l.add(new Stuk("gs_stad_schaap_roze", 3, 4, (level, t) -> stad(level, t, GsModelMonsters.STAD_SCHAAP.get(), DyeColor.PINK, false, "Knabbelstede: Wolkje")));
        l.add(new Stuk("gs_stad_schaap_kaal", 3, 4, (level, t) -> stad(level, t, GsModelMonsters.STAD_SCHAAP.get(), DyeColor.WHITE, true, "Knabbelstede: geschoren")));
        return l;
    }

    private static int cel(float breedte, int grootte) {
        return Math.max(3, Math.max(grootte + 2, (int) Math.ceil(breedte) + 2));
    }

    private static int diep(float lengte) {
        return Math.max(3, (int) Math.ceil(lengte) + 2);
    }

    /**
     * The rows: each a list of specimens with their tile (a row is at most RIJ_BREED wide), a walkway south of it: the camera looks
     * north, the specimens face south (toward it).
     */
    static List<List<Plek>> rijen() {
        if (rijen != null) {
            return rijen;
        }
        List<List<Plek>> uit = new ArrayList<>();
        List<Stuk> rij = new ArrayList<>();
        int breed = 0;
        int z = OORSPRONG.getZ() + 3;
        List<Stuk> alle = stukken();
        for (int i = 0; i <= alle.size(); i++) {
            Stuk s = i < alle.size() ? alle.get(i) : null;
            if (s == null || breed + s.breed() > RIJ_BREED && !rij.isEmpty()) {
                int diep = rij.stream().mapToInt(Stuk::diep).max().orElse(3);
                List<Plek> plekken = new ArrayList<>();
                int x = OORSPRONG.getX() + 2;
                for (Stuk r : rij) {
                    plekken.add(new Plek(r, new BlockPos(x + r.breed() / 2, OORSPRONG.getY(), z + diep / 2)));
                    x += r.breed();
                }
                uit.add(plekken);
                z += diep + 4;   // (and a walkway: z + diep + 1)
                rij = new ArrayList<>();
                breed = 0;
            }
            if (s != null) {
                rij.add(s);
                breed += s.breed();
            }
        }
        rijen = uit;
        return uit;
    }

    private static AABB doos() {
        List<List<Plek>> r = rijen();
        int zMax = pad(r.get(r.size() - 1)) + 2;
        return new AABB(OORSPRONG.getX() - 4, OORSPRONG.getY() - 3, OORSPRONG.getZ() - 4, OORSPRONG.getX() + RIJ_BREED + 8, OORSPRONG.getY() + 10, zMax + 4);
    }

    /** Where you stand to look at row {@code rij} (1-based): the walkway south of it, in the middle. */
    private static BlockPos uitzicht(int rij) {
        List<List<Plek>> r = rijen();
        return new BlockPos(OORSPRONG.getX() + 2 + RIJ_BREED / 2, OORSPRONG.getY(), pad(r.get(Math.max(0, Math.min(r.size() - 1, rij - 1)))));
    }

    /** The walkway's z of a row: two tiles south of its deepest specimen's cell. */
    private static int pad(List<Plek> rij) {
        int diep = rij.stream().mapToInt(p -> p.stuk().diep()).max().orElse(3);
        int z0 = rij.get(0).tile().getZ() - diep / 2;
        return z0 + diep + 1;
    }

    // ---- building and filling -------------------------------------------------------------------------------------------------------

    private static void bouw(ServerLevel level) {
        AABB d = doos();
        int y = OORSPRONG.getY();
        BlockState gras = Blocks.GRASS_BLOCK.defaultBlockState(), steen = Blocks.STONE.defaultBlockState(), licht = Blocks.SEA_LANTERN.defaultBlockState(),
                pad = Blocks.DIRT_PATH.defaultBlockState(), lucht = Blocks.AIR.defaultBlockState();
        List<Integer> paden = new ArrayList<>();
        for (List<Plek> rij : rijen()) {
            paden.add(pad(rij));
        }
        for (int x = (int) d.minX; x <= (int) d.maxX; x++) {
            for (int z = (int) d.minZ; z <= (int) d.maxZ; z++) {
                boolean rand = x == (int) d.minX || x == (int) d.maxX || z == (int) d.minZ || z == (int) d.maxZ;
                level.setBlock(new BlockPos(x, y - 2, z), steen, Block.UPDATE_CLIENTS);
                BlockState vloer = Math.floorMod(x, 6) == 0 && Math.floorMod(z, 6) == 0 ? licht : paden.contains(z) ? pad : gras;
                level.setBlock(new BlockPos(x, y - 1, z), vloer, Block.UPDATE_CLIENTS);
                for (int dy = 0; dy <= 9; dy++) {
                    level.setBlock(new BlockPos(x, y + dy, z), dy == 0 && rand ? Blocks.SPRUCE_FENCE.defaultBlockState() : lucht, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /** The specimens (each spot first swept of an older one). */
    private static int vul(ServerLevel level) {
        int n = 0;
        for (List<Plek> rij : rijen()) {
            for (Plek p : rij) {
                Vec3 plek = Vec3.atBottomCenterOf(p.tile());
                for (Entity e : level.getEntitiesOfClass(Entity.class, new AABB(p.tile()).inflate(2, 3, 2),
                        e -> e.entityTags().contains(TAG) && e.position().subtract(plek).horizontalDistance() < 1.2)) {   // (an older one on this very spot; not a big neighbour)
                    e.discard();
                }
                Entity e = p.stuk().maak().apply(level, p.tile());
                if (e != null) {
                    e.addTag(TAG);
                    n++;
                }
            }
        }
        return n;
    }

    private static Entity label(@Nullable Entity e, String naamSleutel, int lv, String id) {
        if (e != null) {
            e.setCustomName(Component.translatable(naamSleutel).append(" (lv " + lv + ") · " + id));
            e.setCustomNameVisible(true);
        }
        return e;
    }

    /** A golf 3 monster type in its own (old) kind, standing still. */
    @Nullable
    private static Entity oud(ServerLevel level, BlockPos t, EntityType<? extends Mob> type, String label) {
        Mob m = type.create(level, EntitySpawnReason.EVENT);
        if (m == null) {
            return null;
        }
        if (m instanceof GsModelMonster mm) {
            mm.tentoon = true;
            GsModelMonsters.zet(mm, level, t, true);
        } else {
            Vec3 p = GsBeweging.stand(level, t);
            m.snapTo(p.x, p.y, p.z, 0f, 0f);
            m.setYBodyRot(0f);
            m.setYHeadRot(0f);
            m.setPersistenceRequired();
            level.addFreshEntity(m);
            if (m instanceof GsMonsterEntity me) {
                me.gsBrein().zetOp(t);
            }
        }
        m.setCustomName(Component.literal(label));
        m.setCustomNameVisible(true);
        return m;
    }

    /** Knabbelstede's cow / sheep (vanilla AI off), as the town's (so Guhscape lets it in). */
    @Nullable
    private static Entity stad(ServerLevel level, BlockPos t, EntityType<? extends Mob> type, @Nullable DyeColor kleur, boolean kaal, String label) {
        Mob m = type.create(level, EntitySpawnReason.EVENT);
        if (m == null) {
            return null;
        }
        if (m instanceof GsStadDieren.Schaap s) {
            s.setColor(kleur == null ? DyeColor.WHITE : kleur);
            s.setSheared(kaal);
        }
        m.setNoAi(true);
        m.setPersistenceRequired();
        m.addTag(GsStad.TAG);
        m.addTag(TAG);
        Vec3 p = GsBeweging.stand(level, t);
        m.snapTo(p.x, p.y, p.z, 0f, 0f);
        m.setYBodyRot(0f);
        m.setYHeadRot(0f);
        m.setCustomName(Component.literal(label));
        m.setCustomNameVisible(true);
        level.addFreshEntity(m);
        return m;
    }

    // ---- the command --------------------------------------------------------------------------------------------------------------

    /** To the zoo (row {@code rij}, 0 = the first); built the first time (or {@code opnieuw}), filled 2 s later (entities loaded). */
    static int naar(ServerPlayer p, int rij, boolean opnieuw) {
        if (!GsKern.isInGuhscape(p) && !GsKern.inloggen(p)) {
            return 0;
        }
        ServerLevel level = GsKern.level(p.level().getServer());
        if (level == null) {
            return 0;
        }
        boolean bouwen = opnieuw || !gebouwd || !level.getBlockState(uitzicht(1).below()).is(Blocks.DIRT_PATH);
        if (bouwen) {
            bouw(level);
            gebouwd = true;
        }
        GsKern.zetOp(p, uitzicht(Math.max(1, rij)));
        if (bouwen) {
            vulOver = 40;
            GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.monster.dierentuin", stukken().size()));
        }
        if (rij > 0) {
            GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.monster.dierentuin.rij", Math.min(rij, rijen().size()), rijen().size()));
        }
        return 1;
    }

    static int weg(ServerPlayer p) {
        ServerLevel level = GsKern.level(p.level().getServer());
        if (level == null) {
            return 0;
        }
        int n = 0;
        for (Entity e : level.getEntitiesOfClass(Entity.class, doos(), e -> e.entityTags().contains(TAG))) {
            e.discard();
            n++;
        }
        GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.monster.dierentuin.weg", n));
        return n;
    }

    /** Server tick: the delayed filling. */
    static void tick(MinecraftServer server) {
        if (vulOver < 0 || --vulOver > 0) {
            return;
        }
        vulOver = -1;
        ServerLevel level = GsKern.level(server);
        if (level != null) {
            vul(level);
        }
    }
}
