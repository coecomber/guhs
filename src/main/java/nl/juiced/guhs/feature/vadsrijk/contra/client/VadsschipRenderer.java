package nl.juiced.guhs.feature.vadsrijk.contra.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.vadsrijk.contra.Voxels;
import nl.juiced.guhs.feature.vadsrijk.contra.schip.Vaarroute;
import nl.juiced.guhs.feature.vadsrijk.contra.schip.Vadsschip;

/**
 * VW-SCHIP: draws Het Vadsschip, a copper/brass paddle steamer in the Vadswatt style (built once into meshes like the machines):
 * a copper hull with a gold waterline band and plank deck, a brick deckhouse with glowing windows and a teal roof, a wheelhouse,
 * two copper funnels with glowing pink rings, the pink-glowing vads boiler under a glass dome between them, a guh figurehead at
 * the bow, two masts with waving pennants, lanterns on the railing, a captain guh, paddle wheels in gold-rimmed boxes with a guh
 * emblem (turning with the speed), and the gangway to the pier while it lies at the berth. It rocks a little; far away the
 * small things are left out.
 */
public class VadsschipRenderer extends EntityRenderer<Vadsschip, VadsschipRenderer.State> {
    private static final BlockState BAKSTEEN = Blocks.BRICKS.defaultBlockState();
    private static Object set;
    private static Mesh romp, rad, vlag, plank;

    public static class State extends EntityRenderState {
        float yaw, rader, t;
        boolean aanLig;
        float vaart;
    }

    public VadsschipRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0;
    }

    @Override
    protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(Vadsschip e) {
        return e.getBoundingBox().inflate(18, 14, 18).move(0, 10, 0);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Vadsschip e, State s, float partial) {
        super.extractRenderState(e, s, partial);
        s.yaw = Mth.rotLerp(partial, e.yRotO, e.getYRot());
        s.rader = Mth.lerp(partial, e.raderHoekO, e.raderHoek);
        s.t = (e.level().getGameTime() % 1728000L + partial) / 20f;
        Vaarroute.Stand st = e.stand();
        s.aanLig = st.aanLig();
        s.vaart = st.vaart();
    }

    private static void zorg() {
        Object nu = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        if (nu != set) {
            set = nu;
            bouw();
        }
    }

    /** Half width of the hull (voxels) at length position z (voxels, -32..31). */
    private static double breedte(int z) {
        double w = 9;
        if (z > 14) {
            double f = (z - 14) / 18.0;
            w = 9 * Math.sqrt(Math.max(0, 1 - f * f));
        } else if (z < -25) {
            double f = (z + 25) / 9.0;
            w = 9 * Math.sqrt(Math.max(0, 1 - f * f));
        }
        return Math.max(1.5, w);
    }

    private static void bouw() {
        Voxels v = new Voxels();
        BlockState cu = Model.CU, goud = Model.GOUD, eik = Model.EIK, donker = Model.DONKER;
        // the hull: waterline at y 0 (voxel scale 1/2), deck top at y 2 (1 block)
        for (int z = -32; z <= 31; z++) {
            double w = breedte(z);
            for (int y = -5; y <= 1; y++) {
                double wy = w * (y >= 0 ? 1 : 1 - 0.09 * -y);
                for (int x = (int) -Math.ceil(wy); x < Math.ceil(wy); x++) {
                    if (Math.abs(x + 0.5) > wy) {
                        continue;
                    }
                    boolean rand = Math.abs(x + 0.5) > wy - 1.2 || z == -32 || z == 31;
                    BlockState s = y < 0 ? donker : y == 0 ? goud : rand ? cu : eik;
                    v.zet(x, y, z, s);
                }
            }
            // the railing (open at the gangway, -x, z -2..1) and lanterns on it
            for (int kant = -1; kant <= 1; kant += 2) {
                int x = kant < 0 ? (int) -Math.ceil(w) : (int) Math.ceil(w) - 1;
                if (kant < 0 && z >= -14 && z <= -10) {
                    continue;
                }
                v.zet(x, 2, z, cu);
                if (z % 12 == 0 && z > -30 && z < 26) {
                    v.zet(x, 3, z, Model.LANTAARN);
                }
            }
        }
        // the paddle boxes: an arch over each wheel, a gold rim and a pink guh emblem on the outside
        for (int kant = -1; kant <= 1; kant += 2) {
            for (int xa = 9; xa <= 14; xa++) {
                int x = kant > 0 ? xa : -xa - 1;
                for (int y = 0; y <= 8; y++) {
                    for (int z = -8; z <= 7; z++) {
                        double d = Math.hypot(y + 0.5 - 1, z + 0.5);
                        boolean buiten = xa == 14;
                        if ((buiten && d <= 7.4) || (!buiten && d > 6.4 && d <= 7.4)) {
                            BlockState s = buiten ? (d > 6.4 ? goud : d < 2.6 ? Model.ROZE : cu) : cu;
                            v.zet(x, y, z, s);
                        }
                    }
                }
                if (xa == 14) {
                    int ox = kant > 0 ? x + 1 : x - 1;
                    v.zet(ox, 2, -1, Model.ZWART).zet(ox, 2, 1, Model.ZWART).zet(ox, 4, -2, Model.MAGENTA).zet(ox, 4, 2, Model.MAGENTA);
                }
            }
        }
        // the deckhouse (brick, glowing windows, teal roof) and the wheelhouse on top at the front
        for (int z = -14; z <= 14; z++) {
            for (int x = -5; x <= 4; x++) {
                for (int y = 2; y <= 6; y++) {
                    boolean rand = x == -5 || x == 4 || z == -14 || z == 14;
                    if (!rand) {
                        continue;
                    }
                    boolean raam = y == 4 && ((x == -5 || x == 4) ? Math.floorMod(z, 3) == 0 : Math.floorMod(x, 3) == 0);
                    v.zet(x, y, z, raam ? Model.PAREL : BAKSTEEN);
                }
            }
        }
        v.blok(-6, 7, -15, 5, 7, 15, Model.CUO);
        v.blok(-3, 8, 9, 2, 11, 13, eik).blok(-2, 10, 13, 1, 10, 13, Model.GLAS).blok(-3, 10, 9, -3, 10, 12, Model.GLAS)
                .blok(2, 10, 9, 2, 10, 12, Model.GLAS).blok(-4, 12, 8, 3, 12, 14, goud);
        // two funnels with gold bands and glowing pink rings
        for (int fz : new int[]{3, -6}) {
            for (int y = 8; y <= 18; y++) {
                v.cilinderY(0, fz, y, y, 2.3, 1.2, y == 18 || y == 16 ? goud : y == 12 ? Model.PAREL : cu);
            }
        }
        // the vads boiler: a pink glass dome with a glowing core between the funnels
        v.bol(0, 8.5, -1.5, 2.6, 1.7, Model.ROZE_GLAS);
        v.bol(0, 8.5, -1.5, 1.6, 0, Model.PAREL);
        // the guh figurehead at the bow
        v.blok(-2, -1, 30, 1, 3, 33, Model.ROZE).blok(-2, 4, 31, -2, 5, 32, Model.MAGENTA).blok(1, 4, 31, 1, 5, 32, Model.MAGENTA);
        v.zet(-2, 2, 34, Model.ZWART).zet(1, 2, 34, Model.ZWART).zet(-1, 0, 34, Model.MAGENTA).zet(0, 0, 34, Model.MAGENTA);
        // the captain guh by the wheelhouse, with his cap
        v.blok(-1, 8, 15, 0, 9, 16, Model.ROZE).blok(-1, 10, 15, 0, 10, 16, donker).zet(-1, 10, 17, goud).zet(0, 10, 17, goud);
        v.zet(-1, 9, 17, Model.ZWART).zet(0, 9, 17, Model.ZWART);
        Mesh.Bouwer b = Mesh.bouwer().voxels(v, 0.5f, 0, 0, 0);
        // the masts
        b.staaf(0, 1, 12.5f, 0, 11.5f, 12.5f, 0.25f, Model.DONKER, 0xFFFFFFFF, 0);
        b.staaf(0, 1, -13.5f, 0, 10.5f, -13.5f, 0.25f, Model.DONKER, 0xFFFFFFFF, 0);
        b.staaf(-2.5f, 8f, 12.5f, 2.5f, 8f, 12.5f, 0.15f, Model.DONKER, 0xFFFFFFFF, 0);
        romp = b.klaar();

        Voxels r = new Voxels();
        r.ringX(0, 3, 0, 0, 4.0, 5.2, goud);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            for (int x = 0; x <= 3; x++) {
                r.lijn(x + 0.5, 1.0 * Math.cos(a), 1.0 * Math.sin(a), x + 0.5, 5.0 * Math.cos(a), 5.0 * Math.sin(a), 0, x == 0 || x == 3 ? cu : Model.CUO);
            }
        }
        r.ringX(0, 3, 0, 0, 0, 1.2, goud);
        rad = Mesh.bouwer().voxels(r, 0.5f, 2, 0, 0).klaar();

        Voxels f = new Voxels();
        for (int z = 0; z < 10; z++) {
            for (int y = 0; y < 5; y++) {
                if (z > 6 && Math.abs(y - 2) > 9 - z) {
                    continue;   // (a swallowtail)
                }
                f.zet(0, y, -z, (y + z / 3) % 2 == 0 ? Model.ROZE_BETON : Model.CUO);
            }
        }
        vlag = Mesh.bouwer().voxels(f, 0.25f, 0.5f, 5, 0).klaar();

        Voxels p = new Voxels();
        p.blok(-44, 0, -4, -18, 0, 3, eik).blok(-44, 1, -4, -18, 1, -4, cu).blok(-44, 1, 3, -18, 1, 3, cu);
        plank = Mesh.bouwer().voxels(p, 0.25f, 0, 1, 0).klaar();
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        zorg();
        float afstand = (float) Math.sqrt(s.distanceToCameraSq);
        Tekenaar t = new Tekenaar(-s.yaw, s.lightCoords, afstand, false);
        float golf = s.aanLig ? 0.3f : 1f;
        t.push().zet(0, (float) Math.sin(s.t * 0.8f) * 0.05f * golf, 0).draaiX((float) Math.sin(s.t * 0.9f) * 1.0f * golf)
                .draaiZ((float) Math.sin(s.t * 0.7f) * 1.3f * golf);
        t.deel(romp);
        for (int kant = -1; kant <= 1; kant += 2) {
            t.push().zet(kant * 5.75f, 0.5f, 0).draaiX(s.rader).deel(rad).pop();
        }
        if (s.aanLig) {
            t.push().zet(0, Vadsschip.DEK, -6).deel(plank).pop();
        }
        boolean fijn = t.dichtbij(160);
        if (fijn) {
            float wapper = (float) Math.sin(s.t * 3.1f) * 14f;
            t.push().zet(0, 10.4f, 12.5f).draaiY(wapper).deel(vlag).pop();
            t.push().zet(0, 9.4f, -13.5f).draaiY(-wapper * 0.8f).deel(vlag).pop();
            // the lanterns on the railing and the warm glow of the windows
            for (int z = -24; z <= 24; z += 12) {
                double w = breedte(z) * 0.5;
                t.halo((float) -w, 1.75f, z * 0.5f + 0.25f, 0.9f, Model.alfa(0xFFFFC060, 0.45f));
                t.halo((float) w - 0.5f, 1.75f, z * 0.5f + 0.25f, 0.9f, Model.alfa(0xFFFFC060, 0.45f));
            }
        }
        // the vads boiler glows (stronger while sailing)
        float puls = 0.75f + 0.25f * (float) Math.sin(s.t * 2.2f) + (s.aanLig ? 0 : 0.25f);
        t.halo(0, 4.5f, -0.5f, 2.8f * puls, Model.alfa(Model.VADS, 0.55f));
        if (fijn) {
            t.halo(0, 6.25f, 1.75f, 1.2f, Model.alfa(Model.VADS, 0.4f));
            t.halo(0, 6.25f, -2.75f, 1.2f, Model.alfa(Model.VADS, 0.4f));
        }
        t.pop();
        t.verstuur(pose, collector);
        super.submit(s, pose, collector, camera);
    }
}
