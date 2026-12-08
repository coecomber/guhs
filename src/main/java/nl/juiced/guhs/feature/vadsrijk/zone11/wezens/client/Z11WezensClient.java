package nl.juiced.guhs.feature.vadsrijk.zone11.wezens.client;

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
import net.minecraft.util.TriState;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhRenderTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Uitrusting;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.Z11Geefmandje;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.Z11WezensRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.figuren.Z11Beestje;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.figuren.Z11Beestjes;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.figuren.Z11Figuren;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.loot.Z11Loot;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.loot.Z11Sets;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.mob.Z11Wezen;

/**
 * Zone 11, slice wezens, the client: one renderer for the creatures (an Uitgeholde is REALLY see-through, a translucent layer whose colour
 * creeps up as its fill meter fills; for a viewer who freed its land it is drawn filled and its name plate goes; elite gold; the glowing
 * parts through their {@code _glowmask}), the non-enemies (skinny / hollow, or round / filled PER VIEWER: Z11Beestjes), the cast's figures
 * ({@link Z11FiguurRenderer}), the field bosses ({@link Z11BazenClient}), the tooltips (set lines, the Geefmandje's contents).
 */
public final class Z11WezensClient {
    static final DataTicket<String> LOOK = DataTicket.create("guhs_vr_zone11_look", String.class);
    static final DataTicket<Boolean> ELITE = DataTicket.create("guhs_vr_zone11_elite", Boolean.class);
    static final DataTicket<Boolean> KLEIN = DataTicket.create("guhs_vr_zone11_klein", Boolean.class);
    static final DataTicket<Boolean> HOL = DataTicket.create("guhs_vr_zone11_hol", Boolean.class);
    static final DataTicket<Float> SMAL = DataTicket.create("guhs_vr_zone11_smal", Float.class);
    /** Drawn size (the concept's; the Mika's fit a door of two). */
    public static final Map<String, Float> MAAT = Map.ofEntries(Map.entry("holle_wachter", 0.95f), Map.entry("dorpsteller", 0.9f), Map.entry("pompknecht", 0.7f),
            Map.entry("klerk", 0.9f), Map.entry("stempelaar", 0.85f), Map.entry("grijper", 0.8f));
    private static final Map<Identifier, Boolean> BESTAAT = new ConcurrentHashMap<>();

    private Z11WezensClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(Z11WezensClient::renderers);
        NeoForge.EVENT_BUS.addListener(Z11WezensClient::tooltip);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderNameTagEvent.CanRender e) -> {
            if (e.getEntity() instanceof Z11Wezen w && !w.geplofd() && vrijVoorMij(w.ring())) {
                e.setCanRender(TriState.FALSE);   // (freed land: no fight here for this viewer)
            }
        });
        Z11BazenClient.init(modBus);
    }

    /** Did the viewer free this land (1..4) or its restgrauw corner (11..14)? */
    public static boolean vrijVoorMij(int ring) {
        if (ring >= 11 && ring <= 14) {
            return Z11Stand.Client.vlag(Z11Ids.restgrauwVrij(ring - 10));
        }
        return ring >= 1 && ring <= 4 && Z11Stand.Client.vrij(ring);
    }

    private static void tooltip(ItemTooltipEvent e) {
        List<Component> t = e.getToolTip();
        if (Z11Geefmandje.isMandje(e.getItemStack())) {
            t.add(Math.min(1, t.size()), Z11Geefmandje.inhoud(e.getItemStack()).copy().withStyle(ChatFormatting.LIGHT_PURPLE));
            t.add(Math.min(2, t.size()), Component.translatable(Z11WezensRegistry.KEY + "geefmand.uitleg").withStyle(ChatFormatting.GRAY));
            return;
        }
        Uitrusting u = Rollen.van(e.getItemStack());
        if (u == null) {
            return;
        }
        int waar = Math.max(1, t.size() - 1);
        String spec = Z11Loot.SPEC.get(u.type());
        if (spec != null) {
            t.add(waar, Component.translatable("vadsrijk.z6wezens.spec", Component.translatable("vadsrijk.z6wezens.spec." + spec)).withStyle(ChatFormatting.AQUA));
            return;
        }
        String set = Z11Sets.setVan(u.type());
        if (set == null) {
            return;
        }
        var p = e.getEntity() != null ? e.getEntity() : Minecraft.getInstance().player;
        int n = p == null ? 0 : Z11Sets.stukken(p, set);
        int max = Z11Sets.max(set);
        String k0 = Z11WezensRegistry.KEY + "set.";
        t.add(waar++, Component.translatable(k0 + "stukken", Component.translatable(k0 + set), n, max).withStyle(ChatFormatting.GOLD));
        for (int k : max >= 6 ? new int[] {2, 4, 6} : new int[] {2, 4}) {
            t.add(waar++, Component.translatable(k0 + set + "." + k).withStyle(n >= k ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        }
    }

    static Identifier tex(String map, String naam) {
        return Guhs.id("textures/vadsrijk/zone11/" + map + "/" + naam + ".png");
    }

    static boolean bestaat(Identifier id) {
        return BESTAAT.computeIfAbsent(id, i -> Minecraft.getInstance().getResourceManager().getResource(i).isPresent());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        for (var s : Z11WezensRegistry.SOORTEN.entrySet()) {
            e.registerEntityRenderer((EntityType) s.getValue().get(), c -> new WezenRenderer(c, s.getKey()));
        }
        for (var s : Z11WezensRegistry.FIGUUR_TYPES.entrySet()) {
            e.registerEntityRenderer(s.getValue().get(), c -> new BeestjeRenderer(c, s.getKey()));
        }
        Z11Figuren.TYPES.forEach((rol, t) -> e.registerEntityRenderer(t.get(), c -> new Z11FiguurRenderer(c, rol)));
    }

    /** A zone-11 creature. */
    public static class WezenRenderer<T extends Z11Wezen> extends GeoEntityRenderer<T, LivingEntityRenderState> {
        private final float maat;

        public WezenRenderer(EntityRendererProvider.Context context, String naam) {
            super(context, new DefaultedEntityGeoModel<T>(Guhs.id("vadsrijk/zone11/wezens/" + naam)) {
                private String look(GeoRenderState state) {
                    String l = state.getGeckolibData(LOOK);
                    return l == null ? naam : l;
                }

                @Override
                public Identifier getModelResource(GeoRenderState state) {
                    return Guhs.id("entity/vadsrijk/zone11/wezens/" + look(state));
                }

                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    return tex("wezens", look(state));
                }
            });
            this.maat = MAAT.getOrDefault(naam, 1f);
            this.shadowRadius = 0.5f * maat;
            withRenderLayer(new Laag<>(this));
        }

        @Override
        public void addRenderData(T w, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            boolean vol = w.geplofd() || vrijVoorMij(w.ring());
            state.addGeckolibData(LOOK, w.look(vol));
            state.addGeckolibData(ELITE, w.eliteZichtbaar() && !vol);
            state.addGeckolibData(KLEIN, w.klein());
            state.addGeckolibData(HOL, !w.mika() && !vol);
        }

        @Override
        public int getRenderColor(T w, @Nullable Void related, float partialTick) {
            int k = super.getRenderColor(w, related, partialTick);
            if (w.mika() || w.geplofd() || vrijVoorMij(w.ring())) {
                return k;
            }
            float f = (float) w.vulling();   // (the colour creeps up as it fills: paler and more see-through when empty)
            int r = 255, g = (int) Mth.lerp(f, 255, 190), b = (int) Mth.lerp(f, 255, 222), a = (int) Mth.lerp(f, 0xB4, 0xF0);
            return (a << 24) | (r << 16) | (g << 8) | b;
        }

        @Override
        public @Nullable net.minecraft.client.renderer.rendertype.RenderType getRenderType(LivingEntityRenderState state, Identifier texture) {
            if (state.getOrDefaultGeckolibData(HOL, false) && !state.isInvisible) {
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

    /** The glowing parts (always) and the elite gold, additive on top. */
    static class Laag<T extends Z11Wezen> extends GeoRenderLayer<T, Void, LivingEntityRenderState> {
        Laag(com.geckolib.renderer.base.GeoRenderer<T, Void, LivingEntityRenderState> r) {
            super(r);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> info, SubmitNodeCollector collector) {
            String look = info.getOrDefaultGeckolibData(LOOK, "");
            if (look.isEmpty() || !info.willRender()) {
                return;
            }
            Identifier gloed = tex("wezens", look + "_glowmask");
            if (bestaat(gloed)) {
                getRenderer().submitRenderTasks(info, collector.order(1), GuhRenderTypes.eyes(gloed));
            }
            Identifier elite = tex("wezens", look + "_elite");
            if (info.getOrDefaultGeckolibData(ELITE, false) && bestaat(elite)) {
                getRenderer().submitRenderTasks(info, collector.order(2), GuhRenderTypes.eyes(elite));
            }
        }
    }

    /** A holle guh, a caged guh, a skinny Blub or a skinny mouse: hollow / skinny, or filled / round once THIS viewer fed it or freed its land. */
    public static class BeestjeRenderer extends GeoEntityRenderer<Z11Beestje, LivingEntityRenderState> {
        private final String soort;

        public BeestjeRenderer(EntityRendererProvider.Context context, String soort) {
            super(context, new DefaultedEntityGeoModel<Z11Beestje>(Guhs.id("vadsrijk/zone11/figuren/figuur_" + soort)) {
                private String look(GeoRenderState state) {
                    String l = state.getGeckolibData(LOOK);
                    return l == null ? soort + "_mager" : l;
                }

                @Override
                public Identifier getModelResource(GeoRenderState state) {
                    return Guhs.id("entity/vadsrijk/zone11/figuren/" + look(state));
                }

                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    return tex("figuren", look(state));
                }
            });
            this.soort = soort;
            this.shadowRadius = soort.endsWith("guh") ? 0.4f : 0.25f;
        }

        @Override
        public void addRenderData(Z11Beestje b, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            boolean rond = Z11Beestjes.rondVoorKijker(b);
            state.addGeckolibData(LOOK, soort + (rond ? "_rond" : "_mager"));
            state.addGeckolibData(HOL, !rond && soort.equals("holle_guh"));
            state.addGeckolibData(SMAL, rond ? 1f : soort.endsWith("guh") ? 0.82f : 0.6f);
        }

        @Override
        public int getRenderColor(Z11Beestje b, @Nullable Void related, float partialTick) {
            int k = super.getRenderColor(b, related, partialTick);
            return soort.equals("holle_guh") && !Z11Beestjes.rondVoorKijker(b) ? (k & 0x00FFFFFF) | (0xB8 << 24) : k;
        }

        @Override
        public @Nullable net.minecraft.client.renderer.rendertype.RenderType getRenderType(LivingEntityRenderState state, Identifier texture) {
            if (state.getOrDefaultGeckolibData(HOL, false) && !state.isInvisible) {
                return net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(texture);
            }
            return super.getRenderType(state, texture);
        }

        @Override
        public void scaleModelForRender(RenderPassInfo<LivingEntityRenderState> info, float widthScale, float heightScale) {
            float s = info.getOrDefaultGeckolibData(SMAL, 1f);   // (skinny: narrower, a touch taller)
            float basis = soort.endsWith("guh") ? 0.9f : 1f;
            super.scaleModelForRender(info, widthScale * s * basis, heightScale * basis * (s < 1 ? 1.06f : 1f));
        }
    }

    static int alpha(VadsrijkMob m) {
        return VadsrijkMob.PLOF_ALPHA;
    }
}
