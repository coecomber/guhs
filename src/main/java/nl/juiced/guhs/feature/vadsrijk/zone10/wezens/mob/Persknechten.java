package nl.juiced.guhs.feature.vadsrijk.zone10.wezens.mob;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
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
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.Z10Vfx;

/**
 * The Persknechten (SPELEN10 1.2): Mika's in grey overalls with a little press-thumb mitten and a stamp helmet; four kinds on one model
 * with other things in their hand. Mika's are never cheered up: beaten they flee in a puff of smoke ({@link Z10Wezen.Afloop#KNECHT}).
 */
public final class Persknechten {
    /** Stamped AFGEKEURD: until this game time the player does 10 % less damage (a friend's hug takes it off). */
    public static final Map<UUID, Long> AFGEKEURD = new ConcurrentHashMap<>();
    public static final int AFGEKEURD_TICKS = 60;
    public static final double AFGEKEURD_FACTOR = 0.9;

    private Persknechten() {
    }

    public static boolean afgekeurd(Player p) {
        Long tot = AFGEKEURD.get(p.getUUID());
        return tot != null && tot > p.level().getGameTime();
    }

    /** A friend hugs the stamp off (right-click on the player). */
    public static boolean knuffel(ServerPlayer wie, ServerPlayer gestempeld) {
        if (wie == gestempeld || !afgekeurd(gestempeld)) {
            return false;
        }
        AFGEKEURD.remove(gestempeld.getUUID());
        gestempeld.sendOverlayMessage(Component.translatable(Z10Wezen.KEY + "stempel.weg", wie.getDisplayName()).withStyle(ChatFormatting.GREEN));
        if (gestempeld.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HEART, gestempeld.getX(), gestempeld.getY() + 1.9, gestempeld.getZ(), 4, 0.4, 0.2, 0.4, 0);
        }
        return true;
    }

    /** The base of the four: the Mika ending, and the drill crew of hall 5 is gone for whoever coloured it back. */
    public abstract static class Knecht extends Z10Wezen {
        protected Vec3 plek = Vec3.ZERO, richting = Vec3.ZERO;
        protected int speciaal = 80;
        /** Gametests. */
        public int gedaan;

        protected Knecht(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public Afloop afloop() {
            return Afloop.KNECHT;
        }

        @Override
        protected double hpBasis() {
            return 34;
        }

        @Override
        protected double klapBasis() {
            return 6.3;
        }

        @Override
        protected SoundEvent piepGeluid() {
            return SoundEvents.ARMOR_EQUIP_IRON.value();
        }

        @Override
        public float getVoicePitch() {
            return 0.8f;
        }

        /** What it does when its wind-up runs out. */
        protected abstract void doe(ServerLevel sl);

        /** It starts its special on this target (dev/tests too). */
        public abstract void begin(ServerLevel sl, LivingEntity d);

        protected int pauzeNa() {
            return 120 + getRandom().nextInt(40);
        }

        protected double bereikSpeciaal() {
            return 7;
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (laden > 0) {
                if (--laden == 0) {
                    gedaan++;
                    doe(sl);
                }
                return;
            }
            if (d != null && --speciaal <= 0 && distanceTo(d) < bereikSpeciaal()) {
                speciaal = pauzeNa();
                begin(sl, d);
            }
        }
    }

    // Persknecht (the presser): DRUK, a slam from above (circle, 1 s); who is hit walks slower for 2 s ("flattened").
    public static class Persknecht extends Knecht {
        public Persknecht(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "persknecht";
        }

        @Override
        public void begin(ServerLevel sl, LivingEntity d) {
            plek = voetVan(d);
            laden = 20;
            kijk(naar(d));
            speel("speciaal");
            Z10Vfx.cirkel(sl, plek, 1.8, 20, Z10Vfx.ROOD);
        }

        @Override
        protected double bereikSpeciaal() {
            return 4.5;
        }

        @Override
        protected void doe(ServerLevel sl) {
            speel("aanval");
            Z10Vfx.stof(sl, plek, 1.8, 10);
            sl.playSound(null, plek.x, plek.y, plek.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.8f, 0.7f);
            for (Player p : rond(plek, 1.8)) {
                klap(p, 1.1, Schade.Soort.MELEE, "druk");
                p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1, false, true));
                zeg(sl, "plat");
            }
        }
    }

    // Persknecht-Stoker: throws hot briquettes (an arc with a shadow); a warm spot stays for 3 s.
    public static class Stoker extends Knecht {
        private int warmT;
        private Vec3 warm = Vec3.ZERO;

        public Stoker(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "persknecht_stoker";
        }

        @Override
        protected double bereikSpeciaal() {
            return 10;
        }

        @Override
        public void begin(ServerLevel sl, LivingEntity d) {
            plek = voetVan(d);
            laden = 24;
            kijk(naar(d));
            speel("speciaal");
            Z10Vfx.cirkel(sl, plek, 1.6, 24, Z10Vfx.ORANJE);
            Z10Vfx.boog(sl, position().add(0, 1.6, 0), plek, 2.4, Z10Vfx.ORANJE);
        }

        @Override
        protected void doe(ServerLevel sl) {
            Z10Vfx.lava(sl, plek, 1.4);
            sl.playSound(null, plek.x, plek.y, plek.z, SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1f, 0.9f);
            for (Player p : rond(plek, 1.6)) {
                klap(p, 0.9, Schade.Soort.MAGIE, "briket");
            }
            warm = plek;
            warmT = 60;
        }

        @Override
        protected void gevecht(ServerLevel sl, @Nullable LivingEntity d) {
            if (warmT > 0) {
                warmT--;
                if (warmT % 5 == 0) {
                    sl.sendParticles(new DustParticleOptions(Z10Vfx.ORANJE, 1.2f), warm.x, warm.y + 0.15, warm.z, 3, 0.6, 0.05, 0.6, 0);
                }
                if (warmT % 20 == 0) {
                    for (Player p : rond(warm, 1.4)) {
                        klap(p, 0.12, Schade.Soort.MAGIE, "warm");
                    }
                }
            }
            super.gevecht(sl, d);
        }
    }

    // Persknecht-Stempelaar: stamps AFGEKEURD on you (3 s 10 % less damage); a friend takes it off with a hug.
    public static class Stempelaar extends Knecht {
        @Nullable
        private LivingEntity doel;

        public Stempelaar(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "persknecht_stempelaar";
        }

        @Override
        protected double bereikSpeciaal() {
            return 4;
        }

        @Override
        public void begin(ServerLevel sl, LivingEntity d) {
            doel = d;
            plek = voetVan(d);
            laden = 20;
            kijk(naar(d));
            speel("speciaal");
            Z10Vfx.cirkel(sl, plek, 1.4, 20, Z10Vfx.PAARS);
        }

        @Override
        protected void doe(ServerLevel sl) {
            sl.playSound(null, plek.x, plek.y, plek.z, SoundEvents.WOOD_HIT, SoundSource.HOSTILE, 1.4f, 0.6f);
            for (Player p : rond(plek, 1.4)) {
                klap(p, 0.6, Schade.Soort.MELEE, "stempel");
                AFGEKEURD.put(p.getUUID(), sl.getGameTime() + AFGEKEURD_TICKS);
                if (p instanceof ServerPlayer sp) {
                    sp.sendOverlayMessage(Component.translatable(KEY + "stempel").withStyle(ChatFormatting.RED));
                }
                sl.sendParticles(new DustParticleOptions(0xC02030, 1.4f), p.getX(), p.getY() + 1.9, p.getZ(), 10, 0.3, 0.1, 0.3, 0);
            }
            doel = null;
        }
    }

    // Boorknecht (only in hall 5 until hq06): a hand drill; turns a cone (1.5 s).
    public static class Boorknecht extends Knecht {
        public Boorknecht(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "boorknecht";
        }

        @Override
        protected double bereikSpeciaal() {
            return 5;
        }

        /** Whoever coloured hall 5 back (the Bergeshart pink again) does not see the drill crew any more. */
        @Override
        public boolean magDoel(Player p) {
            return !(p instanceof ServerPlayer sp) || !Z10Stand.vlag(sp, Z10Ids.VLAG_HART);
        }

        @Override
        public boolean broadcastToPlayer(ServerPlayer p) {
            return super.broadcastToPlayer(p) && magDoel(p);
        }

        @Override
        public void begin(ServerLevel sl, LivingEntity d) {
            richting = naar(d);
            laden = 30;
            kijk(richting);
            speel("speciaal");
            Z10Vfx.kegel(sl, position(), richting, 5, 60, 30, Z10Vfx.ROOD);
        }

        @Override
        protected void doe(ServerLevel sl) {
            speel("aanval");
            sl.playSound(null, blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.HOSTILE, 1.4f, 1.6f);
            for (Player p : inKegel(richting, 5, 0.5)) {
                if (magDoel(p)) {
                    klap(p, 1.2, Schade.Soort.MELEE, "handboor");
                    duw(p, 0.5, 0.2);
                }
            }
            for (int i = 1; i <= 5; i++) {
                Vec3 q = position().add(richting.scale(i)).add(0, 0.9, 0);
                sl.sendParticles(ParticleTypes.CRIT, q.x, q.y, q.z, 3, 0.2 * i, 0.3, 0.2 * i, 0.05);
            }
        }
    }
}
