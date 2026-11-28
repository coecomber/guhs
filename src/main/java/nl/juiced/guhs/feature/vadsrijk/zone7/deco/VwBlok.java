package nl.juiced.guhs.feature.vadsrijk.zone7.deco;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import nl.juiced.guhs.world.GuhTime;

/**
 * A Vadswatt deco block (guhs:vw_*, guhs_vw_tools/DECO_IDS.md), driven by its {@link VwDefs.Def}: the rotation kind
 * (facing / 6-dir facing / axis / connecting tube / line / rails), {@link #AAN} (ontwaakt: light, particles, moving parts;
 * in stilte: dull and still), the extra state of a few blocks (vat and banner parts follow their neighbours, clock size,
 * house number, door bell note, semaphore), its shape (boxes authored facing north / pointing up, turned per state) and its
 * particles (client only, {@link #animateTick}). The states are declared from the Def, which reaches
 * {@link #createBlockStateDefinition} (called inside Block's constructor) through {@link #BEZIG}.
 */
public class VwBlok extends Block {
    public static final BooleanProperty AAN = BooleanProperty.create("aan");
    public static final EnumProperty<VatDeel> VAT = EnumProperty.create("deel", VatDeel.class);
    public static final EnumProperty<VaandelDeel> VAANDEL = EnumProperty.create("deel", VaandelDeel.class);
    public static final EnumProperty<Kleur> KLEUR = EnumProperty.create("kleur", Kleur.class);
    public static final EnumProperty<SpoorVorm> SPOOR = EnumProperty.create("vorm", SpoorVorm.class);
    public static final IntegerProperty MAAT = IntegerProperty.create("maat", 1, 3);
    public static final IntegerProperty CIJFER = IntegerProperty.create("cijfer", 0, 9);
    public static final IntegerProperty NOOT = IntegerProperty.create("noot", 0, 5);
    public static final BooleanProperty VEILIG = BooleanProperty.create("veilig");
    public static final BooleanProperty[] KANT = {BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH,
            BlockStateProperties.WEST, BlockStateProperties.UP, BlockStateProperties.DOWN};
    public static final Direction[] RICHTING = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.UP, Direction.DOWN};

    private static final ThreadLocal<VwDefs.Def> BEZIG = new ThreadLocal<>();

    public final VwDefs.Def def;
    private final Map<BlockState, VoxelShape> vormen = new HashMap<>();

    /** Hands the Def to {@link #createBlockStateDefinition} (which Block's constructor calls before ours runs). */
    protected static BlockBehaviour.Properties onthoud(BlockBehaviour.Properties p, VwDefs.Def def) {
        BEZIG.set(def);
        return p;
    }

    public VwBlok(BlockBehaviour.Properties p, VwDefs.Def def) {
        super(onthoud(p, def));
        BEZIG.remove();
        this.def = def;
        BlockState s = stateDefinition.any();
        for (Property<?> pr : s.getProperties()) {
            s = standaard(s, pr);
        }
        registerDefaultState(s);
        for (BlockState st : stateDefinition.getPossibleStates()) {
            vormen.put(st, maakVorm(st));
        }
    }

    private static BlockState standaard(BlockState s, Property<?> pr) {
        if (pr == AAN) {
            return s.setValue(AAN, true);
        } else if (pr == BlockStateProperties.HORIZONTAL_FACING) {
            return s.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        } else if (pr == BlockStateProperties.FACING) {
            return s.setValue(BlockStateProperties.FACING, Direction.UP);
        } else if (pr == BlockStateProperties.AXIS) {
            return s.setValue(BlockStateProperties.AXIS, Direction.Axis.Y);
        } else if (pr == VAT) {
            return s.setValue(VAT, VatDeel.MIDDEN);
        } else if (pr == VAANDEL) {
            return s.setValue(VAANDEL, VaandelDeel.MIDDEN);
        } else if (pr == MAAT) {
            return s.setValue(MAAT, 2);
        } else if (pr == SPOOR) {
            return s.setValue(SPOOR, SpoorVorm.Z);
        }
        return s;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        VwDefs.Def d = BEZIG.get();
        if (d == null) {
            return;
        }
        switch (d.rot()) {
            case "facing" -> b.add(BlockStateProperties.HORIZONTAL_FACING);
            case "facing6" -> b.add(BlockStateProperties.FACING);
            case "axis" -> b.add(BlockStateProperties.AXIS);
            case "axis_xz", "lijn" -> b.add(BlockStateProperties.HORIZONTAL_AXIS);
            case "spoor" -> b.add(SPOOR);
            case "buis" -> b.add(KANT);
            default -> {
            }
        }
        if (d.aan()) {
            b.add(AAN);
        }
        switch (d.extra()) {
            case "vat" -> b.add(VAT);
            case "vaandel" -> b.add(VAANDEL, KLEUR);
            case "klok" -> b.add(MAAT);
            case "cijfer" -> b.add(CIJFER);
            case "noot" -> b.add(NOOT);
            case "veilig" -> b.add(VEILIG);
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ shape

    private VoxelShape maakVorm(BlockState s) {
        if (def.vorm() == null) {
            return Shapes.block();
        }
        if (def.rot().equals("buis")) {
            double[] k = def.vorm()[0];
            VoxelShape v = Block.box(k[0], k[1], k[2], k[3], k[4], k[5]);
            for (int i = 0; i < 6; i++) {
                if (s.getValue(KANT[i])) {
                    v = Shapes.or(v, doos(arm(k, i)));
                }
            }
            return v;
        }
        VoxelShape v = Shapes.empty();
        for (double[] k : def.vorm()) {
            v = Shapes.or(v, doos(draai(k, s)));
        }
        return v.isEmpty() ? Shapes.block() : v;
    }

    private static VoxelShape doos(double[] k) {
        return Block.box(Math.min(k[0], k[3]), Math.min(k[1], k[4]), Math.min(k[2], k[5]), Math.max(k[0], k[3]), Math.max(k[1], k[4]),
                Math.max(k[2], k[5]));
    }

    /** The core box stretched to the block side i (0 N, 1 E, 2 S, 3 W, 4 up, 5 down). */
    private static double[] arm(double[] k, int i) {
        double[] a = k.clone();
        switch (i) {
            case 0 -> a[2] = 0;
            case 1 -> a[3] = 16;
            case 2 -> a[5] = 16;
            case 3 -> a[0] = 0;
            case 4 -> a[4] = 16;
            default -> a[1] = 0;
        }
        return a;
    }

    /** A box (px) authored facing north / pointing up / along y, turned to this state. */
    double[] draai(double[] k, BlockState s) {
        double[] a = {k[0], k[1], k[2]}, b = {k[3], k[4], k[5]};
        a = punt(a, s);
        b = punt(b, s);
        return new double[]{a[0], a[1], a[2], b[0], b[1], b[2]};
    }

    /** A point (px) authored facing north / pointing up, turned like the blockstate turns the model (x first, then y). */
    public double[] punt(double[] p, BlockState s) {
        int x = 0, y = 0;
        switch (def.rot()) {
            case "facing" -> y = yRot(s.getValue(BlockStateProperties.HORIZONTAL_FACING));
            case "facing6" -> {
                Direction f = s.getValue(BlockStateProperties.FACING);
                x = f == Direction.UP ? 0 : (f == Direction.DOWN ? 180 : 90);
                y = f.getAxis().isHorizontal() ? yRot(f) : 0;
            }
            case "axis" -> {
                Direction.Axis as = s.getValue(BlockStateProperties.AXIS);
                x = as == Direction.Axis.Y ? 0 : 90;
                y = as == Direction.Axis.X ? 90 : 0;
            }
            case "axis_xz", "lijn" -> y = s.getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.Z ? 90 : 0;
            default -> {
            }
        }
        double px = p[0], py = p[1], pz = p[2];
        for (int i = 0; i < x / 90; i++) {
            double ny = pz, nz = 16 - py;
            py = ny;
            pz = nz;
        }
        for (int i = 0; i < y / 90; i++) {
            double nx = 16 - pz, nz = px;
            px = nx;
            pz = nz;
        }
        return new double[]{px, py, pz};
    }

    private static int yRot(Direction f) {
        return switch (f) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape v = vormen.get(state);
        return v == null ? Shapes.block() : v;
    }

    // ------------------------------------------------------------------------------------------------ placing and neighbours

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        BlockState s = defaultBlockState();
        Direction klik = c.getClickedFace();
        Direction kijk = c.getHorizontalDirection();
        switch (def.rot()) {
            case "facing" -> s = s.setValue(BlockStateProperties.HORIZONTAL_FACING, klik.getAxis().isHorizontal() ? klik : kijk.getOpposite());
            case "facing6" -> s = s.setValue(BlockStateProperties.FACING, klik);
            case "axis" -> s = s.setValue(BlockStateProperties.AXIS, klik.getAxis());
            case "axis_xz" -> s = s.setValue(BlockStateProperties.HORIZONTAL_AXIS, kijk.getClockWise().getAxis());
            case "lijn" -> s = s.setValue(BlockStateProperties.HORIZONTAL_AXIS, lijnAs(c.getLevel(), c.getClickedPos(), kijk.getAxis()));
            case "spoor" -> s = s.setValue(SPOOR, kijk.getAxis() == Direction.Axis.X ? SpoorVorm.X : SpoorVorm.Z);
            default -> {
            }
        }
        if (def.rot().equals("buis")) {
            for (int i = 0; i < 6; i++) {
                s = s.setValue(KANT[i], verbindt(c.getLevel().getBlockState(c.getClickedPos().relative(RICHTING[i]))));
            }
        }
        return stapel(s, c.getLevel(), c.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir, BlockPos nPos,
                                     BlockState nState, RandomSource random) {
        if (def.rot().equals("buis")) {
            state = state.setValue(KANT[index(dir)], verbindt(nState));
        }
        if (dir.getAxis() == Direction.Axis.Y) {
            state = stapel(state, level, pos);
        }
        return state;
    }

    private static int index(Direction d) {
        for (int i = 0; i < 6; i++) {
            if (RICHTING[i] == d) {
                return i;
            }
        }
        return 0;
    }

    /** Tubes connect to their own kind and to their partners (DECO_IDS.md; same rule as tools/vadsrijk/verbind.py). */
    public boolean verbindt(BlockState n) {
        if (!(n.getBlock() instanceof VwBlok b)) {
            return false;
        }
        String a = def.id(), o = b.def.id();
        if (a.equals("vw_gloeibuis")) {
            return o.equals("vw_gloeibuis") || o.equals("vw_klephuisje") || o.equals("vw_vadsvat") || o.equals("vw_buizenverdeler");
        }
        if (a.equals("vw_buizenpost")) {
            return o.equals("vw_buizenpost") || o.equals("vw_postzuil");
        }
        return false;
    }

    /** A washing line follows the line it joins (or the blocks it hangs between), else the way you look. */
    private Direction.Axis lijnAs(LevelReader level, BlockPos pos, Direction.Axis kijk) {
        int x = 0, z = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState n = level.getBlockState(pos.relative(d));
            int w = n.is(this) ? 2 : (n.isAir() ? 0 : 1);
            if (d.getAxis() == Direction.Axis.X) {
                x += w;
            } else {
                z += w;
            }
        }
        return x == z ? kijk : (x > z ? Direction.Axis.X : Direction.Axis.Z);
    }

    /** Vat and banner parts follow their stack: bottom/top by what is below and above (DECO_IDS.md). */
    private BlockState stapel(BlockState s, LevelReader level, BlockPos pos) {
        if (s.hasProperty(VAT)) {
            boolean onder = level.getBlockState(pos.below()).is(this), boven = level.getBlockState(pos.above()).is(this);
            return s.setValue(VAT, boven ? (onder ? VatDeel.MIDDEN : VatDeel.VOET) : VatDeel.KAP);
        }
        if (s.hasProperty(VAANDEL)) {
            BlockState b = level.getBlockState(pos.above()), o = level.getBlockState(pos.below());
            boolean boven = b.is(this) && b.getValue(BlockStateProperties.HORIZONTAL_FACING) == s.getValue(BlockStateProperties.HORIZONTAL_FACING);
            boolean onder = o.is(this) && o.getValue(BlockStateProperties.HORIZONTAL_FACING) == s.getValue(BlockStateProperties.HORIZONTAL_FACING);
            return s.setValue(VAANDEL, boven ? (onder ? VaandelDeel.MIDDEN : VaandelDeel.PUNT) : VaandelDeel.BOVEN);
        }
        return s;
    }

    @Override
    protected BlockState rotate(BlockState s, Rotation r) {
        if (s.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return s.setValue(BlockStateProperties.HORIZONTAL_FACING, r.rotate(s.getValue(BlockStateProperties.HORIZONTAL_FACING)));
        }
        if (s.hasProperty(BlockStateProperties.FACING)) {
            return s.setValue(BlockStateProperties.FACING, r.rotate(s.getValue(BlockStateProperties.FACING)));
        }
        boolean kwart = r == Rotation.CLOCKWISE_90 || r == Rotation.COUNTERCLOCKWISE_90;
        if (kwart && s.hasProperty(BlockStateProperties.HORIZONTAL_AXIS)) {
            return s.setValue(BlockStateProperties.HORIZONTAL_AXIS, s.getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.X
                    ? Direction.Axis.Z : Direction.Axis.X);
        }
        if (kwart && s.hasProperty(BlockStateProperties.AXIS) && s.getValue(BlockStateProperties.AXIS) != Direction.Axis.Y) {
            return s.setValue(BlockStateProperties.AXIS, s.getValue(BlockStateProperties.AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
        }
        if (def.rot().equals("buis")) {
            BlockState t = s;
            for (int i = 0; i < 4; i++) {
                t = t.setValue(KANT[index(r.rotate(RICHTING[i]))], s.getValue(KANT[i]));
            }
            return t;
        }
        return s;
    }

    @Override
    protected BlockState mirror(BlockState s, Mirror m) {
        if (s.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return s.rotate(m.getRotation(s.getValue(BlockStateProperties.HORIZONTAL_FACING)));
        }
        if (s.hasProperty(BlockStateProperties.FACING)) {
            return s.setValue(BlockStateProperties.FACING, m.mirror(s.getValue(BlockStateProperties.FACING)));
        }
        if (def.rot().equals("buis")) {
            BlockState t = s;
            for (int i = 0; i < 4; i++) {
                t = t.setValue(KANT[index(m.mirror(RICHTING[i]))], s.getValue(KANT[i]));
            }
            return t;
        }
        return s;
    }

    // ------------------------------------------------------------------------------------------------ particles (client)

    public static boolean aan(BlockState s) {
        return !s.hasProperty(AAN) || s.getValue(AAN);
    }

    private static final DustParticleOptions ROZE = new DustParticleOptions(0xFF8CD2, 1.1f);
    private static final DustParticleOptions ROZE_KLEIN = new DustParticleOptions(0xFFB4E6, 0.6f);

    /** The particle spot (block coordinates) of this state: the Def's dpos turned like the model. */
    public double[] plek(BlockState s, BlockPos pos) {
        double[] p = punt(def.dpos(), s);
        return new double[]{pos.getX() + p[0] / 16.0, pos.getY() + p[1] / 16.0, pos.getZ() + p[2] / 16.0};
    }

    @Override
    public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
        if (def.deeltjes().isEmpty() || !aan(s)) {
            return;
        }
        double[] p = plek(s, pos);
        double x = p[0], y = p[1], z = p[2];
        switch (def.deeltjes()) {
            case "stoom" -> {
                if (r.nextInt(3) == 0) {
                    level.addParticle(ParticleTypes.WHITE_SMOKE, x + r.nextGaussian() * 0.05, y, z + r.nextGaussian() * 0.05, 0, 0.03 + r.nextDouble() * 0.02, 0);
                }
            }
            case "roze_stoom" -> {
                Direction f = s.hasProperty(BlockStateProperties.FACING) ? s.getValue(BlockStateProperties.FACING) : Direction.UP;
                double v = 0.05;
                if (r.nextInt(2) == 0) {
                    level.addParticle(ParticleTypes.WHITE_SMOKE, x, y, z, f.getStepX() * v, f.getStepY() * v + 0.01, f.getStepZ() * v);
                }
                level.addParticle(ROZE, x + r.nextGaussian() * 0.06, y + r.nextGaussian() * 0.06, z + r.nextGaussian() * 0.06, 0, 0.02, 0);
            }
            case "rook" -> {
                if (r.nextInt(2) == 0) {
                    level.addParticle(ParticleTypes.SMOKE, x + r.nextGaussian() * 0.08, y, z + r.nextGaussian() * 0.08, 0, 0.04, 0);
                }
            }
            case "vonk" -> {
                double a = r.nextDouble() * Math.PI * 2, b = r.nextDouble() * Math.PI - Math.PI / 2;
                double rx = Math.cos(a) * Math.cos(b) * 0.4, ry = Math.sin(b) * 0.4, rz = Math.sin(a) * Math.cos(b) * 0.4;
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, x + rx, y + ry, z + rz, rx * 0.2, ry * 0.2, rz * 0.2);
                if (r.nextInt(3) == 0) {
                    level.addParticle(ROZE_KLEIN, x + rx * 1.2, y + ry * 1.2, z + rz * 1.2, 0, 0, 0);
                }
            }
            case "nevel" -> level.addParticle(ParticleTypes.SPLASH, x + r.nextGaussian() * 0.05, y, z + r.nextGaussian() * 0.05, 0, -0.02, 0);
            case "spat" -> {
                if (r.nextInt(2) == 0) {
                    level.addParticle(ParticleTypes.SPLASH, x + r.nextGaussian() * 0.12, y, z + r.nextGaussian() * 0.05, 0, 0.05, 0);
                }
            }
            case "bubbel" -> {
                if (s.getValue(VAT) != VatDeel.KAP || r.nextInt(2) == 0) {
                    level.addParticle(ROZE_KLEIN, pos.getX() + 0.25 + r.nextDouble() * 0.5, pos.getY() + r.nextDouble() * 0.5,
                            pos.getZ() + 0.25 + r.nextDouble() * 0.5, 0, 0.03, 0);
                }
            }
            case "glinster" -> {
                if (r.nextInt(4) == 0) {
                    level.addParticle(ROZE_KLEIN, pos.getX() + 0.2 + r.nextDouble() * 0.6, pos.getY() + r.nextDouble(), pos.getZ() + 0.2 + r.nextDouble() * 0.6,
                            0, -0.01, 0);
                }
            }
            case "ontlading" -> {
                double t = r.nextDouble();
                Direction.Axis as = s.getValue(BlockStateProperties.AXIS);
                double ox = as == Direction.Axis.X ? t - 0.5 : r.nextGaussian() * 0.1;
                double oy = as == Direction.Axis.Y ? t - 0.5 : r.nextGaussian() * 0.1;
                double oz = as == Direction.Axis.Z ? t - 0.5 : r.nextGaussian() * 0.1;
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, x + ox, y + oy, z + oz, 0, 0, 0);
            }
            case "sproei" -> {
                for (int arm = 0; arm < 2; arm++) {
                    double[] tip = VwAnim.sproeiTip(this, s, pos, arm, level.getGameTime(), 0f);
                    level.addParticle(ParticleTypes.SPLASH, tip[0], tip[1], tip[2], 0, 0.04, 0);
                }
                if (r.nextInt(3) == 0) {
                    level.addParticle(ParticleTypes.FALLING_WATER, x + r.nextGaussian() * 0.2, y - 0.2, z + r.nextGaussian() * 0.2, 0, 0, 0);
                }
            }
            case "vogel" -> {
                long uur = Math.floorMod(GuhTime.timeOfDay(level), 1000L);
                if (uur < 80 && r.nextInt(3) == 0) {
                    level.playLocalSound(x, y, z, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.35f, 1.6f + r.nextFloat() * 0.4f, false);
                    level.addParticle(ParticleTypes.NOTE, x, y + 0.3, z, r.nextDouble(), 0, 0);
                }
            }
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ the extra states

    public enum VatDeel implements StringRepresentable {
        VOET, MIDDEN, KAP;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public enum VaandelDeel implements StringRepresentable {
        BOVEN, MIDDEN, PUNT;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public enum Kleur implements StringRepresentable {
        ROZE, MAGENTA;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public enum SpoorVorm implements StringRepresentable {
        X, Z, BOCHT_NE, BOCHT_NW, BOCHT_SE, BOCHT_SW;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }
}
