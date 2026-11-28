package nl.juiced.guhs.feature.vadsrijk.zone7.wezens.mob;

import net.minecraft.network.chat.Component;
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
import nl.juiced.guhs.feature.vadsrijk.kern.Getallen;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7Vfx;

/**
 * De Dempers: Kanselier Wijsneus' Mika's that keep the Stiltebevel (Ronde 7/11). Ear warmers, a damper on a stick, a grey uniform with a
 * brass "STIL" badge. Around them sound drops away (the client turns sounds near a Demper down, {@code Z7WezensClient}); beaten they
 * flee in a smoke puff. Every special is telegraphed (red = damage, purple = a status), none is a one-shot.
 */
public final class Dempers {
    private Dempers() {
    }

    /** Within this many blocks of a Demper the world goes quiet (client). */
    public static final double DEMP_STRAAL = 7;

    abstract static class Demper extends Z7Wezen {
        protected int pauze = 70, laden = -1;

        Demper(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public Afloop afloop() {
            return Afloop.DEMPER;
        }

        @Override
        public double aggroBereik() {
            return 10;
        }
    }

    // =====================================================================================================================
    // Demper: the plain one. Every ~6 s he lifts his damper: a red cone in front (0.8 s), a soft "PFFF" that makes you dizzy.
    // =====================================================================================================================
    public static class DemperGewoon extends Demper {
        public DemperGewoon(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "demper";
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
        public void tick() {
            super.tick();
            if (level().isClientSide() || geplofd() || !(level() instanceof ServerLevel sl)) {
                return;
            }
            LivingEntity d = getTarget();
            if (laden > 0 && --laden == 0) {
                speel("klap");
                Vec3 v = voor();
                for (Player p : spelersRond(position(), 3.8)) {
                    Vec3 r = p.position().subtract(position()).multiply(1, 0, 1);
                    if (r.lengthSqr() < 0.5 || r.normalize().dot(v) > 0.5) {
                        klap(p, 1.2, Schade.Soort.MELEE, "dempslag");
                        Statussen.geef(p, Status.DUIZELIG, 20, 1, this);
                    }
                }
                sl.playSound(null, blockPosition(), SoundEvents.WOOL_BREAK, SoundSource.HOSTILE, 1.2f, 0.6f);
            } else if (laden <= 0 && geldig(d) && --pauze <= 0 && distanceTo(d) < 4) {
                pauze = 120 + getRandom().nextInt(30);
                laden = 16;
                lookAt(d, 360, 30);
                setYBodyRot(getYRot());
                Z7Vfx.kegel(sl, position(), voor(), 3.8, 70, 16, Z7Vfx.ROOD);
                mopper(sl);
            }
        }
    }

    // =====================================================================================================================
    // Demper-Toeteraar: an upside-down horn that SUCKS sound in. Every ~5 s a purple circle under you (0.9 s): a silence wave that
    // makes your feet sticky (Plakkerig 2 s). He steps back when you come too close.
    // =====================================================================================================================
    public static class Toeteraar extends Demper {
        private Vec3 plek;
        private int stapT;

        public Toeteraar(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "demper_toeteraar";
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
            return 13;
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
                Z7Vfx.golf(sl, plek, 2.4, Z7Vfx.PAARS);
                for (Player p : spelersRond(plek, 2.4)) {
                    klap(p, 1.0, Schade.Soort.AFSTAND, "stiltegolf");
                    Statussen.geef(p, Status.PLAKKERIG, 40, 1, this);
                }
            } else if (laden <= 0 && geldig(d) && --pauze <= 0 && distanceTo(d) < 11) {
                pauze = 100 + getRandom().nextInt(30);
                laden = 18;
                plek = voetVan(d);
                Z7Vfx.cirkel(sl, plek, 2.4, 18, Z7Vfx.PAARS);
                sl.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.HOSTILE, 1f, 0.5f);
            }
            if (geldig(d) && --stapT <= 0 && distanceTo(d) < 3.5 && onGround()) {
                stapT = 70;
                Vec3 weg = position().subtract(d.position()).multiply(1, 0, 1);
                weg = weg.lengthSqr() < 0.01 ? voor().scale(-1) : weg.normalize();
                setDeltaMovement(weg.x * 0.7, 0.35, weg.z * 0.7);
            }
        }
    }

    // =====================================================================================================================
    // Demper-Rookguh: a chimney-sweep Demper. Every ~6 s a soot bomb (red circle 1 s: a hit and 1.5 s of black). Once, below half,
    // he vanishes in his smoke and pops up behind you.
    // =====================================================================================================================
    public static class Rookguh extends Demper {
        private Vec3 plek;
        private boolean verstopt;

        public Rookguh(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "demper_rookguh";
        }

        @Override
        protected double hpBasis() {
            return 28;
        }

        @Override
        protected double klapBasis() {
            return 6.0;
        }

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide() || geplofd() || !(level() instanceof ServerLevel sl)) {
                return;
            }
            LivingEntity d = getTarget();
            if (!verstopt && geldig(d) && vads() < maxVads() * 0.5) {
                verstopt = true;   // poof: behind you
                Z7Vfx.roet(sl, position().add(0, 1, 0), 1.2);
                Vec3 achter = d.position().subtract(d.getLookAngle().multiply(1, 0, 1).normalize().scale(2.2));
                setPos(achter.x, grond(achter), achter.z);
                Z7Vfx.roet(sl, position().add(0, 1, 0), 1.0);
                sl.playSound(null, blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 0.8f, 1.6f);
                Getallen.tekst(sl, getX(), getY() + getBbHeight() + 0.4, getZ(), Component.translatable("vadsrijk.z7wezens.rookguh.achter"), 0.8f);
            }
            if (laden > 0 && --laden == 0) {
                speel("spuug");
                Z7Vfx.roet(sl, plek.add(0, 0.5, 0), 1.6);
                for (Player p : spelersRond(plek, 2.5)) {
                    klap(p, 1.0, Schade.Soort.AFSTAND, "roetbom");
                    p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 30, 0, false, false));
                }
            } else if (laden <= 0 && geldig(d) && --pauze <= 0 && distanceTo(d) < 10) {
                pauze = 120 + getRandom().nextInt(30);
                laden = 20;
                plek = voetVan(d);
                Z7Vfx.cirkel(sl, plek, 2.5, 20, Z7Vfx.ROOD);
                mopper(sl);
            }
        }
    }

    // =====================================================================================================================
    // Demper-Posterplakker: slaps Wijsneus' posters ("STIL IS SNEL") on everything, you included. Every ~7 s a red circle (0.8 s):
    // a poster on your head (a hit and Plakkerig 2.5 s).
    // =====================================================================================================================
    public static class Posterplakker extends Demper {
        private Vec3 plek;

        public Posterplakker(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "demper_posterplakker";
        }

        @Override
        protected double hpBasis() {
            return 32;
        }

        @Override
        protected double klapBasis() {
            return 6.0;
        }

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide() || geplofd() || !(level() instanceof ServerLevel sl)) {
                return;
            }
            LivingEntity d = getTarget();
            if (laden > 0 && --laden == 0) {
                speel("uithaal");
                for (Player p : spelersRond(plek, 1.8)) {
                    klap(p, 1.1, Schade.Soort.MELEE, "poster");
                    Statussen.geef(p, Status.PLAKKERIG, 50, 1, this);
                    Getallen.tekst(sl, p.getX(), p.getY() + 2.3, p.getZ(), Component.translatable("vadsrijk.z7wezens.poster.geplakt"), 0.8f);
                }
                sl.playSound(null, blockPosition(), SoundEvents.SLIME_BLOCK_PLACE, SoundSource.HOSTILE, 1f, 1.2f);
            } else if (laden <= 0 && geldig(d) && --pauze <= 0 && distanceTo(d) < 5) {
                pauze = 140 + getRandom().nextInt(30);
                laden = 16;
                plek = voetVan(d);
                Z7Vfx.cirkel(sl, plek, 1.8, 16, Z7Vfx.ROOD);
                mopper(sl);
            }
        }
    }
}
