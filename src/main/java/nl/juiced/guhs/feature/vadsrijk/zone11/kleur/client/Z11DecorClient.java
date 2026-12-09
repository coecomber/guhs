package nl.juiced.guhs.feature.vadsrijk.zone11.kleur.client;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11DecorBlok;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11DecorBlok.Soort;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11Kleur;

/**
 * Zone 11 kleur, client: the loaded decor anchors (for sounds and particles near them only: the pump creaks and drips grey while grey, blossom
 * spouts once freed; the horn blares now and then; petals drift from the pipe breaks; the fountain splashes) and the gates' door swing
 * (3 s when a gate flag flips, at once when joining).
 */
final class Z11DecorClient {
    private static final Set<Z11DecorBlok.Anker> ANKERS = ConcurrentHashMap.newKeySet();
    private static final RandomSource R = RandomSource.create();
    /** Per gate: how far open (0..1) last tick and now. */
    private static final float[] DEUR = new float[5], DEUR_OUD = new float[5];
    private static boolean deurBegin = true;

    private Z11DecorClient() {
    }

    static void init() {
        Z11DecorBlok.Anker.geladen = ANKERS::add;
        Z11DecorBlok.Anker.weg = ANKERS::remove;
    }

    static void wis() {
        ANKERS.clear();
        sokJaknikker = null;
        deurBegin = true;
    }

    /** The jaknikker that wears Knus's ring-II sock: the loaded one nearest to the main tap (Pompstation Zuid). Worked out once a second. */
    @javax.annotation.Nullable
    private static Z11DecorBlok.Anker sokJaknikker;
    private static int sokKlok;

    @javax.annotation.Nullable
    static Z11DecorBlok.Anker sokJaknikker() {
        return sokJaknikker;
    }

    private static void kiesSok() {
        BlockPos kraan = nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken.plek("zone11_hoofdkraan");
        if (kraan == null) {
            kraan = new BlockPos(6255, 100, -3135);
        }
        Z11DecorBlok.Anker best = null;
        double bd = 120 * 120;
        for (Z11DecorBlok.Anker a : ANKERS) {
            if (a.soort() == Soort.JAKNIKKER) {
                double d = a.getBlockPos().distSqr(kraan);
                if (d < bd) {
                    bd = d;
                    best = a;
                }
            }
        }
        sokJaknikker = best;
    }

    /** How far gate n stands open for this viewer (0..1), smooth between ticks. */
    static float deur(int n, float pt) {
        return Mth.lerp(pt, DEUR_OUD[n], DEUR[n]);
    }

    static void tick() {
        for (int n = 1; n <= 4; n++) {
            DEUR_OUD[n] = DEUR[n];
            float doel = Z11Kleur.Client.poortOpen(n) ? 1 : 0;
            DEUR[n] = deurBegin ? doel : Mth.approach(DEUR[n], doel, 1 / 60f);
            if (deurBegin) {
                DEUR_OUD[n] = doel;
            }
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel l = mc.level;
        if (l == null || mc.player == null || mc.isPaused()) {
            return;
        }
        deurBegin = false;
        if (++sokKlok % 20 == 0) {
            kiesSok();
        }
        Vec3 oog = mc.player.getEyePosition();
        long t = l.getGameTime();
        for (Z11DecorBlok.Anker a : ANKERS) {
            if (a.isRemoved() || a.getLevel() != l) {
                ANKERS.remove(a);
                continue;
            }
            BlockPos p = a.getBlockPos();
            double d2 = oog.distanceToSqr(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5);
            if (d2 > 48 * 48) {
                continue;
            }
            Soort s = a.soort();
            boolean vrij = Z11DecorBlok.vrijVoor(s, a.ring(), Z11Kleur.Client.bits())
                    && (s.muur() || Z11Kleur.Client.vrijOp(a.ring(), p.getX() + 0.5, p.getZ() + 0.5));
            Direction f = a.facing();
            switch (s) {
                case POMP -> pomp(l, p, f, vrij, t, d2);
                case BUIS_BLOESEM -> {
                    if (vrij && R.nextInt(3) == 0) {
                        l.addParticle(ParticleTypes.CHERRY_LEAVES, p.getX() + 0.5 + R.nextGaussian() * 1.2, p.getY() + 1.5 + R.nextDouble(),
                                p.getZ() + 0.5 + R.nextGaussian() * 1.2, 0, 0, 0);
                    }
                }
                case FONTEIN -> {
                    if (vrij && t % 2 == 0) {
                        l.addParticle(ParticleTypes.SPLASH, p.getX() + 0.5 + R.nextGaussian() * 0.6, p.getY() + 0.5, p.getZ() + 0.5 + R.nextGaussian() * 0.6, 0, 0.1, 0);
                    }
                }
                case TOETER -> {
                    if (!vrij && Math.floorMod(t + p.asLong() * 37, 400L) == 0 && d2 < 40 * 40) {
                        for (int i = 0; i < 2; i++) {
                            l.playLocalSound(p.getX() + 0.5, p.getY() + 5, p.getZ() + 0.5, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.AMBIENT, 1.4f,
                                    0.5f + i * 0.06f, false);
                        }
                    }
                }
                case JAKNIKKER -> {
                    if (!vrij && Math.floorMod(t, 57L) == 0) {
                        l.playLocalSound(p.getX() + 0.5, p.getY() + 3, p.getZ() + 0.5, SoundEvents.IRON_DOOR_CLOSE, SoundSource.AMBIENT, 0.25f, 0.55f, false);
                    }
                }
                default -> {
                }
            }
        }
    }

    private static void pomp(ClientLevel l, BlockPos p, Direction f, boolean vrij, long t, double d2) {
        double tx = p.getX() + 0.5 + f.getStepX() * 0.85, tz = p.getZ() + 0.5 + f.getStepZ() * 0.85, ty = p.getY() + 1.5;
        if (!vrij) {
            // the handle creaks on each stroke, grey vads drips from the spout
            if (Math.floorMod(t, 29L) == 0 && d2 < 32 * 32) {
                l.playLocalSound(p.getX() + 0.5, p.getY() + 2, p.getZ() + 0.5, SoundEvents.WOODEN_TRAPDOOR_OPEN, SoundSource.AMBIENT, 0.35f, 0.5f, false);
            }
            if (t % 6 == 0) {
                l.addParticle(new DustParticleOptions(0x8C8A88, 0.9f), tx, ty, tz, 0, -0.05, 0);
            }
            return;
        }
        if (t % 2 == 0) {
            l.addParticle(ParticleTypes.CHERRY_LEAVES, tx + R.nextGaussian() * 0.2, ty + 1.6, tz + R.nextGaussian() * 0.2, 0, 0, 0);
        }
        if (t % 5 == 0) {
            l.addParticle(new DustParticleOptions(0xFF8FC8, 1.1f), tx, ty, tz, f.getStepX() * 0.05, 0.12, f.getStepZ() * 0.05);
        }
    }
}
