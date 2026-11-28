package nl.juiced.guhs.feature.vadsrijk.contra.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import nl.juiced.guhs.feature.vadsrijk.zone7.stad.TramCabine;

/** Z7-STAD: draws the ride cabin of the zweeftram (the same cabin as on the ring, {@link TramModel#tekenCabine}). */
public class TramCabineRenderer extends EntityRenderer<TramCabine, TramCabineRenderer.State> {
    public static class State extends EntityRenderState {
        float yaw, t;
        boolean rijdt;
    }

    public TramCabineRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0;
    }

    @Override
    protected AABB getBoundingBoxForCulling(TramCabine e) {
        return e.getBoundingBox().inflate(3, 5, 3);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TramCabine e, State s, float partial) {
        super.extractRenderState(e, s, partial);
        float a = e.hoek(partial);
        s.yaw = (float) Math.toDegrees(a) + (e.richting() >= 0 ? 0 : 180);
        s.t = (e.level().getGameTime() % 1728000L + partial) / 20f;
        s.rijdt = e.rijdt();
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        TramModel.zorgCabine();
        float afstand = (float) Math.sqrt(s.distanceToCameraSq);
        Tekenaar t = new Tekenaar(-s.yaw, s.lightCoords, afstand, false);
        TramModel.tekenCabine(t, true, s.rijdt ? (float) Math.sin(s.t * 1.7f) * 1.2f : 0);
        t.verstuur(pose, collector);
        super.submit(s, pose, collector, camera);
    }
}
