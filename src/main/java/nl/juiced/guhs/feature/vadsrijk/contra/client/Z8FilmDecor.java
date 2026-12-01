package nl.juiced.guhs.feature.vadsrijk.contra.client;

import org.joml.Vector3f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.contra.Voxels;
import nl.juiced.guhs.feature.vadsrijk.zone8.beweging.Z8Films;
import nl.juiced.guhs.feature.verhaal.Cutscene;
import nl.juiced.guhs.feature.verhaal.client.CutsceneSpeler;

/**
 * Z8-BEWEGING: the big things of the three films, drawn at the film's anchor at its own time (the actors are entities:
 * {@code zone8.beweging.client.FilmSpeler}):
 * <ul>
 *   <li>burcht_schuift: the standing Dassenburcht as a model, 1 to 8 blocks in front of the real one (the camera stays low on its
 *   axis, so the real one is always behind it), its skirt lifts, seven steps forward, a grass mat rolls out;</li>
 *   <li>finale: lances, the helmet that flies off, then De Rijdende Burcht with eight turning wheels;</li>
 *   <li>troonzaal8: a closed dark room high in the air: a paw that taps, a map with a little flag that sinks askew, something big.</li>
 * </ul>
 */
public final class Z8FilmDecor {
    /** Where the knights are this frame (FilmSpeler writes them each tick; here smoothed): {x, y, z, yaw} world, or null. */
    public static Vec3 ridder, ridderO, brie, brieO;
    public static float ridderYaw, brieYaw;
    private static Object set;
    private static Mesh lans, helm, mat, zaal, kaart, poot, vlag, duim;

    private Z8FilmDecor() {
    }

    /** Ease in-out. */
    static float zacht(double x) {
        float f = (float) Math.max(0, Math.min(1, x));
        return f * f * (3 - 2 * f);
    }

    /** Draws the film that plays now (false: none of ours plays). */
    static boolean teken(Tekenaar t, Vector3f kijk, Vec3 o, ClientLevel level) {
        Cutscene s = CutsceneSpeler.scene();
        if (s == null || !s.id().startsWith(Z8Films.PRE)) {
            return false;
        }
        zorg();
        float pt = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float tijd = CutsceneSpeler.tijd(pt);
        Vec3 a = Vec3.atLowerCornerOf(CutsceneSpeler.anker());
        int licht = 15 << 20 | 6 << 4;
        t.push();
        Z8Decor.naar(t, a, o);
        switch (s.id()) {
            case Z8Films.SCHUIFT -> schuift(t, kijk, tijd, licht);
            case Z8Films.FINALE -> finale(t, kijk, tijd, licht, a, pt);
            case Z8Films.TROON -> troon(t, tijd);
            default -> {
            }
        }
        t.pop();
        return true;
    }

    private static float sinds(String film, String moment, float tijd) {
        return tijd - Z8Films.tijd(film, moment);
    }

    // ---- burcht_schuift ------------------------------------------------------------------------------------------------------------

    private static void schuift(Tekenaar t, Vector3f kijk, float tijd, int licht) {
        float p = sinds(Z8Films.SCHUIFT, "schuif", tijd) / Z8Films.STAP_TICKS;
        int k = Math.max(0, Math.min(Z8Films.STAPPEN, (int) Math.floor(p)));
        float stap = p < 0 ? 0 : k >= Z8Films.STAPPEN ? Z8Films.STAPPEN : k + zacht((p - k) * 2.2);
        float rok = zacht(sinds(Z8Films.SCHUIFT, "rok", tijd) / 40) * (1 - zacht(sinds(Z8Films.SCHUIFT, "gras", tijd) / 30));
        t.push().zet(-1 - stap, 0, 0).schaal(1.006f, 1.003f, 1.006f);
        Z8Vox staat = Z8Vox.van("das_staat"), zoom = Z8Vox.van("das_rok");
        if (staat != null && zoom != null) {
            staat.teken(t, kijk, licht);
            t.push().zet(0, 9, 0).schaal(1, 1 - 0.2f * rok, 1).zet(0, -9, 0);
            zoom.teken(t, kijk, licht);
            t.pop();
        }
        t.pop();
        float gras = zacht(sinds(Z8Films.SCHUIFT, "gras", tijd) / 70);
        if (gras > 0.01f) {
            t.push().zet(-47, 0.05f, 12).schaal(gras, 1, 1);
            t.deel(mat, licht, -1);
            t.pop();
        }
    }

    // ---- finale --------------------------------------------------------------------------------------------------------------------

    private static void finale(Tekenaar t, Vector3f kijk, float tijd, int licht, Vec3 a, float pt) {
        float pop = sinds(Z8Films.FINALE, "pop", tijd), wielen = sinds(Z8Films.FINALE, "wielen", tijd);
        if (wielen < 0) {
            lans(t, ridderO, ridder, ridderYaw, pt, licht, a, 0xFFFFFFFF);
            if (pop < 0) {
                lans(t, brieO, brie, brieYaw, pt, licht, a, 0xFF707070);
            }
            if (pop >= 0 && pop < 70 && brie != null) {   // up and up, and down again behind the scoreboard
                double y = brie.y - a.y + 1.6 + 1.5 * pop - 0.02 * pop * pop;
                t.push().zet((float) (brie.x - a.x - pop * 0.06), (float) y, (float) (brie.z - a.z - pop * 0.5)).draaiX(pop * 23).draaiZ(pop * 9);
                t.deel(helm, licht, -1);
                t.pop();
            }
            return;
        }
        float rijdt = sinds(Z8Films.FINALE, "rijdt", tijd), rem = sinds(Z8Films.FINALE, "rem", tijd), terug = sinds(Z8Films.FINALE, "terug", tijd);
        float lang = Z8Films.tijd(Z8Films.FINALE, "rem") - Z8Films.tijd(Z8Films.FINALE, "rijdt");
        double f = rijdt <= 0 ? 0 : Math.min(1, rijdt / lang);
        double weg = terug > 0 ? 1 - Math.min(1, zacht(terug / 150f) * 0.9) : f * (2 - f);   // fast, then the brake
        double dx = Z8Films.BURCHT_AANLOOP * (1 - weg);
        boolean beweegt = rijdt > 0 && rem < 0 || terug > 0;
        float schud = beweegt ? (float) Math.sin(tijd * 0.9) * 0.35f : rem >= 0 && rem < 20 ? (float) Math.sin(rem * 1.2) * (20 - rem) * 0.06f : 0;
        Z8Vox romp = Z8Vox.van("das_rijdt"), wiel = Z8Vox.van("das_wiel");
        if (romp == null || wiel == null) {
            return;
        }
        t.push().zet((float) (Z8Films.BURCHT.x + dx), (float) Z8Films.BURCHT.y, (float) Z8Films.BURCHT.z);
        t.push().draaiZ(schud);
        romp.teken(t, kijk, licht);
        t.pop();
        float hoek = (float) Math.toDegrees(Z8Films.BURCHT_AANLOOP * weg / 9);
        for (int wx : new int[]{-25, -8, 8, 25}) {
            for (int wz : new int[]{-30, 30}) {
                t.push().zet(wx + 0.5f, 9.5f, wz + 0.5f).draaiZ(hoek).zet(-0.5f, -0.5f, -0.5f);
                wiel.teken(t, kijk, licht);
                t.pop();
            }
        }
        t.pop();
    }

    private static void lans(Tekenaar t, Vec3 van, Vec3 nu, float yaw, float pt, int licht, Vec3 a, int tint) {
        if (nu == null || van == null) {
            return;
        }
        Vec3 p = van.lerp(nu, pt).subtract(a);
        t.push().zet((float) p.x, (float) p.y + 2.1f, (float) p.z).draaiY(-yaw).zet(-0.5f, 0, 0.6f);
        t.deel(lans, licht, tint);
        t.pop();
    }

    // ---- troonzaal8 ----------------------------------------------------------------------------------------------------------------

    private static void troon(Tekenaar t, float tijd) {
        int licht = 5 << 4;
        t.deel(zaal, licht, -1);
        t.deel(kaart, 8 << 4, -1);
        t.deel(duim, 2 << 4, -1);
        // the paw on the armrest: tik, tik, tik, tik, tik
        float p = tijd % 60;
        float tik = p < 50 ? Math.max(0, (float) Math.sin(p / 10 * Math.PI * 2 - 1.2)) : 0;
        boolean stil = sinds(Z8Films.TROON, "vlag", tijd) > 0;
        t.push().zet(1.75f, 2.0f, 0.2f).draaiX(stil ? 0 : -tik * 16);
        t.deel(poot, 7 << 4, -1);
        t.pop();
        // the little flag: pushed to the middle of the map, then it sinks askew
        float v = sinds(Z8Films.TROON, "vlag", tijd);
        if (v > 10) {
            float komt = zacht((v - 10) / 40), zakt = zacht((v - 70) / 260);
            t.push().zet(0.9f - 0.9f * komt, 1.1f, 3.6f + 0.6f * komt).draaiZ(zakt * 34).draaiX(zakt * 8);
            t.deel(vlag, 8 << 4, -1);
            t.pop();
        }
    }

    // ---- the meshes ----------------------------------------------------------------------------------------------------------------

    private static void zorg() {
        Object nu = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        if (nu == set) {
            return;
        }
        set = nu;
        BlockState wit = Blocks.WHITE_CONCRETE.defaultBlockState(), rood = Blocks.RED_CONCRETE.defaultBlockState(), ijzer = Blocks.IRON_BLOCK.defaultBlockState();
        // a lance along +z: striped, a guard, a soft knob
        Mesh.Bouwer l = Mesh.bouwer();
        for (int i = 0; i < 9; i++) {
            l.staaf(0, 0, i * 0.4f, 0, 0, (i + 1) * 0.4f, 0.16f - i * 0.008f, i % 2 == 0 ? wit : rood, 0xFFFFFFFF, 0);
        }
        l.staaf(0, 0, 0.1f, 0, 0, 0.2f, 0.5f, ijzer, 0xFFFFFFFF, 0);
        l.staaf(0, 0, 3.55f, 0, 0, 3.8f, 0.26f, Blocks.PINK_WOOL.defaultBlockState(), 0xFFFFFFFF, 0);
        lans = l.klaar();
        Voxels h = new Voxels();   // a helmet (eighths): a dome with a visor slit and a black and white plume
        for (int x = -3; x <= 3; x++) {
            for (int y = 0; y <= 6; y++) {
                for (int z = -3; z <= 3; z++) {
                    double r = Math.sqrt(x * x + Math.pow(Math.max(0, y - 3), 2) * 1.2 + z * z);
                    if (r <= 3.5 && r > 2.2) {
                        h.zet(x, y, z, z == 3 && y == 3 ? Blocks.BLACK_CONCRETE.defaultBlockState() : ijzer);
                    }
                }
            }
        }
        h.blok(0, 7, -2, 0, 9, 0, wit).blok(0, 7, -4, 0, 8, -3, Blocks.BLACK_WOOL.defaultBlockState());
        helm = Mesh.bouwer().voxels(h, 0.16f, 0.5f, 3f, 0.5f).klaar();
        Voxels m = new Voxels();
        m.blok(0, 0, -4, 19, 0, 4, Blocks.MOSS_BLOCK.defaultBlockState());
        mat = Mesh.bouwer().voxels(m, 0.5f, 0, 0, 0).klaar();
        // the throne room: x -9..9, y -1..9, z -6..10 (you are inside: only the faces towards the room are seen)
        BlockState vloer = Blocks.POLISHED_DEEPSLATE.defaultBlockState(), muur = Blocks.DEEPSLATE_TILES.defaultBlockState(), grijs = Blocks.GRAY_CONCRETE.defaultBlockState(),
                zwart = Blocks.BLACK_CONCRETE.defaultBlockState(), kleed = Blocks.GRAY_WOOL.defaultBlockState();
        Voxels z = new Voxels();
        z.blok(-10, -1, -7, 10, -1, 11, vloer).blok(-10, 10, -7, 10, 10, 11, muur);
        for (int y = 0; y < 10; y++) {
            z.blok(-10, y, -7, 10, y, -7, muur).blok(-10, y, 11, 10, y, 11, muur).blok(-10, y, -7, -10, y, 11, muur).blok(10, y, -7, 10, y, 11, muur);
        }
        for (int x = -8; x <= 8; x += 4) {
            z.blok(x, 0, -6, x, 9, -6, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
        }
        z.blok(-2, -1, -4, 2, -1, 9, kleed);
        z.blok(1, 0, -2, 5, 0, 1, grijs).blok(1, 1, -2, 1, 1, 1, grijs).blok(5, 1, -2, 5, 1, 1, grijs).blok(1, 1, -2, 5, 7, -2, grijs).blok(2, 1, -1, 4, 1, 0, kleed);   // the throne
        z.blok(1, 8, -2, 1, 8, -2, grijs).blok(5, 8, -2, 5, 8, -2, grijs);
        z.blok(-2, 0, 3, 1, 0, 5, Blocks.DARK_OAK_PLANKS.defaultBlockState());                                                                                       // the table
        z.zet(-9, 3, -6, Blocks.SOUL_LANTERN.defaultBlockState()).zet(9, 3, -6, Blocks.SOUL_LANTERN.defaultBlockState());
        zaal = Mesh.bouwer().voxels(z, 1, 0, 0, 0).klaar();
        Voxels k = new Voxels();   // the map on the table (quarters): the sea, the fingers, four little castles
        for (int x = -7; x <= 6; x++) {
            for (int y = 13; y <= 22; y++) {
                boolean land = Math.hypot(x / 6.0, (y - 17.5) / 4.0) < 0.9 + 0.2 * Math.sin(x * 1.7 + y);
                k.zet(x, 0, y, land ? ((x + y) % 3 == 0 ? Blocks.MOSS_BLOCK : Blocks.LIME_TERRACOTTA).defaultBlockState() : Blocks.LIGHT_BLUE_TERRACOTTA.defaultBlockState());
            }
        }
        k.zet(-4, 1, 15, wit).zet(3, 1, 15, Blocks.BLUE_CONCRETE.defaultBlockState()).zet(-3, 1, 20, rood).zet(4, 1, 19, zwart);
        kaart = Mesh.bouwer().voxels(k, 0.25f, 0, 0, 0, 0, 1.0f, 0, false).klaar();
        Voxels p = new Voxels();   // a thin grey paw (sixteenths): an arm and four toes, along +z
        BlockState vacht = Blocks.LIGHT_GRAY_WOOL.defaultBlockState();
        p.blok(-2, 0, -14, 1, 3, 0, vacht).blok(-3, 0, 0, 2, 3, 4, vacht);
        for (int i = 0; i < 4; i++) {
            p.blok(-4 + i * 2, 0, 5, -4 + i * 2, 1, 8, vacht).zet(-4 + i * 2, 0, 9, grijs);
        }
        poot = Mesh.bouwer().voxels(p, 0.0625f, 0, 0, 0).klaar();
        Voxels f = new Voxels();   // the little grey flag (sixteenths)
        f.blok(0, 0, 0, 0, 11, 0, Blocks.DARK_OAK_PLANKS.defaultBlockState()).blok(1, 7, 0, 6, 11, 0, grijs);
        vlag = Mesh.bouwer().voxels(f, 0.0625f, 0.5f, 0, 0.5f).klaar();
        Voxels d = new Voxels();   // something big and very straight, in the shadow
        d.blok(-8, 0, -5, -5, 6, -4, zwart).blok(-7, 7, -5, -6, 9, -4, zwart).blok(-9, 4, -5, -9, 6, -4, zwart).blok(-4, 4, -5, -4, 6, -4, zwart);
        d.zet(-7, 8, -3, grijs).zet(-6, 8, -3, grijs);
        duim = Mesh.bouwer().voxels(d, 1, 0, 0, 0).klaar();
    }
}
