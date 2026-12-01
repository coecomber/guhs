package nl.juiced.guhs.feature.vadsrijk.zone8.verhaal.client;

import java.util.Map;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import nl.juiced.guhs.client.GuhRenderer;
import nl.juiced.guhs.entity.GuhEntity;
import nl.juiced.guhs.feature.vadsrijk.zone8.verhaal.Z8Figuren;

/** Zone 8, slice verhaal: the client side: the renderers of the people. */
public final class Z8VerhaalClient {
    private Z8VerhaalClient() {
    }

    /** Our npc -> the wezens npc whose look it shares (his after-the-reveal self, Graaf Graaf upstairs). */
    private static final Map<String, String> ZELFDE = Map.of("z8_streng_na", "z8_streng", "z8_elf_na", "z8_elf", "z8_graafgraaf_na", "z8_graafgraaf");

    /** The wezens slice's NPC renderer (looks by npc id) when it is in the tree, by name; else the plain guh renderer. */
    @SuppressWarnings("unchecked")
    private static EntityRendererProvider<GuhEntity> uiterlijk() {
        try {
            Class<?> c = Class.forName("nl.juiced.guhs.feature.vadsrijk.zone8.wezens.client.Z8NpcRenderer");
            Map<String, Object> looks = (Map<String, Object>) c.getField("LOOKS").get(null);
            ZELFDE.forEach((ons, van) -> {
                if (looks.get(van) != null) {
                    looks.putIfAbsent(ons, looks.get(van));
                }
            });
            var maak = c.getConstructor(EntityRendererProvider.Context.class);
            return ctx -> {
                try {
                    return (EntityRenderer<GuhEntity, ?>) maak.newInstance(ctx);
                } catch (ReflectiveOperationException ex) {
                    return (EntityRenderer<GuhEntity, ?>) (EntityRenderer<?, ?>) new GuhRenderer(ctx);
                }
            };
        } catch (ReflectiveOperationException | ClassCastException ex) {
            return ctx -> (EntityRenderer<GuhEntity, ?>) (EntityRenderer<?, ?>) new GuhRenderer(ctx);
        }
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(Z8Figuren.GUH.get(), uiterlijk());
            Z8Figuren.TYPES.forEach((soort, t) -> e.registerEntityRenderer(t.get(), c -> new Z8FiguurRenderer(c, soort)));
        });
    }
}
