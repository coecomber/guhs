package nl.juiced.guhs.feature.vadsrijk.zone9.rijdieren;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The two mice that run along with a Pompoenkoets: where they are in the world (left and right of the coach, a little behind when it turns
 * or speeds up, always on the ground; no room beside it = behind it; no room there either = not drawn). Looks only: one per coach in view,
 * stepped on the client (zone9.rijdieren.client), drawn with the coach's own model (bones {@code muis_l} / {@code muis_r}).
 */
public final class Muizen {
    /** Beside the coach: this far to the side and forward (blocks); behind it: this far back and to the side. */
    public static final double OPZIJ = 1.65, VOOR = 0.35, ACHTER = 2.1, ACHTER_ZIJ = 0.65;
    /** A step up or down from the coach's own height that still counts as "room". */
    public static final double HOOG = 1.4, LAAG = 3.0;

    /** One mouse: the position of this and the last tick, its yaw, and 0..1 how much of it is there (0 = no room). */
    public static final class Muis {
        public double x, y, z, xo, yo, zo;
        public float yaw, yawO, zicht, zichtO;
        boolean nieuw = true;

        public Vec3 op(float pt) {
            return new Vec3(Mth.lerp(pt, xo, x), Mth.lerp(pt, yo, y), Mth.lerp(pt, zo, z));
        }
    }

    /** {left, right}. */
    public final Muis[] muizen = {new Muis(), new Muis()};

    /** The top of the ground (or water) under (x, z) near height {@code y}; NaN = a wall, a pit, or no air for a mouse. */
    public static double grond(Level l, double x, double y, double z) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int bx = Mth.floor(x), bz = Mth.floor(z);
        for (int by = Mth.floor(y + HOOG); by >= Mth.floor(y - LAAG); by--) {
            m.set(bx, by, bz);
            FluidState f = l.getFluidState(m);
            if (!f.isEmpty()) {
                return by + f.getHeight(l, m) - 0.35;   // (they swim, nose up)
            }
            VoxelShape v = l.getBlockState(m).getCollisionShape(l, m);
            if (!v.isEmpty()) {
                double top = by + v.max(Direction.Axis.Y);
                if (top - y > HOOG) {
                    return Double.NaN;
                }
                m.set(bx, Mth.floor(top + 0.4), bz);
                VoxelShape boven = l.getBlockState(m).getCollisionShape(l, m);
                return boven.isEmpty() || m.getY() + boven.min(Direction.Axis.Y) - top > 0.75 || m.getY() == by ? top : Double.NaN;
            }
        }
        return Double.NaN;
    }

    /** Where mouse {@code kant} (-1 left, +1 right) wants to be: {x, y, z}; null = no room anywhere. */
    public static double[] doel(Level l, Vec3 koets, float yaw, int kant) {
        Vec3 voor = Vec3.directionFromRotation(0, yaw), rechts = new Vec3(-voor.z, 0, voor.x);
        double[][] plekken = {{OPZIJ * kant, VOOR}, {ACHTER_ZIJ * kant, -ACHTER}};
        for (double[] p : plekken) {
            double x = koets.x + rechts.x * p[0] + voor.x * p[1], z = koets.z + rechts.z * p[0] + voor.z * p[1];
            double g = grond(l, x, koets.y, z);
            if (!Double.isNaN(g)) {
                return new double[] {x, g, z};
            }
        }
        return null;
    }

    /** One tick. */
    public void tik(Entity koets) {
        for (int i = 0; i < 2; i++) {
            tik(muizen[i], i == 0 ? -1 : 1, koets);
        }
    }

    private static void tik(Muis m, int kant, Entity koets) {
        m.xo = m.x;
        m.yo = m.y;
        m.zo = m.z;
        m.yawO = m.yaw;
        m.zichtO = m.zicht;
        double[] d = doel(koets.level(), koets.position(), koets.getYRot(), kant);
        if (d == null) {
            m.zicht = Math.max(0, m.zicht - 0.2f);
            return;
        }
        m.zicht = Math.min(1, m.zicht + 0.2f);
        double dx = d[0] - m.x, dz = d[2] - m.z;
        if (m.nieuw || dx * dx + dz * dz > 25 || m.zichtO <= 0) {
            m.nieuw = false;
            m.x = m.xo = d[0];
            m.y = m.yo = d[1];
            m.z = m.zo = d[2];
            m.yaw = m.yawO = koets.getYRot();
            return;
        }
        // it keeps the coach's own pace and catches up the rest with little steps: turning and speeding up leave it a bit behind
        double mx = koets.getX() - koets.xo, mz = koets.getZ() - koets.zo;
        m.x += mx * 0.9 + (dx - mx * 0.9) * 0.28;
        m.z += mz * 0.9 + (dz - mz * 0.9) * 0.28;
        double g = grond(koets.level(), m.x, koets.getY(), m.z);
        double wil = Double.isNaN(g) ? d[1] : g;
        m.y += Mth.clamp((wil - m.y) * 0.5, -0.5, 0.5);
        double vx = m.x - m.xo, vz = m.z - m.zo;
        float kijk = vx * vx + vz * vz > 0.0016 ? (float) (Mth.atan2(vz, vx) * Mth.RAD_TO_DEG) - 90f : koets.getYRot();
        m.yaw = m.yawO + Mth.wrapDegrees(kijk - m.yawO) * 0.3f;
    }

    /**
     * The mouse in the coach's model: {right, up, forward} in blocks and its turn in radians (the model's Y axis), for a coach at
     * {@code koets} drawn with body yaw {@code yaw}.
     */
    public static float[] inModel(Vec3 muis, float muisYaw, Vec3 koets, float yaw) {
        Vec3 voor = Vec3.directionFromRotation(0, yaw), rechts = new Vec3(-voor.z, 0, voor.x), d = muis.subtract(koets);
        return new float[] {(float) d.dot(rechts), (float) d.y, (float) d.dot(voor), Mth.wrapDegrees(yaw - muisYaw) * Mth.DEG_TO_RAD};
    }
}
