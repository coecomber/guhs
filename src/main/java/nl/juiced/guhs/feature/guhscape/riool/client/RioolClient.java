package nl.juiced.guhs.feature.guhscape.riool.client;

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
import nl.juiced.guhs.feature.guhscape.client.GsMenuRegel;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.client.instellingen.GsInstellingen;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;
import nl.juiced.guhs.feature.guhscape.riool.Kaasbrok;
import nl.juiced.guhs.feature.guhscape.riool.Rattenkoning;
import nl.juiced.guhs.feature.guhscape.riool.RioolFeature;
import nl.juiced.guhs.feature.guhscape.riool.RioolPayloads;
import nl.juiced.guhs.feature.guhscape.riool.Rioolrat;

/**
 * The riool, client side: the renderers (the user's GeckoLib models: the king with his glowmask, the rats with or without their cork
 * hat, the cheese at half size losing a chunk per bite), the menu lines on a cheese chunk ("Wegtrappen" first, "Oppakken",
 * "Onderzoeken"), and over the world the boss bar (name, level, Levenspunten, phase) plus the boss counter above the king: ticks until
 * the next hit and what it is ({@code GsInstellingen "hulp.baasteller"}, standard on).
 */
public final class RioolClient {
    private static final String MAP = "guhscape/riool/";
    static final DataTicket<Integer> OVER = DataTicket.create("guhs_gs_riool_kaas_over", Integer.class);
    private static final Map<Identifier, Boolean> BESTAAT = new ConcurrentHashMap<>();
    @Nullable
    private static volatile RioolPayloads.Teller teller;
    private static long tellerTijd;

    private RioolClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(RioolClient::renderers);
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerBelowAll(Guhs.id("guhscape_riool"), RioolClient::teken));
        RioolPayloads.tellerOntvanger = t -> {
            teller = t.entity() < 0 ? null : t;
            tellerTijd = System.currentTimeMillis();
        };
    }

    // ---- renderers ----------------------------------------------------------------------------------------------------------------

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(RioolFeature.RATTENKONING.get(), Koning::new);
        e.registerEntityRenderer(RioolFeature.RIOOLRAT.get(), c -> new Rat(c, false));
        e.registerEntityRenderer(RioolFeature.ZWERMRATJE.get(), c -> new Rat(c, true));
        e.registerEntityRenderer(RioolFeature.KAASBROK.get(), Kaas::new);
    }

    static boolean bestaat(Identifier id) {
        return BESTAAT.computeIfAbsent(id, i -> Minecraft.getInstance().getResourceManager().getResource(i).isPresent());
    }

    static final class Koning extends GeoEntityRenderer<Rattenkoning, LivingEntityRenderState> {
        Koning(EntityRendererProvider.Context c) {
            super(c, new DefaultedEntityGeoModel<>(Guhs.id(MAP + "gs_rattenkoning")));
            this.shadowRadius = 1.6f;
            withRenderLayer(new Gloed<>(this));
        }

        @Override
        protected AABB getBoundingBoxForCulling(Rattenkoning b) {
            return b.getBoundingBox().inflate(4);
        }
    }

    static final class Rat extends GeoEntityRenderer<Rioolrat, LivingEntityRenderState> {
        private final boolean kurkje;

        Rat(EntityRendererProvider.Context c, boolean kurkje) {
            super(c, new DefaultedEntityGeoModel<>(Guhs.id(MAP + "gs_rioolratje")));
            this.kurkje = kurkje;
            this.shadowRadius = 0.35f;
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots bones) {
            if (!kurkje) {
                bones.ifPresent("kurkje", s -> s.skipRender(true).skipChildrenRender(true));
            }
        }
    }

    static final class Kaas extends GeoEntityRenderer<Kaasbrok, LivingEntityRenderState> {
        Kaas(EntityRendererProvider.Context c) {
            super(c, new DefaultedEntityGeoModel<>(Guhs.id(MAP + "gs_kaasbrok")));
            withScale(0.5f);
            this.shadowRadius = 0.4f;
        }

        @Override
        public void addRenderData(Kaasbrok k, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(OVER, k.over());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots bones) {
            int over = info.getOrDefaultGeckolibData(OVER, Kaasbrok.HAPPEN);
            int weg = Math.min(4, Kaasbrok.HAPPEN - over);   // (5 bites, 4 chunks: the last bite takes the rest)
            for (int i = 1; i <= weg; i++) {
                bones.ifPresent("hap_" + i, s -> s.skipRender(true).skipChildrenRender(true));
            }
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

    // ---- the menu on a cheese chunk (GsInvoer hook) ---------------------------------------------------------------------------------

    private static final int GEEL = 0xFFFFFF00;

    public static void regels(List<GsMenuRegel> uit, double gx, double gy) {
        Kaasbrok k = onder(gx, gy);
        if (k == null) {
            return;
        }
        Component naam = Component.translatable("entity.guhs.gs_kaasbrok").withColor(GEEL);
        int id = k.getId();
        uit.add(0, new GsMenuRegel(Component.translatable("gui.guhs.guhscape.riool.actie.trappen"), naam, () -> stuur("riool_trap", id, k)));
        uit.add(1, new GsMenuRegel(Component.translatable("gui.guhs.guhscape.riool.actie.pakken"), naam, () -> stuur("riool_pak", id, k)));
        uit.add(new GsMenuRegel(Component.translatable("gui.guhs.guhscape.actie.onderzoeken"), naam, () -> stuur("riool_onderzoek", id, k)));
    }

    private static void stuur(String actie, int id, Entity e) {
        ClientPacketDistributor.sendToServer(new GsPayloads.Klik(actie, id, e.blockPosition()));
    }

    @Nullable
    static Kaasbrok onder(double gx, double gy) {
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
        AABB zoek = new AABB(van, van.add(s[1].scale(Math.min(bereik, blokAfstand + 2)))).inflate(1.5);
        Kaasbrok best = null;
        double bestAfstand = Double.MAX_VALUE;
        for (Kaasbrok k : level.getEntitiesOfClass(Kaasbrok.class, zoek, k -> !k.isRemoved() && k.over() > 0 && nl.juiced.guhs.feature.guhscape.client.GsPicker.zichtbaar(k))) {
            Optional<Vec3> raak = k.getBoundingBox().inflate(0.25).clip(van, naar);
            if (raak.isPresent()) {
                double a = raak.get().distanceTo(van);
                if (a <= blokAfstand + 0.8 && a < bestAfstand) {
                    best = k;
                    bestAfstand = a;
                }
            }
        }
        return best;
    }

    // ---- boss bar and counter -----------------------------------------------------------------------------------------------------

    private static final int[] KLEUR = {0xFFFF5040, 0xFF50F050, 0xFFF0D040, 0xFFC0C0C0, 0xFFFFA830, 0xFFC08850};
    private static final String[] SOORT = {"klap", "magie", "boog", "puin", "kaas", "zwerm"};

    static void teken(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        RioolPayloads.Teller t = teller;
        if (t == null || !GsCamera.actief() || mc.level == null || mc.options.hideGui || System.currentTimeMillis() - tellerTijd > 3000) {
            return;
        }
        Font font = mc.font;
        // the boss bar, top middle
        int w = 180, x = g.guiWidth() / 2 - w / 2, y = 6;
        Component naam = Component.translatable("entity.guhs.gs_rattenkoning").append(" ").append(Component.translatable("gui.guhs.guhscape.level", nl.juiced.guhs.feature.guhscape.riool.Rattenkoning.LEVEL));
        g.fill(x - 3, y - 3, x + w + 3, y + 22, 0xB0101010);
        g.text(font, naam, x + w / 2 - font.width(naam) / 2, y, 0xFFFFE070, true);
        int groen = Math.round(w * Mth.clamp(t.hp() / (float) Math.max(1, t.max()), 0f, 1f));
        g.fill(x, y + 11, x + groen, y + 18, 0xFF30C040);
        g.fill(x + groen, y + 11, x + w, y + 18, 0xFFC02020);
        String hp = t.hp() + " / " + t.max();
        g.text(font, hp, x + w / 2 - font.width(hp) / 2, y + 11, 0xFFFFFFFF, true);
        Component fase = Component.translatable("gui.guhs.guhscape.riool.fase", t.fase());
        g.text(font, fase, x + w + 6, y + 11, 0xFFD0D0D0, true);
        // the counter above him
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
        int kleur = KLEUR[Math.min(KLEUR.length - 1, t.soort())];
        Component label = Component.translatable("gui.guhs.guhscape.riool.teller." + SOORT[Math.min(SOORT.length - 1, t.soort())]);
        String getal = Integer.toString(t.ticks());
        int bw = Math.max(font.width(label), 10) + font.width(getal) + 14;
        int bx = (int) Math.round(s[0]) - bw / 2, by = Math.max(y + 28, (int) Math.round(s[1]) - 8);   // (never over the boss bar)
        g.fill(bx, by, bx + bw, by + 13, 0xC0000000);
        g.fill(bx, by, bx + bw, by + 1, kleur);
        g.fill(bx, by + 12, bx + bw, by + 13, kleur);
        g.text(font, label, bx + 4, by + 3, kleur, true);
        g.text(font, getal, bx + bw - 4 - font.width(getal), by + 3, t.ticks() <= 1 ? 0xFFFF4040 : 0xFFFFFFFF, true);
    }
}
