package nl.juiced.guhs.feature.vadsrijk.zone8.wezens.mob;

import javax.annotation.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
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
 * The five grumpy animals with a grauwe medaille and the empty Betoverd Harnasje (VERHAAL 13b). Red = damage; every special has a
 * wind-up. Cheered up the medal drops and they are round and happy again.
 */
public final class Dieren {
    private Dieren() {
    }

    /** Held pose: the mole is under the ground. */
    public static final int ONDER = 1;

    /** An animal that takes a run-up: a red strip (1 s), then it charges along it; when it hits nobody it sees stars for a moment. */
    abstract static class Rammer extends Z8Wezen {
        private Vec3 richting = Vec3.ZERO;
        private int draaf;
        private boolean raak;

        Rammer(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        protected double ramLengte() {
            return 8;
        }

        /** One tick of the charge; true = busy (no other special now). */
        protected boolean ram(ServerLevel sl, @Nullable LivingEntity d, double minAf) {
            if (draaf > 0) {
                draaf--;
                setDeltaMovement(richting.x * 0.75, getDeltaMovement().y, richting.z * 0.75);
                for (Player p : spelersRond(position(), 1.5)) {
                    if (!raak) {
                        raak = true;
                        klap(p, 1.35, Schade.Soort.MELEE, "ram");
                        duw(p, 0.9, 0.35);
                    }
                }
                if (horizontalCollision) {
                    draaf = 0;
                }
                if (draaf == 0 && !raak) {
                    Statussen.geef(this, Status.VERDOOFD, 25, 1, this);
                    zeg(sl, "duizel");
                }
                return true;
            }
            if (laden > 0) {
                if (--laden == 0) {
                    speel("ram");
                    raak = false;
                    draaf = (int) (ramLengte() / 0.75);
                    sl.playSound(null, blockPosition(), piepGeluid(), SoundSource.HOSTILE, 1.2f, 0.7f);
                }
                return true;
            }
            if (d != null && --pauze <= 0 && distanceTo(d) > minAf && distanceTo(d) < ramLengte()) {
                pauze = 110 + getRandom().nextInt(40);
                laden = 20;
                draaiNaar(d);
                Vec3 r = d.position().subtract(position()).multiply(1, 0, 1);
                richting = r.lengthSqr() < 0.01 ? voor() : r.normalize();
                Z8Vfx.lijn(sl, position(), position().add(richting.scale(ramLengte())), 1.8, 20, Z8Vfx.ROOD);
                return true;
            }
            return false;
        }
    }

    // =====================================================================================================================
    // Bokkig Bokje: thin, its antlers in a washing line. Takes a run-up every ~6 s.
    // =====================================================================================================================
    public static class Bokje extends Rammer {
        public Bokje(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "bokje";
        }

        @Override
        protected double hpBasis() {
            return 30;
        }

        @Override
        protected double klapBasis() {
            return 6.0;
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.GOAT_AMBIENT;
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            ram(sl, d, 2.5);
        }
    }

    // =====================================================================================================================
    // Nurks Stekelvark: small and prickly. Every ~5 s its quills go up: a red circle round it (0.9 s).
    // =====================================================================================================================
    public static class Stekelvark extends Z8Wezen {
        public Stekelvark(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "stekelvark";
        }

        @Override
        protected double hpBasis() {
            return 32;
        }

        @Override
        protected double klapBasis() {
            return 5.8;
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.FOX_SNIFF;
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (laden > 0 && --laden == 0) {
                speel("speciaal");
                Z8Vfx.golf(sl, position().add(0, 0.3, 0), 3.0, Z8Vfx.ROOD);
                for (Player p : spelersRond(position(), 3.0)) {
                    klap(p, 1.25, Schade.Soort.MELEE, "stekels");
                    duw(p, 0.5, 0.2);
                }
                sl.playSound(null, blockPosition(), SoundEvents.THORNS_HIT, SoundSource.HOSTILE, 1f, 0.9f);
            } else if (laden <= 0 && d != null && --pauze <= 0 && distanceTo(d) < 3) {
                pauze = 95 + getRandom().nextInt(30);
                laden = 18;
                Z8Vfx.cirkel(sl, position(), 3.0, 18, Z8Vfx.ROOD);
            }
        }
    }

    // =====================================================================================================================
    // Knorrig Everzwijn: big and grumbling. Runs you over (strip) or roots up mud (red circle 1 s: slow feet).
    // =====================================================================================================================
    public static class Everzwijn extends Rammer {
        private Vec3 plek = Vec3.ZERO;
        private int modder = 80, gooi = -1;

        public Everzwijn(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "everzwijn";
        }

        @Override
        protected double hpBasis() {
            return 40;
        }

        @Override
        protected double klapBasis() {
            return 6.6;
        }

        @Override
        protected double xpGewicht() {
            return 1.2;
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.HOGLIN_AMBIENT;
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (gooi > 0) {
                if (--gooi == 0) {
                    speel("spuug");
                    Z8Vfx.modder(sl, plek, 2.2);
                    for (Player p : spelersRond(plek, 2.2)) {
                        klap(p, 0.9, Schade.Soort.AFSTAND, "modder");
                        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1, false, true));
                    }
                    sl.playSound(null, plek.x, plek.y, plek.z, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.HOSTILE, 1.5f, 0.6f);
                }
                return;
            }
            if (ram(sl, d, 3)) {
                return;
            }
            if (d != null && --modder <= 0 && distanceTo(d) < 9 && hasLineOfSight(d)) {
                modder = 120 + getRandom().nextInt(40);
                gooi = 20;
                plek = voetVan(d);
                draaiNaar(d);
                Z8Vfx.cirkel(sl, plek, 2.2, 20, Z8Vfx.ROOD);
            }
        }
    }

    // =====================================================================================================================
    // Boze Meeuw: steals sandwiches. Every ~4 s a dive (red circle 0.9 s); once, below half, it screams and its friends join in.
    // =====================================================================================================================
    public static class Meeuw extends Z8Wezen {
        private Vec3 plek = Vec3.ZERO;
        private boolean gekrijst;

        public Meeuw(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "meeuw";
        }

        @Override
        protected double hpBasis() {
            return 25;
        }

        @Override
        protected double klapBasis() {
            return 5.6;
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.PARROT_HURT;
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (laden > 0) {
                if (--laden == 0) {
                    for (Player p : spelersRond(plek, 1.8)) {
                        klap(p, 1.2, Schade.Soort.MELEE, "duik");
                    }
                    sl.sendParticles(ParticleTypes.CLOUD, plek.x, plek.y + 0.3, plek.z, 6, 0.4, 0.1, 0.4, 0.02);
                    sl.playSound(null, plek.x, plek.y, plek.z, SoundEvents.PARROT_FLY, SoundSource.HOSTILE, 1.4f, 0.7f);
                } else if (laden == 10 && onGround()) {
                    speel("stuiter");
                    setDeltaMovement(plek.subtract(position()).multiply(1, 0, 1).scale(0.12).add(0, 0.5, 0));
                }
            } else if (d != null && --pauze <= 0 && distanceTo(d) < 8) {
                pauze = 80 + getRandom().nextInt(30);
                laden = 18;
                plek = voetVan(d);
                draaiNaar(d);
                Z8Vfx.cirkel(sl, plek, 1.8, 18, Z8Vfx.ROOD);
            }
            if (!gekrijst && d != null && vads() < maxVads() * 0.5) {
                gekrijst = true;
                speel("puf");
                zeg(sl, "kraa");
                sl.playSound(null, blockPosition(), SoundEvents.PARROT_IMITATE_PHANTOM, SoundSource.HOSTILE, 1.2f, 1.4f);
                for (Meeuw m : sl.getEntitiesOfClass(Meeuw.class, getBoundingBox().inflate(14), m -> m != this && !m.geplofd() && m.getTarget() == null)) {
                    m.setTarget(d);
                }
            }
        }
    }

    // =====================================================================================================================
    // Mokkende Mol: comes up where nobody is. Every ~7 s he goes under (moving earth) and comes up below you: red circle (1 s).
    // =====================================================================================================================
    public static class Mol extends Z8Wezen {
        private Vec3 plek = Vec3.ZERO;

        public Mol(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "mol";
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
        protected SoundEvent piepGeluid() {
            return SoundEvents.ROOTED_DIRT_BREAK;
        }

        @Nullable
        @Override
        protected String houdingAnim(int houding) {
            return houding == ONDER ? "onder" : null;
        }

        public boolean onder() {
            return houding() == ONDER;
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (laden > 0) {
                laden--;
                if (laden > 20 && d != null) {   // digging towards you
                    Vec3 r = d.position().subtract(position()).multiply(1, 0, 1);
                    if (r.lengthSqr() > 1) {
                        r = r.normalize();
                        setDeltaMovement(r.x * 0.3, getDeltaMovement().y, r.z * 0.3);
                    }
                } else if (laden == 20) {
                    plek = d == null ? position() : voetVan(d);
                    Z8Vfx.cirkel(sl, plek, 2.0, 20, Z8Vfx.ROOD);
                }
                if (laden % 4 == 0) {
                    Z8Vfx.aarde(sl, position(), 0.2);
                }
                if (laden == 0) {
                    if (distanceToSqr(plek) < 64 && Math.abs(plek.y - getY()) < 3) {
                        setPos(plek.x, plek.y, plek.z);
                    }
                    boven(sl);
                    for (Player p : spelersRond(position(), 2.0)) {
                        klap(p, 1.25, Schade.Soort.MELEE, "molshoop");
                        p.push(0, 0.5, 0);
                        p.hurtMarked = true;
                    }
                }
            } else if (onder()) {
                boven(sl);
            } else if (d != null && --pauze <= 0 && distanceTo(d) < 9 && onGround()) {
                pauze = 130 + getRandom().nextInt(40);
                laden = 46;
                zetHouding(ONDER);
                getNavigation().stop();
                Z8Vfx.aarde(sl, position(), 1);
                sl.playSound(null, blockPosition(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.2f, 0.7f);
            }
        }

        private void boven(ServerLevel sl) {
            zetHouding(0);
            speel("speciaal");
            Z8Vfx.aarde(sl, position(), 1.4);
            sl.playSound(null, blockPosition(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.4f, 1f);
        }

        @Override
        public void aanval(LivingEntity doel) {
            if (!onder()) {
                super.aanval(doel);
            }
        }
    }

    // =====================================================================================================================
    // Betoverd Harnasje: hollow and polite. A sweep (red cone 0.9 s); now and then it bows ("Na u") and does nothing for a while.
    // =====================================================================================================================
    public static class Harnasje extends Z8Wezen {
        private int buig;

        public Harnasje(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "harnasje";
        }

        @Override
        public Afloop afloop() {
            return Afloop.HARNAS;
        }

        @Override
        protected double hpBasis() {
            return 38;
        }

        @Override
        protected double klapBasis() {
            return 6.6;
        }

        @Override
        protected double xpGewicht() {
            return 1.2;
        }

        /** Bowing: it does not hit. */
        public boolean buigt() {
            return buig > 0;
        }

        @Override
        public void aanval(LivingEntity doel) {
            if (!buigt()) {
                super.aanval(doel);
            }
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (buig > 0) {
                buig--;
                getNavigation().stop();
                return;
            }
            if (laden > 0 && --laden == 0) {
                speel("uithaal");
                for (Player p : inKegel(4.0, 0.3)) {
                    klap(p, 1.3, Schade.Soort.MELEE, "zwaai");
                    duw(p, 0.5, 0.2);
                }
                sl.playSound(null, blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1f, 0.8f);
            } else if (laden <= 0 && d != null && --pauze <= 0 && distanceTo(d) < 4) {
                pauze = 90 + getRandom().nextInt(30);
                draaiNaar(d);
                if (getRandom().nextInt(4) == 0) {
                    buig(sl);
                } else {
                    laden = 18;
                    Z8Vfx.kegel(sl, position(), voor(), 4.0, 110, 18, Z8Vfx.ROOD);
                }
            }
        }

        /** "Na u." */
        public void buig(ServerLevel sl) {
            buig = 30;
            speel("speciaal");
            zeg(sl, "na_u");
        }
    }
}
