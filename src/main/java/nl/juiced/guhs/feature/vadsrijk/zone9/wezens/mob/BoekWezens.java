package nl.juiced.guhs.feature.vadsrijk.zone9.wezens.mob;

import javax.annotation.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.KernPayloads;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Status;
import nl.juiced.guhs.feature.vadsrijk.kern.Statussen;
import nl.juiced.guhs.feature.vadsrijk.zone9.wezens.VlekPayload;
import nl.juiced.guhs.feature.vadsrijk.zone9.wezens.Z9Vfx;

/** The seven creatures of Het Opengeslagen Boek (VERHAAL9 6.2). Red = damage, purple = a status; every special has a wind-up. */
public final class BoekWezens {
    private BoekWezens() {
    }

    // =====================================================================================================================
    // Doornrank: a closed bud on stems round the thorn castle. Lashes (red cone); a root grabs who stands still (purple circle).
    // =====================================================================================================================
    public static class Doornrank extends Z9Wezen {
        private Vec3 richting = Vec3.ZERO, plek = Vec3.ZERO;
        private int wortel = 120, grijp = -1;

        public Doornrank(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "doornrank";
        }

        @Override
        protected double hpBasis() {
            return 36;
        }

        @Override
        protected double klapBasis() {
            return 6.2;
        }

        @Override
        protected double xpGewicht() {
            return 1.1;
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.AZALEA_LEAVES_STEP;
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (grijp > 0) {
                if (--grijp == 0) {
                    for (Player p : spelersRond(plek, 1.8)) {
                        klap(p, 0.6, Schade.Soort.MAGIE, "wortel");
                        Statussen.geef(p, Status.PLAKKERIG, 50, 0.4, this);
                        zeg(sl, "wortel");
                    }
                    sl.sendParticles(ParticleTypes.COMPOSTER, plek.x, plek.y + 0.4, plek.z, 14, 0.5, 0.4, 0.5, 0.02);
                    sl.playSound(null, plek.x, plek.y, plek.z, SoundEvents.ROOTS_BREAK, SoundSource.HOSTILE, 1.2f, 0.8f);
                }
                return;
            }
            if (laden > 0) {
                if (--laden == 0) {
                    speel("uithaal");
                    for (Player p : inKegel(richting, 4.4, 0.4)) {
                        klap(p, 1.3, Schade.Soort.MELEE, "zwiep");
                        duw(p, 0.6, 0.25);
                    }
                    sl.playSound(null, blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1f, 0.7f);
                }
                return;
            }
            if (d == null) {
                return;
            }
            if (--wortel <= 0 && distanceTo(d) < 9 && hasLineOfSight(d)) {
                wortel = 150 + getRandom().nextInt(40);
                grijp = 22;
                plek = voetVan(d);
                speel("speciaal");
                Z9Vfx.cirkel(sl, plek, 1.8, 22, Z9Vfx.PAARS);
            } else if (--pauze <= 0 && distanceTo(d) < 4.2) {
                pauze = 90 + getRandom().nextInt(30);
                laden = 18;
                richting = naar(d);
                kijk(richting);
                Z9Vfx.kegel(sl, position(), richting, 4.4, 130, 18, Z9Vfx.ROOD);
            }
        }
    }

    // =====================================================================================================================
    // Boze Kabouter: stamps (red circle). Below half he is even crosser and runs faster.
    // =====================================================================================================================
    public static class Kabouter extends Z9Wezen {
        private boolean boos;

        public Kabouter(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "kabouter";
        }

        @Override
        protected double hpBasis() {
            return 31;
        }

        @Override
        protected double klapBasis() {
            return 6.0;
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.VILLAGER_NO;
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (laden > 0) {
                if (--laden == 0) {
                    Z9Vfx.golf(sl, position().add(0, 0.2, 0), 3.0, Z9Vfx.ROOD);
                    for (Player p : spelersRond(position(), 3.0)) {
                        klap(p, 1.25, Schade.Soort.MELEE, "stamp");
                        duw(p, 0.5, 0.3);
                    }
                    sl.playSound(null, blockPosition(), SoundEvents.GENERIC_BIG_FALL, SoundSource.HOSTILE, 1.2f, 1.2f);
                }
            } else if (d != null && --pauze <= 0 && distanceTo(d) < 3) {
                pauze = boos ? 70 : 95 + getRandom().nextInt(30);
                laden = 18;
                getNavigation().stop();
                speel("speciaal");
                Z9Vfx.cirkel(sl, position(), 3.0, 18, Z9Vfx.ROOD);
            }
            if (!boos && d != null && vads() < maxVads() * 0.5) {
                boos = true;
                zeg(sl, "boos");
                addEffect(new MobEffectInstance(MobEffects.SPEED, 400, 1, false, false));
                sl.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), getY() + getBbHeight(), getZ(), 5, 0.4, 0.2, 0.4, 0);
                sl.playSound(null, blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.HOSTILE, 1.4f, 0.7f);
            }
        }
    }

    // =====================================================================================================================
    // Slaapmutswolf: so tired. Yawns a cone (purple): who is in it goes slower for a while. No damage, it only yawns.
    // =====================================================================================================================
    public static class Slaapmutswolf extends Z9Wezen {
        public static final double BEREIK = 7;
        private Vec3 richting = Vec3.ZERO;
        /** Gametests. */
        public int gegaapt, aangestoken;

        public Slaapmutswolf(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "slaapmutswolf";
        }

        @Override
        protected double hpBasis() {
            return 33;
        }

        @Override
        protected double klapBasis() {
            return 6.2;
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.FOX_SLEEP;
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (laden > 0) {
                kijk(richting);
                if (--laden == 0) {
                    gegaapt++;
                    for (Player p : inKegel(richting, BEREIK, 0.64)) {
                        aangestoken++;
                        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 70, 2, false, true));
                        sl.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1.7, p.getZ(), 3, 0.2, 0.1, 0.2, 0.01);
                    }
                    for (int i = 1; i <= 6; i++) {
                        Vec3 q = position().add(richting.scale(i)).add(0, 1.2, 0);
                        sl.sendParticles(ParticleTypes.CLOUD, q.x, q.y, q.z, 3, 0.1 * i, 0.2, 0.1 * i, 0.01);
                    }
                }
            } else if (d != null && --pauze <= 0 && distanceTo(d) < BEREIK - 1) {
                gaap(sl, d);
            }
        }

        /** The yawn at this target (tests too). */
        public void gaap(ServerLevel sl, LivingEntity d) {
            pauze = 130 + getRandom().nextInt(40);
            laden = 24;
            richting = naar(d);
            kijk(richting);
            speel("uithaal");
            zeg(sl, "gaap");
            Z9Vfx.kegel(sl, position(), richting, BEREIK, 100, 24, Z9Vfx.PAARS);
            sl.playSound(null, blockPosition(), SoundEvents.FOX_SNIFF, SoundSource.HOSTILE, 1.4f, 0.5f);
        }
    }

    // =====================================================================================================================
    // Morsige Inktvlek: a puddle with eyes. Creeps, leaves drops, spits (red circle): hit = a blot on your screen for a moment.
    // =====================================================================================================================
    public static class Inktvlek extends Z9Wezen {
        /** How long the blot stays (ticks). */
        public static final int VLEK = 50;
        private Vec3 plek = Vec3.ZERO;
        /** Gametests. */
        public int vlekken;

        public Inktvlek(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "inktvlek";
        }

        @Override
        protected double hpBasis() {
            return 33;
        }

        @Override
        protected double klapBasis() {
            return 6.0;
        }

        @Override
        protected double xpGewicht() {
            return 1.1;
        }

        @Override
        public Element standaardElement() {
            return Element.WATER;
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.SLIME_SQUISH;
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (tickCount % 8 == 0 && getDeltaMovement().horizontalDistanceSqr() > 0.0004) {
                Z9Vfx.inkt(sl, position().subtract(0, 0.15, 0), 0.4, 2);
            }
            if (laden > 0) {
                if (--laden == 0) {
                    spat(sl);
                }
            } else if (d != null && --pauze <= 0 && distanceTo(d) < 10 && hasLineOfSight(d)) {
                mik(sl, d);
            }
        }

        /** Aims at this target (tests too). */
        public void mik(ServerLevel sl, LivingEntity d) {
            pauze = 85 + getRandom().nextInt(35);
            laden = 20;
            plek = voetVan(d);
            draaiNaar(d);
            speel("spuug");
            Z9Vfx.cirkel(sl, plek, 2.0, 20, Z9Vfx.ROOD);
        }

        private void spat(ServerLevel sl) {
            Z9Vfx.boog(sl, position().add(0, getBbHeight() * 0.8, 0), plek, 2);
            Z9Vfx.inkt(sl, plek, 2.0, 26);
            for (Player p : spelersRond(plek, 2.0)) {
                klap(p, 1.1, Schade.Soort.AFSTAND, "spat");
                if (p instanceof ServerPlayer sp) {
                    vlekken++;
                    vlek(sp, VLEK);
                }
            }
            sl.playSound(null, plek.x, plek.y, plek.z, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.HOSTILE, 1.3f, 0.8f);
        }

        /** A blot on this player's screen. */
        public static void vlek(ServerPlayer p, int ticks) {
            try {
                if (p.connection != null) {
                    KernPayloads.stuur(p, new VlekPayload(ticks));
                }
            } catch (RuntimeException ex) {
                // (a test player without a real connection)
            }
        }
    }

    // =====================================================================================================================
    // Ezelsoor: a paper donkey whose ear is a folded corner. Turns its behind to you and bucks (red cone BEHIND it).
    // =====================================================================================================================
    public static class Ezelsoor extends Z9Wezen {
        private Vec3 achter = Vec3.ZERO;
        /** Gametests. */
        public int gebokt;

        public Ezelsoor(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "ezelsoor";
        }

        @Override
        protected double hpBasis() {
            return 37;
        }

        @Override
        protected double klapBasis() {
            return 6.4;
        }

        @Override
        protected double xpGewicht() {
            return 1.15;
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.DONKEY_ANGRY;
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (laden > 0) {
                kijk(achter.scale(-1));
                laden--;
                if (laden == 8) {
                    speel("uithaal");
                }
                if (laden == 0) {
                    gebokt++;
                    zeg(sl, "bok");
                    for (Player p : inKegel(achter, 4.2, 0.45)) {
                        klap(p, 1.4, Schade.Soort.MELEE, "bok");
                        duw(p, 1.0, 0.4);
                    }
                    snippers(sl, position().add(achter.scale(2)), 1);
                    sl.playSound(null, blockPosition(), SoundEvents.DONKEY_ANGRY, SoundSource.HOSTILE, 1.1f, 1.2f);
                }
            } else if (d != null && --pauze <= 0 && distanceTo(d) < 3.6) {
                pauze = 95 + getRandom().nextInt(35);
                bok(sl, d);
            }
        }

        /** Turns its behind to this target and bucks (tests too). */
        public void bok(ServerLevel sl, LivingEntity d) {
            laden = 24;
            achter = naar(d);
            kijk(achter.scale(-1));
            Z9Vfx.kegel(sl, position(), achter, 4.2, 120, 24, Z9Vfx.ROOD);
        }
    }

    // =====================================================================================================================
    // Zetfoutje: a loose letter that walks backwards and says everything the wrong way round. Throws type (red strip).
    // =====================================================================================================================
    public static class Zetfoutje extends Z9Wezen {
        /** The letters it can be (model zetfoutje_<letter>). */
        public static final String LETTERS = "gebsprtzah";
        public static final int ROEPT = 6;
        private static final double LANG = 9;
        private Vec3 richting = Vec3.ZERO;
        private int roep = 40;

        public Zetfoutje(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "zetfoutje";
        }

        public char letter() {
            return LETTERS.charAt(keus(LETTERS.length()));
        }

        @Override
        public String look(boolean blij) {
            return "zetfoutje_" + letter() + (blij ? "_blij" : "");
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
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (d != null && --roep <= 0) {
                roep = 160 + getRandom().nextInt(120);
                zeg(sl, "verkeerd." + getRandom().nextInt(ROEPT));
            }
            if (laden > 0) {
                if (--laden == 0) {
                    Vec3 a = position(), b = a.add(richting.scale(LANG));
                    for (int i = 1; i <= LANG; i++) {
                        Vec3 q = a.add(richting.scale(i)).add(0, 0.9, 0);
                        sl.sendParticles(ParticleTypes.ENCHANT, q.x, q.y + 0.4, q.z, 5, 0.3, 0.3, 0.3, 0.4);
                    }
                    for (Player p : inStrook(a, b, 1.8)) {
                        klap(p, 1.2, Schade.Soort.AFSTAND, "letters");
                    }
                    sl.playSound(null, blockPosition(), SoundEvents.DISPENSER_LAUNCH, SoundSource.HOSTILE, 1f, 1.3f);
                }
            } else if (d != null && --pauze <= 0 && distanceTo(d) < LANG - 1 && hasLineOfSight(d)) {
                pauze = 90 + getRandom().nextInt(35);
                laden = 18;
                richting = naar(d);
                kijk(richting);
                speel("spuug");
                Z9Vfx.lijn(sl, position(), position().add(richting.scale(LANG)), 1.8, 18, Z9Vfx.ROOD);
            }
        }
    }

    // =====================================================================================================================
    // Vouwvogel: a folded paper bird. Folds into an arrow and dives along a red strip; a miss = its point sticks in the ground.
    // One in eight is folded from a letter with scorched edges: opened, there is a little mountain on it, and not a tall one.
    // =====================================================================================================================
    public static class Vouwvogel extends Z9Wezen {
        private static final double LANG = 9;
        private Vec3 richting = Vec3.ZERO;
        private int duik;
        private boolean raak;

        public Vouwvogel(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "vouwvogel";
        }

        public boolean brand() {
            return keus(8) == 0;
        }

        /** Which of the three mountains (the third is nearly flat). */
        public int berg() {
            return keus(24) / 8;
        }

        @Override
        public String look(boolean blij) {
            return !brand() ? super.look(blij) : blij ? "vouwvogel_brand_blij" + berg() : "vouwvogel_brand";
        }

        @Override
        protected String spreektAls() {
            return brand() ? "vouwvogel_brand" : naam();
        }

        @Override
        protected int kiesZin(int n) {
            return brand() ? Math.min(n - 1, berg()) : super.kiesZin(n);
        }

        @Override
        protected double hpBasis() {
            return 28;
        }

        @Override
        protected double klapBasis() {
            return 5.8;
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.PARROT_FLY;
        }

        @Override
        public boolean causeFallDamage(double fallDistance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
            return false;
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (duik > 0) {
                duik--;
                setDeltaMovement(richting.x * 0.8, getDeltaMovement().y, richting.z * 0.8);
                for (Player p : spelersRond(position(), 1.5)) {
                    if (!raak) {
                        raak = true;
                        klap(p, 1.3, Schade.Soort.MELEE, "duik");
                        duw(p, 0.6, 0.25);
                    }
                }
                if (horizontalCollision) {
                    duik = 0;
                }
                if (duik == 0 && !raak) {
                    Statussen.geef(this, Status.VERDOOFD, 25, 1, this);
                    zeg(sl, "duizel");
                }
                return;
            }
            if (laden > 0) {
                kijk(richting);
                if (--laden == 0) {
                    speel("ram");
                    raak = false;
                    duik = (int) (LANG / 0.8);
                    snippers(sl, position(), 0.6);
                    sl.playSound(null, blockPosition(), SoundEvents.PARROT_FLY, SoundSource.HOSTILE, 1.4f, 0.7f);
                }
                return;
            }
            if (d != null && --pauze <= 0 && distanceTo(d) > 2 && distanceTo(d) < LANG - 1) {
                pauze = 95 + getRandom().nextInt(35);
                laden = 18;
                richting = naar(d);
                kijk(richting);
                if (onGround()) {
                    setDeltaMovement(getDeltaMovement().add(0, 0.35, 0));
                }
                Z9Vfx.lijn(sl, position(), position().add(richting.scale(LANG)), 1.8, 18, Z9Vfx.ROOD);
            }
        }
    }
}
