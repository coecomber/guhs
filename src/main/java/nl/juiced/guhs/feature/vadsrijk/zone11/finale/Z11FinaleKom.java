package nl.juiced.guhs.feature.vadsrijk.zone11.finale;

import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Zone 11 finale: the copy of the Lege Schaal in one slot of {@link Z11FinalePlekken} (BOUWPLAN11 2.5 + 7, BESLOTEN B5), built from shapes, not
 * from a template (a bowl is a formula; nothing to pack). Local coordinates round the slot's middle, y from {@link #B} = the floor:
 * <ul>
 *   <li>the bowl: 240 wide ({@link #KOM_R}), 80 deep ({@link #DIEP}): a flat, licked-clean floor out to {@link #VLOER_R} (the arena), then the
 *       smooth grey wall curving up to the rim; on the rim the grey ridge of the Keizer's back with a pink undertone, and his neck coming down
 *       the south wall to where his head rests (the head itself is the entity);</li>
 *   <li>the balcony (B+100) on a tower in the north of the bowl, and the wenteltrap round that tower down to the floor: ONLY half steps (0,5 a
 *       block: slabs and full blocks, the user's rule "halve stapjes"), a railing all the way, then a straight ramp of half steps onto the floor;</li>
 *   <li>a low wall + barrier round the arena (you can't fall or climb out of the fight; SPELEN11 6.6), open where the ramp comes down;</li>
 *   <li>the six spouts of the Vadsleidingen on the rim: the two from De Holle Berg (west) already dead and in bloom (stone + blossom), the four
 *       living ones are entities ({@link Z11FinaleDing#BUIS}).</li>
 * </ul>
 * Built once per slot ({@link Z11FinaleOpslag}), a few columns per tick; every finale in that slot uses the same blocks (the fight never changes a
 * block: valves, mirrors, lanterns, warm spots, the Oog and the filling are entities).
 */
public final class Z11FinaleKom {
    public static final int VERSIE = 1;
    public static final int B = Z11FinalePlekken.Y;
    public static final int VLOER_R = 58, KOM_R = 120, RAND_R = 126, DIEP = 80;
    /** The tower with the balcony and the spiral: its middle (local), its pillar, the steps' band, the railing, the top. */
    public static final int TOREN_Z = -88;
    public static final double PILAAR_R = 5.5, TREDE_BINNEN = 6, TREDE_BUITEN = 9.5, LEUNING = 10.5, BALKON_R = 13;
    public static final int TOP = 100, ONDER = 11;
    /** The spiral drops this many blocks per radian: at the inner edge (radius 6) exactly half a block per block walked. */
    public static final double DAAL = 3.0;
    static final double EIND = Math.PI / 2 + 10 * Math.PI, BEGIN = EIND - (TOP - ONDER) / DAAL;
    /** The ramp from the tower's foot onto the floor: z from {@link #HELLING_Z0} to {@link #HELLING_Z1}, half a block down per block. */
    public static final int HELLING_Z0 = -80, HELLING_Z1 = HELLING_Z0 + 2 * ONDER, HELLING_HALF = 2;
    /** Directions (degrees, 0 = east, 90 = south = +z) of the four living Vadsleidingen, the two dead ones, the mirrors, the warm spots. */
    public static final int[] LEVEND = {320, 40, 135, 225}, DOOD = {165, 195}, SPIEGELS = {0, 90, 180, 270}, WARM = {45, 135, 225, 315};
    public static final int KRAAN_R = 46, SPIEGEL_R = 40, WARM_R = 28;
    /** The Keizer's head rests at the south edge of the arena, facing north (the middle). */
    public static final int KOP_Z = 66;

    private Z11FinaleKom() {
    }

    // ---- places (world) -------------------------------------------------------------------------------------------------------------

    public static BlockPos midden(int slot) {
        int[] m = Z11Finale.testAnker != null ? new int[] {Z11Finale.testAnker.getX(), Z11Finale.testAnker.getZ()} : Z11FinalePlekken.slot(slot);
        return new BlockPos(m[0], Z11Finale.testAnker != null ? Z11Finale.testAnker.getY() : B, m[1]);
    }

    static Vec3 lokaal(int slot, double x, double y, double z) {
        BlockPos m = midden(slot);
        return new Vec3(m.getX() + 0.5 + x, m.getY() + y, m.getZ() + 0.5 + z);
    }

    static Vec3 hoek(int slot, double graden, double r, double y) {
        double a = Math.toRadians(graden);
        return lokaal(slot, Math.cos(a) * r, y, Math.sin(a) * r);
    }

    /** Where you arrive: on the balcony, looking south over the bowl. */
    public static Vec3 balkon(int slot) {
        return lokaal(slot, 0, TOP, TOREN_Z - 9);
    }

    /** "Je staat weer op de rand": the foot of the ramp, at the edge of the arena (where a faint wakes you). */
    public static Vec3 rand(int slot) {
        return lokaal(slot, 0, 0, -VLOER_R + 3);
    }

    public static Vec3 kop(int slot) {
        return lokaal(slot, 0, 0, KOP_Z);
    }

    /** The Keizer's mouth (what the Lege Maag pulls you to). */
    public static Vec3 bek(int slot) {
        return lokaal(slot, 0, 1, KOP_Z - 10);
    }

    public static Vec3 kraan(int slot, int i) {
        return hoek(slot, LEVEND[i], KRAAN_R, 0);
    }

    public static Vec3 tuit(int slot, int i) {
        return hoek(slot, LEVEND[i], KOM_R - 2, DIEP + 1);
    }

    public static Vec3 spiegel(int slot, int i) {
        return hoek(slot, SPIEGELS[i], SPIEGEL_R, 0);
    }

    public static Vec3 lantaarn(int slot, int i) {
        return hoek(slot, SPIEGELS[i] + 9, SPIEGEL_R, 0);
    }

    public static Vec3 warm(int slot, int i) {
        return hoek(slot, WARM[i], WARM_R, 0);
    }

    public static Vec3 oog(int slot) {
        return lokaal(slot, 0, 64, 0);
    }

    /** Vahoegje on the rim of the arena with a basket in his mouth (fills your gifts in the Lege Maag). */
    public static Vec3 mand(int slot) {
        return lokaal(slot, 6, 0, -VLOER_R + 4);
    }

    public static boolean inArena(int slot, double x, double z) {
        BlockPos m = midden(slot);
        double dx = x - m.getX() - 0.5, dz = z - m.getZ() - 0.5;
        return dx * dx + dz * dz <= (VLOER_R + 2) * (VLOER_R + 2);
    }

    // ---- the shape -----------------------------------------------------------------------------------------------------------------

    /** Height of the bowl's surface over the floor at radius r (0 on the floor, {@link #DIEP} at the rim, flat beyond). */
    public static double hoogte(double r) {
        if (r <= VLOER_R) {
            return 0;
        }
        if (r >= KOM_R) {
            return DIEP;
        }
        return DIEP * Math.pow((r - VLOER_R) / (KOM_R - VLOER_R), 1.7);
    }

    /** The spiral's surface height (over the floor) at angle theta (radians, unwound). */
    static double trede(double theta) {
        return ONDER + DAAL * (EIND - theta);
    }

    /** Half steps: a surface height rounded down to half a block. */
    static double half(double s) {
        return Math.floor(s * 2) / 2.0;
    }

    // ---- building ------------------------------------------------------------------------------------------------------------------

    /** One slot being built: column x by column x (each call a few), then the tower, the ramp, the walls and the spouts. */
    static final class Bouwer {
        final int slot;
        final BlockPos m;
        int x = -RAND_R - 10;
        int stap;
        boolean leegGecheckt, leeg = true;
        final Random rnd;

        Bouwer(int slot) {
            this.slot = slot;
            this.m = midden(slot);
            this.rnd = new Random(1100L + slot);
        }

        /** Builds some more; true = done. */
        boolean verder(ServerLevel sl, int kolommen) {
            if (!leegGecheckt) {
                leegGecheckt = true;
                for (int[] d : new int[][] {{0, 0}, {60, 60}, {-80, 30}, {30, -100}, {100, -20}}) {
                    sl.getChunk((m.getX() + d[0]) >> 4, (m.getZ() + d[1]) >> 4);
                    if (sl.getHeight(Heightmap.Types.WORLD_SURFACE, m.getX() + d[0], m.getZ() + d[1]) > sl.getMinY() + 1) {
                        leeg = false;
                    }
                }
            }
            if (stap == 0) {
                for (int i = 0; i < kolommen && x <= RAND_R + 10; i++, x++) {
                    kolom(sl, x);
                }
                if (x > RAND_R + 10) {
                    stap = 1;
                }
                return false;
            }
            switch (stap) {
                case 1 -> toren(sl);
                case 2 -> helling(sl);
                case 3 -> muurtjes(sl);
                case 4 -> tuiten(sl);
                default -> {
                    return true;
                }
            }
            stap++;
            return false;
        }

        void zet(ServerLevel sl, int lx, int y, int lz, BlockState s) {
            sl.setBlock(new BlockPos(m.getX() + lx, m.getY() + y, m.getZ() + lz), s, 2);
        }

        BlockState vloer(int lx, int lz) {
            int h = (int) (Math.floorMod(lx * 73856093 ^ lz * 19349663, 97));
            if (h < 6) {
                return Blocks.LIGHT_GRAY_TERRACOTTA.defaultBlockState();   // a thin layer of grey vads, like a puddle after rain
            }
            return h < 30 ? Blocks.POLISHED_ANDESITE.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState();
        }

        BlockState wand(int lx, int y, int lz) {
            int h = Math.floorMod(lx * 31 + lz * 17 + y * 7, 23);
            return h < 3 ? Blocks.ANDESITE.defaultBlockState() : h < 8 ? Blocks.POLISHED_ANDESITE.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState();
        }

        BlockState vacht(int lx, int y, int lz) {
            int h = Math.floorMod(lx * 13 + lz * 29 + y * 5, 41);
            return h < 4 ? Blocks.PINK_TERRACOTTA.defaultBlockState() : h < 12 ? Blocks.GRAY_WOOL.defaultBlockState() : Blocks.LIGHT_GRAY_WOOL.defaultBlockState();
        }

        /** One column of x: floor, wall, rim, the back on the rim and the neck down the south wall. */
        void kolom(ServerLevel sl, int lx) {
            for (int lz = -RAND_R - 10; lz <= RAND_R + 10; lz++) {
                double r = Math.sqrt(lx * lx + lz * lz);
                if (r > RAND_R + 8) {
                    continue;
                }
                if (!leeg) {
                    for (int y = -3; y <= TOP + 12; y++) {
                        zet(sl, lx, y, lz, Blocks.AIR.defaultBlockState());
                    }
                }
                if (r <= VLOER_R) {
                    zet(sl, lx, -1, lz, vloer(lx, lz));
                    zet(sl, lx, -2, lz, Blocks.STONE.defaultBlockState());
                    continue;
                }
                int top = (int) Math.floor(hoogte(Math.min(r, KOM_R)));
                double steil = r < KOM_R ? DIEP * 1.7 / (KOM_R - VLOER_R) * Math.pow((r - VLOER_R) / (KOM_R - VLOER_R), 0.7) : 0;
                int dik = 2 + (int) Math.ceil(steil);
                for (int y = top - dik; y < top; y++) {
                    zet(sl, lx, y, lz, r > KOM_R ? Blocks.STONE_BRICKS.defaultBlockState() : wand(lx, y, lz));
                }
                // the back: a ridge on the rim with vertebrae, all round except where the tower stands (north)
                double hoek = Math.toDegrees(Math.atan2(lz, lx));
                boolean noord = Math.abs(Mth.wrapDegrees(hoek + 90)) < 26;
                if (r > KOM_R + 1 && !noord) {
                    double d = Math.abs(r - (KOM_R + 6.5)) / 5.5;
                    if (d < 1) {
                        double wervel = 1 + 0.18 * Math.max(0, Math.sin(Math.toRadians(hoek) * 40));
                        int rug = (int) Math.round(14 * Math.sqrt(1 - d * d) * wervel);
                        for (int y = DIEP; y < DIEP + rug; y++) {
                            zet(sl, lx, y, lz, vacht(lx, y, lz));
                        }
                    }
                }
                // the neck: from the rim down the south wall to behind the head
                if (lz > KOP_Z + 4 && Math.abs(lx) < 9 && r <= KOM_R + 2) {
                    double breed = 1 - (lx * lx) / 81.0;
                    int nek = (int) Math.round(7 * Math.sqrt(Math.max(0, breed)));
                    for (int y = top; y < top + nek; y++) {
                        zet(sl, lx, y, lz, vacht(lx, y, lz));
                    }
                }
            }
        }

        /** The tower: the pillar, the balcony on top, the spiral of half steps with its railing (and air above every step). */
        void toren(ServerLevel sl) {
            BlockState steen = Blocks.POLISHED_ANDESITE.defaultBlockState(), plaat = Blocks.POLISHED_ANDESITE_SLAB.defaultBlockState();
            BlockState pilaar = Blocks.DEEPSLATE_BRICKS.defaultBlockState(), leuning = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
            BlockState lucht = Blocks.AIR.defaultBlockState(), barriere = Blocks.BARRIER.defaultBlockState();
            int R = (int) Math.ceil(BALKON_R) + 1;
            for (int dx = -R; dx <= R; dx++) {
                for (int dz = -R; dz <= R; dz++) {
                    int lx = dx, lz = TOREN_Z + dz;
                    double r = Math.sqrt(dx * dx + dz * dz);
                    if (r <= PILAAR_R) {
                        for (int y = -2; y < TOP; y++) {
                            zet(sl, lx, y, lz, pilaar);
                        }
                    }
                    double phi = Math.atan2(dz, dx);
                    if (phi < 0) {
                        phi += 2 * Math.PI;
                    }
                    if (r > PILAAR_R && r <= LEUNING) {
                        boolean trap = r <= TREDE_BUITEN;
                        for (int k = 0; k < 7; k++) {
                            double th = phi + 2 * Math.PI * k;
                            if (th < BEGIN || th > EIND) {
                                continue;
                            }
                            double s = half(trede(th));
                            int vol = (int) Math.floor(s);
                            boolean slab = s - vol > 0.25;
                            for (int y = vol + (slab ? 1 : 0); y <= vol + 4 && y < TOP; y++) {
                                zet(sl, lx, y, lz, lucht);
                            }
                            if (trap) {
                                if (slab) {
                                    zet(sl, lx, vol, lz, plaat);
                                } else {
                                    zet(sl, lx, vol - 1, lz, steen);
                                }
                            } else if (vol < TOP - 3) {   // the railing: one block on the step's level, a barrier above it (the balcony has its own)
                                zet(sl, lx, vol - 1, lz, steen);
                                zet(sl, lx, vol, lz, leuning);
                                zet(sl, lx, vol + 1, lz, barriere);
                                zet(sl, lx, vol + 2, lz, barriere);
                            }
                        }
                    }
                    // the balcony on top (the first quarter turn of the spiral is a hole in it: the way down)
                    if (r <= BALKON_R + 1) {
                        double th = phi + 2 * Math.PI * Math.ceil((BEGIN - phi) / (2 * Math.PI));
                        boolean gat = r > PILAAR_R && r <= TREDE_BUITEN && th - BEGIN < 1.6;
                        if (r > BALKON_R) {
                            zet(sl, lx, TOP - 1, lz, steen);
                            zet(sl, lx, TOP, lz, leuning);
                            zet(sl, lx, TOP + 1, lz, barriere);
                            zet(sl, lx, TOP + 2, lz, barriere);
                        } else if (!gat) {
                            zet(sl, lx, TOP - 1, lz, (dx + dz & 1) == 0 ? steen : Blocks.POLISHED_DIORITE.defaultBlockState());
                        }
                    }
                }
            }
            // a pink banner of hope on the balcony rail? no: the balcony stays grey (it is the Keizer's); two lanterns as light
            zet(sl, 3, TOP, TOREN_Z - 12, Blocks.LANTERN.defaultBlockState());
            zet(sl, -3, TOP, TOREN_Z - 12, Blocks.LANTERN.defaultBlockState());
        }

        /** The straight ramp from the spiral's foot onto the floor: half a block down per block, with air above and a railing. */
        void helling(ServerLevel sl) {
            BlockState steen = Blocks.POLISHED_ANDESITE.defaultBlockState(), plaat = Blocks.POLISHED_ANDESITE_SLAB.defaultBlockState();
            for (int lz = HELLING_Z0 - 2; lz <= HELLING_Z1 + 1; lz++) {
                double s = Math.max(0, Math.min(ONDER, ONDER - 0.5 * (lz - HELLING_Z0)));
                int vol = (int) Math.floor(s);
                boolean slab = s - vol > 0.25;
                for (int lx = -HELLING_HALF - 1; lx <= HELLING_HALF + 1; lx++) {
                    boolean rand = Math.abs(lx) > HELLING_HALF;
                    for (int y = vol + (slab ? 1 : 0); y <= vol + 5; y++) {
                        zet(sl, lx, y, lz, Blocks.AIR.defaultBlockState());
                    }
                    for (int y = -1; y < vol - (slab ? 0 : 1); y++) {
                        zet(sl, lx, y, lz, Blocks.STONE.defaultBlockState());
                    }
                    if (slab) {
                        zet(sl, lx, vol, lz, plaat);
                    } else if (vol > 0) {
                        zet(sl, lx, vol - 1, lz, steen);
                    }
                    if (rand && s > 0.6) {
                        zet(sl, lx, vol + (slab ? 1 : 0), lz, Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState());
                        zet(sl, lx, vol + (slab ? 2 : 1), lz, Blocks.BARRIER.defaultBlockState());
                    }
                }
            }
        }

        /** A low wall round the arena (and a barrier over it), open at the ramp's foot. */
        void muurtjes(ServerLevel sl) {
            for (int g = 0; g < 360 * 4; g++) {
                double a = Math.toRadians(g / 4.0);
                int lx = (int) Math.round(Math.cos(a) * (VLOER_R + 1.5)), lz = (int) Math.round(Math.sin(a) * (VLOER_R + 1.5));
                if (Math.abs(lx) <= HELLING_HALF + 1 && lz < 0) {
                    continue;   // (the way in)
                }
                zet(sl, lx, 0, lz, Blocks.POLISHED_ANDESITE_WALL.defaultBlockState());
                for (int y = 1; y <= 4; y++) {
                    zet(sl, lx, y, lz, Blocks.BARRIER.defaultBlockState());
                }
            }
        }

        /** The spouts of the six Vadsleidingen on the rim; the two dead ones (west, from De Holle Berg) hang down the wall in bloom. */
        void tuiten(ServerLevel sl) {
            for (int g : LEVEND) {
                tuit(sl, g, false);
            }
            for (int g : DOOD) {
                tuit(sl, g, true);
            }
        }

        void tuit(ServerLevel sl, int graden, boolean dood) {
            double a = Math.toRadians(graden);
            BlockState buis = Blocks.GRAY_CONCRETE.defaultBlockState(), bloei = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
            for (double r = KOM_R + 8; r >= (dood ? VLOER_R + 6 : KOM_R - 3); r -= 0.5) {
                int lx = (int) Math.round(Math.cos(a) * r), lz = (int) Math.round(Math.sin(a) * r);
                int y = (int) Math.floor(hoogte(Math.min(r, KOM_R))) + 1;
                for (int dy = 0; dy < 3; dy++) {
                    zet(sl, lx, y + dy, lz, dood && rnd.nextInt(3) == 0 ? bloei : buis);
                }
                if (dood && rnd.nextInt(4) == 0) {
                    zet(sl, lx, y + 3, lz, rnd.nextBoolean() ? Blocks.PINK_PETALS.defaultBlockState() : bloei);
                }
            }
        }
    }
}
