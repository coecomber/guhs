package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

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
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Deuren;

/**
 * Z8-RAID: the blocks of De Rijdende Burcht.
 * <ul>
 *   <li>The pieces {@code guhs:vadsrijk/zone8/raid/burcht_<i>_<j>} (tools/vadsrijk/zone8/raid/burcht_rijdend.py, 48 x 48) are placed
 *       ONCE in the empty pocket, one per 5 ticks, as soon as somebody comes within 200 blocks of De Opstelplaats (or with
 *       {@code /guhs vadsrijk z8raid bouw}); a raid never starts before it stands ({@link #klaar}).</li>
 *   <li>The four portcullises ({@link #poort}) and the cardboard wall of De Kanonnenzaal ({@link #karton}); {@link #reset} puts them
 *       back at every start.</li>
 * </ul>
 */
public final class Z8RaidBouw {
    public static final int VERSIE = 1;
    /** Mirrors MIN / STUK of the generator; 6 x 4 pieces. */
    static final BlockPos MIN = new BlockPos(-130, -24, -96);
    static final int STUK = 48, NX = 6, NZ = 4;
    public static final BlockState HEK = Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true);
    public static final BlockState KARTON = Blocks.WHITE_TERRACOTTA.defaultBlockState();
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    private static int volgende = -1;

    private Z8RaidBouw() {
    }

    /** Every closed wall of the raid in zone 8's door register. */
    static void deuren() {
        for (int h = 2; h <= 5; h++) {
            BlockPos[] l = Z8RaidPlekken.poort(h);
            Z8Deuren.voeg("z8raid_poort_" + h, l[0], l[l.length - 1], "raid: halte " + h + " gehaald (z8raid halte " + (h + 1) + ")", false);
        }
        BlockPos a = Z8RaidPlekken.anker();
        Z8Deuren.voeg("z8raid_karton", a.offset(Z8RaidPlekken.KARTON_X, Z8RaidPlekken.KARTON_Y0, -Z8RaidPlekken.KARTON_Z),
                a.offset(Z8RaidPlekken.KARTON_X, Z8RaidPlekken.KARTON_Y1, Z8RaidPlekken.KARTON_Z), "raid: alle kanonnen omgedraaid (alleen versiering, ervoor kun je gewoon staan)",
                false);
    }

    public static boolean klaar(ServerLevel sl) {
        return Z8RaidPlekken.testAnker != null || Z8RaidData.get(sl.getServer()).bouwVersie >= VERSIE;
    }

    /** Every 5 ticks: one piece at a time, when needed and somebody is near the horseshoe (or in the pocket). */
    static void tick(ServerLevel sl) {
        if (Z8RaidPlekken.testAnker != null || klaar(sl)) {
            volgende = -1;
            return;
        }
        if (volgende < 0) {
            if (sl.getGameTime() % 40 != 0) {
                return;
            }
            BlockPos s = Z8RaidPlekken.start();
            for (ServerPlayer p : sl.players()) {
                if (p.blockPosition().distSqr(s) < 200 * 200 || Z8RaidPlekken.in(p.getX(), p.getY(), p.getZ())) {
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
        Z8RaidData d = Z8RaidData.get(sl.getServer());
        d.zet(() -> d.bouwVersie = VERSIE);
        LOG.info("Z8-RAID: rijdende burcht v{} placed at {}", VERSIE, Z8RaidPlekken.anker().toShortString());
    }

    /** All pieces at once (dev command). */
    public static boolean plaats(ServerLevel sl) {
        int n = 0;
        for (int i = 0; i < NX * NZ; i++) {
            n += stuk(sl, i) ? 1 : 0;
        }
        if (n == 0) {
            LOG.warn("Z8-RAID: no templates vadsrijk/zone8/raid/burcht_*: run tools/vadsrijk/zone8/raid/burcht_rijdend.py");
            return false;
        }
        af(sl);
        return true;
    }

    private static boolean stuk(ServerLevel sl, int i) {
        int x = i / NZ, z = i % NZ;
        Optional<StructureTemplate> t = sl.getStructureManager().get(Guhs.id("vadsrijk/zone8/raid/burcht_" + x + "_" + z));
        if (t.isEmpty()) {
            return false;   // (an empty piece is not written)
        }
        BlockPos hoek = Z8RaidPlekken.anker().offset(MIN).offset(x * STUK, 0, z * STUK);
        var maat = t.get().getSize();
        for (int cx = hoek.getX() >> 4; cx <= (hoek.getX() + maat.getX()) >> 4; cx++) {
            for (int cz = hoek.getZ() >> 4; cz <= (hoek.getZ() + maat.getZ()) >> 4; cz++) {
                sl.getChunk(cx, cz);
            }
        }
        StructurePlaceSettings s = new StructurePlaceSettings().setIgnoreEntities(true).setKnownShape(true);
        t.get().placeInWorld(sl, hoek, hoek, s, sl.getRandom(), 2);
        sl.getStructureManager().remove(Guhs.id("vadsrijk/zone8/raid/burcht_" + x + "_" + z));   // (used once: not kept in memory)
        return true;
    }

    // ---- portcullises + cardboard ----------------------------------------------------------------------------------------------

    public static void poort(ServerLevel sl, int halte, boolean dicht) {
        if (halte < 2 || halte > 5) {
            return;
        }
        BlockPos[] l = Z8RaidPlekken.poort(halte);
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
            BlockPos m = l[5];
            Vfx.deeltjes(sl, Deeltje.CONFETTI, Vec3.atCenterOf(m), 40, 0xFFD86A, 1.2, 0.08);
            sl.playSound(null, m, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 2f, 0.7f);
        }
    }

    public static boolean poortOpen(ServerLevel sl, int halte) {
        return sl.getBlockState(Z8RaidPlekken.poort(halte)[0]).isAir();
    }

    /** The painted cardboard wall up (true) or shot away. Returns how many cells changed. */
    public static int karton(ServerLevel sl, boolean heel) {
        BlockPos a = Z8RaidPlekken.anker();
        int n = 0;
        for (int y = Z8RaidPlekken.KARTON_Y0; y <= Z8RaidPlekken.KARTON_Y1; y++) {
            for (int z = -Z8RaidPlekken.KARTON_Z; z <= Z8RaidPlekken.KARTON_Z; z++) {
                BlockPos b = a.offset(Z8RaidPlekken.KARTON_X, y, z);
                BlockState nu = sl.getBlockState(b);
                if (heel && nu.isAir() || !heel && nu.is(Blocks.WHITE_TERRACOTTA)) {
                    sl.setBlock(b, heel ? KARTON : Blocks.AIR.defaultBlockState(), 2);
                    n++;
                    if (!heel && (y + z) % 3 == 0) {
                        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5, 2, 0.3, 0.3, 0.3, 0.02);
                    }
                }
            }
        }
        return n;
    }

    /** As it was at the start: all portcullises down, the cardboard back. */
    static void reset(ServerLevel sl) {
        for (int h = 2; h <= 5; h++) {
            poort(sl, h, true);
        }
        if (Z8RaidPlekken.testAnker == null) {
            karton(sl, true);
        }
    }
}
