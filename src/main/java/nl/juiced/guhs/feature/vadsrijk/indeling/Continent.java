package nl.juiced.guhs.feature.vadsrijk.indeling;

import net.minecraft.world.entity.Entity;

/**
 * Round 3 (Ronde 19, "Feedback test client 3"): is a spot on Het Grote Vasteland (the big continent: zone 6 and every later zone, the
 * no-man's-land, the pocket of zone 8's raid) rather than on the islands (camp, zones 1-5)? 3D zone lookup first
 * ({@link VadsrijkZones#zoneVan(double, double, double)}: zone 5 lies above zone 4), then the mainland box of {@link VastelandVorm}.
 * Used for the continent rules: every mount a flat +{@link #RIJDIER_BONUS} speed (+100 points of its speed %: 300 % becomes 400 %),
 * the Knuffelsprong (C) stores 2 charges.
 */
public final class Continent {
    /** Every mount on the continent: a FLAT +100 points of its speed % (0.1 = 100 % = walking speed), on top of its own terrain rules. */
    public static final double RIJDIER_BONUS = 0.10;
    /** The Knuffelsprong's charges on the continent (islands: 1). */
    public static final int SPRONG_LADINGEN = 2;

    private Continent() {
    }

    public static boolean op(double x, double y, double z) {
        VadsrijkZones.Zone zo = VadsrijkZones.zoneVan(x, y, z);
        if (zo != null) {
            return zo.ordinal() >= VadsrijkZones.Zone.Z6.ordinal();   // z8: every mainland zone, not a list (it failed silently for a new one)
        }
        return VastelandVorm.inGebied(x, z) || nl.juiced.guhs.feature.vadsrijk.zone8.raid.Z8RaidPlekken.in(x, y, z)
                || nl.juiced.guhs.feature.vadsrijk.zone10.raid.Z10RaidPlekken.in(x, y, z)   // z10: De Grote Pers
                || nl.juiced.guhs.feature.vadsrijk.zone10.kerker.Z10KerkerPlekken.inMijn(x, y, z)   // z10-kerker VERZOEK: De Diepe Mijn (copy off the map)
                || nl.juiced.guhs.feature.vadsrijk.zone11.raid.Z11RaidPlekken.in(x, y, z)   // z11: Het Hof van Nooitgenoeg
                || nl.juiced.guhs.feature.vadsrijk.zone11.finale.Z11FinalePlekken.in(x, y, z);   // z11: the solo finales
    }

    public static boolean op(Entity e) {
        return op(e.getX(), e.getY(), e.getZ());
    }
}
