package nl.juiced.guhs.feature.vadsrijk.zone11.kleur;

import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Zone 11 kleur, layer A (BOUWPLAN11 4.2): the tint blocks of Het Keizerrijk. Ordinary blocks for everybody; only their <b>tint</b> is per
 * viewer: grey while the viewer's flag for the block's {@link #RING} is off, the freed palette once it is on (client {@code Z11Tinten}). The
 * overlay trick: flower specks on the grass, blossom on the pipes, leaves on the bare twigs and the grain on the crops are a second face in the
 * model with its own tint index, invisible while grey (tint alpha 0 on a cut-out face). Nothing here ticks: no spreading, no decay, no growth.
 * <p>Every block has {@code ring} 1..5 (5 = Burcht + Schaal); {@code vr_zone11_verf} has {@code kleur} 0..15 (the house's own colour), the roof
 * blocks {@code kleur} 0..7, flowers and crops {@code vorm} 0..3.
 */
public final class Z11TintBlok {
    public static final IntegerProperty RING = IntegerProperty.create("ring", 1, 5);
    public static final IntegerProperty KLEUR = IntegerProperty.create("kleur", 0, 15);
    public static final IntegerProperty DAKKLEUR = IntegerProperty.create("kleur", 0, 7);
    public static final IntegerProperty VORM = IntegerProperty.create("vorm", 0, 3);

    /** The kinds (registry id {@code vr_zone11_<naam>}). */
    public enum Soort {
        GRAS, AARDE, BLAD, BLOEM, GEWAS, VERF, DAK, DAK_PLAAT, LEIDING;

        public String id() {
            return "vr_zone11_" + name().toLowerCase(Locale.ROOT);
        }
    }

    /** Implemented by every tint block. */
    public interface Tint {
        Soort soort();
    }

    private Z11TintBlok() {
    }

    public static int ring(BlockState s) {
        return s.hasProperty(RING) ? s.getValue(RING) : 0;
    }

    /** A full cube (grass, dirt, pipe) or the twigs (leaves: no occlusion). */
    public static class Kubus extends Block implements Tint {
        private final Soort soort;

        public Kubus(Soort soort, Properties p) {
            super(p);
            this.soort = soort;
            registerDefaultState(stateDefinition.any().setValue(RING, 1));
        }

        @Override
        public Soort soort() {
            return soort;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(RING);
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState s) {
            return soort == Soort.BLAD;
        }
    }

    /** Plaster / planks of a house: {@code kleur} = the house's own colour once freed. */
    public static class Verf extends Block implements Tint {
        public Verf(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(RING, 1).setValue(KLEUR, 0));
        }

        @Override
        public Soort soort() {
            return Soort.VERF;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(RING, KLEUR);
        }
    }

    /** A plant (flower, crop): crossed planes, no collision, never pops off. */
    public static class Plant extends Block implements Tint {
        private static final VoxelShape VORM_BLOEM = Block.box(4, 0, 4, 12, 12, 12), VORM_GEWAS = Block.box(1, 0, 1, 15, 13, 15);
        private final Soort soort;

        public Plant(Soort soort, Properties p) {
            super(p);
            this.soort = soort;
            registerDefaultState(stateDefinition.any().setValue(RING, 1).setValue(VORM, 0));
        }

        @Override
        public Soort soort() {
            return soort;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(RING, VORM);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
            return soort == Soort.BLOEM ? VORM_BLOEM : VORM_GEWAS;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
            return Shapes.empty();
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState s) {
            return true;
        }
    }

    /** The roof stairs (roofs are stairs and slabs: halve stapjes on every roof you can walk). */
    public static class Dak extends StairBlock implements Tint {
        public Dak(BlockState basis, Properties p) {
            super(basis, p);
            registerDefaultState(defaultBlockState().setValue(RING, 1).setValue(DAKKLEUR, 0));
        }

        @Override
        public Soort soort() {
            return Soort.DAK;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(RING, DAKKLEUR);
        }
    }

    /** The roof slab. */
    public static class DakPlaat extends SlabBlock implements Tint {
        public DakPlaat(Properties p) {
            super(p);
            registerDefaultState(defaultBlockState().setValue(RING, 1).setValue(DAKKLEUR, 0));
        }

        @Override
        public Soort soort() {
            return Soort.DAK_PLAAT;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(RING, DAKKLEUR);
        }
    }
}
