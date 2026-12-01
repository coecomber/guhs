package nl.juiced.guhs.feature.vadsrijk.zone8.wezens.client;

import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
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
import nl.juiced.guhs.feature.vadsrijk.npc.NpcRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.wezens.Z8WezensRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.wezens.loot.Z8Loot;
import nl.juiced.guhs.feature.vadsrijk.zone8.wezens.loot.Z8Sets;
import nl.juiced.guhs.feature.vadsrijk.zone8.wezens.mob.Dieren;
import nl.juiced.guhs.feature.vadsrijk.zone8.wezens.mob.Z8Wezen;

/**
 * Zone 8, slice wezens, the client: one renderer per creature (the animals and the Harnasje switch to their happy model at the plof; a
 * knecht keeps his: the armour falls off in the animation), elite gold, glowing eyes; the NPC looks ({@link Z8NpcRenderer}); no name
 * plate for a mole under the ground; tooltips (set lines, "Gemaakt voor").
 */
public final class Z8WezensClient {
    static final DataTicket<Boolean> ELITE = DataTicket.create("guhs_vr_z8_elite", Boolean.class);
    static final DataTicket<Boolean> KLEIN = DataTicket.create("guhs_vr_z8_klein", Boolean.class);
    static final DataTicket<Boolean> GEPLOFD = DataTicket.create("guhs_vr_z8_geplofd", Boolean.class);
    /** The kinds with glowing eyes (texture <naam>_gloed). */
    private static final Set<String> GLOED = Set.of("piekenier", "schilddrager", "plopschutter", "trommelaar", "harnasje");
    /** The kinds without a happy model (the knechten run off in their own). */
    private static final Set<String> EEN_MODEL = Set.of("piekenier", "schilddrager", "plopschutter", "trommelaar");

    private Z8WezensClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(Z8WezensClient::renderers);
        // (after NpcClient's own registration of the NPC guh: the same renderer plus the zone-8 looks)
        modBus.addListener(EventPriority.LOW, (EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(NpcRegistry.GUH.get(), Z8NpcRenderer::new));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderNameTagEvent.CanRender e) -> {
            if (e.getEntity() instanceof Dieren.Mol m && m.onder()) {
                e.setCanRender(TriState.FALSE);
            }
        });
        NeoForge.EVENT_BUS.addListener((ItemTooltipEvent e) -> tooltip(e));
    }

    static Identifier tex(String naam) {
        return Guhs.id("textures/vadsrijk/zone8/wezens/" + naam + ".png");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        for (var s : Z8WezensRegistry.SOORTEN.entrySet()) {
            e.registerEntityRenderer((EntityType) s.getValue().get(), c -> new WezenRenderer(c, s.getKey()));
        }
    }

    /** A zone-8 creature. */
    public static class WezenRenderer<T extends Z8Wezen> extends GeoEntityRenderer<T, LivingEntityRenderState> {
        public WezenRenderer(EntityRendererProvider.Context context, String naam) {
            super(context, new DefaultedEntityGeoModel<T>(Guhs.id("vadsrijk/zone8/wezens/" + naam)) {
                private final Identifier blij = Guhs.id("entity/vadsrijk/zone8/wezens/" + naam + "_blij");
                private final boolean een = EEN_MODEL.contains(naam);

                @Override
                public Identifier getModelResource(GeoRenderState state) {
                    return !een && Boolean.TRUE.equals(state.getGeckolibData(GEPLOFD)) ? blij : super.getModelResource(state);
                }

                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    return !een && Boolean.TRUE.equals(state.getGeckolibData(GEPLOFD)) ? tex(naam + "_blij") : tex(naam);
                }
            });
            this.shadowRadius = 0.5f;
            withRenderLayer(new Laag<>(this, tex(naam + "_elite"), true));
            if (GLOED.contains(naam)) {
                withRenderLayer(new Laag<>(this, tex(naam + "_gloed"), false));
            }
        }

        @Override
        public void addRenderData(T w, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(ELITE, w.eliteZichtbaar());
            state.addGeckolibData(KLEIN, w.klein());
            state.addGeckolibData(GEPLOFD, w.geplofd());
        }

        @Override
        public int getRenderColor(T w, @Nullable Void related, float partialTick) {
            int k = super.getRenderColor(w, related, partialTick);
            return w.geplofd() && !w.knecht() ? (k & 0x00FFFFFF) | (VadsrijkMob.PLOF_ALPHA << 24) : k;
        }

        @Override
        public @Nullable net.minecraft.client.renderer.rendertype.RenderType getRenderType(LivingEntityRenderState state, Identifier texture) {
            if (Boolean.TRUE.equals(state.getGeckolibData(GEPLOFD)) && !state.isInvisible) {
                return net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(texture);
            }
            return super.getRenderType(state, texture);
        }

        @Override
        public void scaleModelForRender(RenderPassInfo<LivingEntityRenderState> info, float widthScale, float heightScale) {
            float f = 0.95f * (info.getOrDefaultGeckolibData(ELITE, false) ? 1.25f : 1f) * (info.getOrDefaultGeckolibData(KLEIN, false) ? 0.6f : 1f);
            super.scaleModelForRender(info, widthScale * f, heightScale * f);
        }
    }

    /** Glowing eyes (always) or the elite gold glow (elites only), additive on top; nothing once it is cheered up. */
    static class Laag<T extends Z8Wezen> extends GeoRenderLayer<T, Void, LivingEntityRenderState> {
        private final Identifier tex;
        private final boolean alleenElite;

        Laag(GeoRenderer<T, Void, LivingEntityRenderState> r, Identifier tex, boolean alleenElite) {
            super(r);
            this.tex = tex;
            this.alleenElite = alleenElite;
        }

        @Override
        public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> info, SubmitNodeCollector collector) {
            if (!info.getOrDefaultGeckolibData(GEPLOFD, false) && info.willRender() && (!alleenElite || info.getOrDefaultGeckolibData(ELITE, false))) {
                getRenderer().submitRenderTasks(info, collector.order(1), GuhRenderTypes.eyes(tex));
            }
        }
    }

    private static void tooltip(ItemTooltipEvent e) {
        Uitrusting u = Rollen.van(e.getItemStack());
        if (u == null) {
            return;
        }
        List<Component> t = e.getToolTip();
        int waar = Math.max(1, t.size() - 1);
        String spec = Z8Loot.SPEC.get(u.type());
        if (spec != null) {
            t.add(waar, Component.translatable("vadsrijk.z6wezens.spec", Component.translatable("vadsrijk.z6wezens.spec." + spec)).withStyle(ChatFormatting.AQUA));
            return;
        }
        String set = Z8Sets.setVan(u.type());
        if (set == null) {
            return;
        }
        var p = e.getEntity() != null ? e.getEntity() : Minecraft.getInstance().player;
        int n = p == null ? 0 : Z8Sets.stukken(p, set);
        int max = Z8Sets.stukkenVan(set).size();
        t.add(waar++, Component.translatable("vadsrijk.z8wezens.set.stukken", Component.translatable("vadsrijk.z8wezens.set." + set), n, max)
                .withStyle(ChatFormatting.GOLD));
        for (int k : max >= 6 ? new int[] {2, 4, 6} : new int[] {2, 4}) {
            t.add(waar++, Component.translatable("vadsrijk.z8wezens.set." + set + "." + k).withStyle(n >= k ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        }
    }
}
