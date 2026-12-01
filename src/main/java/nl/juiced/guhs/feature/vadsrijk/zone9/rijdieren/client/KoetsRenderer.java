package nl.juiced.guhs.feature.vadsrijk.zone9.rijdieren.client;

import javax.annotation.Nullable;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierEntity;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.client.EconomieClient;
import nl.juiced.guhs.feature.vadsrijk.zone9.rijdieren.Muizen;

/**
 * The Pompoenkoets: the normal mount renderer, with its two mice (bones of the same model) put where {@link Muizen} says they are in the
 * world. No mice in a screen, on a statue or far away.
 */
public class KoetsRenderer extends EconomieClient.RijdierRenderer {
    /** Per mouse {right, up, forward (blocks), turn (radians), how much of it is there}; null = no mice. */
    private static final DataTicket<float[][]> MUIZEN = DataTicket.create("guhs_vr_z9_koets_muizen", float[][].class);
    private static final String[] BOT = {"muis_l", "muis_r"};
    private static final double VER_SQ = 48 * 48;

    public KoetsRenderer(EntityRendererProvider.Context context) {
        super(context, RijdierSoort.POMPOENKOETS);
        this.shadowRadius = 1.0f;
    }

    @Override
    public void addRenderData(RijdierEntity r, @Nullable Void related, LivingEntityRenderState state, float pt) {
        super.addRenderData(r, related, state, pt);
        Muizen m = r.voorbeeld || r.silhouet || state.distanceToCameraSq > VER_SQ ? null : Z9RijdierenClient.muizen(r);
        if (m == null) {
            return;
        }
        float[][] uit = new float[2][];
        float yaw = Mth.rotLerp(pt, r.yBodyRotO, r.yBodyRot);
        for (int i = 0; i < 2; i++) {
            Muizen.Muis x = m.muizen[i];
            float[] p = Muizen.inModel(x.op(pt), Mth.rotLerp(pt, x.yawO, x.yaw), r.getPosition(pt), yaw);
            uit[i] = new float[] {p[0], p[1], p[2], p[3], Mth.lerp(pt, x.zichtO, x.zicht)};
        }
        state.addGeckolibData(MUIZEN, uit);
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots bones) {
        super.adjustModelBonesForRender(info, bones);
        float[][] m = info.getOrDefaultGeckolibData(MUIZEN, null);
        for (int i = 0; i < 2; i++) {
            float[] p = m == null ? null : m[i];
            bones.ifPresent(BOT[i], b -> {
                if (p == null || p[4] <= 0.02f) {
                    b.skipRender(true).skipChildrenRender(true);
                    return;
                }
                // (a bone's x runs the other way than the drawn x: the drawn +x is the coach's right)
                b.setTranslateX(-p[0] * 16).setTranslateY(p[1] * 16).setTranslateZ(-p[2] * 16).setRotY(p[3]).setScale(p[4], p[4], p[4]);
            });
        }
    }

    @Override
    protected AABB getBoundingBoxForCulling(RijdierEntity r) {
        return super.getBoundingBoxForCulling(r).inflate(2.5, 1.5, 2.5);
    }
}
