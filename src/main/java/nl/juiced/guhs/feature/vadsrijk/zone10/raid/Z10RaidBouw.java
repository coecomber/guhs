package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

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
 * Zone 10 raid: the blocks of De Grote Pers.
 * <ul>
 *   <li>The pieces {@code guhs:vadsrijk/zone10/raid/pers_<i>_<j>} (tools/vadsrijk/zone10/raid/pers_bouw.py, 48 x 48) are placed ONCE in the
 *       empty pocket, one per 5 ticks, as soon as somebody comes within 200 blocks of the quay's cushion (or with
 *       {@code /guhs vadsrijk zone10raid bouw}); a raid never starts before it stands ({@link #klaar}).</li>
 *   <li>The two portcullises ({@link #poort}, after stop 1 and 2); {@link #reset} puts them back at every start.</li>
 * </ul>
 */
public final class Z10RaidBouw {
    public static final int VERSIE = 1;
    /** Mirrors MIN / STUK of the generator; NX x NZ pieces. */
    static final BlockPos MIN = new BlockPos(-170, -24, -32);
    static final int STUK = 48, NX = 8, NZ = 2;
    public static final BlockState HEK = Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true);
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    private static int volgende = -1;

    private Z10RaidBouw() {
    }

    public static boolean klaar(ServerLevel sl) {
        return Z10RaidPlekken.testAnker != null || Z10RaidData.get(sl.getServer()).bouwVersie >= VERSIE;
    }

    /** Every 5 ticks: one piece at a time, when needed and somebody is near the quay (or in the pocket). */
    static void tick(ServerLevel sl) {
        if (Z10RaidPlekken.testAnker != null || klaar(sl)) {
            volgende = -1;
            return;
        }
        if (volgende < 0) {
            if (sl.getGameTime() % 40 != 0) {
                return;
            }
            BlockPos s = Z10RaidPlekken.start();
            for (ServerPlayer p : sl.players()) {
                if (p.blockPosition().distSqr(s) < 200 * 200 || Z10RaidPlekken.in(p.getX(), p.getY(), p.getZ())) {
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
        Z10RaidData d = Z10RaidData.get(sl.getServer());
        d.zet(() -> d.bouwVersie = VERSIE);
        LOG.info("ZONE10-RAID: De Grote Pers v{} placed at {}", VERSIE, Z10RaidPlekken.anker().toShortString());
    }

    /** All pieces at once (dev command). */
    public static boolean plaats(ServerLevel sl) {
        int n = 0;
        for (int i = 0; i < NX * NZ; i++) {
            n += stuk(sl, i) ? 1 : 0;
        }
        if (n == 0) {
            LOG.warn("ZONE10-RAID: no templates vadsrijk/zone10/raid/pers_*: run tools/vadsrijk/zone10/raid/pers_bouw.py");
            return false;
        }
        af(sl);
        return true;
    }

    /** Does the template of this piece exist (gametests)? */
    static boolean heeft(ServerLevel sl, int i) {
        return sl.getStructureManager().get(Guhs.id("vadsrijk/zone10/raid/pers_" + i / NZ + "_" + i % NZ)).isPresent();
    }

    private static boolean stuk(ServerLevel sl, int i) {
        int x = i / NZ, z = i % NZ;
        Optional<StructureTemplate> t = sl.getStructureManager().get(Guhs.id("vadsrijk/zone10/raid/pers_" + x + "_" + z));
        if (t.isEmpty()) {
            return false;   // (an empty piece is not written)
        }
        BlockPos hoek = Z10RaidPlekken.anker().offset(MIN).offset(x * STUK, 0, z * STUK);
        var maat = t.get().getSize();
        for (int cx = hoek.getX() >> 4; cx <= (hoek.getX() + maat.getX()) >> 4; cx++) {
            for (int cz = hoek.getZ() >> 4; cz <= (hoek.getZ() + maat.getZ()) >> 4; cz++) {
                sl.getChunk(cx, cz);
            }
        }
        StructurePlaceSettings s = new StructurePlaceSettings().setIgnoreEntities(true).setKnownShape(true);
        t.get().placeInWorld(sl, hoek, hoek, s, sl.getRandom(), 2);
        sl.getStructureManager().remove(Guhs.id("vadsrijk/zone10/raid/pers_" + x + "_" + z));   // (used once: not kept in memory)
        return true;
    }

    // ---- portcullises -----------------------------------------------------------------------------------------------------------

    public static void poort(ServerLevel sl, int halte, boolean dicht) {
        if (halte < 1 || halte > 2) {
            return;
        }
        BlockPos[] l = Z10RaidPlekken.poort(halte);
        for (BlockPos b : l) {
            if (!sl.hasChunkAt(b)) {
                sl.getChunk(b);
            }
            BlockState nu = sl.getBlockState(b);
            if (dicht && nu.isAir()) {
                sl.setBlock(b, HEK, 2);
            } else if (!dicht && nu.is(Blocks.IRON_BARS)) {
                sl.setBlock(b, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        if (!dicht) {
            BlockPos m = l[7];
            Vfx.deeltjes(sl, Deeltje.CONFETTI, Vec3.atCenterOf(m), 40, 0xFFD8EC, 1.2, 0.08);
            sl.playSound(null, m, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 2f, 0.7f);
        }
    }

    public static boolean poortOpen(ServerLevel sl, int halte) {
        return sl.getBlockState(Z10RaidPlekken.poort(halte)[0]).isAir();
    }

    /** As it was at the start: both portcullises down. */
    static void reset(ServerLevel sl) {
        for (int h = 1; h <= 2; h++) {
            poort(sl, h, true);
        }
    }
}
