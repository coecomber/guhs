package nl.juiced.guhs.feature.vadsrijk.zone10.wezens.mob;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Element;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.WiebelPayload;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.Z10Vfx;

/**
 * The animals of De Holle Berg (SPELEN10 1.1), all ONTVADST: grey, thin and a little "Verhard". Red = damage, purple = a status, orange =
 * heat; every special has a wind-up. Also the small ones other parts of zone 10 use: Lichtmotjes (De Diepe Mijn), Grauwe Druppels (the
 * Bergeshart fight), Grauwe Gruisjes (Het Diepste Gat) and the grey old goat of the Rotsbok quest.
 */
public final class BergWezens {
    private BergWezens() {
    }

    /** Is this player holding a light (the Stofmot loves light)? */
    public static boolean licht(Player p) {
        for (ItemStack s : new ItemStack[] {p.getMainHandItem(), p.getOffhandItem()}) {
            if (s.is(Items.LANTERN) || s.is(Items.SOUL_LANTERN) || s.is(Items.TORCH) || s.is(Items.SOUL_TORCH) || s.is(Items.GLOWSTONE) || s.is(Items.GLOW_BERRIES)
                    || s.is(Items.SEA_LANTERN) || s.is(Items.SHROOMLIGHT)) {
                return true;
            }
            String id = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
            if (!s.isEmpty() && (id.contains("lantaarn") || id.contains("glimvis") || id.contains("lamp"))) {
                return true;
            }
        }
        return false;
    }

    // =====================================================================================================================
    // Grauwe Grotvleermuis: swarms in threes; the dive (a shadow on the ground, 1 s); the piepgil (a purple cone, the screen wobbles a bit).
    // =====================================================================================================================
    public static class Grotvleermuis extends Z10Wezen {
        public static final int WIEBEL = 40;
        private Vec3 plek = Vec3.ZERO, richting = Vec3.ZERO;
        private int duik = 90, gil = 150, slag = -1, gillen = -1;
        /** Gametests. */
        public int gedoken, gegild;

        public Grotvleermuis(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "grotvleermuis";
        }

        @Override
        protected double hpBasis() {
            return 31;
        }

        @Override
        protected double klapBasis() {
            return 6.1;
        }

        @Override
        protected double xpGewicht() {
            return 0.95;
        }

        @Override
        public double aggroBereik() {
            return 11;
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.BAT_HURT;
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (slag > 0 && --slag == 0) {
                for (Player p : rond(plek, 1.8)) {
                    klap(p, 1.2, Schade.Soort.MELEE, "duik");
                    duw(p, 0.4, 0.2);
                }
                Z10Vfx.stof(sl, plek, 1.4, 6);
            }
            if (gillen > 0) {
                kijk(richting);
                if (--gillen == 0) {
                    gegild++;
                    sl.playSound(null, blockPosition(), SoundEvents.BAT_AMBIENT, SoundSource.HOSTILE, 2.2f, 1.8f);
                    for (Player p : inKegel(richting, 7, 0.55)) {
                        if (magDoel(p)) {
                            klap(p, 0.5, Schade.Soort.MAGIE, "piepgil");
                            if (p instanceof ServerPlayer sp) {
                                WiebelPayload.stuur(sp, WIEBEL);
                            }
                        }
                    }
                    for (int i = 1; i <= 6; i++) {
                        Vec3 q = position().add(richting.scale(i)).add(0, 1.2, 0);
                        sl.sendParticles(ParticleTypes.NOTE, q.x, q.y, q.z, 1, 0.2 * i, 0.3, 0.2 * i, 0);
                    }
                }
                return;
            }
            if (laden > 0) {
                if (--laden == 0) {
                    gedoken++;
                    speel("ram");
                    Vec3 v = plek.subtract(position());
                    setDeltaMovement(v.x / 6, 0.35, v.z / 6);
                    hurtMarked = true;
                    slag = 7;
                }
                return;
            }
            if (d == null) {
                return;
            }
            duik--;
            gil--;
            if (gil <= 0 && distanceTo(d) < 6) {
                gil = 200 + getRandom().nextInt(60);
                gillen = 16;
                richting = naar(d);
                kijk(richting);
                speel("speciaal");
                Z10Vfx.kegel(sl, position(), richting, 7, 70, 16, Z10Vfx.PAARS);
            } else if (duik <= 0 && distanceTo(d) > 2.5 && distanceTo(d) < 10 && hasLineOfSight(d)) {
                duik = 110 + getRandom().nextInt(50);
                laden = 20;
                plek = voetVan(d);
                kijk(naar(d));
                sl.sendParticles(new DustParticleOptions(0x202024, 1.8f), plek.x, plek.y + 0.05, plek.z, 14, 0.6, 0, 0.6, 0);   // (its shadow)
                Z10Vfx.cirkel(sl, plek, 1.8, 20, Z10Vfx.ROOD);
            }
        }
    }

    // =====================================================================================================================
    // Kristalkruiper: pinches; curls up in its crystal shield (80 % less from the front: hit it from behind); three splinters in a fan.
    // =====================================================================================================================
    public static class Kristalkruiper extends Z10Wezen {
        public static final int OPGEROLD = 1, ROL_TICKS = 70;
        public static final double SCHILD = 0.2;
        private int rol = 120, splinter = 90, opgerold;
        private Vec3 richting = Vec3.ZERO;
        /** Gametests. */
        public int opgerolden, gesplinterd;

        public Kristalkruiper(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "kristalkruiper";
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
            return 1.05;
        }

        @Override
        protected String houdingAnim(int h) {
            return h == OPGEROLD ? "opgerold" : null;
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.AMETHYST_BLOCK_HIT;
        }

        public boolean opgerold() {
            return houding() == OPGEROLD;
        }

        /** Hit from the front while it is curled up? */
        public boolean voorSchild(@Nullable LivingEntity bron) {
            if (!opgerold() || bron == null) {
                return false;
            }
            Vec3 w = bron.position().subtract(position()).multiply(1, 0, 1);
            return w.lengthSqr() < 0.01 || w.normalize().dot(voor()) > 0;
        }

        /** It curls up (dev/tests too). */
        public void rolOp(ServerLevel sl) {
            opgerolden++;
            opgerold = ROL_TICKS;
            zetHouding(OPGEROLD);
            getNavigation().stop();
            sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.HOSTILE, 1.2f, 0.7f);
            zeg(sl, "opgerold");
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (opgerold > 0) {
                getNavigation().stop();
                setDeltaMovement(0, getDeltaMovement().y, 0);
                if (d != null) {
                    kijk(naar(d));
                }
                if (--opgerold == 0) {
                    zetHouding(0);
                }
                return;
            }
            if (laden > 0) {
                kijk(richting);
                if (--laden == 0) {
                    gesplinterd++;
                    speel("speciaal");
                    sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.4f, 1.4f);
                    Set<UUID> geraakt = new HashSet<>();
                    for (int i = -1; i <= 1; i++) {
                        Vec3 r = richting.yRot((float) Math.toRadians(25 * i));
                        Vec3 a = position().add(r), b = position().add(r.scale(7));
                        for (Player p : inStrook(a, b, 1.4)) {
                            if (magDoel(p) && geraakt.add(p.getUUID())) {
                                klap(p, 0.85, Schade.Soort.AFSTAND, "splinter");
                            }
                        }
                        for (int j = 1; j <= 7; j++) {
                            Vec3 q = position().add(r.scale(j)).add(0, 0.5, 0);
                            sl.sendParticles(ParticleTypes.END_ROD, q.x, q.y, q.z, 1, 0.05, 0.05, 0.05, 0.01);
                        }
                    }
                }
                return;
            }
            if (d == null) {
                return;
            }
            rol--;
            splinter--;
            if (rol <= 0 && distanceTo(d) < 5) {
                rol = 170 + getRandom().nextInt(60);
                rolOp(sl);
            } else if (splinter <= 0 && distanceTo(d) < 7 && distanceTo(d) > 2) {
                splinter = 130 + getRandom().nextInt(40);
                laden = 22;
                richting = naar(d);
                kijk(richting);
                for (int i = -1; i <= 1; i++) {
                    Vec3 r = richting.yRot((float) Math.toRadians(25 * i));
                    Z10Vfx.lijn(sl, position().add(r), position().add(r.scale(7)), 1.4, 22, Z10Vfx.ROOD);
                }
            }
        }
    }

    // =====================================================================================================================
    // Stofmot: flutters; a dust cloud (purple: 3 s you see less far); it loves light: who holds a lantern or a glowfish draws them.
    // =====================================================================================================================
    public static class Stofmot extends Z10Wezen {
        private Vec3 plek = Vec3.ZERO;
        private int stof = 70;
        /** Gametests. */
        public int gestoft;

        public Stofmot(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "stofmot";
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
        protected SoundEvent piepGeluid() {
            return SoundEvents.WOOL_HIT;
        }

        /** Light draws it from much further. */
        @Override
        public double aggroBereik() {
            Player p = level().getNearestPlayer(this, 22);
            return p != null && licht(p) ? 22 : 9;
        }

        /** A dust cloud at that spot (dev/tests too). */
        public void stofwolk(ServerLevel sl, Vec3 v) {
            plek = v;
            laden = 20;
            speel("puf");
            Z10Vfx.cirkel(sl, plek, 2.4, 20, Z10Vfx.PAARS);
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (tickCount % 3 == 0 && !onGround()) {
                sl.sendParticles(new DustParticleOptions(0xA8A49C, 1.0f), getX(), getY() + 1, getZ(), 1, 0.3, 0.2, 0.3, 0);
            }
            if (laden > 0) {
                if (--laden == 0) {
                    gestoft++;
                    sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, plek.x, plek.y + 0.6, plek.z, 12, 1.0, 0.4, 1.0, 0.005);
                    Z10Vfx.stof(sl, plek, 2.4, 14);
                    for (Player p : rond(plek, 2.4)) {
                        klap(p, 0.4, Schade.Soort.MAGIE, "stofwolk");
                        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, true));
                    }
                }
                return;
            }
            if (d == null) {
                return;
            }
            if (--stof <= 0 && distanceTo(d) < 8) {
                stof = 140 + getRandom().nextInt(50);
                stofwolk(sl, voetVan(d));
            }
        }
    }

    // =====================================================================================================================
    // Boorkever: drills into the rock and comes out elsewhere (the rock cracks 1.5 s before); charges in a straight line.
    // =====================================================================================================================
    public static class Boorkever extends Z10Wezen {
        public static final int BOOR = 1, ONDER = 20, BARST = 30;
        private Vec3 richting = Vec3.ZERO, uit = Vec3.ZERO;
        private int graaf = 140, storm = 80, onder = -1, barst = -1, stormT = -1;
        private final Set<UUID> geraakt = new HashSet<>();
        /** Gametests. */
        public int gegraven, gestormd;

        public Boorkever(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "boorkever";
        }

        @Override
        protected double hpBasis() {
            return 35;
        }

        @Override
        protected double klapBasis() {
            return 6.3;
        }

        @Override
        protected String houdingAnim(int h) {
            return h == BOOR ? "boor" : null;
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.COPPER_HIT;
        }

        /** In the rock: nobody can hit it. */
        public boolean inDeWand() {
            return onder > 0 || barst > 0;
        }

        @Override
        public void krijgSchade(double n, @Nullable LivingEntity bron) {
            if (!inDeWand()) {
                super.krijgSchade(n, bron);
            }
        }

        /** Into the rock, out at that spot (dev/tests too). */
        public void graaf(ServerLevel sl, Vec3 naar) {
            gegraven++;
            uit = naar;
            laden = 14;
            zetHouding(BOOR);
            getNavigation().stop();
            sl.playSound(null, blockPosition(), SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 1.4f, 0.6f);
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (laden > 0 && houding() == BOOR) {
                Z10Vfx.stof(sl, position(), 1, 2);
                if (--laden == 0) {
                    onder = ONDER;
                    setInvisible(true);
                }
                return;
            }
            if (onder > 0) {
                setDeltaMovement(Vec3.ZERO);
                if (--onder == 0) {
                    barst = BARST;
                    Z10Vfx.cirkel(sl, uit, 1.8, BARST, Z10Vfx.ROOD);
                }
                return;
            }
            if (barst > 0) {
                if (barst % 6 == 0) {
                    Z10Vfx.stof(sl, uit, 1.6, 5);
                    sl.playSound(null, uit.x, uit.y, uit.z, SoundEvents.STONE_HIT, SoundSource.HOSTILE, 1f, 0.6f);
                }
                if (--barst == 0) {
                    snapTo(uit.x, uit.y, uit.z, getYRot(), 0);
                    setInvisible(false);
                    zetHouding(0);
                    speel("aanval");
                    Z10Vfx.stof(sl, uit, 2, 16);
                    for (Player p : rond(uit, 1.8)) {
                        klap(p, 1.2, Schade.Soort.MELEE, "boor");
                        duw(p, 0.6, 0.35);
                    }
                }
                return;
            }
            if (stormT > 0) {
                stormT--;
                if (muurVoor(richting)) {
                    stormT = 0;
                    Z10Vfx.stof(sl, position(), 1.4, 10);
                } else {
                    setDeltaMovement(richting.x * 0.62, getDeltaMovement().y, richting.z * 0.62);
                    for (Player p : rond(position(), 1.4)) {
                        if (geraakt.add(p.getUUID())) {
                            klap(p, 1.3, Schade.Soort.MELEE, "storm");
                            duw(p, 0.8, 0.3);
                        }
                    }
                }
                return;
            }
            if (laden > 0) {
                kijk(richting);
                if (--laden == 0) {
                    gestormd++;
                    stormT = 12;
                    geraakt.clear();
                    speel("ram");
                    sl.playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 0.6f, 1.8f);
                }
                return;
            }
            if (d == null) {
                return;
            }
            graaf--;
            storm--;
            if (graaf <= 0 && distanceTo(d) < 12) {
                graaf = 220 + getRandom().nextInt(60);
                Vec3 w = d.position().subtract(position()).multiply(1, 0, 1);
                Vec3 zij = (w.lengthSqr() < 0.01 ? voor() : w.normalize()).yRot((float) (getRandom().nextBoolean() ? 1.3 : -1.3));
                Vec3 naar = voetVan(d).add(zij.scale(2.5));
                graaf(sl, new Vec3(naar.x, grond(naar), naar.z));
            } else if (storm <= 0 && distanceTo(d) > 3 && distanceTo(d) < 9 && hasLineOfSight(d)) {
                storm = 150 + getRandom().nextInt(50);
                laden = 20;
                richting = naar(d);
                kijk(richting);
                Z10Vfx.lijn(sl, position(), position().add(richting.scale(8)), 1.6, 20, Z10Vfx.ROOD);
            }
        }
    }

    // =====================================================================================================================
    // Echootje: a floating ball of light with a little mouth, half see-through. The SOFT after-echo (BESLOTEN S6): it does your last
    // attack again as light and sound, without damage; it floats away and comes back from another side.
    // =====================================================================================================================
    public static class Echootje extends Z10Wezen {
        public static final int ECHO_NA = 16;
        private int echoT = -1, weg = 120;
        @Nullable
        private UUID echoVan;
        /** Gametests: how many echoes it made, how many hurt (always 0: the echo is soft). */
        public int echoos;

        public Echootje(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "echootje";
        }

        @Override
        protected double hpBasis() {
            return 30;
        }

        @Override
        protected double klapBasis() {
            return 5.8;
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.AMETHYST_BLOCK_CHIME;
        }

        @Override
        public float getVoicePitch() {
            return 1.6f;
        }

        @Override
        public void krijgSchade(double n, @Nullable LivingEntity bron) {
            super.krijgSchade(n, bron);
            if (bron instanceof ServerPlayer p && !geplofd() && echoT < 0) {
                echoVan = p.getUUID();
                echoT = ECHO_NA;
            }
        }

        /** The soft after-echo at this player (dev/tests too): light and sound, no damage. */
        public void echo(ServerLevel sl, Player p) {
            echoos++;
            speel("aanval");
            Vec3 a = position().add(0, getBbHeight() * 0.6, 0), b = p.position().add(0, 1.1, 0);
            Z10Vfx.echo(sl, a, b);
            sl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 0.35f, 1.5f);
            sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 0.6f, 1.7f);
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (tickCount % 8 == 0) {
                sl.sendParticles(new DustParticleOptions(0xD8D0FF, 0.8f), getX(), getY() + getBbHeight() * 0.6, getZ(), 1, 0.25, 0.3, 0.25, 0);
            }
            if (echoT >= 0 && --echoT < 0 && echoVan != null && sl.getEntity(echoVan) instanceof ServerPlayer p && p.distanceTo(this) < 16) {
                echo(sl, p);
            }
            if (d == null) {
                return;
            }
            if (--weg <= 0 && distanceTo(d) < 6) {
                weg = 110 + getRandom().nextInt(40);
                Vec3 andere = d.position().add(d.position().subtract(position()).multiply(1, 0, 1).normalize().scale(3.5));
                Vec3 naar = new Vec3(andere.x, grond(andere.add(0, 2, 0)), andere.z);
                BlockPos b = BlockPos.containing(naar);
                if (sl.getBlockState(b).getCollisionShape(sl, b).isEmpty() && sl.getBlockState(b.above()).getCollisionShape(sl, b.above()).isEmpty()) {
                    speel("ontwijk");
                    sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1, getZ(), 10, 0.3, 0.5, 0.3, 0.02);
                    snapTo(naar.x, naar.y, naar.z, getYRot(), 0);
                    sl.sendParticles(ParticleTypes.END_ROD, naar.x, naar.y + 1, naar.z, 10, 0.3, 0.5, 0.3, 0.02);
                    sl.playSound(null, b, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1f, 1.8f);
                }
            }
        }
    }

    // =====================================================================================================================
    // Rotsrol: rolls in a straight line (a dust trail 1 s before); against a wall it is dizzy for 3 s (then you hit double).
    // =====================================================================================================================
    public static class Rotsrol extends Z10Wezen {
        public static final int ROL = 1, DUIZEL = 2, DUIZEL_TICKS = 60;
        public static final double DUBBEL = 2.0;
        private Vec3 richting = Vec3.ZERO;
        private int rol = 90, rolT = -1, duizelT;
        private final Set<UUID> geraakt = new HashSet<>();
        /** Gametests. */
        public int gerold, tegenMuur;

        public Rotsrol(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "rotsrol";
        }

        @Override
        protected double hpBasis() {
            return 38;
        }

        @Override
        protected double klapBasis() {
            return 6.2;
        }

        @Override
        protected String houdingAnim(int h) {
            return h == ROL ? "rol" : h == DUIZEL ? "duizel" : null;
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.STONE_HIT;
        }

        public boolean duizelig() {
            return houding() == DUIZEL;
        }

        /** A roll in this direction (dev/tests too). */
        public void rol(ServerLevel sl, Vec3 r) {
            richting = r.multiply(1, 0, 1).normalize();
            laden = 20;
            kijk(richting);
            for (int i = 1; i <= 14; i++) {
                Vec3 q = position().add(richting.scale(i));
                Z10Vfx.stof(sl, q, 0.6, 1);
            }
            Z10Vfx.lijn(sl, position(), position().add(richting.scale(14)), 1.8, 20, Z10Vfx.ROOD);
        }

        private void duizel(ServerLevel sl) {
            tegenMuur++;
            rolT = -1;
            duizelT = DUIZEL_TICKS;
            zetHouding(DUIZEL);
            zeg(sl, "duizel");
            Z10Vfx.stof(sl, position(), 1.6, 12);
            sl.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.6f, 0.6f);
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (duizelT > 0) {
                getNavigation().stop();
                setDeltaMovement(0, getDeltaMovement().y, 0);
                if (tickCount % 8 == 0) {
                    sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + getBbHeight() + 0.2, getZ(), 3, 0.3, 0.1, 0.3, 0);
                }
                if (--duizelT == 0) {
                    zetHouding(0);
                }
                return;
            }
            if (rolT > 0) {
                rolT--;
                if (muurVoor(richting)) {
                    duizel(sl);
                    return;
                }
                setDeltaMovement(richting.x * 0.55, getDeltaMovement().y, richting.z * 0.55);
                if (rolT % 3 == 0) {
                    Z10Vfx.stof(sl, position(), 0.8, 2);
                }
                for (Player p : rond(position(), 1.3)) {
                    if (geraakt.add(p.getUUID())) {
                        klap(p, 1.2, Schade.Soort.MELEE, "rol");
                        duw(p, 0.7, 0.3);
                    }
                }
                if (rolT == 0) {
                    zetHouding(0);
                }
                return;
            }
            if (laden > 0) {
                kijk(richting);
                if (--laden == 0) {
                    gerold++;
                    rolT = 26;
                    geraakt.clear();
                    zetHouding(ROL);
                    sl.playSound(null, blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.HOSTILE, 1.2f, 0.6f);
                }
                return;
            }
            if (d == null) {
                return;
            }
            if (--rol <= 0 && distanceTo(d) > 3 && distanceTo(d) < 12 && hasLineOfSight(d)) {
                rol = 160 + getRandom().nextInt(60);
                rol(sl, naar(d));
            }
        }
    }

    // =====================================================================================================================
    // Lavasalamander (only deep down: halls 5 and 6): spits lava drops (circles, 1.5 s); a warm ring round it (stay in it = a tap).
    // =====================================================================================================================
    public static class Lavasalamander extends Z10Wezen {
        public static final double RING = 2.4;
        private int spuug = 70;
        private Vec3[] druppels = new Vec3[0];
        private final java.util.Map<UUID, Integer> inRing = new java.util.HashMap<>();
        /** Gametests. */
        public int gespuugd, warmeTikken;

        public Lavasalamander(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "lavasalamander";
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
            return 1.1;
        }

        @Override
        public Element standaardElement() {
            return Element.VUUR;
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.MAGMA_CUBE_HURT;
        }

        /** Lava drops on these spots (dev/tests too). */
        public void spuug(ServerLevel sl, List<Vec3> plekken) {
            druppels = plekken.toArray(new Vec3[0]);
            laden = 30;
            speel("spuug");
            for (Vec3 v : druppels) {
                Z10Vfx.cirkel(sl, v, 1.6, 30, Z10Vfx.ORANJE);
                Z10Vfx.boog(sl, position().add(0, 0.8, 0), v, 1.4, Z10Vfx.ORANJE);
            }
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (tickCount % 10 == 0) {   // the warm ring, always shown
                for (int i = 0; i < 10; i++) {
                    double h = i * Math.PI / 5 + tickCount * 0.05;
                    sl.sendParticles(new DustParticleOptions(Z10Vfx.ORANJE, 0.9f), getX() + Math.cos(h) * RING, getY() + 0.1, getZ() + Math.sin(h) * RING, 1, 0, 0, 0, 0);
                }
            }
            if (tickCount % 20 == 0) {
                Set<UUID> nu = new HashSet<>();
                for (Player p : rond(position(), RING)) {
                    nu.add(p.getUUID());
                    int n = inRing.merge(p.getUUID(), 1, Integer::sum);
                    if (n >= 2) {
                        warmeTikken++;
                        klap(p, 0.15, Schade.Soort.MAGIE, "warm");
                    }
                }
                inRing.keySet().retainAll(nu);
            }
            if (laden > 0) {
                if (--laden == 0) {
                    gespuugd++;
                    for (Vec3 v : druppels) {
                        Z10Vfx.lava(sl, v, 1.6);
                        for (Player p : rond(v, 1.6)) {
                            klap(p, 0.9, Schade.Soort.MAGIE, "lava");
                        }
                    }
                    sl.playSound(null, blockPosition(), SoundEvents.LAVA_POP, SoundSource.HOSTILE, 1.5f, 0.8f);
                }
                return;
            }
            if (d == null) {
                return;
            }
            if (--spuug <= 0 && distanceTo(d) < 10) {
                spuug = 120 + getRandom().nextInt(40);
                List<Vec3> l = new java.util.ArrayList<>();
                for (Player p : rond(position(), 10)) {
                    if (l.size() < 3) {
                        l.add(voetVan(p));
                    }
                }
                if (l.isEmpty()) {
                    l.add(voetVan(d));
                }
                spuug(sl, l);
            }
        }
    }

    // =====================================================================================================================
    // Lichtmotje (De Diepe Mijn): a little moth that flies to the lamps and blows them out; it puffs dark at you.
    // =====================================================================================================================
    public static class Lichtmotje extends Z10Wezen {
        private Vec3 plek = Vec3.ZERO;
        private int puf = 60;

        public Lichtmotje(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "lichtmotje";
        }

        @Override
        protected double hpBasis() {
            return 16;
        }

        @Override
        protected double klapBasis() {
            return 4.4;
        }

        @Override
        protected double xpGewicht() {
            return 0.45;
        }

        @Override
        public double aggroBereik() {
            return 8;
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.WOOL_HIT;
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (tickCount % 6 == 0) {
                sl.sendParticles(new DustParticleOptions(0xFFE6A0, 0.7f), getX(), getY() + 0.4, getZ(), 1, 0.15, 0.1, 0.15, 0);
            }
            if (laden > 0) {
                if (--laden == 0) {
                    sl.sendParticles(ParticleTypes.SMOKE, plek.x, plek.y + 0.5, plek.z, 10, 0.6, 0.3, 0.6, 0.01);
                    for (Player p : rond(plek, 1.5)) {
                        klap(p, 0.4, Schade.Soort.MAGIE, "puf");
                        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, true));
                    }
                }
                return;
            }
            if (d != null && --puf <= 0 && distanceTo(d) < 6) {
                puf = 120 + getRandom().nextInt(40);
                plek = voetVan(d);
                laden = 18;
                speel("puf");
                Z10Vfx.cirkel(sl, plek, 1.5, 18, Z10Vfx.PAARS);
            }
        }
    }

    // =====================================================================================================================
    // Grauwe Druppel (the Bergeshart fight): grey vads leaking out; it crawls to a pipe at the edge. Cheer it up before it gets there.
    // =====================================================================================================================
    public static class GrauweDruppel extends Z10Wezen {
        @Nullable
        public Vec3 leiding;
        /** Called once when it reaches its pipe (the heart gets a bit grey again); the boss sets it. */
        @Nullable
        public Consumer<GrauweDruppel> bijLeiding;
        private boolean aangekomen;

        public GrauweDruppel(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "grauwe_druppel";
        }

        @Override
        protected double hpBasis() {
            return 7;
        }

        @Override
        protected double klapBasis() {
            return 2;
        }

        @Override
        protected double xpGewicht() {
            return 0.15;
        }

        @Override
        public double aggroBereik() {
            return 0;
        }

        @Nullable
        @Override
        public String lootTabel() {
            return null;   // (part of the fight: no loot of its own)
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.SLIME_SQUISH_SMALL;
        }

        @Override
        protected void doelen() {
            this.goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.FloatGoal(this));
        }

        @Override
        protected boolean gebruiktNavigatie() {
            return false;
        }

        public boolean aangekomen() {
            return aangekomen;
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            setTarget(null);
            if (leiding == null || aangekomen) {
                return;
            }
            Vec3 w = leiding.subtract(position()).multiply(1, 0, 1);
            if (w.lengthSqr() < 1.3) {
                aangekomen = true;
                sl.sendParticles(new DustParticleOptions(Z10Vfx.GRIJS, 1.6f), getX(), getY() + 0.4, getZ(), 12, 0.3, 0.3, 0.3, 0);
                sl.playSound(null, blockPosition(), SoundEvents.BUCKET_FILL, SoundSource.HOSTILE, 1f, 0.6f);
                if (bijLeiding != null) {
                    bijLeiding.accept(this);
                }
                discard();
                return;
            }
            if (tickCount % 10 == 0) {
                getNavigation().moveTo(leiding.x, leiding.y, leiding.z, 1.0);
            }
            if (getNavigation().isDone()) {
                Vec3 n = w.normalize().scale(0.09);
                setDeltaMovement(n.x, getDeltaMovement().y, n.z);
                kijk(w.normalize());
            }
        }
    }

    // =====================================================================================================================
    // Grauw Gruisje (Het Diepste Gat): a little rolling pebble that bumps into you.
    // =====================================================================================================================
    public static class GrauwGruisje extends Z10Wezen {
        private int bots;

        public GrauwGruisje(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "grauw_gruisje";
        }

        @Override
        protected double hpBasis() {
            return 10;
        }

        @Override
        protected double klapBasis() {
            return 3.4;
        }

        @Override
        protected double xpGewicht() {
            return 0.25;
        }

        @Override
        public double aggroBereik() {
            return 14;
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.STONE_HIT;
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (d != null && --bots <= 0 && distanceTo(d) < 1.5 && d instanceof Player p && magDoel(p)) {
                bots = 24;
                klap(p, 0.6, Schade.Soort.MELEE, "bots");
                duw(p, 0.4, 0.2);
                Z10Vfx.stof(sl, position(), 0.6, 4);
            }
        }
    }

    // =====================================================================================================================
    // De grauwe oude bok (zone10_rq_rotsbok, on the outer flank): peaceful until you speak to him; then he butts.
    // =====================================================================================================================
    public static class OudeBok extends Z10Wezen {
        private boolean aangesproken;
        private Vec3 richting = Vec3.ZERO;
        private int kop = 60, kopT = -1;
        private final Set<UUID> geraakt = new HashSet<>();

        public OudeBok(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "oude_bok";
        }

        @Override
        protected double hpBasis() {
            return 46;
        }

        @Override
        protected double klapBasis() {
            return 6.4;
        }

        @Override
        protected double xpGewicht() {
            return 1.4;
        }

        @Override
        public double aggroBereik() {
            return aangesproken ? 12 : 0;
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.GOAT_HURT;
        }

        public boolean aangesproken() {
            return aangesproken;
        }

        @Override
        protected InteractionResult mobInteract(Player player, InteractionHand hand) {
            if (hand != InteractionHand.MAIN_HAND || !(level() instanceof ServerLevel sl) || geplofd() || !geldig(player)) {
                return InteractionResult.PASS;
            }
            if (!aangesproken) {
                aangesproken = true;
                zeg(sl, "bok.mekker");
                sl.playSound(null, blockPosition(), SoundEvents.GOAT_SCREAMING_AMBIENT, SoundSource.HOSTILE, 1.4f, 0.7f);
            }
            setTarget(player);
            return InteractionResult.SUCCESS_SERVER;
        }

        @Override
        public void krijgSchade(double n, @Nullable LivingEntity bron) {
            aangesproken = true;
            super.krijgSchade(n, bron);
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (kopT > 0) {
                kopT--;
                if (muurVoor(richting)) {
                    kopT = 0;
                    return;
                }
                setDeltaMovement(richting.x * 0.6, getDeltaMovement().y, richting.z * 0.6);
                for (Player p : rond(position(), 1.4)) {
                    if (geraakt.add(p.getUUID())) {
                        klap(p, 1.3, Schade.Soort.MELEE, "kopstoot");
                        duw(p, 1.0, 0.4);
                    }
                }
                return;
            }
            if (laden > 0) {
                kijk(richting);
                if (--laden == 0) {
                    kopT = 10;
                    geraakt.clear();
                    speel("aanval");
                    sl.playSound(null, blockPosition(), SoundEvents.GOAT_RAM_IMPACT, SoundSource.HOSTILE, 1.2f, 0.8f);
                }
                return;
            }
            if (d != null && --kop <= 0 && distanceTo(d) > 2.5 && distanceTo(d) < 9) {
                kop = 110 + getRandom().nextInt(40);
                laden = 20;
                richting = naar(d);
                kijk(richting);
                Z10Vfx.lijn(sl, position(), position().add(richting.scale(6)), 1.6, 20, Z10Vfx.ROOD);
            }
        }
    }
}
