package nl.juiced.guhs.feature.vadsrijk.zone11.kleur;

import java.util.Locale;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Zone 11 kleur, layer B (BOUWPLAN11 4.2): {@code vr_zone11_decor[soort,ring,facing]}, an empty, invisible block; what it shows is drawn per
 * viewer by the client ({@code client.Z11DecorRenderer}) from his own flags: the grey look while his ring is not freed, the freed look after
 * (behind the wave). Nothing in the world ever changes. No collision, unbreakable, nothing to click.
 * <p>{@code ring}: for most kinds the land it stands in (1..5, 5 = Burcht/Schaal: {@code keizer_verslagen}); for the wall parts
 * ({@code poortdeur_n}, {@code vatting_n}, {@code torenbaan}) the wall / gate number 1..4, which open with the gate flag
 * {@code zone11_poort<n>} (Z11Ids.poortVlag). {@code facing}: where its front looks (posters, boards, doors: the side you see it from; pipe breaks: along
 * the pipe; sails: the way the mill looks).
 */
public class Z11DecorBlok extends Block implements EntityBlock {
    public enum Soort implements StringRepresentable {
        POSTER, BUIS_BLOESEM, POMP, JAKNIKKER, WIEK, LAMPJE, FONTEIN, TORENBAAN,
        POORTDEUR_1, POORTDEUR_2, POORTDEUR_3, POORTDEUR_4, VATTING_1, VATTING_2, VATTING_3, VATTING_4,
        BORD, SCHAAL_VOL, KEIZERRUG, TOETER,
        /** a vegetable garden: crops + a little water per viewer on the switch {@code zone11_moestuin_<ring>} (ring = the garden number 1..3) */
        MOESTUIN;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** 1..4 for poortdeur_n / vatting_n, else 0. */
        public int poort() {
            String n = name();
            return n.startsWith("POORTDEUR_") || n.startsWith("VATTING_") ? n.charAt(n.length() - 1) - '0' : 0;
        }

        /** Is this a wall part (opens with a gate flag, not with the land's ring flag)? */
        public boolean muur() {
            return poort() > 0 || this == TORENBAAN;
        }
    }

    public static final EnumProperty<Soort> SOORT = EnumProperty.create("soort", Soort.class);
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    /**
     * Does a viewer with these bits see the freed / open look of this decor (pure: the plan the client draws, the gametests read it)? Wall parts
     * follow their gate's flag, the rest the land's ring flag (5 = keizer_verslagen).
     */
    public static boolean vrijVoor(Soort s, int ring, int bits) {
        if (s == Soort.MOESTUIN) {
            return false;   // (the garden follows its own switch, see moestuin)
        }
        return s.muur() ? Z11Kleur.poortOpen(bits, s.poort() > 0 ? s.poort() : ring) : Z11Kleur.vrij(bits, ring);
    }

    /** Does a viewer with these bits see anything of it at all (the full Schaal only with {@code zone11_schaal_vol}; the Keizer's back only before {@code keizer_verslagen})? */
    public static boolean zichtbaar(Soort s, int ring, int bits) {
        return switch (s) {
            case SCHAAL_VOL -> (bits & Z11Kleur.SCHAAL_VOL) != 0;
            case KEIZERRUG -> !Z11Kleur.vrij(bits, 5);
            default -> true;
        };
    }

    /** The Z11Stand switch of garden n (1..3): it grows for the viewer once that is on. */
    public static String moestuin(int n) {
        return "zone11_moestuin_" + n;
    }

    /** The gate n's yaw (degrees, Minecraft: 0 = south): the doors and the ring setting face outward along the gate's real angle. */
    public static float poortYaw(int n) {
        double h = Math.toRadians(Z11Ring.POORT_HOEK[Math.max(1, Math.min(4, n)) - 1]);
        double ux = Math.cos(h), uz = -Math.sin(h);
        return (float) Math.toDegrees(Math.atan2(-ux, uz));
    }

    public Z11DecorBlok(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(SOORT, Soort.POSTER).setValue(Z11TintBlok.RING, 1).setValue(FACING, Direction.SOUTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(SOORT, Z11TintBlok.RING, FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState s, Rotation r) {
        return s.setValue(FACING, r.rotate(s.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState s, Mirror m) {
        return s.setValue(FACING, m.mirror(s.getValue(FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState s) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
        return Shapes.empty();
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState s) {
        return true;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
        return new Anker(pos, s);
    }

    /** No data, no ticker: a hook for the renderer (the client keeps a list of the loaded ones for sounds and particles). */
    public static class Anker extends BlockEntity {
        /** Client hooks: an anchor came into / left the client's world. */
        public static java.util.function.Consumer<Anker> geladen = a -> {
        }, weg = a -> {
        };

        public Anker(BlockPos pos, BlockState s) {
            super(Z11KleurRegistry.ANKER.get(), pos, s);
        }

        @Override
        public void onLoad() {
            super.onLoad();
            if (level != null && level.isClientSide()) {
                geladen.accept(this);
            }
        }

        @Override
        public void setRemoved() {
            super.setRemoved();
            if (level != null && level.isClientSide()) {
                weg.accept(this);
            }
        }

        public Soort soort() {
            return getBlockState().hasProperty(SOORT) ? getBlockState().getValue(SOORT) : Soort.POSTER;
        }

        public int ring() {
            return Z11TintBlok.ring(getBlockState());
        }

        public Direction facing() {
            return getBlockState().hasProperty(FACING) ? getBlockState().getValue(FACING) : Direction.SOUTH;
        }
    }
}
