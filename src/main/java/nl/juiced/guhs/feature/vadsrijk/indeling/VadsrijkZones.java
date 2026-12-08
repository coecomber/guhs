package nl.juiced.guhs.feature.vadsrijk.indeling;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * T-WERELD: THE world layout of Het Vadsrijk (wereldindeling W-3, guhs1100-avontuur/wereldindeling/WERELDINDELING.md). One
 * offset per zone, so every slice can keep placing things in the zone's own LOCAL coordinates:
 * <pre>
 *   world = local + (DX, DZ)          (y is never shifted)
 * </pre>
 * <ul>
 * <li><b>Knuffelkamp</b>: local = the old camp coordinates (island around (0, 1000), arrival (0, 65, 1130)); {@link #KAMP_DX}.</li>
 * <li><b>Zone 1 Zwamzoet</b>: did not move; local = world.</li>
 * <li><b>Zone 2 De Splinterpieken</b>: local = the old zone-2 coordinates (Kandijkom (0, -2400), tools/vadsrijk/zone2/plan.py);
 * {@link #Z2_DX}/{@link #Z2_DZ}.</li>
 * <li><b>Zone 3 De Schemerwortel</b>: local = relative to the trunk axis (tools/vadsrijk/zone3/plan3.py "rel");
 * {@link #Z3_DX}/{@link #Z3_DZ} = the trunk (1404, -576).</li>
 * <li><b>Zone 4 De Lampionkust / zone 5 Hoogvads</b>: new zones, local = world (offset 0); only their boxes live here.</li>
 * </ul>
 * The same numbers are in tools/vadsrijk/indeling.py (the map generators). Change BOTH (and regenerate the map) to move a zone.
 */
public final class VadsrijkZones {
    private VadsrijkZones() {
    }

    // ------------------------------------------------------------------------------------------------ offsets (world = local + d)
    public static final int KAMP_DX = -384, KAMP_DZ = 0;
    public static final int Z1_DX = 0, Z1_DZ = 0;
    public static final int Z2_DX = 704, Z2_DZ = 1344;
    public static final int Z3_DX = 1404, Z3_DZ = -576;
    public static final int Z4_DX = 0, Z4_DZ = 0;
    public static final int Z5_DX = 0, Z5_DZ = 0;
    public static final int Z6_DX = 0, Z6_DZ = 0;   // U-Z6WERELD
    /** Zone 7 Vadswatt: local = relative to De Grote Vadscentrale (tools/vadsrijk/zone7/plan7.py DX/DZ). */
    public static final int Z7_DX = 3840, Z7_DZ = -1920;   // continent layout (schets3): was -1472, 448 north

    /** Zone 8 Het Ridderrijk: local = world. */
    public static final int Z8_DX = 0, Z8_DZ = 0;
    /** Zone 9 Het Opengeslagen Boek: local = world. */
    public static final int Z9_DX = 0, Z9_DZ = 0;
    /** Zone 10 De Holle Berg: local = world. */
    public static final int Z10_DX = 0, Z10_DZ = 0;
    /** Zone 11 Het Keizerrijk: local = world. */
    public static final int Z11_DX = 0, Z11_DZ = 0;

    /** The zones of the island sea (zone 1-5) and the mainland (zone 6, U-Z6WERELD; zone 7 Vadswatt; zone 8 Het Ridderrijk). */
    public enum Zone {
        KAMP("kamp", KAMP_DX, KAMP_DZ, -512, 832, -193, 1215),
        Z1("z1", Z1_DX, Z1_DZ, -704, -704, 767, 639),
        Z2("z2", Z2_DX, Z2_DZ, 384, -1472, 1023, -769),
        Z3("z3", Z3_DX, Z3_DZ, 1024, -1024, 1727, -129),
        Z4("z4", Z4_DX, Z4_DZ, 1728, -768, 2559, -257),
        Z5("z5", Z5_DX, Z5_DZ, 2432, -768, 3199, -257),
        /** U-Z6WERELD: Het Zijdeland, the first part of the mainland (zone box x 3280..4180, z -1060..-460 + a coast margin). */
        Z6("z6", Z6_DX, Z6_DZ, 3264, -1152, 4287, -385),
        /**
         * Zone 7 Vadswatt (Het Vadswattse Land) on the mainland, ~450 blocks north of the Zijdeland (continent layout, the land in
         * between is the continent's). The zone gate box = its map tiles x 3520..4479, z -2496..-1601.
         */
        Z7("z7", Z7_DX, Z7_DZ, 3520, -2496, 4479, -1601),
        /** Zone 8 Het Ridderrijk (z8-contract): tiles tx 71..90, tz -13..1. Its north edge stops short of the Paradise ring's tiles (tz <= -14). */
        Z8("z8", Z8_DX, Z8_DZ, 4544, -832, 5823, 127),
        /** Zone 9 Het Opengeslagen Boek (z9-contract): tiles tx 87..98, tz -26..-14, against zone 8's north edge. */
        Z9("z9", Z9_DX, Z9_DZ, 5568, -1664, 6335, -833),
        /**
         * Zone 10 De Holle Berg (z10-contract): tiles tx 73..90, tz -58..-34 (BOUWPLAN10 1.1: the massif + 40). Its north-east corner
         * overlaps the Keizerzone placeholder, which stays forbidden ({@code VastelandVorm.verboden}) until zone 11 moves it.
         */
        Z10("z10", Z10_DX, Z10_DZ, 4672, -3712, 5823, -2113),
        /**
         * Zone 11 Het Keizerrijk (z11-contract): tiles tx 85..106, tz -63..-40 (BOUWPLAN11 1.1). Its tiles tx 85..90 overlap zone 10's box:
         * there zone 11 is only the Keizerrijk itself ({@code VastelandVorm.inKeizer}; De Uitmond, Kaarsvet's cellar, the square outside De
         * Grenspoort and the east flank stay zone 10). Use {@link #zoneVan}, never {@code Z11.inVak} alone, for "is this zone 11".
         */
        Z11("z11", Z11_DX, Z11_DZ, 5440, -4032, 6847, -2497);

        public final String id;
        public final int dx, dz;
        /** The tile box (inclusive world blocks): the zone's own map tiles. Never visible in game. */
        public final int minX, minZ, maxX, maxZ;

        Zone(String id, int dx, int dz, int minX, int minZ, int maxX, int maxZ) {
            this.id = id;
            this.dx = dx;
            this.dz = dz;
            this.minX = minX;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxZ = maxZ;
        }

        public boolean inVak(double x, double z) {
            return x >= minX && x < maxX + 1 && z >= minZ && z < maxZ + 1;
        }

        /** local -> world. */
        public BlockPos wereld(int x, int y, int z) {
            return new BlockPos(x + dx, y, z + dz);
        }

        public Vec3 wereld(double x, double y, double z) {
            return new Vec3(x + dx, y, z + dz);
        }

        /** world -> local. */
        public BlockPos lokaal(BlockPos p) {
            return p.offset(-dx, 0, -dz);
        }
    }

    /** Zone 5 floats above the east end of zone 4: in the shared tile columns, at/above this y it is zone 5. */
    public static final int Z5_VANAF_Y = 150;

    // ------------------------------------------------------------------------------------------------ land boxes (content, W-3 §2)
    /** Land (content) boxes after the shift: minX, minZ, maxX, maxZ. The coast runs out naturally inside these. */
    public static final int[] LAND_KAMP = {-488, 886, -258, 1106};
    public static final int[] LAND_Z1 = {-640, -650, 640, 650};
    public static final int[] LAND_Z2 = {434, -1436, 974, -806};
    public static final int[] LAND_Z3 = {1166, -897, 1725, -338};
    public static final int[] LAND_Z4 = {1740, -716, 2540, -266};
    public static final int[] LAND_Z5 = {2440, -660, 3150, -380};
    public static final int[] LAND_Z6 = {3280, -1060, 4180, -460};   // U-Z6WERELD
    public static final int[] LAND_Z7 = {3520, -2478, 4479, -1601};   // zone 7 Vadswatt (relocated)
    public static final int[] LAND_Z8 = {4544, -832, 5823, 127};   // zone 8 Het Ridderrijk
    public static final int[] LAND_Z9 = {5568, -1664, 6335, -833};   // zone 9 Het Opengeslagen Boek
    public static final int[] LAND_Z10 = {4672, -3712, 5823, -2113};   // zone 10 De Holle Berg
    public static final int[] LAND_Z11 = {5440, -4032, 6847, -2497};   // zone 11 Het Keizerrijk (tx 85..106 x tz -63..-40; overlaps zone 10: zoneVan)

    // ------------------------------------------------------------------------------------------------ helpers
    /** The zone whose tile box holds x/z (zone 4 wins the zone-4/5 overlap: use {@link #zoneVan(double, double, double)}). */
    @Nullable
    public static Zone zoneVan(double x, double z) {
        if (Zone.Z11.inVak(x, z) && (!Zone.Z10.inVak(x, z) || VastelandVorm.inKeizer(x, z))) {
            return Zone.Z11;   // z11: in the columns shared with zone 10 only the Keizerrijk itself
        }
        for (Zone zo : Zone.values()) {
            if (zo != Zone.Z5 && zo != Zone.Z11 && zo.inVak(x, z)) {
                return zo;
            }
        }
        return Zone.Z5.inVak(x, z) ? Zone.Z5 : null;
    }

    /** The zone at x/y/z: in the zone-4/5 overlap, zone 5 from {@link #Z5_VANAF_Y} up. */
    @Nullable
    public static Zone zoneVan(double x, double y, double z) {
        if (y >= Z5_VANAF_Y && Zone.Z5.inVak(x, z)) {
            return Zone.Z5;
        }
        return zoneVan(x, z);
    }

    /** 1 inside the zone's tile box, fading linearly to 0 at {@code fade} blocks outside it (skies, ambience). */
    public static float nabij(Zone zo, double x, double z, double fade) {
        double dx = Math.max(Math.max(zo.minX - x, x - (zo.maxX + 1)), 0), dz = Math.max(Math.max(zo.minZ - z, z - (zo.maxZ + 1)), 0);
        return (float) Math.max(0, Math.min(1, 1 - Math.hypot(dx, dz) / fade));
    }

    public static boolean in(Zone zo, double x, double z) {
        return zo.inVak(x, z);
    }

    public static boolean inKamp(double x, double z) {
        return Zone.KAMP.inVak(x, z);
    }

    public static boolean inZone1(double x, double z) {
        return Zone.Z1.inVak(x, z);
    }

    public static boolean inZone2(double x, double z) {
        return Zone.Z2.inVak(x, z);
    }

    public static boolean inZone3(double x, double z) {
        return Zone.Z3.inVak(x, z);
    }

    public static boolean inZone4(double x, double z) {
        return Zone.Z4.inVak(x, z);
    }

    public static boolean inZone6(double x, double z) {   // U-Z6WERELD
        return Zone.Z6.inVak(x, z);
    }

    public static boolean inZone7(double x, double z) {   // zone 7 Vadswatt
        return Zone.Z7.inVak(x, z);
    }

    public static boolean inZone8(double x, double z) {   // zone 8 Het Ridderrijk
        return Zone.Z8.inVak(x, z);
    }

    public static boolean inZone9(double x, double z) {   // zone 9 Het Opengeslagen Boek
        return Zone.Z9.inVak(x, z);
    }

    public static boolean inZone10(double x, double z) {   // zone 10 De Holle Berg
        return Zone.Z10.inVak(x, z);
    }

    /** Zone 11 Het Keizerrijk: its box, and in the columns shared with zone 10 only the Keizerrijk itself (= {@link #zoneVan} is Z11). */
    public static boolean inZone11(double x, double z) {
        return Zone.Z11.inVak(x, z) && (!Zone.Z10.inVak(x, z) || VastelandVorm.inKeizer(x, z));
    }

    /** Old camp coordinates -> world. */
    public static BlockPos kamp(int x, int y, int z) {
        return new BlockPos(x + KAMP_DX, y, z + KAMP_DZ);
    }

    public static Vec3 kampV(double x, double y, double z) {
        return new Vec3(x + KAMP_DX, y, z + KAMP_DZ);
    }

    /**
     * Line 0 (Knuffelkamp <-> De Haven, camera paths over the Zoete Zee): old coordinates bent west with the camp. Full camp shift
     * at z >= 860 (the island), none at z <= 500 (De Haven), linear between. Same formula as bouwsels.kamp_meng (the map).
     */
    public static Vec3 kampMeng(double x, double y, double z) {
        double m = Math.max(0, Math.min(1, (z - 500) / 360.0));
        return new Vec3(x + KAMP_DX * m, y, z + KAMP_DZ * m);
    }

    /** Old (local) zone-2 coordinates -> world. */
    public static BlockPos z2(int x, int y, int z) {
        return new BlockPos(x + Z2_DX, y, z + Z2_DZ);
    }

    public static Vec3 z2V(double x, double y, double z) {
        return new Vec3(x + Z2_DX, y, z + Z2_DZ);
    }

    /** Zone-3 trunk-relative coordinates -> world. */
    public static BlockPos z3(int x, int y, int z) {
        return new BlockPos(x + Z3_DX, y, z + Z3_DZ);
    }
}
