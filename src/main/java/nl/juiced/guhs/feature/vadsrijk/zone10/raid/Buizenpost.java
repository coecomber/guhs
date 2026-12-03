package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Zone 10 raid, stop 3, the ride (SPELEN10 5.3, "post voor de Keizer"): Klerk Kwark flees with the letter into the tube post; everybody jumps
 * after him. Step into the big tube's mouth: a capsule ({@link Buiskoker}) takes you up through the Pers to De Postkamer (Kwark's fight there is
 * {@link Kwark}'s). "Kijk waar je heen wilt, niet waar je bent." After stop 3 the drop tube in De Postkamer takes you down to the last hall.
 */
final class Buizenpost extends RaidStuk {
    static final double MOND_R = 1.8;
    /** Postage stamps per player (indexes into Buizen.ZEGELS) this attempt. */
    final Map<UUID, Set<Integer>> zegels = new HashMap<>();
    private boolean gevlucht;
    /** Gametests. */
    int ritten, afgekeurd, aangekomen;

    Buizenpost() {
        super(3);
    }

    @Override
    protected void zetKlaar(ServerLevel sl) {
        zegels.clear();
        gevlucht = false;
    }

    @Override
    protected void start(ServerLevel sl) {
        if (!gevlucht) {
            gevlucht = true;
            zeg(sl, "kwark", "vadsrijk.zone10raid.buis.vlucht");
        }
    }

    static Vec3 mond() {
        return Z10RaidPlekken.punt(Z10RaidPlekken.MOND);
    }

    static Vec3 valbuis() {
        return Z10RaidPlekken.punt(Z10RaidPlekken.VALBUIS);
    }

    static boolean bij(ServerPlayer p, Vec3 v) {
        double dx = p.getX() - v.x, dz = p.getZ() - v.z;
        return dx * dx + dz * dz <= MOND_R * MOND_R && Math.abs(p.getY() - v.y) < 2;
    }

    @Override
    protected void speel(ServerLevel sl, List<ServerPlayer> l) {
        for (ServerPlayer p : l) {
            if (!p.isPassenger() && bij(p, mond())) {
                rij(sl, p, Buizen.START);
            }
        }
        if (t % 10 == 0) {   // the postage stamps glint in the tubes
            for (Buizen.Plek z : Buizen.ZEGELS) {
                Buizen.Seg s = Buizen.seg(z.seg());
                if (s != null) {
                    Vec3 v = Buizen.wereld(s.op(z.s()));
                    sl.sendParticles(ParticleTypes.WAX_ON, v.x, v.y, v.z, 2, 0.2, 0.2, 0.2, 0);
                }
            }
        }
    }

    @Nullable
    Buiskoker rij(ServerLevel sl, ServerPlayer p, String seg) {
        Buiskoker k = Buiskoker.stap(sl, p, seg);
        if (k != null) {
            ritten++;
            Z10RaidBaas.meld(p, Buizen.VAL.equals(seg) ? "vadsrijk.zone10raid.buis.val" : "vadsrijk.zone10raid.buis.fwoep", ChatFormatting.AQUA);
        }
        return k;
    }

    void zegel(ServerPlayer p, int i) {
        zegels.computeIfAbsent(p.getUUID(), u -> new HashSet<>()).add(i);
    }

    int zegels(ServerPlayer p) {
        return zegels.getOrDefault(p.getUUID(), Set.of()).size();
    }

    /** A capsule reached a way out: De Postkamer (stop 3) or the last hall (the drop tube). */
    void aangekomen(ServerLevel sl, ServerPlayer p, String seg, @Nullable Vec3 uit, Buiskoker k) {
        aangekomen++;
        Vec3 v = uit != null ? uit : Vec3.atBottomCenterOf(Z10Raid.groep() == null ? Z10RaidPlekken.landing(3) : Z10RaidPlekken.landing(Z10Raid.groep().halte));
        Z10Raid.naar(p, v, -90);
        if (Buizen.VAL.equals(seg)) {
            return;
        }
        int n = zegels(p), max = Math.max(1, Buizen.ZEGELS.size() / 2);
        Z10RaidBaas.meld(p, n >= max ? "vadsrijk.zone10raid.buis.ster" : "vadsrijk.zone10raid.buis.aan", ChatFormatting.GOLD, n);
    }

    @Override
    List<Object[]> hud() {
        return List.of();
    }
}
