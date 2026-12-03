package nl.juiced.guhs.feature.vadsrijk.zone10.wezens;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.Z6Vfx;

/**
 * Zone-10 effects: zone 6's telegraph one-liners (red = damage, purple = a status, orange = heat) plus what De Holle Berg adds: the grey
 * crust that springs off a cheered-up creature, rock dust, lava drops, the soft light of an echo. Particles, never boxes in a model.
 */
public final class Z10Vfx {
    public static final int ROOD = Z6Vfx.ROOD, PAARS = Z6Vfx.PAARS, ORANJE = 0xFF8A2A, ROZE = 0xFF7AC8, LILA = 0xC89CFF, GRIJS = 0x8E8C94;

    private Z10Vfx() {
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

    public static void zuil(ServerLevel sl, Vec3 v, double h, int kleur, int ticks) {
        Z6Vfx.zuil(sl, v, h, kleur, ticks);
    }

    /** Pieces of an item flying off. */
    public static void stukken(ServerLevel sl, Vec3 v, Item item, int n, double r) {
        sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, item), v.x, v.y, v.z, n, r * 0.4, r * 0.3, r * 0.4, 0.1);
    }

    /** Rock dust (a creature in the wall, a roll, a stamp). */
    public static void stof(ServerLevel sl, Vec3 v, double r, int n) {
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), v.x, v.y + 0.2, v.z, n, r * 0.4, 0.2, r * 0.4, 0.05);
        sl.sendParticles(new DustParticleOptions(GRIJS, 1.6f), v.x, v.y + 0.4, v.z, Math.max(1, n / 2), r * 0.4, 0.3, r * 0.4, 0);
    }

    /** The grey crust springs off and the colour comes back: grey shards, pink and lilac sparkles, a little cuddle cloud with a heart. */
    public static void korstEraf(ServerLevel sl, Vec3 v, double r) {
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TUFF.defaultBlockState()), v.x, v.y, v.z, (int) (10 * r), r * 0.4, r * 0.4, r * 0.4, 0.12);
        for (int k : new int[] {ROZE, LILA, 0xFFD27A, 0x8CE8C8}) {
            sl.sendParticles(new DustParticleOptions(k, 1.5f), v.x, v.y, v.z, (int) (6 * r), r * 0.4, r * 0.4, r * 0.4, 0);
        }
        sl.sendParticles(ParticleTypes.CLOUD, v.x, v.y + 0.2, v.z, 6, r * 0.3, 0.2, r * 0.3, 0.01);
        sl.sendParticles(ParticleTypes.HEART, v.x, v.y + 0.6, v.z, 2, 0.3, 0.2, 0.3, 0);
    }

    /** A Mika flees: a puff of smoke. */
    public static void rookpluim(ServerLevel sl, Vec3 v, double w) {
        sl.sendParticles(ParticleTypes.POOF, v.x, v.y + 0.8, v.z, 18, w * 0.3, 0.5, w * 0.3, 0.04);
        sl.sendParticles(ParticleTypes.LARGE_SMOKE, v.x, v.y + 0.6, v.z, 8, w * 0.3, 0.4, w * 0.3, 0.02);
    }

    /** A blob of lava flying from a to b (drawn at once as a dotted arc). */
    public static void boog(ServerLevel sl, Vec3 a, Vec3 b, double hoog, int kleur) {
        for (int i = 0; i <= 12; i++) {
            double f = i / 12.0;
            Vec3 v = a.lerp(b, f).add(0, 4 * hoog * f * (1 - f), 0);
            sl.sendParticles(new DustParticleOptions(kleur, 1.5f), v.x, v.y, v.z, 2, 0.06, 0.06, 0.06, 0);
        }
    }

    /** Lava drops landing (no fire, nothing burns). */
    public static void lava(ServerLevel sl, Vec3 v, double r) {
        sl.sendParticles(ParticleTypes.LAVA, v.x, v.y + 0.2, v.z, (int) (4 + 3 * r), r * 0.3, 0.1, r * 0.3, 0);
        sl.sendParticles(new DustParticleOptions(ORANJE, 1.7f), v.x, v.y + 0.3, v.z, (int) (6 * r), r * 0.4, 0.15, r * 0.4, 0);
    }

    /** The soft light of an after-echo: a pale streak a -> b and a few glints. */
    public static void echo(ServerLevel sl, Vec3 a, Vec3 b) {
        for (int i = 0; i <= 10; i++) {
            Vec3 v = a.lerp(b, i / 10.0);
            sl.sendParticles(new DustParticleOptions(0xD8D0FF, 1.1f), v.x, v.y, v.z, 1, 0.05, 0.05, 0.05, 0);
        }
        sl.sendParticles(ParticleTypes.END_ROD, b.x, b.y, b.z, 6, 0.3, 0.4, 0.3, 0.02);
        sl.sendParticles(ParticleTypes.SWEEP_ATTACK, b.x, b.y, b.z, 1, 0, 0, 0, 0);
    }
}
