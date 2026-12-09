package nl.juiced.guhs.feature.guhscape.mob;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.GuhscapeFeature;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.wereld.GsWereldData;

/**
 * The chickens of Guhscape, one game tick at a time: each one wanders around its pen (a step now and then), or, when someone
 * attacks it, walks up to that player and pecks back every {@link GsKip#SNELHEID} ticks. A pen that misses chickens gets one back
 * {@link #TERUG_TICKS} game ticks after the last death. A dead chicken leaves bones, a raw chicken and sometimes feathers on its tile.
 */
public final class GsKippen {
    public static final int TERUG_TICKS = 25;

    private GsKippen() {
    }

    public static void tick(ServerLevel level, long nu) {
        GsWereldData d = GsWereldData.van(level);
        for (GsWereldData.Hok hok : d.hokken) {
            AABB doos = new AABB(hok.midden).inflate(hok.straal + 4, 4, hok.straal + 4);
            if (!level.hasChunkAt(hok.midden)) {
                continue;
            }
            List<GsKip> kippen = level.getEntitiesOfClass(GsKip.class, doos, k -> !k.isRemoved());
            long levend = kippen.stream().filter(GsKip::levend).count();
            if (levend < hok.aantal && level.getGameTime() >= hok.terugVanaf) {
                spawn(level, hok);
                hok.terugVanaf = level.getGameTime() + 20;   // (one at a time)
            }
            for (GsKip k : kippen) {
                if (k.levend()) {
                    tickKip(level, k, nu);
                }
            }
        }
    }

    static void tickKip(ServerLevel level, GsKip k, long nu) {
        RandomSource r = k.getRandom();
        BlockPos hier = k.tile();
        ServerPlayer doel = k.doelwit == null ? null : level.getServer().getPlayerList().getPlayer(k.doelwit);
        if (doel != null && (!GsKern.isInGuhscape(doel) || doel.level() != level || GsPad.afstand(GsTick.loper(doel).tile, hier) > 12)) {
            doel = null;
            k.doelwit = null;
        }
        if (doel != null) {
            k.wandelDoel = null;
            BlockPos daar = GsTick.loper(doel).tile;
            if (GsPad.naast(hier, daar)) {
                k.kijkNaar(doel.position());
                if (nu >= k.aanvalKlaar) {
                    k.aanvalKlaar = nu + GsKip.SNELHEID;
                    GsGevecht.kipPikt(k, doel);
                }
            } else {
                // dumb walking (MECHANIEK.md 2.8) toward the nearest tile next to the player: a chicken can get stuck behind a fence
                BlockPos naast = daar;
                int best = Integer.MAX_VALUE;
                for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    BlockPos t = daar.relative(dir);
                    int a = GsPad.afstand(t, hier);
                    if (a < best) {
                        best = a;
                        naast = t;
                    }
                }
                domStap(level, k, naast, false);
            }
            return;
        }
        if (k.wandelDoel == null && r.nextInt(8) == 0 && k.thuis != null) {
            // wandering (6.4): a random tile within its pen, walked to the dumb way
            k.wandelDoel = new BlockPos(k.thuis.getX() + r.nextInt(k.straal * 2 + 1) - k.straal, hier.getY(),
                    k.thuis.getZ() + r.nextInt(k.straal * 2 + 1) - k.straal);
        }
        if (k.wandelDoel != null) {
            if ((k.wandelDoel.getX() == hier.getX() && k.wandelDoel.getZ() == hier.getZ()) || !domStap(level, k, k.wandelDoel, binnenHok(k, hier))) {
                k.wandelDoel = null;
            }
        }
    }

    /** One dumb step toward a tile: diagonal, else along x, else along z (no path finding). False: no step possible. */
    static boolean domStap(ServerLevel level, GsKip k, BlockPos naar, boolean inHok) {
        BlockPos hier = k.tile();
        int dx = Integer.signum(naar.getX() - hier.getX()), dz = Integer.signum(naar.getZ() - hier.getZ());
        int[][] pogingen = {{dx, dz}, {dx, 0}, {0, dz}};
        for (int[] pg : pogingen) {
            if (pg[0] == 0 && pg[1] == 0) {
                continue;
            }
            BlockPos q = GsPad.stap(level, hier, pg[0], pg[1]);
            if (q != null && (!inHok || binnenHok(k, q)) && !bezet(level, q, k)) {
                k.stapNaar(q);
                return true;
            }
        }
        return false;
    }

    private static boolean binnenHok(GsKip k, BlockPos q) {
        return k.thuis == null || (Math.abs(q.getX() - k.thuis.getX()) <= k.straal && Math.abs(q.getZ() - k.thuis.getZ()) <= k.straal);
    }

    /** Another chicken already stands (or walks) there? */
    private static boolean bezet(ServerLevel level, BlockPos q, GsKip zelf) {
        for (GsKip o : level.getEntitiesOfClass(GsKip.class, new AABB(q).inflate(2), o -> o != zelf && o.levend())) {
            if (o.tile().equals(q)) {
                return true;
            }
        }
        return false;
    }

    static void spawn(ServerLevel level, GsWereldData.Hok hok) {
        RandomSource r = level.getRandom();
        for (int poging = 0; poging < 12; poging++) {
            int x = hok.midden.getX() + r.nextInt(hok.straal * 2 + 1) - hok.straal;
            int z = hok.midden.getZ() + r.nextInt(hok.straal * 2 + 1) - hok.straal;
            BlockPos t = GsPad.grond(level, x, hok.midden.getY(), z);
            if (t == null) {
                continue;
            }
            GsKip k = GuhscapeFeature.KIP.get().create(level, EntitySpawnReason.EVENT);
            if (k == null) {
                return;
            }
            Vec3 p = GsBeweging.stand(level, t);
            k.snapTo(p.x, p.y, p.z, r.nextFloat() * 360f, 0f);
            k.thuis = hok.midden;
            k.straal = hok.straal;
            level.addFreshEntity(k);
            return;
        }
    }

    /** A chicken died: its pen waits a while before it gets a new one. */
    static void gestorven(GsKip k) {
        if (k.level() instanceof ServerLevel sl && k.thuis != null) {
            for (GsWereldData.Hok hok : GsWereldData.van(sl).hokken) {
                if (hok.midden.equals(k.thuis)) {
                    hok.terugVanaf = sl.getGameTime() + (long) TERUG_TICKS * GsTick.SERVER_TICKS;
                }
            }
        }
    }

    /** What a dead chicken leaves on its tile: always bones and a raw chicken, half of the time feathers. */
    static void drops(ServerLevel level, GsKip k) {
        Vec3 p = GsBeweging.stand(level, k.tile());
        leg(level, p, new ItemStack(Items.BONE));
        leg(level, p, new ItemStack(Items.CHICKEN));
        RandomSource r = k.getRandom();
        if (r.nextBoolean()) {
            leg(level, p, new ItemStack(Items.FEATHER, 5 + 5 * r.nextInt(3)));
        }
    }

    /** An item lying still on a tile (only clicking "Pakken" picks it up). */
    public static ItemEntity leg(ServerLevel level, Vec3 p, ItemStack s) {
        ItemEntity e = new ItemEntity(level, p.x, p.y + 0.05, p.z, s, 0, 0, 0);
        e.setPickUpDelay(40);
        level.addFreshEntity(e);
        return e;
    }
}
