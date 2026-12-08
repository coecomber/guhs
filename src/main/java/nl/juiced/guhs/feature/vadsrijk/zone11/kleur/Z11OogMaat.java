package nl.juiced.guhs.feature.vadsrijk.zone11.kleur;

import javax.annotation.Nullable;

import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;

/**
 * Zone 11 kleur: Het Oog, the second moon in every zone (BOUWPLAN11 5.1), and the Burcht far away, as pure math (the sky
 * {@code wereld.client.WereldLucht} draws it; the gametests read it).
 * <ul>
 * <li>Before the finale ({@code keizer_verslagen} off): grey, no face, bigger towards the east: islands 1-3 ~11, 4-5 ~13, 6-7 ~16, 8-9 ~20,
 * zone 10 ~26 (and faintly by day), zone 11 a quarter of the sky ({@link #KEIZERRIJK}) low in the north-east over the Burcht, day and night.</li>
 * <li>After: the pink guh moon with its face, ~11 everywhere, in zone 11 ~20 low over the full Schaal; it blinks once a night.</li>
 * <li>The size follows the zone the viewer stands in, smooth over 200 blocks ({@link #grootte}: the average over the spot and eight points 100
 * blocks round it).</li>
 * </ul>
 */
public final class Z11OogMaat {
    public static final float KEIZERRIJK = 60, KEIZERRIJK_ROZE = 20;
    /** Where the throne castle stands (the Burcht's far silhouette points there). */
    public static final double BURCHT_X = 6430, BURCHT_Z = -3700;

    private Z11OogMaat() {
    }

    /** The zone number at x/y/z (1..11; the camp and the islands their own number; unknown places 1). */
    public static int zone(double x, double y, double z) {
        if (Z11Ring.inZone(x, z) && !(VadsrijkZones.Zone.Z10.inVak(x, z) && x < 5700 && Z11Ring.r(x, z) > 950)) {
            return 11;
        }
        VadsrijkZones.Zone zo = VadsrijkZones.zoneVan(x, y, z);
        if (zo == null || zo == VadsrijkZones.Zone.KAMP) {
            return 1;
        }
        try {
            return Integer.parseInt(zo.id.substring(1));
        } catch (RuntimeException e) {
            return 1;
        }
    }

    /** The Oog's size (half width of its quad at distance ~100) in zone n. */
    public static float maat(int zone, boolean keizer) {
        if (keizer) {
            return zone >= 11 ? KEIZERRIJK_ROZE : 11;
        }
        return switch (zone) {
            case 1, 2, 3 -> 11;
            case 4, 5 -> 13;
            case 6, 7 -> 16;
            case 8, 9 -> 20;
            case 10 -> 26;
            default -> zone >= 11 ? KEIZERRIJK : 11;
        };
    }

    /** {size, share of zone 11 (0..1), share of zone >= 10 (0..1)} round x/z: smooth over ~200 blocks. */
    public static float[] grootte(double x, double y, double z, boolean keizer) {
        float som = 0, elf = 0, tien = 0;
        int n = 0;
        for (int i = -1; i < 8; i++) {
            double px = x, pz = z;
            if (i >= 0) {
                double a = Math.PI * 2 * i / 8;
                px += Math.cos(a) * 100;
                pz += Math.sin(a) * 100;
            }
            int zo = zone(px, y, pz);
            int gewicht = i < 0 ? 2 : 1;
            som += maat(zo, keizer) * gewicht;
            elf += (zo >= 11 ? 1 : 0) * gewicht;
            tien += (zo >= 10 ? 1 : 0) * gewicht;
            n += gewicht;
        }
        return new float[] {som / n, elf / n, tien / n};
    }

    /**
     * The Burcht on the horizon from far away (VERTE_PLEK): {azimuth (0 = north, clockwise), half width, height (both in blocks at distance
     * 90), alpha}, or null when it is not drawn (closer than ~250: the real build; behind it in the east; past ~3400 in the haze).
     */
    @Nullable
    public static float[] burcht(double x, double y, double z) {
        double dx = BURCHT_X - x, dz = BURCHT_Z - z, d = Math.hypot(dx, dz);
        if (d < 250 || d > 3400 || x > BURCHT_X + 120) {
            return null;
        }
        float dichtbij = glad((float) ((d - 250) / 130)), ver = 1 - glad((float) ((d - 2600) / 800));
        float alfa = dichtbij * ver;
        if (alfa <= 0.01f) {
            return null;
        }
        float az = (float) Math.toDegrees(Math.atan2(dx, -dz));
        float hw = (float) Math.min(60, 90 * 170 / d), hh = (float) Math.max(2, Math.min(70, 90 * (310 - y) / d));
        return new float[] {az < 0 ? az + 360 : az, hw, hh, alfa};
    }

    /** The direction (azimuth, degrees) from x/z towards the Burcht; near it simply north-east. */
    public static float naarBurcht(double x, double z) {
        double dx = BURCHT_X - x, dz = BURCHT_Z - z;
        if (Math.hypot(dx, dz) < 220) {
            return 40;
        }
        float az = (float) Math.toDegrees(Math.atan2(dx, -dz));
        return az < 0 ? az + 360 : az;
    }

    /** After the finale it blinks once a night: is it blinking at this time of day (0..24000) on day n? 0..1 = how shut. */
    public static float knipper(long dag, long tijd) {
        long moment = 14500 + Math.floorMod(dag * 7919L, 7000L);
        long d = tijd - moment;
        if (d < 0 || d >= 8) {
            return 0;
        }
        return (float) Math.sin(Math.PI * d / 8.0);
    }

    private static float glad(float f) {
        f = Math.max(0, Math.min(1, f));
        return f * f * (3 - 2 * f);
    }
}
