package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.vfx.Deeltje;
import nl.juiced.guhs.feature.vadsrijk.vfx.Vfx;

/**
 * Zone 11 raid: the blocks of Het Hof van Nooitgenoeg.
 * <ul>
 *   <li>The pieces {@code guhs:vadsrijk/zone11/raid/hof_<i>_<j>} (tools/vadsrijk/zone11/raid/hof_bouw.py, 48 x 48) are placed ONCE in the empty
 *       pocket, one per 5 ticks, as soon as somebody comes within 200 blocks of the cushion in De Poortkamer (or with
 *       {@code /guhs vadsrijk zone11raid bouw}); a raid never starts before it stands ({@link #klaar}).</li>
 *   <li>The gates ({@link #poort}: the rooms of the queue, the loket, the doors of every part, the cell hall, Piepvel's cell); {@link #reset}
 *       closes them all at every start. These are blocks in the pocket only (never in the world).</li>
 * </ul>
 */
public final class Z11RaidBouw {
    public static final int VERSIE = 1;
    /** Mirrors MIN / STUK of the generator; NX x NZ pieces. */
    static final BlockPos MIN = new BlockPos(-240, -6, -32);
    static final int STUK = 48, NX = 11, NZ = 2;
    public static final BlockState HEK = Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true),
            HEK_X = Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.EAST, true).setValue(IronBarsBlock.WEST, true);
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    private static int volgende = -1;

    private Z11RaidBouw() {
    }

    public static boolean klaar(ServerLevel sl) {
        return Z11RaidPlekken.testAnker != null || Z11RaidData.get(sl.getServer()).bouwVersie >= VERSIE;
    }

    /** Every 5 ticks: one piece at a time, when needed and somebody is near the cushion (or in the pocket). */
    static void tick(ServerLevel sl) {
        if (Z11RaidPlekken.testAnker != null || klaar(sl)) {
            volgende = -1;
            return;
        }
        if (volgende < 0) {
            if (sl.getGameTime() % 40 != 0) {
                return;
            }
            BlockPos s = Z11RaidPlekken.start();
            for (ServerPlayer p : sl.players()) {
                if (p.blockPosition().distSqr(s) < 200 * 200 || Z11RaidPlekken.in(p.getX(), p.getY(), p.getZ())) {
                    volgende = 0;
                    break;
                }
            }
            return;
        }
        stuk(sl, volgende++);
        if (volgende >= NX * NZ) {
            af(sl);
        }
    }

    private static void af(ServerLevel sl) {
        volgende = -1;
        Z11RaidData d = Z11RaidData.get(sl.getServer());
        d.zet(() -> d.bouwVersie = VERSIE);
        LOG.info("ZONE11-RAID: Het Hof van Nooitgenoeg v{} placed at {}", VERSIE, Z11RaidPlekken.anker().toShortString());
    }

    /** All pieces at once (dev command). */
    public static boolean plaats(ServerLevel sl) {
        int n = 0;
        for (int i = 0; i < NX * NZ; i++) {
            n += stuk(sl, i) ? 1 : 0;
        }
        if (n == 0) {
            LOG.warn("ZONE11-RAID: no templates vadsrijk/zone11/raid/hof_*: run tools/vadsrijk/zone11/raid/hof_bouw.py");
            return false;
        }
        af(sl);
        return true;
    }

    /** Does the template of this piece exist (gametests)? */
    static boolean heeft(ServerLevel sl, int i) {
        return sl.getStructureManager().get(Guhs.id("vadsrijk/zone11/raid/hof_" + i / NZ + "_" + i % NZ)).isPresent();
    }

    private static boolean stuk(ServerLevel sl, int i) {
        int x = i / NZ, z = i % NZ;
        Optional<StructureTemplate> t = sl.getStructureManager().get(Guhs.id("vadsrijk/zone11/raid/hof_" + x + "_" + z));
        if (t.isEmpty()) {
            return false;   // (an empty piece is not written)
        }
        BlockPos hoek = Z11RaidPlekken.anker().offset(MIN).offset(x * STUK, 0, z * STUK);
        var maat = t.get().getSize();
        for (int cx = hoek.getX() >> 4; cx <= (hoek.getX() + maat.getX()) >> 4; cx++) {
            for (int cz = hoek.getZ() >> 4; cz <= (hoek.getZ() + maat.getZ()) >> 4; cz++) {
                sl.getChunk(cx, cz);
            }
        }
        StructurePlaceSettings s = new StructurePlaceSettings().setIgnoreEntities(true).setKnownShape(true);
        t.get().placeInWorld(sl, hoek, hoek, s, sl.getRandom(), 2);
        sl.getStructureManager().remove(Guhs.id("vadsrijk/zone11/raid/hof_" + x + "_" + z));   // (used once: not kept in memory)
        return true;
    }

    // ---- gates ------------------------------------------------------------------------------------------------------------------

    public static void poort(ServerLevel sl, int i, boolean dicht) {
        if (i < 0 || i >= Z11RaidPlekken.POORTEN.length) {
            return;
        }
        BlockState hek = Z11RaidPlekken.poortLangsX(i) ? HEK_X : HEK;
        BlockPos[] l = Z11RaidPlekken.poort(i);
        for (BlockPos b : l) {
            if (!sl.hasChunkAt(b)) {
                sl.getChunk(b);
            }
            BlockState nu = sl.getBlockState(b);
            if (dicht && nu.isAir()) {
                sl.setBlock(b, hek, 2);
            } else if (!dicht && nu.is(Blocks.IRON_BARS)) {
                sl.setBlock(b, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        if (!dicht) {
            Vec3 m = Z11RaidPlekken.poortMidden(i).add(0, 1.2, 0);
            Vfx.deeltjes(sl, Deeltje.CONFETTI, m, 30, 0xFFD8EC, 1.0, 0.08);
            sl.playSound(null, BlockPos.containing(m), SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 2f, 0.8f);
        }
    }

    public static boolean poortOpen(ServerLevel sl, int i) {
        return sl.getBlockState(Z11RaidPlekken.poort(i)[0]).isAir();
    }

    /** As it was at the start: every gate shut. */
    static void reset(ServerLevel sl) {
        for (int i = 0; i < Z11RaidPlekken.POORTEN.length; i++) {
            poort(sl, i, true);
        }
    }
}
