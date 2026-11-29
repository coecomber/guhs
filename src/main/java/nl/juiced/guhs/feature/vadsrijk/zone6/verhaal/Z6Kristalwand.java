package nl.juiced.guhs.feature.vadsrijk.zone6.verhaal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.fossielmijn.FossielmijnFeature;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;

/**
 * The crystal wall in the Zingende Zoutgrot (3 wide, 4 high, along x; {@code zoutgrot_kristalwand} = its centre, one above the floor).
 * It slides open for a player near it who played the caravan song, or who is behind it, and closes when nobody like that is near and
 * nobody stands in it. Nothing is remembered: the blocks are the state, so a restart half-way is fine. (2026-11-29, Luc: nothing
 * opened it at all, so the chest behind it could never be reached.)
 */
public final class Z6Kristalwand {
    public static final String QUEST = "z6_s12_zoutgrot", MELD = "z6_puzzel:lied";
    /** Blocks from the wall's centre (horizontal) at which it reacts. */
    public static final double BIJ = 7;

    private Z6Kristalwand() {
    }

    static BlockPos midden() {
        return Z6VerhaalPlekken.w("zoutgrot_kristalwand", 3848, 51, -537);
    }

    /** The wall's own block at this spot (as tools/vadsrijk/zone6/bouw6.py builds it). */
    static BlockState blok(BlockPos b) {
        return (b.getX() + b.getY()) % 2 != 0 ? FossielmijnFeature.ZOUTKRISTALBLOK.get().defaultBlockState() : Blocks.PINK_STAINED_GLASS.defaultBlockState();
    }

    static Iterable<BlockPos> blokken(BlockPos m) {
        return BlockPos.betweenClosed(m.offset(-1, -1, 0), m.offset(1, 2, 0));
    }

    static boolean open(ServerLevel sl, BlockPos m) {
        return sl.getBlockState(m).isAir();
    }

    /** May this player pass: the song is played (or the whole quest is done). */
    public static boolean mag(ServerPlayer p) {
        if (Questlog.klaar(p, QUEST)) {
            return true;
        }
        Quest q = Quests.van(QUEST);
        if (q == null || !Questlog.actief(p, QUEST)) {
            return false;
        }
        for (int i = 0; i < q.doelen().size(); i++) {
            if (MELD.equals(q.doelen().get(i).doel())) {
                return Questlog.doelKlaar(p, q, i);
            }
        }
        return false;
    }

    /** One check (every half second while someone is near). */
    static void tik(ServerLevel sl, BlockPos m) {
        boolean iemand = false, voor = false, erin = false;
        for (ServerPlayer p : sl.players()) {
            double dx = p.getX() - (m.getX() + 0.5), dz = p.getZ() - (m.getZ() + 0.5);
            if (p.isSpectator() || Math.abs(p.getY() - m.getY()) > 6 || dx * dx + dz * dz > 16 * 16) {
                continue;
            }
            iemand = true;
            boolean kamer = dz > 0 && dz < 14 && Math.abs(dx) < 6;   // behind it: never locked in
            erin |= Math.abs(dx) < 2.2 && Math.abs(dz) < 1.2;
            voor |= kamer || dx * dx + dz * dz <= BIJ * BIJ && mag(p);
        }
        if (!iemand || !sl.isLoaded(m)) {
            return;
        }
        boolean open = open(sl, m);
        if (voor && !open) {
            zet(sl, m, true);
        } else if (!voor && !erin && open) {
            zet(sl, m, false);
        }
    }

    static void zet(ServerLevel sl, BlockPos m, boolean open) {
        for (BlockPos b : blokken(m)) {
            sl.setBlock(b, open ? Blocks.AIR.defaultBlockState() : blok(b), Block.UPDATE_CLIENTS);
        }
        sl.sendParticles(ParticleTypes.END_ROD, m.getX() + 0.5, m.getY() + 0.5, m.getZ() + 0.5, 24, 1, 1.2, 0.2, 0.02);
        sl.playSound(null, m, open ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 1.2f, open ? 0.8f : 0.6f);
    }
}
