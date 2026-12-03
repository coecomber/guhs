package nl.juiced.guhs.feature.vadsrijk.zone10.wezens.client;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhRenderTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Uitrusting;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.vfx.client.VfxConfig;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.WiebelPayload;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.Z10WezensRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.figuren.Z10Figuren;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.loot.Z10Loot;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.loot.Z10Sets;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.mob.Z10Wezen;

/**
 * Zone 10, slice wezens, the client: one renderer for the creatures (grey, the happy look or the flight after the plof, elite gold, the
 * glowing parts: crystals, lamps, lava cracks, the Echootje's light, through their {@code _glowmask} texture; the Echootje half see-through),
 * the cast's figures ({@link Z10FiguurRenderer}), the soft wobble of the piepgil (off when Effecten is not on "Vol") and the tooltips.
 */
public final class Z10WezensClient {
    static final DataTicket<String> LOOK = DataTicket.create("guhs_vr_zone10_look", String.class);
    static final DataTicket<Boolean> ELITE = DataTicket.create("guhs_vr_zone10_elite", Boolean.class);
    static final DataTicket<Boolean> KLEIN = DataTicket.create("guhs_vr_zone10_klein", Boolean.class);
    static final DataTicket<Boolean> GEPLOFD = DataTicket.create("guhs_vr_zone10_geplofd", Boolean.class);
    /** Drawn size (the concept's; the Persknecht fits a door of two). */
    public static final Map<String, Float> MAAT = Map.ofEntries(Map.entry("grotvleermuis", 0.75f), Map.entry("stofmot", 0.85f), Map.entry("echootje", 0.9f),
            Map.entry("persknecht", 0.68f), Map.entry("persknecht_stoker", 0.68f), Map.entry("persknecht_stempelaar", 0.68f), Map.entry("boorknecht", 0.68f),
            Map.entry("lichtmotje", 0.35f), Map.entry("grauw_gruisje", 0.45f), Map.entry("oude_bok", 0.75f));
    /** Half see-through. */
    private static final List<String> DOORZICHTIG = List.of("echootje");
    private static final Map<Identifier, Boolean> BESTAAT = new ConcurrentHashMap<>();

    private Z10WezensClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(Z10WezensClient::renderers);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            if (WiebelPayload.over > 0) {
                WiebelPayload.over--;
            }
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles e) -> {
            if (WiebelPayload.over > 0 && VfxConfig.niveau() == VfxConfig.Niveau.VOL) {
                float t = (float) (WiebelPayload.vol - WiebelPayload.over + e.getPartialTick());
                float k = 2.4f * Math.min(1f, WiebelPayload.over / 12f);
                e.setRoll(e.getRoll() + Mth.sin(t * 0.55f) * k);
            }
        });
        NeoForge.EVENT_BUS.addListener(Z10WezensClient::tooltip);
    }

    /** "Gemaakt voor" on the weapons, the set lines on the set pieces. */
    private static void tooltip(ItemTooltipEvent e) {
        Uitrusting u = Rollen.van(e.getItemStack());
        if (u == null) {
            return;
        }
        List<Component> t = e.getToolTip();
        int waar = Math.max(1, t.size() - 1);
        String spec = Z10Loot.SPEC.get(u.type());
        if (spec != null) {
            t.add(waar, Component.translatable("vadsrijk.z6wezens.spec", Component.translatable("vadsrijk.z6wezens.spec." + spec)).withStyle(ChatFormatting.AQUA));
            return;
        }
        String set = Z10Sets.setVan(u.type());
        if (set == null) {
            return;
        }
        var p = e.getEntity() != null ? e.getEntity() : Minecraft.getInstance().player;
        int n = p == null ? 0 : Z10Sets.stukken(p, set);
        int max = Z10Sets.PERSVILT.equals(set) ? 4 : Z10Sets.stukkenVan(set).size();
        String k0 = Z10WezensRegistry.KEY + "set.";
        t.add(waar++, Component.translatable(k0 + "stukken", Component.translatable(k0 + set), n, max).withStyle(ChatFormatting.GOLD));
        for (int k : max >= 6 ? new int[] {2, 4, 6} : new int[] {2, 4}) {
            t.add(waar++, Component.translatable(k0 + set + "." + k).withStyle(n >= k ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        }
    }

    static Identifier tex(String naam) {
        return Guhs.id("textures/vadsrijk/zone10/wezens/" + naam + ".png");
    }

    /** Does this texture exist (asked once per texture; the glowmasks are only there for what glows)? */
    static boolean bestaat(Identifier id) {
        return BESTAAT.computeIfAbsent(id, i -> Minecraft.getInstance().getResourceManager().getResource(i).isPresent());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        for (var s : Z10WezensRegistry.SOORTEN.entrySet()) {
            e.registerEntityRenderer((EntityType) s.getValue().get(), c -> new WezenRenderer(c, s.getKey()));
        }
        Z10Figuren.TYPES.forEach((rol, t) -> e.registerEntityRenderer(t.get(), c -> new Z10FiguurRenderer(c, rol)));
    }

    /** A zone-10 creature. */
    public static class WezenRenderer<T extends Z10Wezen> extends GeoEntityRenderer<T, LivingEntityRenderState> {
        private final float maat;
        private final boolean doorzichtig;

        public WezenRenderer(EntityRendererProvider.Context context, String naam) {
            super(context, new DefaultedEntityGeoModel<T>(Guhs.id("vadsrijk/zone10/wezens/" + naam)) {
                private String look(GeoRenderState state) {
                    String l = state.getGeckolibData(LOOK);
                    return l == null ? naam : l;
                }

                @Override
                public Identifier getModelResource(GeoRenderState state) {
                    return Guhs.id("entity/vadsrijk/zone10/wezens/" + look(state));
                }

                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    return tex(look(state));
                }
            });
            this.maat = MAAT.getOrDefault(naam, 1f);
            this.doorzichtig = DOORZICHTIG.contains(naam);
            this.shadowRadius = 0.5f * maat;
            withRenderLayer(new Laag<>(this));
        }

        @Override
        public void addRenderData(T w, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(LOOK, w.look(w.geplofd()));
            state.addGeckolibData(ELITE, w.eliteZichtbaar());
            state.addGeckolibData(KLEIN, w.klein());
            state.addGeckolibData(GEPLOFD, w.geplofd());
        }

        @Override
        public int getRenderColor(T w, @Nullable Void related, float partialTick) {
            int k = super.getRenderColor(w, related, partialTick);
            if (w.geplofd() && !w.knecht()) {
                return (k & 0x00FFFFFF) | (VadsrijkMob.PLOF_ALPHA << 24);
            }
            return doorzichtig ? (k & 0x00FFFFFF) | (0xA8 << 24) : k;
        }

        @Override
        public @Nullable net.minecraft.client.renderer.rendertype.RenderType getRenderType(LivingEntityRenderState state, Identifier texture) {
            if ((doorzichtig || Boolean.TRUE.equals(state.getGeckolibData(GEPLOFD))) && !state.isInvisible) {
                return net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(texture);
            }
            return super.getRenderType(state, texture);
        }

        @Override
        public void scaleModelForRender(RenderPassInfo<LivingEntityRenderState> info, float widthScale, float heightScale) {
            float f = maat * (info.getOrDefaultGeckolibData(ELITE, false) ? 1.25f : 1f) * (info.getOrDefaultGeckolibData(KLEIN, false) ? 0.6f : 1f);
            super.scaleModelForRender(info, widthScale * f, heightScale * f);
        }
    }

    /** The glowing parts (always) and the elite gold (until it is cheered up), additive on top. */
    static class Laag<T extends Z10Wezen> extends GeoRenderLayer<T, Void, LivingEntityRenderState> {
        Laag(com.geckolib.renderer.base.GeoRenderer<T, Void, LivingEntityRenderState> r) {
            super(r);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> info, SubmitNodeCollector collector) {
            String look = info.getOrDefaultGeckolibData(LOOK, "");
            if (look.isEmpty() || !info.willRender()) {
                return;
            }
            Identifier gloed = tex(look + "_glowmask");
            if (bestaat(gloed)) {
                getRenderer().submitRenderTasks(info, collector.order(1), GuhRenderTypes.eyes(gloed));
            }
            Identifier elite = tex(look + "_elite");
            if (info.getOrDefaultGeckolibData(ELITE, false) && !info.getOrDefaultGeckolibData(GEPLOFD, false) && bestaat(elite)) {
                getRenderer().submitRenderTasks(info, collector.order(2), GuhRenderTypes.eyes(elite));
            }
        }
    }
}
