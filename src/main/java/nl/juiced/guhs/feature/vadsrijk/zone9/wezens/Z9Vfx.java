package nl.juiced.guhs.feature.vadsrijk.zone9.wezens;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx;

/** Zone-9 effects: zone 6's telegraph one-liners (red = damage, purple = a status) plus paper, ink and colour coming back. */
public final class Z9Vfx {
    public static final int ROOD = Z6Vfx.ROOD, PAARS = Z6Vfx.PAARS;
    public static final int INKT = 0x3A3480, INKTLICHT = 0x7C74D2;
    private static final int[] KLEUREN = {0xE45C8C, 0xF0C254, 0x7EB2E8, 0x78C080, 0xB58CFF};

    private Z9Vfx() {
    }

    public static void cirkel(ServerLevel sl, Vec3 c, double r, int ticks, int kleur) {
        Z6Vfx.cirkel(sl, c, r, ticks, kleur);
    }

    public static void lijn(ServerLevel sl, Vec3 a, Vec3 b, double breed, int ticks, int kleur) {
        Z6Vfx.lijn(sl, a, b, breed, ticks, kleur);
    }

    public static void kegel(ServerLevel sl, Vec3 punt, Vec3 dir, double r, double graden, int ticks, int kleur) {
        Z6Vfx.kegel(sl, punt, dir, r, graden, ticks, kleur);
    }

    public static void golf(ServerLevel sl, Vec3 v, double r, int kleur) {
        Z6Vfx.golf(sl, v, r, kleur);
    }

    /** Pieces of an item flying off (paper). */
    public static void stukken(ServerLevel sl, Vec3 v, Item item, int n, double r) {
        sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, item), v.x, v.y, v.z, n, r * 0.4, r * 0.3, r * 0.4, 0.1);
    }

    public static void inkt(ServerLevel sl, Vec3 v, double r, int n) {
        sl.sendParticles(new DustParticleOptions(INKT, 1.8f), v.x, v.y + 0.2, v.z, n, r * 0.4, 0.15, r * 0.4, 0);
        sl.sendParticles(ParticleTypes.SQUID_INK, v.x, v.y + 0.3, v.z, Math.max(1, n / 5), r * 0.3, 0.1, r * 0.3, 0.02);
    }

    /** A blob of ink flying from a to b (drawn at once as a dotted arc). */
    public static void boog(ServerLevel sl, Vec3 a, Vec3 b, double hoog) {
        for (int i = 0; i <= 12; i++) {
            double f = i / 12.0;
            Vec3 v = a.lerp(b, f).add(0, 4 * hoog * f * (1 - f), 0);
            sl.sendParticles(new DustParticleOptions(INKT, 1.6f), v.x, v.y, v.z, 2, 0.06, 0.06, 0.06, 0);
        }
    }

    /** The colour comes back: a burst of crayon colours and hearts. */
    public static void kleur(ServerLevel sl, Vec3 v, double r) {
        for (int k : KLEUREN) {
            sl.sendParticles(new DustParticleOptions(k, 1.5f), v.x, v.y, v.z, (int) (7 * r), r * 0.4, r * 0.4, r * 0.4, 0);
        }
        sl.sendParticles(ParticleTypes.HEART, v.x, v.y + 0.6, v.z, 2, 0.3, 0.2, 0.3, 0);
    }
}
