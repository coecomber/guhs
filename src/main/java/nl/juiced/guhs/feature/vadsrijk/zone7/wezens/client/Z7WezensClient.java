package nl.juiced.guhs.feature.vadsrijk.zone7.wezens.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import javax.annotation.Nullable;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.TriState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.client.GuhRenderTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Rollen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.Uitrusting;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7WezensRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas.Stoomwals;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.baas.Vonkenkoningin;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.loot.Z7Loot;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.loot.Z7Sets;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.mob.Automaten;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.mob.Dempers;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.mob.Z7Wezen;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.thuis.Tandwielslakje;

/**
 * Zone-7 wezens, the client:
 * <ul>
 *   <li>one renderer per creature: its GeckoLib model, the dull grumpy texture and after the plof the shiny {@code <naam>_blij}
 *       (translucent while it hops around), a glowmask (pink vadskracht), the elite gold glow; no name plate for a drilling Boor;</li>
 *   <li>the bosses (Stoomwals with steam-shield texture, Vonkenkoningin with her crown-charge glow, both pink once set right) and the
 *       valves/coils (stand 1 = turned / grounded: the {@code _uit} texture);</li>
 *   <li><b>the Dempers' silence</b>: sounds that start within {@link Dempers#DEMP_STRAAL} blocks of a Demper are swallowed (music and
 *       the menu are never touched);</li>
 *   <li>the Tandwielslakje at home; tooltips (set lines, "Gemaakt voor").</li>
 * </ul>
 */
public final class Z7WezensClient {
    static final DataTicket<Boolean> ELITE = DataTicket.create("guhs_vr_z7_elite", Boolean.class);
    static final DataTicket<Boolean> KLEIN = DataTicket.create("guhs_vr_z7_klein", Boolean.class);
    static final DataTicket<Boolean> GEPLOFD = DataTicket.create("guhs_vr_z7_geplofd", Boolean.class);
    static final DataTicket<Boolean> BLIJ_TEX = DataTicket.create("guhs_vr_z7_blijtex", Boolean.class);
    static final DataTicket<Boolean> VLAG = DataTicket.create("guhs_vr_z7_vlag", Boolean.class);
    static final DataTicket<Integer> GETAL = DataTicket.create("guhs_vr_z7_getal", Integer.class);

    /** Where the Dempers near the local player stand (refreshed every 10 ticks). */
    private static final List<Vec3> DEMPERS = new ArrayList<>();
    /** Sounds swallowed (dev / tests). */
    public static int gedempt;

    private Z7WezensClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(Z7WezensClient::renderers);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderNameTagEvent.CanRender e) -> {
            if (e.getEntity() instanceof Automaten.Boor b && b.onder()) {
                e.setCanRender(TriState.FALSE);
            }
        });
        NeoForge.EVENT_BUS.addListener((ItemTooltipEvent e) -> tooltip(e));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> dempersZoeken());
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, Z7WezensClient::demp);
    }

    static Identifier tex(String naam) {
        return Guhs.id("textures/vadsrijk/zone7/wezens/" + naam + ".png");
    }

    static Identifier btex(String naam) {
        return Guhs.id("textures/vadsrijk/zone7/bazen/" + naam + ".png");
    }

    // ---- the silence round the Dempers ---------------------------------------------------------------------------------------------

    private static void dempersZoeken() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.player.tickCount % 10 != 0) {
            if (mc.level == null) {
                DEMPERS.clear();
            }
            return;
        }
        DEMPERS.clear();
        for (Z7Wezen w : mc.level.getEntitiesOfClass(Z7Wezen.class, new AABB(mc.player.blockPosition()).inflate(24), w -> w.demper() && !w.geplofd())) {
            DEMPERS.add(w.position());
        }
    }

    /** Is a sound at this spot inside a Demper's silence? */
    public static boolean inStilte(double x, double y, double z) {
        double r2 = Dempers.DEMP_STRAAL * Dempers.DEMP_STRAAL;
        for (Vec3 v : DEMPERS) {
            if (v.distanceToSqr(x, y, z) <= r2) {
                return true;
            }
        }
        return false;
    }

    private static void demp(PlaySoundEvent e) {
        SoundInstance s = e.getSound();
        if (s == null || DEMPERS.isEmpty() || s.isRelative()) {
            return;
        }
        SoundSource src = s.getSource();
        if (src == SoundSource.MUSIC || src == SoundSource.MASTER || src == SoundSource.RECORDS || src == SoundSource.UI) {
            return;
        }
        if (inStilte(s.getX(), s.getY(), s.getZ())) {
            gedempt++;
            e.setSound(null);
        }
    }

    // ---- renderers ----------------------------------------------------------------------------------------------------------------

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        for (var s : Z7WezensRegistry.SOORTEN.entrySet()) {
            e.registerEntityRenderer((EntityType) s.getValue().get(), c -> new WezenRenderer(c, s.getKey()));
        }
        e.registerEntityRenderer(Z7WezensRegistry.STOOMWALS.get(), ctx -> new Baas<Stoomwals>(ctx, "stoomwals", 1.0f, Stoomwals::blij));
        e.registerEntityRenderer(Z7WezensRegistry.VONKENKONINGIN.get(), ctx -> new Baas<Vonkenkoningin>(ctx, "vonkenkoningin", 1.0f, Vonkenkoningin::blij));
        e.registerEntityRenderer(Z7WezensRegistry.STELKLEP.get(), ctx -> new Doel(ctx, "stelklep"));
        e.registerEntityRenderer(Z7WezensRegistry.TESLASPOEL.get(), ctx -> new Doel(ctx, "teslaspoel"));
        e.registerEntityRenderer(Z7WezensRegistry.SLAKJE_THUIS.get(), Slakje::new);
    }

    /** A zone-7 creature. */
    public static class WezenRenderer<T extends Z7Wezen> extends GeoEntityRenderer<T, LivingEntityRenderState> {
        public WezenRenderer(EntityRendererProvider.Context context, String naam) {
            super(context, new DefaultedEntityGeoModel<T>(Guhs.id("vadsrijk/zone7/wezens/" + naam)) {
                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    return Boolean.TRUE.equals(state.getGeckolibData(BLIJ_TEX)) ? tex(naam + "_blij") : tex(naam);
                }
            });
            this.shadowRadius = 0.45f;
            withRenderLayer(new Laag<>(this, tex(naam + "_elite"), true));
            withRenderLayer(new Laag<>(this, tex(naam + "_gloed"), false));
        }

        @Override
        public void addRenderData(T w, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(ELITE, w.eliteZichtbaar());
            state.addGeckolibData(KLEIN, w.klein());
            state.addGeckolibData(GEPLOFD, w.geplofd());
            state.addGeckolibData(BLIJ_TEX, w.geplofd() && w.afloop() == Z7Wezen.Afloop.AFSTELLEN);
        }

        @Override
        public int getRenderColor(T w, @Nullable Void related, float partialTick) {
            int k = super.getRenderColor(w, related, partialTick);
            if (w.geplofd()) {
                return (k & 0x00FFFFFF) | (VadsrijkMob.PLOF_ALPHA << 24);
            }
            return k;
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
            float f = (info.getOrDefaultGeckolibData(ELITE, false) ? 1.25f : 1f) * (info.getOrDefaultGeckolibData(KLEIN, false) ? 0.6f : 1f);
            super.scaleModelForRender(info, widthScale * f, heightScale * f);
        }
    }

    /** The glowmask (always) or the elite gold glow (elites only), additive on top; nothing once it is beaten. */
    static class Laag<T extends Z7Wezen> extends GeoRenderLayer<T, Void, LivingEntityRenderState> {
        private final Identifier tex;
        private final boolean alleenElite;

        Laag(GeoRenderer<T, Void, LivingEntityRenderState> r, Identifier tex, boolean alleenElite) {
            super(r);
            this.tex = tex;
            this.alleenElite = alleenElite;
        }

        @Override
        public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> info, SubmitNodeCollector collector) {
            if (info.getOrDefaultGeckolibData(GEPLOFD, false)) {
                return;
            }
            if (info.willRender() && (!alleenElite || info.getOrDefaultGeckolibData(ELITE, false))) {
                getRenderer().submitRenderTasks(info, collector.order(1), GuhRenderTypes.eyes(tex));
            }
        }
    }

    /** A boss: its model, the normal / happy texture, a glowmask. */
    static class Baas<T extends LivingEntity & GeoEntity> extends GeoEntityRenderer<T, LivingEntityRenderState> {
        private final Function<T, Boolean> blij;

        Baas(EntityRendererProvider.Context ctx, String naam, float schaal, Function<T, Boolean> blij) {
            super(ctx, new DefaultedEntityGeoModel<T>(Guhs.id("vr_z7_baas_" + naam)) {
                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    return Boolean.TRUE.equals(state.getGeckolibData(VLAG)) ? btex(naam + "_blij") : btex(naam);
                }
            });
            this.blij = blij;
            withScale(schaal);
            withRenderLayer(new AutoGlowingGeoLayer<T, Void, LivingEntityRenderState>(this));
            this.shadowRadius = 1.2f;
        }

        @Override
        public void addRenderData(T b, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(VLAG, blij.apply(b));
        }
    }

    /** A valve / a coil (Z3Doel): stand 0 = normal, 1+ = turned / grounded (its "_uit" texture). */
    static class Doel extends GeoEntityRenderer<Z3Doel, LivingEntityRenderState> {
        Doel(EntityRendererProvider.Context ctx, String naam) {
            super(ctx, new DefaultedEntityGeoModel<Z3Doel>(Guhs.id("vr_z7_baas_" + naam)) {
                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    return state.getOrDefaultGeckolibData(GETAL, 0) > 0 ? btex(naam + "_uit") : btex(naam);
                }
            });
            withRenderLayer(new AutoGlowingGeoLayer<Z3Doel, Void, LivingEntityRenderState>(this));
        }

        @Override
        public void addRenderData(Z3Doel d, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(GETAL, d.stand());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> info, BoneSnapshots bones) {
            int stand = info.getOrDefaultGeckolibData(GETAL, 0);
            bones.ifPresent("wiel", s -> s.setRotZ((float) (Math.PI / 2 * stand)));
        }
    }

    /** The Tandwielslakje at home: the pet model at pet size. */
    static class Slakje extends GeoEntityRenderer<Tandwielslakje, LivingEntityRenderState> {
        Slakje(EntityRendererProvider.Context ctx) {
            super(ctx, new DefaultedEntityGeoModel<Tandwielslakje>(Guhs.id("vadsrijk/zone7/wezens/huisdier_tandwielslakje")) {
                @Override
                public Identifier getTextureResource(GeoRenderState state) {
                    return tex("huisdier_tandwielslakje");
                }

                @Override
                public Identifier getAnimationResource(Tandwielslakje e) {
                    return Guhs.id("entity/vadsrijk/zone7/wezens/huisdier");
                }
            });
            withScale(0.6f);
            this.shadowRadius = 0.25f;
            withRenderLayer(new AutoGlowingGeoLayer<Tandwielslakje, Void, LivingEntityRenderState>(this));
        }
    }

    // ---- tooltips ---------------------------------------------------------------------------------------------------------------------

    private static void tooltip(ItemTooltipEvent e) {
        Uitrusting u = Rollen.van(e.getItemStack());
        if (u == null) {
            return;
        }
        List<Component> t = e.getToolTip();
        int waar = Math.max(1, t.size() - 1);
        String spec = Z7Loot.SPEC.get(u.type());
        if (spec != null) {
            t.add(waar, Component.translatable("vadsrijk.z6wezens.spec", Component.translatable("vadsrijk.z6wezens.spec." + spec)).withStyle(ChatFormatting.AQUA));
            return;
        }
        String set = Z7Sets.setVan(u.type());
        if (set == null) {
            return;
        }
        var p = e.getEntity() != null ? e.getEntity() : Minecraft.getInstance().player;
        int n = p == null ? 0 : Z7Sets.stukken(p, set);
        int max = Z7Sets.stukkenVan(set).size();
        t.add(waar++, Component.translatable("vadsrijk.z7wezens.set.stukken", Component.translatable("vadsrijk.z7wezens.set." + set), n, max)
                .withStyle(ChatFormatting.GOLD));
        for (int k : max >= 6 ? new int[] {2, 4, 6} : new int[] {2, 4}) {
            t.add(waar++, Component.translatable("vadsrijk.z7wezens.set." + set + "." + k).withStyle(n >= k ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        }
    }
}
