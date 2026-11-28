package nl.juiced.guhs.feature.vadsrijk.zone7.raid;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.zone7.wereld.Z7WereldPlekken;

/**
 * Z7-RAID: the spots of De Wijstoren raid. The tower OUTSIDE (grey stepped octagon, horns, the pointing hand) is in the zone-7
 * tiles (bouw7.wijstoren); its south door is the raid door. The INSIDE is our own template
 * ({@code tools/vadsrijk/zone7/raid/wijstoren_binnen.py}, placed by {@link Z7RaidBouw}) in a pocket in the rock UNDER the tower,
 * stacked like the real tower: 0 De Stille Wachtzaal, 1 De Posterzaal, 2 De Omroepzaal, 3 Het Wijsplatform (with the Archief van
 * de Stilte as its landing). Everything inside is relative to {@link #anker()} (feet, middle of floor 1); the generator uses the
 * same numbers.
 * <ul>
 *   <li>The door: the spot {@code wijstoren} (Z7WereldPlekken, the stair foot in front of the south door) = {@link #buiten()};
 *       the door box covers the whole 5-wide doorway 2..5 blocks north of it.</li>
 *   <li>The pocket: centre (3748, 15, -1990) = right under the tower (tower centre = spot {@code wijstoren_omroep} - 4 x); the
 *       template reaches y 1..59, x -25..+34, z -25..+25 around it (the tower foot starts at y 60).</li>
 * </ul>
 */
public final class Z7RaidPlekken {
    public static final int VERDIEPINGEN = 3;
    public static final int VERDIEPING = 12;
    public static final int STRAAL = 21;
    public static final BlockPos TEMPLATE_MIN = new BlockPos(-25, -14, -25);
    /** Floor 0: the start circle (x, z, r) and the exit (x, z). */
    public static final int[] START = {-6, 0};
    public static final double START_R = 3.2;
    public static final int[] UITGANG = {-20, 0};
    /** Wall lamps per floor (waxed copper bulbs at radius {@link #LAMP_R}, height +5): the "light" language of the raid. */
    public static final int LAMPEN = 16;
    public static final double LAMP_R = 22.0;
    public static final int LAMP_Y = 5;
    /** Poster boards per floor (text displays on the inner wall). */
    public static final int POSTERS = 8;
    public static final double POSTER_R = 21.0;
    /** The eight horn spots on floor 2 (radius, height). */
    public static final double TOETER_R = 20.0;
    public static final int TOETER_Y = 3;
    /** The Wijsplatform's railing radius (the walkable roof ring runs on to {@link #STRAAL}). */
    public static final double PLATFORM_R = 15.0;

    /** Dev / gametests: fixed spots (null = the world). */
    @Nullable
    public static BlockPos testAnker, testPoort;

    private Z7RaidPlekken() {
    }

    private static BlockPos wereld(String id, int x, int y, int z) {
        BlockPos b = Z7WereldPlekken.plek(id);
        return b != null ? b : new BlockPos(x, y, z);
    }

    public static BlockPos anker() {
        if (testAnker != null) {
            return testAnker;
        }
        BlockPos o = wereld("wijstoren_omroep", 3752, 97, -1990);
        return new BlockPos(o.getX() - 4, 15, o.getZ());
    }

    /** The stair foot in front of the south door (= where you come out). */
    public static BlockPos poort() {
        return testPoort != null ? testPoort : wereld("wijstoren", 3748, 64, -1971);
    }

    /** The doorway: 5 wide (x -2..+2), from 2 to 6 blocks north of the stair foot, feet up to 6 above it. */
    public static boolean bijPoort(double x, double y, double z) {
        BlockPos d = poort();
        return x >= d.getX() - 2 && x < d.getX() + 3 && z >= d.getZ() - 6 && z < d.getZ() - 2 && y >= d.getY() + 0.5 && y < d.getY() + 6;
    }

    public static BlockPos buiten() {
        return poort();
    }

    public static int dy(int k) {
        return VERDIEPING * (k - 1);
    }

    public static BlockPos midden(int k) {
        return anker().offset(0, dy(k), 0);
    }

    /** The checkpoint of floor k: its landing east of the hall. */
    public static BlockPos landing(int k) {
        return anker().offset(25, dy(k), 1);
    }

    /** The "stiltezegel" gate of floor k (grey glass over flight A of its stair up): 6 blocks. */
    public static BlockPos[] poortBlokken(int k) {
        BlockPos a = anker();
        BlockPos[] l = new BlockPos[6];
        int i = 0;
        for (int x = 28; x <= 29; x++) {
            for (int y = 1; y <= 3; y++) {
                l[i++] = a.offset(x, dy(k) + y, 2);
            }
        }
        return l;
    }

    public static Vec3 start() {
        return Vec3.atBottomCenterOf(anker().offset(START[0], dy(0), START[1]));
    }

    public static BlockPos uitgang() {
        return anker().offset(UITGANG[0], dy(0), UITGANG[1]);
    }

    public static Vec3 ring(int k, double r, double hoek) {
        BlockPos m = midden(k);
        return new Vec3(m.getX() + 0.5 + Math.cos(hoek) * r, m.getY(), m.getZ() + 0.5 + Math.sin(hoek) * r);
    }

    /** Java's round = floor(x + 0.5); the generator uses the same (never Python's banker's round). */
    static int rond(double v) {
        return (int) Math.floor(v + 0.5);
    }

    public static double lampHoek(int i) {
        return i * Math.PI * 2 / LAMPEN + Math.PI / LAMPEN;
    }

    /** Wall lamp i of floor k. */
    public static BlockPos lamp(int k, int i) {
        double a = lampHoek(i);
        return anker().offset(rond(Math.cos(a) * LAMP_R), dy(k) + LAMP_Y, rond(Math.sin(a) * LAMP_R));
    }

    public static double posterHoek(int i) {
        return i * Math.PI * 2 / POSTERS + Math.PI / POSTERS;
    }

    /** Poster board i of floor k: the spot of the text display (in front of the wall, facing the middle). */
    public static Vec3 poster(int k, int i) {
        double a = posterHoek(i);
        BlockPos m = midden(k);
        return new Vec3(m.getX() + 0.5 + Math.cos(a) * POSTER_R, m.getY() + 2.6, m.getZ() + 0.5 + Math.sin(a) * POSTER_R);
    }

    public static double toeterHoek(int i) {
        return i * Math.PI * 2 / 8 + Math.PI / 8;
    }

    /** Horn i on floor 2 (feet of the horn entity). */
    public static Vec3 toeter(int i) {
        double a = toeterHoek(i);
        BlockPos m = midden(2);
        return new Vec3(m.getX() + 0.5 + Math.cos(a) * TOETER_R, m.getY() + TOETER_Y, m.getZ() + 0.5 + Math.sin(a) * TOETER_R);
    }

    public static boolean inToren(double x, double y, double z) {
        BlockPos a = anker();
        double dx = x - a.getX(), dz = z - a.getZ(), dy = y - a.getY();
        return dx >= -26 && dx <= 35 && dz >= -26 && dz <= 26 && dy >= -15 && dy <= 45;
    }

    /** Which floor (0-3) by height; -1 outside the pocket. */
    public static int verdieping(double x, double y, double z) {
        if (!inToren(x, y, z)) {
            return -1;
        }
        double dy = y - anker().getY();
        return Math.max(0, Math.min(VERDIEPINGEN, (int) Math.floor((dy + VERDIEPING + 2) / VERDIEPING)));
    }

    public static boolean inArena(int k, double x, double y, double z) {
        BlockPos m = midden(k);
        double dx = x - (m.getX() + 0.5), dz = z - (m.getZ() + 0.5), dy = y - m.getY();
        return dx * dx + dz * dz <= STRAAL * STRAAL && dy > -2 && dy < (k == VERDIEPINGEN ? 17 : 10);
    }
}
