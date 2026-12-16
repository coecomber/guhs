package nl.juiced.guhs.feature.guhscape.client.camera;

import javax.annotation.Nullable;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;
import nl.juiced.guhs.feature.guhscape.client.GsContextMenu;
import nl.juiced.guhs.feature.guhscape.kern.GsKern;

/**
 * The point-and-click camera of Guhscape: from above at an angle, always looking at your guh, orbiting around it.
 * <ul>
 *   <li>rotate: arrow keys left/right (and up/down to tilt), or hold the middle mouse button and drag;</li>
 *   <li>zoom: the scroll wheel (smooth);</li>
 *   <li>north is up at the start; the camera never bumps into blocks (it looks over everything, as in the old game).</li>
 * </ul>
 * Set every frame by {@code mixin.client.GsCameraMixin} after the game worked out its own camera ({@link #stand}). The field of
 * view is fixed ({@link #FOV}) so zooming is only the distance.
 */
public final class GsCamera {
    public static final float FOV = 52f;
    public static final float PITCH_MIN = 24f, PITCH_MAX = 74f, PITCH_START = 46f;
    public static final double AFSTAND_MIN = 6, AFSTAND_MAX = 26, AFSTAND_START = 12;   // (int: min 6, not 4.5: never under the crown of a tree)
    /** Degrees per second with the arrow keys; degrees per screen pixel when dragging with the middle mouse button. */
    public static final float DRAAI_TOETS = 150f, KANTEL_TOETS = 70f, DRAAI_MUIS = 0.32f, KANTEL_MUIS = 0.22f;
    /** The point looked at: this far above the feet. */
    public static final double MIDDEN_HOOGTE = 0.9;
    /**
     * The near clip plane may move up to this far out (blocks). Everything between the camera and that plane is not drawn, so when
     * you zoom in under a tree the camera never sits inside the leaves (int: the "camera in the leaves" fix). See {@link #nabij}.
     */
    public static final double NABIJ_MAX = 5.0;

    /** Target angles / distance (input changes these) and the smoothed ones the camera uses. */
    private static float yaw = 180f, pitch = PITCH_START, yawNu = 180f, pitchNu = PITCH_START;
    private static double afstand = AFSTAND_START, afstandNu = AFSTAND_START;
    private static long vorigeNano;
    private static boolean slepen;
    private static double sleepX, sleepY;
    private static boolean actief;
    /** The near clip plane of this frame (blocks along the view direction). */
    private static float nabij = 0.05f;

    private GsCamera() {
    }

    public record Stand(double x, double y, double z, float yaw, float pitch) {
    }

    /** Is the Guhscape camera in charge right now? */
    public static boolean actief() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && GsKern.isInGuhscape(mc.player) && mc.getCameraEntity() == mc.player;
    }

    /** Entered Guhscape: north up, the start tilt and zoom. */
    public static void begin() {
        yaw = yawNu = 180f;
        pitch = pitchNu = PITCH_START;
        afstand = afstandNu = AFSTAND_START;
        vorigeNano = 0;
        slepen = false;
    }

    /** Every frame (before the camera is set up): keys and dragging move the targets, the real values follow smoothly. */
    public static void frame() {
        if (!actief()) {
            actief = false;
            slepen = false;
            return;
        }
        if (!actief) {
            actief = true;
            begin();
        }
        Minecraft mc = Minecraft.getInstance();
        long nu = System.nanoTime();
        float dt = vorigeNano == 0 ? 0f : Math.min(0.1f, (nu - vorigeNano) / 1.0e9f);
        vorigeNano = nu;
        Window w = mc.getWindow();
        if (mc.screen == null && !GsContextMenu.isOpen()) {
            int lr = (InputConstants.isKeyDown(w, GLFW.GLFW_KEY_LEFT) ? 1 : 0) - (InputConstants.isKeyDown(w, GLFW.GLFW_KEY_RIGHT) ? 1 : 0);
            int ud = (InputConstants.isKeyDown(w, GLFW.GLFW_KEY_UP) ? 1 : 0) - (InputConstants.isKeyDown(w, GLFW.GLFW_KEY_DOWN) ? 1 : 0);
            float pijl = nl.juiced.guhs.feature.guhscape.client.instellingen.GsCameraOpties.pijltjes();   // (golf 3: settings)
            yaw += lr * DRAAI_TOETS * pijl * dt;
            pitch = Mth.clamp(pitch + ud * KANTEL_TOETS * pijl * dt, PITCH_MIN, PITCH_MAX);
        }
        if (slepen && !middelknopVast(mc)) {
            slepen = false;   // (golf 5 invoer: the release was missed, e.g. alt-tab or a screen opened mid-drag: never keep turning)
        }
        if (slepen) {
            double mx = mc.mouseHandler.xpos(), my = mc.mouseHandler.ypos();
            float muis = nl.juiced.guhs.feature.guhscape.client.instellingen.GsCameraOpties.muis();   // (golf 3: settings)
            yaw += (float) (mx - sleepX) * DRAAI_MUIS * muis;
            pitch = Mth.clamp(pitch + (float) (my - sleepY) * KANTEL_MUIS * muis, PITCH_MIN, PITCH_MAX);
            sleepX = mx;
            sleepY = my;
        }
        afstand = Mth.clamp(afstand, nl.juiced.guhs.feature.guhscape.client.instellingen.GsCameraOpties.zoomMin(), nl.juiced.guhs.feature.guhscape.client.instellingen.GsCameraOpties.zoomMax());   // (golf 3: zoom limits from the settings)
        float k = 1f - (float) Math.exp(-dt * 14.0);
        yawNu += Mth.wrapDegrees(yaw - yawNu) * k;
        pitchNu += (pitch - pitchNu) * k;
        afstandNu += (afstand - afstandNu) * (1f - (float) Math.exp(-dt * 10.0));
    }

    /**
     * Is the middle mouse button really held down in the game right now (asked of GLFW every frame, not from the press / release
     * events, which can be missed)? Also false when the window lost focus or a screen that is not part of play is open.
     */
    static boolean middelknopVast(Minecraft mc) {
        long h = mc.getWindow().handle();
        return GLFW.glfwGetWindowAttrib(h, GLFW.GLFW_FOCUSED) != 0
                && GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_MIDDLE) == GLFW.GLFW_PRESS
                && (mc.screen == null || mc.screen instanceof nl.juiced.guhs.feature.guhscape.client.ui.GsUiDoorlaat);
    }

    /** Middle mouse button down / up: drag to rotate. */
    public static void sleep(boolean aan) {
        Minecraft mc = Minecraft.getInstance();
        slepen = aan && nl.juiced.guhs.feature.guhscape.client.instellingen.GsCameraOpties.middelknop();   // (golf 3: middle button may be switched off)
        sleepX = mc.mouseHandler.xpos();
        sleepY = mc.mouseHandler.ypos();
    }

    /** The scroll wheel: one notch = 12 % closer / further. */
    public static void zoom(double notches) {
        afstand = Mth.clamp(afstand * Math.pow(0.88, notches), nl.juiced.guhs.feature.guhscape.client.instellingen.GsCameraOpties.zoomMin(), nl.juiced.guhs.feature.guhscape.client.instellingen.GsCameraOpties.zoomMax());   // (golf 3: settings)
    }

    /** The camera for this frame, or null when Guhscape is not in charge (called by the camera mixin). */
    @Nullable
    public static Stand stand(float partial) {
        if (!actief()) {
            return null;
        }
        LocalPlayer p = Minecraft.getInstance().player;
        double px = Mth.lerp(partial, p.xo, p.getX()), py = Mth.lerp(partial, p.yo, p.getY()) + MIDDEN_HOOGTE, pz = Mth.lerp(partial, p.zo, p.getZ());
        Vec3 kijk = Vec3.directionFromRotation(pitchNu, yawNu);
        return new Stand(px - kijk.x * afstandNu, py - kijk.y * afstandNu, pz - kijk.z * afstandNu, yawNu, pitchNu);
    }

    /**
     * The near clip plane for this frame (called by the camera mixin with the game's own value, 0.05): in Guhscape it moves out to
     * cut away leaves and the like right at the camera, but stays well before the guh (70 % of the distance) and before the ground
     * at the bottom edge of the screen (80 % of its depth), so only what is between the camera and your guh disappears.
     */
    public static float nabij(float standaard) {
        if (!actief()) {
            nabij = standaard;
            return standaard;
        }
        double p = Math.toRadians(pitchNu), half = Math.toRadians(FOV / 2.0);
        double hoogte = MIDDEN_HOOGTE + afstandNu * Math.sin(p);   // (camera above the feet)
        double grond = hoogte / (Math.sin(p) + Math.cos(p) * Math.tan(half));   // (depth of the ground at the bottom edge)
        double n = Math.min(Math.min(0.7 * afstandNu, 0.8 * grond), NABIJ_MAX);
        nabij = (float) Math.max(standaard, n);
        return nabij;
    }

    /** The fixed field of view inside Guhscape. */
    public static void fov(ViewportEvent.ComputeFov event) {
        if (actief() && event.usedConfiguredFov()) {
            event.setFOV(FOV);
        }
    }

    /** Turn (smoothly) back to north-up, e.g. a click on the ui's compass. */
    public static void noord() {
        yaw = yawNu + Mth.wrapDegrees(180f - yawNu);
    }

    /** The compass direction the camera faces (degrees, 180 = north), e.g. for a minimap or a compass. */
    public static float yaw() {
        return yawNu;
    }

    // =====================================================================================================================
    // screen <-> world (the same maths as the game's perspective projection)
    // =====================================================================================================================

    /** The ray through this point of the GUI (gui-scaled coordinates): origin + direction (normalised). */
    public static Vec3[] straal(double guiX, double guiY) {
        Minecraft mc = Minecraft.getInstance();
        Camera c = mc.gameRenderer.getMainCamera();
        Window w = mc.getWindow();
        double nx = 2 * guiX / w.getGuiScaledWidth() - 1, ny = 1 - 2 * guiY / w.getGuiScaledHeight();
        double tan = Math.tan(Math.toRadians(c.getFov()) / 2), aspect = w.getWidth() / (double) Math.max(1, w.getHeight());
        var f = c.forwardVector();
        var u = c.upVector();
        var l = c.leftVector();
        Vec3 d = new Vec3(f.x() + u.x() * ny * tan - l.x() * nx * tan * aspect, f.y() + u.y() * ny * tan - l.y() * nx * tan * aspect,
                f.z() + u.z() * ny * tan - l.z() * nx * tan * aspect).normalize();
        double voor = d.x * f.x() + d.y * f.y() + d.z * f.z();
        Vec3 van = actief() && voor > 0.05 ? c.position().add(d.scale(nabij / voor)) : c.position();
        return new Vec3[] {van, d};
    }

    /** Where this world point is on the GUI (gui-scaled x, y), or null when it is behind the camera. */
    @Nullable
    public static double[] opScherm(Vec3 p) {
        Minecraft mc = Minecraft.getInstance();
        Camera c = mc.gameRenderer.getMainCamera();
        Window w = mc.getWindow();
        Vec3 v = p.subtract(c.position());
        var f = c.forwardVector();
        var u = c.upVector();
        var l = c.leftVector();
        double z = v.x * f.x() + v.y * f.y() + v.z * f.z();
        if (z < 0.05) {
            return null;
        }
        double x = -(v.x * l.x() + v.y * l.y() + v.z * l.z()), y = v.x * u.x() + v.y * u.y() + v.z * u.z();
        double tan = Math.tan(Math.toRadians(c.getFov()) / 2), aspect = w.getWidth() / (double) Math.max(1, w.getHeight());
        double nx = x / (z * tan * aspect), ny = y / (z * tan);
        return new double[] {(nx + 1) / 2 * w.getGuiScaledWidth(), (1 - ny) / 2 * w.getGuiScaledHeight()};
    }
}
