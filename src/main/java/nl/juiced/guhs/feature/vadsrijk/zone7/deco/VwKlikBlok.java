package nl.juiced.guhs.feature.vadsrijk.zone7.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Vadswatt deco blocks a right-click does something with (wiki: tools/wiki_site/blokuitleg.py):
 * <ul>
 *   <li>the Deurbel-orgeltje plays its little tune ({@link #NOTEN}, one note per {@link #STAP} ticks through the NOOT state,
 *       scheduled ticks) with a puff of pink steam per note, for everyone;</li>
 *   <li>in creative only (so nobody changes the city's signs): the house number counts on, the wall banner switches colour,
 *       the semaphore arm goes up or down.</li>
 * </ul>
 */
public class VwKlikBlok extends VwBlok {
    /** The door bell's tune (note block notes 0..24: "ding-dong-guh-dong-ding"). */
    public static final int[] NOTEN = {19, 15, 12, 15, 24};
    public static final int STAP = 4;
    private static final DustParticleOptions ROZE = new DustParticleOptions(0xFF8CD2, 1.3f);

    public VwKlikBlok(BlockBehaviour.Properties p, VwDefs.Def def) {
        super(p, def);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (s.hasProperty(NOOT)) {
            if (s.getValue(NOOT) != 0) {
                return InteractionResult.SUCCESS;
            }
            if (level instanceof ServerLevel sl) {
                speel(sl, pos, s.setValue(NOOT, 1));
                player.sendOverlayMessage(Component.translatable("block.guhs.vw_deurbelorgeltje.speelt"));
            }
            return InteractionResult.SUCCESS;
        }
        if (!player.getAbilities().instabuild) {
            return InteractionResult.PASS;
        }
        BlockState n = s;
        if (s.hasProperty(CIJFER)) {
            n = s.setValue(CIJFER, (s.getValue(CIJFER) + 1) % 10);
        } else if (s.hasProperty(KLEUR)) {
            n = s.setValue(KLEUR, s.getValue(KLEUR) == Kleur.ROZE ? Kleur.MAGENTA : Kleur.ROZE);
        } else if (s.hasProperty(VEILIG)) {
            n = s.setValue(VEILIG, !s.getValue(VEILIG));
        }
        if (!level.isClientSide()) {
            level.setBlock(pos, n, UPDATE_ALL);
        }
        return InteractionResult.SUCCESS;
    }

    /** Sets the bell to note n (1..5), plays it and schedules the next one. */
    private void speel(ServerLevel level, BlockPos pos, BlockState s) {
        int n = s.getValue(NOOT);
        level.setBlock(pos, s, UPDATE_CLIENTS);
        float toon = (float) Math.pow(2.0, (NOTEN[n - 1] - 12) / 12.0);
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.BLOCKS, 0.9f, toon);
        if (n == NOTEN.length) {
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.6f, toon);
        }
        double[] p = plek(s, pos);
        level.sendParticles(ParticleTypes.WHITE_SMOKE, p[0], p[1], p[2], 2, 0.08, 0.02, 0.08, 0.02);
        level.sendParticles(ROZE, p[0], p[1] + 0.1, p[2], 3, 0.12, 0.05, 0.12, 0.0);
        level.sendParticles(ParticleTypes.NOTE, p[0], p[1] + 0.35, p[2], 1, 0, 0, 0, NOTEN[n - 1] / 24.0);
        level.scheduleTick(pos, this, n == NOTEN.length ? STAP * 2 : STAP);
    }

    @Override
    protected void tick(BlockState s, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!s.hasProperty(NOOT) || s.getValue(NOOT) == 0) {
            return;
        }
        int n = s.getValue(NOOT);
        if (n >= NOTEN.length) {
            level.setBlock(pos, s.setValue(NOOT, 0), UPDATE_CLIENTS);
        } else {
            speel(level, pos, s.setValue(NOOT, n + 1));
        }
    }
}
