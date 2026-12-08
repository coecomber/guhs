package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.mob;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.Z10Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.Z11Effecten;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.Z11Geefmandje;

/**
 * The seven Uitgeholden (graad 5, SPELEN11 1.1): pale, half see-through, no will of their own, filled instead of beaten. Telegraphs as in
 * zones 8-10: red = damage, purple = a mechanic, grey = dust.
 */
public final class Uitgeholden {
    private Uitgeholden() {
    }

    // Holschaap (land I, the meadows; 92-93): walks in a flock of 3-5; KUDDESTOOT: the flock charges in a line (dust trail 1.5 s). Hit one
    // and the whole flock turns.
    public static class Holschaap extends Z11Wezen {
        private Vec3 van = Vec3.ZERO, tot = Vec3.ZERO;
        private int storm;

        public Holschaap(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "holschaap";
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
        protected double bereikSpeciaal() {
            return 12;
        }

        @Override
        public void krijgSchade(double n, @Nullable LivingEntity bron) {
            super.krijgSchade(n, bron);
            if (bron instanceof Player p && magDoel(p) && !spawner.isEmpty()) {   // (the flock turns as one)
                for (Holschaap o : level().getEntitiesOfClass(Holschaap.class, getBoundingBox().inflate(12, 4, 12),
                        o -> o != this && !o.geplofd() && o.getTarget() == null && spawner.equals(o.spawner))) {
                    o.setTarget(p);
                }
            }
        }

        @Override
        public void begin(ServerLevel sl, LivingEntity d) {
            Vec3 r = naar(d);
            van = position();
            tot = position().add(r.scale(Math.min(12, distanceTo(d) + 4)));
            laden = 30;
            kijk(r);
            speel("speciaal");
            Z10Vfx.lijn(sl, van, tot, 2, 30, Z10Vfx.ROOD);
            Z10Vfx.stof(sl, position(), 1.2, 8);
        }

        @Override
        protected void doe(ServerLevel sl) {
            speel("ram");
            storm = 12;
            for (Player p : inStrook(van, tot, 2)) {
                klap(p, 1.2, Schade.Soort.MELEE, "kuddestoot");
                duw(p, van, 0.6, 0.3);
            }
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (storm > 0) {
                storm--;
                Vec3 r = tot.subtract(van).multiply(1, 0, 1);
                if (r.lengthSqr() > 0.01 && !muurVoor(r.normalize())) {
                    Vec3 v = r.normalize().scale(0.6);
                    setDeltaMovement(v.x, getDeltaMovement().y, v.z);
                }
                Z10Vfx.stof(sl, position(), 0.8, 2);
                return;
            }
            super.gevecht(sl, d);
        }
    }

    // Leegkraai (land I, roads and fields; 92-94): DUIK (a shadow 1 s, then it dives); STILLE KRAS: a cone in which you do not hear your
    // own skills for 2 s (the picture stays; here: you can't use them, the cone is short and purple).
    public static class Leegkraai extends Z11Wezen {
        private Vec3 plek = Vec3.ZERO, richting = Vec3.ZERO;
        private boolean kras;

        public Leegkraai(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "leegkraai";
        }

        @Override
        protected double hpBasis() {
            return 24;
        }

        @Override
        protected double klapBasis() {
            return 5.6;
        }

        @Override
        protected double bereikSpeciaal() {
            return 9;
        }

        @Override
        public void begin(ServerLevel sl, LivingEntity d) {
            kras = getRandom().nextInt(3) == 0;
            if (kras) {
                richting = naar(d);
                laden = 24;
                kijk(richting);
                speel("puf");
                Z10Vfx.kegel(sl, position(), richting, 6, 70, 24, Z10Vfx.PAARS);
            } else {
                plek = voetVan(d);
                laden = 20;
                speel("speciaal");
                Z10Vfx.cirkel(sl, plek, 1.6, 20, Z10Vfx.ROOD);
                setDeltaMovement(0, 0.5, 0);
            }
        }

        @Override
        protected void doe(ServerLevel sl) {
            if (kras) {
                sl.playSound(null, blockPosition(), SoundEvents.PARROT_IMITATE_PHANTOM, SoundSource.HOSTILE, 1f, 0.5f);
                for (Player p : inKegel(richting, 6, 0.55)) {
                    if (p instanceof ServerPlayer sp) {
                        Z11Effecten.stil(sp, 40);
                    }
                }
                return;
            }
            speel("ram");
            Vec3 r = plek.subtract(position());
            setDeltaMovement(r.x * 0.35, 0.25, r.z * 0.35);
            for (Player p : rond(plek, 1.6)) {
                klap(p, 1.1, Schade.Soort.MELEE, "duik");
            }
            sl.sendParticles(ParticleTypes.ASH, plek.x, plek.y + 0.3, plek.z, 12, 0.6, 0.2, 0.6, 0.02);
        }
    }

    // Pijpslang (land II, along the pipes; 94-96): coils round a pipe and shoots out (the pipe rattles 1 s first); KNIJP: whoever is grabbed
    // must jump three times.
    public static class Pijpslang extends Z11Wezen {
        private Vec3 van = Vec3.ZERO, tot = Vec3.ZERO;

        public Pijpslang(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "pijpslang";
        }

        @Override
        protected double hpBasis() {
            return 28;
        }

        @Override
        protected double klapBasis() {
            return 6.4;
        }

        @Override
        protected double bereikSpeciaal() {
            return 8;
        }

        @Override
        public void begin(ServerLevel sl, LivingEntity d) {
            van = position();
            tot = position().add(naar(d).scale(Math.min(8, distanceTo(d) + 1.5)));
            laden = 20;
            kijk(naar(d));
            speel("speciaal");
            sl.playSound(null, blockPosition(), SoundEvents.CHAIN_HIT, SoundSource.HOSTILE, 1.2f, 0.6f);   // (the pipe rattles)
            sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.5, getZ(), 12, 0.5, 0.3, 0.5, 0.1);
            Z10Vfx.lijn(sl, van, tot, 1.5, 20, Z10Vfx.ROOD);
        }

        @Override
        protected void doe(ServerLevel sl) {
            speel("ram");
            Vec3 r = tot.subtract(van);
            setDeltaMovement(r.x * 0.3, 0.2, r.z * 0.3);
            for (Player p : inStrook(van, tot, 1.5)) {
                klap(p, 1.0, Schade.Soort.MELEE, "knijp");
                if (p instanceof ServerPlayer sp && !Z11Effecten.gegrepen(sp)) {
                    Z11Effecten.knijp(sp);
                }
            }
        }
    }

    // Pluisspook (land II, the Pluismolen and the sheds; 94-96): floats slowly; STOFWOLK: a spot where you see less far for 3 s; it sucks
    // at you (a soft pull).
    public static class Pluisspook extends Z11Wezen {
        private Vec3 plek = Vec3.ZERO;
        private int wolkT;
        private Vec3 wolk = Vec3.ZERO;

        public Pluisspook(EntityType<? extends Monster> type, Level level) {
            super(type, level);
            setNoGravity(true);
        }

        @Override
        public String naam() {
            return "pluisspook";
        }

        @Override
        protected double hpBasis() {
            return 26;
        }

        @Override
        protected double klapBasis() {
            return 5.8;
        }

        @Override
        protected double bereikSpeciaal() {
            return 10;
        }

        @Override
        public void begin(ServerLevel sl, LivingEntity d) {
            plek = voetVan(d);
            laden = 24;
            speel("puf");
            Z10Vfx.cirkel(sl, plek, 2.6, 24, Z10Vfx.PAARS);
        }

        @Override
        protected void doe(ServerLevel sl) {
            wolk = plek;
            wolkT = 60;
            sl.playSound(null, plek.x, plek.y, plek.z, SoundEvents.WOOL_BREAK, SoundSource.HOSTILE, 1.4f, 0.6f);
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            double grondY = grond(position());   // (it floats a block above the floor)
            setDeltaMovement(getDeltaMovement().x, (grondY + 1.0 - getY()) * 0.1, getDeltaMovement().z);
            if (wolkT > 0) {
                wolkT--;
                if (wolkT % 4 == 0) {
                    sl.sendParticles(new DustParticleOptions(0xB8B6BE, 2.2f), wolk.x, wolk.y + 1, wolk.z, 6, 1.4, 0.8, 1.4, 0);
                }
                if (wolkT % 10 == 0) {
                    for (Player p : rond(wolk, 2.6)) {
                        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
                    }
                }
            }
            if (d instanceof Player p && tickCount % 10 == 0 && distanceTo(p) < 7 && distanceTo(p) > 2) {   // (it sucks: a soft pull)
                Vec3 r = position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(0.18);
                p.push(r.x, 0, r.z);
                p.hurtMarked = true;
            }
            super.gevecht(sl, d);
        }
    }

    // Posterschim (Grauwhoven, the Stempelpaleis; 96-98): PLAK: sticks a poster on you (3 s 10 % less damage, a friend hugs it off); LEUS:
    // the letters make a word on the floor (STIL: 2 s no skills; the letters glow 1.5 s first).
    public static class Posterschim extends Z11Wezen {
        private Vec3 plek = Vec3.ZERO;
        private boolean leus;
        @Nullable
        private LivingEntity doel;

        public Posterschim(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "posterschim";
        }

        @Override
        protected double hpBasis() {
            return 27;
        }

        @Override
        protected double klapBasis() {
            return 6.2;
        }

        @Override
        public void begin(ServerLevel sl, LivingEntity d) {
            leus = getRandom().nextBoolean() || distanceTo(d) > 4;
            doel = d;
            plek = voetVan(d);
            kijk(naar(d));
            if (leus) {
                laden = 30;
                speel("speciaal");
                Z10Vfx.cirkel(sl, plek, 2.4, 30, Z10Vfx.PAARS);
                zeg(sl, "leus");
            } else {
                laden = 16;
                speel("aanval");
                Z10Vfx.cirkel(sl, plek, 1.3, 16, Z10Vfx.ROOD);
            }
        }

        @Override
        protected double bereikSpeciaal() {
            return 8;
        }

        @Override
        protected void doe(ServerLevel sl) {
            if (leus) {
                sl.playSound(null, plek.x, plek.y, plek.z, SoundEvents.BOOK_PAGE_TURN, SoundSource.HOSTILE, 1.6f, 0.6f);
                for (Player p : rond(plek, 2.4)) {
                    if (p instanceof ServerPlayer sp) {
                        Z11Effecten.stil(sp, 40);
                    }
                }
                return;
            }
            sl.playSound(null, plek.x, plek.y, plek.z, SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1f, 1.4f);
            for (Player p : rond(plek, 1.3)) {
                klap(p, 0.7, Schade.Soort.MELEE, "plak");
                if (p instanceof ServerPlayer sp) {
                    Z11Effecten.plak(sp, "plak");
                }
            }
            doel = null;
        }
    }

    // Holhond (Grauwhoven, round the queue and the alleys; 96-98): APPORT: runs to the furthest player and drags him 4 blocks (a growl
    // 1 s first); barks VOLGENDE (a cone that pushes back).
    public static class Holhond extends Z11Wezen {
        private Vec3 richting = Vec3.ZERO;
        @Nullable
        private Player apport;
        private int sleur;

        public Holhond(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "holhond";
        }

        @Override
        protected double hpBasis() {
            return 29;
        }

        @Override
        protected double klapBasis() {
            return 6.4;
        }

        @Override
        protected double bereikSpeciaal() {
            return 14;
        }

        @Override
        public void begin(ServerLevel sl, LivingEntity d) {
            Player verst = null;
            double best = 9;
            for (Player p : spelersRond(position(), 14)) {
                if (magDoel(p) && p.distanceToSqr(this) > best) {
                    best = p.distanceToSqr(this);
                    verst = p;
                }
            }
            if (verst != null && getRandom().nextBoolean()) {
                apport = verst;
                laden = 20;
                kijk(naar(verst));
                sl.playSound(null, blockPosition(), SoundEvents.FOX_AGGRO, SoundSource.HOSTILE, 1.2f, 0.7f);
                Z10Vfx.cirkel(sl, voetVan(verst), 1.2, 20, Z10Vfx.ROOD);
            } else {
                apport = null;
                richting = naar(d);
                laden = 20;
                kijk(richting);
                speel("speciaal");
                Z10Vfx.kegel(sl, position(), richting, 5, 70, 20, Z10Vfx.PAARS);
            }
        }

        @Override
        protected void doe(ServerLevel sl) {
            if (apport != null) {
                if (apport.isAlive() && distanceTo(apport) < 16) {
                    snapTo(apport.getX(), apport.getY(), apport.getZ(), getYRot(), 0);
                    klap(apport, 0.9, Schade.Soort.MELEE, "apport");
                    sleur = 12;
                    zeg(sl, "woef");
                }
                return;
            }
            speel("puf");
            sl.playSound(null, blockPosition(), SoundEvents.FOX_SCREECH, SoundSource.HOSTILE, 1.6f, 0.6f);
            zeg(sl, "volgende");
            for (Player p : inKegel(richting, 5, 0.5)) {
                klap(p, 0.6, Schade.Soort.MELEE, "volgende");
                duw(p, position(), 1.1, 0.3);
            }
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (sleur > 0 && apport != null) {   // (drags him 4 blocks: towards its home)
                sleur--;
                Vec3 thuis = thuisDoel();
                Vec3 r = (thuis != null ? thuis : position().add(voor().scale(-4))).subtract(position()).multiply(1, 0, 1);
                if (r.lengthSqr() > 0.01) {
                    r = r.normalize().scale(0.33);
                    setDeltaMovement(r.x, getDeltaMovement().y, r.z);
                    apport.setDeltaMovement(r.x, apport.getDeltaMovement().y, r.z);
                    apport.hurtMarked = true;
                }
                if (sleur == 0) {
                    apport = null;
                }
                return;
            }
            super.gevecht(sl, d);
        }
    }

    // Holle Wachter (De Hongertrappen; 98-99): big, slow; SCHAALSLAG: a half circle (1.5 s); AFGIFTE: holds up his bowl: whoever stands in
    // front loses his speed for 2 s. Give him a gift from your Geefmandje and he lowers the bowl: 6 s double damage.
    public static class HolleWachter extends Z11Wezen {
        public static final int AFGIFTE = 3, ZAKT = 4;
        public static final double ZAKT_FACTOR = 2.0;
        private Vec3 richting = Vec3.ZERO;
        private boolean afgifte;
        private int afgifteT, zaktT;
        /** Tests. */
        public int gaven;

        public HolleWachter(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "holle_wachter";
        }

        @Override
        protected double hpBasis() {
            return 46;
        }

        @Override
        protected double klapBasis() {
            return 7.6;
        }

        @Override
        protected double xpGewicht() {
            return 1.4;
        }

        @Override
        protected double bereikSpeciaal() {
            return 6;
        }

        @Nullable
        @Override
        protected String houdingAnim(int houding) {
            return houding == AFGIFTE ? "afgifte" : houding == ZAKT ? "zakt" : super.houdingAnim(houding);
        }

        public boolean zakt() {
            return zaktT > 0;
        }

        @Override
        public void begin(ServerLevel sl, LivingEntity d) {
            richting = naar(d);
            kijk(richting);
            afgifte = getRandom().nextInt(3) == 0;
            if (afgifte) {
                zetHouding(AFGIFTE);
                afgifteT = 60;
                zeg(sl, "afgifte");
                Z10Vfx.kegel(sl, position(), richting, 5, 60, 60, Z10Vfx.PAARS);
                laden = -1;
                return;
            }
            laden = 30;
            speel("speciaal");
            Z10Vfx.kegel(sl, position(), richting, 4.5, 180, 30, Z10Vfx.ROOD);
        }

        @Override
        protected void doe(ServerLevel sl) {
            speel("aanval");
            sl.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.9f, 0.5f);
            for (Player p : inKegel(richting, 4.5, 0)) {
                klap(p, 1.3, Schade.Soort.MELEE, "schaalslag");
                duw(p, position(), 0.5, 0.2);
            }
        }

        /** A gift in his bowl: he lowers it (6 s double damage). */
        public boolean krijgGave(ServerPlayer p) {
            if (houding() != AFGIFTE || geplofd()) {
                return false;
            }
            if (Z11Geefmandje.neemIets(p, "bloem") == null) {
                p.sendOverlayMessage(Component.translatable(KEY + "geefmand.leeg").withStyle(ChatFormatting.GRAY));
                return false;
            }
            gaven++;
            afgifteT = 0;
            zaktT = 120;
            zetHouding(ZAKT);
            if (level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight(), getZ(), 4, 0.5, 0.3, 0.5, 0);
                sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.4f, 1.2f);
                zeg(sl, "zakt");
            }
            return true;
        }

        @Override
        protected InteractionResult mobInteract(Player player, InteractionHand hand) {
            if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && Z11Geefmandje.isMandje(p.getMainHandItem()) && houding() == AFGIFTE) {
                krijgGave(p);
                return InteractionResult.SUCCESS_SERVER;
            }
            return super.mobInteract(player, hand);
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (zaktT > 0) {
                getNavigation().stop();
                if (--zaktT == 0) {
                    zetHouding(0);
                }
                return;
            }
            if (afgifteT > 0) {
                getNavigation().stop();
                if (afgifteT % 10 == 0) {
                    for (Player p : inKegel(richting, 5, 0.5)) {
                        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 2, false, true));
                    }
                }
                if (--afgifteT == 0) {
                    zetHouding(0);
                }
                return;
            }
            super.gevecht(sl, d);
        }
    }
}
