package nl.juiced.guhs.feature.vadsrijk.zone8.wezens.mob;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.zone8.wezens.Z8Vfx;

/**
 * The four servants of the Das (VERHAAL 13b; hq02c and hq04). Red = damage, every special has a wind-up, none is a one-shot. Beaten
 * they sigh, lose their armour and run ({@link Z8Wezen.Afloop#KNECHT}).
 */
public final class Knechten {
    private Knechten() {
    }

    public abstract static class Knecht extends Z8Wezen {
        Knecht(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public Afloop afloop() {
            return Afloop.KNECHT;
        }

        @Override
        public double aggroBereik() {
            return 11;
        }
    }

    // =====================================================================================================================
    // Piekenier: his helmet sinks over his eyes. Every ~5 s a long thrust: a red strip NEXT to you (0.9 s). Stand still and it misses.
    // =====================================================================================================================
    public static class Piekenier extends Knecht {
        private Vec3 van = Vec3.ZERO, tot = Vec3.ZERO;
        /** Thrusts that hit somebody / missed everybody (tests). */
        public int geprikt, gemist;

        public Piekenier(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "piekenier";
        }

        @Override
        protected double hpBasis() {
            return 30;
        }

        @Override
        protected double klapBasis() {
            return 6.2;
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (laden > 0 && --laden == 0) {
                prik(sl);
            } else if (laden <= 0 && d != null && --pauze <= 0 && distanceTo(d) < 6) {
                pauze = 100 + getRandom().nextInt(30);
                mik(sl, d);
            }
        }

        /** The wind-up: a strip that always lies just beside the target. */
        public void mik(ServerLevel sl, LivingEntity d) {
            laden = 18;
            draaiNaar(d);
            Vec3 r = d.position().subtract(position()).multiply(1, 0, 1);
            r = r.lengthSqr() < 0.01 ? voor() : r.normalize();
            Vec3 opzij = new Vec3(-r.z, 0, r.x).scale(getRandom().nextBoolean() ? 1.5 : -1.5);
            van = position().add(opzij.scale(0.7));
            tot = van.add(r.scale(6)).add(opzij.scale(0.3));
            Z8Vfx.lijn(sl, van, tot, 1.1, 18, Z8Vfx.ROOD);
        }

        private void prik(ServerLevel sl) {
            speel("uithaal");
            List<Player> raak = inStrook(van, tot, 1.1);
            for (Player p : raak) {
                klap(p, 1.3, Schade.Soort.MELEE, "piek");
                duw(p, 0.5, 0.2);
            }
            if (raak.isEmpty()) {
                gemist++;
                zeg(sl, "mis");
            } else {
                geprikt++;
            }
            sl.playSound(null, blockPosition(), SoundEvents.TRIDENT_THROW.value(), SoundSource.HOSTILE, 0.9f, 0.8f);
        }
    }

    // =====================================================================================================================
    // Schilddrager: crawls behind a far too big shield. A hit from the front does a third (Z8WezensRegistry's damage hook); every
    // ~6 s a bash (red cone 0.9 s) that pushes you away.
    // =====================================================================================================================
    public static class Schilddrager extends Knecht {
        /** The share of a frontal hit that comes through. */
        public static final double SCHILD = 0.35;
        private long laatstGezegd;

        public Schilddrager(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "schilddrager";
        }

        @Override
        protected double hpBasis() {
            return 34;
        }

        @Override
        protected double klapBasis() {
            return 5.6;
        }

        /** Does a hit from this attacker land on the shield (he stands in front, and the bearer is not stunned)? */
        public boolean achterSchild(LivingEntity bron) {
            if (geplofd() || Statussen.heeft(this, Status.VERDOOFD)) {
                return false;
            }
            Vec3 w = bron.position().subtract(position()).multiply(1, 0, 1);
            double a = Math.toRadians(yBodyRot);
            return w.lengthSqr() > 0.04 && w.normalize().dot(new Vec3(-Math.sin(a), 0, Math.cos(a))) > 0.35;
        }

        public void geblokt(ServerLevel sl) {
            if (sl.getGameTime() - laatstGezegd > 30) {
                laatstGezegd = sl.getGameTime();
                zeg(sl, "schild");
                sl.playSound(null, blockPosition(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.HOSTILE, 0.8f, 1.1f);
            }
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (laden > 0 && --laden == 0) {
                speel("ram");
                for (Player p : inKegel(3.6, 0.45)) {
                    klap(p, 1.1, Schade.Soort.MELEE, "schildstoot");
                    duw(p, 1.0, 0.3);
                }
                sl.playSound(null, blockPosition(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.HOSTILE, 1.2f, 0.6f);
            } else if (laden <= 0 && d != null && --pauze <= 0 && distanceTo(d) < 3.6) {
                pauze = 110 + getRandom().nextInt(30);
                laden = 18;
                draaiNaar(d);
                Z8Vfx.kegel(sl, position(), voor(), 3.6, 80, 18, Z8Vfx.ROOD);
            }
        }
    }

    // =====================================================================================================================
    // Plopboogschutter: his helmet is on backwards. Keeps his distance; every ~4 s a plunger (red circle 1 s): sticky feet.
    // =====================================================================================================================
    public static class Plopschutter extends Knecht {
        private Vec3 plek = Vec3.ZERO;
        private int stap;

        public Plopschutter(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "plopschutter";
        }

        @Override
        protected double hpBasis() {
            return 26;
        }

        @Override
        protected double klapBasis() {
            return 5.6;
        }

        @Override
        public double aggroBereik() {
            return 14;
        }

        @Override
        protected void doelen() {
            this.goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.FloatGoal(this));
            rustDoelen();
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (laden > 0 && --laden == 0) {
                speel("spuug");
                Z8Vfx.golf(sl, plek, 1.9, Z8Vfx.ROOD);
                for (Player p : spelersRond(plek, 1.9)) {
                    klap(p, 1.15, Schade.Soort.AFSTAND, "plop");
                    Statussen.geef(p, Status.PLAKKERIG, 30, 1, this);
                }
                zeg(sl, "plop");
                sl.playSound(null, plek.x, plek.y, plek.z, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.HOSTILE, 2f, 0.6f);
                sl.playSound(null, blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 0.8f, 1.4f);
            }
            if (d == null || Statussen.heeft(this, Status.VERDOOFD)) {
                return;
            }
            double af = distanceTo(d);
            if (laden <= 0 && --pauze <= 0 && af < 14 && hasLineOfSight(d)) {
                pauze = 64 + getRandom().nextInt(24);
                laden = 20;
                plek = voetVan(d);
                draaiNaar(d);
                Z8Vfx.cirkel(sl, plek, 1.9, 20, Z8Vfx.ROOD);
                sl.playSound(null, blockPosition(), SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), SoundSource.HOSTILE, 1f, 1f);
            }
            if (--stap <= 0 && laden <= 0) {
                stap = 12;
                getLookControl().setLookAt(d);
                if (af > 10) {
                    getNavigation().moveTo(d, 1.0);
                } else if (af < 5.5) {
                    Vec3 weg = position().subtract(d.position()).multiply(1, 0, 1);
                    weg = weg.lengthSqr() < 0.01 ? voor() : weg.normalize();
                    getNavigation().moveTo(getX() + weg.x * 5, getY(), getZ() + weg.z * 5, 1.05);
                } else {
                    getNavigation().stop();
                }
            }
        }
    }

    // =====================================================================================================================
    // Trommelaar: as long as he drums (in a fight) the other knechten within 12 blocks walk faster. Every ~7 s a hard roll: a red
    // circle round himself (1 s).
    // =====================================================================================================================
    public static class Trommelaar extends Knecht {
        public static final double BEREIK = 12;
        private int maat;
        /** Beats that sped somebody up (tests). */
        public int versneld;

        public Trommelaar(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "trommelaar";
        }

        @Override
        protected double hpBasis() {
            return 32;
        }

        @Override
        protected double klapBasis() {
            return 5.4;
        }

        @Override
        protected double xpGewicht() {
            return 1.15;
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (laden > 0 && --laden == 0) {
                for (Player p : spelersRond(position(), 3.4)) {
                    klap(p, 1.2, Schade.Soort.MELEE, "roffel");
                    duw(p, 0.6, 0.3);
                }
                Z8Vfx.golf(sl, position().add(0, 0.2, 0), 3.4, Z8Vfx.ROOD);
                sl.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.HOSTILE, 1.6f, 0.5f);
            }
            if (d == null || Statussen.heeft(this, Status.VERDOOFD)) {
                return;
            }
            if (laden <= 0 && --pauze <= 0 && distanceTo(d) < 3.4) {
                pauze = 130 + getRandom().nextInt(30);
                laden = 20;
                speel("speciaal");
                Z8Vfx.cirkel(sl, position(), 3.4, 20, Z8Vfx.ROOD);
            }
            if (--maat <= 0) {
                maat = 20;
                trommel(sl);
            }
        }

        /** One beat: the knechten around him get quick feet for a moment (it wears off by itself when he is gone). */
        public void trommel(ServerLevel sl) {
            for (Knecht k : sl.getEntitiesOfClass(Knecht.class, getBoundingBox().inflate(BEREIK), k -> k != this && !k.geplofd())) {
                k.addEffect(new MobEffectInstance(MobEffects.SPEED, 50, 1, false, false));
                sl.sendParticles(ParticleTypes.NOTE, k.getX(), k.getY() + k.getBbHeight() + 0.3, k.getZ(), 1, 0.2, 0.1, 0.2, 0);
                versneld++;
            }
            Z8Vfx.noten(sl, position().add(0, getBbHeight(), 0), 2);
            sl.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_SNARE.value(), SoundSource.HOSTILE, 0.7f, 0.9f);
        }
    }
}
