package nl.juiced.guhs.feature.guhscape.baas3.client;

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
import nl.juiced.guhs.feature.guhscape.baas3.Baas3Feature;
import nl.juiced.guhs.feature.guhscape.baas3.Baas3Payloads;
import nl.juiced.guhs.feature.guhscape.baas3.Mijnworm;
import nl.juiced.guhs.feature.guhscape.baas3.GsBaas3;
import nl.juiced.guhs.feature.guhscape.baas3.Prutsel;
import nl.juiced.guhs.feature.guhscape.client.GsMenuRegel;
import nl.juiced.guhs.feature.guhscape.client.camera.GsCamera;
import nl.juiced.guhs.feature.guhscape.client.instellingen.GsInstellingen;
import nl.juiced.guhs.feature.guhscape.kern.GsPayloads;

/**
 * The bosses of pakket baas3, client side: the renderers (the user's GeckoLib models with their glowmask; Roetsnoet is the draak model
 * with texture {@code draak_roetsnoet} at 1.1, Prutsel the demon model with texture {@code demon_prutsel}; the Mijnworm's grit only
 * while he spits and nothing of him while he is under the ground), the menu line ("Verbannen" a sagging Prutsel), and over the world
 * the boss bar (name, level, Levenspunten, status) plus the boss counter above the boss ({@code GsInstellingen "hulp.baasteller"}).
 * The bar goes out by itself 3 s after the last message (another boss agent's {@code baas uit} does not know this bar).
 */
public final class Baas3Client {
    private static final String MAP = "guhscape/";
    static final DataTicket<Integer> BOTTEN = DataTicket.create("guhs_gs_baas3_botten", Integer.class);
    static final DataTicket<Integer> HOUDING = DataTicket.create("guhs_gs_baas3_houding", Integer.class);
    private static final Map<Identifier, Boolean> BESTAAT = new ConcurrentHashMap<>();
    @Nullable
    private static volatile Baas3Payloads.Teller teller;
    private static long tellerTijd;

    private Baas3Client() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(Baas3Client::renderers);
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerBelowAll(Guhs.id("guhscape_baas3"), Baas3Client::teken));
        Baas3Payloads.tellerOntvanger = t -> {
            teller = t.entity() < 0 ? null : t;
            tellerTijd = System.currentTimeMillis();
        };
    }

    // ---- renderers ----------------------------------------------------------------------------------------------------------------

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Baas3Feature.MIJNWORM.get(), c -> new Baas<>(c, "mijnworm", "mijnworm", 1.0f, 2.0f));
        e.registerEntityRenderer(Baas3Feature.ROETSNOET.get(), c -> new Baas<>(c, "draak", "draak_roetsnoet", 1.1f, 2.0f));
        e.registerEntityRenderer(Baas3Feature.PRUTSEL.get(), c -> new Baas<>(c, "demon", "demon_prutsel", 1.0f, 0.9f));
    }

    static boolean bestaat(Identifier id) {
        return BESTAAT.computeIfAbsent(id, i -> Minecraft.getInstance().getResourceManager().getResource(i).isPresent());
    }

    static final class Baas<T extends GsBaas3> extends GeoEntityRenderer<T, LivingEntityRenderState> {
        private final String model;

        /** {@code model}: the geo + animations; {@code textuur}: its texture variant (the glowmask follows it). */
        Baas(EntityRendererProvider.Context c, String model, String textuur, float schaal, float schaduw) {
            super(c, new DefaultedEntityGeoModel<T>(Guhs.id(MAP + model)) {
                private final Identifier tex = Guhs.id("textures/entity/" + MAP + textuur + ".png");

                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    return tex;
                }
            });
            this.model = model;
            this.shadowRadius = schaduw;
            if (schaal != 1.0f) {
                withScale(schaal);
            }
            withRenderLayer(new Gloed<>(this));
        }

        @Override
        protected AABB getBoundingBoxForCulling(T b) {
            return b.getBoundingBox().inflate(4);
        }

        @Override
        public void addRenderData(T b, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(BOTTEN, b.botZichtbaar(0) ? 1 : 0);
            state.addGeckolibData(HOUDING, b.houding());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots bones) {
            boolean toon = info.getOrDefaultGeckolibData(BOTTEN, 0) != 0;
            int houding = info.getOrDefaultGeckolibData(HOUDING, 0);
            if ("mijnworm".equals(model)) {
                if (!toon) {
                    verberg(bones, "gruis");   // (verborgen_botten.json: only while he spits)
                }
                if (houding == Mijnworm.ONDER) {   // (under the ground: nothing of him)
                    verberg(bones, "root");
                }
            }
        }

        private static void verberg(BoneSnapshots bones, String bot) {
            bones.ifPresent(bot, s -> s.skipRender(true).skipChildrenRender(true));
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

    // ---- menu lines (GsInvoer hook) -------------------------------------------------------------------------------------------------

    private static final int GEEL = 0xFFFFFF00;

    public static void regels(List<GsMenuRegel> uit, double gx, double gy) {
        Prutsel p = onder(gx, gy, Prutsel.class);
        if (p != null && p.houding() == Prutsel.VERZWAKT) {
            Component naam = Component.translatable("entity.guhs.gs_prutsel").withColor(GEEL);
            int id = p.getId();
            uit.add(0, new GsMenuRegel(Component.translatable("gui.guhs.guhscape.baas3.actie.verbannen"), naam, () -> stuur("baas3_verban", id, p)));
        }
    }

    private static void stuur(String actie, int id, Entity e) {
        ClientPacketDistributor.sendToServer(new GsPayloads.Klik(actie, id, e.blockPosition()));
    }

    @Nullable
    static <T extends Entity> T onder(double gx, double gy, Class<T> soort) {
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
        T best = null;
        double bestAfstand = Double.MAX_VALUE;
        for (T k : level.getEntitiesOfClass(soort, zoek, k -> !k.isRemoved() && nl.juiced.guhs.feature.guhscape.client.GsPicker.zichtbaar(k))) {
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

    static void teken(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Baas3Payloads.Teller t = teller;
        if (t == null || !GsCamera.actief() || mc.level == null || mc.options.hideGui || System.currentTimeMillis() - tellerTijd > 3000) {
            return;
        }
        Font font = mc.font;
        int w = 180, x = g.guiWidth() / 2 - w / 2, y = 6;
        Component naam = Component.translatable(t.naam()).append(" ").append(Component.translatable("gui.guhs.guhscape.level", t.level()));
        boolean status = !t.status().isEmpty();
        g.fill(x - 3, y - 3, x + w + 3, y + (status ? 32 : 22), 0xB0101010);
        g.text(font, naam, x + w / 2 - font.width(naam) / 2, y, 0xFFFFE070, true);
        int groen = Math.round(w * Mth.clamp(t.hp() / (float) Math.max(1, t.max()), 0f, 1f));
        g.fill(x, y + 11, x + groen, y + 18, 0xFF30C040);
        g.fill(x + groen, y + 11, x + w, y + 18, 0xFFC02020);
        String hp = t.hp() + " / " + t.max();
        g.text(font, hp, x + w / 2 - font.width(hp) / 2, y + 11, 0xFFFFFFFF, true);
        if (status) {
            Component st = Component.translatable("gui.guhs.guhscape.baas3.status." + t.status());
            g.text(font, st, x + w / 2 - font.width(st) / 2, y + 21, 0xFFB0FFB0, true);
        }
        if (!GsInstellingen.aan("hulp.baasteller", true) || t.label().isEmpty() || t.ticks() < 0) {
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
        int kleur = t.kleur();
        Component label = Component.translatable("gui.guhs.guhscape.baas3.teller." + t.label());
        String getal = Integer.toString(t.ticks());
        int bw = Math.max(font.width(label), 10) + font.width(getal) + 14;
        int bx = (int) Math.round(s[0]) - bw / 2, by = Math.max(y + (status ? 38 : 28), (int) Math.round(s[1]) - 8);
        g.fill(bx, by, bx + bw, by + 13, 0xC0000000);
        g.fill(bx, by, bx + bw, by + 1, kleur);
        g.fill(bx, by + 12, bx + bw, by + 13, kleur);
        g.text(font, label, bx + 4, by + 3, kleur, true);
        g.text(font, getal, bx + bw - 4 - font.width(getal), by + 3, t.ticks() <= 1 ? 0xFFFF4040 : 0xFFFFFFFF, true);
    }
}
