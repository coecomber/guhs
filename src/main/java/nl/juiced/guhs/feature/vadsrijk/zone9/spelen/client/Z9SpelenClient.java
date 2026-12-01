package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.Z9Linksom;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.Z9SpelPayloads;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.Z9SpelenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Ding;

/** Zone 9, slice spelen: the client side: the game things ({@link Z9Vorm}) and the two left boots (your steps turn to the left). */
public final class Z9SpelenClient {
    private static int staat;

    private Z9SpelenClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(Z9SpelenRegistry.DING.get(), DingRenderer::new));
        Z9SpelPayloads.staatOntvanger = s -> staat = s;
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> staat = 0);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.Clone e) -> staat = 0);
        NeoForge.EVENT_BUS.addListener((MovementInputUpdateEvent e) -> {
            if (e.getEntity() instanceof LocalPlayer p) {
                boolean links = (staat & Z9SpelPayloads.LINKS) != 0;
                if (links && p.input.getClass() == KeyboardInput.class) {
                    p.input = new LinkerInput();
                } else if (!links && p.input instanceof LinkerInput) {
                    p.input = new KeyboardInput(Minecraft.getInstance().options);
                }
            }
        });
    }

    /** Two left boots: the normal keys, but every step goes to the left of where you want. */
    private static final class LinkerInput extends KeyboardInput {
        LinkerInput() {
            super(Minecraft.getInstance().options);
        }

        @Override
        public void tick() {
            super.tick();
            this.moveVector = links(this.moveVector, Z9Linksom.TREK);
        }
    }

    /** A step (x = to the left, y = forward) turned to the left. */
    static Vec2 links(Vec2 m, float graden) {
        float a = graden * Mth.DEG_TO_RAD, c = Mth.cos(a), s = Mth.sin(a);
        return new Vec2(m.x * c + m.y * s, m.y * c - m.x * s);
    }

    static class DingRenderer extends EntityRenderer<Z9Ding, DingRenderer.State> {
        private static final Identifier PAPIER = Guhs.id("textures/vadsrijk/z9spelen/papier.png");

        static class State extends EntityRenderState {
            Z9Vorm vorm;
            float yaw, rol;
            Z9Ding.Soort soort;
        }

        DingRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public State createRenderState() {
            return new State();
        }

        @Override
        public void extractRenderState(Z9Ding d, State s, float partial) {
            super.extractRenderState(d, s, partial);
            s.soort = d.soort();
            s.vorm = s.soort == Z9Ding.Soort.ZIT ? null : Z9Vorm.van(s.soort, d.kleur());
            s.yaw = Mth.rotLerp(partial, d.yRotO, d.getYRot());
            s.rol = Mth.rotLerp(partial, d.rolO, d.rol());
        }

        @Override
        public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            Z9Vorm v = s.vorm;
            if (v == null) {
                return;
            }
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180 - s.yaw));
            if (s.rol != 0) {
                float m = s.soort == Z9Ding.Soort.BAL ? 0.5f : 0.2f;
                pose.translate(0, m, 0);
                pose.mulPose(s.soort == Z9Ding.Soort.BAL ? Axis.ZP.rotationDegrees(s.rol) : Axis.XP.rotationDegrees(s.rol));
                pose.translate(0, -m, 0);
            }
            int licht = s.soort == Z9Ding.Soort.VLAK ? 0xF000F0 : s.lightCoords;
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(PAPIER), (p, vc) -> v.teken(p, vc, licht));
            pose.popPose();
            super.submit(s, pose, collector, camera);
        }

        @Override
        protected AABB getBoundingBoxForCulling(Z9Ding d) {
            return d.getBoundingBox().inflate(1.5);
        }
    }
}
