package nl.juiced.guhs.feature.vadsrijk.zone8.wezens;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx;

/** Zone-8 effects: zone 6's telegraph one-liners (red = damage, purple = a status) plus mud, tin, notes and the lilac enchantment. */
public final class Z8Vfx {
    public static final int ROOD = Z6Vfx.ROOD, ROZE = Z6Vfx.ROZE, PAARS = Z6Vfx.PAARS, GEEL = Z6Vfx.GEEL;
    public static final int LILA = 0xB58CFF, GOUD = 0xE8BE54, GRAUW = 0x9696A0;

    private Z8Vfx() {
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

    /** Clods of earth flying up. */
    public static void aarde(ServerLevel sl, Vec3 v, double r) {
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COARSE_DIRT.defaultBlockState()), v.x, v.y + 0.2, v.z, (int) (14 + 14 * r), r * 0.5,
                0.2, r * 0.5, 0.12);
    }

    public static void modder(ServerLevel sl, Vec3 v, double r) {
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState()), v.x, v.y + 0.3, v.z, (int) (16 + 14 * r), r * 0.5, 0.25,
                r * 0.5, 0.1);
    }

    /** Pieces of an item flying off (a medal, plates of tin). */
    public static void stukken(ServerLevel sl, Vec3 v, Item item, int n, double r) {
        sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, item), v.x, v.y, v.z, n, r * 0.4, r * 0.4, r * 0.4, 0.12);
    }

    public static void noten(ServerLevel sl, Vec3 v, int n) {
        for (int i = 0; i < n; i++) {
            sl.sendParticles(ParticleTypes.NOTE, v.x + (sl.getRandom().nextDouble() - 0.5) * 1.2, v.y + sl.getRandom().nextDouble() * 0.5,
                    v.z + (sl.getRandom().nextDouble() - 0.5) * 1.2, 0, sl.getRandom().nextInt(24) / 24.0, 0, 0, 1);
        }
    }

    /** The enchantment lets go: a lilac swirl and hearts. */
    public static void betovering(ServerLevel sl, Vec3 v, double r) {
        sl.sendParticles(new DustParticleOptions(LILA, 1.6f), v.x, v.y, v.z, (int) (20 * r), r * 0.4, r * 0.6, r * 0.4, 0);
        sl.sendParticles(ParticleTypes.ENCHANT, v.x, v.y + 0.5, v.z, 30, r * 0.4, r * 0.5, r * 0.4, 0.6);
        Vfx.deeltjes(sl, Deeltje.HART, v.add(0, r * 0.5, 0), 4, 0xFF7AC8, r * 0.4, 0.04);
    }

    public static void golf(ServerLevel sl, Vec3 v, double r, int kleur) {
        Z6Vfx.golf(sl, v, r, kleur);
    }
}
