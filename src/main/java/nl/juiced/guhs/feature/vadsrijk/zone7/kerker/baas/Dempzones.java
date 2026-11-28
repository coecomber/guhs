package nl.juiced.guhs.feature.vadsrijk.zone7.kerker.baas;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone7.kerker.Z7KerkerRegistry;

/**
 * The Dempers' "sst" zones (Opperdemper Sus, De Grote Demper): a soft grey circle is laid (a warning of {@code waarschuw} ticks,
 * the circle only, no sound), then it muffles for {@code duur} ticks. Who stands in it is GEDEMPT ({@code guhs:vr_z7_gedempt}: on
 * the client every sound falls away and the boss bar, the action bar hints and the effect icons go; see
 * {@code client.Z7KerkerClient}) and loses {@code fractie} of their max Vads every second.
 */
public final class Dempzones {
    record Zone(Vec3 c, double r, long aan, long uit) {
    }

    private final List<Zone> zones = new ArrayList<>();

    public void leg(ServerLevel sl, Vec3 c, double r, int waarschuw, int duur) {
        long nu = sl.getGameTime();
        zones.add(new Zone(c, r, nu + waarschuw, nu + waarschuw + duur));
        Z6Vfx.cirkel(sl, c, r, waarschuw + duur, Z6Vfx.GRIJS);
    }

    public int aantal() {
        return zones.size();
    }

    public void wis() {
        zones.clear();
    }

    public boolean in(ServerPlayer p, long nu) {
        for (Zone z : zones) {
            if (nu >= z.aan() && nu < z.uit() && Math.abs(p.getY() - z.c().y) < 3 && p.position().distanceToSqr(z.c().x, p.getY(), z.c().z) <= z.r() * z.r()) {
                return true;
            }
        }
        return false;
    }

    /** Every tick from the boss's fight: the muffle + the gnawing silence (every 20 ticks). */
    public void tick(ServerLevel sl, Z7Baas b, double fractie) {
        long nu = sl.getGameTime();
        zones.removeIf(z -> nu >= z.uit());
        if (zones.isEmpty()) {
            return;
        }
        if (nu % 8 == 0) {
            for (Zone z : zones) {
                if (nu >= z.aan()) {
                    sl.sendParticles(new DustParticleOptions(0x8A8894, 1.8f), z.c().x, z.c().y + 0.3, z.c().z, (int) (z.r() * 4), z.r() * 0.6, 0.15,
                            z.r() * 0.6, 0);
                    sl.sendParticles(ParticleTypes.WHITE_ASH, z.c().x, z.c().y + 1, z.c().z, 6, z.r() * 0.5, 0.6, z.r() * 0.5, 0);
                }
            }
        }
        for (ServerPlayer p : b.strijders()) {
            if (in(p, nu)) {
                p.addEffect(new MobEffectInstance(Z7KerkerRegistry.GEDEMPT, 30, 0, false, false, true));
                if (nu % 20 == 0) {
                    b.mech(p, fractie, "dempzone");
                }
            }
        }
    }
}
