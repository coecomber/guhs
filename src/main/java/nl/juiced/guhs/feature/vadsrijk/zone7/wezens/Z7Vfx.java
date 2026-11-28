package nl.juiced.guhs.feature.vadsrijk.zone7.wezens;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx;

/**
 * Zone-7 effects: zone 6's telegraph one-liners ({@link Z6Vfx}: red = damage, pink = safe, purple = mechanic, yellow = stack) plus the
 * Vadswatt palette: copper, brass, verdigris green and the pink vadskracht glow. Steam is only looks (Ronde 6): pink puffs.
 */
public final class Z7Vfx {
    public static final int ROOD = Z6Vfx.ROOD, ROZE = Z6Vfx.ROZE, PAARS = Z6Vfx.PAARS, GEEL = Z6Vfx.GEEL;
    public static final int KOPER = 0xD98A4E, MESSING = 0xE6C060, KOPERGROEN = 0x6AC8A8, VADSROZE = 0xFF6FC8, STOOM = 0xFFD6EE, ROET = 0x4A4048;

    private Z7Vfx() {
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

    public static void donut(ServerLevel sl, Vec3 c, double binnen, double buiten, int ticks, int kleur) {
        Z6Vfx.donut(sl, c, binnen, buiten, ticks, kleur);
    }

    /** A pink steam puff (an automaton set right, a valve, a whistle). */
    public static void stoom(ServerLevel sl, Vec3 v, double r) {
        sl.sendParticles(ParticleTypes.CLOUD, v.x, v.y, v.z, (int) (10 * r), r * 0.4, r * 0.3, r * 0.4, 0.03);
        sl.sendParticles(new DustParticleOptions(VADSROZE, 1.8f), v.x, v.y + 0.2, v.z, (int) (14 * r), r * 0.5, r * 0.4, r * 0.5, 0);
        sl.sendParticles(new DustParticleOptions(STOOM, 2.2f), v.x, v.y + 0.5, v.z, (int) (8 * r), r * 0.4, r * 0.5, r * 0.4, 0);
    }

    /** Loose vadskracht: pink-white sparks (a Vonkwezen, a coil). */
    public static void vonken(ServerLevel sl, Vec3 v, double r) {
        Vfx.deeltjes(sl, Deeltje.VONK, v, (int) (8 + 8 * r), VADSROZE, r * 0.5, 0.08);
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, v.x, v.y, v.z, (int) (6 + 6 * r), r * 0.4, r * 0.4, r * 0.4, 0.1);
    }

    /** Copper sparks (the Kopervonk, the drill). */
    public static void koper(ServerLevel sl, Vec3 v, double r) {
        Vfx.deeltjes(sl, Deeltje.VONK, v, (int) (8 + 6 * r), KOPER, r * 0.5, 0.07);
        sl.sendParticles(new DustParticleOptions(KOPERGROEN, 1.2f), v.x, v.y, v.z, (int) (6 * r), r * 0.4, r * 0.3, r * 0.4, 0);
    }

    /** Grey-black soot (the Rookguh's smoke, the Stoomwals' chimney). */
    public static void roet(ServerLevel sl, Vec3 v, double r) {
        sl.sendParticles(ParticleTypes.LARGE_SMOKE, v.x, v.y, v.z, (int) (10 * r), r * 0.5, r * 0.4, r * 0.5, 0.02);
        sl.sendParticles(new DustParticleOptions(ROET, 1.6f), v.x, v.y, v.z, (int) (10 * r), r * 0.5, r * 0.4, r * 0.5, 0);
    }

    /** A lightning arc between two points (the Vonkenkoningin's coils, the Vonkwezen's boog). */
    public static void boog(ServerLevel sl, Vec3 a, Vec3 b, int ticks) {
        Vfx.straal(sl, a, b, 0.35, VADSROZE, ticks);
        int n = (int) Math.max(4, a.distanceTo(b) * 2);
        for (int i = 0; i <= n; i++) {
            Vec3 p = a.lerp(b, i / (double) n).add((sl.getRandom().nextDouble() - 0.5) * 0.5, (sl.getRandom().nextDouble() - 0.5) * 0.5,
                    (sl.getRandom().nextDouble() - 0.5) * 0.5);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    /** Pink-brass confetti for a boss set right. */
    public static void feest(ServerLevel sl, Vec3 v, double r) {
        Vfx.deeltjes(sl, Deeltje.CONFETTI, v, (int) (20 * r), VADSROZE, r * 0.6, 0.1);
        Vfx.deeltjes(sl, Deeltje.CONFETTI, v, (int) (12 * r), MESSING, r * 0.6, 0.1);
        Vfx.deeltjes(sl, Deeltje.HART, v.add(0, r * 0.4, 0), (int) (3 + 2 * r), 0xFF7AC8, r * 0.4, 0.04);
        stoom(sl, v, r);
    }

    public static void golf(ServerLevel sl, Vec3 v, double r, int kleur) {
        Z6Vfx.golf(sl, v, r, kleur);
    }
}
