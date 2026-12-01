package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern;

import java.util.List;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * A ride on an invisible seat along a line: the slide, the cable, the sneeze, the shoe catapult; or (one point, {@code speed} 0) just sitting
 * somewhere for a while. Sneak = off at once: you fall softly where you are (or stand on {@code uit}). At the end you stand on {@code eind}.
 */
public class Z9Rit extends Z9Taak {
    private final List<Vec3> lijn;
    private final double snelheid;
    private final Vec3 eind;
    private final float eindYaw;
    @Nullable
    private final Vec3 uit;
    private final int duur;
    @Nullable
    private ParticleOptions spoor;
    private Consumer<ServerPlayer> aangekomen = p -> {
    };
    private Consumer<ServerPlayer> elkeTik = p -> {
    };
    private Consumer<ServerPlayer> vroeg = p -> {
    };
    @Nullable
    private Z9Ding stoel;
    private double af;
    private final double lengte;

    /**
     * @param snelheid blocks per tick along {@code lijn}; 0 = sit on its first point for {@code duur} ticks
     * @param uit      where somebody stands who gets off early (null: where he is, falling softly)
     */
    public Z9Rit(String spel, List<Vec3> lijn, double snelheid, int duur, Vec3 eind, float eindYaw, @Nullable Vec3 uit) {
        super(spel, midden(lijn), straal(lijn));
        this.lijn = lijn;
        this.snelheid = snelheid;
        this.duur = duur;
        this.eind = eind;
        this.eindYaw = eindYaw;
        this.uit = uit;
        double l = 0;
        for (int i = 1; i < lijn.size(); i++) {
            l += lijn.get(i).distanceTo(lijn.get(i - 1));
        }
        this.lengte = l;
    }

    public Z9Rit spoor(ParticleOptions o) {
        spoor = o;
        return this;
    }

    public Z9Rit aangekomen(Consumer<ServerPlayer> c) {
        aangekomen = c;
        return this;
    }

    public Z9Rit elkeTik(Consumer<ServerPlayer> c) {
        elkeTik = c;
        return this;
    }

    /** Got off early. */
    public Z9Rit vroeg(Consumer<ServerPlayer> c) {
        vroeg = c;
        return this;
    }

    private static Vec3 midden(List<Vec3> l) {
        Vec3 s = Vec3.ZERO;
        for (Vec3 v : l) {
            s = s.add(v);
        }
        return s.scale(1.0 / l.size());
    }

    private static double straal(List<Vec3> l) {
        Vec3 m = midden(l);
        double r = 0;
        for (Vec3 v : l) {
            r = Math.max(r, v.distanceTo(m));
        }
        return r + 24;
    }

    public double lengte() {
        return lengte;
    }

    public int tikken() {
        return tik;
    }

    /** The point {@code d} blocks along the line. */
    public Vec3 punt(double d) {
        for (int i = 1; i < lijn.size(); i++) {
            double s = lijn.get(i).distanceTo(lijn.get(i - 1));
            if (d <= s) {
                return lijn.get(i - 1).lerp(lijn.get(i), s < 1e-6 ? 0 : d / s);
            }
            d -= s;
        }
        return lijn.get(lijn.size() - 1);
    }

    @Override
    protected void begin(ServerPlayer p) {
        Vec3 v = lijn.get(0);
        float yaw = lijn.size() > 1 ? kijk(lijn.get(0), lijn.get(1)) : eindYaw;
        stoel = Z9Ding.maak(level(p), Z9Ding.Soort.ZIT, 0, v, yaw, null);
        if (stoel == null) {
            throw new IllegalStateException("no seat");
        }
        stoel.leven = 20 * 60 * 10;
        stoel.uitstap(uit);
        p.stopRiding();
        p.setYRot(yaw);
        if (!p.startRiding(stoel, true, true)) {
            throw new IllegalStateException("can't sit");
        }
    }

    static float kijk(Vec3 van, Vec3 naar) {
        return (float) Math.toDegrees(Math.atan2(-(naar.x - van.x), naar.z - van.z));
    }

    @Override
    protected boolean stap(ServerPlayer p) {
        if (stoel == null || stoel.isRemoved() || p.getVehicle() != stoel) {
            Z9Taak.stop(p, Z9Stop.ZELF);
            return false;
        }
        p.resetFallDistance();
        if (snelheid <= 0) {
            elkeTik.accept(p);
            return tik >= duur;
        }
        double v = snelheid * Math.min(1, 0.25 + tik / 20.0);     // (a soft start)
        af = Math.min(lengte, af + v);
        Vec3 w = punt(af);
        if (w.distanceToSqr(stoel.position()) > 1e-6) {
            stoel.setYRot(kijk(stoel.position(), w));
        }
        stoel.zet(w);
        if (spoor != null && tik % 2 == 0) {
            level(p).sendParticles(spoor, w.x, w.y + 0.3, w.z, 1, 0.2, 0.1, 0.2, 0.01);
        }
        elkeTik.accept(p);
        return af >= lengte - 1e-3;
    }

    @Override
    protected void klaar(ServerPlayer p, Z9Stop r) {
        boolean zat = stoel != null && p.getVehicle() == stoel;
        if (zat) {
            stoel.uitstap(null);
            p.stopRiding();
        }
        if (stoel != null) {
            stoel.discard();
        }
        zacht(p, 200);
        if (r == Z9Stop.KLAAR) {
            zetNeer(p, eind, eindYaw);
            aangekomen.accept(p);
        } else if (r == Z9Stop.UITGELOGD || r == Z9Stop.SERVER || r == Z9Stop.FOUT) {
            zetNeer(p, eind, eindYaw);      // (never log out half-way in the air)
        } else if (r == Z9Stop.ZELF) {
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 100, 0, false, false));
            vroeg.accept(p);
        }
    }

    /** A line through the air from a to b, {@code hoog} blocks above the higher end half-way. */
    public static List<Vec3> boog(Vec3 a, Vec3 b, double hoog) {
        java.util.List<Vec3> l = new java.util.ArrayList<>();
        int n = 24;
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n;
            l.add(new Vec3(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t + 4 * hoog * t * (1 - t), a.z + (b.z - a.z) * t));
        }
        return l;
    }
}
