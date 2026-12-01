package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/**
 * Z8-RAID: the running scenery of De Rijdende Burcht ({@link RaidDecor}): trees and tents along the lanes, ruts and flowers on them, and
 * on stop 1 hay bales and market stalls in the way. Runs as long as a group is inside; the speed follows the wheels that are left.
 */
public final class Decorbaan {
    static final float SNEL = 0.62f, STILSTAND = 0f;
    private static final List<UUID> STUKKEN = new ArrayList<>();
    private static final Set<UUID> MIJN = new HashSet<>();
    private static float vaart;

    private Decorbaan() {
    }

    static boolean heeft(RaidDecor d) {
        return MIJN.contains(d.getUUID());
    }

    static boolean loopt() {
        return !STUKKEN.isEmpty();
    }

    public static int aantal() {
        return STUKKEN.size();
    }

    static void begin(ServerLevel sl, int hindernissen) {
        stop(sl);
        vaart = SNEL;
        Random r = new Random(8);
        Vec3 m = Vec3.atBottomCenterOf(Z8RaidPlekken.anker());
        float l = RaidDecor.LENGTE;
        for (int kant = -1; kant <= 1; kant += 2) {
            for (int i = 0; i < 9; i++) {                                              // trees, two rows
                zet(sl, 0, m.add(0, 0, kant * (58 + r.nextInt(9))), l * i / 9 + r.nextFloat() * 8);
                if (i % 2 == 0) {
                    zet(sl, 1, m.add(0, 0, kant * (55.5 + r.nextInt(4))), l * i / 9 + 9 + r.nextFloat() * 6);
                }
            }
            for (int i = 0; i < 4; i++) {
                zet(sl, 5, m.add(0, 0, kant * 54.6), l * i / 4 + r.nextFloat() * 9);    // fences
                zet(sl, i % 2 == 0 ? 4 : 3, m.add(0, 0, kant * (58.5 + r.nextInt(3))), l * i / 4 + 21);
                zet(sl, 7, m.add(0, 0, kant * (51.5 + r.nextInt(3))), l * i / 4 + 34 + r.nextFloat() * 8);
            }
            for (int i = 0; i < 8; i++) {                                              // ruts on the lane
                zet(sl, 6, m.add(0, 0.02, kant * (40 + (i % 3) * 5)), l * i / 8);
            }
        }
        for (int i = 0; i < hindernissen; i++) {
            zet(sl, i % 3 == 2 ? 3 : 2, m.add(0, 0, (i % 2 == 0 ? 1 : -1) * (38 + (i * 7) % 13)), l * i / Math.max(1, hindernissen) + 13);
        }
    }

    private static void zet(ServerLevel sl, int soort, Vec3 v, float basis) {
        if (Z8RaidRegistry.DECOR.get().create(sl, EntitySpawnReason.MOB_SUMMONED) instanceof RaidDecor d) {
            d.stel(soort, v, basis, vaart);
            MIJN.add(d.getUUID());
            sl.addFreshEntity(d);
            STUKKEN.add(d.getUUID());
        }
    }

    static void snelheid(ServerLevel sl, float v) {
        if (Math.abs(v - vaart) < 1e-4) {
            return;
        }
        vaart = v;
        for (RaidDecor d : stukken(sl)) {
            d.zet(v);
        }
    }

    static List<RaidDecor> stukken(ServerLevel sl) {
        List<RaidDecor> l = new ArrayList<>();
        for (UUID u : STUKKEN) {
            if (sl.getEntity(u) instanceof RaidDecor d) {
                l.add(d);
            }
        }
        return l;
    }

    /** The hay and the stalls away (after stop 1). */
    static void vrij(ServerLevel sl) {
        for (RaidDecor d : stukken(sl)) {
            if (d.hindernis() && Math.abs(d.getZ() - Z8RaidPlekken.anker().getZ()) < 54) {
                MIJN.remove(d.getUUID());
                STUKKEN.remove(d.getUUID());
                d.discard();
            }
        }
    }

    static void stop(ServerLevel sl) {
        for (UUID u : STUKKEN) {
            Entity e = sl.getEntity(u);
            if (e != null) {
                e.discard();
            }
        }
        STUKKEN.clear();
        MIJN.clear();
    }
}
