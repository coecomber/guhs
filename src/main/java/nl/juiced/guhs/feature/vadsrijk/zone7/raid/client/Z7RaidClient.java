package nl.juiced.guhs.feature.vadsrijk.zone7.raid.client;

import java.util.Set;

import javax.annotation.Nullable;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.juiced.guhs.Guhs;
import nl.juiced.guhs.feature.vadsrijk.zone3.bazen.Z3Doel;
import nl.juiced.guhs.feature.vadsrijk.zone7.raid.Omroep;
import nl.juiced.guhs.feature.vadsrijk.zone7.raid.Posterwand;
import nl.juiced.guhs.feature.vadsrijk.zone7.raid.Wijsneus;
import nl.juiced.guhs.feature.vadsrijk.zone7.raid.Z7RaidBaas;
import nl.juiced.guhs.feature.vadsrijk.zone7.raid.Z7RaidRegistry;

/**
 * Z7-RAID, the client: the renderers (GeckoLib models from tools/features/vadsrijk_u_z7raid.py; textures in
 * textures/vadsrijk/z7raid/), the raid HUD ({@link Z7RaidHud}) and <b>the silence</b>:
 * <ul>
 *   <li>while you are on a raid floor ({@code stil} in the raid state) the world goes quiet: block, creature, player, weather,
 *       ambient and voice sounds are dropped (music, records, UI and the raid's own {@code vr.z7raid.*} cues stay);</li>
 *   <li>while you are MUTED (Omroep's horns, Wijsneus' dead terrain) you hear nothing at all (only UI clicks).</li>
 * </ul>
 */
public final class Z7RaidClient {
    private static final DataTicket<Integer> GETAL = DataTicket.create("guhs_vr_z7_getal", Integer.class);
    static final Set<SoundSource> STIL = Set.of(SoundSource.WEATHER, SoundSource.BLOCKS, SoundSource.HOSTILE, SoundSource.NEUTRAL, SoundSource.PLAYERS,
            SoundSource.AMBIENT, SoundSource.VOICE);

    private Z7RaidClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(Z7RaidClient::renderers);
        Z7RaidHud.init();
        NeoForge.EVENT_BUS.addListener(Z7RaidClient::geluid);
    }

    /** Pure rule (also for a gametest): is this sound dropped? */
    public static boolean weg(SoundSource bron, @Nullable Identifier id, boolean stil, boolean gedempt) {
        if (bron == SoundSource.UI) {
            return false;
        }
        if (gedempt) {
            return true;
        }
        if (!stil) {
            return false;
        }
        if (id != null && Guhs.MODID.equals(id.getNamespace()) && id.getPath().startsWith("vr.z7raid.")) {
            return false;
        }
        return STIL.contains(bron);
    }

    private static void geluid(PlaySoundEvent e) {
        SoundInstance s = e.getSound();
        if (s == null || !Z7RaidHud.actief()) {
            return;
        }
        if (weg(s.getSource(), s.getIdentifier(), Z7RaidHud.stil(), Z7RaidHud.gedempt())) {
            e.setSound(null);
        }
    }

    static Identifier tex(String naam) {
        return Guhs.id("textures/vadsrijk/z7raid/" + naam + ".png");
    }

    static class Gewoon<T extends LivingEntity & com.geckolib.animatable.GeoEntity> extends GeoEntityRenderer<T, LivingEntityRenderState> {
        Gewoon(EntityRendererProvider.Context ctx, com.geckolib.model.GeoModel<T> m, float schaal, boolean gloed) {
            super(ctx, m);
            withScale(schaal);
            if (gloed) {
                withRenderLayer(new AutoGlowingGeoLayer<T, Void, LivingEntityRenderState>(this));
            }
        }
    }

    private static <T extends LivingEntity & com.geckolib.animatable.GeoEntity> DefaultedEntityGeoModel<T> model(String id, String... texturen) {
        return new DefaultedEntityGeoModel<T>(Guhs.id(id)) {
            @Override
            public Identifier getTextureResource(GeoRenderState state) {
                int i = state.getOrDefaultGeckolibData(GETAL, 0);
                return tex(texturen[Math.max(0, Math.min(texturen.length - 1, i))]);
            }
        };
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Z7RaidRegistry.POSTERWAND.get(), ctx -> new Gewoon<Posterwand>(ctx, model("vr_z7_baas_posterwand", "posterwand", "posterwand_blij"),
                1.0f, true) {
            @Override
            public void addRenderData(Posterwand b, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
                state.addGeckolibData(GETAL, b.geplofd() ? 1 : 0);
            }
        });
        e.registerEntityRenderer(Z7RaidRegistry.OMROEP.get(), ctx -> new Gewoon<Omroep>(ctx, model("vr_z7_baas_omroep", "omroep", "omroep_blij"), 1.0f, true) {
            @Override
            public void addRenderData(Omroep b, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
                state.addGeckolibData(GETAL, b.geplofd() ? 1 : 0);
            }
        });
        e.registerEntityRenderer(Z7RaidRegistry.WIJSNEUS.get(), ctx -> new Gewoon<Wijsneus>(ctx, model("vr_z7_baas_wijsneus", "wijsneus", "wijsneus_blij"), 1.1f,
                true) {
            @Override
            public void addRenderData(Wijsneus b, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
                state.addGeckolibData(GETAL, b.geplofd() ? 1 : 0);
            }
        });
        e.registerEntityRenderer(Z7RaidRegistry.PLAKPOSTER.get(), ctx -> new Gewoon<Z7RaidBaas>(ctx, model("vr_z7raid_poster", "poster"), 1.0f, false));
        e.registerEntityRenderer(Z7RaidRegistry.DEMPERTJE.get(), ctx -> new Gewoon<Z7RaidBaas>(ctx, model("vr_z7raid_demper", "demper"), 1.0f, false));
        e.registerEntityRenderer(Z7RaidRegistry.PLAKPAK.get(), ctx -> new Gewoon<Z3Doel>(ctx, model("vr_z7raid_plakpak", "plakpak"), 1.0f, false));
        e.registerEntityRenderer(Z7RaidRegistry.TOETER.get(), ctx -> new Gewoon<Z3Doel>(ctx, model("vr_z7raid_toeter", "toeter", "toeter_aan", "toeter_lawaai"), 1.0f,
                true) {
            @Override
            public void addRenderData(Z3Doel d, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
                state.addGeckolibData(GETAL, d.stand());
            }
        });
        e.registerEntityRenderer(Z7RaidRegistry.KLEP.get(), ctx -> new Gewoon<Z3Doel>(ctx, model("vr_z7raid_klep", "klep", "klep_dicht"), 1.0f, true) {
            @Override
            public void addRenderData(Z3Doel d, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
                state.addGeckolibData(GETAL, d.stand());
            }
        });
    }
}
