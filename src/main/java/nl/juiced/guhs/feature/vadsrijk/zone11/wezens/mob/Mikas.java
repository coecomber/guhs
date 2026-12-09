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
import nl.juiced.guhs.feature.vadsrijk.kern.Getallen;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.Z10Vfx;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.Z11Effecten;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.Z11Geefmandje;

/**
 * The Mika's of the Keizerrijk (SPELEN11 1.3): they flee in a puff of smoke when beaten ({@link Z11Wezen.Afloop#VLUCHT}). In freed land they
 * bow (Z11Wezen). All of them are named after nothing: they are the Keizer's crews.
 */
public final class Mikas {
    private Mikas() {
    }

    public abstract static class Mika extends Z11Wezen {
        protected Vec3 plek = Vec3.ZERO, richting = Vec3.ZERO;

        protected Mika(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public Afloop afloop() {
            return Afloop.VLUCHT;
        }

        @Override
        protected double hpBasis() {
            return 35;
        }

        @Override
        protected double klapBasis() {
            return 6.6;
        }

        @Override
        public float getVoicePitch() {
            return 0.8f;
        }
    }

    // Dorpsteller (land I): TEL: points his pencil; after three counts (1, 2, 3 above your head) a tap + 2 s slower ("geteld").
    public static class Dorpsteller extends Mika {
        @Nullable
        private LivingEntity geteld;
        private int tel;

        public Dorpsteller(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "dorpsteller";
        }

        @Override
        protected double bereikSpeciaal() {
            return 10;
        }

        @Override
        public void begin(ServerLevel sl, LivingEntity d) {
            geteld = d;
            tel = 0;
            laden = 60;
            kijk(naar(d));
            speel("speciaal");
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (laden > 0 && geteld != null && (60 - laden) % 20 == 0 && tel < 3) {
                tel++;
                Getallen.tekst(sl, geteld.getX(), geteld.getY() + geteld.getBbHeight() + 0.6, geteld.getZ(), Component.literal(String.valueOf(tel))
                        .withStyle(ChatFormatting.GOLD), 1.2f);
                sl.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.HOSTILE, 1f, 0.8f + tel * 0.2f);
            }
            super.gevecht(sl, d);
        }

        @Override
        protected void doe(ServerLevel sl) {
            if (geteld instanceof Player p && p.isAlive() && distanceTo(p) < 14 && magDoel(p)) {
                speel("aanval");
                klap(p, 1.0, Schade.Soort.MAGIE, "tel");
                p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1, false, true));
                Getallen.tekst(sl, p.getX(), p.getY() + p.getBbHeight() + 0.6, p.getZ(), Component.translatable(KEY + "geteld").withStyle(ChatFormatting.RED), 0.9f);
            }
            geteld = null;
        }
    }

    // Pompknecht (land II): swings a spanner as big as an oar (an arc, 1 s); turns a tap: a cloud of steam on a spot.
    public static class Pompknecht extends Mika {
        private boolean kraan;
        private int stoomT;
        private Vec3 stoom = Vec3.ZERO;

        public Pompknecht(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "pompknecht";
        }

        @Override
        protected double bereikSpeciaal() {
            return 8;
        }

        @Override
        public void begin(ServerLevel sl, LivingEntity d) {
            kraan = distanceTo(d) > 4 || getRandom().nextInt(3) == 0;
            if (kraan) {
                plek = voetVan(d);
                laden = 24;
                speel("puf");
                Z10Vfx.cirkel(sl, plek, 2.0, 24, Z10Vfx.ROOD);
            } else {
                richting = naar(d);
                laden = 20;
                kijk(richting);
                speel("speciaal");
                Z10Vfx.kegel(sl, position(), richting, 3.8, 110, 20, Z10Vfx.ROOD);
            }
        }

        @Override
        protected void doe(ServerLevel sl) {
            if (kraan) {
                stoom = plek;
                stoomT = 60;
                sl.playSound(null, plek.x, plek.y, plek.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 1.2f, 0.7f);
                return;
            }
            speel("aanval");
            sl.playSound(null, blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.HOSTILE, 0.8f, 1.2f);
            for (Player p : inKegel(richting, 3.8, 0.35)) {
                klap(p, 1.2, Schade.Soort.MELEE, "sleutel");
                duw(p, position(), 0.4, 0.2);
            }
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (stoomT > 0) {
                stoomT--;
                if (stoomT % 4 == 0) {
                    sl.sendParticles(ParticleTypes.CLOUD, stoom.x, stoom.y + 0.4, stoom.z, 4, 1.0, 0.4, 1.0, 0.02);
                }
                if (stoomT % 20 == 0) {
                    for (Player p : rond(stoom, 2.0)) {
                        klap(p, 0.25, Schade.Soort.MAGIE, "stoom");
                    }
                }
            }
            super.gevecht(sl, d);
        }
    }

    // Klerk (land III): FORMULIER: throws a pile of paper (an arc with a shadow).
    public static class Klerk extends Mika {
        public Klerk(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "klerk";
        }

        @Override
        protected double bereikSpeciaal() {
            return 11;
        }

        @Override
        public void begin(ServerLevel sl, LivingEntity d) {
            plek = voetVan(d);
            laden = 24;
            kijk(naar(d));
            speel("speciaal");
            Z10Vfx.cirkel(sl, plek, 1.8, 24, Z10Vfx.ROOD);
            Z10Vfx.boog(sl, position().add(0, 1.8, 0), plek, 2.6, 0xF2EEE0);
        }

        @Override
        protected void doe(ServerLevel sl) {
            sl.playSound(null, plek.x, plek.y, plek.z, SoundEvents.BOOK_PUT, SoundSource.HOSTILE, 1.4f, 0.8f);
            sl.sendParticles(new DustParticleOptions(0xF2EEE0, 1.6f), plek.x, plek.y + 0.5, plek.z, 20, 1.0, 0.4, 1.0, 0);
            for (Player p : rond(plek, 1.8)) {
                klap(p, 1.0, Schade.Soort.MAGIE, "formulier");
            }
        }
    }

    // Stempelaar (land III, a kind of Klerk): stamps AFGEKEURD on you (3 s 10 % less damage; a friend hugs it off).
    public static class Stempelaar extends Mika {
        public Stempelaar(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "stempelaar";
        }

        @Override
        protected double bereikSpeciaal() {
            return 4.5;
        }

        @Override
        public void begin(ServerLevel sl, LivingEntity d) {
            plek = voetVan(d);
            laden = 20;
            kijk(naar(d));
            speel("speciaal");
            Z10Vfx.cirkel(sl, plek, 1.4, 20, Z10Vfx.PAARS);
        }

        @Override
        protected void doe(ServerLevel sl) {
            speel("aanval");
            sl.playSound(null, plek.x, plek.y, plek.z, SoundEvents.WOOD_HIT, SoundSource.HOSTILE, 1.4f, 0.6f);
            for (Player p : rond(plek, 1.4)) {
                klap(p, 0.6, Schade.Soort.MELEE, "stempel");
                if (p instanceof ServerPlayer sp) {
                    Z11Effecten.plak(sp, "afgekeurd");
                }
                sl.sendParticles(new DustParticleOptions(0xC02030, 1.4f), p.getX(), p.getY() + 1.9, p.getZ(), 10, 0.3, 0.1, 0.3, 0);
            }
        }
    }

    // Grijper (land IV, the raid): GRIJPHAAK: a long line (1.5 s); whoever is hit is pulled 6 blocks towards him. Lay a gift in his hook
    // (right-click with the Geefmandje within 4 blocks): 6 s surprised (cannot grab, double damage). The tall thin figurant of zone 3.
    public static class Grijper extends Mika {
        public static final double VERBAASD_FACTOR = 2.0;
        private Vec3 van = Vec3.ZERO, tot = Vec3.ZERO;
        private int verbaasdT;
        /** Tests. */
        public int gaven;

        public Grijper(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "grijper";
        }

        @Override
        protected double hpBasis() {
            return 38;
        }

        @Override
        protected double bereikSpeciaal() {
            return 10;
        }

        public boolean verbaasd() {
            return verbaasdT > 0;
        }

        @Override
        public void begin(ServerLevel sl, LivingEntity d) {
            if (verbaasd()) {
                return;
            }
            van = position();
            tot = position().add(naar(d).scale(10));
            laden = 30;
            kijk(naar(d));
            speel("speciaal");
            Z10Vfx.lijn(sl, van, tot, 1.6, 30, Z10Vfx.ROOD);
        }

        @Override
        protected void doe(ServerLevel sl) {
            if (verbaasd()) {
                return;
            }
            speel("aanval");
            sl.playSound(null, blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 1.4f, 0.6f);
            for (Player p : inStrook(van, tot, 1.6)) {
                klap(p, 0.8, Schade.Soort.MELEE, "grijphaak");
                Vec3 r = position().subtract(p.position()).multiply(1, 0, 1);
                double l = Math.min(6, r.length() - 1);
                if (l > 0.5) {
                    Vec3 v = r.normalize().scale(l * 0.18);
                    p.push(v.x, 0.25, v.z);
                    p.hurtMarked = true;
                }
            }
        }

        /** A gift in his hook (tests too). */
        public boolean krijgGave(ServerPlayer p) {
            if (geplofd() || verbaasd() || p.distanceTo(this) > 4.5) {
                return false;
            }
            if (Z11Geefmandje.neemIets(p, "koekje") == null) {
                p.sendOverlayMessage(Component.translatable(KEY + "geefmand.leeg").withStyle(ChatFormatting.GRAY));
                return false;
            }
            gaven++;
            verbaasdT = 120;
            laden = -1;
            nl.juiced.guhs.feature.vadsrijk.npc.NpcApi.meld(p, "zone11", "volle_haak");   // z11-afwerking VERZOEK (wezens): hq15 doel 1 "a gift in eight hooks" had no sender
            getNavigation().stop();
            if (level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight(), getZ(), 3, 0.4, 0.3, 0.4, 0);
                zeg(sl, "grijper.he");
            }
            return true;
        }

        @Override
        protected InteractionResult mobInteract(Player player, InteractionHand hand) {
            if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && Z11Geefmandje.isMandje(p.getMainHandItem())) {
                krijgGave(p);
                return InteractionResult.SUCCESS_SERVER;
            }
            return super.mobInteract(player, hand);
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (verbaasdT > 0) {
                verbaasdT--;
                getNavigation().stop();
                if (verbaasdT % 10 == 0) {
                    sl.sendParticles(ParticleTypes.NOTE, getX(), getY() + getBbHeight() + 0.3, getZ(), 1, 0.2, 0.1, 0.2, 0.5);
                }
                return;
            }
            super.gevecht(sl, d);
        }

        @Override
        public boolean doHurtTarget(ServerLevel level, net.minecraft.world.entity.Entity target) {
            return !verbaasd() && super.doHurtTarget(level, target);
        }
    }
}
