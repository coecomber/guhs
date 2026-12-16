package nl.juiced.guhs.feature.guhscape.baas2.client;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhRenderTypes;
import nl.juiced.guhs.feature.guhscape.baas2.Baas2Baas;
import nl.juiced.guhs.feature.guhscape.baas2.Baas2Feature;
import nl.juiced.guhs.feature.guhscape.baas2.Baas2Payloads;
import nl.juiced.guhs.feature.guhscape.baas2.Dutkrab;
import nl.juiced.guhs.feature.guhscape.baas2.Reuzenmol;
import nl.juiced.guhs.feature.guhscape.baas2.Snotje;
import nl.juiced.guhs.feature.guhscape.client.GsMenuRegel;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.client.instellingen.GsInstellingen;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;

/**
 * The golf-4 bosses of bazenB, client side: the renderers (the user's GeckoLib models under {@code geckolib/.../entity/guhscape/<id>},
 * glowmask full bright where there is one, bones hidden as {@code verborgen_botten.json} says: the mole's clod except during its throw,
 * the ordinary dutkrab = Opa Dutkrab at 0.35 without his cap), the menu line "Aanporren" instead of "Aanvallen" on a sleeping boss, and
 * over the world the boss bar (name, level, Levenspunten, phase) plus the boss counter above the boss ({@code hulp.baasteller}).
 */
public final class Baas2Client {
    private static final String MAP = "guhscape/";
    static final DataTicket<Integer> TOON = DataTicket.create("guhs_gs_baas2_toon", Integer.class);
    private static final Map<Identifier, Boolean> BESTAAT = new ConcurrentHashMap<>();
    @Nullable
    private static volatile Baas2Payloads.Teller teller;
    private static long tellerTijd;
    /** The Zeevads is drawn this much bigger (his head should fill his 3 x 3; the model's head is one block wide). */
    public static final float ZEEVADS_SCHAAL = 2.0f;

    private Baas2Client() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(Baas2Client::renderers);
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerBelowAll(Guhs.id("guhscape_baas2"), Baas2Client::teken));
        Baas2Payloads.tellerOntvanger = t -> {
            teller = t.entity() < 0 ? null : t;
            tellerTijd = System.currentTimeMillis();
        };
    }

    // ---- renderers ----------------------------------------------------------------------------------------------------------------

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Baas2Feature.REUZENMOL.get(), c -> new Baas<>(c, "reuzenmol", 1.0f, 1.6f));
        e.registerEntityRenderer(Baas2Feature.ZEEVADS.get(), c -> new Baas<>(c, "zeevads", ZEEVADS_SCHAAL, 0f));
        e.registerEntityRenderer(Baas2Feature.REUZENDUTKRAB.get(), c -> new Baas<>(c, "reuzendutkrab", 1.0f, 1.5f));
        e.registerEntityRenderer(Baas2Feature.HATSJOERAK.get(), c -> new Baas<>(c, "hatsjoerak", 1.0f, 3.0f));
        e.registerEntityRenderer(Baas2Feature.SNOTJE.get(), Snot::new);
        e.registerEntityRenderer(Baas2Feature.DUTKRAB.get(), Krabje::new);
    }

    static boolean bestaat(Identifier id) {
        return BESTAAT.computeIfAbsent(id, i -> Minecraft.getInstance().getResourceManager().getResource(i).isPresent());
    }

    static final class Baas<T extends Baas2Baas> extends GeoEntityRenderer<T, LivingEntityRenderState> {
        private final String id;

        Baas(EntityRendererProvider.Context c, String id, float schaal, float schaduw) {
            super(c, new DefaultedEntityGeoModel<>(Guhs.id(MAP + id)));
            this.id = id;
            if (schaal != 1.0f) {
                withScale(schaal);
            }
            this.shadowRadius = schaduw;
            withRenderLayer(new Gloed<>(this));
        }

        @Override
        protected AABB getBoundingBoxForCulling(T b) {
            return b.getBoundingBox().inflate(id.equals("zeevads") ? 10 : 6);
        }

        @Override
        public void addRenderData(T b, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(TOON, b.toon());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots bones) {
            if (id.equals("reuzenmol") && (info.getOrDefaultGeckolibData(TOON, 0) & Reuzenmol.KLUIT) == 0) {
                bones.ifPresent("kluit", s -> s.skipRender(true).skipChildrenRender(true));
            }
        }

        /**
         * The Zeevads: his head (28 px in front of the model's origin, at -Z) over his tile, the body trailing behind in the sea.
         * GeckoLib has already scaled and turned the pose stack here (super), so this is model space: +Z = backwards, in model blocks.
         */
        @Override
        public void adjustRenderPose(RenderPassInfo<LivingEntityRenderState> info) {
            super.adjustRenderPose(info);
            if (id.equals("zeevads")) {
                info.poseStack().translate(0, 0, 28.0 / 16.0);
            }
        }
    }

    static final class Snot extends GeoEntityRenderer<Snotje, LivingEntityRenderState> {
        Snot(EntityRendererProvider.Context c) {
            super(c, new DefaultedEntityGeoModel<>(Guhs.id(MAP + "snotje")));
            this.shadowRadius = 0.3f;
        }
    }

    /** The ordinary dutkrab: Opa Dutkrab's model at 0.35, without the sleeping cap. */
    static final class Krabje extends GeoEntityRenderer<Dutkrab, LivingEntityRenderState> {
        Krabje(EntityRendererProvider.Context c) {
            super(c, new DefaultedEntityGeoModel<>(Guhs.id(MAP + "reuzendutkrab")));
            withScale(0.35f);
            this.shadowRadius = 0.4f;
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots bones) {
            bones.ifPresent("slaapmuts", s -> s.skipRender(true).skipChildrenRender(true));
        }
    }

    /** The glowing pixels ({@code _glowmask.png}), full bright on top. */
    static final class Gloed<T extends LivingEntity & GeoEntity> extends GeoRenderLayer<T, Void, LivingEntityRenderState> {
        Gloed(com.geckolib.renderer.base.GeoRenderer<T, Void, LivingEntityRenderState> r) {
            super(r);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> info, SubmitNodeCollector collector) {
            if (!info.willRender()) {
                return;
            }
            Identifier t = getRenderer().getGeoModel().getTextureResource((GeoRenderState) info.renderState());
            Identifier g = Identifier.fromNamespaceAndPath(t.getNamespace(), t.getPath().replace(".png", "_glowmask.png"));
            if (bestaat(g)) {
                getRenderer().submitRenderTasks(info, collector.order(1), GuhRenderTypes.eyes(g));
            }
        }
    }

    // ---- "Aanporren" a sleeping boss (GsInvoer hook) --------------------------------------------------------------------------------

    public static void regels(List<GsMenuRegel> uit, double gx, double gy) {
        Baas2Baas b = onder(gx, gy);
        if (b == null || b.houding() != Baas2Baas.SLAAP) {
            return;
        }
        String sleutel = b.basisStats().naamSleutel();
        int id = b.getId();
        for (int i = 0; i < uit.size(); i++) {
            GsMenuRegel r = uit.get(i);
            if (r.doel() != null && r.doel().getContents() instanceof TranslatableContents t && sleutel.equals(t.getKey())
                    && r.actie().getContents() instanceof TranslatableContents a && "gui.guhs.guhscape.actie.aanvallen".equals(a.getKey())) {
                uit.set(i, new GsMenuRegel(Component.translatable("gui.guhs.guhscape.baas2.actie.porren"), r.doel(),
                        () -> ClientPacketDistributor.sendToServer(new GsPayloads.Klik("baas2_por", id, b.blockPosition()))));
                return;
            }
        }
    }

    @Nullable
    static Baas2Baas onder(double gx, double gy) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            return null;
        }
        Vec3[] s = GsCamera.straal(gx, gy);
        double bereik = 90;
        Vec3 van = s[0], naar = van.add(s[1].scale(bereik));
        BlockHitResult blok = nl.juiced.guhs.feature.guhscape.client.GsPicker.clip(level, van, naar);
        double blokAfstand = blok.getType() == HitResult.Type.MISS ? bereik : blok.getLocation().distanceTo(van);
        AABB zoek = new AABB(van, van.add(s[1].scale(Math.min(bereik, blokAfstand + 2)))).inflate(4);
        Baas2Baas best = null;
        double bestAfstand = Double.MAX_VALUE;
        for (Baas2Baas b : level.getEntitiesOfClass(Baas2Baas.class, zoek, b -> !b.isRemoved() && nl.juiced.guhs.feature.guhscape.client.GsPicker.zichtbaar(b))) {
            Optional<Vec3> raak = b.getBoundingBox().inflate(0.12).clip(van, naar);
            if (raak.isPresent()) {
                double a = raak.get().distanceTo(van);
                if (a <= blokAfstand + 0.8 && a < bestAfstand) {
                    best = b;
                    bestAfstand = a;
                }
            }
        }
        return best;
    }

    // ---- boss bar and counter -----------------------------------------------------------------------------------------------------

    private static final int[] KLEUR = {0xFFFF5040, 0xFF60A0FF, 0xFFF0D040, 0xFFC08850, 0xFF40C8FF, 0xFFB8B8B8, 0xFFFF8A20, 0xFFFF5A00, 0xFFE03060,
            0xFFA8E8FF, 0xFF90F070, 0xFFFFE070};

    static void teken(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Baas2Payloads.Teller t = teller;
        if (t == null || !GsCamera.actief() || mc.level == null || mc.options.hideGui || System.currentTimeMillis() - tellerTijd > 3000) {
            return;
        }
        Font font = mc.font;
        int w = 180, x = g.guiWidth() / 2 - w / 2, y = 6;
        Component naam = Component.translatable("entity.guhs.gs_" + t.baas()).append(" ").append(Component.translatable("gui.guhs.guhscape.level", t.level()));
        g.fill(x - 3, y - 3, x + w + 3, y + 22, 0xB0101010);
        g.text(font, naam, x + w / 2 - font.width(naam) / 2, y, 0xFFFFE070, true);
        int groen = Math.round(w * Mth.clamp(t.hp() / (float) Math.max(1, t.max()), 0f, 1f));
        g.fill(x, y + 11, x + groen, y + 18, 0xFF30C040);
        g.fill(x + groen, y + 11, x + w, y + 18, 0xFFC02020);
        String hp = t.hp() + " / " + t.max();
        g.text(font, hp, x + w / 2 - font.width(hp) / 2, y + 11, 0xFFFFFFFF, true);
        Component fase = Component.translatable("gui.guhs.guhscape.baas2.fase", t.fase());
        g.text(font, fase, x + w + 6, y + 11, 0xFFD0D0D0, true);
        if (!GsInstellingen.aan("hulp.baasteller", true) || t.soort() < 0 || t.ticks() < 0) {
            return;
        }
        Entity e = mc.level.getEntity(t.entity());
        if (e == null) {
            return;
        }
        float partial = delta.getGameTimeDeltaPartialTick(false);
        double[] s = GsCamera.opScherm(e.getPosition(partial).add(0, e.getBbHeight() + 1.0, 0));
        if (s == null) {
            return;
        }
        int soort = Math.min(Baas2Payloads.Teller.NAAM.length - 1, t.soort());
        int kleur = KLEUR[soort];
        Component label = Component.translatable("gui.guhs.guhscape.baas2.teller." + Baas2Payloads.Teller.NAAM[soort]);
        String getal = Integer.toString(t.ticks());
        int bw = Math.max(font.width(label), 10) + font.width(getal) + 14;
        int bx = (int) Math.round(s[0]) - bw / 2, by = Math.max(y + 28, (int) Math.round(s[1]) - 8);
        g.fill(bx, by, bx + bw, by + 13, 0xC0000000);
        g.fill(bx, by, bx + bw, by + 1, kleur);
        g.fill(bx, by + 12, bx + bw, by + 13, kleur);
        g.text(font, label, bx + 4, by + 3, kleur, true);
        g.text(font, getal, bx + bw - 4 - font.width(getal), by + 3, t.ticks() <= 1 ? 0xFFFF4040 : 0xFFFFFFFF, true);
    }
}
