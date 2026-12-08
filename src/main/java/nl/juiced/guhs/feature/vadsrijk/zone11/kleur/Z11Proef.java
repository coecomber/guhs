package nl.juiced.guhs.feature.vadsrijk.zone11.kleur;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.entity.GuhVariant;
import nl.juiced.guhs.registry.ModEntities;
import nl.juiced.guhs.feature.vadsrijk.zone11.kleur.Z11DecorBlok.Soort;

/**
 * Zone 11 kleur, the proof (dev, {@code /guhs vadsrijk zone11kleur proef}): a small grey village of ring I round the player, as in the render
 * {@code ring1_dorpen_voor}: a plaza with the village pump and its fountain, three round huts with flattened roofs and boarded windows (each
 * its own colour once freed), pale bare trees, a field with crops, a Vadsleiding on trestles with one break, a poster, lamps, a horn on a pole,
 * a board at the entrance, a jaknikker, and two npc sets (five magere guhs queueing at the pump; five round guhs on the plaza after). Then
 * {@code ... ring 1 vrij} plays the wave from the pump. Only for a test world: it clears a 69 x 69 x 17 box round you.
 */
public final class Z11Proef {
    /** The pump relative to the middle (the wave starts there). */
    public static final int POMP_DX = 0, POMP_DZ = -3;
    /** The wave's reach in the proof. */
    public static final double BEREIK = 110;
    public static final String TAG = "zone11_proef";
    private static final int R = 34;

    private Z11Proef() {
    }

    private static BlockState ring1(Block b) {
        return b.defaultBlockState().setValue(Z11TintBlok.RING, 1);
    }

    private static BlockState decor(Soort s, Direction f) {
        return Z11KleurRegistry.DECOR.get().defaultBlockState().setValue(Z11DecorBlok.SOORT, s).setValue(Z11TintBlok.RING, 1).setValue(Z11DecorBlok.FACING, f);
    }

    /** Builds it round the player; returns the answer for the command. */
    public static String bouw(ServerPlayer p) {
        ServerLevel sl = p.level();
        BlockPos m = p.blockPosition();
        int gy = m.getY() - 1, x0 = m.getX(), z0 = m.getZ();
        RandomSource rnd = RandomSource.create(1103L);
        for (Entity e : sl.getEntitiesOfClass(Entity.class, new AABB(m).inflate(R + 8, 24, R + 8), e -> e.entityTags().contains(TAG))) {
            e.discard();
        }
        // 1. clear and lay the ground: grass on two layers of dirt
        for (int dx = -R; dx <= R; dx++) {
            for (int dz = -R; dz <= R; dz++) {
                for (int y = gy + 1; y <= gy + 17; y++) {
                    zet(sl, x0 + dx, y, z0 + dz, Blocks.AIR.defaultBlockState());
                }
                zet(sl, x0 + dx, gy, z0 + dz, ring1(Z11KleurRegistry.GRAS.get()));
                zet(sl, x0 + dx, gy - 1, z0 + dz, ring1(Z11KleurRegistry.AARDE.get()));
                zet(sl, x0 + dx, gy - 2, z0 + dz, ring1(Z11KleurRegistry.AARDE.get()));
            }
        }
        // 2. the plaza (stone stays grey: only the tint blocks change) and the bare paths
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                if (dx * dx + dz * dz <= 45) {
                    zet(sl, x0 + dx, gy, z0 + dz, ((dx * 7 + dz * 13) & 3) == 0 ? Blocks.ANDESITE.defaultBlockState() : Blocks.POLISHED_ANDESITE.defaultBlockState());
                }
            }
        }
        for (int t = 7; t <= R; t++) {
            for (int w = -1; w <= 1; w++) {
                zet(sl, x0 + t, gy, z0 + w, ring1(Z11KleurRegistry.AARDE.get()));
                zet(sl, x0 - t, gy, z0 + w, ring1(Z11KleurRegistry.AARDE.get()));
                zet(sl, x0 + w, gy, z0 + t, ring1(Z11KleurRegistry.AARDE.get()));
            }
        }
        // 3. the pump and its fountain basin
        zet(sl, x0 + POMP_DX, gy + 1, z0 + POMP_DZ, decor(Soort.POMP, Direction.SOUTH));
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = 1; dz <= 5; dz++) {
                boolean rand = Math.abs(dx) == 2 || dz == 1 || dz == 5;
                if (rand) {
                    zet(sl, x0 + dx, gy + 1, z0 + dz, Blocks.STONE_BRICK_SLAB.defaultBlockState());
                }
            }
        }
        zet(sl, x0, gy + 1, z0 + 3, decor(Soort.FONTEIN, Direction.SOUTH));
        // 4. three huts, each its own colour once freed
        huis(sl, x0 - 19, gy, z0 - 13, 0, 0, Direction.EAST, true);
        huis(sl, x0 + 17, gy, z0 - 15, 2, 1, Direction.WEST, false);
        huis(sl, x0 - 16, gy, z0 + 15, 3, 2, Direction.NORTH, false);
        // 5. pale bare trees
        int[][] bomen = {{-27, -25}, {-6, -23}, {27, -22}, {-29, 3}, {7, 25}, {29, 26}, {-27, 28}};
        for (int[] b : bomen) {
            boom(sl, x0 + b[0], gy, z0 + b[1], 4 + rnd.nextInt(2));
        }
        // 6. the field: furrows with crops (four kinds, one per row)
        for (int dx = 11; dx <= 27; dx++) {
            for (int dz = 6; dz <= 20; dz++) {
                zet(sl, x0 + dx, gy, z0 + dz, ring1(Z11KleurRegistry.AARDE.get()));
                if (dz % 2 == 0) {
                    zet(sl, x0 + dx, gy + 1, z0 + dz, ring1(Z11KleurRegistry.GEWAS.get()).setValue(Z11TintBlok.VORM, (dz / 2) % 4));
                }
            }
        }
        for (int dx = 10; dx <= 28; dx++) {
            for (int dz : new int[] {5, 21}) {
                zet(sl, x0 + dx, gy + 1, z0 + dz, Blocks.SPRUCE_FENCE.defaultBlockState());
            }
        }
        // 7. the Vadsleiding on trestles in the north (3 x 3, bottom 4 up), with one break (the decor: grey pipe / blossom)
        int pz = z0 - 31, py = gy + 4;
        for (int dx = -R; dx <= R; dx++) {
            boolean breuk = dx == -4 || dx == -3;
            for (int a = -1; a <= 1; a++) {
                for (int b = 0; b <= 2; b++) {
                    zet(sl, x0 + dx, py + b, pz + a, breuk ? Blocks.AIR.defaultBlockState() : ring1(Z11KleurRegistry.LEIDING.get()));
                }
            }
            if (Math.floorMod(dx, 8) == 0) {
                for (int y = gy + 1; y < py; y++) {
                    zet(sl, x0 + dx, y, pz, Blocks.STONE_BRICK_WALL.defaultBlockState());
                }
            }
        }
        zet(sl, x0 - 4, py + 1, pz, decor(Soort.BUIS_BLOESEM, Direction.EAST));
        // 8. a jaknikker by the pipe, a horn on its pole, the board at the entrance
        zet(sl, x0 - 14, gy + 1, z0 - 25, decor(Soort.JAKNIKKER, Direction.SOUTH));
        zet(sl, x0 + 7, gy + 1, z0 - 7, decor(Soort.TOETER, Direction.SOUTH));
        zet(sl, x0 + 2, gy + 1, z0 + 30, decor(Soort.BORD, Direction.SOUTH));
        // 9. flowers (grey buds) in the grass
        for (int i = 0; i < 90; i++) {
            int dx = rnd.nextInt(2 * R + 1) - R, dz = rnd.nextInt(2 * R + 1) - R;
            BlockPos b = new BlockPos(x0 + dx, gy, z0 + dz);
            if (sl.getBlockState(b).is(Z11KleurRegistry.GRAS.get()) && sl.getBlockState(b.above()).isAir()) {
                zet(sl, b.getX(), gy + 1, b.getZ(), ring1(Z11KleurRegistry.BLOEM.get()).setValue(Z11TintBlok.VORM, rnd.nextInt(4)));
            }
        }
        // 10. the two npc sets: magere guhs queueing at the pump (before), round guhs on the plaza (after)
        GuhVariant[] na = {GuhVariant.NORMAL, GuhVariant.MINT, GuhVariant.CHOCO, GuhVariant.SNOW, GuhVariant.NORMAL};
        double[][] rij = {{-2.5, -3}, {-4, -3}, {-5.5, -3.2}, {-7, -2.8}, {-8.5, -3}};
        double[][] plein = {{3.5, 2}, {-3.5, 4.5}, {5, -1}, {-5, 1}, {2, 7}};
        for (int i = 0; i < 5; i++) {
            guh(sl, x0 + rij[i][0], gy + 1, z0 + rij[i][1], -90, GuhVariant.MAGER, false);
            guh(sl, x0 + plein[i][0], gy + 1, z0 + plein[i][1], rnd.nextInt(360), na[i], true);
        }
        Z11Kleur.zetProef(p, new BlockPos(x0, gy, z0));
        return "zone11kleur: proefdorp gebouwd (ring 1, grauw). /guhs vadsrijk zone11kleur ring 1 vrij laat de golf rollen vanaf de pomp.";
    }

    private static void zet(ServerLevel sl, int x, int y, int z, BlockState s) {
        sl.setBlock(new BlockPos(x, y, z), s, Block.UPDATE_ALL);
    }

    /** A round-ish hut: 7 x 7, walls 4 high of plaster (colour k once freed), pale corner posts, a door, boarded windows, a flattened roof. */
    private static void huis(ServerLevel sl, int cx, int gy, int cz, int kleur, int dakKleur, Direction deur, boolean poster) {
        BlockState verf = ring1(Z11KleurRegistry.VERF.get()).setValue(Z11TintBlok.KLEUR, kleur);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean rand = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                boolean hoek = Math.abs(dx) == 3 && Math.abs(dz) == 3;
                zet(sl, cx + dx, gy, cz + dz, Blocks.SPRUCE_PLANKS.defaultBlockState());
                for (int y = 1; y <= 4; y++) {
                    if (hoek) {
                        continue;   // (rounded: the corners are cut)
                    }
                    zet(sl, cx + dx, gy + y, cz + dz, rand ? verf : Blocks.AIR.defaultBlockState());
                }
            }
        }
        // the corners rounded off by a post one in
        for (int sx : new int[] {-1, 1}) {
            for (int sz : new int[] {-1, 1}) {
                for (int y = 1; y <= 4; y++) {
                    zet(sl, cx + 2 * sx, gy + y, cz + 2 * sz, Blocks.STRIPPED_BIRCH_LOG.defaultBlockState());
                }
            }
        }
        // the door in the middle of its wall, boarded windows in the other three
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int wx = cx + 3 * d.getStepX(), wz = cz + 3 * d.getStepZ();
            if (d == deur) {
                zet(sl, wx, gy + 1, wz, Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, d.getOpposite()).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
                zet(sl, wx, gy + 2, wz, Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, d.getOpposite()).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
                // a lamp by the door
                Direction zij = d.getClockWise();
                zet(sl, wx + d.getStepX() + 2 * zij.getStepX(), gy + 3, wz + d.getStepZ() + 2 * zij.getStepZ(), decor(Soort.LAMPJE, d));
            } else {
                for (int y = 2; y <= 3; y++) {
                    zet(sl, wx, gy + y, wz, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.FACING, d).setValue(TrapDoorBlock.OPEN, true)
                            .setValue(TrapDoorBlock.HALF, Half.BOTTOM));
                }
                if (poster && d == deur.getOpposite()) {
                    zet(sl, wx + d.getStepX() + d.getClockWise().getStepX() * 2, gy + 2, wz + d.getStepZ() + d.getClockWise().getStepZ() * 2, decor(Soort.POSTER, d));
                }
            }
        }
        // the flattened roof: two rings of stairs and a slab top
        BlockState dak = ring1(Z11KleurRegistry.DAK.get()).setValue(Z11TintBlok.DAKKLEUR, dakKleur);
        BlockState plaat = ring1(Z11KleurRegistry.DAK_PLAAT.get()).setValue(Z11TintBlok.DAKKLEUR, dakKleur).setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        for (int k = 0; k < 2; k++) {
            int h = 4 - k, y = gy + 5 + k;
            for (int dx = -h; dx <= h; dx++) {
                for (int dz = -h; dz <= h; dz++) {
                    if (Math.abs(dx) != h && Math.abs(dz) != h) {
                        continue;
                    }
                    Direction naarMidden = Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? Direction.WEST : Direction.EAST) : (dz > 0 ? Direction.NORTH : Direction.SOUTH);
                    zet(sl, cx + dx, y, cz + dz, dak.setValue(StairBlock.FACING, naarMidden));
                }
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                zet(sl, cx + dx, gy + 7, cz + dz, plaat);
            }
        }
    }

    /** A pale bare tree: a stripped birch trunk and a round crown of twig blocks. */
    private static void boom(ServerLevel sl, int x, int gy, int z, int h) {
        for (int y = 1; y <= h; y++) {
            zet(sl, x, gy + y, z, Blocks.STRIPPED_BIRCH_LOG.defaultBlockState());
        }
        BlockState blad = ring1(Z11KleurRegistry.BLAD.get());
        int cy = gy + h + 1;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    double d = dx * dx / 7.5 + dy * dy / 3.2 + dz * dz / 7.5;
                    if (d <= 1.05 && !(dx == 0 && dz == 0 && dy < 0)) {
                        zet(sl, x + dx, cy + dy, z + dz, blad);
                    }
                }
            }
        }
        zet(sl, x, cy - 1, z, Blocks.STRIPPED_BIRCH_LOG.defaultBlockState());
    }

    private static void guh(ServerLevel sl, double x, int y, double z, float yaw, GuhVariant v, boolean na) {
        GuhEntity g = ModEntities.GUH.get().create(sl, EntitySpawnReason.COMMAND);
        if (g == null) {
            return;
        }
        g.snapTo(x, y, z, yaw, 0);
        g.setVariant(v);
        g.setNoAi(true);
        g.setPersistenceRequired();
        g.setInvulnerable(true);
        g.setYHeadRot(yaw);
        g.setYBodyRot(yaw);
        g.addTag(TAG);
        g.addTag(Z11NpcSets.tag(1, na));
        sl.addFreshEntity(g);
    }
}
