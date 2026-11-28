package nl.juiced.guhs.feature.vadsrijk.zone7.wezens.mob;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7Vfx;

/**
 * De Vonkwezens: loose vadskracht around the broken masts and the proefveld (Ronde 7), the Kopervonk deep in the copper mine. Little
 * round sparks with a guh face, pink-white (copper-green for the Kopervonk). Beaten they burst into harmless pink sparks.
 */
public final class Vonken {
    private Vonken() {
    }

    abstract static class Vonk extends Z7Wezen {
        protected int pauze = 60, laden = -1;

        Vonk(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public Afloop afloop() {
            return Afloop.VONK;
        }
    }

    // =====================================================================================================================
    // Vonkje: a tiny spark, in little swarms of three. It zips around you and zaps when it touches you (every 1.5 s).
    // =====================================================================================================================
    public static class Vonkje extends Vonk {
        private int zap = 30;

        public Vonkje(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "vonkje";
        }

        @Override
        protected double hpBasis() {
            return 12;
        }

        @Override
        protected double klapBasis() {
            return 3.8;
        }

        @Override
        protected double xpGewicht() {
            return 0.45;
        }

        @Override
        public boolean vliegt() {
            return true;
        }

        @Override
        protected double vliegSnelheid() {
            return 0.22;
        }

        @Override
        public double aggroBereik() {
            return 9;
        }

        @Nullable
        @Override
        protected Vec3 stuur(ServerLevel sl, @Nullable LivingEntity doel) {
            if (doel == null) {
                return null;
            }
            double a = tickCount * 0.12 + getId();
            return doel.position().add(Math.cos(a) * 1.2, 1.1 + Math.sin(a * 2) * 0.4, Math.sin(a) * 1.2);
        }

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide() || geplofd() || !(level() instanceof ServerLevel sl)) {
                return;
            }
            LivingEntity d = getTarget();
            if (geldig(d) && --zap <= 0 && distanceTo(d) < 1.9) {
                zap = 30;
                speel("aanval");
                klap(d, 1.0, Schade.Soort.MELEE, "vonkje");
                Z7Vfx.vonken(sl, d.position().add(0, 1, 0), 0.4);
                sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 0.7f, 2f);
            }
        }
    }

    // =====================================================================================================================
    // Vonkwezen: a floating ball of lightning. Every ~5 s it aims: a red strip from it to you (0.8 s), then a lightning arc along it.
    // =====================================================================================================================
    public static class Vonkwezen extends Vonk {
        private Vec3 van, naar;

        public Vonkwezen(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "vonkwezen";
        }

        @Override
        protected double hpBasis() {
            return 30;
        }

        @Override
        protected double klapBasis() {
            return 6.4;
        }

        @Override
        public boolean vliegt() {
            return true;
        }

        @Override
        protected double vliegHoogte() {
            return 2.6;
        }

        @Override
        public double aggroBereik() {
            return 12;
        }

        @Nullable
        @Override
        protected Vec3 stuur(ServerLevel sl, @Nullable LivingEntity doel) {
            if (doel == null) {
                return null;
            }
            Vec3 r = position().subtract(doel.position()).multiply(1, 0, 1);
            double a = Math.atan2(r.z, r.x) + 0.03;
            return doel.position().add(Math.cos(a) * 5, 2.4, Math.sin(a) * 5);   // keeps ~5 blocks away
        }

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide() || geplofd() || !(level() instanceof ServerLevel sl)) {
                return;
            }
            LivingEntity d = getTarget();
            if (laden > 0 && --laden == 0) {
                speel("speciaal");
                Z7Vfx.boog(sl, van.add(0, 0.4, 0), naar.add(0, 1, 0), 8);
                for (Player p : inStrook(van, naar, 1.6)) {
                    klap(p, 1.3, Schade.Soort.AFSTAND, "bliksemboog");
                }
                sl.playSound(null, blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.HOSTILE, 0.35f, 1.8f);
            } else if (laden <= 0 && geldig(d) && --pauze <= 0 && distanceTo(d) < 10) {
                pauze = 100 + getRandom().nextInt(30);
                laden = 16;
                van = new Vec3(getX(), grond(position()), getZ());
                Vec3 r = d.position().subtract(van).multiply(1, 0, 1);
                naar = r.lengthSqr() < 0.01 ? van : van.add(r.normalize().scale(r.length() + 2));
                naar = new Vec3(naar.x, grond(naar), naar.z);
                Z7Vfx.lijn(sl, van, naar, 1.6, 16, Z7Vfx.ROOD);
            }
        }
    }

    // =====================================================================================================================
    // Spoelvonk: a spark that wound itself into a little copper coil and hops about. Every ~6 s it charges: a red RING round it
    // (2..6 blocks, 1 s): hug it or run far.
    // =====================================================================================================================
    public static class Spoelvonk extends Vonk {
        public Spoelvonk(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "spoelvonk";
        }

        @Override
        protected double hpBasis() {
            return 34;
        }

        @Override
        protected double klapBasis() {
            return 6.4;
        }

        @Override
        protected String loopAnim() {
            return "hop";
        }

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide() || geplofd() || !(level() instanceof ServerLevel sl)) {
                return;
            }
            LivingEntity d = getTarget();
            if (laden > 0 && --laden == 0) {
                speel("speciaal");
                Z7Vfx.golf(sl, position(), 6, Z7Vfx.VADSROZE);
                Z7Vfx.vonken(sl, position().add(0, 0.8, 0), 1.2);
                for (Player p : spelersRond(position(), 6)) {
                    double a = p.position().distanceTo(new Vec3(getX(), p.getY(), getZ()));
                    if (a >= 2) {
                        klap(p, 1.25, Schade.Soort.AFSTAND, "spoelring");
                    }
                }
                sl.playSound(null, blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1f, 1.8f);
            } else if (laden <= 0 && geldig(d) && --pauze <= 0 && distanceTo(d) < 7) {
                pauze = 120 + getRandom().nextInt(30);
                laden = 20;
                Z7Vfx.donut(sl, position(), 2, 6, 20, Z7Vfx.ROOD);
                sl.playSound(null, blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 0.8f, 1.6f);
            }
        }
    }

    // =====================================================================================================================
    // Kopervonk: a spark grown green on the copper veins of the Kopermijn. It crawls along the floor and spits copper splinters:
    // three small red circles round you (0.9 s).
    // =====================================================================================================================
    public static class Kopervonk extends Vonk {
        private final List<Vec3> plekken = new ArrayList<>();

        public Kopervonk(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "kopervonk";
        }

        @Override
        protected double hpBasis() {
            return 32;
        }

        @Override
        protected double klapBasis() {
            return 6.6;
        }

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide() || geplofd() || !(level() instanceof ServerLevel sl)) {
                return;
            }
            LivingEntity d = getTarget();
            if (laden > 0 && --laden == 0) {
                speel("spuug");
                for (Vec3 v : plekken) {
                    Z7Vfx.koper(sl, v.add(0, 0.3, 0), 0.8);
                    for (Player p : spelersRond(v, 1.5)) {
                        klap(p, 0.9, Schade.Soort.AFSTAND, "kopersplinter");
                        Statussen.geef(p, Status.GESPOREN, 40, Math.max(1, mobLevel() * 0.4), this);
                    }
                }
                sl.playSound(null, blockPosition(), SoundEvents.COPPER_BREAK, SoundSource.HOSTILE, 1f, 1.4f);
            } else if (laden <= 0 && geldig(d) && --pauze <= 0 && distanceTo(d) < 9) {
                pauze = 110 + getRandom().nextInt(30);
                laden = 18;
                plekken.clear();
                Vec3 c = voetVan(d);
                plekken.add(c);
                for (int i = 0; i < 2; i++) {
                    double a = getRandom().nextDouble() * Math.PI * 2;
                    Vec3 v = c.add(Math.cos(a) * 2.6, 0, Math.sin(a) * 2.6);
                    plekken.add(new Vec3(v.x, grond(v), v.z));
                }
                for (Vec3 v : plekken) {
                    Z7Vfx.cirkel(sl, v, 1.5, 18, Z7Vfx.ROOD);
                }
            }
        }
    }
}
