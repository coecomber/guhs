package nl.juiced.guhs.feature.vadsrijk.zone7.wezens.mob;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
 * The unruly automatons (Ronde 7): wind-up copper guh robots that ran wild in the silence. Dull copper with a grumpy face and a
 * crooked key on the back; beaten they are "afgesteld" (set right): poef, pink steam, shiny copper, a happy face and pink glowing
 * eyes. They count as cheered up ({@code OPVROLIJK}).
 */
public final class Automaten {
    private Automaten() {
    }

    /** Held poses (RijkWezen.HOUDING). */
    public static final int STANDBEELD = 1, ONDER = 2;

    abstract static class Automaat extends Z7Wezen {
        protected int pauze = 70, laden = -1;

        Automaat(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }
    }

    // =====================================================================================================================
    // Automaat-Poetser: a cleaning robot with brushes for arms. Every ~6 s it spins: a red circle round it (0.8 s), brushes everywhere.
    // =====================================================================================================================
    public static class Poetser extends Automaat {
        public Poetser(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "automaat_poetser";
        }

        @Override
        protected double hpBasis() {
            return 32;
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
                speel("speciaal");
                for (Player p : spelersRond(position(), 3.2)) {
                    klap(p, 1.2, Schade.Soort.MELEE, "poetswervel");
                    Vec3 weg = p.position().subtract(position()).multiply(1, 0, 1);
                    if (weg.lengthSqr() > 0.01) {
                        weg = weg.normalize().scale(0.6);
                        p.push(weg.x, 0.25, weg.z);
                        p.hurtMarked = true;
                    }
                }
                sl.playSound(null, blockPosition(), SoundEvents.BRUSH_GENERIC, SoundSource.HOSTILE, 1.4f, 0.8f);
            } else if (laden <= 0 && geldig(d) && --pauze <= 0 && distanceTo(d) < 3.5) {
                pauze = 120 + getRandom().nextInt(30);
                laden = 16;
                Z7Vfx.cirkel(sl, position(), 3.2, 16, Z7Vfx.ROOD);
                mopper(sl);
            }
        }
    }

    // =====================================================================================================================
    // Automaat-Bezorger: a delivery robot on one wheel with a stack of parcels. Every ~5 s it throws a parcel (red circle 0.9 s),
    // then zooms at you.
    // =====================================================================================================================
    public static class Bezorger extends Automaat {
        private Vec3 plek;

        public Bezorger(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "automaat_bezorger";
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
        public double aggroBereik() {
            return 12;
        }

        @Override
        public String huisdier() {
            return "opwindmuisje";
        }

        @Override
        public double huisdierKans() {
            return 0.05;   // 1.12.5 (user, Luc): was 3% (1.12.2), 1% before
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
                Z7Vfx.stoom(sl, plek.add(0, 0.3, 0), 0.8);
                for (Player p : spelersRond(plek, 2.0)) {
                    klap(p, 1.1, Schade.Soort.AFSTAND, "pakketje");
                }
                sl.playSound(null, blockPosition(), SoundEvents.CHISELED_BOOKSHELF_PICKUP, SoundSource.HOSTILE, 1f, 0.8f);
                if (geldig(d) && onGround()) {
                    Vec3 r = d.position().subtract(position()).multiply(1, 0, 1);
                    if (r.lengthSqr() > 0.01) {
                        r = r.normalize();
                        setDeltaMovement(r.x * 0.9, 0.2, r.z * 0.9);
                    }
                }
            } else if (laden <= 0 && geldig(d) && --pauze <= 0 && distanceTo(d) < 10) {
                pauze = 100 + getRandom().nextInt(30);
                laden = 18;
                plek = voetVan(d);
                Z7Vfx.cirkel(sl, plek, 2.0, 18, Z7Vfx.ROOD);
                mopper(sl);
            }
        }
    }

    // =====================================================================================================================
    // Automaat-Oogster: a big harvest robot with scythe arms. Slow, tough. Every ~6 s a wide red cone (0.9 s): it mows.
    // =====================================================================================================================
    public static class Oogster extends Automaat {
        public Oogster(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "automaat_oogster";
        }

        @Override
        protected double hpBasis() {
            return 42;
        }

        @Override
        protected double klapBasis() {
            return 7.0;
        }

        @Override
        protected double xpGewicht() {
            return 1.25;
        }

        @Override
        public double aggroBereik() {
            return 8;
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
                Vec3 v = voor();
                for (Player p : spelersRond(position(), 4.6)) {
                    Vec3 r = p.position().subtract(position()).multiply(1, 0, 1);
                    if (r.lengthSqr() < 0.5 || r.normalize().dot(v) > 0.34) {
                        klap(p, 1.3, Schade.Soort.MELEE, "maaiwerk");
                    }
                }
                sl.playSound(null, blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.HOSTILE, 1.4f, 0.6f);
            } else if (laden <= 0 && geldig(d) && --pauze <= 0 && distanceTo(d) < 4.5) {
                pauze = 120 + getRandom().nextInt(30);
                laden = 18;
                lookAt(d, 360, 30);
                setYBodyRot(getYRot());
                Z7Vfx.kegel(sl, position(), voor(), 4.6, 140, 18, Z7Vfx.ROOD);
                mopper(sl);
            }
        }
    }

    // =====================================================================================================================
    // Automaat-Boor: a drill robot from the mine. It drills into the ground (only a spinning tip shows) and comes up under you:
    // a red circle (1 s) where it will burst out.
    // =====================================================================================================================
    public static class Boor extends Automaat {
        private Vec3 plek;

        public Boor(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "automaat_boor";
        }

        @Override
        protected double hpBasis() {
            return 38;
        }

        @Override
        protected double klapBasis() {
            return 6.8;
        }

        @Override
        protected String houdingAnim(int h) {
            return h == ONDER ? "onder" : null;
        }

        public boolean onder() {
            return houding() == ONDER;
        }

        @Override
        public void krijgSchade(double n, @javax.annotation.Nullable LivingEntity bron) {
            if (onder()) {
                return;   // (under the ground: wait until it comes up)
            }
            super.krijgSchade(n, bron);
        }

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide() || geplofd() || !(level() instanceof ServerLevel sl)) {
                return;
            }
            LivingEntity d = getTarget();
            if (onder()) {
                getNavigation().stop();
                setDeltaMovement(getDeltaMovement().multiply(0, 1, 0));
                if (tickCount % 4 == 0) {
                    Z7Vfx.koper(sl, position().add(0, 0.2, 0), 0.4);
                }
            }
            if (laden > 0 && --laden == 0) {
                setPos(plek.x, plek.y, plek.z);
                zetHouding(0);
                speel("speciaal");
                Z7Vfx.koper(sl, plek.add(0, 0.5, 0), 1.4);
                for (Player p : spelersRond(plek, 2.1)) {
                    klap(p, 1.4, Schade.Soort.MELEE, "boorstoot");
                    p.push(0, 0.5, 0);
                    p.hurtMarked = true;
                }
                sl.playSound(null, blockPosition(), SoundEvents.COPPER_BREAK, SoundSource.HOSTILE, 1.4f, 0.6f);
            } else if (laden <= 0 && geldig(d) && --pauze <= 0 && distanceTo(d) < 10 && onGround()) {
                pauze = 140 + getRandom().nextInt(30);
                laden = 24;
                zetHouding(ONDER);
                plek = voetVan(d);
                Z7Vfx.cirkel(sl, plek, 2.1, 24, Z7Vfx.ROOD);
                sl.playSound(null, blockPosition(), SoundEvents.GRAVEL_BREAK, SoundSource.HOSTILE, 1f, 0.6f);
            }
        }
    }

    // =====================================================================================================================
    // Automaat-Wachter: a night-watch automaton with a lantern head. Stands still as a statue until you come close; every ~6 s its
    // search light: a red strip (1 s), then a flash that stuns you briefly.
    // =====================================================================================================================
    public static class Wachter extends Automaat {
        private Vec3 van, naar;

        public Wachter(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "automaat_wachter";
        }

        @Override
        protected double hpBasis() {
            return 46;
        }

        @Override
        protected double klapBasis() {
            return 7.0;
        }

        @Override
        protected double xpGewicht() {
            return 1.3;
        }

        @Override
        public double aggroBereik() {
            return 6;
        }

        @Override
        protected String houdingAnim(int h) {
            return h == STANDBEELD ? "standbeeld" : null;
        }

        public boolean slaapt() {
            return houding() == STANDBEELD;
        }

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide() || geplofd() || !(level() instanceof ServerLevel sl)) {
                return;
            }
            LivingEntity d = getTarget();
            if (d == null && !slaapt() && tickCount % 60 == 0 && onGround() && getRandom().nextInt(3) == 0) {
                zetHouding(STANDBEELD);
            }
            if (slaapt()) {
                getNavigation().stop();
                setDeltaMovement(getDeltaMovement().multiply(0, 1, 0));
                if (geldig(d)) {
                    zetHouding(0);
                    Getallen.tekst(sl, getX(), getY() + getBbHeight() + 0.4, getZ(), Component.translatable("vadsrijk.z7wezens.wachter.wakker"), 0.8f);
                    sl.playSound(null, blockPosition(), SoundEvents.COPPER_BULB_TURN_ON, SoundSource.HOSTILE, 1.2f, 0.7f);
                }
                return;
            }
            if (laden > 0 && --laden == 0) {
                speel("glim");
                Z7Vfx.boog(sl, van.add(0, 1.4, 0), naar.add(0, 1, 0), 6);
                for (Player p : inStrook(van, naar, 1.8)) {
                    klap(p, 1.2, Schade.Soort.AFSTAND, "zoeklicht");
                    Statussen.geef(p, Status.VERDOOFD, 16, 1, this);
                }
                sl.playSound(null, blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 0.8f, 1.8f);
            } else if (laden <= 0 && geldig(d) && --pauze <= 0 && distanceTo(d) < 10) {
                pauze = 120 + getRandom().nextInt(30);
                laden = 20;
                lookAt(d, 360, 30);
                setYBodyRot(getYRot());
                van = position();
                naar = van.add(voor().scale(10));
                naar = new Vec3(naar.x, grond(naar), naar.z);
                Z7Vfx.lijn(sl, van, naar, 1.8, 20, Z7Vfx.ROOD);
            }
        }
    }

    // =====================================================================================================================
    // Stoomkever: a copper beetle that runs on steam. Every ~5 s a steam puff ahead (red cone 0.7 s); sometimes it rams along a
    // red strip.
    // =====================================================================================================================
    public static class Stoomkever extends Automaat {
        private int ram = -1, ramPauze = 160;
        private Vec3 van, naar;

        public Stoomkever(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public String naam() {
            return "stoomkever";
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
        public String huisdier() {
            return "stoomkikker";
        }

        @Override
        public double huisdierKans() {
            return 0.03;   // 1.12.2 (user): was 1%
        }

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide() || geplofd() || !(level() instanceof ServerLevel sl)) {
                return;
            }
            LivingEntity d = getTarget();
            if (ram > 0 && --ram == 0) {
                speel("ram");
                Vec3 eind = naar;
                for (Player p : inStrook(van, eind, 1.6)) {
                    klap(p, 1.2, Schade.Soort.MELEE, "kevertje_ram");
                }
                setPos(eind.x, eind.y, eind.z);
                Z7Vfx.stoom(sl, eind.add(0, 0.4, 0), 0.8);
                sl.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 1f, 1.5f);
                return;
            }
            if (laden > 0 && --laden == 0) {
                speel("puf");
                Vec3 v = voor();
                Z7Vfx.stoom(sl, position().add(v.scale(2)).add(0, 0.5, 0), 1.0);
                for (Player p : spelersRond(position(), 3.6)) {
                    Vec3 r = p.position().subtract(position()).multiply(1, 0, 1);
                    if (r.lengthSqr() < 0.5 || r.normalize().dot(v) > 0.5) {
                        klap(p, 1.1, Schade.Soort.AFSTAND, "stoomstoot");
                    }
                }
                sl.playSound(null, blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 0.8f, 1.6f);
            } else if (laden <= 0 && ram < 0 && geldig(d) && --ramPauze <= 0 && distanceTo(d) > 3 && distanceTo(d) < 8 && onGround()) {
                ramPauze = 200 + getRandom().nextInt(40);
                ram = 18;
                van = position();
                Vec3 r = d.position().subtract(van).multiply(1, 0, 1);
                naar = van.add(r.normalize().scale(Math.min(8, r.length() + 1)));
                naar = new Vec3(naar.x, grond(naar), naar.z);
                Z7Vfx.lijn(sl, van, naar, 1.6, 18, Z7Vfx.ROOD);
                mopper(sl);
            } else if (laden <= 0 && ram < 0 && geldig(d) && --pauze <= 0 && distanceTo(d) < 3.6) {
                pauze = 100 + getRandom().nextInt(30);
                laden = 14;
                lookAt(d, 360, 30);
                setYBodyRot(getYRot());
                Z7Vfx.kegel(sl, position(), voor(), 3.6, 60, 14, Z7Vfx.ROOD);
                mopper(sl);
            }
            if (ram > 0) {
                getNavigation().stop();
            }
        }
    }
}
