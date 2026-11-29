package nl.juiced.guhs.feature.vadsrijk.piep.sfeer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.vadsrijk.ambacht.MateriaalTas;
import nl.juiced.guhs.feature.vadsrijk.ambacht.Materialen;
import nl.juiced.guhs.feature.vadsrijk.ambacht.PiepHaken;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;

/**
 * Making cheese at the Muisjesmolen: turn the {@link KaasmolentjeBlok}'s crank {@link #DRAAIEN} times and a Piepkaasje rolls out
 * ({@code pp:kaasgemaakt}); then the vat rests {@link #RUST} for you. Everyone has their own turns, no data is saved.
 * <p>The block may stand in wereld's tiles; a server whose mill was made without it gets it at {@code pp_kaasmolentje}, or (no such
 * spot) on free floor beside {@code pp_molen_binnen}, the cheese vat's corner ({@link #zorgVoorMolentje}: only in loaded chunks near a
 * player).
 */
public final class KaasMaken {
    public static final int DRAAIEN = 6, RUST = 20 * 60, VERGEET = 20 * 30;
    private static final String K = "vadsrijk.pp_ambacht.kaas.";

    private record Stand(int n, long laatst) {
    }

    private static final Map<UUID, Stand> BEZIG = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> RUST_TOT = new ConcurrentHashMap<>();

    private KaasMaken() {
    }

    static void vergeet(UUID id) {
        BEZIG.remove(id);
        RUST_TOT.remove(id);
    }

    /** One turn of the crank (the server side of a click). Returns the turns so far, {@link #DRAAIEN} = a cheese, -1 = the vat rests. */
    public static int draai(ServerPlayer p, ServerLevel sl, BlockPos pos, BlockState st) {
        long nu = sl.getGameTime();
        Long tot = RUST_TOT.get(p.getUUID());
        if (tot != null && nu < tot && tot - nu <= RUST) {
            p.sendOverlayMessage(Component.translatable(K + "rust", (tot - nu + 19) / 20).withStyle(ChatFormatting.GRAY));
            return -1;
        }
        Stand s = BEZIG.get(p.getUUID());
        int n = s == null || nu < s.laatst() || nu - s.laatst() > VERGEET ? 0 : s.n();
        if (s != null && n > 0 && nu - s.laatst() < 4) {
            return n;   // (the crank is still turning)
        }
        n++;
        if (st.getBlock() instanceof KaasmolentjeBlok) {
            sl.setBlock(pos, st.setValue(KaasmolentjeBlok.STAND, (st.getValue(KaasmolentjeBlok.STAND) + 1) % 4), Block.UPDATE_CLIENTS);
        }
        sl.playSound(null, pos, PiepSfeer.geluid("pp.los.molen"), SoundSource.BLOCKS, 0.6f, 0.9f + 0.06f * n);
        sl.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5, 2, 0.2, 0.05, 0.2, 0.005);
        if (n < DRAAIEN) {
            BEZIG.put(p.getUUID(), new Stand(n, nu));
            p.sendOverlayMessage(Component.translatable(K + "draai", n, DRAAIEN).withStyle(ChatFormatting.YELLOW));
            return n;
        }
        BEZIG.remove(p.getUUID());
        RUST_TOT.put(p.getUUID(), nu + RUST);
        MateriaalTas.geef(p, Materialen.stack(PiepHaken.KAASJE, 0, 1));
        PiepSfeer.meld(p, "kaasgemaakt");
        p.sendOverlayMessage(Component.translatable(K + "klaar").withStyle(ChatFormatting.GOLD));
        sl.playSound(null, pos, PiepSfeer.geluid("pp.los.piep"), SoundSource.BLOCKS, 0.8f, 1.1f);
        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 10, 0.3, 0.2, 0.3, 0.02);
        return DRAAIEN;
    }

    // ---- the block is there --------------------------------------------------------------------------------------------------------

    /** Every 5 s, for players near the mill. */
    static void tik(MinecraftServer server) {
        if (server.getTickCount() % 100 != 61) {
            return;
        }
        ServerLevel sl = Vadsrijk.level(server);
        BlockPos bij = PiepGebied.wereldPlek("pp_molen_binnen");   // (only once the Paradise is really built)
        if (sl == null || bij == null) {
            return;
        }
        for (ServerPlayer p : sl.players()) {
            if (p.blockPosition().distSqr(bij) < 64 * 64) {
                zorgVoorMolentje(sl, bij, PiepGebied.wereldPlek("pp_kaasmolentje"));
                return;
            }
        }
    }

    /**
     * Makes sure one mill stands: at {@code plek} (wereld's spot), else 2-4 blocks from {@code molen} (that spot itself stays free to stand on). Returns where it stands now
     * (null: nothing loaded or free). Never replaces anything but air and plants.
     */
    @Nullable
    public static BlockPos zorgVoorMolentje(ServerLevel sl, BlockPos molen, @Nullable BlockPos plek) {
        BlockPos midden = plek != null ? plek : molen;
        if (!sl.isLoaded(midden.offset(-8, 0, -8)) || !sl.isLoaded(midden.offset(8, 0, 8)) || !sl.isLoaded(midden.offset(-8, 0, 8))
                || !sl.isLoaded(midden.offset(8, 0, -8))) {
            return null;
        }
        int r = plek != null ? 2 : 4;
        for (BlockPos q : BlockPos.betweenClosed(midden.offset(-r, -3, -r), midden.offset(r, 4, r))) {
            if (sl.getBlockState(q).is(PiepSfeer.KAASMOLENTJE.get())) {
                return q.immutable();
            }
        }
        for (int d = plek != null ? 0 : 2; d <= r; d++) {
            for (int dy : plek != null ? new int[] {0, 1, -1, 2} : new int[] {0}) {
                for (int dx = -d; dx <= d; dx++) {
                    for (int dz = -d; dz <= d; dz++) {
                        BlockPos q = midden.offset(dx, dy, dz);
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != d || !vrij(sl, q) || !vrij(sl, q.above())
                                || !sl.getBlockState(q.below()).isCollisionShapeFullBlock(sl, q.below())) {
                            continue;
                        }
                        for (Direction f : new Direction[] {Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.NORTH}) {
                            if (vrij(sl, q.relative(f)) && vrij(sl, q.relative(f).above())) {
                                sl.setBlock(q, PiepSfeer.KAASMOLENTJE.get().defaultBlockState().setValue(KaasmolentjeBlok.FACING, f), Block.UPDATE_ALL);
                                return q.immutable();
                            }
                        }
                    }
                }
            }
        }
        return null;
    }

    private static boolean vrij(ServerLevel sl, BlockPos q) {
        BlockState s = sl.getBlockState(q);
        return s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty() && !s.hasBlockEntity();
    }
}
